package com.example.core.reminder

import com.example.data.local.entity.AlarmSyncOutboxEntity
import com.example.data.local.entity.ReminderScheduleState

sealed interface AlarmScheduleExecutionOutcome {
  data class Scheduled(val scheduleState: ReminderScheduleState) : AlarmScheduleExecutionOutcome

  data object Cancelled : AlarmScheduleExecutionOutcome

  data class RetryableFailure(
    val reason: String,
    val cause: Throwable? = null,
  ) : AlarmScheduleExecutionOutcome

  data class PermanentFailure(
    val reason: String,
    val cause: Throwable? = null,
  ) : AlarmScheduleExecutionOutcome
}

class AlarmManagerScheduler(
  private val alarmGateway: SystemAlarmGateway,
) {
  fun executeScheduleAlarm(
    entry: AlarmSyncOutboxEntity,
    triggerAtEpochMs: Long,
  ): AlarmScheduleExecutionOutcome {
    if (entry.requestCode <= 0) {
      return AlarmScheduleExecutionOutcome.PermanentFailure(
        "Invalid requestCode=${entry.requestCode}"
      )
    }
    if (entry.component.isBlank() || entry.packageName.isBlank()) {
      return AlarmScheduleExecutionOutcome.PermanentFailure("Missing receiver component/package")
    }

    return try {
      if (alarmGateway.canScheduleExactAlarms()) {
        try {
          alarmGateway.scheduleExactAndAllowWhileIdle(entry, triggerAtEpochMs)
          AlarmScheduleExecutionOutcome.Scheduled(ReminderScheduleState.SCHEDULED_EXACT)
        } catch (_: SecurityException) {
          alarmGateway.scheduleInexactAndAllowWhileIdle(entry, triggerAtEpochMs)
          AlarmScheduleExecutionOutcome.Scheduled(ReminderScheduleState.SCHEDULED_INEXACT)
        }
      } else {
        alarmGateway.scheduleInexactAndAllowWhileIdle(entry, triggerAtEpochMs)
        AlarmScheduleExecutionOutcome.Scheduled(ReminderScheduleState.SCHEDULED_INEXACT)
      }
    } catch (iae: IllegalArgumentException) {
      AlarmScheduleExecutionOutcome.PermanentFailure(
        reason = iae.message ?: "Invalid alarm arguments",
        cause = iae,
      )
    } catch (se: SecurityException) {
      AlarmScheduleExecutionOutcome.RetryableFailure(
        reason = se.message ?: "Alarm permission revoked during fallback",
        cause = se,
      )
    } catch (t: Throwable) {
      AlarmScheduleExecutionOutcome.RetryableFailure(
        reason = t.message ?: "Alarm scheduling failed",
        cause = t,
      )
    }
  }

  fun executeCancelAlarm(entry: AlarmSyncOutboxEntity): AlarmScheduleExecutionOutcome {
    return try {
      alarmGateway.cancelAlarm(entry)
      AlarmScheduleExecutionOutcome.Cancelled
    } catch (iae: IllegalArgumentException) {
      AlarmScheduleExecutionOutcome.PermanentFailure(
        reason = iae.message ?: "Invalid cancel intent arguments",
        cause = iae,
      )
    } catch (t: Throwable) {
      AlarmScheduleExecutionOutcome.RetryableFailure(
        reason = t.message ?: "Alarm cancel failed",
        cause = t,
      )
    }
  }
}
