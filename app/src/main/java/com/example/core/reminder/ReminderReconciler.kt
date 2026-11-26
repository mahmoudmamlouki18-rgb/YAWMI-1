package com.example.core.reminder

import android.content.Context
import androidx.room.withTransaction
import com.example.core.time.LocalClock
import com.example.data.local.dao.AlarmSyncOutboxDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.dao.ReminderDeliveryDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.db.PendingIntentIdentitySnapshot
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.entity.DeliveryState
import com.example.data.local.entity.ReminderOwnerType
import com.example.data.local.entity.ReminderScheduleState
import com.example.data.local.entity.TaskReminderDeliveryEntity
import com.example.data.repository.ReminderOutboxCoordinator
import com.example.domain.task.ReminderTriggerCalculator
import com.example.domain.task.ScheduleTimingDecision
import com.example.domain.task.TaskReminderRules
import java.util.UUID

sealed interface ReconcileResult {
  data object SkippedUserLocked : ReconcileResult

  data class Completed(
    val recoveredDeliveries: Int,
    val stagedScheduleCommands: Int,
    val cancelledInactiveReminders: Int,
    val expiredReminders: Int,
    val immediateGraceDeliveries: Int,
    val dispatchSummary: DispatchRunSummary,
  ) : ReconcileResult
}

