package com.aura.daily

enum class Pattern { CHALK, GEOMETRIC, STARS, PLAIN, PHOTO }

data class BgTheme(
    val id: String,
    val name: String,
    val top: Int,
    val mid: Int,
    val bottom: Int,
    /** Main text colour. */
    val text: Int,
    /** Arabic text, ornaments and labels. */
    val accent: Int,
    val pattern: Pattern,
)

object Themes {
    const val PHOTO_ID = "photo"

    val all: List<BgTheme> = listOf(
        BgTheme("chalk", "Chalkboard", 0xFF1F3D30.toInt(), 0xFF2B5240.toInt(), 0xFF1C382C.toInt(),
            0xFFF4F1E8.toInt(), 0xFFF6E7A1.toInt(), Pattern.CHALK),
        BgTheme("emerald_gold", "Emerald & gold", 0xFF06281D.toInt(), 0xFF0E4A35.toInt(), 0xFF041A13.toInt(),
            0xFFF7EBD0.toInt(), 0xFFE2BE5A.toInt(), Pattern.GEOMETRIC),
        BgTheme("navy_gold", "Midnight & gold", 0xFF070E22.toInt(), 0xFF14244D.toInt(), 0xFF040814.toInt(),
            0xFFF5EBD3.toInt(), 0xFFE0B84F.toInt(), Pattern.GEOMETRIC),
        BgTheme("maroon", "Maroon & cream", 0xFF2A0A12.toInt(), 0xFF5A1A2A.toInt(), 0xFF1E070D.toInt(),
            0xFFF7EBDD.toInt(), 0xFFE8B86D.toInt(), Pattern.GEOMETRIC),
        BgTheme("sand", "Desert sand", 0xFFF1E3C4.toInt(), 0xFFE3CC9E.toInt(), 0xFFCDAE78.toInt(),
            0xFF3B2A14.toInt(), 0xFF7A4A12.toInt(), Pattern.GEOMETRIC),
        BgTheme("night", "Night sky", 0xFF02050F.toInt(), 0xFF0D1B3A.toInt(), 0xFF02040A.toInt(),
            0xFFFFFFFF.toInt(), 0xFFBFD7FF.toInt(), Pattern.STARS),
        BgTheme("ocean", "Deep ocean", 0xFF021A24.toInt(), 0xFF0A4A5C.toInt(), 0xFF021219.toInt(),
            0xFFEAF6F6.toInt(), 0xFF7FE3D0.toInt(), Pattern.PLAIN),
        BgTheme("black", "Simple black", 0xFF000000.toInt(), 0xFF0B0B0B.toInt(), 0xFF000000.toInt(),
            0xFFFFFFFF.toInt(), 0xFFC9C9C9.toInt(), Pattern.PLAIN),
        BgTheme(PHOTO_ID, "My photo", 0xFF222222.toInt(), 0xFF333333.toInt(), 0xFF111111.toInt(),
            0xFFFFFFFF.toInt(), 0xFFF3D27A.toInt(), Pattern.PHOTO),
    )

    fun byId(id: String?): BgTheme? = all.firstOrNull { it.id == id }
}
