package com.phoneguard

import android.content.Context
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import java.util.concurrent.ConcurrentHashMap

class CallMonitor(private val ctx: Context) {

    private val hits = ConcurrentHashMap<String, MutableList<Long>>()
    private var listener: PhoneStateListener? = null
    private var lastState = TelephonyManager.CALL_STATE_IDLE

    fun start() {
        val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        listener = object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, number: String?) {
                if (state == TelephonyManager.CALL_STATE_RINGING &&
                    lastState != TelephonyManager.CALL_STATE_RINGING
                ) {
                    val n = number ?: "private"
                    val now = System.currentTimeMillis()
                    val list = hits.getOrPut(n) { mutableListOf() }
                    synchronized(list) {
                        list.add(now)
                        list.removeAll { now - it > 60_000L }
                        if (list.size >= 5) {
                            list.clear()
                            AlertHelper.bomberAlert(ctx, "Call flood from $n", n, "call")
                            GuardService.state.bomberHits++
                        }
                    }
                }
                lastState = state
            }
        }
        @Suppress("DEPRECATION")
        tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
    }

    fun stop() {
        val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        listener?.let { @Suppress("DEPRECATION") tm.listen(it, PhoneStateListener.LISTEN_NONE) }
        listener = null
    }
}
