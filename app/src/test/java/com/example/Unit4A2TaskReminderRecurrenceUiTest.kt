package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.di.DefaultAppContainer
import com.example.core.i18n.ProvideYawmiLocale
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.entity.OutboxAction
import com.example.data.local.entity.RecurrenceFrequency
import com.example.data.local.entity.ReminderScheduleState
import com.example.domain.task.TaskDomainResult
import com.example.domain.task.TaskInput
import com.example.domain.task.TaskRecurrenceRules
import com.example.domain.task.TaskReminderResult
import com.example.feature.tasks.components.TaskEditorSheet
import com.example.feature.tasks.detail.TaskDetailScreen
import com.example.ui.theme.YawmiTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Unit4A2TaskReminderRecurrenceUiTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var db: YawmiDatabase
  private lateinit var clock: Unit4A2TestClock
  private lateinit var alarmGateway: RecordingAlarmGateway
  private lateinit var notificationGateway: RecordingNotificationGateway
  private lateinit var container: DefaultAppContainer

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = YawmiDatabase.inMemory(context)
    clock = Unit4A2TestClock(date = LocalDate.of(2026, 11, 25), time = LocalTime.of(9, 0))
    alarmGateway = RecordingAlarmGateway()
    notificationGateway = RecordingNotificationGateway()
    container =
      createTestAppContainer(
        context = context,
        db = db,
        clock = clock,
        alarmGateway = alarmGateway,
        notificationGateway = notificationGateway,
      )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun taskEditorSheet_createsTaskWithRelativeReminderAndCustomRecurrence() {
    var savedTaskId: String? = null
    composeTestRule.setContent {
      ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
        YawmiTheme(themeMode = AppThemeMode.LIGHT) {
          TaskEditorSheet(
            existingTask = null,
            categories = emptyList(),
            taskUseCases = container.taskUseCases,
            localClock = clock,
            onManageCategoriesClick = {},
            onSaved = { savedTaskId = it.id },
            onDismiss = {},
            taskReminderUseCases = container.taskReminderUseCases,
            taskRepository = container.taskRepository,
            onOutboxMutation = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("task_title_input").performScrollTo().performTextInput("Deep Work")
    composeTestRule.onNodeWithTag("task_date_today").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("task_start_time_input").performScrollTo().performTextInput("14:00")

    composeTestRule.onNodeWithTag("task_editor_reminder_relative").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("task_editor_reminder_offset_15").performScrollTo().performClick()

    composeTestRule.onNodeWithTag("task_editor_recurrence_weekly").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("task_editor_recurrence_interval_input").performScrollTo()
    composeTestRule.onNodeWithTag("task_editor_recurrence_interval_input").performTextClearance()
    composeTestRule.onNodeWithTag("task_editor_recurrence_interval_input").performTextInput("2")
    composeTestRule.onNodeWithTag("task_editor_recurrence_day_monday").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("task_editor_recurrence_day_wednesday").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("task_editor_recurrence_end_date_input").performScrollTo().performTextInput("2026-12-31")

    composeTestRule.onNodeWithTag("task_save_btn").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) { savedTaskId != null }

    runBlocking {
      val taskId = savedTaskId!!
      val task = container.taskRepository.getById(taskId)!!
      assertEquals("Deep Work", task.title)
      assertEquals("2026-11-25", task.scheduledDate)
      assertEquals("14:00", task.startTime)

      val recurrence = container.taskRepository.getTaskRecurrence(taskId)!!
      assertEquals(RecurrenceFrequency.WEEKLY, recurrence.frequency)
      assertEquals(2, recurrence.interval)
      assertEquals("2026-12-31", recurrence.endDate)
      assertEquals(
        setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        TaskRecurrenceRules.daysFromMask(recurrence.daysOfWeekMask),
      )

      val reminders = container.reminderSyncRepository.getTaskReminders(taskId)
      assertEquals(1, reminders.size)
      assertEquals(15, reminders.single().offsetMinutes)
      assertEquals("2026-11-25", reminders.single().triggerDate)
      assertEquals("13:45", reminders.single().triggerTime)

      val outbox = db.alarmSyncOutboxDao().getAllOrdered()
      assertEquals(1, outbox.size)
      assertEquals(OutboxAction.SCHEDULE_ALARM, outbox.single().action)
    }
  }

  @Test
  fun taskEditorSheet_rejectsRelativeReminderWithoutStartTime_andNeverInventsDefaultTime() {
    var savedTaskId: String? = null
    composeTestRule.setContent {
      ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
        YawmiTheme(themeMode = AppThemeMode.LIGHT) {
          TaskEditorSheet(
            existingTask = null,
            categories = emptyList(),
            taskUseCases = container.taskUseCases,
            localClock = clock,
            onManageCategoriesClick = {},
            onSaved = { savedTaskId = it.id },
            onDismiss = {},
            taskReminderUseCases = container.taskReminderUseCases,
            taskRepository = container.taskRepository,
            onOutboxMutation = {},
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("task_title_input").performScrollTo().performTextInput("No Start Time")
    composeTestRule.onNodeWithTag("task_date_today").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("task_editor_reminder_relative").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("task_save_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Rejected cleanly with explicit validation error and NO task persisted
    composeTestRule.onNodeWithTag("task_editor_reminder_error").performScrollTo().assertIsDisplayed()
    assertNull(savedTaskId)
    runBlocking { assertTrue(container.taskRepository.observeAllTasks().first().isEmpty()) }

    // Switch to explicit time reminder -> succeeds without inventing startTime
    composeTestRule.onNodeWithTag("task_editor_reminder_explicit").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("task_editor_reminder_time_input").performScrollTo().performTextInput("16:30")
    composeTestRule.onNodeWithTag("task_save_btn").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) { savedTaskId != null }

    runBlocking {
      val savedTask = container.taskRepository.getById(savedTaskId!!)!!
      assertNull(savedTask.startTime)
      val reminder = container.reminderSyncRepository.getTaskReminders(savedTask.id).single()
      assertEquals(0, reminder.offsetMinutes)
      assertEquals("16:30", reminder.triggerTime)
    }
  }

  @Test
  fun taskDetailScreen_displaysPermissionBanner_snoozesWithoutMutatingTask_andSupportsArabicRtl() {
    val shadowApp = Shadows.shadowOf(context.applicationContext as Application)
    shadowApp.denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

    val (taskId, reminderId) =
      runBlocking {
        val task =
          (container.taskUseCases.createTask(
            TaskInput(title = "مراجعة يومية", scheduledDate = "2026-11-25", startTime = "14:00")
          ) as TaskDomainResult.Success)
            .value
        val reminder =
          (container.taskReminderUseCases.createRelativeReminder(task.id, 15)
            as TaskReminderResult.Success)
            .value
        container.alarmOutboxDispatcher.dispatchPending("ui_setup")
        task.id to reminder.id
      }

    composeTestRule.setContent {
      ProvideYawmiLocale(language = AppLanguage.ARABIC) {
        YawmiTheme(themeMode = AppThemeMode.LIGHT) {
          TaskDetailScreen(
            taskId = taskId,
            taskRepository = container.taskRepository,
            taskUseCases = container.taskUseCases,
            categoryUseCases = container.categoryUseCases,
            localClock = clock,
            onNavigateBack = {},
            taskReminderUseCases = container.taskReminderUseCases,
            reminderSyncRepository = container.reminderSyncRepository,
            onOutboxMutation = {},
          )
        }
      }
    }

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithTag("task_detail_reminder_item_$reminderId").fetchSemanticsNodes().isNotEmpty()
    }

    // Permission banner shown when POST_NOTIFICATIONS denied
    composeTestRule
      .onNodeWithTag("task_detail_notification_permission_banner")
      .performScrollTo()
      .assertIsDisplayed()

    // Reminder time + schedule state displayed
    composeTestRule
      .onNodeWithTag("task_detail_reminder_time_$reminderId")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("task_detail_reminder_schedule_badge_$reminderId")
      .performScrollTo()
      .assertIsDisplayed()

    // Snooze +10m from clock 09:00 -> 09:10 WITHOUT mutating Task scheduledDate or startTime
    composeTestRule
      .onNodeWithTag("task_detail_reminder_snooze_10_$reminderId")
      .performScrollTo()
      .performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      runBlocking { db.reminderDao().getTaskReminderById(reminderId)?.triggerTime == "09:10" }
    }
    composeTestRule.waitForIdle()

    runBlocking {
      val updatedReminder = db.reminderDao().getTaskReminderById(reminderId)!!
      assertEquals("2026-11-25", updatedReminder.triggerDate)
      assertEquals("09:10", updatedReminder.triggerTime)
      assertEquals(ReminderScheduleState.PENDING_SYNC, updatedReminder.scheduleState)

      val untouchedTask = container.taskRepository.getById(taskId)!!
      assertEquals("2026-11-25", untouchedTask.scheduledDate)
      assertEquals("14:00", untouchedTask.startTime)
    }

    // Add Recurrence via TaskRecurrenceDialog
    composeTestRule
      .onNodeWithTag("task_detail_edit_recurrence_btn")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("task_detail_recurrence_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("task_detail_recurrence_dialog_freq_daily").performClick()
    composeTestRule.onNodeWithTag("task_detail_recurrence_dialog_save_btn").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule
        .onAllNodesWithTag("task_detail_recurrence_freq_badge")
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeTestRule.waitForIdle()

    runBlocking {
      val savedRecurrence = container.taskRepository.getTaskRecurrence(taskId)
      assertNotNull(savedRecurrence)
      assertEquals(RecurrenceFrequency.DAILY, savedRecurrence!!.frequency)
    }

    // Toggle reminder pause off -> PAUSED
    composeTestRule
      .onNodeWithTag("task_detail_reminder_toggle_$reminderId")
      .performScrollTo()
      .performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      runBlocking {
        db.reminderDao().getTaskReminderById(reminderId)?.scheduleState ==
          ReminderScheduleState.PAUSED
      }
    }
    composeTestRule.waitForIdle()
    runBlocking {
      val paused = db.reminderDao().getTaskReminderById(reminderId)!!
      assertEquals(ReminderScheduleState.PAUSED, paused.scheduleState)
    }

    // Arabic localized label rendered
    composeTestRule.onNodeWithText("التذكيرات").performScrollTo().assertIsDisplayed()
  }
}
