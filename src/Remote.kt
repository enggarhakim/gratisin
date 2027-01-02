package id.nggr.gratisin

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/** Small HTTP helpers, description translation and problem reports. Everything here blocks. */
internal object Remote {
    private fun connect(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 9000
        readTimeout = 14000
        useCaches = false
        setRequestProperty("Cache-Control", "no-cache")
        setRequestProperty("User-Agent", "Gratisin Android")
    }
    private fun read(c: HttpURLConnection): ByteArray = try {
        c.inputStream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16384)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                out.write(buffer, 0, n)
                if (out.size() > 8_000_000) throw IOException("Response too large")
            }
            out.toByteArray()
        }
    } finally { c.disconnect() }

    /** Text and its ETag, or null when the server says that it still has the version called tag. */
    fun changed(url: String, tag: String?): Pair<String, String?>? {
        val c = connect(url)
        if (tag != null) c.setRequestProperty("If-None-Match", tag)
        if (c.responseCode == 304) { c.disconnect(); return null }
        return String(read(c), Charsets.UTF_8) to c.getHeaderField("ETag")
    }

    fun bytes(url: String): ByteArray = read(connect(url))
    fun get(url: String): String = String(bytes(url), Charsets.UTF_8)

    /** Hands over a large file piece by piece, together with its size or -1. */
    fun stream(url: String, take: (InputStream, Long) -> Unit) {
        val c = connect(url)
        try { c.inputStream.use { take(it, c.getHeaderField("Content-Length")?.toLongOrNull() ?: -1) } } finally { c.disconnect() }
    }

    /** Where a GamerPower link leads. The destination itself is never contacted. */
    fun landing(url: String): String {
        var at = url
        for (hop in 0 until 4) {
            if (!at.startsWith("https://www.gamerpower.com/")) break
            val c = connect(at)
            try {
                c.instanceFollowRedirects = false
                val next = c.getHeaderField("Location")
                if (c.responseCode !in 300..399 || next == null) break
                at = URL(URL(at), next).toString().replaceFirst(Regex("^http://"), "https://")
            } finally { c.disconnect() }
        }
        if (!at.startsWith("https://") || at.startsWith("https://www.gamerpower.com/")) throw IOException("No destination")
        return at
    }

    private fun relay(body: JSONObject): JSONObject {
        if (Config.RELAY.isEmpty()) throw IOException("No relay")
        val c = connect(Config.RELAY)
        c.readTimeout = 25000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val reply = JSONObject(String(read(c), Charsets.UTF_8))
        if (!reply.optBoolean("ok")) throw IOException(reply.optString("error"))
        return reply
    }

    /** Emails the report to the developer. */
    fun report(body: JSONObject) { relay(body.put("action", "report")) }

    /** Indonesian text, or an exception so the page keeps the original. */
    fun translate(ctx: Context, text: String, from: String): String {
        val cache = ctx.getSharedPreferences("translations", Context.MODE_PRIVATE)
        val key = from + ":" + UUID.nameUUIDFromBytes(text.toByteArray())
        cache.getString(key, null)?.let { return it }
        val result = try {
            relay(JSONObject().put("action", "translate").put("text", text)).getString("text")
        } catch (e: Exception) {
            Log.w("Gratisin", "Relay unavailable: $e")
            split(text).joinToString("") { if (it.isBlank()) it else myMemory(it, from) }
        }
        val edit = cache.edit()
        if (cache.all.size > 400) edit.clear()
        edit.putString(key, result).apply()
        return result
    }
    private fun myMemory(text: String, from: String): String {
        val r = JSONObject(get("https://api.mymemory.translated.net/get?langpair=$from%7Cid&q=" + URLEncoder.encode(text.trim(), "UTF-8")))
        if (r.optInt("responseStatus") != 200 || r.optBoolean("quotaFinished")) throw IOException("Translation unavailable")
        return Core.decode(r.getJSONObject("responseData").getString("translatedText")) + text.substring(text.trimEnd().length)
    }
    /** MyMemory accepts 500 bytes per request, so cut after sentences and keep line breaks. */
    private fun split(text: String): List<String> {
        val out = ArrayList<String>()
        var part = ""
        for (piece in text.split(Regex("(?<=\\n)|(?<=[.!?] )|(?<= )"))) {
            if (part.isNotEmpty() && ((part + piece).toByteArray().size > 450 || part.endsWith('\n')
                    || part.length > 250 && Regex("[.!?] $").containsMatchIn(part))) {
                out += part
                part = ""
            }
            part += piece
        }
        if (part.isNotEmpty()) out += part
        return out
    }
}
