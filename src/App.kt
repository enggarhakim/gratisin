package id.nggr.gratisin

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

internal class Offer(o: JSONObject) {
    val id = o.str("id").orEmpty()
    val title = o.str("title").orEmpty()
    val type = o.str("type").orEmpty()
    val platforms = o.str("platforms").orEmpty()
    val store = o.str("store")
    val link = o.str("link") ?: o.str("open_giveaway_url").orEmpty()
    val image = o.str("image") ?: o.str("thumbnail").orEmpty()
    /** A smaller picture for the list. */
    val thumbnail = o.str("thumbnail")?.ifEmpty { null } ?: image
    val publisher = o.str("publisher").orEmpty()
    val description = o.str("description").orEmpty().trim()
    val instructions = o.str("instructions").orEmpty().trim()
    val tags = o.optJSONArray("tags")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
    val dollars = PRICE.find(o.str("worth").orEmpty().trim())?.groupValues?.get(1)?.toDouble() ?: 0.0
    /** Last day as yyyy-MM-dd, or empty. */
    val ends = o.str("end_date").orEmpty().let { if (DATE.containsMatchIn(it)) it.take(10) else "" }
    private val exact = o.str("ends")?.let(::instant)
    val name = title.replace(SUFFIX, "")
    val mobile = platforms == "Google Play" || platforms == "App Store"

    // Epic Games gives the exact time, other sources only a date.
    fun active(now: Long, today: String) = exact?.let { it > now } ?: (ends.isEmpty() || ends >= today)

    companion object {
        private val PRICE = Regex("""^\$(\d+(?:\.\d+)?)$""")
        private val DATE = Regex("^20\\d\\d-\\d\\d-\\d\\d")
        private val SUFFIX = Regex("""\s*(\((Epic Games( Store)?|Steam|GOG|Itch\.?io|IndieGala|Mobile)\) )?((Steam|Key|DLC) )*Giveaway$""", RegexOption.IGNORE_CASE)
        fun instant(s: String): Long? = try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s.take(19))?.time
        } catch (e: java.text.ParseException) { null }
    }
}
/** One product. The first offer is the one shown in the list. */
internal class Card(val offers: List<Offer>) { val first get() = offers[0] }
internal class Soon(val title: String, val image: String, val start: Long, val end: Long)

/** The report form, kept while the person looks at other pages. */
internal class Draft { val kind = mutableStateOf("bug"); val title = mutableStateOf(""); val text = mutableStateOf(""); val email = mutableStateOf("") }

internal enum class Page { FEED, DETAILS, SETTINGS, PRIVACY, ABOUT, LICENSES, REPORT }

/** State of the whole app. It lives as long as the process, so rotating the phone loses nothing. */
internal object App {
    val CATEGORIES = linkedMapOf("Steam" to "Steam", "Epic Games Store" to "Epic Games", "GOG" to "GOG", "Itch.io" to "itch.io", "Bonus" to "Giveaways PC",
        "Android" to "Android", "iOS" to "iOS", "Xbox" to "Xbox", "PlayStation" to "PlayStation", "Nintendo" to "Nintendo", "DRM-Free" to "DRM-Free")
    private val scope: CoroutineScope = MainScope()
    private lateinit var context: Context
    private lateinit var disk: SharedPreferences
    lateinit var version: String private set
    var build = 0
        private set
    var started by mutableStateOf(false)
        private set

    var english by mutableStateOf(false)
        private set
    var mode by mutableStateOf("system")
        private set
    var accent by mutableStateOf("mint")
        private set
    var font by mutableStateOf("inter")
        private set
    /** Percent of the normal text size. */
    var textSize by mutableStateOf(100)
        private set
    /** Percent of the normal size of everything on the screen. */
    var display by mutableStateOf(100)
        private set
    /** How transparent the glass is, in percent. */
    var clear by mutableStateOf(50)
        private set
    var pageSize by mutableStateOf(15)
        private set
    var order by mutableStateOf(emptyList<String>())
        private set
    var auto by mutableStateOf(true)
        private set

    var page by mutableStateOf(Page.FEED)
    private var from = Page.FEED
    /** The part of the settings that is open, or null for the list of all parts. */
    var topic by mutableStateOf<String?>(null)
    /** Whether the popup with the changes in each version is open. */
    var news by mutableStateOf(false)
    var tour by mutableStateOf(-1)
        private set
    val spots = mutableStateMapOf<String, Rect>()
    var shown by mutableStateOf<Card?>(null)
        private set

