package com.example.feature.tasks.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.DeliveryState
import com.example.data.local.entity.RecurrenceFrequency
import com.example.data.local.entity.ReminderScheduleState
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskRecurrenceEntity
import com.example.data.local.entity.TaskReminderEntity
import com.example.domain.task.TaskDomainResult
import com.example.domain.task.TaskRecurrenceInput
import com.example.domain.task.TaskRecurrenceRules
import com.example.domain.task.TaskReminderError
import com.example.domain.task.TaskReminderRules
import com.example.domain.task.TaskRules
import com.example.feature.tasks.components.labelRes
import com.example.feature.tasks.components.shortLabelRes
import com.example.feature.tasks.components.toLocalizedMessage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalYawmiSemanticColors
import java.time.DayOfWeek

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskRecurrenceCard(
  task: TaskEntity,
  recurrence: TaskRecurrenceEntity?,
  isMutating: Boolean,
  onEditRecurrenceClick: () -> Unit,
  onRemoveRecurrenceClick: () -> Unit,
) {
  val semantic = LocalYawmiSemanticColors.current

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, semantic.borderSubtle),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth().testTag("task_detail_recurrence_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.Repeat,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.task_detail_section_recurrence),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        TextButton(
          onClick = onEditRecurrenceClick,
          enabled = !isMutating,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("task_detail_edit_recurrence_btn"),
        ) {
          Text(
            stringResource(
              if (recurrence == null) R.string.task_detail_add_recurrence
              else R.string.task_detail_edit_recurrence
            )
          )
        }
      }

      if (recurrence == null) {
        Text(
          text = stringResource(R.string.task_detail_recurrence_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("task_detail_recurrence_empty"),
        )
      } else {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StatusChipBadge(
            text = stringResource(recurrence.frequency.labelRes()),
            contentColor = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.testTag("task_detail_recurrence_freq_badge"),
          )
          StatusChipBadge(
            text = stringResource(R.string.task_detail_recurrence_every, recurrence.interval),
            contentColor = MaterialTheme.colorScheme.onSurface,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.testTag("task_detail_recurrence_interval_badge"),
          )
          recurrence.endDate?.let { end ->
            StatusChipBadge(
              text = stringResource(R.string.task_detail_recurrence_until, end),
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.testTag("task_detail_recurrence_end_badge"),
            )
          }
        }

        val days = TaskRecurrenceRules.daysFromMask(recurrence.daysOfWeekMask)
        if (days.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            days.forEach { day ->
              StatusChipBadge(
                text = stringResource(day.shortLabelRes()),
                contentColor = MaterialTheme.colorScheme.secondary,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.testTag("task_detail_recurrence_day_${day.name.lowercase()}"),
              )
            }
          }
        }

        Text(
          text = stringResource(R.string.task_editor_recurrence_schema_note),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedButton(
          onClick = onRemoveRecurrenceClick,
          enabled = !isMutating,
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("task_detail_remove_recurrence_btn"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Delete,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(stringResource(R.string.task_detail_remove_recurrence))
        }
      }

      if (task.scheduledDate.isNullOrBlank()) {
        Text(
          text = stringResource(R.string.task_editor_recurrence_needs_date),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskRemindersCard(
  task: TaskEntity,
  reminders: List<TaskReminderUiItem>,
  hasReminderWiring: Boolean,
  hasNotificationPermission: Boolean,
  canScheduleExactAlarms: Boolean,
  isMutating: Boolean,
  onRequestNotificationPermission: () -> Unit,
  onOpenExactAlarmSettings: () -> Unit,
  onAddReminderClick: () -> Unit,
  onToggleReminderEnabled: (reminderId: String, enabled: Boolean) -> Unit,
  onEditReminderClick: (TaskReminderEntity) -> Unit,
  onSnoozeReminderClick: (reminderId: String, minutes: Int) -> Unit,
  onDeleteReminderClick: (reminderId: String) -> Unit,
) {
  val semantic = LocalYawmiSemanticColors.current
  val isTaskActive = TaskReminderRules.isTaskActive(task.status)

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, semantic.borderSubtle),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth().testTag("task_detail_reminders_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.task_detail_section_reminders),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        if (hasReminderWiring && isTaskActive) {
          TextButton(
            onClick = onAddReminderClick,
            enabled = !isMutating,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("task_detail_add_reminder_btn"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Add,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(stringResource(R.string.task_detail_add_reminder))
          }
        }
      }

      if (!hasNotificationPermission) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.fillMaxWidth().testTag("task_detail_notification_permission_banner"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.task_detail_reminder_permission_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
            Text(
              text = stringResource(R.string.task_detail_reminder_permission_desc),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            OutlinedButton(
              onClick = onRequestNotificationPermission,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("task_detail_request_notification_permission_btn"),
            ) {
              Text(stringResource(R.string.task_detail_reminder_permission_grant))
            }
          }
        }
      }

      if (!canScheduleExactAlarms && reminders.any { it.reminder.isEnabled }) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("task_detail_exact_alarm_hint_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.task_detail_exact_alarm_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = onOpenExactAlarmSettings,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("task_detail_exact_alarm_settings_btn"),
            ) {
              Text(stringResource(R.string.task_detail_exact_alarm_settings))
            }
          }
        }
      }

      if (reminders.isEmpty()) {
        Text(
          text = stringResource(R.string.task_detail_reminders_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("task_detail_reminders_empty"),
        )
      } else {
        reminders.forEachIndexed { idx, item ->
          val reminder = item.reminder
          if (idx > 0) {
            HorizontalDivider(color = semantic.borderSubtle)
          }
          Column(
            modifier = Modifier.fillMaxWidth().testTag("task_detail_reminder_item_${reminder.id}"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "${reminder.triggerDate} · ${reminder.triggerTime}",
                    style =
                      MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                      ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("task_detail_reminder_time_${reminder.id}"),
                  )
                }
                Text(
                  text =
                    if (reminder.offsetMinutes > 0) {
                      stringResource(
                        R.string.task_editor_reminder_offset_minutes,
                        reminder.offsetMinutes,
                      )
                    } else {
                      stringResource(R.string.task_editor_reminder_explicit)
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Switch(
                checked = reminder.isEnabled,
                onCheckedChange = { checked ->
                  onToggleReminderEnabled(reminder.id, checked)
                },
                enabled = !isMutating && isTaskActive && hasReminderWiring,
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("task_detail_reminder_toggle_${reminder.id}"),
              )
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              val scheduleColor =
                when (reminder.scheduleState) {
                  ReminderScheduleState.SCHEDULED_EXACT -> semantic.success
                  ReminderScheduleState.SCHEDULED_INEXACT -> MaterialTheme.colorScheme.primary
                  ReminderScheduleState.PENDING_SYNC -> MaterialTheme.colorScheme.secondary
                  ReminderScheduleState.FAILED_PERMANENT -> MaterialTheme.colorScheme.error
                  ReminderScheduleState.PAUSED,
                  ReminderScheduleState.CONSUMED,
                  ReminderScheduleState.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                }
              StatusChipBadge(
                text = stringResource(reminder.scheduleState.labelRes()),
                contentColor = scheduleColor,
                containerColor = scheduleColor.copy(alpha = 0.14f),
                modifier =
                  Modifier.testTag("task_detail_reminder_schedule_badge_${reminder.id}"),
              )

              item.latestDelivery?.let { delivery ->
                val deliveryColor =
                  when (delivery.state) {
                    DeliveryState.POSTED_TO_SYSTEM -> semantic.success
                    DeliveryState.SUPPRESSED_PERMISSION,
                    DeliveryState.SUPPRESSED_CHANNEL,
                    DeliveryState.FAILED_PERMANENT -> MaterialTheme.colorScheme.error
                    DeliveryState.EXPIRED,
                    DeliveryState.FAILED_RETRYABLE -> semantic.overdue
                    DeliveryState.PENDING,
                    DeliveryState.STALE -> MaterialTheme.colorScheme.onSurfaceVariant
                  }
                StatusChipBadge(
                  text = stringResource(delivery.state.labelRes()),
                  contentColor = deliveryColor,
                  containerColor = deliveryColor.copy(alpha = 0.14f),
                  modifier =
                    Modifier.testTag("task_detail_reminder_delivery_badge_${reminder.id}"),
                )
              }
            }

            if (hasReminderWiring && isTaskActive) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                listOf(
                  10 to R.string.task_detail_snooze_10m,
                  30 to R.string.task_detail_snooze_30m,
                  60 to R.string.task_detail_snooze_1h,
                ).forEach { (mins, labelRes) ->
                  OutlinedButton(
                    onClick = { onSnoozeReminderClick(reminder.id, mins) },
                    enabled = !isMutating,
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .testTag("task_detail_reminder_snooze_${mins}_${reminder.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Snooze,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(stringResource(labelRes))
                  }
                }

                IconButton(
                  onClick = { onEditReminderClick(reminder) },
                  enabled = !isMutating,
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("task_detail_reminder_edit_${reminder.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.action_edit),
                  )
                }

                IconButton(
                  onClick = { onDeleteReminderClick(reminder.id) },
                  enabled = !isMutating,
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("task_detail_reminder_delete_${reminder.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.task_detail_reminder_delete),
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskReminderDialog(
  task: TaskEntity,
  editingReminder: TaskReminderEntity?,
  onDismiss: () -> Unit,
  onSaveRelative: (offsetMinutes: Int) -> Unit,
  onSaveExplicit: (triggerTime: String) -> Unit,
) {
  val context = LocalContext.current
  val hasStartTime = !task.startTime.isNullOrBlank()
  var useRelative by remember(editingReminder?.id) {
    mutableStateOf(
      when {
        editingReminder != null -> editingReminder.offsetMinutes != 0
        else -> hasStartTime
      }
    )
  }
  var offsetMinutes by remember(editingReminder?.id) {
    mutableIntStateOf(editingReminder?.offsetMinutes?.takeIf { it >= 0 } ?: 15)
  }
  var explicitTime by remember(editingReminder?.id) {
    mutableStateOf(editingReminder?.triggerTime.orEmpty())
  }
  var errorMessage by remember(editingReminder?.id) { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        stringResource(
          if (editingReminder == null) R.string.task_detail_add_reminder
          else R.string.action_edit
        )
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = useRelative,
            onClick = {
              useRelative = true
              errorMessage = null
            },
            label = { Text(stringResource(R.string.task_editor_reminder_relative)) },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("task_detail_reminder_dialog_mode_relative"),
          )
          FilterChip(
            selected = !useRelative,
            onClick = {
              useRelative = false
              errorMessage = null
            },
            label = { Text(stringResource(R.string.task_editor_reminder_explicit)) },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("task_detail_reminder_dialog_mode_explicit"),
          )
        }

        if (useRelative) {
          if (!hasStartTime) {
            Text(
              text = stringResource(R.string.task_editor_reminder_relative_needs_start),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("task_detail_reminder_dialog_needs_start"),
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(0, 5, 15, 30, 60).forEach { mins ->
              val label =
                if (mins == 0) stringResource(R.string.task_editor_reminder_offset_at_start)
                else stringResource(R.string.task_editor_reminder_offset_minutes, mins)
              FilterChip(
                selected = offsetMinutes == mins,
                onClick = {
                  offsetMinutes = mins
                  errorMessage = null
                },
                label = { Text(label) },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("task_detail_reminder_dialog_offset_$mins"),
              )
            }
          }
        } else {
          OutlinedTextField(
            value = explicitTime,
            onValueChange = {
              explicitTime = it
              errorMessage = null
            },
            label = { Text(stringResource(R.string.task_editor_reminder_time_label)) },
            singleLine = true,
            isError = errorMessage != null,
            modifier = Modifier.fillMaxWidth().testTag("task_detail_reminder_dialog_time_input"),
          )
        }

        errorMessage?.let { msg ->
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("task_detail_reminder_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (task.scheduledDate.isNullOrBlank()) {
            errorMessage = TaskReminderError.MissingScheduledDate.toLocalizedMessage(context)
            return@Button
          }
          if (useRelative) {
            if (!hasStartTime) {
              errorMessage =
                TaskReminderError.RelativeReminderRequiresStartTime.toLocalizedMessage(context)
              return@Button
            }
            onSaveRelative(offsetMinutes)
          } else {
            if (TaskRules.parseStrictTime(explicitTime) == null) {
              errorMessage =
                TaskReminderError.InvalidTriggerTime(explicitTime).toLocalizedMessage(context)
              return@Button
            }
            onSaveExplicit(explicitTime)
          }
        },
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("task_detail_reminder_dialog_save_btn"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("task_detail_reminder_dialog_cancel_btn"),
      ) {
        Text(stringResource(R.string.action_cancel))
      }
    },
    modifier = Modifier.testTag("task_detail_reminder_dialog"),
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskRecurrenceDialog(
  task: TaskEntity,
  existingRecurrence: TaskRecurrenceEntity?,
  onDismiss: () -> Unit,
  onSave: (TaskRecurrenceInput) -> Unit,
) {
  val context = LocalContext.current
  var frequency by remember(existingRecurrence?.id) {
    mutableStateOf(existingRecurrence?.frequency ?: RecurrenceFrequency.DAILY)
  }
  var intervalText by remember(existingRecurrence?.id) {
    mutableStateOf((existingRecurrence?.interval ?: 1).toString())
  }
  var daysMask by remember(existingRecurrence?.id) {
    mutableIntStateOf(existingRecurrence?.daysOfWeekMask ?: 0)
  }
  var endDate by remember(existingRecurrence?.id) {
    mutableStateOf(existingRecurrence?.endDate.orEmpty())
  }
  var errorMessage by remember(existingRecurrence?.id) { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.task_detail_section_recurrence)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          RecurrenceFrequency.entries.forEach { freq ->
            FilterChip(
              selected = frequency == freq,
              onClick = {
                frequency = freq
                errorMessage = null
              },
              label = { Text(stringResource(freq.labelRes())) },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("task_detail_recurrence_dialog_freq_${freq.name.lowercase()}"),
            )
          }
        }

        OutlinedTextField(
          value = intervalText,
          onValueChange = { raw ->
            intervalText = raw.filter { it.isDigit() }
            errorMessage = null
          },
          label = { Text(stringResource(R.string.task_editor_recurrence_interval_label)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth().testTag("task_detail_recurrence_dialog_interval_input"),
        )

        if (
          frequency == RecurrenceFrequency.WEEKLY ||
            frequency == RecurrenceFrequency.CUSTOM_DAYS
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            DayOfWeek.entries.forEach { day ->
              val bit = TaskRecurrenceRules.dayBit(day)
              val selected = (daysMask and bit) != 0
              FilterChip(
                selected = selected,
                onClick = {
                  daysMask = if (selected) daysMask and bit.inv() else daysMask or bit
                  errorMessage = null
                },
                label = { Text(stringResource(day.shortLabelRes())) },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("task_detail_recurrence_dialog_day_${day.name.lowercase()}"),
              )
            }
          }
        }

        OutlinedTextField(
          value = endDate,
          onValueChange = {
            endDate = it
            errorMessage = null
          },
          label = { Text(stringResource(R.string.task_editor_recurrence_end_date_label)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("task_detail_recurrence_dialog_end_input"),
        )

        errorMessage?.let { msg ->
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("task_detail_recurrence_dialog_error"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val input =
            TaskRecurrenceInput(
              frequency = frequency,
              interval = intervalText.toIntOrNull() ?: 0,
              daysOfWeekMask = daysMask,
              endDate = endDate.takeIf { it.isNotBlank() },
            )
          when (val validation = TaskRecurrenceRules.validateInput(input, task.scheduledDate)) {
            is TaskDomainResult.Failure -> {
              errorMessage = validation.errors.first().toLocalizedMessage(context)
            }
            is TaskDomainResult.Success -> onSave(validation.value)
          }
        },
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .testTag("task_detail_recurrence_dialog_save_btn"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .testTag("task_detail_recurrence_dialog_cancel_btn"),
      ) {
        Text(stringResource(R.string.action_cancel))
      }
    },
    modifier = Modifier.testTag("task_detail_recurrence_dialog"),
  )
}

@Composable
private fun StatusChipBadge(
  text: String,
  contentColor: Color,
  containerColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = containerColor,
    shape = MaterialTheme.shapes.small,
    modifier = modifier,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = contentColor,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}
