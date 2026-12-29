package id.nggr.gratisin

import org.json.JSONArray
import org.json.JSONObject

/** The rules of src/lib.rs that the phone needs when it reads GamerPower directly. tools/collect.py uses the Rust version. */
internal fun JSONObject.str(key: String): String? = opt(key) as? String
internal fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

object Core {
    private val NAMED = mapOf("quot" to "\"", "apos" to "'", "amp" to "&", "lt" to "<", "gt" to ">", "nbsp" to " ")

    private fun entity(name: String): String? = NAMED[name] ?: name.takeIf { it.startsWith("#") }?.drop(1)?.let { n ->
        val code = if (n.startsWith("x", true)) n.drop(1).toIntOrNull(16) else n.toIntOrNull()
        code?.takeIf { it in 0..0x10FFFF && it !in 0xD800..0xDFFF && !Character.isISOControl(it) }?.let { String(Character.toChars(it)) }
    }

    /** Decodes in one pass, so "&amp;#39;" stays the literal text "&#39;". */
    fun decode(s: String): String = Regex("&([^;&]*);").replace(s) { entity(it.groupValues[1]) ?: it.value }

    /** Active GamerPower offers, or null when the answer cannot be read and the saved list should stay. */
    fun gamerpower(text: String): JSONArray? {
        val rows = try { JSONArray(text) } catch (e: Exception) {
            return try { if (JSONObject(text).optInt("status", -1) == 0) JSONArray() else null } catch (e: Exception) { null }
        }
        val out = JSONArray()
        var malformed = false
        for (g in rows.objects()) {
            if (g.str("status") != "Active" || g.str("type") == "Other" || g.str("platforms") == "VR") continue
            val id = (g.opt("id") as? Number)?.toLong()
            if (id == null || listOf("title", "type", "platforms", "open_giveaway_url").any { g.str(it) == null }) { malformed = true; continue }
            if (g.getString("open_giveaway_url").startsWith("https://www.gamerpower.com/")) out.put(g.put("id", "gp-$id"))
        }
        return if (out.length() > 0 || !malformed) out else null
    }

    private val STORES = listOf(
        "steampowered.com" to "Steam", "epicgames.com" to "Epic Games Store", "gog.com" to "GOG", "itch.io" to "Itch.io",
        "xbox.com" to "Xbox", "playstation.com" to "PlayStation", "nintendo.com" to "Nintendo",
        "play.google.com" to "Android", "apps.apple.com" to "iOS", "itunes.apple.com" to "iOS")

    /** Name of the store a link opens, or null for any other website. */
    fun storeOf(url: String): String? {
        if (!url.startsWith("https://")) return null
        val host = url.drop(8).split('/', '?', '#')[0].lowercase()
        return STORES.firstOrNull { host == it.first || host.endsWith("." + it.first) }?.second
    }

    /** The product page a link opens, or null for pages that can hold several offers. */
    fun productPage(url: String): String? {
        if (!url.startsWith("https://")) return null
        val clean = url.drop(8).substringBefore('#')
        val address = clean.substringBefore('?')
        if ('/' !in address) return null
        val host = address.substringBefore('/').lowercase()
        val parts = address.substringAfter('/').split('/').filter { it.isNotEmpty() }
        fun after(name: String) = parts.indexOf(name).takeIf { it >= 0 }?.let { parts.getOrNull(it + 1)?.lowercase() }
        // The same giveaway is listed on na., eu. and www.alienwarearena.com.
        if (host == "alienwarearena.com" || host.endsWith(".alienwarearena.com")) return after("show")?.let { "alienware/$it" }
        val store = storeOf(url) ?: return null
        val id = when (store) {
            "Steam" -> listOf("app", "sub", "bundle").firstNotNullOfOrNull { kind -> after(kind)?.let { "$kind/$it" } }
            "Epic Games Store" -> after("p") ?: after("bundles")
            "GOG" -> after("game")
            "Itch.io" -> parts.firstOrNull()?.let { "$host/" + it.lowercase() }
            "Android" -> clean.substringAfter('?', "").split('&').firstOrNull { it.startsWith("id=") }?.drop(3)
            "iOS" -> parts.firstOrNull { it.startsWith("id") && it.drop(2).toLongOrNull() != null }
            else -> null
        } ?: return null
        return "$store/$id"
    }

