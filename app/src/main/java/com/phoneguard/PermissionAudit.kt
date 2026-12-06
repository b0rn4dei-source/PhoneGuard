package com.phoneguard

import android.content.Context
import android.content.pm.PackageManager

data class RiskyApp(val label: String, val pkg: String, val permissions: List<String>)

object PermissionAudit {

    private val DANGEROUS = setOf(
        android.Manifest.permission.CAMERA,
        android.Manifest.permission.RECORD_AUDIO,
        android.Manifest.permission.ACCESS_FINE_LOCATION,
        android.Manifest.permission.READ_SMS,
        android.Manifest.permission.READ_CONTACTS,
        android.Manifest.permission.READ_CALL_LOG,
        android.Manifest.permission.PROCESS_OUTGOING_CALLS
    )

    fun scan(ctx: Context): List<RiskyApp> {
        val pm = ctx.packageManager
        val out = mutableListOf<RiskyApp>()
        @Suppress("DEPRECATION")
        val installed = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        for (pkg in installed) {
            val requested = pkg.requestedPermissions ?: continue
            val hits = requested.filter { it in DANGEROUS }
            if (hits.size >= 3) {
                val label = pm.getApplicationLabel(pkg.applicationInfo).toString()
                out.add(RiskyApp(label, pkg.packageName, hits))
            }
        }
        return out.sortedByDescending { it.permissions.size }
    }
}
