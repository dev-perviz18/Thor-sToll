package com.thorstoll.app.tools

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object TikTok {
    private const val UA =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"
    private const val MAX = 250L * 1024L * 1024L

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    data class Saved(val file: File, val title: String?, val author: String?)

    fun fetch(context: Context, raw: String): Saved {
        val input = extractUrl(raw) ?: error("nourl")
        val page = get(input, "https://www.tiktok.com/")
        val direct = findVideo(page.body)
        val meta = sniff(page.body)
        val video: String
        val title: String?
        val author: String?
        if (direct != null) {
            video = direct
            title = meta.first
            author = meta.second
        } else {
            val backup = fallback(input) ?: error("novideo")
            video = backup.url
            title = backup.title ?: meta.first
            author = backup.author ?: meta.second
        }
        val file = File(context.cacheDir, "thor-${System.currentTimeMillis()}.mp4")
        download(video, file, page.finalUrl)
        return Saved(file, title, author)
    }

    private data class Page(val finalUrl: String, val body: String)
    private data class Backup(val url: String, val title: String?, val author: String?)

    private fun extractUrl(raw: String): String? {
        val match = Regex("""https?://\S+""", RegexOption.IGNORE_CASE).find(raw) ?: return null
        return match.value.trim().trimEnd('.', ',', ')', ']', '>', '"', '\'')
    }

    private fun get(url: String, referer: String): Page {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Referer", referer)
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("http")
            val length = response.body?.contentLength() ?: -1
            if (length > 4_000_000) error("http")
            return Page(response.request.url.toString(), response.body?.string().orEmpty().take(2_000_000))
        }
    }

    private fun unescape(raw: String): String {
        return raw
            .replace("\\u002F", "/")
            .replace("\\u002f", "/")
            .replace("\\u0026", "&")
            .replace("\\u003d", "=")
            .replace("\\u003D", "=")
            .replace("\\/", "/")
            .replace("&", "&")
    }

    private fun findVideo(html: String): String? {
        val text = unescape(html)
        val urls = Regex("""https?://[^\s"'<>\\]+""")
            .findAll(text)
            .map { it.value.trimEnd(',', ';') }
            .distinct()
            .toList()
        fun score(url: String): Int {
            val value = url.lowercase()
            var score = 0
            if ("mime_type=video" in value || "video_mp4" in value) score += 6
            if (".mp4" in value) score += 4
            if ("tiktokcdn" in value || "tiktokv.com" in value || "muscdn" in value) score += 2
            if ("download" in value) score += 1
            if ("watermark=1" in value || "playwm" in value) score -= 8
            if ("mime_type=audio" in value || ".jpg" in value || ".jpeg" in value || ".png" in value || ".webp" in value) score -= 8
            if ("video" !in value && ".mp4" !in value) score -= 3
            return score
        }
        return urls.filter { score(it) >= 5 }.maxByOrNull { score(it) }
    }

    private fun sniff(html: String): Pair<String?, String?> {
        val text = unescape(html)
        val desc = Regex(""""desc"\s*:\s*"([^"\\]{1,180})"""").find(text)?.groupValues?.get(1)
        val author = Regex(""""uniqueId"\s*:\s*"([^"\\]{1,64})"""").find(text)?.groupValues?.get(1)
            ?: Regex(""""nickname"\s*:\s*"([^"\\]{1,80})"""").find(text)?.groupValues?.get(1)
        return desc?.replace("\\n", " ")?.trim()?.ifBlank { null } to author
    }

    private fun fallback(pageUrl: String): Backup? {
        return try {
            val api = "https://www.tikwm.com/api/?hd=1&url=" + URLEncoder.encode(pageUrl, "UTF-8")
            val body = get(api, "https://www.tikwm.com/").body
            val json = JSONObject(body)
            if (json.optInt("code", -1) != 0) return null
            val data = json.optJSONObject("data") ?: return null
            val url = data.optString("hdplay").ifBlank { data.optString("play") }.ifBlank { return null }
            val author = data.optJSONObject("author")?.optString("nickname")?.ifBlank { null }
            val title = data.optString("title").ifBlank { null }
            Backup(url, title, author)
        } catch (_: Exception) {
            null
        }
    }

    private fun download(url: String, dest: File, referer: String) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Referer", referer.ifBlank { "https://www.tiktok.com/" })
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("http")
            val body = response.body ?: error("empty")
            if (body.contentLength() > MAX) error("large")
            dest.outputStream().use { out ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX) error("large")
                        out.write(buffer, 0, read)
                    }
                }
            }
        }
        if (dest.length() < 20_000L) {
            dest.delete()
            error("small")
        }
    }
}