class ReminderReconciler(
  context: Context,
  private val database: YawmiDatabase,
  private val taskDao: TaskDao,
  private val reminderDao: ReminderDao,
  private val deliveryDao: ReminderDeliveryDao,
  private val outboxDao: AlarmSyncOutboxDao,
  private val outboxCoordinator: ReminderOutboxCoordinator,
  private val notificationDeliveryEngine: NotificationDeliveryEngine,
  private val alarmOutboxDispatcher: AlarmOutboxDispatcher,
  private val localClock: LocalClock,
  private val idGenerator: () -> String = { UUID.randomUUID().toString() },
) {
  private val appContext = context.applicationContext

  suspend fun reconcile(reason: String = "manual"): ReconcileResult {
    if (!UserUnlockGuard.isUserUnlocked(appContext)) {
      return ReconcileResult.SkippedUserLocked
    }

    val recoveredDeliveries = notificationDeliveryEngine.recoverPendingDeliveries()

    var stagedScheduleCommands = 0
    var cancelledInactive = 0
    var expiredCount = 0
    var immediateGrace = 0
    val graceDeliverCandidates = mutableListOf<Pair<String, Long>>()

    val enabledReminders = reminderDao.getAllEnabledTaskReminders()
    val nowEpochMs = localClock.currentEpochMs()
    val zoneId = localClock.zoneId()

    for (reminder in enabledReminders) {
      val task = taskDao.getById(reminder.taskId)
      if (task == null || !TaskReminderRules.isTaskActive(task.status)) {
        database.withTransaction {
          val fresh = reminderDao.getTaskReminderById(reminder.id) ?: return@withTransaction
          deliveryDao.markPendingTaskDeliveriesStale(fresh.id, nowEpochMs)
          if (fresh.isEnabled || fresh.scheduleState != ReminderScheduleState.CANCELLED) {
            val nextRev = fresh.scheduleRevision + 1L
            reminderDao.updateTaskReminder(
              fresh.copy(
                isEnabled = false,
                scheduleRevision = nextRev,
                scheduleState = ReminderScheduleState.CANCELLED,
                updatedAtEpochMs = nowEpochMs,
              )
            )
            outboxCoordinator.stageCancelAlarmAndNotificationLocked(
              ownerType = ReminderOwnerType.TASK,
              reminderId = fresh.id,
              requestCode = fresh.requestCode,
              targetScheduleRevision = nextRev,
              nowEpochMs = nowEpochMs,
            )
            cancelledInactive++
          }
        }
        continue
      }

      // Never re-fire already consumed/expired revisions across timezone or boot reconciliation.
      val terminalDelivery =
        deliveryDao.getTerminalDeliveryForRevision(reminder.id, reminder.scheduleRevision)
      if (terminalDelivery != null) {
        reminderDao.markTaskReminderTerminalIfRevisionMatches(
          reminderId = reminder.id,
          expectedRevision = reminder.scheduleRevision,
          scheduleState = ReminderScheduleState.CONSUMED,
          updatedAtEpochMs = nowEpochMs,
        )
        continue
      }

      val timing =
        ReminderTriggerCalculator.evaluateForSchedule(
          triggerDate = reminder.triggerDate,
          triggerTime = reminder.triggerTime,
          scheduleRevision = reminder.scheduleRevision,
          nowEpochMs = nowEpochMs,
          zoneId = zoneId,
        )

      when (timing.decision) {
        ScheduleTimingDecision.INVALID -> {
          reminderDao.markTaskReminderTerminalIfRevisionMatches(
            reminderId = reminder.id,
            expectedRevision = reminder.scheduleRevision,
            scheduleState = ReminderScheduleState.FAILED_PERMANENT,
            updatedAtEpochMs = nowEpochMs,
          )
        }

        ScheduleTimingDecision.EXPIRED_OUTSIDE_GRACE -> {
          database.withTransaction {
            val fresh = reminderDao.getTaskReminderById(reminder.id) ?: return@withTransaction
            if (!fresh.isEnabled || fresh.scheduleRevision != reminder.scheduleRevision) {
              return@withTransaction
            }
            val occKey =
              timing.occurrenceKey
                ?: ReminderTriggerCalculator.buildOccurrenceKey(
                  triggerDate = fresh.triggerDate,
                  triggerTime = fresh.triggerTime,
                  scheduleRevision = fresh.scheduleRevision,
                  zoneId = zoneId,
                )
            if (deliveryDao.getTaskDelivery(fresh.id, occKey) == null) {
              deliveryDao.insertTaskDelivery(
                TaskReminderDeliveryEntity(
                  id = idGenerator(),
                  taskReminderId = fresh.id,
                  occurrenceKey = occKey,
                  scheduledAtEpochMs = timing.resolved?.triggerEpochMs ?: nowEpochMs,
                  firedScheduleRevision = fresh.scheduleRevision,
                  state = DeliveryState.EXPIRED,
                  notificationTag =
                    PendingIntentIdentitySnapshot.buildNotificationTag(
                      ReminderOwnerType.TASK,
                      fresh.id,
                    ),
                  notificationId = PendingIntentIdentitySnapshot.DEFAULT_NOTIFICATION_ID,
                  attemptCount = 1,
                  lastAttemptAtEpochMs = nowEpochMs,
                  lastError = "Reconcile ($reason): missed beyond 15-minute grace window",
                  createdAtEpochMs = nowEpochMs,
                  updatedAtEpochMs = nowEpochMs,
                )
              )
            }
            reminderDao.markTaskReminderTerminalIfRevisionMatches(
              reminderId = fresh.id,
              expectedRevision = fresh.scheduleRevision,
              scheduleState = ReminderScheduleState.CONSUMED,
              updatedAtEpochMs = nowEpochMs,
            )
            expiredCount++
          }
        }

        ScheduleTimingDecision.FIRE_IMMEDIATELY_WITHIN_GRACE -> {
          graceDeliverCandidates += reminder.id to reminder.scheduleRevision
        }

        ScheduleTimingDecision.SCHEDULE_AT_TRIGGER -> {
          // Idempotently re-stage SCHEDULE_ALARM as PENDING_SYNC without relying on FLAG_NO_CREATE
          // and without prematurely marking SCHEDULED_EXACT / SCHEDULED_INEXACT.
          database.withTransaction {
            val fresh = reminderDao.getTaskReminderById(reminder.id) ?: return@withTransaction
            if (!fresh.isEnabled || fresh.scheduleRevision != reminder.scheduleRevision) {
              return@withTransaction
            }
            val hasActiveOutbox =
              outboxDao.hasActiveScheduleCommandForRevision(
                reminderId = fresh.id,
                ownerType = ReminderOwnerType.TASK,
                targetScheduleRevision = fresh.scheduleRevision,
              )
            if (!hasActiveOutbox) {
              if (fresh.scheduleState != ReminderScheduleState.PENDING_SYNC) {
                reminderDao.updateTaskReminderScheduleStateIfRevisionMatches(
                  reminderId = fresh.id,
                  expectedRevision = fresh.scheduleRevision,
                  scheduleState = ReminderScheduleState.PENDING_SYNC,
                  updatedAtEpochMs = nowEpochMs,
                )
              }
              outboxCoordinator.stageScheduleAlarmLocked(
                ownerType = ReminderOwnerType.TASK,
                reminderId = fresh.id,
                requestCode = fresh.requestCode,
                targetScheduleRevision = fresh.scheduleRevision,
                nowEpochMs = nowEpochMs,
              )
              stagedScheduleCommands++
            }
          }
        }
      }
    }

    for ((reminderId, revision) in graceDeliverCandidates) {
      notificationDeliveryEngine.deliverTaskReminder(
        reminderId = reminderId,
        expectedRevision = revision,
        isRecoveryRetry = false,
      )
      immediateGrace++
    }

    val dispatchSummary = alarmOutboxDispatcher.dispatchPending()

    return ReconcileResult.Completed(
      recoveredDeliveries = recoveredDeliveries,
      stagedScheduleCommands = stagedScheduleCommands,
      cancelledInactiveReminders = cancelledInactive,
      expiredReminders = expiredCount,
      immediateGraceDeliveries = immediateGrace,
      dispatchSummary = dispatchSummary,
    )
  }
}
