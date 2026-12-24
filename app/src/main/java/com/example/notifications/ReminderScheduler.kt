package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppPreferences
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val CHANNEL_REMINDERS = "lifecontrol_reminders"
    const val CHANNEL_FOCUS = "lifecontrol_focus_alerts"

    const val EXTRA_NAV_TARGET = "extra_nav_target"
    const val TARGET_HOME = "home"
    const val TARGET_TIMER = "timer"
    const val TARGET_HABITS = "habits"
    const val TARGET_REFLECT = "reflect"

    const val KEY_TYPE = "reminder_type"
    const val TYPE_MORNING = "morning"
    const val TYPE_STUDY = "study"
    const val TYPE_STREAK = "streak"
    const val TYPE_NIGHT = "night"

    private const val WORK_MORNING = "lifecontrol_morning_work"
    private const val WORK_STUDY = "lifecontrol_study_work"
    private const val WORK_STREAK = "lifecontrol_streak_work"
    private const val WORK_NIGHT = "lifecontrol_night_work"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }

            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS,
                "Focus Timer Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant alert when a Pomodoro focus or break session finishes."
            }

            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(focusChannel)
        }
    }

    // Backwards-compatible alias
    fun ensureChannel(context: Context) = ensureChannels(context)

    fun syncReminders(context: Context, prefs: AppPreferences) {
        val wm = WorkManager.getInstance(context)

        if (prefs.morningReminderEnabled) {
            scheduleDaily(wm, WORK_MORNING, TYPE_MORNING, prefs.morningHour, prefs.morningMinute)
        } else {
            wm.cancelUniqueWork(WORK_MORNING)
        }

        if (prefs.studyReminderEnabled) {
            scheduleDaily(wm, WORK_STUDY, TYPE_STUDY, prefs.studyHour, prefs.studyMinute)
        } else {
            wm.cancelUniqueWork(WORK_STUDY)
        }

        if (prefs.streakReminderEnabled) {
            scheduleDaily(wm, WORK_STREAK, TYPE_STREAK, prefs.streakHour, prefs.streakMinute)
        } else {
            wm.cancelUniqueWork(WORK_STREAK)
        }

        if (prefs.nightReminderEnabled) {
            scheduleDaily(wm, WORK_NIGHT, TYPE_NIGHT, prefs.nightHour, prefs.nightMinute)
        } else {
            wm.cancelUniqueWork(WORK_NIGHT)
        }
    }

    fun showImmediateNotification(
        context: Context,
        type: String,
        title: String? = null,
        body: String? = null
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        ensureChannels(context)

        val (notifId, defaultTitle, defaultBody, target, actionLabel) = when (type) {
            TYPE_MORNING -> NotificationPayload(
                1001,
                context.getString(R.string.morning_notif_title),
                context.getString(R.string.morning_notif_body),
                TARGET_HOME,
                "Open Dashboard"
            )
            TYPE_STUDY -> NotificationPayload(
                1002,
                context.getString(R.string.study_notif_title),
                context.getString(R.string.study_notif_body),
                TARGET_TIMER,
                "Start Focus"
            )
            TYPE_STREAK -> NotificationPayload(
                1004,
                "Protect your streak tonight",
                "Still have a habit left? One 5-minute check-in keeps your momentum alive.",
                TARGET_HABITS,
                "Check Habits"
            )
            TYPE_NIGHT -> NotificationPayload(
                1003,
                context.getString(R.string.night_notif_title),
                context.getString(R.string.night_notif_body),
                TARGET_REFLECT,
                "Log Reflection"
            )
            else -> NotificationPayload(
                1005,
                "Focus session complete!",
                "Awesome work locking in. Check in honestly to claim your XP bonus.",
                TARGET_TIMER,
                "Claim XP"
            )
        }

        val channelId = if (type == "focus_done") CHANNEL_FOCUS else CHANNEL_REMINDERS
        val priority = if (type == "focus_done") NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NAV_TARGET, target)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title ?: defaultTitle)
            .setContentText(body ?: defaultBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body ?: defaultBody))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(R.mipmap.ic_launcher, actionLabel, pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }

    private fun scheduleDaily(
        wm: WorkManager,
        uniqueName: String,
        type: String,
        targetHour: Int,
        targetMinute: Int
    ) {
        val delayMs = computeInitialDelayMs(targetHour, targetMinute)
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_TYPE to type))
            .build()
        // REPLACE ensures updated custom times take effect immediately
        wm.enqueueUniquePeriodicWork(uniqueName, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    private fun computeInitialDelayMs(targetHour: Int, targetMinute: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, targetMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        return (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    private data class NotificationPayload(
        val id: Int,
        val title: String,
        val body: String,
        val navTarget: String,
        val actionLabel: String
    )
}

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(ReminderScheduler.KEY_TYPE) ?: return Result.success()
        ReminderScheduler.showImmediateNotification(applicationContext, type)
        return Result.success()
    }
}