    val draft = Draft()

    var groups by mutableStateOf(emptyList<List<Offer>>())
        private set
    /** When the gathered list in groups was made, or 0 for any other list. */
    private var made = 0L
    var soon by mutableStateOf(emptyList<Soon>())
        private set
    var rate by mutableStateOf(0.0)
        private set
    var health by mutableStateOf(JSONObject())
        private set
    var updated by mutableStateOf(0L)
        private set
    var failed by mutableStateOf(emptyList<String>())
        private set
    var busy by mutableStateOf(false)
        private set
    private var loadedAt = 0L

    var store by mutableStateOf("")
    var sort by mutableStateOf("")
    var query by mutableStateOf("")
    var current by mutableStateOf(0)

    var release by mutableStateOf<Updater.Release?>(null)
        private set
    var checking by mutableStateOf(false)
        private set
    var offline by mutableStateOf(false)
        private set
    var checkedAt by mutableStateOf(0L)
        private set

    fun t(id: String, en: String) = if (english) en else id
    /** The Indonesian or English half of a pair in assets/text.js. */
    fun pick(v: Any): String = if (v is JSONArray) v.getString(if (english) 1 else 0) else v.toString()
    val sequence get() = order + CATEGORIES.keys.filter { it !in order }

    fun init(c: Context) {
        if (::context.isInitialized) return
        context = c.applicationContext
        disk = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        version = Updater.installed(context)
        build = Updater.build(context)
        read()
    }
    private fun read() {
        english = disk.getString("lang", "id") == "en"
        mode = disk.getString("mode", "system")!!
        accent = disk.getString("accent", "mint")!!.takeIf { it in ACCENTS } ?: "mint"
        font = disk.getString("font", "inter")!!.takeIf { it in FONTS } ?: "inter"
        // Up to 4.3 the text size was one of four names.
        val named = when (disk.getString("text", "")) { "small" -> 90; "large" -> 110; "largest" -> 125; else -> 100 }
        textSize = disk.getInt("textPercent", named).coerceIn(TEXT_SIZES)
        display = disk.getInt("display", 100).coerceIn(DISPLAY_SIZES)
        clear = disk.getInt("clear", 50).coerceIn(CLEAR)
        pageSize = disk.getInt("size", 15)
        order = disk.getString("order", "")!!.split('|').filter { it in CATEGORIES }
        auto = disk.getBoolean("auto", true)
    }
    private fun put(key: String, value: Any) = disk.edit().apply {
        when (value) { is Int -> putInt(key, value); is Long -> putLong(key, value); is Boolean -> putBoolean(key, value); else -> putString(key, value.toString()) }
    }.apply()

    /** Up to 3.7 the settings lived in a WebView. True until they were copied. */
    val needsImport get() = !disk.contains("seen") && context.packageManager.getPackageInfo(context.packageName, 0).let { it.firstInstallTime != it.lastUpdateTime }
    /** old holds the localStorage entries of 3.7, each one JSON. */
    fun import(old: JSONObject) {
        for (key in old.keys()) try {
            val value = JSONArray("[" + old.getString(key) + "]").get(0)
            when (key.removePrefix("g3.")) {
                "lang", "mode", "accent", "font", "seen" -> put(key.removePrefix("g3."), value)
                "size", "auto", "toured" -> put(key.removePrefix("g3."), value)
                "order" -> put("order", (value as JSONArray).let { a -> List(a.length()) { a.getString(it) } }.joinToString("|"))
            }
        } catch (e: Exception) { Log.w("Gratisin", "Setting $key not imported: $e") }
        read()
    }

    fun start() {
        if (started) return
        started = true
        scope.launch {
            withContext(Dispatchers.IO) { Catalog.saved(context) }?.let { show(it) }
            load()
        }
        if (auto || disk.contains("allow")) checkUpdate()
        val seen = disk.getString("seen", "")
        put("seen", version)
        if (!disk.getBoolean("toured", false)) startTour() else if (seen != version) news = true
    }
    /** Called each time the app comes back to the front, and every minute while it is open. */
    fun refreshOld() {
        proceed()
        val now = System.currentTimeMillis()
        if (loadedAt > 0 && now - loadedAt > 600_000) load()
        if (started && auto && checkedAt > 0 && now - checkedAt > 10_800_000) checkUpdate()
    }

