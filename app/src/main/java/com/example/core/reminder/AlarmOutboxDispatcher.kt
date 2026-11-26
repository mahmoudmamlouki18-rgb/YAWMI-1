package com.example.core.reminder

import androidx.room.withTransaction
import com.example.core.time.LocalClock
import com.example.data.local.dao.AlarmSyncOutboxDao
import com.example.data.local.dao.AppMetadataDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.dao.ReminderDeliveryDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.db.PendingIntentIdentitySnapshot
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.db.YawmiMetadataKeys
import com.example.data.local.entity.AlarmSyncOutboxEntity
import com.example.data.local.entity.AppMetadataEntity
import com.example.data.local.entity.DeliveryState
import com.example.data.local.entity.OutboxAction
import com.example.data.local.entity.OutboxStatus
import com.example.data.local.entity.ReminderOwnerType
import com.example.data.local.entity.ReminderScheduleState
import com.example.data.local.entity.TaskReminderDeliveryEntity
import com.example.domain.task.ReminderTriggerCalculator
import com.example.domain.task.ScheduleTimingDecision
import com.example.domain.task.TaskReminderRules
import java.util.UUID

data class DispatcherTestHooks(
  val onAfterClaimBeforePreFence: (suspend (AlarmSyncOutboxEntity, Long) -> Unit)? = null,
  val onAfterPreFenceBeforeExternal: (suspend (AlarmSyncOutboxEntity, Long) -> Unit)? = null,
  val onAfterExternalBeforeCommit: (suspend (AlarmSyncOutboxEntity, Long) -> Unit)? = null,
)

data class DispatchRunSummary(
  val acquiredLease: Boolean,
  val leaseGeneration: Long,
  val recoveredExpiredClaims: Int = 0,
  val processedCount: Int = 0,
  val succeededCount: Int = 0,
  val supersededCount: Int = 0,
  val retryableFailureCount: Int = 0,
  val permanentFailureCount: Int = 0,
  val fencedOutCount: Int = 0,
) {
  val shouldScheduleRetry: Boolean
    get() = !acquiredLease || retryableFailureCount > 0 || fencedOutCount > 0
}

private sealed interface PreDispatchFenceDecision {
  data class ExecuteScheduleAlarm(val triggerAtEpochMs: Long) : PreDispatchFenceDecision

  data object ExecuteImmediateGraceDelivery : PreDispatchFenceDecision

  data object ExecuteCancelAlarm : PreDispatchFenceDecision

  data object ExecuteCancelNotification : PreDispatchFenceDecision

  data class AlreadyHandledTerminal(val newOutboxStatus: OutboxStatus, val reason: String) :
    PreDispatchFenceDecision

  data object FencedOut : PreDispatchFenceDecision
}

private sealed interface ExternalExecutionResult {
  data class ScheduleSucceeded(val scheduleState: ReminderScheduleState) : ExternalExecutionResult

  data object CancelSucceeded : ExternalExecutionResult

  data class GraceDeliveryCompleted(val outcome: DeliveryExecutionOutcome) : ExternalExecutionResult

  data class RetryableError(val reason: String) : ExternalExecutionResult

  data class PermanentError(val reason: String) : ExternalExecutionResult
}

