package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.core.reminder.ReconcileResult
import com.example.core.reminder.WorkManagerOutboxDispatchScheduler
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.entity.DeliveryState
import com.example.data.local.entity.OutboxAction
import com.example.data.local.entity.OutboxStatus
import com.example.data.local.entity.ReminderScheduleState
import com.example.domain.task.ReminderTriggerCalculator
import com.example.domain.task.TaskDomainResult
import com.example.domain.task.TaskInput
import com.example.domain.task.TaskReminderResult
import com.example.reminder.SystemReconcileReceiver
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Unit4A2SystemReconciliationTest {

  private lateinit var context: Context
  private lateinit var db: YawmiDatabase
  private lateinit var clock: Unit4A2TestClock
  private lateinit var alarmGateway: RecordingAlarmGateway
  private lateinit var notificationGateway: RecordingNotificationGateway

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = YawmiDatabase.inMemory(context)
    clock = Unit4A2TestClock(date = LocalDate.of(2026, 11, 25), time = LocalTime.of(8, 0))
    alarmGateway = RecordingAlarmGateway()
    notificationGateway = RecordingNotificationGateway()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun systemReconcileReceiver_handlesAllRequiredSystemActionsAndReschedulesFromRoom() =
    runBlocking {
      val container =
        createTestAppContainer(
          context = context,
          db = db,
          clock = clock,
          alarmGateway = alarmGateway,
          notificationGateway = notificationGateway,
        )

      val task =
        (container.taskUseCases.createTask(
          TaskInput(title = "Reboot Survive", scheduledDate = "2026-11-25", startTime = "14:00")
        ) as TaskDomainResult.Success)
          .value
      val reminder =
        (container.taskReminderUseCases.createExplicitReminder(task.id, "12:00")
          as TaskReminderResult.Success)
          .value

      container.alarmOutboxDispatcher.dispatchPending("initial")
      assertEquals(1, alarmGateway.scheduledCalls.size)

      // Simulate reboot / app upgrade clearing AlarmManager while DB still has SCHEDULED_EXACT
      alarmGateway.activeAlarmsByRequestCode.clear()
      alarmGateway.scheduledCalls.clear()

      val receiver = SystemReconcileReceiver()
      val requiredActions =
        listOf(
          Intent.ACTION_BOOT_COMPLETED,
          Intent.ACTION_USER_UNLOCKED,
          Intent.ACTION_MY_PACKAGE_REPLACED,
          Intent.ACTION_TIME_CHANGED,
          "android.intent.action.TIME_SET",
          Intent.ACTION_TIMEZONE_CHANGED,
          AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
      assertEquals(requiredActions.toSet(), SystemReconcileReceiver.ALLOWED_ACTIONS)

      // First action re-stages & re-schedules from Room source of truth
      receiver.processAction(container, Intent.ACTION_BOOT_COMPLETED)
      assertEquals(1, alarmGateway.scheduledCalls.size)
      assertEquals(
        ReminderScheduleState.SCHEDULED_EXACT,
        db.reminderDao().getTaskReminderById(reminder.id)!!.scheduleState,
      )

      // Subsequent actions also succeed idempotently
      for (action in requiredActions.drop(1)) {
        receiver.processAction(container, action)
      }
      assertEquals(requiredActions.size, alarmGateway.scheduledCalls.size)

      // Unknown action is ignored completely
      receiver.processAction(container, "com.example.UNKNOWN_ACTION")
      assertEquals(requiredActions.size, alarmGateway.scheduledCalls.size)
    }

  @Test
  fun timezoneChange_neverReFiresConsumedOrExpiredRevision() = runBlocking {
    clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(9, 0), ZoneId.of("UTC"))
    val container =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
      )

    val task =
      (container.taskUseCases.createTask(
        TaskInput(title = "TZ Guard", scheduledDate = "2026-11-25", startTime = "18:00")
      ) as TaskDomainResult.Success)
        .value
    val postedReminder =
      (container.taskReminderUseCases.createExplicitReminder(task.id, "09:00")
        as TaskReminderResult.Success)
        .value
    val expiredReminder =
      (container.taskReminderUseCases.createExplicitReminder(task.id, "08:30")
        as TaskReminderResult.Success)
        .value

    // Deliver postedReminder at 09:00 UTC -> POSTED_TO_SYSTEM + CONSUMED
    container.notificationDeliveryEngine.deliverTaskReminder(
      postedReminder.id,
      postedReminder.scheduleRevision,
    )
    // Deliver expiredReminder at 09:00 UTC (30m late) -> EXPIRED + CONSUMED
    container.notificationDeliveryEngine.deliverTaskReminder(
      expiredReminder.id,
      expiredReminder.scheduleRevision,
    )

    assertEquals(1, notificationGateway.postedHistory.size)
    assertEquals(
      DeliveryState.EXPIRED,
      db.reminderDeliveryDao().observeTaskDeliveries(expiredReminder.id).first().single().state,
    )

    // Switch timezone from UTC -> Asia/Riyadh (+03:00) where local wall-clock was different
    clock.zone = ZoneId.of("Asia/Riyadh")
    val outboxCountBefore = db.alarmSyncOutboxDao().getAllOrdered().size
    val reconcile =
      container.reconcileRemindersNow(Intent.ACTION_TIMEZONE_CHANGED) as ReconcileResult.Completed

    assertEquals(0, reconcile.stagedScheduleCommands)
    assertEquals(0, reconcile.immediateGraceDeliveries)
    assertEquals(1, notificationGateway.postedHistory.size)
    assertEquals(outboxCountBefore, db.alarmSyncOutboxDao().getAllOrdered().size)
  }

  @Test
  fun dstSpringForwardAndFallBack_reconcileSchedulesResolvedEpochsCleanly() = runBlocking {
    val nyZone = ZoneId.of("America/New_York")
    clock.setDateTime(LocalDate.of(2026, 3, 8), LocalTime.of(1, 0), nyZone)
    val container =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
      )

    // Spring-forward gap: 2026-03-08 02:30 does not exist in America/New_York -> 03:30 EDT
    val springTask =
      (container.taskUseCases.createTask(
        TaskInput(title = "Spring DST", scheduledDate = "2026-03-08", startTime = "05:00")
      ) as TaskDomainResult.Success)
        .value
    (container.taskReminderUseCases.createExplicitReminder(springTask.id, "02:30")
      as TaskReminderResult.Success)

    container.reconcileRemindersNow("dst_spring")
    val expectedSpringEpoch =
      ReminderTriggerCalculator.resolveTrigger("2026-03-08", "02:30", nyZone)!!.triggerEpochMs
    assertEquals(expectedSpringEpoch, alarmGateway.scheduledCalls.last().triggerAtEpochMs)

    // Fall-back overlap: 2026-11-01 01:30 occurs twice -> earlier offset (-04:00 EDT)
    alarmGateway.scheduledCalls.clear()
    clock.setDateTime(LocalDate.of(2026, 11, 1), LocalTime.of(0, 30), nyZone)
    val fallTask =
      (container.taskUseCases.createTask(
        TaskInput(title = "Fall DST", scheduledDate = "2026-11-01", startTime = "04:00")
      ) as TaskDomainResult.Success)
        .value
    val fallReminder =
      (container.taskReminderUseCases.createExplicitReminder(fallTask.id, "01:30")
        as TaskReminderResult.Success)
        .value

    container.reconcileRemindersNow("dst_fall")
    val expectedFallEpoch =
      ZonedDateTime.of(LocalDate.of(2026, 11, 1), LocalTime.of(1, 30), nyZone)
        .withEarlierOffsetAtOverlap()
        .toInstant()
        .toEpochMilli()
    val fallCall = alarmGateway.scheduledCalls.last { it.outbox.reminderId == fallReminder.id }
    assertEquals(expectedFallEpoch, fallCall.triggerAtEpochMs)
  }

  @Test
  fun reconcile_neverMarksScheduledPrematurelyOnFailure_andDeduplicatesActiveOutbox() = runBlocking {
    val container =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
      )
    val task =
      (container.taskUseCases.createTask(
        TaskInput(title = "Idempotent Reconcile", scheduledDate = "2026-11-25", startTime = "16:00")
      ) as TaskDomainResult.Success)
        .value
    val reminder =
      (container.taskReminderUseCases.createExplicitReminder(task.id, "15:00")
        as TaskReminderResult.Success)
        .value

    // Simulate AlarmManager failure during reconciliation dispatch
    alarmGateway.scheduleFailure = IllegalStateException("AlarmManager transient failure")
    val firstReconcile = container.reconcileRemindersNow("fail_first") as ReconcileResult.Completed
    assertEquals(0, firstReconcile.stagedScheduleCommands) // already had initial PENDING row
    assertEquals(
      ReminderScheduleState.PENDING_SYNC,
      db.reminderDao().getTaskReminderById(reminder.id)!!.scheduleState,
    )

    // Second reconcile while active PENDING row exists must NOT insert duplicate outbox rows
    val secondReconcile = container.reconcileRemindersNow("dedupe") as ReconcileResult.Completed
    assertEquals(0, secondReconcile.stagedScheduleCommands)
    val activeRows =
      db.alarmSyncOutboxDao().getAllOrdered().filter {
        it.reminderId == reminder.id &&
          it.action == OutboxAction.SCHEDULE_ALARM &&
          it.status == OutboxStatus.PENDING
      }
    assertEquals(1, activeRows.size)

    // Clear failure -> next reconcile schedules & updates to SCHEDULED_EXACT
    alarmGateway.scheduleFailure = null
    container.reconcileRemindersNow("recover_ok")
    assertEquals(
      ReminderScheduleState.SCHEDULED_EXACT,
      db.reminderDao().getTaskReminderById(reminder.id)!!.scheduleState,
    )
    assertFalse(db.alarmSyncOutboxDao().hasActiveScheduleCommandForRevision(reminder.id, com.example.data.local.entity.ReminderOwnerType.TASK, reminder.scheduleRevision))
  }

  @Test
  fun workManagerOutboxDispatchScheduler_enqueuesUniqueDeferredWork() {
    runCatching {
      WorkManager.initialize(context, Configuration.Builder().build())
    }
    val scheduler = WorkManagerOutboxDispatchScheduler(context)
    scheduler.enqueueDeferredDispatch("unit_test_retry")

    val workInfos =
      WorkManager.getInstance(context)
        .getWorkInfosForUniqueWork(WorkManagerOutboxDispatchScheduler.UNIQUE_WORK_NAME)
        .get()
    assertTrue(workInfos.isNotEmpty())
  }
}
