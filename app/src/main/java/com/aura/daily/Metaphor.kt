package com.aura.daily

import org.json.JSONObject

enum class Category(val label: String) {
    TEACHING("Teaching"),
    QURAN("Quran"),
    HADITH("Hadith"),
    PERSONAL("My own");

    val isIslamic: Boolean get() = this == QURAN || this == HADITH
}

data class Metaphor(
    val title: String,
    val meaning: String,
    val bangla: String,
    val tip: String,
    val arabic: String = "",
    val reference: String = "",
    val category: Category = Category.TEACHING,
    val id: String = "",
    /** Personal metaphors may choose their own background theme id ("" = default). */
    val background: String = "",
) {
    /** Quran, Hadith and any metaphor with Arabic text get the Arabic look. */
    val usesArabicStyle: Boolean get() = category.isIslamic || arabic.isNotBlank()

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("title", title).put("meaning", meaning)
        .put("bangla", bangla).put("tip", tip).put("arabic", arabic)
        .put("reference", reference).put("bg", background)

    companion object {
        fun personalFromJson(o: JSONObject) = Metaphor(
            title = o.optString("title"),
            meaning = o.optString("meaning"),
            bangla = o.optString("bangla"),
            tip = o.optString("tip"),
            arabic = o.optString("arabic"),
            reference = o.optString("reference"),
            category = Category.PERSONAL,
            id = o.optString("id"),
            background = o.optString("bg"),
        )
    }
}
