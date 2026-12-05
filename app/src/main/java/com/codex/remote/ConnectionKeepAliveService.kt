package com.codex.remote

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.codex.remote.i18n.AppLanguageRuntime

class ConnectionKeepAliveService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground()
        when (intent?.action) {
            ACTION_TURN_ACTIVE -> setTurnLocks(active = true)
            ACTION_TURN_IDLE -> setTurnLocks(active = false)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        setTurnLocks(active = false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForeground() {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_splash_mark)
            .setContentTitle(AppLanguageRuntime.translate(this, "Codex 远端会话"))
            .setContentText(AppLanguageRuntime.translate(this, "锁屏时保持连接，避免正在生成的回复中断"))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }

    private fun setTurnLocks(active: Boolean) {
        if (active) {
            acquireWakeLock()
            acquireWifiLock()
        } else {
            runCatching { wifiLock?.release() }
            wifiLock = null
            runCatching { wakeLock?.release() }
            wakeLock = null
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(PowerManager::class.java)
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "$packageName:remote-turn",
        ).apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun acquireWifiLock() {
        if (wifiLock?.isHeld == true) return
        val wifiManager = applicationContext.getSystemService(WifiManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            WifiManager.WIFI_MODE_FULL_LOW_LATENCY
        } else {
            @Suppress("DEPRECATION")
            WifiManager.WIFI_MODE_FULL_HIGH_PERF
        }
        wifiLock = wifiManager.createWifiLock(mode, "$packageName:remote-turn").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            AppLanguageRuntime.translate(this, "远端会话连接"),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = AppLanguageRuntime.translate(this@ConnectionKeepAliveService, "在锁屏时保持 SSH 连接和正在运行的任务")
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "codex_remote_connection"
        private const val NOTIFICATION_ID = 4102
        private const val ACTION_START = "com.codex.remote.action.KEEP_ALIVE_START"
        private const val ACTION_TURN_ACTIVE = "com.codex.remote.action.TURN_ACTIVE"
        private const val ACTION_TURN_IDLE = "com.codex.remote.action.TURN_IDLE"

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, ConnectionKeepAliveService::class.java).setAction(ACTION_START),
                )
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, ConnectionKeepAliveService::class.java))
            }
        }

        fun setTurnActive(context: Context, active: Boolean) {
            runCatching {
                val intent = Intent(context, ConnectionKeepAliveService::class.java)
                    .setAction(if (active) ACTION_TURN_ACTIVE else ACTION_TURN_IDLE)
                if (active) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }
}
