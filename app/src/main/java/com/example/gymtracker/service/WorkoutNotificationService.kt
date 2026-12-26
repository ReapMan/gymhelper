package com.example.gymtracker.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.gymtracker.MainActivity
import com.example.gymtracker.R

class WorkoutNotificationService : Service() {

    companion object {
        const val CHANNEL_ID = "gym_workout_active_channel"
        const val NOTIFICATION_ID = 1001

        fun show(c: Context, title: String, base: Long, rest: Boolean, countdown: Boolean) {
            val intent = Intent(c, WorkoutNotificationService::class.java)
                .putExtra("title", title).putExtra("base", base)
                .putExtra("rest", rest).putExtra("countdown", countdown)
            androidx.core.content.ContextCompat.startForegroundService(c, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WorkoutNotificationService::class.java))
            context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        }

        fun showFinished(c: Context, title: String) {
            try {
                c.getSystemService(NotificationManager::class.java).notify(
                    NOTIFICATION_ID, notification(c, title, 0, true, true)
                )
            } catch (_: SecurityException) { /* Notifications disabled. */ }
        }

        private fun notification(c: Context, title: String, base: Long, rest: Boolean, countdown: Boolean): Notification {
            val done = countdown && base <= android.os.SystemClock.elapsedRealtime()
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE)
            return NotificationCompat.Builder(c, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(when {
                    done -> "Отдых завершён"
                    countdown -> "Осталось до конца отдыха"
                    rest -> "Отдых"
                    else -> "Идёт тренировка"
                })
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .setWhen(System.currentTimeMillis() + base - android.os.SystemClock.elapsedRealtime())
                .setShowWhen(!done).setUsesChronometer(!done)
                .setChronometerCountDown(countdown && !done).build()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_NOT_STICKY
        val n = notification(this, intent.getStringExtra("title").orEmpty(),
            intent.getLongExtra("base", 0), intent.getBooleanExtra("rest", false),
            intent.getBooleanExtra("countdown", false))
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIFICATION_ID, n)
        return START_REDELIVER_INTENT
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Активная тренировка",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Секундомер и таймер отдыха активной тренировки"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

}
