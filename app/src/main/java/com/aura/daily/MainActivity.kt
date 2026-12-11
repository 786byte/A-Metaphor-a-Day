package com.aura.daily

import android.app.WallpaperManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: AuraPrefs
    private var shown = 0
    private val bg = Executors.newSingleThreadExecutor()

    private lateinit var dayLabel: TextView
    private lateinit var title: TextView
    private lateinit var meaning: TextView
    private lateinit var bangla: TextView
    private lateinit var tip: TextView
    private lateinit var practiseBtn: Button
    private lateinit var progressText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = AuraPrefs(this)
        prefs.firstDay() // records Day 1 on first launch

        dayLabel = findViewById(R.id.dayLabel)
        title = findViewById(R.id.title)
        meaning = findViewById(R.id.meaning)
        bangla = findViewById(R.id.bangla)
        tip = findViewById(R.id.tip)
        practiseBtn = findViewById(R.id.practiseBtn)
        progressText = findViewById(R.id.progressText)
        progressBar = findViewById(R.id.progressBar)
        status = findViewById(R.id.status)

        ResourcesCompat.getFont(this, R.font.noto_sans_bengali)?.let { bangla.typeface = it }
        progressBar.max = Metaphors.count

        findViewById<Button>(R.id.prevBtn).setOnClickListener { show(shown - 1) }
        findViewById<Button>(R.id.nextBtn).setOnClickListener { show(shown + 1) }
        findViewById<Button>(R.id.todayBtn).setOnClickListener { show(prefs.todayIndex()) }
        practiseBtn.setOnClickListener {
            prefs.setPractised(shown, !prefs.isPractised(shown))
            show(shown)
        }
        findViewById<Button>(R.id.setNowBtn).setOnClickListener { setLockScreen(force = true) }

        Scheduler.scheduleAll(this)
        show(prefs.todayIndex())
        // Sets the lock screen right away on first open (and whenever today's isn't set yet).
        setLockScreen(force = false)
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) show(shown)
    }

    private fun show(index: Int) {
        shown = Math.floorMod(index, Metaphors.count)
        val m = Metaphors.all[shown]
        val isToday = shown == prefs.todayIndex()
        dayLabel.text = if (isToday) "TODAY · DAY ${shown + 1} OF ${Metaphors.count}"
        else "DAY ${shown + 1} OF ${Metaphors.count}"
        title.text = m.title
        meaning.text = m.meaning
        bangla.text = m.bangla
        tip.text = m.tip

        val done = prefs.isPractised(shown)
        practiseBtn.text = if (done) "✓ Practised" else "Mark practised"
        practiseBtn.alpha = if (done) 0.75f else 1f

        val count = prefs.practisedCount()
        progressText.text = "Practised $count of ${Metaphors.count}  ·  Today is day ${prefs.todayIndex() + 1} of ${Metaphors.count}"
        progressBar.progress = count
    }

    private fun setLockScreen(force: Boolean) {
        status.text = "Updating lock screen…"
        bg.execute {
            val ok = WallpaperSetter.applyToday(applicationContext, force)
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                status.text = (if (ok) "Lock screen wallpaper set. Next change: 6:00 AM."
                else "Couldn't set the lock screen wallpaper on this device.") +
                    "\n\n" + wallpaperDiagnostics()
                if (force) Toast.makeText(
                    this, if (ok) "Lock screen updated" else "Lock screen update failed",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    /** What the phone reports about its wallpapers, to help explain odd lock screens. */
    private fun wallpaperDiagnostics(): String {
        val wm = WallpaperManager.getInstance(this)
        val homeLive = wm.wallpaperInfo
        val lines = mutableListOf<String>()
        lines += "Home wallpaper: " + (homeLive?.let { "live (${it.packageName})" } ?: "still image")
        if (Build.VERSION.SDK_INT >= 34) {
            val lockLive = wm.getWallpaperInfo(WallpaperManager.FLAG_LOCK)
            lines += "Lock wallpaper: " + (lockLive?.let { "live (${it.packageName})" } ?: "still image")
        }
        lines += "Lock image id: ${wm.getWallpaperId(WallpaperManager.FLAG_LOCK)}"
        if (homeLive != null) {
            lines += "Your home screen uses a live wallpaper. On some phones (e.g. Motorola) " +
                "it keeps covering the lock screen. Set a still picture as the home wallpaper, " +
                "then tap the button above again."
        }
        return lines.joinToString("\n")
    }

    override fun onDestroy() {
        bg.shutdown()
        super.onDestroy()
    }
}
