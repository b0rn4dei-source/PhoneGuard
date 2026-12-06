package com.phoneguard

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var output: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.READ_SMS,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.POST_NOTIFICATIONS
            ),
            100
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 64, 32, 32)
        }

        val start = Button(this).apply {
            text = "Start Guard"
            setOnClickListener {
                startForegroundService(Intent(this@MainActivity, GuardService::class.java))
                log("guard started")
            }
        }

        val stop = Button(this).apply {
            text = "Stop Guard"
            setOnClickListener {
                stopService(Intent(this@MainActivity, GuardService::class.java))
                log("guard stopped")
            }
        }

        val audit = Button(this).apply {
            text = "Permission Audit"
            setOnClickListener {
                val risky = PermissionAudit.scan(this@MainActivity)
                log("risky apps: ${risky.size}")
                risky.take(15).forEach {
                    log("  ${it.label} — ${it.permissions.size} dangerous perms")
                }
            }
        }

        val geo = Button(this).apply {
            text = "Geolocate IPs from alerts"
            setOnClickListener {
                val ips = GuardService.state.alerts
                    .mapNotNull { Regex("""\b(\d{1,3}\.){3}\d{1,3}\b""").find(it)?.value }
                    .distinct()
                if (ips.isEmpty()) { log("no IPs in alerts yet"); return@setOnClickListener }
                lifecycleScope.launch {
                    val hits = GeoLocator.locateAll(ips)
                    hits.forEach {
                        log("${it.ip} -> ${it.city}, ${it.region}, ${it.country}")
                        log("   isp: ${it.isp}${if (it.vpn) "  [VPN/HOSTING]" else ""}")
                        log("   coords: ${it.lat}, ${it.lon}")
                    }
                }
            }
        }

        val status = Button(this).apply {
            text = "Status"
            setOnClickListener {
                log("running: ${GuardService.state.running}")
                log("bomber hits: ${GuardService.state.bomberHits}")
                log("alerts: ${GuardService.state.alerts.size}")
                log("suspicious apps: ${GuardService.state.suspiciousApps}")
                GuardService.state.alerts.take(10).forEach { log("  $it") }
            }
        }

        output = TextView(this).apply {
            textSize = 12f
            setPadding(0, 32, 0, 0)
            setTextIsSelectable(true)
        }

        root.addView(start)
        root.addView(stop)
        root.addView(audit)
        root.addView(geo)
        root.addView(status)
        root.addView(ScrollView(this).apply { addView(output) })

        setContentView(root)
    }

    private fun log(s: String) {
        output.append("$s\n")
    }
}
