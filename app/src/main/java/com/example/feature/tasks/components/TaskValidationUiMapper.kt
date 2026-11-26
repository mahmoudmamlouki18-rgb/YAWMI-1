package com.example.feature.tasks.components

import android.content.Context
import com.example.R
import com.example.data.local.entity.DeliveryState
import com.example.data.local.entity.RecurrenceFrequency
import com.example.data.local.entity.ReminderScheduleState
import com.example.data.local.entity.TaskPriority
import com.example.data.local.entity.TaskStatus
import com.example.domain.category.CategoryValidationError
import com.example.domain.task.TaskReminderError
import com.example.domain.task.TaskValidationError
import java.time.DayOfWeek

fun TaskValidationError.toLocalizedMessage(context: Context): String =
  when (this) {
    TaskValidationError.EmptyTitle -> context.getString(R.string.task_error_empty_title)
    is TaskValidationError.InvalidScheduledDate -> context.getString(R.string.task_error_invalid_date)
    is TaskValidationError.InvalidStartTime -> context.getString(R.string.task_error_invalid_start_time)
    is TaskValidationError.InvalidEndTime -> context.getString(R.string.task_error_invalid_end_time)
    TaskValidationError.EndTimeWithoutStartTime -> context.getString(R.string.task_error_end_without_start)
    TaskValidationError.EndTimeBeforeStartTime -> context.getString(R.string.task_error_end_before_start)
    is TaskValidationError.CategoryNotFound -> context.getString(R.string.task_error_category_not_found)
    is TaskValidationError.TaskNotFound -> context.getString(R.string.task_error_not_found)
    is TaskValidationError.InvalidStatusTransition -> context.getString(R.string.task_error_invalid_transition)
    is TaskValidationError.InvalidRecurrenceInterval -> context.getString(R.string.task_error_recurrence_interval)
    is TaskValidationError.InvalidRecurrenceEndDate -> context.getString(R.string.task_error_recurrence_end_date)
    TaskValidationError.RecurrenceEndDateBeforeScheduledDate ->
      context.getString(R.string.task_error_recurrence_end_before_start)
    TaskValidationError.RecurrenceRequiresScheduledDate ->
      context.getString(R.string.task_error_recurrence_requires_date)
    TaskValidationError.RecurrenceRequiresDaysMask ->
      context.getString(R.string.task_error_recurrence_requires_days)
  }

fun TaskReminderError.toLocalizedMessage(context: Context): String =
  when (this) {
    is TaskReminderError.TaskNotFound -> context.getString(R.string.task_error_not_found)
    is TaskReminderError.ReminderNotFound -> context.getString(R.string.reminder_error_not_found)
    is TaskReminderError.TaskNotActive -> context.getString(R.string.reminder_error_task_inactive)
    TaskReminderError.MissingScheduledDate -> context.getString(R.string.reminder_error_missing_date)
    TaskReminderError.RelativeReminderRequiresStartTime ->
      context.getString(R.string.reminder_error_relative_needs_start)
    is TaskReminderError.InvalidOffsetMinutes -> context.getString(R.string.reminder_error_invalid_offset)
    is TaskReminderError.InvalidTriggerDate -> context.getString(R.string.reminder_error_invalid_date)
    is TaskReminderError.InvalidTriggerTime -> context.getString(R.string.reminder_error_invalid_time)
    is TaskReminderError.InvalidSnoozeMinutes -> context.getString(R.string.reminder_error_invalid_snooze)
  }

fun CategoryValidationError.toLocalizedMessage(context: Context): String =
  when (this) {
    CategoryValidationError.EmptyName -> context.getString(R.string.category_error_empty_name)
    is CategoryValidationError.CategoryNotFound -> context.getString(R.string.task_error_category_not_found)
  }

fun TaskPriority.labelRes(): Int =
  when (this) {
    TaskPriority.HIGH -> R.string.priority_high
    TaskPriority.MEDIUM -> R.string.priority_medium
    TaskPriority.LOW -> R.string.priority_low
  }

fun TaskStatus.labelRes(): Int =
  when (this) {
    TaskStatus.PENDING -> R.string.task_status_pending
    TaskStatus.IN_PROGRESS -> R.string.task_status_in_progress
    TaskStatus.COMPLETED -> R.string.task_status_completed
    TaskStatus.CANCELLED -> R.string.task_status_cancelled
  }

fun ReminderScheduleState.labelRes(): Int =
  when (this) {
    ReminderScheduleState.PENDING_SYNC -> R.string.reminder_schedule_state_pending_sync
    ReminderScheduleState.SCHEDULED_EXACT -> R.string.reminder_schedule_state_exact
    ReminderScheduleState.SCHEDULED_INEXACT -> R.string.reminder_schedule_state_inexact
    ReminderScheduleState.PAUSED -> R.string.reminder_schedule_state_paused
    ReminderScheduleState.CONSUMED -> R.string.reminder_schedule_state_consumed
    ReminderScheduleState.CANCELLED -> R.string.reminder_schedule_state_cancelled
    ReminderScheduleState.FAILED_PERMANENT -> R.string.reminder_schedule_state_failed
  }

fun DeliveryState.labelRes(): Int =
  when (this) {
    DeliveryState.PENDING -> R.string.delivery_state_pending
    DeliveryState.POSTED_TO_SYSTEM -> R.string.delivery_state_posted
    DeliveryState.SUPPRESSED_PERMISSION -> R.string.delivery_state_suppressed_permission
    DeliveryState.SUPPRESSED_CHANNEL -> R.string.delivery_state_suppressed_channel
    DeliveryState.STALE -> R.string.delivery_state_stale
    DeliveryState.EXPIRED -> R.string.delivery_state_expired
    DeliveryState.FAILED_RETRYABLE -> R.string.delivery_state_retryable
    DeliveryState.FAILED_PERMANENT -> R.string.delivery_state_failed
  }

fun RecurrenceFrequency.labelRes(): Int =
  when (this) {
    RecurrenceFrequency.DAILY -> R.string.recurrence_freq_daily
    RecurrenceFrequency.WEEKLY -> R.string.recurrence_freq_weekly
    RecurrenceFrequency.MONTHLY -> R.string.recurrence_freq_monthly
    RecurrenceFrequency.YEARLY -> R.string.recurrence_freq_yearly
    RecurrenceFrequency.CUSTOM_DAYS -> R.string.recurrence_freq_custom_days
  }

fun DayOfWeek.shortLabelRes(): Int =
  when (this) {
    DayOfWeek.MONDAY -> R.string.weekday_mon_short
    DayOfWeek.TUESDAY -> R.string.weekday_tue_short
    DayOfWeek.WEDNESDAY -> R.string.weekday_wed_short
    DayOfWeek.THURSDAY -> R.string.weekday_thu_short
    DayOfWeek.FRIDAY -> R.string.weekday_fri_short
    DayOfWeek.SATURDAY -> R.string.weekday_sat_short
    DayOfWeek.SUNDAY -> R.string.weekday_sun_short
  }
