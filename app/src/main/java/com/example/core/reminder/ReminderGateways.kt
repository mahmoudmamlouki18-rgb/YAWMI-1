package com.example.core.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.UserManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.YawmiApplication
import com.example.data.local.entity.AlarmSyncOutboxEntity
import java.util.concurrent.TimeUnit

object ReminderIntentExtras {
  const val EXTRA_REMINDER_ID = "extra_reminder_id"
  const val EXTRA_OWNER_TYPE = "extra_owner_type"
  const val EXTRA_SCHEDULE_REVISION = "extra_schedule_revision"
  const val EXTRA_TASK_ID = "extra_task_id"
}

object UserUnlockGuard {
  fun isUserUnlocked(context: Context): Boolean {
    val userManager = context.getSystemService(UserManager::class.java) ?: return true
    return userManager.isUserUnlocked
  }
}

interface SystemAlarmGateway {
  fun canScheduleExactAlarms(): Boolean

  fun scheduleExactAndAllowWhileIdle(outbox: AlarmSyncOutboxEntity, triggerAtEpochMs: Long)

  fun scheduleInexactAndAllowWhileIdle(outbox: AlarmSyncOutboxEntity, triggerAtEpochMs: Long)

  fun cancelAlarm(outbox: AlarmSyncOutboxEntity)
}

class AndroidSystemAlarmGateway(
  context: Context,
) : SystemAlarmGateway {
  private val appContext = context.applicationContext
  private val alarmManager: AlarmManager =
    appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

  override fun canScheduleExactAlarms(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }
  }

  override fun scheduleExactAndAllowWhileIdle(outbox: AlarmSyncOutboxEntity, triggerAtEpochMs: Long) {
    val pendingIntent = buildPendingIntent(outbox)
    alarmManager.setExactAndAllowWhileIdle(
      AlarmManager.RTC_WAKEUP,
      triggerAtEpochMs,
      pendingIntent,
    )
  }

  override fun scheduleInexactAndAllowWhileIdle(outbox: AlarmSyncOutboxEntity, triggerAtEpochMs: Long) {
    val pendingIntent = buildPendingIntent(outbox)
    alarmManager.setAndAllowWhileIdle(
      AlarmManager.RTC_WAKEUP,
      triggerAtEpochMs,
      pendingIntent,
    )
  }

  override fun cancelAlarm(outbox: AlarmSyncOutboxEntity) {
    val pendingIntent = buildPendingIntent(outbox)
    alarmManager.cancel(pendingIntent)
    pendingIntent.cancel()
  }

  fun buildPendingIntent(outbox: AlarmSyncOutboxEntity): PendingIntent {
    val intent = buildIntent(outbox)
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getBroadcast(
      appContext,
      outbox.requestCode,
      intent,
      flags,
    )
  }

  fun buildIntent(outbox: AlarmSyncOutboxEntity): Intent {
    val intent = Intent(outbox.actionName)
    intent.setPackage(outbox.packageName)
    intent.component = ComponentName(outbox.packageName, outbox.component)
    val uri = Uri.parse(outbox.dataUri)
    if (!outbox.mimeType.isNullOrBlank()) {
      intent.setDataAndType(uri, outbox.mimeType)
    } else {
      intent.data = uri
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !outbox.intentIdentifier.isNullOrEmpty()) {
      intent.identifier = outbox.intentIdentifier
    }
    if (outbox.categoriesCanonical.isNotBlank()) {
      outbox.categoriesCanonical
        .split(',')
        .asSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .forEach { intent.addCategory(it) }
    }
    intent.putExtra(ReminderIntentExtras.EXTRA_REMINDER_ID, outbox.reminderId)
    intent.putExtra(ReminderIntentExtras.EXTRA_OWNER_TYPE, outbox.ownerType.name)
    outbox.targetScheduleRevision?.let { rev ->
      intent.putExtra(ReminderIntentExtras.EXTRA_SCHEDULE_REVISION, rev)
    }
    return intent
  }
}

