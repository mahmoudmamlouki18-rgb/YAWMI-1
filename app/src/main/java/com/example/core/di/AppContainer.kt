package com.example.core.di

import android.content.Context
import com.example.core.preferences.AppAppearanceRepository
import com.example.core.preferences.DataStoreAppAppearanceRepository
import com.example.core.reminder.AlarmManagerScheduler
import com.example.core.reminder.AlarmOutboxDispatcher
import com.example.core.reminder.AndroidSystemAlarmGateway
import com.example.core.reminder.AndroidSystemNotificationGateway
import com.example.core.reminder.DispatchRunSummary
import com.example.core.reminder.DispatcherTestHooks
import com.example.core.reminder.NoOpOutboxDispatchScheduler
import com.example.core.reminder.NotificationDeliveryEngine
import com.example.core.reminder.OutboxDispatchScheduler
import com.example.core.reminder.ReconcileResult
import com.example.core.reminder.ReminderReconciler
import com.example.core.reminder.SystemAlarmGateway
import com.example.core.reminder.SystemNotificationGateway
import com.example.core.reminder.UserUnlockGuard
import com.example.core.reminder.WorkManagerOutboxDispatchScheduler
import com.example.core.time.LocalClock
import com.example.core.time.SystemLocalClock
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.entity.TaskReminderDeliveryEntity
import com.example.data.repository.ReminderOutboxCoordinator
import com.example.data.repository.RoomCategoryRepository
import com.example.data.repository.RoomGoalRepository
import com.example.data.repository.RoomHabitRepository
import com.example.data.repository.RoomNoteRepository
import com.example.data.repository.RoomReminderSyncRepository
import com.example.data.repository.RoomTaskRepository
import com.example.domain.category.CategoryUseCases
import com.example.domain.repository.CategoryRepository
import com.example.domain.repository.GoalRepository
import com.example.domain.repository.HabitRepository
import com.example.domain.repository.NoteRepository
import com.example.domain.repository.ReminderSyncRepository
import com.example.domain.repository.TaskRepository
import com.example.domain.task.TaskReminderUseCases
import com.example.domain.task.TaskUseCases
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

interface AppContainer {
  val appearanceRepository: AppAppearanceRepository
  val localClock: LocalClock
  val database: YawmiDatabase
  val categoryRepository: CategoryRepository
  val taskRepository: TaskRepository
  val habitRepository: HabitRepository
  val goalRepository: GoalRepository
  val noteRepository: NoteRepository
  val reminderSyncRepository: ReminderSyncRepository
  val taskUseCases: TaskUseCases
  val taskReminderUseCases: TaskReminderUseCases
    get() = TaskReminderUseCases(taskRepository, reminderSyncRepository, localClock)
  val categoryUseCases: CategoryUseCases
  val alarmManagerScheduler: AlarmManagerScheduler
  val notificationDeliveryEngine: NotificationDeliveryEngine
  val alarmOutboxDispatcher: AlarmOutboxDispatcher
  val reminderReconciler: ReminderReconciler
  val outboxDispatchScheduler: OutboxDispatchScheduler
    get() = NoOpOutboxDispatchScheduler

  suspend fun dispatchOutboxNow(reason: String = "mutation"): DispatchRunSummary =
    alarmOutboxDispatcher.dispatchPending().also { summary ->
      if (summary.shouldScheduleRetry) {
        outboxDispatchScheduler.enqueueDeferredDispatch(reason)
      }
    }

  suspend fun reconcileRemindersNow(reason: String = "reconcile"): ReconcileResult =
    reminderReconciler.reconcile(reason)

  fun triggerOutboxDispatchAsync(reason: String = "ui_mutation") = Unit

  fun triggerReconcileAsync(reason: String = "lifecycle") = Unit
}

