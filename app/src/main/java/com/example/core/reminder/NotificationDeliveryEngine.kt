package com.example.core.reminder

import android.content.Context
import android.content.Intent
import androidx.room.withTransaction
import com.example.R
import com.example.core.time.LocalClock
import com.example.data.local.dao.ReminderDao
import com.example.data.local.dao.ReminderDeliveryDao
import com.example.data.local.dao.TaskDao
import com.example.data.local.db.PendingIntentIdentitySnapshot
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.entity.DeliveryState
import com.example.data.local.entity.ReminderOwnerType
import com.example.data.local.entity.ReminderScheduleState
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskReminderDeliveryEntity
import com.example.data.local.entity.TaskReminderEntity
import com.example.data.repository.ReminderOutboxCoordinator
import com.example.domain.task.ReminderTriggerCalculator
import com.example.domain.task.TaskReminderRules
import com.example.domain.task.TriggerEvaluationStatus
import java.util.UUID

sealed interface DeliveryExecutionOutcome {
  data class Posted(val delivery: TaskReminderDeliveryEntity) : DeliveryExecutionOutcome

  data object AlreadyDelivered : DeliveryExecutionOutcome

  data class RecoveredFromSystemNotification(val delivery: TaskReminderDeliveryEntity) :
    DeliveryExecutionOutcome

  data class SuppressedPermission(val delivery: TaskReminderDeliveryEntity) :
    DeliveryExecutionOutcome

  data class SuppressedChannel(val delivery: TaskReminderDeliveryEntity) : DeliveryExecutionOutcome

  data class Expired(val delivery: TaskReminderDeliveryEntity) : DeliveryExecutionOutcome

  data object RescheduledPremature : DeliveryExecutionOutcome

  data class Stale(val reason: String) : DeliveryExecutionOutcome

  data class RetryableFailure(val delivery: TaskReminderDeliveryEntity, val reason: String) :
    DeliveryExecutionOutcome

  data class PermanentFailure(val reason: String) : DeliveryExecutionOutcome
}

