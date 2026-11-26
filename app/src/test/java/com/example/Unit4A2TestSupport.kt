package com.example

import android.content.Context
import com.example.core.di.DefaultAppContainer
import com.example.core.reminder.DispatcherTestHooks
import com.example.core.reminder.OutboxDispatchScheduler
import com.example.core.reminder.ReminderNotificationPayload
import com.example.core.reminder.SystemAlarmGateway
import com.example.core.reminder.SystemNotificationGateway
import com.example.core.time.GreetingPeriod
import com.example.core.time.LocalClock
import com.example.data.local.db.YawmiDatabase
import com.example.data.local.entity.AlarmSyncOutboxEntity
import com.example.data.local.entity.TaskReminderDeliveryEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

internal class Unit4A2TestClock(
  date: LocalDate = LocalDate.of(2026, 11, 25),
  time: LocalTime = LocalTime.of(9, 0),
  var zone: ZoneId = ZoneId.of("UTC"),
) : LocalClock {
  var epochMs: Long = ZonedDateTime.of(date, time, zone).toInstant().toEpochMilli()

  fun setDateTime(
    date: LocalDate,
    time: LocalTime,
    zoneId: ZoneId = zone,
  ) {
    zone = zoneId
    epochMs = ZonedDateTime.of(date, time, zoneId).toInstant().toEpochMilli()
  }

  fun advanceMillis(ms: Long) {
    epochMs += ms
  }

  fun advanceMinutes(minutes: Long) {
    epochMs += minutes * 60_000L
  }

  override fun currentDate(): LocalDate = Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()

  override fun currentTime(): LocalTime = Instant.ofEpochMilli(epochMs).atZone(zone).toLocalTime()

  override fun currentEpochMs(): Long = epochMs

  override fun greetingPeriod(): GreetingPeriod = GreetingPeriod.MORNING

  override fun zoneId(): ZoneId = zone
}

internal data class ScheduledAlarmCall(
  val outbox: AlarmSyncOutboxEntity,
  val triggerAtEpochMs: Long,
  val exact: Boolean,
)

internal class RecordingAlarmGateway : SystemAlarmGateway {
  var exactAllowed: Boolean = true
  var throwSecurityOnExact: Boolean = false
  var scheduleFailure: Throwable? = null
  var cancelFailure: Throwable? = null

  val scheduledCalls = mutableListOf<ScheduledAlarmCall>()
  val cancelledCalls = mutableListOf<AlarmSyncOutboxEntity>()
  val activeAlarmsByRequestCode = mutableMapOf<Int, ScheduledAlarmCall>()

  override fun canScheduleExactAlarms(): Boolean = exactAllowed

  override fun scheduleExactAndAllowWhileIdle(
    outbox: AlarmSyncOutboxEntity,
    triggerAtEpochMs: Long,
  ) {
    if (throwSecurityOnExact) {
      throw SecurityException("Simulated exact alarm denial at runtime")
    }
    scheduleFailure?.let { throw it }
    val call = ScheduledAlarmCall(outbox, triggerAtEpochMs, exact = true)
    scheduledCalls += call
    activeAlarmsByRequestCode[outbox.requestCode] = call
  }

  override fun scheduleInexactAndAllowWhileIdle(
    outbox: AlarmSyncOutboxEntity,
    triggerAtEpochMs: Long,
  ) {
    scheduleFailure?.let { throw it }
    val call = ScheduledAlarmCall(outbox, triggerAtEpochMs, exact = false)
    scheduledCalls += call
    activeAlarmsByRequestCode[outbox.requestCode] = call
  }

  override fun cancelAlarm(outbox: AlarmSyncOutboxEntity) {
    cancelFailure?.let { throw it }
    cancelledCalls += outbox
    activeAlarmsByRequestCode.remove(outbox.requestCode)
  }
}

internal data class PostedNotificationRecord(
  val tag: String,
  val id: Int,
  val payload: ReminderNotificationPayload,
)

internal class RecordingNotificationGateway : SystemNotificationGateway {
  var postPermissionGranted: Boolean = true
  var notificationsEnabled: Boolean = true
  var channelEnabled: Boolean = true
  var notifyFailure: Throwable? = null

  val activeNotifications = mutableMapOf<Pair<String, Int>, PostedNotificationRecord>()
  val postedHistory = mutableListOf<PostedNotificationRecord>()
  val cancelledHistory = mutableListOf<Pair<String, Int>>()

  override fun hasPostNotificationsPermission(): Boolean = postPermissionGranted

  override fun areNotificationsEnabled(): Boolean = notificationsEnabled

  override fun ensureChannelAndCheckEnabled(): Boolean = channelEnabled

  override fun isNotificationActive(tag: String, id: Int): Boolean =
    activeNotifications.containsKey(tag to id)

  override fun notify(
    tag: String,
    id: Int,
    payload: ReminderNotificationPayload,
  ) {
    notifyFailure?.let { throw it }
    val record = PostedNotificationRecord(tag, id, payload)
    postedHistory += record
    activeNotifications[tag to id] = record
  }

  override fun cancel(tag: String, id: Int) {
    cancelledHistory += (tag to id)
    activeNotifications.remove(tag to id)
  }
}

internal class RecordingDispatchScheduler : OutboxDispatchScheduler {
  val enqueuedReasons = mutableListOf<String>()

  override fun enqueueDeferredDispatch(reason: String) {
    enqueuedReasons += reason
  }
}

internal class SimulatedCrashException(message: String) : RuntimeException(message)

internal fun createTestAppContainer(
  context: Context,
  db: YawmiDatabase,
  clock: Unit4A2TestClock,
  alarmGateway: SystemAlarmGateway = RecordingAlarmGateway(),
  notificationGateway: SystemNotificationGateway = RecordingNotificationGateway(),
  dispatchScheduler: OutboxDispatchScheduler = RecordingDispatchScheduler(),
  dispatcherTestHooks: DispatcherTestHooks = DispatcherTestHooks(),
  onAfterNotifyBeforeCommit: (suspend (TaskReminderDeliveryEntity) -> Unit)? = null,
): DefaultAppContainer {
  return DefaultAppContainer(
    context = context,
    databaseProvider = { db },
    localClockProvider = { clock },
    alarmGatewayProvider = { alarmGateway },
    notificationGatewayProvider = { notificationGateway },
    outboxDispatchSchedulerProvider = { dispatchScheduler },
    dispatcherTestHooks = dispatcherTestHooks,
    onAfterNotifyBeforeCommit = onAfterNotifyBeforeCommit,
  )
}
