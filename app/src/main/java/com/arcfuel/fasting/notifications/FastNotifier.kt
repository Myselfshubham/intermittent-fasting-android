package com.arcfuel.fasting.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.arcfuel.fasting.R
import com.arcfuel.fasting.domain.FastAlertPlanner
import java.util.concurrent.TimeUnit

/**
 * Schedules the fasting reminders with WorkManager, so they survive app restarts and reboots.
 * Every alert for a fast is tagged with its session id and cancelled together when the fast ends.
 */
object FastNotifier {

    const val CHANNEL_ID = "fasting_alerts"
    private const val KEY_TITLE = "title"
    private const val KEY_BODY = "body"
    private const val KEY_COMPLETION = "completion"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Fasting alerts",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "A reminder every 2 hours with the time left, and a message when your fast is complete"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Schedules the alerts still due for a fast that has already run for [elapsedMillis]. */
    fun schedule(context: Context, sessionId: Long, targetHours: Int, elapsedMillis: Long) {
        val workManager = WorkManager.getInstance(context)
        val tag = tagFor(sessionId)
        workManager.cancelAllWorkByTag(tag)
        FastAlertPlanner.upcoming(targetHours, elapsedMillis).forEach { alert ->
            val request = OneTimeWorkRequestBuilder<FastAlertWorker>()
                .setInitialDelay(alert.delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        KEY_TITLE to alert.title,
                        KEY_BODY to alert.body,
                        KEY_COMPLETION to alert.isCompletion,
                    ),
                )
                .addTag(tag)
                .build()
            workManager.enqueue(request)
        }
    }

    fun cancel(context: Context, sessionId: Long) {
        WorkManager.getInstance(context).cancelAllWorkByTag(tagFor(sessionId))
    }

    private fun tagFor(sessionId: Long): String = "fast-$sessionId"

    class FastAlertWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

        @SuppressLint("MissingPermission")
        override fun doWork(): Result {
            val title = inputData.getString(KEY_TITLE) ?: return Result.failure()
            val body = inputData.getString(KEY_BODY) ?: return Result.failure()
            val isCompletion = inputData.getBoolean(KEY_COMPLETION, false)
            if (!canPostNotifications()) return Result.success()

            val openApp = applicationContext.packageManager
                .getLaunchIntentForPackage(applicationContext.packageName)
                ?.let {
                    PendingIntent.getActivity(
                        applicationContext,
                        0,
                        it,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                }
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(if (isCompletion) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(openApp)
                .build()
            NotificationManagerCompat.from(applicationContext).notify(System.nanoTime().toInt(), notification)
            return Result.success()
        }

        private fun canPostNotifications(): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
    }
}
