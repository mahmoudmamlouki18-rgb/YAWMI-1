package com.example.feature.tasks.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.time.DatePickerLocalDateMapper
import com.example.core.time.LocalClock
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.RecurrenceFrequency
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskPriority
import com.example.domain.repository.TaskRepository
import com.example.domain.task.TaskDomainResult
import com.example.domain.task.TaskInput
import com.example.domain.task.TaskRecurrenceInput
import com.example.domain.task.TaskRecurrenceRules
import com.example.domain.task.TaskReminderError
import com.example.domain.task.TaskReminderResult
import com.example.domain.task.TaskReminderRules
import com.example.domain.task.TaskReminderUseCases
import com.example.domain.task.TaskRules
import com.example.domain.task.TaskUseCases
import com.example.domain.task.TaskValidationError
import com.example.ui.theme.LocalYawmiSemanticColors
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private enum class EditorReminderMode {
  NONE,
  RELATIVE,
  EXPLICIT,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
  existingTask: TaskEntity?,
  categories: List<CategoryEntity>,
  taskUseCases: TaskUseCases,
  localClock: LocalClock,
  onManageCategoriesClick: () -> Unit,
  onSaved: (TaskEntity) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  initialScheduledDate: String? = null,
  taskReminderUseCases: TaskReminderUseCases? = null,
  taskRepository: TaskRepository? = null,
  onOutboxMutation: (() -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val semantic = LocalYawmiSemanticColors.current

  var title by rememberSaveable(existingTask?.id) { mutableStateOf(existingTask?.title.orEmpty()) }
  var description by rememberSaveable(existingTask?.id) {
    mutableStateOf(existingTask?.description.orEmpty())
  }
  var scheduledDate by rememberSaveable(existingTask?.id, initialScheduledDate) {
    mutableStateOf(existingTask?.scheduledDate ?: initialScheduledDate.orEmpty())
  }
  var startTime by rememberSaveable(existingTask?.id) {
    mutableStateOf(existingTask?.startTime.orEmpty())
  }
  var endTime by rememberSaveable(existingTask?.id) {
    mutableStateOf(existingTask?.endTime.orEmpty())
  }
  var priority by rememberSaveable(existingTask?.id) {
    mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM)
  }
  var selectedCategoryId by rememberSaveable(existingTask?.id) {
    mutableStateOf(existingTask?.categoryId)
  }
  var notes by rememberSaveable(existingTask?.id) { mutableStateOf(existingTask?.notes.orEmpty()) }

  // Reminder draft state
  var reminderMode by rememberSaveable(existingTask?.id) { mutableStateOf(EditorReminderMode.NONE) }
  var reminderOffsetMinutes by rememberSaveable(existingTask?.id) { mutableIntStateOf(15) }
  var explicitReminderTime by rememberSaveable(existingTask?.id) { mutableStateOf("") }
  var reminderError by remember(existingTask?.id) { mutableStateOf<String?>(null) }

  // Recurrence state
  var recurrenceFrequency by rememberSaveable(existingTask?.id) {
    mutableStateOf<RecurrenceFrequency?>(null)
  }
  var recurrenceIntervalText by rememberSaveable(existingTask?.id) { mutableStateOf("1") }
  var recurrenceDaysMask by rememberSaveable(existingTask?.id) { mutableIntStateOf(0) }
  var recurrenceEndDate by rememberSaveable(existingTask?.id) { mutableStateOf("") }
  var hadExistingRecurrence by remember(existingTask?.id) { mutableStateOf(false) }
  var recurrenceError by remember(existingTask?.id) { mutableStateOf<String?>(null) }

  LaunchedEffect(existingTask?.id, taskRepository) {
    if (existingTask != null && taskRepository != null) {
      val existingRecurrence = taskRepository.getTaskRecurrence(existingTask.id)
      if (existingRecurrence != null) {
        hadExistingRecurrence = true
        recurrenceFrequency = existingRecurrence.frequency
        recurrenceIntervalText = existingRecurrence.interval.toString()
        recurrenceDaysMask = existingRecurrence.daysOfWeekMask
        recurrenceEndDate = existingRecurrence.endDate.orEmpty()
      }
    }
  }

  var titleError by remember(existingTask?.id) { mutableStateOf<String?>(null) }
  var dateError by remember(existingTask?.id) { mutableStateOf<String?>(null) }
  var startTimeError by remember(existingTask?.id) { mutableStateOf<String?>(null) }
  var endTimeError by remember(existingTask?.id) { mutableStateOf<String?>(null) }
  var generalError by remember(existingTask?.id) { mutableStateOf<String?>(null) }
  var isSaving by remember(existingTask?.id) { mutableStateOf(false) }
  var showDatePicker by remember(existingTask?.id) { mutableStateOf(false) }

  val todayStr = remember(localClock) { localClock.currentDate().format(DateTimeFormatter.ISO_LOCAL_DATE) }
  val tomorrowStr =
    remember(localClock) { localClock.currentDate().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE) }

  if (showDatePicker) {
    val datePickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          DatePickerLocalDateMapper.initialPickerMillis(
            existingIsoDate = scheduledDate,
            localClock = localClock,
          )
      )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              scheduledDate =
                DatePickerLocalDateMapper.pickerMillisToLocalDate(millis)
                  .format(DateTimeFormatter.ISO_LOCAL_DATE)
              dateError = null
              reminderError = null
              recurrenceError = null
            }
            showDatePicker = false
          }
        ) {
          Text(stringResource(R.string.action_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = modifier.testTag("task_editor_sheet"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text =
          if (existingTask == null) stringResource(R.string.task_editor_new_title)
          else stringResource(R.string.task_editor_edit_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("task_editor_heading"),
      )

      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          titleError = null
          generalError = null
        },
        label = { Text(stringResource(R.string.task_field_title_label)) },
        placeholder = { Text(stringResource(R.string.task_field_title_hint)) },
        singleLine = true,
        isError = titleError != null,
        supportingText = titleError?.let { msg -> { Text(msg, modifier = Modifier.testTag("task_title_error")) } },
        modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(stringResource(R.string.task_field_description_label)) },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("task_description_input"),
      )

      Text(
        text = stringResource(R.string.task_field_schedule_section),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = scheduledDate.isBlank(),
          onClick = {
            scheduledDate = ""
            dateError = null
            reminderError = null
            recurrenceError = null
          },
          label = { Text(stringResource(R.string.task_schedule_unscheduled)) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_date_unscheduled"),
        )
        FilterChip(
          selected = scheduledDate == todayStr,
          onClick = {
            scheduledDate = todayStr
            dateError = null
            reminderError = null
            recurrenceError = null
          },
          label = { Text(stringResource(R.string.task_schedule_today)) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_date_today"),
        )
        FilterChip(
          selected = scheduledDate == tomorrowStr,
          onClick = {
            scheduledDate = tomorrowStr
            dateError = null
            reminderError = null
            recurrenceError = null
          },
          label = { Text(stringResource(R.string.task_schedule_tomorrow)) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_date_tomorrow"),
        )
        FilterChip(
          selected = false,
          onClick = { showDatePicker = true },
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.CalendarToday,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          label = { Text(stringResource(R.string.task_schedule_pick_date)) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_date_picker_btn"),
        )
      }

      if (scheduledDate.isNotBlank() || dateError != null) {
        OutlinedTextField(
          value = scheduledDate,
          onValueChange = {
            scheduledDate = it
            dateError = null
            reminderError = null
            recurrenceError = null
          },
          label = { Text(stringResource(R.string.task_schedule_pick_date)) },
          singleLine = true,
          isError = dateError != null,
          supportingText = dateError?.let { msg -> { Text(msg, modifier = Modifier.testTag("task_date_error")) } },
          modifier = Modifier.fillMaxWidth().testTag("task_date_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = startTime,
          onValueChange = {
            startTime = it
            startTimeError = null
            endTimeError = null
            reminderError = null
          },
          label = { Text(stringResource(R.string.task_field_start_time)) },
          singleLine = true,
          isError = startTimeError != null,
          supportingText =
            startTimeError?.let { msg -> { Text(msg, modifier = Modifier.testTag("task_start_time_error")) } },
          modifier = Modifier.weight(1f).testTag("task_start_time_input"),
        )
        OutlinedTextField(
          value = endTime,
          onValueChange = {
            endTime = it
            endTimeError = null
          },
          label = { Text(stringResource(R.string.task_field_end_time)) },
          singleLine = true,
          isError = endTimeError != null,
          supportingText =
            endTimeError?.let { msg -> { Text(msg, modifier = Modifier.testTag("task_end_time_error")) } },
          modifier = Modifier.weight(1f).testTag("task_end_time_input"),
        )
      }

      // Reminder section (when taskReminderUseCases is provided and task is active or new)
      val canConfigureReminder =
        taskReminderUseCases != null &&
          (existingTask == null || TaskReminderRules.isTaskActive(existingTask.status))
      if (canConfigureReminder) {
        HorizontalDivider(color = semantic.borderSubtle)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.task_editor_reminder_section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (existingTask != null) {
          Text(
            text = stringResource(R.string.task_editor_reminder_manage_in_detail),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = reminderMode == EditorReminderMode.NONE,
            onClick = {
              reminderMode = EditorReminderMode.NONE
              reminderError = null
            },
            label = { Text(stringResource(R.string.task_editor_reminder_none)) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("task_editor_reminder_none"),
          )
          FilterChip(
            selected = reminderMode == EditorReminderMode.RELATIVE,
            onClick = {
              reminderMode = EditorReminderMode.RELATIVE
              reminderError = null
            },
            label = { Text(stringResource(R.string.task_editor_reminder_relative)) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("task_editor_reminder_relative"),
          )
          FilterChip(
            selected = reminderMode == EditorReminderMode.EXPLICIT,
            onClick = {
              reminderMode = EditorReminderMode.EXPLICIT
              reminderError = null
            },
            label = { Text(stringResource(R.string.task_editor_reminder_explicit)) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("task_editor_reminder_explicit"),
          )
        }

        if (reminderMode != EditorReminderMode.NONE && scheduledDate.isBlank()) {
          Text(
            text = stringResource(R.string.task_editor_reminder_needs_date),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("task_editor_reminder_needs_date_hint"),
          )
        }

        if (reminderMode == EditorReminderMode.RELATIVE) {
          if (startTime.isBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth().testTag("task_editor_reminder_needs_start_hint"),
            ) {
              Text(
                text = stringResource(R.string.task_editor_reminder_relative_needs_start),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(0, 5, 15, 30, 60).forEach { minutes ->
              val label =
                if (minutes == 0) stringResource(R.string.task_editor_reminder_offset_at_start)
                else stringResource(R.string.task_editor_reminder_offset_minutes, minutes)
              FilterChip(
                selected = reminderOffsetMinutes == minutes,
                onClick = {
                  reminderOffsetMinutes = minutes
                  reminderError = null
                },
                label = { Text(label) },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("task_editor_reminder_offset_$minutes"),
              )
            }
          }
        } else if (reminderMode == EditorReminderMode.EXPLICIT) {
          OutlinedTextField(
            value = explicitReminderTime,
            onValueChange = {
              explicitReminderTime = it
              reminderError = null
            },
            label = { Text(stringResource(R.string.task_editor_reminder_time_label)) },
            singleLine = true,
            isError = reminderError != null,
            modifier = Modifier.fillMaxWidth().testTag("task_editor_reminder_time_input"),
          )
        }

        reminderError?.let { msg ->
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("task_editor_reminder_error"),
          )
        }
      }

      // Recurrence section
      HorizontalDivider(color = semantic.borderSubtle)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Repeat,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = stringResource(R.string.task_editor_recurrence_section),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = recurrenceFrequency == null,
          onClick = {
            recurrenceFrequency = null
            recurrenceError = null
          },
          label = { Text(stringResource(R.string.task_editor_recurrence_none)) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_editor_recurrence_none"),
        )
        RecurrenceFrequency.entries.forEach { freq ->
          FilterChip(
            selected = recurrenceFrequency == freq,
            onClick = {
              recurrenceFrequency = freq
              recurrenceError = null
            },
            label = { Text(stringResource(freq.labelRes())) },
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("task_editor_recurrence_${freq.name.lowercase()}"),
          )
        }
      }

      if (recurrenceFrequency != null) {
        if (scheduledDate.isBlank()) {
          Text(
            text = stringResource(R.string.task_editor_recurrence_needs_date),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("task_editor_recurrence_needs_date_hint"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = recurrenceIntervalText,
            onValueChange = { raw ->
              recurrenceIntervalText = raw.filter { it.isDigit() }
              recurrenceError = null
            },
            label = { Text(stringResource(R.string.task_editor_recurrence_interval_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).testTag("task_editor_recurrence_interval_input"),
          )
          OutlinedTextField(
            value = recurrenceEndDate,
            onValueChange = {
              recurrenceEndDate = it
              recurrenceError = null
            },
            label = { Text(stringResource(R.string.task_editor_recurrence_end_date_label)) },
            singleLine = true,
            modifier = Modifier.weight(1.4f).testTag("task_editor_recurrence_end_date_input"),
          )
        }

        if (
          recurrenceFrequency == RecurrenceFrequency.WEEKLY ||
            recurrenceFrequency == RecurrenceFrequency.CUSTOM_DAYS
        ) {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            DayOfWeek.entries.forEach { day ->
              val bit = TaskRecurrenceRules.dayBit(day)
              val selected = (recurrenceDaysMask and bit) != 0
              FilterChip(
                selected = selected,
                onClick = {
                  recurrenceDaysMask =
                    if (selected) recurrenceDaysMask and bit.inv()
                    else recurrenceDaysMask or bit
                  recurrenceError = null
                },
                label = { Text(stringResource(day.shortLabelRes())) },
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .testTag("task_editor_recurrence_day_${day.name.lowercase()}"),
              )
            }
          }
        }

        Text(
          text = stringResource(R.string.task_editor_recurrence_schema_note),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("task_editor_recurrence_schema_note"),
        )

        recurrenceError?.let { msg ->
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("task_editor_recurrence_error"),
          )
        }
      }

      HorizontalDivider(color = semantic.borderSubtle)

      Text(
        text = stringResource(R.string.task_field_priority_section),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(TaskPriority.HIGH, TaskPriority.MEDIUM, TaskPriority.LOW).forEach { option ->
          FilterChip(
            selected = priority == option,
            onClick = { priority = option },
            label = { Text(stringResource(option.labelRes())) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("task_priority_${option.name.lowercase()}"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.task_field_category_section),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
          onClick = onManageCategoriesClick,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_manage_categories_btn"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(4.dp))
          Text(stringResource(R.string.category_manage))
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = selectedCategoryId == null,
          onClick = { selectedCategoryId = null },
          label = { Text(stringResource(R.string.category_none)) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("task_category_none"),
        )
        categories.forEach { cat ->
          val dotColor = CategoryTokens.resolveColor(cat.colorToken)
          FilterChip(
            selected = selectedCategoryId == cat.id,
            onClick = { selectedCategoryId = cat.id },
            leadingIcon = {
              Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
            },
            label = { Text(cat.name) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("task_category_${cat.id}"),
          )
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(stringResource(R.string.task_field_notes_label)) },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("task_notes_input"),
      )

      generalError?.let { msg ->
        Text(
          text = msg,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.testTag("task_general_error"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("task_cancel_btn"),
        ) {
          Text(stringResource(R.string.action_cancel))
        }
        Button(
          enabled = !isSaving,
          onClick = {
            titleError = null
            dateError = null
            startTimeError = null
            endTimeError = null
            reminderError = null
            recurrenceError = null
            generalError = null

            // Pre-validate optional reminder & recurrence BEFORE writing TaskEntity
            val freq = recurrenceFrequency
            val parsedRecurrenceInput =
              if (freq != null) {
                val interval = recurrenceIntervalText.toIntOrNull() ?: 0
                val recInput =
                  TaskRecurrenceInput(
                    frequency = freq,
                    interval = interval,
                    daysOfWeekMask = recurrenceDaysMask,
                    endDate = recurrenceEndDate.takeIf { it.isNotBlank() },
                  )
                val recValidation =
                  TaskRecurrenceRules.validateInput(
                    input = recInput,
                    taskScheduledDate = scheduledDate.takeIf { it.isNotBlank() },
                  )
                if (recValidation is TaskDomainResult.Failure) {
                  recurrenceError = recValidation.errors.first().toLocalizedMessage(context)
                  return@Button
                }
                recInput
              } else {
                null
              }

            if (canConfigureReminder && reminderMode != EditorReminderMode.NONE) {
              val trimmedDate = scheduledDate.trim()
              if (trimmedDate.isEmpty()) {
                reminderError = TaskReminderError.MissingScheduledDate.toLocalizedMessage(context)
                return@Button
              }
              if (TaskRules.parseStrictIsoDate(trimmedDate) == null) {
                dateError = TaskValidationError.InvalidScheduledDate(trimmedDate).toLocalizedMessage(context)
                return@Button
              }
              if (reminderMode == EditorReminderMode.RELATIVE && startTime.isBlank()) {
                reminderError =
                  TaskReminderError.RelativeReminderRequiresStartTime.toLocalizedMessage(context)
                return@Button
              }
              if (
                reminderMode == EditorReminderMode.EXPLICIT &&
                  TaskRules.parseStrictTime(explicitReminderTime) == null
              ) {
                reminderError =
                  TaskReminderError.InvalidTriggerTime(explicitReminderTime).toLocalizedMessage(context)
                return@Button
              }
            }

            isSaving = true
            scope.launch {
              try {
                val input =
                  TaskInput(
                    title = title,
                    description = description,
                    scheduledDate = scheduledDate,
                    startTime = startTime,
                    endTime = endTime,
                    priority = priority,
                    categoryId = selectedCategoryId,
                    notes = notes,
                  )
                val result =
                  if (existingTask == null) {
                    taskUseCases.createTask(input)
                  } else {
                    taskUseCases.updateTask(existingTask.id, input)
                  }
                when (result) {
                  is TaskDomainResult.Failure -> {
                    result.errors.forEach { err ->
                      val localized = err.toLocalizedMessage(context)
                      when (err) {
                        TaskValidationError.EmptyTitle -> titleError = localized
                        is TaskValidationError.InvalidScheduledDate -> dateError = localized
                        is TaskValidationError.InvalidStartTime -> startTimeError = localized
                        is TaskValidationError.InvalidEndTime,
                        TaskValidationError.EndTimeWithoutStartTime,
                        TaskValidationError.EndTimeBeforeStartTime -> endTimeError = localized
                        is TaskValidationError.InvalidRecurrenceInterval,
                        is TaskValidationError.InvalidRecurrenceEndDate,
                        TaskValidationError.RecurrenceEndDateBeforeScheduledDate,
                        TaskValidationError.RecurrenceRequiresScheduledDate,
                        TaskValidationError.RecurrenceRequiresDaysMask -> recurrenceError = localized
                        is TaskValidationError.CategoryNotFound,
                        is TaskValidationError.TaskNotFound,
                        is TaskValidationError.InvalidStatusTransition -> generalError = localized
                      }
                    }
                    return@launch
                  }

                  is TaskDomainResult.Success -> {
                    val savedTask = result.value
                    if (parsedRecurrenceInput != null) {
                      when (val recResult = taskUseCases.saveTaskRecurrence(savedTask.id, parsedRecurrenceInput)) {
                        is TaskDomainResult.Failure -> {
                          recurrenceError = recResult.errors.first().toLocalizedMessage(context)
                          return@launch
                        }
                        is TaskDomainResult.Success -> Unit
                      }
                    } else if (hadExistingRecurrence && existingTask != null) {
                      taskUseCases.removeTaskRecurrence(savedTask.id)
                    }

                    if (canConfigureReminder && taskReminderUseCases != null) {
                      val reminderSaveResult: TaskReminderResult<*>? =
                        when (reminderMode) {
                          EditorReminderMode.NONE -> null
                          EditorReminderMode.RELATIVE ->
                            taskReminderUseCases.createRelativeReminder(
                              taskId = savedTask.id,
                              offsetMinutes = reminderOffsetMinutes,
                            )
                          EditorReminderMode.EXPLICIT ->
                            taskReminderUseCases.createExplicitReminder(
                              taskId = savedTask.id,
                              triggerTime = explicitReminderTime,
                            )
                        }
                      if (reminderSaveResult is TaskReminderResult.Failure) {
                        reminderError = reminderSaveResult.error.toLocalizedMessage(context)
                        return@launch
                      }
                    }

                    onOutboxMutation?.invoke()
                    onSaved(savedTask)
                  }
                }
              } finally {
                isSaving = false
              }
            }
          },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("task_save_btn"),
        ) {
          Text(stringResource(R.string.action_save))
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}
