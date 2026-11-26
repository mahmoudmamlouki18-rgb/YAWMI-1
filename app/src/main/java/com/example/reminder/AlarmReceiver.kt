package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.YawmiApplication
import com.example.core.di.AppContainer
import com.example.core.reminder.UserUnlockGuard
import com.example.data.local.db.PendingIntentIdentitySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context?, intent: Intent?) {
    if (context == null || intent == null) return
    if (intent.action != PendingIntentIdentitySnapshot.ACTION_FIRE_REMINDER) return
    if (!UserUnlockGuard.isUserUnlocked(context)) return

    val app = context.applicationContext as? YawmiApplication ?: return
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        processIntent(app.container, intent)
      } finally {
        pendingResult.finish()
      }
    }
  }

  internal suspend fun processIntent(
    container: AppContainer,
    intent: Intent,
  ) {
    if (intent.action != PendingIntentIdentitySnapshot.ACTION_FIRE_REMINDER) return
    container.notificationDeliveryEngine.handleAlarmBroadcast(intent)
  }
}
