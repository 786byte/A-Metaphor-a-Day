package com.aura.daily

import android.app.WallpaperManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display

object WallpaperSetter {

    /**
     * Draws today's metaphor and sets it as the LOCK SCREEN wallpaper only.
     * The home screen wallpaper is left alone (FLAG_LOCK).
     * Returns true if the wallpaper was set (or was already set today).
     */
    fun applyToday(context: Context, force: Boolean): Boolean {
        val prefs = AuraPrefs(context)
        val today = prefs.today()
        if (!force && prefs.lastSetDay == today) return true
        val ok = apply(context, prefs.todayIndex())
        if (ok) prefs.lastSetDay = today
        return ok
    }

    fun apply(context: Context, index: Int): Boolean {
        val wm = WallpaperManager.getInstance(context)
        if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) return false

        val (w, h) = screenSize(context)
        val bmp = LockScreenRenderer.render(context, index, w, h)
        return try {
            wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK) != 0
        } catch (e: Exception) {
            false
        } finally {
            bmp.recycle()
        }
    }

    @Suppress("DEPRECATION")
    private fun screenSize(context: Context): Pair<Int, Int> {
        val dm = DisplayMetrics()
        val display = context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)
        if (display != null) display.getRealMetrics(dm)
        else dm.setTo(context.resources.displayMetrics)
        var w = minOf(dm.widthPixels, dm.heightPixels)
        var h = maxOf(dm.widthPixels, dm.heightPixels)
        if (w <= 0 || h <= 0) { w = 1080; h = 2400 }
        return w to h
    }
}
