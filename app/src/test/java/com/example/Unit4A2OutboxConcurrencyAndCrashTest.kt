package com.example

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.reminder.AndroidSystemAlarmGateway
import com.example.core.reminder.DispatcherTestHooks
import com.example.data.local.db.PendingIntentIdentitySnapshot
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.db.YawmiMetadataKeys
import com.example.data.local.entity.OutboxAction
import com.example.data.local.entity.OutboxStatus
import com.example.data.local.entity.ReminderOwnerType
import com.example.data.local.entity.ReminderScheduleState
import com.example.domain.task.TaskDomainResult
import com.example.domain.task.TaskInput
import com.example.domain.task.TaskReminderResult
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Unit4A2OutboxConcurrencyAndCrashTest {

  private lateinit var context: Context
  private lateinit var db: YawmiDatabase
  private lateinit var clock: Unit4A2TestClock
  private lateinit var alarmGateway: RecordingAlarmGateway
  private lateinit var notificationGateway: RecordingNotificationGateway
  private lateinit var dispatchScheduler: RecordingDispatchScheduler

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = YawmiDatabase.inMemory(context)
    clock = Unit4A2TestClock(date = LocalDate.of(2026, 11, 25), time = LocalTime.of(9, 0))
    alarmGateway = RecordingAlarmGateway()
    notificationGateway = RecordingNotificationGateway()
    dispatchScheduler = RecordingDispatchScheduler()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun leaseAcquisition_blocksConcurrentWorkerAndIncrementsGenerationMonotonically() = runBlocking {
    val enteredExternal = CompletableDeferred<Unit>()
    val allowFinish = CompletableDeferred<Unit>()

    val hookContainer =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
        dispatchScheduler = dispatchScheduler,
        dispatcherTestHooks =
          DispatcherTestHooks(
            onAfterPreFenceBeforeExternal = { _, _ ->
              enteredExternal.complete(Unit)
              allowFinish.await()
            }
          ),
      )

    val task =
      (hookContainer.taskUseCases.createTask(
        TaskInput(title = "Task A", scheduledDate = "2026-11-25", startTime = "12:00")
      ) as TaskDomainResult.Success)
        .value
    (hookContainer.taskReminderUseCases.createRelativeReminder(task.id, 15)
      as TaskReminderResult.Success)

    val workerA =
      async(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
        hookContainer.alarmOutboxDispatcher.dispatchPending(ownerId = "worker-A")
      }
    enteredExternal.await()

    val blockedSummary = hookContainer.dispatchOutboxNow(reason = "concurrent_attempt")
    assertFalse(blockedSummary.acquiredLease)
    assertEquals(1L, blockedSummary.leaseGeneration)
    assertTrue(blockedSummary.shouldScheduleRetry)
    assertTrue(dispatchScheduler.enqueuedReasons.contains("concurrent_attempt"))

    allowFinish.complete(Unit)
    val summaryA = workerA.await()
    assertTrue(summaryA.acquiredLease)
    assertEquals(1L, summaryA.leaseGeneration)
    assertEquals(1, summaryA.succeededCount)

    val secondSummary =
      hookContainer.alarmOutboxDispatcher.dispatchPending(ownerId = "worker-B")
    assertTrue(secondSummary.acquiredLease)
    assertEquals(2L, secondSummary.leaseGeneration)
    assertEquals(0, secondSummary.processedCount)
    assertEquals(
      "2",
      db.appMetadataDao().getValue(YawmiMetadataKeys.DISPATCHER_LEASE_GENERATION),
    )
  }

  @Test
  fun crashAfterClaimAndAfterExternal_recoversExpiredClaimsInSeqOrder() = runBlocking {
    val shouldCrashOnClaim = AtomicBoolean(true)
    val crashAfterClaimContainer =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
        dispatcherTestHooks =
          DispatcherTestHooks(
            onAfterClaimBeforePreFence = { _, _ ->
              if (shouldCrashOnClaim.getAndSet(false)) {
                throw SimulatedCrashException("Simulated kill right after CLAIM")
              }
            }
          ),
      )

    val task =
      (crashAfterClaimContainer.taskUseCases.createTask(
        TaskInput(title = "Seq Task", scheduledDate = "2026-11-25", startTime = "14:00")
      ) as TaskDomainResult.Success)
        .value
    val r1 =
      (crashAfterClaimContainer.taskReminderUseCases.createRelativeReminder(task.id, 15)
        as TaskReminderResult.Success)
        .value
    val r2 =
      (crashAfterClaimContainer.taskReminderUseCases.createExplicitReminder(task.id, "15:30")
        as TaskReminderResult.Success)
        .value

    val crashed =
      runCatching { crashAfterClaimContainer.alarmOutboxDispatcher.dispatchPending("worker-1") }
    assertTrue(crashed.isFailure)

    // First entry was left CLAIMED, neither reminder was prematurely marked SCHEDULED_*
    val rowsAfterCrash = db.alarmSyncOutboxDao().getAllOrdered()
    assertEquals(2, rowsAfterCrash.size)
    assertEquals(OutboxStatus.CLAIMED, rowsAfterCrash[0].status)
    assertEquals(OutboxStatus.PENDING, rowsAfterCrash[1].status)
    assertEquals(
      ReminderScheduleState.PENDING_SYNC,
      db.reminderDao().getTaskReminderById(r1.id)!!.scheduleState,
    )

    // Advance past lease TTL so next worker recovers expired CLAIMED row cleanly
    clock.advanceMillis(40_000L)

    val shouldCrashAfterExternal = AtomicBoolean(true)
    val crashAfterExternalContainer =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
        dispatcherTestHooks =
          DispatcherTestHooks(
            onAfterExternalBeforeCommit = { entry, _ ->
              if (entry.reminderId == r2.id && shouldCrashAfterExternal.getAndSet(false)) {
                throw SimulatedCrashException("Simulated kill after AlarmManager call before CAS")
              }
            }
          ),
      )

    val partialCrash =
      runCatching { crashAfterExternalContainer.alarmOutboxDispatcher.dispatchPending("worker-2") }
    assertTrue(partialCrash.isFailure)
    assertEquals(
      ReminderScheduleState.SCHEDULED_EXACT,
      db.reminderDao().getTaskReminderById(r1.id)!!.scheduleState,
    )
    assertEquals(
      ReminderScheduleState.PENDING_SYNC,
      db.reminderDao().getTaskReminderById(r2.id)!!.scheduleState,
    )

    clock.advanceMillis(40_000L)
    val cleanContainer =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
      )
    val recoverySummary = cleanContainer.alarmOutboxDispatcher.dispatchPending("worker-3")
    assertTrue(recoverySummary.acquiredLease)
    assertTrue(recoverySummary.recoveredExpiredClaims >= 1)
    assertEquals(1, recoverySummary.succeededCount)

    val finalOutbox = db.alarmSyncOutboxDao().getAllOrdered()
    assertTrue(finalOutbox.all { it.status == OutboxStatus.SUCCEEDED })
    assertTrue(finalOutbox[0].seq < finalOutbox[1].seq)
    assertEquals(
      ReminderScheduleState.SCHEDULED_EXACT,
      db.reminderDao().getTaskReminderById(r2.id)!!.scheduleState,
    )
  }

  @Test
  fun fencedCasCommit_preventsStaleWorkerFromOverwritingNewerGenerationOrRevision() = runBlocking {
    val slowPausedBeforeCommit = CompletableDeferred<Unit>()
    val resumeSlowWorker = CompletableDeferred<Unit>()
    val hookTriggered = AtomicBoolean(false)

    val slowContainer =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
        dispatcherTestHooks =
          DispatcherTestHooks(
            onAfterExternalBeforeCommit = { _, gen ->
              if (gen == 1L && !hookTriggered.getAndSet(true)) {
                slowPausedBeforeCommit.complete(Unit)
                resumeSlowWorker.await()
              }
            }
          ),
      )

    val task =
      (slowContainer.taskUseCases.createTask(
        TaskInput(title = "Fenced Task", scheduledDate = "2026-11-25", startTime = "13:00")
      ) as TaskDomainResult.Success)
        .value
    val reminderRev1 =
      (slowContainer.taskReminderUseCases.createExplicitReminder(task.id, "12:00")
        as TaskReminderResult.Success)
        .value
    val staleOutboxId = db.alarmSyncOutboxDao().getAllOrdered().first().id

    val slowJob =
      async(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
        slowContainer.alarmOutboxDispatcher.dispatchPending(ownerId = "slow-worker")
      }
    slowPausedBeforeCommit.await()

    // Lease expires and user edits reminder -> rev 2 + new outbox commands
    clock.advanceMillis(45_000L)
    val fastContainer =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
      )
    val reminderRev2 =
      (fastContainer.taskReminderUseCases.updateExplicitReminderTime(
        taskId = task.id,
        reminderId = reminderRev1.id,
        triggerTime = "15:00",
      ) as TaskReminderResult.Success)
        .value
    assertEquals(2L, reminderRev2.scheduleRevision)

    val fastSummary = fastContainer.alarmOutboxDispatcher.dispatchPending(ownerId = "fast-worker")
    assertTrue(fastSummary.acquiredLease)
    assertEquals(2L, fastSummary.leaseGeneration)
    assertEquals(
      ReminderScheduleState.SCHEDULED_EXACT,
      db.reminderDao().getTaskReminderById(reminderRev1.id)!!.scheduleState,
    )

    // Now resume slow worker (gen 1) — it MUST be fenced out!
    resumeSlowWorker.complete(Unit)
    val slowSummary = slowJob.await()
    assertEquals(1, slowSummary.fencedOutCount)
    assertEquals(0, slowSummary.succeededCount)

    // Reminder stays at rev 2 SCHEDULED_EXACT and stale outbox entry is NOT marked SUCCEEDED by worker 1
    val latestReminder = db.reminderDao().getTaskReminderById(reminderRev1.id)!!
    assertEquals(2L, latestReminder.scheduleRevision)
    assertEquals(ReminderScheduleState.SCHEDULED_EXACT, latestReminder.scheduleState)
    val staleRow = db.alarmSyncOutboxDao().getById(staleOutboxId)!!
    assertFalse(staleRow.status == OutboxStatus.SUCCEEDED && staleRow.claimedLeaseGeneration == 1L)
  }

  @Test
  fun pendingIntentIdentity_matchesBetweenScheduleAndCancel_andCancelsRealSystemAlarm() =
    runBlocking {
      val gateway = AndroidSystemAlarmGateway(context)
      val container =
        createTestAppContainer(
          context = context,
          db = db,
          clock = clock,
          alarmGateway = gateway,
          notificationGateway = notificationGateway,
        )

      val task =
        (container.taskUseCases.createTask(
          TaskInput(title = "PI Parity", scheduledDate = "2026-11-25", startTime = "16:00")
        ) as TaskDomainResult.Success)
          .value
      val reminder =
        (container.taskReminderUseCases.createExplicitReminder(task.id, "15:30")
          as TaskReminderResult.Success)
          .value

      container.alarmOutboxDispatcher.dispatchPending("pi-worker-1")
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
      val shadowAlarmManager = Shadows.shadowOf(alarmManager)
      val scheduledAlarm = shadowAlarmManager.peekNextScheduledAlarm()
      assertNotNull(scheduledAlarm)

      val scheduleOutbox =
        db.alarmSyncOutboxDao().getAllOrdered().first { it.action == OutboxAction.SCHEDULE_ALARM }
      val expectedTriggerMs =
        ZonedDateTime.of(2026, 11, 25, 15, 30, 0, 0, clock.zoneId()).toInstant().toEpochMilli()
      assertEquals(expectedTriggerMs, scheduledAlarm!!.triggerAtTime)

      container.taskReminderUseCases.setReminderEnabled(task.id, reminder.id, enabled = false)
      val cancelOutbox =
        db.alarmSyncOutboxDao().getAllOrdered().first { it.action == OutboxAction.CANCEL_ALARM }

      assertEquals(scheduleOutbox.requestCode, cancelOutbox.requestCode)
      assertEquals(PendingIntentIdentitySnapshot.DEFAULT_RECEIVER_COMPONENT, scheduleOutbox.component)
      assertEquals(scheduleOutbox.component, cancelOutbox.component)
      assertEquals(scheduleOutbox.dataUri, cancelOutbox.dataUri)
      assertEquals(scheduleOutbox.actionName, cancelOutbox.actionName)

      val scheduleIntent = gateway.buildIntent(scheduleOutbox)
      val cancelIntent = gateway.buildIntent(cancelOutbox)
      assertTrue(scheduleIntent.filterEquals(cancelIntent))

      container.alarmOutboxDispatcher.dispatchPending("pi-worker-2")
      assertNull(shadowAlarmManager.peekNextScheduledAlarm())
      assertEquals(
        ReminderScheduleState.PAUSED,
        db.reminderDao().getTaskReminderById(reminder.id)!!.scheduleState,
      )
    }

  @Test
  fun exactAlarmPermissionDeniedOrSecurityException_fallsBackToInexactScheduleState() = runBlocking {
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
        TaskInput(title = "Fallback Task", scheduledDate = "2026-11-25", startTime = "17:00")
      ) as TaskDomainResult.Success)
        .value

    // Case 1: canScheduleExactAlarms() == false
    alarmGateway.exactAllowed = false
    val r1 =
      (container.taskReminderUseCases.createExplicitReminder(task.id, "16:00")
        as TaskReminderResult.Success)
        .value
    val s1 = container.alarmOutboxDispatcher.dispatchPending("inexact-worker-1")
    assertEquals(1, s1.succeededCount)
    assertEquals(
      ReminderScheduleState.SCHEDULED_INEXACT,
      db.reminderDao().getTaskReminderById(r1.id)!!.scheduleState,
    )
    assertFalse(alarmGateway.scheduledCalls.last().exact)

    // Case 2: canScheduleExactAlarms() == true, SecurityException thrown at runtime
    alarmGateway.exactAllowed = true
    alarmGateway.throwSecurityOnExact = true
    val r2 =
      (container.taskReminderUseCases.createExplicitReminder(task.id, "16:30")
        as TaskReminderResult.Success)
        .value
    val s2 = container.alarmOutboxDispatcher.dispatchPending("inexact-worker-2")
    assertEquals(1, s2.succeededCount)
    assertEquals(
      ReminderScheduleState.SCHEDULED_INEXACT,
      db.reminderDao().getTaskReminderById(r2.id)!!.scheduleState,
    )
    assertFalse(alarmGateway.scheduledCalls.last().exact)
  }

  @Test
  fun retryableAndPermanentFailures_enforceMaxAttemptsAndTerminalReminderState() = runBlocking {
    val container =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
        dispatchScheduler = dispatchScheduler,
      )

    val task =
      (container.taskUseCases.createTask(
        TaskInput(title = "Failure Handling", scheduledDate = "2026-11-25", startTime = "18:00")
      ) as TaskDomainResult.Success)
        .value
    val retryReminder =
      (container.taskReminderUseCases.createExplicitReminder(task.id, "17:30")
        as TaskReminderResult.Success)
        .value

    // Transient failures 1..4 keep outbox PENDING & reminder PENDING_SYNC
    alarmGateway.scheduleFailure = IllegalStateException("Transient IPC failure")
    for (attempt in 1..4) {
      val summary = container.dispatchOutboxNow("retry-$attempt")
      assertEquals(1, summary.retryableFailureCount)
      assertTrue(summary.shouldScheduleRetry)
      val outbox = db.alarmSyncOutboxDao().getAllOrdered().first { it.reminderId == retryReminder.id }
      assertEquals(OutboxStatus.PENDING, outbox.status)
      assertEquals(attempt, outbox.attemptCount)
      assertEquals(
        ReminderScheduleState.PENDING_SYNC,
        db.reminderDao().getTaskReminderById(retryReminder.id)!!.scheduleState,
      )
    }

    // Attempt 5 exhausts MAX_RETRY_ATTEMPTS -> FAILED_PERMANENT
    val finalRetrySummary = container.dispatchOutboxNow("retry-5")
    assertEquals(1, finalRetrySummary.permanentFailureCount)
    val exhaustedRow =
      db.alarmSyncOutboxDao().getAllOrdered().first { it.reminderId == retryReminder.id }
    assertEquals(OutboxStatus.FAILED_PERMANENT, exhaustedRow.status)
    assertEquals(5, exhaustedRow.attemptCount)
    assertEquals(
      ReminderScheduleState.FAILED_PERMANENT,
      db.reminderDao().getTaskReminderById(retryReminder.id)!!.scheduleState,
    )

    // Immediate permanent failure (IllegalArgumentException)
    alarmGateway.scheduleFailure = IllegalArgumentException("Malformed PendingIntent")
    val permReminder =
      (container.taskReminderUseCases.createExplicitReminder(task.id, "17:45")
        as TaskReminderResult.Success)
        .value
    val permSummary = container.dispatchOutboxNow("perm-fail")
    assertEquals(1, permSummary.permanentFailureCount)
    assertEquals(
      OutboxStatus.FAILED_PERMANENT,
      db.alarmSyncOutboxDao().getAllOrdered().first { it.reminderId == permReminder.id }.status,
    )
    assertEquals(
      ReminderScheduleState.FAILED_PERMANENT,
      db.reminderDao().getTaskReminderById(permReminder.id)!!.scheduleState,
    )
    assertEquals(ReminderOwnerType.TASK, exhaustedRow.ownerType)
  }
}
