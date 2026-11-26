package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.UserManager
import androidx.test.core.app.ApplicationProvider
import com.example.core.reminder.AndroidSystemAlarmGateway
import com.example.core.reminder.AndroidSystemNotificationGateway
import com.example.core.reminder.DeliveryExecutionOutcome
import com.example.core.reminder.ReconcileResult
import com.example.core.reminder.ReminderIntentExtras
import com.example.data.local.db.PendingIntentIdentitySnapshot
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.entity.DeliveryState
import com.example.data.local.entity.ReminderOwnerType
import com.example.data.local.entity.ReminderScheduleState
import com.example.domain.task.TaskDomainResult
import com.example.domain.task.TaskInput
import com.example.domain.task.TaskReminderResult
import com.example.reminder.AlarmReceiver
import com.example.reminder.SystemReconcileReceiver
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.atomic.AtomicBoolean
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Unit4A2NotificationRecoveryAndPermissionTest {

  private lateinit var context: Context
  private lateinit var db: YawmiDatabase
  private lateinit var clock: Unit4A2TestClock
  private lateinit var alarmGateway: RecordingAlarmGateway
  private lateinit var notificationGateway: RecordingNotificationGateway

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = YawmiDatabase.inMemory(context)
    clock = Unit4A2TestClock(date = LocalDate.of(2026, 11, 25), time = LocalTime.of(9, 0))
    alarmGateway = RecordingAlarmGateway()
    notificationGateway = RecordingNotificationGateway()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun alarmReceiver_firesActiveReminder_postsNotificationWithTagId_andMarksConsumed() =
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
          TaskInput(
            title = "Team Standup",
            description = "Share progress",
            scheduledDate = "2026-11-25",
            startTime = "10:00",
          )
        ) as TaskDomainResult.Success)
          .value
      val reminder =
        (container.taskReminderUseCases.createRelativeReminder(task.id, 15)
          as TaskReminderResult.Success)
          .value

      container.alarmOutboxDispatcher.dispatchPending("dispatch")
      val outbox = db.alarmSyncOutboxDao().getAllOrdered().first()
      val fireIntent = AndroidSystemAlarmGateway(context).buildIntent(outbox)

      // Advance clock to trigger time 09:45
      clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(9, 45))
      AlarmReceiver().processIntent(container, fireIntent)

      assertEquals(1, notificationGateway.postedHistory.size)
      val posted = notificationGateway.postedHistory.single()
      assertEquals(
        PendingIntentIdentitySnapshot.buildNotificationTag(ReminderOwnerType.TASK, reminder.id),
        posted.tag,
      )
      assertEquals(PendingIntentIdentitySnapshot.DEFAULT_NOTIFICATION_ID, posted.id)
      assertEquals("Team Standup", posted.payload.title)
      assertFalse(posted.payload.onlyAlertOnce)

      val updatedReminder = db.reminderDao().getTaskReminderById(reminder.id)!!
      assertEquals(ReminderScheduleState.CONSUMED, updatedReminder.scheduleState)
      assertFalse(updatedReminder.isEnabled)

      val deliveries = db.reminderDeliveryDao().observeTaskDeliveries(reminder.id).first()
      assertEquals(1, deliveries.size)
      assertEquals(DeliveryState.POSTED_TO_SYSTEM, deliveries.single().state)
    }

  @Test
  fun crashAfterNotifyBeforeCommit_recoversViaActiveNotificationsWithoutDuplicateAlert() =
    runBlocking {
      val crashFlag = AtomicBoolean(true)
      val container =
        createTestAppContainer(
          context = context,
          db = db,
          clock = clock,
          alarmGateway = alarmGateway,
          notificationGateway = notificationGateway,
          onAfterNotifyBeforeCommit = {
            if (crashFlag.getAndSet(false)) {
              throw SimulatedCrashException("Crash between notify() and Room commit")
            }
          },
        )
      val task =
        (container.taskUseCases.createTask(
          TaskInput(title = "Recoverable Alert", scheduledDate = "2026-11-25", startTime = "10:00")
        ) as TaskDomainResult.Success)
          .value
      val reminder =
        (container.taskReminderUseCases.createExplicitReminder(task.id, "09:30")
          as TaskReminderResult.Success)
          .value

      clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(9, 30))
      val crashed =
        runCatching {
          container.notificationDeliveryEngine.deliverTaskReminder(
            reminderId = reminder.id,
            expectedRevision = reminder.scheduleRevision,
          )
        }
      assertTrue(crashed.isFailure)

      // Notification was posted to OS, but Room still sees PENDING delivery & enabled reminder
      assertEquals(1, notificationGateway.postedHistory.size)
      assertEquals(1, notificationGateway.activeNotifications.size)
      val preRecoveryDelivery =
        db.reminderDeliveryDao().observeTaskDeliveries(reminder.id).first().single()
      assertEquals(DeliveryState.PENDING, preRecoveryDelivery.state)

      // Recovery sees active notification in OS -> commits POSTED_TO_SYSTEM without re-notifying
      val recoveredCount = container.notificationDeliveryEngine.recoverPendingDeliveries()
      assertEquals(1, recoveredCount)
      assertEquals(1, notificationGateway.postedHistory.size)

      val finalDelivery =
        db.reminderDeliveryDao().observeTaskDeliveries(reminder.id).first().single()
      assertEquals(DeliveryState.POSTED_TO_SYSTEM, finalDelivery.state)
      val finalReminder = db.reminderDao().getTaskReminderById(reminder.id)!!
      assertEquals(ReminderScheduleState.CONSUMED, finalReminder.scheduleState)
      assertFalse(finalReminder.isEnabled)
    }

  @Test
  fun failedRetryableDelivery_recoversWithSetOnlyAlertOnceTrue() = runBlocking {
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
        TaskInput(title = "Retry Alert", scheduledDate = "2026-11-25", startTime = "10:00")
      ) as TaskDomainResult.Success)
        .value
    val reminder =
      (container.taskReminderUseCases.createExplicitReminder(task.id, "09:30")
        as TaskReminderResult.Success)
        .value

    clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(9, 30))
    notificationGateway.notifyFailure = IllegalStateException("NotificationManagerService busy")
    val firstOutcome =
      container.notificationDeliveryEngine.deliverTaskReminder(
        reminderId = reminder.id,
        expectedRevision = reminder.scheduleRevision,
      )
    assertTrue(firstOutcome is DeliveryExecutionOutcome.RetryableFailure)
    val retryDelivery = db.reminderDeliveryDao().observeTaskDeliveries(reminder.id).first().single()
    assertEquals(DeliveryState.FAILED_RETRYABLE, retryDelivery.state)
    assertEquals(1, retryDelivery.attemptCount)

    notificationGateway.notifyFailure = null
    val recovered = container.notificationDeliveryEngine.recoverPendingDeliveries()
    assertEquals(1, recovered)
    assertEquals(1, notificationGateway.postedHistory.size)
    assertTrue(notificationGateway.postedHistory.single().payload.onlyAlertOnce)
    val finalDelivery = db.reminderDeliveryDao().observeTaskDeliveries(reminder.id).first().single()
    assertEquals(DeliveryState.POSTED_TO_SYSTEM, finalDelivery.state)
    assertEquals(2, finalDelivery.attemptCount)
  }

  @Test
  fun postNotificationsDeniedAndChannelDisabled_mapToSuppressedStatesUsingRealGateway() =
    runBlocking {
      val app = context.applicationContext as Application
      val shadowApp = Shadows.shadowOf(app)
      val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val realGateway = AndroidSystemNotificationGateway(context)

      val container =
        createTestAppContainer(
          context = context,
          db = db,
          clock = clock,
          alarmGateway = alarmGateway,
          notificationGateway = realGateway,
        )

      val task =
        (container.taskUseCases.createTask(
          TaskInput(title = "Permission Test", scheduledDate = "2026-11-25", startTime = "12:00")
        ) as TaskDomainResult.Success)
          .value

      // 1. Deny POST_NOTIFICATIONS on API 36
      shadowApp.denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
      val rPerm =
        (container.taskReminderUseCases.createExplicitReminder(task.id, "10:00")
          as TaskReminderResult.Success)
          .value
      clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(10, 0))
      val permOutcome =
        container.notificationDeliveryEngine.deliverTaskReminder(rPerm.id, rPerm.scheduleRevision)
      assertTrue(permOutcome is DeliveryExecutionOutcome.SuppressedPermission)
      assertEquals(
        DeliveryState.SUPPRESSED_PERMISSION,
        db.reminderDeliveryDao().observeTaskDeliveries(rPerm.id).first().single().state,
      )
      assertEquals(
        ReminderScheduleState.CONSUMED,
        db.reminderDao().getTaskReminderById(rPerm.id)!!.scheduleState,
      )

      // 2. Grant POST_NOTIFICATIONS, disable NotificationChannel importance = IMPORTANCE_NONE
      shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
      notificationManager.createNotificationChannel(
        NotificationChannel(
          AndroidSystemNotificationGateway.CHANNEL_ID,
          "Reminders",
          NotificationManager.IMPORTANCE_NONE,
        )
      )
      val rChan =
        (container.taskReminderUseCases.createExplicitReminder(task.id, "11:00")
          as TaskReminderResult.Success)
          .value
      clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(11, 0))
      val chanOutcome =
        container.notificationDeliveryEngine.deliverTaskReminder(rChan.id, rChan.scheduleRevision)
      assertTrue(chanOutcome is DeliveryExecutionOutcome.SuppressedChannel)
      assertEquals(
        DeliveryState.SUPPRESSED_CHANNEL,
        db.reminderDeliveryDao().observeTaskDeliveries(rChan.id).first().single().state,
      )
      assertEquals(0, notificationManager.activeNotifications.size)
    }

  @Test
  fun graceWindowExpiryClockRollbackRevisionMismatchAndCompletedTask_behaveDeterministically() =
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
          TaskInput(title = "Timing Task", scheduledDate = "2026-11-25", startTime = "14:00")
        ) as TaskDomainResult.Success)
          .value

      // 1. Within 15-minute grace window (10 min late) -> fires immediately
      val rGrace =
        (container.taskReminderUseCases.createExplicitReminder(task.id, "10:00")
          as TaskReminderResult.Success)
          .value
      clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(10, 10))
      val graceOutcome =
        container.notificationDeliveryEngine.deliverTaskReminder(rGrace.id, rGrace.scheduleRevision)
      assertTrue(graceOutcome is DeliveryExecutionOutcome.Posted)

      // 2. Missed > 15-minute grace window (16 min late) -> EXPIRED, never notifies
      val rExpired =
        (container.taskReminderUseCases.createExplicitReminder(task.id, "10:00")
          as TaskReminderResult.Success)
          .value
      clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(10, 16))
      val expiredOutcome =
        container.notificationDeliveryEngine.deliverTaskReminder(
          rExpired.id,
          rExpired.scheduleRevision,
        )
      assertTrue(expiredOutcome is DeliveryExecutionOutcome.Expired)
      assertEquals(
        DeliveryState.EXPIRED,
        db.reminderDeliveryDao().observeTaskDeliveries(rExpired.id).first().single().state,
      )
      assertEquals(1, notificationGateway.postedHistory.size)

      // 3. Premature clock rollback (>5 min early) -> does NOT fire early, re-stages PENDING_SYNC
      val rRollback =
        (container.taskReminderUseCases.createExplicitReminder(task.id, "12:00")
          as TaskReminderResult.Success)
          .value
      container.alarmOutboxDispatcher.dispatchPending("schedule-rollback")
      clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(11, 30))
      val rollbackOutcome =
        container.notificationDeliveryEngine.deliverTaskReminder(
          rRollback.id,
          rRollback.scheduleRevision,
        )
      assertEquals(DeliveryExecutionOutcome.RescheduledPremature, rollbackOutcome)
      assertEquals(
        ReminderScheduleState.PENDING_SYNC,
        db.reminderDao().getTaskReminderById(rRollback.id)!!.scheduleState,
      )
      assertEquals(1, notificationGateway.postedHistory.size)

      // 4. Stale revision & completed task -> ignored
      val staleRevisionIntent =
        Intent(PendingIntentIdentitySnapshot.ACTION_FIRE_REMINDER).apply {
          putExtra(ReminderIntentExtras.EXTRA_REMINDER_ID, rRollback.id)
          putExtra(ReminderIntentExtras.EXTRA_OWNER_TYPE, ReminderOwnerType.TASK.name)
          putExtra(ReminderIntentExtras.EXTRA_SCHEDULE_REVISION, 99L)
        }
      val staleOutcome = container.notificationDeliveryEngine.handleAlarmBroadcast(staleRevisionIntent)
      assertTrue(staleOutcome is DeliveryExecutionOutcome.Stale)

      container.taskUseCases.completeTask(task.id)
      clock.setDateTime(LocalDate.of(2026, 11, 25), LocalTime.of(12, 0))
      val completedOutcome =
        container.notificationDeliveryEngine.deliverTaskReminder(rRollback.id, null)
      assertTrue(completedOutcome is DeliveryExecutionOutcome.Stale)
      assertEquals(1, notificationGateway.postedHistory.size)
    }

  @Test
  fun directBootUserLocked_skipsReconcilerAndReceiversSafely() = runBlocking {
    val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    val shadowUserManager = Shadows.shadowOf(userManager)
    shadowUserManager.setUserUnlocked(false)

    val container =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
      )

    val result = container.reconcileRemindersNow("boot_locked")
    assertEquals(ReconcileResult.SkippedUserLocked, result)

    // Receivers return cleanly without throwing when user is locked
    AlarmReceiver()
      .onReceive(context, Intent(PendingIntentIdentitySnapshot.ACTION_FIRE_REMINDER))
    SystemReconcileReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))

    shadowUserManager.setUserUnlocked(true)
    val unlockedResult = container.reconcileRemindersNow("user_unlocked")
    assertTrue(unlockedResult is ReconcileResult.Completed)
  }
}
