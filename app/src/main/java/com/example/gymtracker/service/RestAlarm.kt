package com.example.gymtracker.service

import android.app.*
import android.content.*
import android.os.*

class RestAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        finishIfDue(context)
    }

    companion object {
        private fun pending(c: Context) = PendingIntent.getBroadcast(
            c, 42, Intent(c, RestAlarm::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        private fun prefs(c: Context) = c.getSharedPreferences("rest_alarm", Context.MODE_PRIVATE)

        fun schedule(c: Context, deadline: Long, title: String, notify: Boolean) {
            val alarms = c.getSystemService(AlarmManager::class.java)
            val operation = pending(c)
            alarms.cancel(operation)
            val state = prefs(c)
            val previous = state.getLong("due", 0)
            state.edit().putLong("due", deadline).putString("title", title)
                .putBoolean("notify", notify).apply()
            if (deadline == 0L) return
            if (deadline <= SystemClock.elapsedRealtime()) {
                if (previous != 0L) finishIfDue(c)
                else state.edit().remove("due").apply()
                return
            }
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
                try {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, deadline, operation)
                    return
                } catch (_: SecurityException) { /* Access was revoked. */ }
            }
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, deadline, operation)
        }

        // Both the visible screen and the receiver run on the main thread.
        fun finishIfDue(c: Context) {
            val state = prefs(c)
            val due = state.getLong("due", 0)
            if (due == 0L || SystemClock.elapsedRealtime() < due) return
            state.edit().remove("due").apply()
            if (state.getBoolean("notify", false)) {
                WorkoutNotificationService.showFinished(c, state.getString("title", "").orEmpty())
            }
            @Suppress("DEPRECATION")
            val vibrator = c.getSystemService(Vibrator::class.java)
            val pattern = longArrayOf(0, 350, 200, 350)
            val attributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM).build()
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1), attributes)
            else vibrator.vibrate(pattern, -1, attributes)
        }
    }
}
