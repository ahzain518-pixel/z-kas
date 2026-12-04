package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

object NotificationHelper {
    private const val CHANNEL_TX = "labapro_tx"
    private const val CHANNEL_RETENTION = "labapro_retention"
    private const val CHANNEL_UPDATES = "labapro_updates"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_TX,
                    context.getString(R.string.notif_channel_transactions),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Konfirmasi instan setiap pembayaran lokal berhasil" },
                NotificationChannel(
                    CHANNEL_RETENTION,
                    context.getString(R.string.notif_channel_retention),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Notifikasi personal target harian dan retensi pelanggan" },
                NotificationChannel(
                    CHANNEL_UPDATES,
                    context.getString(R.string.notif_channel_updates),
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Informasi pembaruan fitur z-kas" }
            )
            manager.createNotificationChannels(channels)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyTransactionSuccess(
        context: Context,
        customerName: String,
        amountFormatted: String,
        method: String
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_TX)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Transaksi Berhasil ($method)")
            .setContentText("$customerName • $amountFormatted • Tersinkron E2E")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context)
            .notify((System.currentTimeMillis() % 100_000).toInt(), notification)
        return true
    }

    fun notifyDailyRetention(
        context: Context,
        progressPercent: Int,
        remainingFormatted: String
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_RETENTION)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Pengingat Catat Kas Harian • z-kas")
            .setContentText("$remainingFormatted. Jangan lupa catat penjualan & kasbon hari ini!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(2001, notification)
        return true
    }

    fun notifyAppUpdate(context: Context, versionNote: String): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Pembaruan z-kas Tersedia")
            .setContentText(versionNote)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(3001, notification)
        return true
    }
}
