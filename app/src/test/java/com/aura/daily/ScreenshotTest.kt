package com.aura.daily

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/** Opens each screen and saves a full-length screenshot to app/build/previews (checks they don't crash). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi")
class ScreenshotTest {

    private val out = File("build/previews").apply { mkdirs() }

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(RuntimeEnvironment.getApplication())
    }

    private fun shoot(name: String, a: Activity) {
        ShadowLooper.idleMainLooper()
        val content = a.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        val inner = (content as? ScrollView)?.getChildAt(0) ?: content
        val w = 800
        inner.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val h = inner.measuredHeight.coerceIn(200, 6000)
        inner.layout(0, 0, w, h)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#1F3D30"))
        inner.draw(c)
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun mainScreen() {
        shoot("s1_main", Robolectric.buildActivity(MainActivity::class.java).setup().get())
    }

    @Test
    fun mainScreenArabic() {
        val lib = Library(RuntimeEnvironment.getApplication())
        lib.schedule(lib.today(), IslamicMetaphors.hadith[0].id)
        shoot("s2_main_hadith_today", Robolectric.buildActivity(MainActivity::class.java).setup().get())
    }

    @Test
    fun browseScreen() {
        val lib = Library(RuntimeEnvironment.getApplication())
        lib.savePersonal(Metaphor("Teach like the tide", "Come back every day.", "জোয়ারের মতো শেখাও", "", category = Category.PERSONAL))
        val a = Robolectric.buildActivity(BrowseActivity::class.java,
            Intent(RuntimeEnvironment.getApplication(), BrowseActivity::class.java)).setup().get()
        ShadowLooper.idleMainLooper()
        // A list view only draws its visible rows; shoot the window as it is.
        val root = a.window.decorView
        root.measure(View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1720, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, 800, 1720)
        val bmp = Bitmap.createBitmap(800, 1720, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        File(out, "s3_browse.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun editScreen() {
        shoot("s4_edit", Robolectric.buildActivity(EditMetaphorActivity::class.java).setup().get())
    }

    @Test
    fun settingsScreen() {
        val a = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        Thread.sleep(3000) // previews render on a background thread
        shoot("s5_settings", a)
    }
}
