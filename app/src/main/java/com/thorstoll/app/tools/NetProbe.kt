package com.thorstoll.app.tools

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet4Address
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class NetInfo(
    val online: Boolean,
    val type: String,
    val ssid: String?,
    val linkMbps: Int?,
    val freqMhz: Int?,
    val localIp: String?,
    val gateway: String?,
    val dns: String?,
    val publicIp: String?,
    val isp: String?,
    val place: String?,
    val pingMs: Int?,
    val downMbps: Double?,
)

object NetProbe {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun probe(context: Context): NetInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = network?.let { cm.getNetworkCapabilities(it) }
        val links = network?.let { cm.getLinkProperties(it) }
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val type = when {
            caps == null -> "offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cell"
            else -> "other"
        }
        val local = links?.linkAddresses?.firstOrNull { it.address is Inet4Address }?.address?.hostAddress
        val gateway = links?.routes
            ?.firstOrNull { it.gateway is Inet4Address && it.gateway?.isAnyLocalAddress == false }
            ?.gateway
            ?.hostAddress
        val dns = links?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?.filter { it.contains('.') }
            ?.distinct()
            ?.take(3)
            ?.joinToString("  ")
            ?.ifBlank { null }
        val wifi = wifiBits(context)
        var publicIp: String? = null
        var isp: String? = null
        var place: String? = null
        var ping: Int? = null
        var down: Double? = null
        if (online) {
            try {
                val who = get("https://ipwho.is/")
                val json = JSONObject(who)
                if (json.optBoolean("success", true)) {
                    publicIp = json.optString("ip").ifBlank { null }
                    val city = json.optString("city")
                    val country = json.optString("country")
                    place = listOf(city, country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { null }
                    isp = json.optJSONObject("connection")?.optString("isp")?.ifBlank { null }
                }
            } catch (_: Exception) {
            }
            if (publicIp == null) {
                try {
                    publicIp = get("https://api.ipify.org").trim().ifBlank { null }
                } catch (_: Exception) {
                }
            }
            try {
                ping = pingHost("1.1.1.1") ?: pingHost("8.8.8.8")
            } catch (_: Exception) {
            }
            try {
                down = sampleDown()
            } catch (_: Exception) {
            }
        }
        return NetInfo(
            online = online,
            type = type,
            ssid = wifi.first,
            linkMbps = wifi.second,
            freqMhz = wifi.third,
            localIp = local,
            gateway = gateway,
            dns = dns,
            publicIp = publicIp,
            isp = isp,
            place = place,
            pingMs = ping,
            downMbps = down,
        )
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun wifiBits(context: Context): Triple<String?, Int?, Int?> {
        return try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val info = wm.connectionInfo
            val raw = info?.ssid?.trim('"')
            val ssid = if (raw.isNullOrBlank() || raw == "<unknown ssid>" || raw == "0x") null else raw
            val link = info?.linkSpeed?.takeIf { it > 0 }
            val freq = info?.frequency?.takeIf { it > 0 }
            Triple(ssid, link, freq)
        } catch (_: Exception) {
            Triple(null, null, null)
        }
    }

    private fun get(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", "ThorsToll").build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("http")
            return response.body?.string().orEmpty()
        }
    }

    private fun pingHost(host: String): Int? {
        val process = ProcessBuilder("/system/bin/ping", "-c", "3", "-w", "4", host)
            .redirectErrorStream(true)
            .start()
        val text = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor(6, TimeUnit.SECONDS)
        val times = Regex("time=([0-9.]+)").findAll(text).map { it.groupValues[1].toFloat() }.toList()
        if (times.isEmpty()) return null
        return times.average().roundToInt()
    }

    private fun sampleDown(): Double {
        val request = Request.Builder()
            .url("https://speed.cloudflare.com/__down?bytes=1500000")
            .build()
        val started = System.nanoTime()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("http")
            val bytes = response.body?.bytes()?.size ?: 0
            val seconds = (System.nanoTime() - started) / 1_000_000_000.0
            if (bytes < 50_000 || seconds <= 0.0) error("short")
            return (bytes * 8.0) / seconds / 1_000_000.0
        }
    }
}
