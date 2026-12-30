package com.example.print

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import kotlin.math.abs

/**
 * Handles the live Android notification "Cancel" action button for an active Wi-Fi print job.
 * Runs in-process with `android:exported="false"` so only Page Weaver's PendingIntent can trigger it.
 */
class PrintQueueCancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PrintQueueNotificationHelper.ACTION_CANCEL_PRINT_JOB) return
        val jobId = intent.getStringExtra(PrintQueueNotificationHelper.EXTRA_JOB_ID)?.takeIf { it.isNotBlank() }
            ?: return
        runCatching { PrintStationManager.cancelJob(context.applicationContext, jobId) }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }
    }
}

/**
 * Posts and updates non-intrusive Android status notifications for both Wi-Fi Print Station jobs
 * and direct Android Print Spooler dispatches, guarded against missing permission or SecurityException.
 */
object PrintQueueNotificationHelper {
    const val CHANNEL_ID = "page_weaver_print_queue"
    const val DIRECT_CHANNEL_ID = "page_weaver_print_status"
    const val ACTION_CANCEL_PRINT_JOB = "com.example.print.ACTION_CANCEL_PRINT_JOB"
    const val EXTRA_JOB_ID = "extra_print_job_id"

    private const val NOTIFICATION_BASE_ID = 41000
    private const val DIRECT_NOTIFICATION_BASE_ID = 52000

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }.getOrDefault(false)
        } else {
            true
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return runCatching {
            val appCtx = context.applicationContext ?: context
            if (!hasNotificationPermission(appCtx)) return@runCatching false
            NotificationManagerCompat.from(appCtx).areNotificationsEnabled()
        }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }.getOrDefault(false)
    }

    private fun notificationIdFor(jobId: String): Int {
        return NOTIFICATION_BASE_ID + (abs(jobId.hashCode()) % 9000)
    }

    internal fun directNotificationIdFor(jobName: String): Int {
        val safeKey = jobName.ifBlank { "print_job" }
        return DIRECT_NOTIFICATION_BASE_ID + (abs(safeKey.hashCode()) % 4000)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Print Queue Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live progress and completion alerts for Wi-Fi print jobs"
                setShowBadge(false)
            }
            runCatching { manager.createNotificationChannel(channel) }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }
        }
        if (manager.getNotificationChannel(DIRECT_CHANNEL_ID) == null) {
            val directChannel = NotificationChannel(
                DIRECT_CHANNEL_ID,
                "Direct Print Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Status updates for system spooler and direct PDF print jobs"
                setShowBadge(false)
            }
            runCatching { manager.createNotificationChannel(directChannel) }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }
        }
    }

    private fun safeNotify(context: Context, notifId: Int, notification: android.app.Notification) {
        try {
            if (!canPostNotifications(context)) return
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (ignoredEx: SecurityException) {
            // Ignored gracefully if permission was revoked concurrently
            com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Ignored SecurityException", ignoredEx)
        } catch (ignoredEx: Throwable) {
            // Never crash on OEM notification subsystem quirks
            com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Ignored Throwable", ignoredEx)
        }
    }

    fun updateForJob(context: Context, job: PrintStationJob) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            if (!canPostNotifications(appCtx)) return
            ensureChannel(appCtx)

            val notifId = notificationIdFor(job.id)
            val openAppIntent = Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                appCtx,
                notifId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(appCtx, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_send)
                .setContentIntent(contentPendingIntent)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setPriority(NotificationCompat.PRIORITY_LOW)

            when (job.status) {
                PrintStationJobStatus.PRINTING -> {
                    val pct = (job.progress.coerceIn(0f, 1f) * 100f).toInt()
                    val cancelIntent = Intent(appCtx, PrintQueueCancelReceiver::class.java).apply {
                        action = ACTION_CANCEL_PRINT_JOB
                        putExtra(EXTRA_JOB_ID, job.id)
                    }
                    val cancelPendingIntent = PendingIntent.getBroadcast(
                        appCtx,
                        notifId + 10000,
                        cancelIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder
                        .setContentTitle("Printing ${job.title}")
                        .setContentText("${job.printerName} • ${job.statusDetail}")
                        .setOngoing(true)
                        .setAutoCancel(false)
                        .setProgress(100, pct, pct <= 5)
                        .addAction(
                            android.R.drawable.ic_menu_close_clear_cancel,
                            "Cancel",
                            cancelPendingIntent
                        )
                }
                PrintStationJobStatus.COMPLETED -> {
                    builder
                        .setContentTitle("Printed ${job.title}")
                        .setContentText("${job.printerName} • ${job.statusDetail}")
                        .setOngoing(false)
                        .setAutoCancel(true)
                        .setProgress(0, 0, false)
                }
                PrintStationJobStatus.FAILED -> {
                    builder
                        .setContentTitle("Print Failed: ${job.title}")
                        .setContentText(job.statusDetail)
                        .setStyle(NotificationCompat.BigTextStyle().bigText("${job.printerName}: ${job.statusDetail}"))
                        .setOngoing(false)
                        .setAutoCancel(true)
                        .setProgress(0, 0, false)
                }
                PrintStationJobStatus.CANCELED -> {
                    builder
                        .setContentTitle("Print Canceled: ${job.title}")
                        .setContentText(job.statusDetail)
                        .setOngoing(false)
                        .setAutoCancel(true)
                        .setProgress(0, 0, false)
                }
                PrintStationJobStatus.QUEUED -> return
            }

            safeNotify(appCtx, notifId, builder.build())
        }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }
    }

    fun showDirectPrintStartedNotification(
        context: Context,
        jobName: String,
        pageCount: Int = 0
    ) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            if (!canPostNotifications(appCtx)) return
            ensureChannel(appCtx)

            val cleanTitle = jobName.ifBlank { "Document" }
            val notifId = directNotificationIdFor(cleanTitle)
            val openAppIntent = Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                appCtx,
                notifId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val detail = if (pageCount > 0) {
                "$pageCount ${if (pageCount == 1) "sheet" else "sheets"} sent to Android Print Spooler"
            } else {
                "Sent to Android Print Spooler"
            }

            val notification = NotificationCompat.Builder(appCtx, DIRECT_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_send)
                .setContentTitle("Print Job Ready: $cleanTitle")
                .setContentText(detail)
                .setContentIntent(contentPendingIntent)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            safeNotify(appCtx, notifId, notification)
        }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }
    }

    fun showDirectPrintCompletedNotification(
        context: Context,
        jobName: String,
        pageCount: Int = 0
    ) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            if (!canPostNotifications(appCtx)) return
            ensureChannel(appCtx)

            val cleanTitle = jobName.ifBlank { "Document" }
            val notifId = directNotificationIdFor(cleanTitle)
            val openAppIntent = Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                appCtx,
                notifId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val detail = if (pageCount > 0) {
                "$pageCount ${if (pageCount == 1) "sheet" else "sheets"} spooled to printer"
            } else {
                "Spooled to printer"
            }

            val notification = NotificationCompat.Builder(appCtx, DIRECT_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_send)
                .setContentTitle("Printed: $cleanTitle")
                .setContentText(detail)
                .setContentIntent(contentPendingIntent)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            safeNotify(appCtx, notifId, notification)
        }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }
    }

    fun showDirectPrintErrorNotification(
        context: Context,
        jobName: String,
        reason: String
    ) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            if (!canPostNotifications(appCtx)) return
            ensureChannel(appCtx)

            val cleanTitle = jobName.ifBlank { "Document" }
            val notifId = directNotificationIdFor(cleanTitle)
            val openAppIntent = Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                appCtx,
                notifId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(appCtx, DIRECT_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Print Failed: $cleanTitle")
                .setContentText(reason.ifBlank { "Unable to complete print job" })
                .setContentIntent(contentPendingIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_ERROR)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            safeNotify(appCtx, notifId, notification)
        }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }
    }

    fun dismissForJob(context: Context, jobId: String) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext ?: context).cancel(notificationIdFor(jobId))
        }.onFailure { com.example.util.AppLogger.d("PrintQueueNotificationHelper", "Operation failed", it) }
    }
}