class AlarmOutboxDispatcher(
  private val database: YawmiDatabase,
  private val appMetadataDao: AppMetadataDao,
  private val outboxDao: AlarmSyncOutboxDao,
  private val reminderDao: ReminderDao,
  private val taskDao: TaskDao,
  private val deliveryDao: ReminderDeliveryDao,
  private val alarmScheduler: AlarmManagerScheduler,
  private val notificationGateway: SystemNotificationGateway,
  private val notificationDeliveryEngine: NotificationDeliveryEngine,
  private val localClock: LocalClock,
  private val idGenerator: () -> String = { UUID.randomUUID().toString() },
  private val defaultLeaseTtlMs: Long = DEFAULT_LEASE_TTL_MS,
  private val testHooks: DispatcherTestHooks = DispatcherTestHooks(),
) {

  suspend fun dispatchPending(
    ownerId: String = "worker-${idGenerator()}",
    leaseTtlMs: Long = defaultLeaseTtlMs,
    maxBatchSize: Int = 50,
  ): DispatchRunSummary {
    val acquisition = acquireLeaseAndRecoverExpiredClaims(ownerId = ownerId, leaseTtlMs = leaseTtlMs)
    if (!acquisition.acquired) {
      return DispatchRunSummary(
        acquiredLease = false,
        leaseGeneration = acquisition.generation,
      )
    }

    val leaseGeneration = acquisition.generation
    val attemptedIds = mutableSetOf<String>()
    var processedCount = 0
    var succeededCount = 0
    var supersededCount = 0
    var retryableCount = 0
    var permanentCount = 0
    var fencedOutCount = 0

    try {
      while (processedCount < maxBatchSize) {
        val claimedEntry =
          claimNextPendingEntry(
            leaseGeneration = leaseGeneration,
            excludeIds = attemptedIds,
          ) ?: break
        attemptedIds += claimedEntry.id
        processedCount++

        testHooks.onAfterClaimBeforePreFence?.invoke(claimedEntry, leaseGeneration)

        val fenceDecision =
          evaluatePreDispatchFence(
            entryId = claimedEntry.id,
            leaseGeneration = leaseGeneration,
          )

        when (fenceDecision) {
          PreDispatchFenceDecision.FencedOut -> {
            fencedOutCount++
            break
          }

          is PreDispatchFenceDecision.AlreadyHandledTerminal -> {
            val committed =
              commitFencedTerminalStatus(
                entry = claimedEntry,
                expectedLeaseGeneration = leaseGeneration,
                newStatus = fenceDecision.newOutboxStatus,
                incrementAttempt = false,
                failureReason = fenceDecision.reason,
                scheduleStateToCommit = null,
              )
            if (!committed) {
              fencedOutCount++
              break
            }
            if (fenceDecision.newOutboxStatus == OutboxStatus.SUCCEEDED) {
              succeededCount++
            } else if (fenceDecision.newOutboxStatus == OutboxStatus.SUPERSEDED) {
              supersededCount++
            } else if (fenceDecision.newOutboxStatus == OutboxStatus.FAILED_PERMANENT) {
              permanentCount++
            }
          }

          is PreDispatchFenceDecision.ExecuteScheduleAlarm,
          PreDispatchFenceDecision.ExecuteImmediateGraceDelivery,
          PreDispatchFenceDecision.ExecuteCancelAlarm,
          PreDispatchFenceDecision.ExecuteCancelNotification -> {
            testHooks.onAfterPreFenceBeforeExternal?.invoke(claimedEntry, leaseGeneration)

            val externalResult =
              executeOutsideTransaction(
                entry = claimedEntry,
                decision = fenceDecision,
              )

            testHooks.onAfterExternalBeforeCommit?.invoke(claimedEntry, leaseGeneration)

            val commitOutcome =
              commitExternalResultWithFence(
                entry = claimedEntry,
                expectedLeaseGeneration = leaseGeneration,
                externalResult = externalResult,
              )
            when (commitOutcome) {
              CommitOutcome.FENCED_OUT -> {
                fencedOutCount++
                break
              }
              CommitOutcome.SUCCEEDED -> succeededCount++
              CommitOutcome.SUPERSEDED -> supersededCount++
              CommitOutcome.RETRYABLE -> retryableCount++
              CommitOutcome.FAILED_PERMANENT -> permanentCount++
            }
          }
        }
      }
    } finally {
      releaseLeaseIfStillOwned(ownerId = ownerId, leaseGeneration = leaseGeneration)
    }

    return DispatchRunSummary(
      acquiredLease = true,
      leaseGeneration = leaseGeneration,
      recoveredExpiredClaims = acquisition.recoveredCount,
      processedCount = processedCount,
      succeededCount = succeededCount,
      supersededCount = supersededCount,
      retryableFailureCount = retryableCount,
      permanentFailureCount = permanentCount,
      fencedOutCount = fencedOutCount,
    )
  }

  private data class LeaseAcquisitionResult(
    val acquired: Boolean,
    val generation: Long,
    val recoveredCount: Int,
  )

  private enum class CommitOutcome {
    SUCCEEDED,
    SUPERSEDED,
    RETRYABLE,
    FAILED_PERMANENT,
    FENCED_OUT,
  }

  private suspend fun acquireLeaseAndRecoverExpiredClaims(
    ownerId: String,
    leaseTtlMs: Long,
  ): LeaseAcquisitionResult = database.withTransaction {
    val nowEpochMs = localClock.currentEpochMs()
    val currentOwner = appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_OWNER).orEmpty()
    val currentUntil =
      appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_UNTIL_EPOCH_MS)?.toLongOrNull() ?: 0L
    val currentGeneration =
      appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_GENERATION)?.toLongOrNull() ?: 0L

    if (currentOwner.isNotBlank() && currentUntil > nowEpochMs && currentOwner != ownerId) {
      return@withTransaction LeaseAcquisitionResult(
        acquired = false,
        generation = currentGeneration,
        recoveredCount = 0,
      )
    }

    val nextGeneration = currentGeneration + 1L
    val leaseUntil = nowEpochMs + leaseTtlMs.coerceAtLeast(1L)

    appMetadataDao.put(
      AppMetadataEntity(key = YawmiMetadataKeys.DISPATCHER_LEASE_OWNER, value = ownerId)
    )
    appMetadataDao.put(
      AppMetadataEntity(
        key = YawmiMetadataKeys.DISPATCHER_LEASE_UNTIL_EPOCH_MS,
        value = leaseUntil.toString(),
      )
    )
    appMetadataDao.put(
      AppMetadataEntity(
        key = YawmiMetadataKeys.DISPATCHER_LEASE_GENERATION,
        value = nextGeneration.toString(),
      )
    )

    val recovered =
      outboxDao.recoverExpiredClaims(
        activeGeneration = nextGeneration,
        staleBeforeEpochMs = nowEpochMs - leaseTtlMs.coerceAtLeast(1L),
      )

    LeaseAcquisitionResult(
      acquired = true,
      generation = nextGeneration,
      recoveredCount = recovered,
    )
  }

  private suspend fun claimNextPendingEntry(
    leaseGeneration: Long,
    excludeIds: Set<String> = emptySet(),
  ): AlarmSyncOutboxEntity? =
    database.withTransaction {
      if (!isLeaseValidLocked(leaseGeneration, localClock.currentEpochMs())) {
        return@withTransaction null
      }
      val candidates = outboxDao.getPendingOrdered(limit = 10 + excludeIds.size)
      for (candidate in candidates) {
        if (candidate.id in excludeIds) continue
        val claimedAt = localClock.currentEpochMs()
        val updated =
          outboxDao.claimPendingEntry(
            id = candidate.id,
            leaseGeneration = leaseGeneration,
            claimedAtEpochMs = claimedAt,
          )
        if (updated == 1) {
          return@withTransaction outboxDao.getById(candidate.id)
        }
      }
      null
    }

  private suspend fun evaluatePreDispatchFence(
    entryId: String,
    leaseGeneration: Long,
  ): PreDispatchFenceDecision = database.withTransaction {
    val nowEpochMs = localClock.currentEpochMs()
    if (!isLeaseValidLocked(leaseGeneration, nowEpochMs)) {
      return@withTransaction PreDispatchFenceDecision.FencedOut
    }

    val entry = outboxDao.getById(entryId) ?: return@withTransaction PreDispatchFenceDecision.FencedOut
    if (entry.status != OutboxStatus.CLAIMED || entry.claimedLeaseGeneration != leaseGeneration) {
      return@withTransaction PreDispatchFenceDecision.FencedOut
    }

    if (entry.ownerType != ReminderOwnerType.TASK) {
      return@withTransaction PreDispatchFenceDecision.AlreadyHandledTerminal(
        newOutboxStatus = OutboxStatus.FAILED_PERMANENT,
        reason = "ReminderOwnerType ${entry.ownerType} is deferred outside Unit 4A.2",
      )
    }

    val reminder = reminderDao.getTaskReminderById(entry.reminderId)

    when (entry.action) {
      OutboxAction.SCHEDULE_ALARM -> {
        if (reminder == null || !reminder.isEnabled) {
          return@withTransaction PreDispatchFenceDecision.AlreadyHandledTerminal(
            newOutboxStatus = OutboxStatus.SUPERSEDED,
            reason = "Reminder missing or disabled before dispatch",
          )
        }
        val expectedRev = entry.targetScheduleRevision
        if (expectedRev != null && reminder.scheduleRevision != expectedRev) {
          return@withTransaction PreDispatchFenceDecision.AlreadyHandledTerminal(
            newOutboxStatus = OutboxStatus.SUPERSEDED,
            reason = "Target revision $expectedRev superseded by ${reminder.scheduleRevision}",
          )
        }
        val task = taskDao.getById(reminder.taskId)
        if (task == null || !TaskReminderRules.isTaskActive(task.status)) {
          return@withTransaction PreDispatchFenceDecision.AlreadyHandledTerminal(
            newOutboxStatus = OutboxStatus.SUPERSEDED,
            reason = "Task missing or inactive",
          )
        }

        val terminalDelivery =
          deliveryDao.getTerminalDeliveryForRevision(reminder.id, reminder.scheduleRevision)
        if (terminalDelivery != null) {
          reminderDao.markTaskReminderTerminalIfRevisionMatches(
            reminderId = reminder.id,
            expectedRevision = reminder.scheduleRevision,
            scheduleState = ReminderScheduleState.CONSUMED,
            updatedAtEpochMs = nowEpochMs,
          )
          return@withTransaction PreDispatchFenceDecision.AlreadyHandledTerminal(
            newOutboxStatus = OutboxStatus.SUPERSEDED,
            reason = "Revision ${reminder.scheduleRevision} already reached terminal delivery",
          )
        }

        val timing =
          ReminderTriggerCalculator.evaluateForSchedule(
            triggerDate = reminder.triggerDate,
            triggerTime = reminder.triggerTime,
            scheduleRevision = reminder.scheduleRevision,
            nowEpochMs = nowEpochMs,
            zoneId = localClock.zoneId(),
          )

        when (timing.decision) {
          ScheduleTimingDecision.INVALID -> {
            reminderDao.markTaskReminderTerminalIfRevisionMatches(
              reminderId = reminder.id,
              expectedRevision = reminder.scheduleRevision,
              scheduleState = ReminderScheduleState.FAILED_PERMANENT,
              updatedAtEpochMs = nowEpochMs,
            )
            PreDispatchFenceDecision.AlreadyHandledTerminal(
              newOutboxStatus = OutboxStatus.FAILED_PERMANENT,
              reason = "Invalid reminder trigger date/time",
            )
          }

          ScheduleTimingDecision.EXPIRED_OUTSIDE_GRACE -> {
            val resolvedEpoch = timing.resolved?.triggerEpochMs ?: nowEpochMs
            val occurrenceKey =
              timing.occurrenceKey
                ?: ReminderTriggerCalculator.buildOccurrenceKey(
                  triggerDate = reminder.triggerDate,
                  triggerTime = reminder.triggerTime,
                  scheduleRevision = reminder.scheduleRevision,
                  zoneId = localClock.zoneId(),
                )
            val existingDelivery = deliveryDao.getTaskDelivery(reminder.id, occurrenceKey)
            if (existingDelivery == null) {
              deliveryDao.insertTaskDelivery(
                TaskReminderDeliveryEntity(
                  id = idGenerator(),
                  taskReminderId = reminder.id,
                  occurrenceKey = occurrenceKey,
                  scheduledAtEpochMs = resolvedEpoch,
                  firedScheduleRevision = reminder.scheduleRevision,
                  state = DeliveryState.EXPIRED,
                  notificationTag =
                    PendingIntentIdentitySnapshot.buildNotificationTag(
                      ReminderOwnerType.TASK,
                      reminder.id,
                    ),
                  notificationId = PendingIntentIdentitySnapshot.DEFAULT_NOTIFICATION_ID,
                  attemptCount = 1,
                  lastAttemptAtEpochMs = nowEpochMs,
                  lastError = "Missed beyond 15-minute grace window prior to dispatch",
                  createdAtEpochMs = nowEpochMs,
                  updatedAtEpochMs = nowEpochMs,
                )
              )
            }
            reminderDao.markTaskReminderTerminalIfRevisionMatches(
              reminderId = reminder.id,
              expectedRevision = reminder.scheduleRevision,
              scheduleState = ReminderScheduleState.CONSUMED,
              updatedAtEpochMs = nowEpochMs,
            )
            PreDispatchFenceDecision.AlreadyHandledTerminal(
              newOutboxStatus = OutboxStatus.SUCCEEDED,
              reason = "Expired outside 15-minute grace window",
            )
          }

          ScheduleTimingDecision.FIRE_IMMEDIATELY_WITHIN_GRACE ->
            PreDispatchFenceDecision.ExecuteImmediateGraceDelivery

          ScheduleTimingDecision.SCHEDULE_AT_TRIGGER ->
            PreDispatchFenceDecision.ExecuteScheduleAlarm(timing.resolved!!.triggerEpochMs)
        }
      }

      OutboxAction.CANCEL_ALARM -> {
        val targetRev = entry.targetScheduleRevision
        if (reminder != null && reminder.isEnabled && targetRev != null && reminder.scheduleRevision > targetRev) {
          PreDispatchFenceDecision.AlreadyHandledTerminal(
            newOutboxStatus = OutboxStatus.SUPERSEDED,
            reason = "Cancel rev $targetRev superseded by active rev ${reminder.scheduleRevision}",
          )
        } else {
          PreDispatchFenceDecision.ExecuteCancelAlarm
        }
      }

      OutboxAction.CANCEL_NOTIFICATION -> {
        val targetRev = entry.targetScheduleRevision
        if (reminder != null && reminder.isEnabled && targetRev != null && reminder.scheduleRevision > targetRev) {
          PreDispatchFenceDecision.AlreadyHandledTerminal(
            newOutboxStatus = OutboxStatus.SUPERSEDED,
            reason = "Notification cancel rev $targetRev superseded by active rev ${reminder.scheduleRevision}",
          )
        } else {
          PreDispatchFenceDecision.ExecuteCancelNotification
        }
      }
    }
  }

  private suspend fun executeOutsideTransaction(
    entry: AlarmSyncOutboxEntity,
    decision: PreDispatchFenceDecision,
  ): ExternalExecutionResult {
    return when (decision) {
      is PreDispatchFenceDecision.ExecuteScheduleAlarm -> {
        when (val outcome = alarmScheduler.executeScheduleAlarm(entry, decision.triggerAtEpochMs)) {
          is AlarmScheduleExecutionOutcome.Scheduled ->
            ExternalExecutionResult.ScheduleSucceeded(outcome.scheduleState)
          is AlarmScheduleExecutionOutcome.RetryableFailure ->
            ExternalExecutionResult.RetryableError(outcome.reason)
          is AlarmScheduleExecutionOutcome.PermanentFailure ->
            ExternalExecutionResult.PermanentError(outcome.reason)
          AlarmScheduleExecutionOutcome.Cancelled ->
            ExternalExecutionResult.CancelSucceeded
        }
      }

      PreDispatchFenceDecision.ExecuteImmediateGraceDelivery -> {
        val outcome =
          notificationDeliveryEngine.deliverTaskReminder(
            reminderId = entry.reminderId,
            expectedRevision = entry.targetScheduleRevision,
            isRecoveryRetry = false,
          )
        when (outcome) {
          is DeliveryExecutionOutcome.RetryableFailure ->
            ExternalExecutionResult.RetryableError(outcome.reason)
          is DeliveryExecutionOutcome.PermanentFailure ->
            ExternalExecutionResult.PermanentError(outcome.reason)
          else -> ExternalExecutionResult.GraceDeliveryCompleted(outcome)
        }
      }

      PreDispatchFenceDecision.ExecuteCancelAlarm -> {
        when (val outcome = alarmScheduler.executeCancelAlarm(entry)) {
          AlarmScheduleExecutionOutcome.Cancelled -> ExternalExecutionResult.CancelSucceeded
          is AlarmScheduleExecutionOutcome.RetryableFailure ->
            ExternalExecutionResult.RetryableError(outcome.reason)
          is AlarmScheduleExecutionOutcome.PermanentFailure ->
            ExternalExecutionResult.PermanentError(outcome.reason)
          is AlarmScheduleExecutionOutcome.Scheduled -> ExternalExecutionResult.CancelSucceeded
        }
      }

      PreDispatchFenceDecision.ExecuteCancelNotification -> {
        val tag =
          entry.notificationTag
            ?: PendingIntentIdentitySnapshot.buildNotificationTag(entry.ownerType, entry.reminderId)
        val notifId =
          entry.notificationId ?: PendingIntentIdentitySnapshot.DEFAULT_NOTIFICATION_ID
        try {
          notificationGateway.cancel(tag, notifId)
          ExternalExecutionResult.CancelSucceeded
        } catch (t: Throwable) {
          ExternalExecutionResult.RetryableError(t.message ?: "Notification cancel failed")
        }
      }

      is PreDispatchFenceDecision.AlreadyHandledTerminal,
      PreDispatchFenceDecision.FencedOut ->
        ExternalExecutionResult.PermanentError("Unexpected execution state")
    }
  }

  private suspend fun commitExternalResultWithFence(
    entry: AlarmSyncOutboxEntity,
    expectedLeaseGeneration: Long,
    externalResult: ExternalExecutionResult,
  ): CommitOutcome = database.withTransaction {
    val nowEpochMs = localClock.currentEpochMs()
    val currentGeneration =
      appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_GENERATION)?.toLongOrNull() ?: 0L
    if (currentGeneration != expectedLeaseGeneration) {
      return@withTransaction CommitOutcome.FENCED_OUT
    }

    val freshEntry = outboxDao.getById(entry.id) ?: return@withTransaction CommitOutcome.FENCED_OUT
    if (
      freshEntry.status != OutboxStatus.CLAIMED ||
        freshEntry.claimedLeaseGeneration != expectedLeaseGeneration
    ) {
      return@withTransaction CommitOutcome.FENCED_OUT
    }

    when (externalResult) {
      is ExternalExecutionResult.ScheduleSucceeded -> {
        val reminder = reminderDao.getTaskReminderById(entry.reminderId)
        val expectedRev = entry.targetScheduleRevision
        val revisionValid =
          reminder != null &&
            reminder.isEnabled &&
            (expectedRev == null || reminder.scheduleRevision == expectedRev)

        val finalStatus =
          if (revisionValid) OutboxStatus.SUCCEEDED else OutboxStatus.SUPERSEDED
        val reason =
          if (revisionValid) null else "Schedule revision changed during external AlarmManager call"

        val updatedOutbox =
          outboxDao.commitClaimedWithFence(
            id = entry.id,
            expectedLeaseGeneration = expectedLeaseGeneration,
            newStatus = finalStatus,
            attemptCount = freshEntry.attemptCount + 1,
            lastAttemptAtEpochMs = nowEpochMs,
            failureReason = reason,
            clearClaim = 0,
          )
        if (updatedOutbox != 1) {
          return@withTransaction CommitOutcome.FENCED_OUT
        }

        if (revisionValid && reminder != null) {
          reminderDao.updateTaskReminderScheduleStateIfRevisionMatches(
            reminderId = reminder.id,
            expectedRevision = reminder.scheduleRevision,
            scheduleState = externalResult.scheduleState,
            updatedAtEpochMs = nowEpochMs,
          )
          CommitOutcome.SUCCEEDED
        } else {
          CommitOutcome.SUPERSEDED
        }
      }

      ExternalExecutionResult.CancelSucceeded,
      is ExternalExecutionResult.GraceDeliveryCompleted -> {
        val updatedOutbox =
          outboxDao.commitClaimedWithFence(
            id = entry.id,
            expectedLeaseGeneration = expectedLeaseGeneration,
            newStatus = OutboxStatus.SUCCEEDED,
            attemptCount = freshEntry.attemptCount + 1,
            lastAttemptAtEpochMs = nowEpochMs,
            failureReason = null,
            clearClaim = 0,
          )
        if (updatedOutbox == 1) CommitOutcome.SUCCEEDED else CommitOutcome.FENCED_OUT
      }

      is ExternalExecutionResult.RetryableError -> {
        val nextAttempt = freshEntry.attemptCount + 1
        val exhausted = nextAttempt >= MAX_RETRY_ATTEMPTS
        val nextStatus =
          if (exhausted) OutboxStatus.FAILED_PERMANENT else OutboxStatus.PENDING
        val updatedOutbox =
          outboxDao.commitClaimedWithFence(
            id = entry.id,
            expectedLeaseGeneration = expectedLeaseGeneration,
            newStatus = nextStatus,
            attemptCount = nextAttempt,
            lastAttemptAtEpochMs = nowEpochMs,
            failureReason = externalResult.reason,
            clearClaim = 1,
          )
        if (updatedOutbox != 1) {
          return@withTransaction CommitOutcome.FENCED_OUT
        }
        if (exhausted && entry.action == OutboxAction.SCHEDULE_ALARM) {
          entry.targetScheduleRevision?.let { rev ->
            reminderDao.markTaskReminderTerminalIfRevisionMatches(
              reminderId = entry.reminderId,
              expectedRevision = rev,
              scheduleState = ReminderScheduleState.FAILED_PERMANENT,
              updatedAtEpochMs = nowEpochMs,
            )
          }
          CommitOutcome.FAILED_PERMANENT
        } else {
          CommitOutcome.RETRYABLE
        }
      }

      is ExternalExecutionResult.PermanentError -> {
        val updatedOutbox =
          outboxDao.commitClaimedWithFence(
            id = entry.id,
            expectedLeaseGeneration = expectedLeaseGeneration,
            newStatus = OutboxStatus.FAILED_PERMANENT,
            attemptCount = freshEntry.attemptCount + 1,
            lastAttemptAtEpochMs = nowEpochMs,
            failureReason = externalResult.reason,
            clearClaim = 1,
          )
        if (updatedOutbox != 1) {
          return@withTransaction CommitOutcome.FENCED_OUT
        }
        if (entry.action == OutboxAction.SCHEDULE_ALARM) {
          entry.targetScheduleRevision?.let { rev ->
            reminderDao.markTaskReminderTerminalIfRevisionMatches(
              reminderId = entry.reminderId,
              expectedRevision = rev,
              scheduleState = ReminderScheduleState.FAILED_PERMANENT,
              updatedAtEpochMs = nowEpochMs,
            )
          }
        }
        CommitOutcome.FAILED_PERMANENT
      }
    }
  }

  private suspend fun commitFencedTerminalStatus(
    entry: AlarmSyncOutboxEntity,
    expectedLeaseGeneration: Long,
    newStatus: OutboxStatus,
    incrementAttempt: Boolean,
    failureReason: String?,
    scheduleStateToCommit: ReminderScheduleState?,
  ): Boolean = database.withTransaction {
    val nowEpochMs = localClock.currentEpochMs()
    val currentGeneration =
      appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_GENERATION)?.toLongOrNull() ?: 0L
    if (currentGeneration != expectedLeaseGeneration) {
      return@withTransaction false
    }
    val fresh = outboxDao.getById(entry.id) ?: return@withTransaction false
    val attempts = if (incrementAttempt) fresh.attemptCount + 1 else fresh.attemptCount
    val updated =
      outboxDao.commitClaimedWithFence(
        id = entry.id,
        expectedLeaseGeneration = expectedLeaseGeneration,
        newStatus = newStatus,
        attemptCount = attempts,
        lastAttemptAtEpochMs = nowEpochMs,
        failureReason = failureReason,
        clearClaim = if (newStatus == OutboxStatus.FAILED_PERMANENT) 1 else 0,
      )
    if (updated == 1 && scheduleStateToCommit != null && entry.targetScheduleRevision != null) {
      reminderDao.updateTaskReminderScheduleStateIfRevisionMatches(
        reminderId = entry.reminderId,
        expectedRevision = entry.targetScheduleRevision,
        scheduleState = scheduleStateToCommit,
        updatedAtEpochMs = nowEpochMs,
      )
    }
    updated == 1
  }

  private suspend fun isLeaseValidLocked(
    leaseGeneration: Long,
    nowEpochMs: Long,
  ): Boolean {
    val currentGen =
      appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_GENERATION)?.toLongOrNull() ?: 0L
    val currentUntil =
      appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_UNTIL_EPOCH_MS)?.toLongOrNull() ?: 0L
    return currentGen == leaseGeneration && currentUntil > nowEpochMs
  }

  private suspend fun releaseLeaseIfStillOwned(
    ownerId: String,
    leaseGeneration: Long,
  ) {
    database.withTransaction {
      val currentOwner = appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_OWNER).orEmpty()
      val currentGen =
        appMetadataDao.getValue(YawmiMetadataKeys.DISPATCHER_LEASE_GENERATION)?.toLongOrNull() ?: 0L
      if (currentOwner == ownerId && currentGen == leaseGeneration) {
        appMetadataDao.put(
          AppMetadataEntity(key = YawmiMetadataKeys.DISPATCHER_LEASE_OWNER, value = "")
        )
        appMetadataDao.put(
          AppMetadataEntity(
            key = YawmiMetadataKeys.DISPATCHER_LEASE_UNTIL_EPOCH_MS,
            value = "0",
          )
        )
      }
    }
  }

  companion object {
    const val DEFAULT_LEASE_TTL_MS = 30_000L
    const val MAX_RETRY_ATTEMPTS = 5
  }
}