    fun load() {
        if (busy) return
        busy = true
        scope.launch {
            try {
                show(withContext(Dispatchers.IO) { Catalog.load(context, false) })
                loadedAt = System.currentTimeMillis()
            } catch (e: Exception) {
                Log.w("Gratisin", "Refresh failed: $e")
                failed = listOf("GamerPower")
            }
            busy = false
        }
    }
    private suspend fun show(feed: JSONObject) {
        val stamp = feed.optLong("generated")
        if (stamp == 0L || stamp != made) {
            groups = withContext(Dispatchers.Default) { feed.getJSONArray("items").objects().map { g -> g.getJSONArray("offers").objects().map(::Offer) } }
            made = stamp
        }
        soon = feed.optJSONArray("upcoming")?.objects().orEmpty().mapNotNull {
            Soon(it.str("title").orEmpty(), it.str("image").orEmpty(), Offer.instant(it.str("start").orEmpty()) ?: return@mapNotNull null, Offer.instant(it.str("end").orEmpty()) ?: return@mapNotNull null)
        }
        feed.optJSONObject("fx")?.optDouble("idr")?.let { if (it > 0) rate = it }
        health = feed.optJSONObject("status") ?: JSONObject()
        updated = feed.optJSONObject("times")?.let { times -> times.keys().asSequence().maxOfOrNull { times.getLong(it) } } ?: updated
        failed = feed.optJSONArray("failed")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
    }

    /** Products that still have a running offer. */
    fun live(): List<List<Offer>> {
        val now = System.currentTimeMillis()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        return groups.map { g -> g.filter { it.active(now, today) } }.filter { it.isNotEmpty() }
    }
    fun cards(live: List<List<Offer>>): List<Card> {
        val q = query.trim()
        val cards = live.filter { g -> g.any { it.title.contains(q, true) } }.mapNotNull { g ->
            val hit = g.filter { store.isEmpty() || store in it.tags }.sortedByDescending { it.store == store }.firstOrNull() ?: return@mapNotNull null
            Card(listOf(hit) + g.filter { it !== hit })
        }
        val rank = sequence
        fun first(c: Card) = c.first.tags.minOfOrNull { rank.indexOf(it) } ?: 99
        // Offers that open the store itself come first: PC and console stores, then app stores, then other websites.
        // A personal category order decides between stores.
        val own = store.isEmpty() && order.isNotEmpty()
        fun direct(o: Offer) = when {
            store.isNotEmpty() && o.store == store -> 0
            o.mobile || o.store == "Android" || o.store == "iOS" -> if (own) 1 else 2
            o.store != null -> 1
            else -> 3
        }
        return when (sort) {
            "value" -> cards.sortedByDescending { it.first.dollars }
            "end" -> cards.sortedBy { it.first.ends.ifEmpty { "9" } }
            "az" -> cards.sortedBy { it.first.name.lowercase() }
            "za" -> cards.sortedByDescending { it.first.name.lowercase() }
            else -> cards.sortedWith(compareBy({ direct(it.first) }, { if (own) first(it) else 0 }))
        }
    }
    fun count(prefix: String) = live().sumOf { g -> g.count { it.id.startsWith(prefix) } }

