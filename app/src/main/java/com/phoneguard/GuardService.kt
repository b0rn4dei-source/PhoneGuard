package com.phoneguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GuardService : Service() {

    object state {
        var running = false
        var bomberHits = 0
        var alerts = mutableListOf<String>()
        var lastAlert = ""
        var suspiciousApps = mutableSetOf<String>()
        var monitoredIps = mutableSetOf<String>()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var callMonitor: CallMonitor? = null

    override fun onCreate() {
        super.onCreate()
        state.running = true

        val ch = NotificationChannel("guard_svc", "Guard", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)

        val n = NotificationCompat.Builder(this, "guard_svc")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("PhoneGuard active")
            .setContentText("Monitoring SMS, calls, data")
            .setOngoing(true)
            .build()
        startForeground(1001, n)

        callMonitor = CallMonitor(this).also { it.start() }
        val data = DataMonitor(this)
        scope.launch { data.run() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        callMonitor?.stop()
        state.running = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
