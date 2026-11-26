package com.example.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.YawmiApplication
import com.example.core.di.AppContainer
import com.example.core.reminder.UserUnlockGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SystemReconcileReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context?, intent: Intent?) {
    if (context == null || intent == null) return
    val action = intent.action ?: return
    if (action !in ALLOWED_ACTIONS) return
    if (!UserUnlockGuard.isUserUnlocked(context)) return

    val app = context.applicationContext as? YawmiApplication ?: return
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        processAction(app.container, action)
      } finally {
        pendingResult.finish()
      }
    }
  }

  internal suspend fun processAction(
    container: AppContainer,
    action: String,
  ) {
    if (action !in ALLOWED_ACTIONS) return
    container.reminderReconciler.reconcile(reason = action)
  }

  companion object {
    val ALLOWED_ACTIONS: Set<String> =
      setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_USER_UNLOCKED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED,
        "android.intent.action.TIME_SET",
        Intent.ACTION_TIMEZONE_CHANGED,
        AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
      )
  }
}
