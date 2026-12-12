package com.lollifin.app.data.update

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.lollifin.app.MainActivity
import com.lollifin.app.R

object UpdateNotificationHelper {
    const val CHANNEL_ID = "lollifin_updates"
    const val NOTIFICATION_ID = 3001
    const val EXTRA_OPEN_UPDATES = "extra_open_updates"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Actualizaciones de Lollifin",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifica automáticamente cuando hay una nueva versión de Lollifin disponible en GitHub."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        if (!manager.areNotificationsEnabled()) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showUpdateAvailableNotification(
        context: Context,
        latestVersionName: String,
        title: String,
        notes: String
    ) {
        if (!canPostNotifications(context)) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifTitle = "Actualización disponible: v${latestVersionName.removePrefix("v").removePrefix("V")}"
        val summaryLine = "$title. Toca para descargar e instalar."
        val bigText = buildString {
            append(title)
            if (notes.isNotBlank()) {
                append("\n")
                append(notes.take(260))
            }
        }

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_update_notification)
            .setContentTitle(notifTitle)
            .setContentText(summaryLine)
            .setStyle(Notification.BigTextStyle().bigText(bigText))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.notify(NOTIFICATION_ID, notification)
    }
}