class NotificationDeliveryEngine(
  context: Context,
  private val database: YawmiDatabase,
  private val taskDao: TaskDao,
  private val reminderDao: ReminderDao,
  private val deliveryDao: ReminderDeliveryDao,
  private val outboxCoordinator: ReminderOutboxCoordinator,
  private val notificationGateway: SystemNotificationGateway,
  private val alarmGateway: SystemAlarmGateway,
  private val localClock: LocalClock,
  private val outboxDispatchScheduler: OutboxDispatchScheduler = NoOpOutboxDispatchScheduler,
  private val idGenerator: () -> String = { UUID.randomUUID().toString() },
  private val onAfterNotifyBeforeCommit: (suspend (TaskReminderDeliveryEntity) -> Unit)? = null,
) {
  private val appContext = context.applicationContext

  suspend fun handleAlarmBroadcast(intent: Intent): DeliveryExecutionOutcome {
    if (intent.action != PendingIntentIdentitySnapshot.ACTION_FIRE_REMINDER) {
      return DeliveryExecutionOutcome.Stale("Unexpected action: ${intent.action}")
    }
    val reminderId =
      intent.getStringExtra(ReminderIntentExtras.EXTRA_REMINDER_ID)
        ?: return DeliveryExecutionOutcome.Stale("Missing reminderId extra")
    val ownerTypeRaw = intent.getStringExtra(ReminderIntentExtras.EXTRA_OWNER_TYPE)
    val ownerType =
      ownerTypeRaw?.let { raw -> runCatching { ReminderOwnerType.valueOf(raw) }.getOrNull() }
        ?: ReminderOwnerType.TASK
    if (ownerType != ReminderOwnerType.TASK) {
      return DeliveryExecutionOutcome.Stale("OwnerType $ownerType is not active in Unit 4A.2")
    }
    val expectedRevision =
      if (intent.hasExtra(ReminderIntentExtras.EXTRA_SCHEDULE_REVISION)) {
        intent.getLongExtra(ReminderIntentExtras.EXTRA_SCHEDULE_REVISION, -1L).takeIf { it > 0L }
      } else {
        null
      }
    return deliverTaskReminder(
      reminderId = reminderId,
      expectedRevision = expectedRevision,
      isRecoveryRetry = false,
    )
  }

  suspend fun deliverTaskReminder(
    reminderId: String,
    expectedRevision: Long? = null,
    isRecoveryRetry: Boolean = false,
  ): DeliveryExecutionOutcome {
    val nowEpochMs = localClock.currentEpochMs()
    val zoneId = localClock.zoneId()

    val reminder =
      reminderDao.getTaskReminderById(reminderId)
        ?: return DeliveryExecutionOutcome.Stale("Reminder not found: $reminderId")

    if (expectedRevision != null && reminder.scheduleRevision != expectedRevision) {
      return DeliveryExecutionOutcome.Stale(
        "Stale alarm revision $expectedRevision != current ${reminder.scheduleRevision}"
      )
    }

    if (!reminder.isEnabled) {
      return DeliveryExecutionOutcome.Stale("Reminder $reminderId is disabled")
    }

    val existingTerminal =
      deliveryDao.getTerminalDeliveryForRevision(reminder.id, reminder.scheduleRevision)
    if (existingTerminal != null) {
      reminderDao.markTaskReminderTerminalIfRevisionMatches(
        reminderId = reminder.id,
        expectedRevision = reminder.scheduleRevision,
        scheduleState = ReminderScheduleState.CONSUMED,
        updatedAtEpochMs = nowEpochMs,
      )
      return DeliveryExecutionOutcome.AlreadyDelivered
    }

    val task = taskDao.getById(reminder.taskId)
    if (task == null || !TaskReminderRules.isTaskActive(task.status)) {
      cancelObsoleteReminder(reminder, nowEpochMs)
      return DeliveryExecutionOutcome.Stale("Task missing or inactive for reminder $reminderId")
    }

    val evaluated =
      ReminderTriggerCalculator.evaluateAtFire(
        triggerDate = reminder.triggerDate,
        triggerTime = reminder.triggerTime,
        scheduleRevision = reminder.scheduleRevision,
        nowEpochMs = nowEpochMs,
        zoneId = zoneId,
      )

    when (evaluated.status) {
      TriggerEvaluationStatus.INVALID -> {
        reminderDao.markTaskReminderTerminalIfRevisionMatches(
          reminderId = reminder.id,
          expectedRevision = reminder.scheduleRevision,
          scheduleState = ReminderScheduleState.FAILED_PERMANENT,
          updatedAtEpochMs = nowEpochMs,
        )
        return DeliveryExecutionOutcome.PermanentFailure("Invalid reminder date/time")
      }

      TriggerEvaluationStatus.PREMATURE_CLOCK_ROLLBACK -> {
        restageScheduleOnClockRollback(reminder, nowEpochMs)
        return DeliveryExecutionOutcome.RescheduledPremature
      }

      TriggerEvaluationStatus.EXPIRED -> {
        val expiredDelivery =
          recordExpiredOutcome(
            reminder = reminder,
            occurrenceKey = evaluated.occurrenceKey!!,
            scheduledAtEpochMs = evaluated.triggerEpochMs!!,
            nowEpochMs = nowEpochMs,
          )
        return DeliveryExecutionOutcome.Expired(expiredDelivery)
      }

      TriggerEvaluationStatus.ON_TIME_OR_FUTURE,
      TriggerEvaluationStatus.FIRE_WITHIN_GRACE -> Unit
    }

    val occurrenceKey = evaluated.occurrenceKey!!
    val scheduledAtEpochMs = evaluated.triggerEpochMs!!
    val delivery =
      ensurePendingDeliveryLedger(
        reminder = reminder,
        occurrenceKey = occurrenceKey,
        scheduledAtEpochMs = scheduledAtEpochMs,
        nowEpochMs = nowEpochMs,
      )

    if (delivery.state == DeliveryState.POSTED_TO_SYSTEM) {
      reminderDao.markTaskReminderTerminalIfRevisionMatches(
        reminderId = reminder.id,
        expectedRevision = reminder.scheduleRevision,
        scheduleState = ReminderScheduleState.CONSUMED,
        updatedAtEpochMs = nowEpochMs,
      )
      return DeliveryExecutionOutcome.AlreadyDelivered
    }

    if (delivery.state == DeliveryState.EXPIRED) {
      reminderDao.markTaskReminderTerminalIfRevisionMatches(
        reminderId = reminder.id,
        expectedRevision = reminder.scheduleRevision,
        scheduleState = ReminderScheduleState.CONSUMED,
        updatedAtEpochMs = nowEpochMs,
      )
      return DeliveryExecutionOutcome.Expired(delivery)
    }

    // Crash recovery check: if OS already holds the active notification for (tag, id),
    // finalize POSTED_TO_SYSTEM without re-alerting the user.
    if (notificationGateway.isNotificationActive(delivery.notificationTag, delivery.notificationId)) {
      val recovered =
        commitPostedOutcome(
          delivery = delivery,
          reminder = reminder,
          attemptCount = maxOf(delivery.attemptCount, 1),
          nowEpochMs = localClock.currentEpochMs(),
        )
      return DeliveryExecutionOutcome.RecoveredFromSystemNotification(recovered)
    }

    if (
      !notificationGateway.hasPostNotificationsPermission() ||
        !notificationGateway.areNotificationsEnabled()
    ) {
      val suppressed =
        commitSuppressedOutcome(
          delivery = delivery,
          reminder = reminder,
          state = DeliveryState.SUPPRESSED_PERMISSION,
          reason = "Notification permission denied or disabled",
          nowEpochMs = localClock.currentEpochMs(),
        )
      return DeliveryExecutionOutcome.SuppressedPermission(suppressed)
    }

    val channelEnabled = notificationGateway.ensureChannelAndCheckEnabled()
    if (!channelEnabled) {
      val suppressed =
        commitSuppressedOutcome(
          delivery = delivery,
          reminder = reminder,
          state = DeliveryState.SUPPRESSED_CHANNEL,
          reason = "Notification channel disabled (IMPORTANCE_NONE)",
          nowEpochMs = localClock.currentEpochMs(),
        )
      return DeliveryExecutionOutcome.SuppressedChannel(suppressed)
    }

    val payload =
      ReminderNotificationPayload(
        title = task.title,
        body = buildNotificationBody(task, reminder),
        taskId = task.id,
        onlyAlertOnce = isRecoveryRetry || delivery.attemptCount > 0,
      )

    val attemptNumber = delivery.attemptCount + 1
    val attemptAtMs = localClock.currentEpochMs()
    try {
      notificationGateway.notify(delivery.notificationTag, delivery.notificationId, payload)
    } catch (se: SecurityException) {
      val suppressed =
        commitSuppressedOutcome(
          delivery = delivery,
          reminder = reminder,
          state = DeliveryState.SUPPRESSED_PERMISSION,
          reason = se.message ?: "POST_NOTIFICATIONS SecurityException",
          nowEpochMs = localClock.currentEpochMs(),
        )
      return DeliveryExecutionOutcome.SuppressedPermission(suppressed)
    } catch (iae: IllegalArgumentException) {
      deliveryDao.transitionRecoverableTaskDeliveryState(
        id = delivery.id,
        newState = DeliveryState.FAILED_PERMANENT,
        attemptCount = attemptNumber,
        lastAttemptAtEpochMs = attemptAtMs,
        lastError = iae.message ?: "Invalid notification arguments",
        updatedAtEpochMs = localClock.currentEpochMs(),
      )
      reminderDao.markTaskReminderTerminalIfRevisionMatches(
        reminderId = reminder.id,
        expectedRevision = reminder.scheduleRevision,
        scheduleState = ReminderScheduleState.FAILED_PERMANENT,
        updatedAtEpochMs = localClock.currentEpochMs(),
      )
      return DeliveryExecutionOutcome.PermanentFailure(iae.message ?: "Invalid notification arguments")
    } catch (t: Throwable) {
      val errorMsg = t.message ?: "Notification delivery failed"
      deliveryDao.transitionRecoverableTaskDeliveryState(
        id = delivery.id,
        newState = DeliveryState.FAILED_RETRYABLE,
        attemptCount = attemptNumber,
        lastAttemptAtEpochMs = attemptAtMs,
        lastError = errorMsg,
        updatedAtEpochMs = localClock.currentEpochMs(),
      )
      val updated = deliveryDao.getTaskDelivery(reminder.id, occurrenceKey) ?: delivery
      return DeliveryExecutionOutcome.RetryableFailure(updated, errorMsg)
    }

    onAfterNotifyBeforeCommit?.invoke(delivery)
    val posted =
      commitPostedOutcome(
        delivery = delivery,
        reminder = reminder,
        attemptCount = attemptNumber,
        nowEpochMs = localClock.currentEpochMs(),
      )
    return DeliveryExecutionOutcome.Posted(posted)
  }

  suspend fun recoverPendingDeliveries(): Int {
    val recoverable = deliveryDao.getRecoverableTaskDeliveries()
    if (recoverable.isEmpty()) return 0

    var processedCount = 0
    val nowEpochMs = localClock.currentEpochMs()
    for (delivery in recoverable) {
      val reminder = reminderDao.getTaskReminderById(delivery.taskReminderId)
      if (reminder == null || reminder.scheduleRevision != delivery.firedScheduleRevision) {
        deliveryDao.transitionRecoverableTaskDeliveryState(
          id = delivery.id,
          newState = DeliveryState.STALE,
          attemptCount = delivery.attemptCount,
          lastAttemptAtEpochMs = delivery.lastAttemptAtEpochMs,
          lastError = "Reminder deleted or schedule revision changed",
          updatedAtEpochMs = nowEpochMs,
        )
        processedCount++
        continue
      }

      val task = taskDao.getById(reminder.taskId)
      if (task == null || !TaskReminderRules.isTaskActive(task.status)) {
        cancelObsoleteReminder(reminder, nowEpochMs)
        deliveryDao.transitionRecoverableTaskDeliveryState(
          id = delivery.id,
          newState = DeliveryState.STALE,
          attemptCount = delivery.attemptCount,
          lastAttemptAtEpochMs = delivery.lastAttemptAtEpochMs,
          lastError = "Task deleted or no longer active",
          updatedAtEpochMs = nowEpochMs,
        )
        processedCount++
        continue
      }

      if (notificationGateway.isNotificationActive(delivery.notificationTag, delivery.notificationId)) {
        commitPostedOutcome(
          delivery = delivery,
          reminder = reminder,
          attemptCount = maxOf(delivery.attemptCount, 1),
          nowEpochMs = nowEpochMs,
        )
        processedCount++
        continue
      }

      if (reminder.isEnabled) {
        deliverTaskReminder(
          reminderId = reminder.id,
          expectedRevision = reminder.scheduleRevision,
          isRecoveryRetry = true,
        )
        processedCount++
      } else {
        deliveryDao.transitionRecoverableTaskDeliveryState(
          id = delivery.id,
          newState = DeliveryState.STALE,
          attemptCount = delivery.attemptCount,
          lastAttemptAtEpochMs = delivery.lastAttemptAtEpochMs,
          lastError = "Reminder disabled before retry completed",
          updatedAtEpochMs = nowEpochMs,
        )
        processedCount++
      }
    }
    return processedCount
  }

  private suspend fun ensurePendingDeliveryLedger(
    reminder: TaskReminderEntity,
    occurrenceKey: String,
    scheduledAtEpochMs: Long,
    nowEpochMs: Long,
  ): TaskReminderDeliveryEntity = database.withTransaction {
    val existing = deliveryDao.getTaskDelivery(reminder.id, occurrenceKey)
    if (existing != null) {
      return@withTransaction existing
    }
    val created =
      TaskReminderDeliveryEntity(
        id = idGenerator(),
        taskReminderId = reminder.id,
        occurrenceKey = occurrenceKey,
        scheduledAtEpochMs = scheduledAtEpochMs,
        firedScheduleRevision = reminder.scheduleRevision,
        state = DeliveryState.PENDING,
        notificationTag =
          PendingIntentIdentitySnapshot.buildNotificationTag(ReminderOwnerType.TASK, reminder.id),
        notificationId = PendingIntentIdentitySnapshot.DEFAULT_NOTIFICATION_ID,
        attemptCount = 0,
        createdAtEpochMs = nowEpochMs,
        updatedAtEpochMs = nowEpochMs,
      )
    deliveryDao.insertTaskDelivery(created)
    created
  }

  private suspend fun commitPostedOutcome(
    delivery: TaskReminderDeliveryEntity,
    reminder: TaskReminderEntity,
    attemptCount: Int,
    nowEpochMs: Long,
  ): TaskReminderDeliveryEntity = database.withTransaction {
    val freshReminder = reminderDao.getTaskReminderById(reminder.id)
    if (freshReminder == null || freshReminder.scheduleRevision != reminder.scheduleRevision) {
      notificationGateway.cancel(delivery.notificationTag, delivery.notificationId)
      deliveryDao.transitionRecoverableTaskDeliveryState(
        id = delivery.id,
        newState = DeliveryState.STALE,
        attemptCount = attemptCount,
        lastAttemptAtEpochMs = nowEpochMs,
        lastError = "Superseded by newer reminder schedule revision",
        updatedAtEpochMs = nowEpochMs,
      )
      return@withTransaction delivery.copy(
        state = DeliveryState.STALE,
        attemptCount = attemptCount,
        lastAttemptAtEpochMs = nowEpochMs,
        updatedAtEpochMs = nowEpochMs,
      )
    }

    deliveryDao.transitionRecoverableTaskDeliveryState(
      id = delivery.id,
      newState = DeliveryState.POSTED_TO_SYSTEM,
      attemptCount = attemptCount,
      lastAttemptAtEpochMs = nowEpochMs,
      lastError = null,
      updatedAtEpochMs = nowEpochMs,
    )
    reminderDao.markTaskReminderTerminalIfRevisionMatches(
      reminderId = reminder.id,
      expectedRevision = reminder.scheduleRevision,
      scheduleState = ReminderScheduleState.CONSUMED,
      updatedAtEpochMs = nowEpochMs,
    )
    deliveryDao.getTaskDelivery(reminder.id, delivery.occurrenceKey)
      ?: delivery.copy(
        state = DeliveryState.POSTED_TO_SYSTEM,
        attemptCount = attemptCount,
        lastAttemptAtEpochMs = nowEpochMs,
        lastError = null,
        updatedAtEpochMs = nowEpochMs,
      )
  }

  private suspend fun commitSuppressedOutcome(
    delivery: TaskReminderDeliveryEntity,
    reminder: TaskReminderEntity,
    state: DeliveryState,
    reason: String,
    nowEpochMs: Long,
  ): TaskReminderDeliveryEntity = database.withTransaction {
    val nextAttempt = delivery.attemptCount + 1
    deliveryDao.transitionRecoverableTaskDeliveryState(
      id = delivery.id,
      newState = state,
      attemptCount = nextAttempt,
      lastAttemptAtEpochMs = nowEpochMs,
      lastError = reason,
      updatedAtEpochMs = nowEpochMs,
    )
    reminderDao.markTaskReminderTerminalIfRevisionMatches(
      reminderId = reminder.id,
      expectedRevision = reminder.scheduleRevision,
      scheduleState = ReminderScheduleState.CONSUMED,
      updatedAtEpochMs = nowEpochMs,
    )
    deliveryDao.getTaskDelivery(reminder.id, delivery.occurrenceKey)
      ?: delivery.copy(
        state = state,
        attemptCount = nextAttempt,
        lastAttemptAtEpochMs = nowEpochMs,
        lastError = reason,
        updatedAtEpochMs = nowEpochMs,
      )
  }

  private suspend fun recordExpiredOutcome(
    reminder: TaskReminderEntity,
    occurrenceKey: String,
    scheduledAtEpochMs: Long,
    nowEpochMs: Long,
  ): TaskReminderDeliveryEntity = database.withTransaction {
    val existing = deliveryDao.getTaskDelivery(reminder.id, occurrenceKey)
    val result =
      if (existing == null) {
        val expired =
          TaskReminderDeliveryEntity(
            id = idGenerator(),
            taskReminderId = reminder.id,
            occurrenceKey = occurrenceKey,
            scheduledAtEpochMs = scheduledAtEpochMs,
            firedScheduleRevision = reminder.scheduleRevision,
            state = DeliveryState.EXPIRED,
            notificationTag =
              PendingIntentIdentitySnapshot.buildNotificationTag(ReminderOwnerType.TASK, reminder.id),
            notificationId = PendingIntentIdentitySnapshot.DEFAULT_NOTIFICATION_ID,
            attemptCount = 1,
            lastAttemptAtEpochMs = nowEpochMs,
            lastError = "Missed beyond 15-minute grace window",
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs,
          )
        deliveryDao.insertTaskDelivery(expired)
        expired
      } else {
        deliveryDao.transitionRecoverableTaskDeliveryState(
          id = existing.id,
          newState = DeliveryState.EXPIRED,
          attemptCount = existing.attemptCount + 1,
          lastAttemptAtEpochMs = nowEpochMs,
          lastError = "Missed beyond 15-minute grace window",
          updatedAtEpochMs = nowEpochMs,
        )
        deliveryDao.getTaskDelivery(reminder.id, occurrenceKey) ?: existing.copy(state = DeliveryState.EXPIRED)
      }
    reminderDao.markTaskReminderTerminalIfRevisionMatches(
      reminderId = reminder.id,
      expectedRevision = reminder.scheduleRevision,
      scheduleState = ReminderScheduleState.CONSUMED,
      updatedAtEpochMs = nowEpochMs,
    )
    result
  }

  private suspend fun cancelObsoleteReminder(
    reminder: TaskReminderEntity,
    nowEpochMs: Long,
  ) {
    val tag = PendingIntentIdentitySnapshot.buildNotificationTag(ReminderOwnerType.TASK, reminder.id)
    notificationGateway.cancel(tag, PendingIntentIdentitySnapshot.DEFAULT_NOTIFICATION_ID)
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
      }
    }
  }

  private suspend fun restageScheduleOnClockRollback(
    reminder: TaskReminderEntity,
    nowEpochMs: Long,
  ) {
    database.withTransaction {
      val fresh = reminderDao.getTaskReminderById(reminder.id) ?: return@withTransaction
      if (!fresh.isEnabled || fresh.scheduleRevision != reminder.scheduleRevision) {
        return@withTransaction
      }
      reminderDao.updateTaskReminderScheduleStateIfRevisionMatches(
        reminderId = fresh.id,
        expectedRevision = fresh.scheduleRevision,
        scheduleState = ReminderScheduleState.PENDING_SYNC,
        updatedAtEpochMs = nowEpochMs,
      )
      outboxCoordinator.stageScheduleAlarmLocked(
        ownerType = ReminderOwnerType.TASK,
        reminderId = fresh.id,
        requestCode = fresh.requestCode,
        targetScheduleRevision = fresh.scheduleRevision,
        nowEpochMs = nowEpochMs,
      )
    }
    outboxDispatchScheduler.enqueueDeferredDispatch("premature_clock_rollback")
  }

  private fun buildNotificationBody(
    task: TaskEntity,
    reminder: TaskReminderEntity,
  ): String {
    val timeText = "${reminder.triggerDate} · ${reminder.triggerTime}"
    val desc = task.description?.takeIf { it.isNotBlank() }
    return if (desc != null) {
      "$timeText — $desc"
    } else {
      appContext.getString(R.string.reminder_notification_body_default, timeText)
    }
  }
}
