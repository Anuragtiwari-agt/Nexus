package com.nexusremote.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.nexusremote.MainActivity

class RemoteSessionForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "nexus_active_session"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.nexusremote.action.START_SESSION"
        const val ACTION_DISCONNECT = "com.nexusremote.action.DISCONNECT_SESSION"
        const val EXTRA_PC_NAME = "extra_pc_name"
        const val EXTRA_HOST = "extra_host"

        @Volatile
        var onDisconnectRequested: (() -> Unit)? = null

        fun start(context: Context, pcName: String, host: String) {
            val intent = Intent(context, RemoteSessionForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PC_NAME, pcName)
                putExtra(EXTRA_HOST, host)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RemoteSessionForegroundService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                onDisconnectRequested?.invoke()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val pcName = intent.getStringExtra(EXTRA_PC_NAME) ?: "Windows Host"
                val host = intent.getStringExtra(EXTRA_HOST) ?: ""
                ensureChannel()
                startForeground(NOTIFICATION_ID, buildNotification(pcName, host))
            }
        }
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "NEXUS Active Session",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Displays active encrypted connection to Windows desktop agent"
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(pcName: String, host: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val disconnectIntent = Intent(this, RemoteSessionForegroundService::class.java).apply {
            action = ACTION_DISCONNECT
        }
        val disconnectPending = PendingIntent.getService(
            this, 1, disconnectIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("Connected to $pcName")
            .setContentText("Encrypted TLS control active ($host)")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Disconnect", disconnectPending)
            .build()
    }
}
