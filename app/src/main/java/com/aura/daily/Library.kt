package com.aura.daily

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDateTime

/** Which background setting a metaphor uses. */
enum class Group(val key: String, val label: String, val defaultTheme: String) {
    GENERAL("general", "Teaching & my own", "chalk"),
    ARABIC("arabic", "Quran & Hadith", "emerald_gold"),
}

/** Lock screen text: 0 = metaphor only, 1 = + Bangla line, 2 = everything. */
object TextMode {
    const val TITLE = 0
    const val TITLE_BANGLA = 1
    const val FULL = 2
}

/**
 * All the app's stored state: personal metaphors, the day-by-day schedule,
 * practised marks and settings. A "day" rolls over at 6:00 AM, the same time
 * the morning wallpaper job runs.
 */
class Library(context: Context) {
    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("aura_daily", Context.MODE_PRIVATE)

    init {
        migratePractised()
    }

    // ---------- days ----------

    fun today(): Long = LocalDateTime.now().minusHours(ROLLOVER_HOUR.toLong())
        .toLocalDate().toEpochDay()

    /** Epoch day of the first time the app was opened: Day 1. */
    fun firstDay(): Long {
        if (!sp.contains(KEY_FIRST_DAY)) sp.edit().putLong(KEY_FIRST_DAY, today()).apply()
        return sp.getLong(KEY_FIRST_DAY, today())
    }

    var lastSetDay: Long
        get() = sp.getLong(KEY_LAST_SET, Long.MIN_VALUE)
        set(v) = sp.edit().putLong(KEY_LAST_SET, v).apply()

    // ---------- metaphors ----------

    fun personal(): List<Metaphor> {
        val arr = JSONArray(sp.getString(KEY_PERSONAL, "[]"))
        return (0 until arr.length()).map { Metaphor.personalFromJson(arr.getJSONObject(it)) }
    }

    /** Adds or updates a personal metaphor and returns it with its id. */
    fun savePersonal(m: Metaphor): Metaphor {
        val saved = m.copy(
            category = Category.PERSONAL,
            id = m.id.ifBlank { "p" + System.currentTimeMillis() },
        )
        val list = personal().toMutableList()
        val i = list.indexOfFirst { it.id == saved.id }
        if (i >= 0) list[i] = saved else list.add(saved)
        writePersonal(list)
        return saved
    }

    fun deletePersonal(id: String) {
        writePersonal(personal().filterNot { it.id == id })
        setPractised(id, false)
    }

    private fun writePersonal(list: List<Metaphor>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp.edit().putString(KEY_PERSONAL, arr.toString()).apply()
    }

    fun inCategory(c: Category): List<Metaphor> = when (c) {
        Category.TEACHING -> TEACHING
        Category.QURAN -> IslamicMetaphors.quran
        Category.HADITH -> IslamicMetaphors.hadith
        Category.PERSONAL -> personal()
    }

    fun all(): List<Metaphor> = Category.values().flatMap { inCategory(it) }

    fun byId(id: String?): Metaphor? = if (id == null) null else all().firstOrNull { it.id == id }

    // ---------- daily rotation ----------

    fun isEnabled(c: Category): Boolean = sp.getBoolean("enabled_${c.name}", true)
    fun setEnabled(c: Category, on: Boolean) = sp.edit().putBoolean("enabled_${c.name}", on).apply()

    var mixCategories: Boolean
        get() = sp.getBoolean(KEY_MIX, true)
        set(v) = sp.edit().putBoolean(KEY_MIX, v).apply()

    /** The metaphors that take turns day by day, in order. */
    fun deck(): List<Metaphor> {
        val lists = Category.values().filter { isEnabled(it) }.map { inCategory(it) }
            .filter { it.isNotEmpty() }
        if (lists.isEmpty()) return TEACHING
        if (!mixCategories) return lists.flatten()
        // Take one from each category in turn: Teaching, Quran, Hadith, My own, Teaching, ...
        val out = ArrayList<Metaphor>()
        val longest = lists.maxOf { it.size }
        for (i in 0 until longest) lists.forEach { if (i < it.size) out.add(it[i]) }
        return out
    }

    /** 0-based position in the rotation for a day (loops when the deck runs out). */
    fun rotationIndex(day: Long = today()): Int =
        Math.floorMod(day - firstDay(), deck().size.toLong()).toInt()

    /** What the lock screen shows on a day: a chosen metaphor, else the rotation's. */
    fun metaphorFor(day: Long): Metaphor =
        scheduledFor(day) ?: deck()[rotationIndex(day)]