    /** Categories shown in the app. Codes for games that belong to no store or console go to "Bonus". */
    private fun tags(g: JSONObject): JSONArray {
        val out = LinkedHashSet<String>()
        g.str("link")?.let(::storeOf)?.let(out::add)
        for (name in g.str("platforms").orEmpty().split(',')) {
            val p = name.trim().lowercase()
            out += when {
                p == "steam" -> "Steam"
                p == "epic games store" -> "Epic Games Store"
                p == "gog" -> "GOG"
                p == "itch.io" || p == "itchio" -> "Itch.io"
                p == "android" || p == "google play" -> "Android"
                p == "ios" || p == "app store" -> "iOS"
                p == "drm-free" -> "DRM-Free"
                p.startsWith("xbox") -> "Xbox"
                p.startsWith("playstation") -> "PlayStation"
                p.startsWith("nintendo") -> "Nintendo"
                else -> continue
            }
        }
        return JSONArray(out.ifEmpty { setOf("Bonus") })
    }

    private val SUFFIX = Regex("""( key giveaway| giveaway| \((epic games store|epic games|steam|itch\.io|itchio|gog|indiegala|mobile|android|ios|drm-free|xbox|playstation|nintendo switch)\))$""")

    /** The storefront and "Giveaway" suffix describe a listing, not the product. */
    private fun identity(g: JSONObject): String? {
        var t = g.str("title")?.trim()?.lowercase() ?: return null
        val category = when (g.str("type") ?: return null) {
            "DLC", "Loot" -> "loot"
            "Early Access", "Beta" -> "beta"
            "Game", "Mobile", "App" -> "product"
            else -> "other"
        }
        val id = g.str("id") ?: return null
        if (id.startsWith("gp-") || id.startsWith("pc-")) while (true) {
            val shorter = SUFFIX.replace(t, "").trimEnd()
            if (shorter == t) break
            t = shorter
        }
        val key = buildString {
            t.codePoints().forEach { if (Character.isLetterOrDigit(it) || Character.isAlphabetic(it) || it == '+'.code || Character.getType(it) in NUMBERS) appendCodePoint(it) }
        }
        return category + ":" + key.ifEmpty { t }
    }
    private val NUMBERS = listOf(Character.LETTER_NUMBER.toInt(), Character.OTHER_NUMBER.toInt())

    /** One entry per product, taking turns between the lists. */
    fun merge(lists: List<JSONArray>): JSONArray {
        class Entry(val key: String) { val offers = ArrayList<JSONObject>() }
        val result = ArrayList<Entry>()
        val seen = HashSet<String>()
        val byTitle = HashMap<String, Int>()
        val byUrl = HashMap<String, Int>()
        val byPage = HashMap<String, Int>()
        for (n in 0 until (lists.maxOfOrNull { it.length() } ?: 0)) for (list in lists) {
            val item = list.optJSONObject(n) ?: continue
            val key = identity(item) ?: continue
            val url = item.str("open_giveaway_url") ?: continue
            if (!seen.add(item.getString("id"))) continue
            val target = item.str("link") ?: url
            // Several DLC giveaways can open the same store page, so there only whole games count as the same product.
            val page = productPage(target)?.takeIf { !key.startsWith("loot:") || it.startsWith("alienware/") }
            val sameUrl = byUrl[url]
            val at = sameUrl ?: page?.let { byPage[it] } ?: byTitle[key] ?: result.size.also { result += Entry(key) }
            byTitle[key] = at
            val samePage = page != null && byPage.put(page, at) != null
            // Two sources can list the same offer in the same store: keep the first.
            val store = storeOf(target)
            val offers = result[at].offers
            if (sameUrl != null || samePage || store != null && offers.any { it.str("store") == store }) {
                // The one that is kept still learns the exact end time.
                if (item.str("ends") != null) for (o in offers) if (o.str("store") == store && o.str("ends") == null)
                    o.put("ends", item.getString("ends")).put("end_date", item.opt("end_date"))
            } else {
                byUrl[url] = at
                offers += JSONObject(item.toString()).put("tags", tags(item)).put("store", store ?: JSONObject.NULL)
            }
        }
        return JSONArray().apply { for (e in result) put(JSONObject().put("key", e.key).put("offers", JSONArray(e.offers))) }
    }

    /** SVG allows "0 01.5" for arc flags, but Compose's path parser wants every number separated. */
    fun arcs(path: String): String = Regex("([aA])([^a-zA-Z]*)").replace(path) { m ->
        val s = m.groupValues[2]
        val out = StringBuilder(m.groupValues[1])
        var i = 0
        var n = 0
        while (true) {
            while (i < s.length && (s[i] == ' ' || s[i] == ',')) i++
            if (i >= s.length) break
            val end = if (n % 7 == 3 || n % 7 == 4) i + 1 else NUMBER.find(s, i)!!.range.last + 1
            out.append(s, i, end).append(' ')
            i = end
            n++
        }
        out.toString()
    }
    private val NUMBER = Regex("""[-+]?(\d+\.?\d*|\.\d+)""")
}
