package com.aura.daily

import android.graphics.Bitmap
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders sample lock screens to PNG files in app/build/previews so they can be checked by eye in CI. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class RenderPreviewTest {

    @Test
    fun renderSamples() {
        val ctx = RuntimeEnvironment.getApplication()
        val lib = Library(ctx)
        val out = File("build/previews").apply { mkdirs() }

        fun save(name: String, m: Metaphor) {
            val bmp = LockScreenRenderer.render(ctx, m, 540, 1200)
            File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }

        lib.textMode = TextMode.TITLE
        save("01_teaching_chalk", Library.TEACHING[0])
        save("02_quran_emerald", IslamicMetaphors.quran[0])
        save("03_hadith_long", IslamicMetaphors.hadith[0])
        save("04_quran_multiline", IslamicMetaphors.quran[8])

        lib.setThemeId(Group.ARABIC, "navy_gold")
        save("05_hadith_navy", IslamicMetaphors.hadith[5])
        lib.setThemeId(Group.ARABIC, "sand")
        save("06_quran_sand", IslamicMetaphors.quran[11])
        lib.setThemeId(Group.GENERAL, "night")
        save("07_teaching_night", Library.TEACHING[3])
        lib.setThemeId(Group.GENERAL, "maroon")
        lib.textMode = TextMode.TITLE_BANGLA
        save("08_teaching_maroon_bangla", Library.TEACHING[0])
        lib.setThemeId(Group.ARABIC, "emerald_gold")
        lib.textMode = TextMode.FULL
        save("09_quran_full", IslamicMetaphors.quran[6])
        lib.setThemeId(Group.GENERAL, "chalk")
        save("10_teaching_full", Library.TEACHING[2])
        lib.textMode = TextMode.TITLE
        save("11_personal", Metaphor("Teach like the tide", "", "", "", category = Category.PERSONAL, id = "p1"))
    }
}