    fun todayMetaphor(): Metaphor = metaphorFor(today())

    // ---------- chosen days ----------

    private fun scheduleJson(): JSONObject = JSONObject(sp.getString(KEY_SCHEDULE, "{}"))

    fun scheduledFor(day: Long): Metaphor? = byId(scheduleJson().optString(day.toString(), ""))

    fun schedule(day: Long, id: String) {
        val o = scheduleJson()
        o.put(day.toString(), id)
        // Forget days that have passed.
        val old = o.keys().asSequence().toList().filter { it.toLong() < today() }
        old.forEach { o.remove(it) }
        sp.edit().putString(KEY_SCHEDULE, o.toString()).apply()
    }

    fun unschedule(day: Long) {
        val o = scheduleJson()
        o.remove(day.toString())
        sp.edit().putString(KEY_SCHEDULE, o.toString()).apply()
    }

    /** Today and future days that have a chosen metaphor, soonest first. */
    fun upcoming(): List<Pair<Long, Metaphor>> {
        val o = scheduleJson()
        return o.keys().asSequence()
            .map { it.toLong() }
            .filter { it >= today() }
            .mapNotNull { d -> byId(o.optString(d.toString()))?.let { d to it } }
            .sortedBy { it.first }
            .toList()
    }

    // ---------- practised ----------

    fun isPractised(id: String): Boolean = practised().contains(id)

    fun setPractised(id: String, value: Boolean) {
        val s = practised().toMutableSet()
        if (value) s.add(id) else s.remove(id)
        sp.edit().putStringSet(KEY_PRACTISED, s).apply()
    }

    fun practisedCount(among: List<Metaphor>): Int {
        val s = practised()
        return among.count { s.contains(it.id) }
    }

    private fun practised(): Set<String> =
        sp.getStringSet(KEY_PRACTISED, emptySet()) ?: emptySet()

    /** Version 1 stored practised marks as list positions ("0".."29"). */
    private fun migratePractised() {
        val s = practised()
        if (s.none { it.all(Char::isDigit) }) return
        val migrated = s.map { if (it.all(Char::isDigit)) "t${it.toInt() + 1}" else it }.toSet()
        sp.edit().putStringSet(KEY_PRACTISED, migrated).apply()
    }

    // ---------- look ----------

    var textMode: Int
        get() = sp.getInt(KEY_TEXT_MODE, TextMode.TITLE)
        set(v) = sp.edit().putInt(KEY_TEXT_MODE, v).apply()

    fun themeId(g: Group): String = sp.getString("theme_${g.key}", g.defaultTheme) ?: g.defaultTheme
    fun setThemeId(g: Group, id: String) = sp.edit().putString("theme_${g.key}", id).apply()

    /** How much to darken a photo background, 0-90 (%). */
    fun darken(g: Group): Int = sp.getInt("darken_${g.key}", 45)
    fun setDarken(g: Group, v: Int) = sp.edit().putInt("darken_${g.key}", v).apply()

    fun photoFile(g: Group): File = File(app.filesDir, "bg_${g.key}.jpg")

    fun groupOf(m: Metaphor): Group = if (m.usesArabicStyle) Group.ARABIC else Group.GENERAL

    /** The background a metaphor is drawn on, and the photo file if it uses one. */
    fun styleFor(m: Metaphor): Style {
        val g = groupOf(m)
        val chosen = Themes.byId(m.background.ifBlank { themeId(g) }) ?: Themes.byId(g.defaultTheme)!!
        val photo = photoFile(g)
        return if (chosen.id == Themes.PHOTO_ID && photo.exists()) Style(chosen, photo, darken(g))
        else if (chosen.id == Themes.PHOTO_ID) Style(Themes.byId(g.defaultTheme)!!, null, 0)
        else Style(chosen, null, 0)
    }

    data class Style(val theme: BgTheme, val photo: File?, val darkenPercent: Int)

    companion object {
        const val ROLLOVER_HOUR = 6
        val TEACHING: List<Metaphor> =
            TeachingMetaphors.list.mapIndexed { i, m -> m.copy(category = Category.TEACHING, id = "t${i + 1}") }

        private const val KEY_FIRST_DAY = "first_day"
        private const val KEY_LAST_SET = "last_set_day"
        private const val KEY_PRACTISED = "practised"
        private const val KEY_PERSONAL = "personal"
        private const val KEY_SCHEDULE = "schedule"
        private const val KEY_MIX = "mix_categories"
        private const val KEY_TEXT_MODE = "text_mode"
    }
}
