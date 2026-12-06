package com.phoneguard

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class GeoHit(
    val ip: String, val country: String, val region: String,
    val city: String, val isp: String, val lat: Double,
    val lon: Double, val vpn: Boolean
)

object GeoLocator {

    private val client = OkHttpClient()

    suspend fun locate(ip: String): GeoHit? = withContext(Dispatchers.IO) {
        try {
            val url = "http://ip-api.com/json/$ip" +
                    "?fields=status,country,regionName,city,isp,lat,lon,proxy,hosting,query"
            val req = Request.Builder().url(url).build()
            val body = client.newCall(req).execute().use { it.body?.string() } ?: return@withContext null
            val j = JSONObject(body)
            if (j.optString("status") != "success") return@withContext null
            GeoHit(
                ip = j.optString("query", ip),
                country = j.optString("country", "?"),
                region = j.optString("regionName", "?"),
                city = j.optString("city", "?"),
                isp = j.optString("isp", "?"),
                lat = j.optDouble("lat", 0.0),
                lon = j.optDouble("lon", 0.0),
                vpn = j.optBoolean("proxy", false) || j.optBoolean("hosting", false)
            )
        } catch (_: Exception) { null }
    }

    suspend fun locateAll(ips: List<String>): List<GeoHit> =
        ips.mapNotNull { locate(it) }
}