class DefaultAppContainer(
  context: Context,
  databaseProvider: ((Context) -> YawmiDatabase)? = null,
  localClockProvider: (() -> LocalClock)? = null,
  alarmGatewayProvider: ((Context) -> SystemAlarmGateway)? = null,
  notificationGatewayProvider: ((Context) -> SystemNotificationGateway)? = null,
  outboxDispatchSchedulerProvider: ((Context) -> OutboxDispatchScheduler)? = null,
  private val dispatcherTestHooks: DispatcherTestHooks = DispatcherTestHooks(),
  private val onAfterNotifyBeforeCommit: (suspend (TaskReminderDeliveryEntity) -> Unit)? = null,
) : AppContainer {
  private val appContext = context.applicationContext
  private val isCustomTestDatabase = databaseProvider != null
  private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override val appearanceRepository: AppAppearanceRepository by lazy {
    DataStoreAppAppearanceRepository(appContext)
  }

  override val localClock: LocalClock by lazy {
    localClockProvider?.invoke() ?: SystemLocalClock()
  }

  override val database: YawmiDatabase by lazy {
    databaseProvider?.invoke(appContext) ?: YawmiDatabase.build(appContext)
  }

  private val outboxCoordinator: ReminderOutboxCoordinator by lazy {
    ReminderOutboxCoordinator(
      appPackageName = appContext.packageName,
      appMetadataDao = database.appMetadataDao(),
      reminderDao = database.reminderDao(),
      alarmSyncOutboxDao = database.alarmSyncOutboxDao(),
    )
  }

  private val alarmGateway: SystemAlarmGateway by lazy {
    alarmGatewayProvider?.invoke(appContext) ?: AndroidSystemAlarmGateway(appContext)
  }

  private val notificationGateway: SystemNotificationGateway by lazy {
    notificationGatewayProvider?.invoke(appContext) ?: AndroidSystemNotificationGateway(appContext)
  }

  override val outboxDispatchScheduler: OutboxDispatchScheduler by lazy {
    outboxDispatchSchedulerProvider?.invoke(appContext)
      ?: if (isCustomTestDatabase) NoOpOutboxDispatchScheduler
      else WorkManagerOutboxDispatchScheduler(appContext)
  }

  override val categoryRepository: CategoryRepository by lazy {
    RoomCategoryRepository(database.categoryDao())
  }

  override val taskRepository: TaskRepository by lazy {
    RoomTaskRepository(
      database = database,
      taskDao = database.taskDao(),
      recurrenceDao = database.recurrenceDao(),
      reminderDao = database.reminderDao(),
      deliveryDao = database.reminderDeliveryDao(),
      outboxCoordinator = outboxCoordinator,
      localClock = localClock,
      goalDao = database.goalDao(),
    )
  }

  override val habitRepository: HabitRepository by lazy {
    RoomHabitRepository(
      database = database,
      habitDao = database.habitDao(),
      recurrenceDao = database.recurrenceDao(),
      reminderDao = database.reminderDao(),
      deliveryDao = database.reminderDeliveryDao(),
      outboxCoordinator = outboxCoordinator,
    )
  }

  override val goalRepository: GoalRepository by lazy {
    RoomGoalRepository(
      database = database,
      goalDao = database.goalDao(),
      reminderDao = database.reminderDao(),
      deliveryDao = database.reminderDeliveryDao(),
      outboxCoordinator = outboxCoordinator,
    )
  }

  override val noteRepository: NoteRepository by lazy {
    RoomNoteRepository(database.noteDao())
  }

  override val reminderSyncRepository: ReminderSyncRepository by lazy {
    RoomReminderSyncRepository(
      database = database,
      reminderDao = database.reminderDao(),
      deliveryDao = database.reminderDeliveryDao(),
      outboxDao = database.alarmSyncOutboxDao(),
      metadataDao = database.appMetadataDao(),
      outboxCoordinator = outboxCoordinator,
    )
  }

  override val taskUseCases: TaskUseCases by lazy {
    TaskUseCases(
      taskRepository = taskRepository,
      categoryRepository = categoryRepository,
      localClock = localClock,
    )
  }

  override val taskReminderUseCases: TaskReminderUseCases by lazy {
    TaskReminderUseCases(
      taskRepository = taskRepository,
      reminderSyncRepository = reminderSyncRepository,
      localClock = localClock,
    )
  }

  override val categoryUseCases: CategoryUseCases by lazy {
    CategoryUseCases(
      categoryRepository = categoryRepository,
      localClock = localClock,
    )
  }

  override val alarmManagerScheduler: AlarmManagerScheduler by lazy {
    AlarmManagerScheduler(alarmGateway = alarmGateway)
  }

  override val notificationDeliveryEngine: NotificationDeliveryEngine by lazy {
    NotificationDeliveryEngine(
      context = appContext,
      database = database,
      taskDao = database.taskDao(),
      reminderDao = database.reminderDao(),
      deliveryDao = database.reminderDeliveryDao(),
      outboxCoordinator = outboxCoordinator,
      notificationGateway = notificationGateway,
      alarmGateway = alarmGateway,
      localClock = localClock,
      outboxDispatchScheduler = outboxDispatchScheduler,
      onAfterNotifyBeforeCommit = onAfterNotifyBeforeCommit,
    )
  }

  override val alarmOutboxDispatcher: AlarmOutboxDispatcher by lazy {
    AlarmOutboxDispatcher(
      database = database,
      appMetadataDao = database.appMetadataDao(),
      outboxDao = database.alarmSyncOutboxDao(),
      reminderDao = database.reminderDao(),
      taskDao = database.taskDao(),
      deliveryDao = database.reminderDeliveryDao(),
      alarmScheduler = alarmManagerScheduler,
      notificationGateway = notificationGateway,
      notificationDeliveryEngine = notificationDeliveryEngine,
      localClock = localClock,
      testHooks = dispatcherTestHooks,
    )
  }

  override val reminderReconciler: ReminderReconciler by lazy {
    ReminderReconciler(
      context = appContext,
      database = database,
      taskDao = database.taskDao(),
      reminderDao = database.reminderDao(),
      deliveryDao = database.reminderDeliveryDao(),
      outboxDao = database.alarmSyncOutboxDao(),
      outboxCoordinator = outboxCoordinator,
      notificationDeliveryEngine = notificationDeliveryEngine,
      alarmOutboxDispatcher = alarmOutboxDispatcher,
      localClock = localClock,
    )
  }

  override fun triggerOutboxDispatchAsync(reason: String) {
    if (!UserUnlockGuard.isUserUnlocked(appContext)) return
    backgroundScope.launch {
      runCatching { dispatchOutboxNow(reason) }
    }
  }

  override fun triggerReconcileAsync(reason: String) {
    if (!UserUnlockGuard.isUserUnlocked(appContext)) return
    backgroundScope.launch {
      runCatching { reconcileRemindersNow(reason) }
    }
  }
}