    /* ---------- words ---------- */
    private val locale get() = if (english) Locale.UK else Locale("id", "ID")
    fun day(date: String, year: Boolean): String = try {
        SimpleDateFormat(if (year) "d MMM yyyy" else "d MMM", locale).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)!!)
    } catch (e: java.text.ParseException) { date }
    fun clock(ms: Long): String = SimpleDateFormat("d MMM, HH:mm", locale).format(Date(ms))
    fun rupiah(v: Double): String = "Rp" + String.format(Locale("id", "ID"), "%,d", v.roundToLong())
    fun place(o: Offer) = when {
        o.mobile -> o.platforms
        o.store == "Android" -> "Google Play"
        o.store == "iOS" -> "App Store"
        o.store != null -> CATEGORIES[o.store] ?: o.store
        else -> android.net.Uri.parse(o.link).host?.removePrefix("www.") ?: t("situs lain", "another site")
    }
    /** What the claim link opens, in words. */
    fun route(o: Offer): String {
        if (o.mobile || o.store != null) return t("Langsung ke ", "Opens ") + place(o)
        val key = o.platforms.split(',').map { it.trim() }.firstOrNull { Regex("steam|epic games store|gog|itch\\.?io", RegexOption.IGNORE_CASE).matches(it) }
            ?: return t("Lewat ", "Via ") + place(o)
        return t("Untuk ", "For ") + key.replace(" Store", "") + " · " + t("lewat ", "via ") + place(o)
    }

    /* ---------- pages ---------- */
    fun open(next: Page) {
        if (page == Page.FEED || page == Page.SETTINGS) from = page
        page = next
    }
    fun detail(card: Card) { shown = card; open(Page.DETAILS) }
    fun back() { if (page == Page.SETTINGS && topic != null) topic = null else page = if (page == Page.DETAILS || page == Page.SETTINGS) Page.FEED else from }
    fun startTour() { topic = null; page = Page.FEED; tour = 0 }
    fun nextStep(last: Boolean) { if (last) { tour = -1; put("toured", true) } else tour++ }

    /* ---------- settings ---------- */
    fun setLanguage(en: Boolean) { english = en; put("lang", if (en) "en" else "id"); Catalog.prefs(context).edit().putBoolean("en", en).apply() }
    fun changeMode(v: String) { mode = v; put("mode", v) }
    fun changeAccent(v: String) { accent = v; put("accent", v) }
    fun changeFont(v: String) { font = v; put("font", v) }
    fun changeText(v: Int) { textSize = v; put("textPercent", v) }
    fun changeDisplay(v: Int) { display = v; put("display", v) }
    fun changeClear(v: Int) { clear = v; put("clear", v) }
    fun changeSize(v: Int) { pageSize = v; current = 0; put("size", v) }
    fun changeOrder(v: List<String>) {
        order = if (v == CATEGORIES.keys.toList()) emptyList() else v
        current = 0
        put("order", order.joinToString("|"))
    }
    fun changeAuto(on: Boolean) { auto = on; put("auto", on); Catalog.prefs(context).edit().putBoolean("autoUpdate", on).apply() }

    fun checkUpdate() {
        if (checking) return
        checking = true
        scope.launch {
            try {
                release = withContext(Dispatchers.IO) { Updater.check(context) }
                offline = false
                checkedAt = System.currentTimeMillis()
            } catch (e: Exception) { Log.w("Gratisin", "Update check failed: $e"); offline = true }
            checking = false
            proceed()
        }
    }
    /** A newer version whose APK is ready. */
    val ready get() = release?.takeIf { it.newer && it.url.isNotEmpty() }

    var step by mutableStateOf(Step.IDLE)
        private set
    var percent by mutableStateOf(0)
        private set
    var reason by mutableStateOf("")
        private set
    fun report(step: Step, percent: Int = 0, reason: String = "") { this.step = step; this.percent = percent; this.reason = reason }

    fun showUpdate() { news = false; topic = "update"; page = Page.SETTINGS }
    /** The person tapped the notification about a new version, which this process may not have looked up yet. */
    fun openedFromNotice() { if (tour >= 0) return; showUpdate(); if (ready == null) checkUpdate() }
    /** True once: Android 13 and later show no update notification until the person allows it. */
    fun asksForNotices(): Boolean {
        if (Build.VERSION.SDK_INT < 33 || !auto || tour >= 0 || news || Catalog.allowed(context) || disk.getBoolean("asked", false)) return false
        put("asked", true)
        return true
    }
    /** Installs the new version from inside the app. Android first wants to know whether Gratisin may install apps. */
    fun update() {
        val next = ready ?: return
        if (step == Step.DOWNLOAD) return
        if (!Updater.permitted(context)) {
            put("allow", System.currentTimeMillis())
            report(Step.ALLOW)
            Links.start(context, Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        disk.edit().remove("allow").apply()
        report(Step.DOWNLOAD)
        scope.launch { withContext(Dispatchers.IO) { Updater.install(context, next) } }
    }
    /** Goes on after the person allowed installs. Android may restart the app when that permission changes. */
    private fun proceed() {
        val asked = disk.getLong("allow", 0)
        if (asked == 0L) return
        if (System.currentTimeMillis() - asked > 600_000) { disk.edit().remove("allow").apply(); if (step == Step.ALLOW) report(Step.IDLE) }
        else if (ready != null && Updater.permitted(context)) { showUpdate(); update() }
    }
}
