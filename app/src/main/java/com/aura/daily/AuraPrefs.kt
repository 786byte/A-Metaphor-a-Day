package com.aura.daily

import android.content.Context
import java.time.LocalDateTime

/**
 * Stores the app's state. A "day" here rolls over at 6:00 AM, so the
 * metaphor changes at the same moment the morning wallpaper job runs.
 */
class AuraPrefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("aura_daily", Context.MODE_PRIVATE)

    /** Today's date, where the day starts at 6:00 AM (as an epoch day). */
    fun today(): Long = LocalDateTime.now().minusHours(ROLLOVER_HOUR.toLong())
        .toLocalDate().toEpochDay()

    /** Epoch day of the first time the app was opened; Day 1. */
    fun firstDay(): Long {
        if (!sp.contains(KEY_FIRST_DAY)) {
            sp.edit().putLong(KEY_FIRST_DAY, today()).apply()
        }
        return sp.getLong(KEY_FIRST_DAY, today())
    }

    /** 0-based index of today's metaphor; loops after 30 days. */
    fun todayIndex(): Int =
        Math.floorMod(today() - firstDay(), Metaphors.count.toLong()).toInt()

    var lastSetDay: Long
        get() = sp.getLong(KEY_LAST_SET, Long.MIN_VALUE)
        set(v) = sp.edit().putLong(KEY_LAST_SET, v).apply()

    fun isPractised(index: Int): Boolean = practised().contains(index.toString())

    fun setPractised(index: Int, value: Boolean) {
        val s = practised().toMutableSet()
        if (value) s.add(index.toString()) else s.remove(index.toString())
        sp.edit().putStringSet(KEY_PRACTISED, s).apply()
    }

    fun practisedCount(): Int = practised().size

    private fun practised(): Set<String> =
        sp.getStringSet(KEY_PRACTISED, emptySet()) ?: emptySet()

    companion object {
        const val ROLLOVER_HOUR = 6
        private const val KEY_FIRST_DAY = "first_day"
        private const val KEY_LAST_SET = "last_set_day"
        private const val KEY_PRACTISED = "practised"
    }
}
