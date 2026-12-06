package com.phoneguard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat

object AlertHelper {

    private const val CH = "guard_alerts"

    fun bomberAlert(ctx: Context, title: String, source: String, kind: String) {
        GuardService.state.lastAlert = title
        GuardService.state.alerts.add(0, "$kind · $source · ${System.currentTimeMillis()}")
        if (GuardService.state.alerts.size > 100) GuardService.state.alerts.removeAt(99)

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CH, "Guard Alerts", NotificationManager.IMPORTANCE_HIGH)
        )
        val n = NotificationCompat.Builder(ctx, CH)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("PhoneGuard · $kind")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(source.hashCode(), n)
    }
}
