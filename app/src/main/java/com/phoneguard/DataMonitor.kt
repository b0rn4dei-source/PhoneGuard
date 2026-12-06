package com.phoneguard

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import kotlinx.coroutines.delay

class DataMonitor(private val ctx: Context) {

    private data class Baseline(val rx: Long, val tx: Long)
    private val baselines = HashMap<Int, Baseline>()
    private val nsManager =
        ctx.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager

    suspend fun run() {
        while (true) {
            try { scan() } catch (_: Exception) {}
            delay(60_000L)
        }
    }

    private fun scan() {
        val now = System.currentTimeMillis()
        val windowStart = now - 60_000L
        val stats = nsManager.querySummary(
            ConnectivityManager.TYPE_WIFI, null, windowStart, now
        )
        val bucket = NetworkStats.Bucket()
        while (stats.hasNextBucket()) {
            stats.getNextBucket(bucket)
            val uid = bucket.uid
            if (uid < 10000) continue
            val rx = bucket.rxBytes
            val tx = bucket.txBytes
            val prev = baselines[uid]
            if (prev != null) {
                val txSpike = tx - prev.tx
                if (txSpike > 20L * 1024 * 1024) {
                    val pkg = ctx.packageManager.getPackagesForUid(uid)?.firstOrNull() ?: "uid:$uid"
                    AlertHelper.bomberAlert(
                        ctx,
                        "Possible exfil: $pkg uploaded ${txSpike / (1024 * 1024)} MB in 60s",
                        pkg, "exfil"
                    )
                    GuardService.state.suspiciousApps.add(pkg)
                }
            }
            baselines[uid] = Baseline(rx, tx)
        }
    }
}