data class ReminderNotificationPayload(
  val title: String,
  val body: String,
  val taskId: String,
  val onlyAlertOnce: Boolean = false,
)

interface SystemNotificationGateway {
  fun hasPostNotificationsPermission(): Boolean

  fun areNotificationsEnabled(): Boolean

  fun ensureChannelAndCheckEnabled(): Boolean

  fun isNotificationActive(tag: String, id: Int): Boolean

  fun notify(tag: String, id: Int, payload: ReminderNotificationPayload)

  fun cancel(tag: String, id: Int)
}

class AndroidSystemNotificationGateway(
  context: Context,
) : SystemNotificationGateway {
  private val appContext = context.applicationContext
  private val notificationManager: NotificationManager =
    appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

  override fun hasPostNotificationsPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  override fun areNotificationsEnabled(): Boolean =
    NotificationManagerCompat.from(appContext).areNotificationsEnabled()

  override fun ensureChannelAndCheckEnabled(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val existing = notificationManager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.notification_channel_task_reminders_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description =
              appContext.getString(R.string.notification_channel_task_reminders_desc)
            enableVibration(true)
          }
        notificationManager.createNotificationChannel(channel)
      }
      val resolved = notificationManager.getNotificationChannel(CHANNEL_ID)
      return resolved == null || resolved.importance != NotificationManager.IMPORTANCE_NONE
    }
    return true
  }

  override fun isNotificationActive(tag: String, id: Int): Boolean {
    return notificationManager.activeNotifications.any { sbn ->
      sbn.tag == tag && sbn.id == id
    }
  }

  @SuppressLint("MissingPermission")
  override fun notify(tag: String, id: Int, payload: ReminderNotificationPayload) {
    ensureChannelAndCheckEnabled()
    val launchIntent =
      Intent(appContext, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(ReminderIntentExtras.EXTRA_TASK_ID, payload.taskId)
      }
    val contentIntent =
      PendingIntent.getActivity(
        appContext,
        payload.taskId.hashCode(),
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notification =
      NotificationCompat.Builder(appContext, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_reminder)
        .setContentTitle(payload.title)
        .setContentText(payload.body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setAutoCancel(true)
        .setOnlyAlertOnce(payload.onlyAlertOnce)
        .setContentIntent(contentIntent)
        .build()

    notificationManager.notify(tag, id, notification)
  }

  override fun cancel(tag: String, id: Int) {
    notificationManager.cancel(tag, id)
  }

  companion object {
    const val CHANNEL_ID = "yawmi_task_reminders"
  }
}

interface OutboxDispatchScheduler {
  fun enqueueDeferredDispatch(reason: String)
}

object NoOpOutboxDispatchScheduler : OutboxDispatchScheduler {
  override fun enqueueDeferredDispatch(reason: String) = Unit
}

class WorkManagerOutboxDispatchScheduler(
  context: Context,
) : OutboxDispatchScheduler {
  private val appContext = context.applicationContext

  override fun enqueueDeferredDispatch(reason: String) {
    val request =
      OneTimeWorkRequestBuilder<AlarmOutboxWorker>()
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10L, TimeUnit.SECONDS)
        .build()
    runCatching {
      WorkManager.getInstance(appContext)
        .enqueueUniqueWork(
          UNIQUE_WORK_NAME,
          ExistingWorkPolicy.APPEND_OR_REPLACE,
          request,
        )
    }
  }

  companion object {
    const val UNIQUE_WORK_NAME = "yawmi_alarm_outbox_dispatch"
  }
}

class AlarmOutboxWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
  override suspend fun doWork(): Result {
    if (!UserUnlockGuard.isUserUnlocked(applicationContext)) {
      return Result.retry()
    }
    val app = applicationContext as? YawmiApplication ?: return Result.failure()
    val summary = app.container.alarmOutboxDispatcher.dispatchPending()
    return if (summary.shouldScheduleRetry) Result.retry() else Result.success()
  }
}
