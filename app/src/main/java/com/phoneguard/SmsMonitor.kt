package com.phoneguard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.util.concurrent.ConcurrentHashMap

class SmsMonitor : BroadcastReceiver() {

    companion object {
        const val FLOOD_WINDOW_MS = 60_000L
        const val FLOOD_THRESHOLD = 8
        private val hits = ConcurrentHashMap<String, MutableList<Long>>()
        private var globalFloodAt = 0L
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val now = System.currentTimeMillis()

        for (m in msgs) {
            val sender = m.originatingAddress ?: "unknown"
            val body = m.messageBody ?: ""
            val list = hits.getOrPut(sender) { mutableListOf() }

            synchronized(list) {
                list.add(now)
                list.removeAll { now - it > FLOOD_WINDOW_MS }
                if (list.size >= FLOOD_THRESHOLD) {
                    list.clear()
                    AlertHelper.bomberAlert(ctx, "SMS flood from $sender", sender, "sms")
                    GuardService.state.bomberHits++
                    return
                }
            }

            if (now - globalFloodAt < FLOOD_WINDOW_MS) {
                if (now - globalFloodAt < 2000 && hits.size > 5) {
                    AlertHelper.bomberAlert(ctx, "Multi-sender SMS bombing detected", "many", "sms")
                    globalFloodAt = 0
                    return
                }
            }
            globalFloodAt = now

            if (looksLikeOtpHarvest(body)) {
                AlertHelper.bomberAlert(ctx, "OTP-harvest pattern from $sender", sender, "otp")
            }
        }
    }

    private fun looksLikeOtpHarvest(body: String): Boolean {
        val b = body.lowercase()
        val otp = b.contains("otp") || b.contains("verification code") || b.contains("one time password")
        val urgency = b.contains("urgent") || b.contains("expire") || b.contains("immediately")
        val link = b.contains("http")
        return otp && urgency && link
    }
}
