package com.aura.daily

import android.app.DatePickerDialog
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : AppCompatActivity() {

    private lateinit var lib: Library
    private var shownId: String = ""
    private val bg = Executors.newSingleThreadExecutor()
    private val previewGen = AtomicInteger()

    private lateinit var card: LinearLayout
    private lateinit var dayLabel: TextView
    private lateinit var arabic: TextView
    private lateinit var title: TextView
    private lateinit var meaning: TextView
    private lateinit var bangla: TextView
    private lateinit var tipLabel: TextView
    private lateinit var tip: TextView
    private lateinit var practiseBtn: Button
    private lateinit var editBtn: Button
    private lateinit var progressText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var preview: ImageView
    private lateinit var status: TextView

    /** Browse / Edit screens return the id of a metaphor to show. */
    private val pickMetaphor = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringExtra(EXTRA_ID)?.let { id -> if (lib.byId(id) != null) show(id) }
        refreshIfTodayChanged()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        lib = Library(this)
        lib.firstDay() // records Day 1 on first launch

        card = findViewById(R.id.card)
        dayLabel = findViewById(R.id.dayLabel)
        arabic = findViewById(R.id.arabic)
        title = findViewById(R.id.title)
        meaning = findViewById(R.id.meaning)
        bangla = findViewById(R.id.bangla)
        tipLabel = findViewById(R.id.tipLabel)
        tip = findViewById(R.id.tip)
        practiseBtn = findViewById(R.id.practiseBtn)
        editBtn = findViewById(R.id.editBtn)
        progressText = findViewById(R.id.progressText)
        progressBar = findViewById(R.id.progressBar)
        preview = findViewById(R.id.preview)
        status = findViewById(R.id.status)

        ResourcesCompat.getFont(this, R.font.noto_sans_bengali)?.let { bangla.typeface = it }
        ResourcesCompat.getFont(this, R.font.amiri_bold)?.let { arabic.typeface = it }

        findViewById<Button>(R.id.prevBtn).setOnClickListener { step(-1) }
        findViewById<Button>(R.id.nextBtn).setOnClickListener { step(+1) }
        findViewById<Button>(R.id.todayBtn).setOnClickListener { show(lib.todayMetaphor().id) }
        practiseBtn.setOnClickListener {
            lib.setPractised(shownId, !lib.isPractised(shownId))
            show(shownId)
        }
        findViewById<Button>(R.id.showTodayBtn).setOnClickListener { chooseDay(lib.today()) }
        findViewById<Button>(R.id.pickDayBtn).setOnClickListener { pickDay() }
        findViewById<Button>(R.id.plannedBtn).setOnClickListener { showPlanned() }
        findViewById<Button>(R.id.addBtn).setOnClickListener {
            pickMetaphor.launch(Intent(this, EditMetaphorActivity::class.java))
        }
        editBtn.setOnClickListener {
            pickMetaphor.launch(Intent(this, EditMetaphorActivity::class.java).putExtra(EXTRA_ID, shownId))
        }
        findViewById<Button>(R.id.browseBtn).setOnClickListener {
            pickMetaphor.launch(Intent(this, BrowseActivity::class.java))
        }
        findViewById<Button>(R.id.settingsBtn).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<Button>(R.id.setNowBtn).setOnClickListener { setLockScreen(force = true) }

        Scheduler.scheduleAll(this)
        show(lib.todayMetaphor().id)
        // Sets the lock screen right away on first open (and whenever today's isn't set yet).
        setLockScreen(force = false)
    }

    override fun onResume() {
        super.onResume()
        // Settings may have changed the look, or a metaphor may have been deleted.
        if (lib.byId(shownId) == null) shownId = lib.todayMetaphor().id
        show(shownId)
    }

    private fun refreshIfTodayChanged() {
        if (lib.byId(shownId) == null) show(lib.todayMetaphor().id)
    }

    // ------------------------------------------------------------ showing

    private fun step(delta: Int) {
        val deck = lib.deck()
        val pos = deck.indexOfFirst { it.id == shownId }
        val next = if (pos < 0) 0 else Math.floorMod(pos + delta, deck.size)
        show(deck[next].id)
    }

    private fun show(id: String) {
        val m = lib.byId(id) ?: lib.todayMetaphor()
        shownId = m.id
        val style = lib.styleFor(m)
        val t = style.theme

        // The card takes the colours of the metaphor's background.
        card.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(t.top, t.mid, t.bottom),
        ).apply {
            cornerRadius = 18 * resources.displayMetrics.density
            setStroke((1 * resources.displayMetrics.density).toInt(), (t.accent and 0x00FFFFFF) or 0x66000000)
        }
        listOf(title, meaning, tip).forEach { it.setTextColor(t.text) }
        listOf(dayLabel, tipLabel, arabic).forEach { it.setTextColor(t.accent) }
        bangla.setTextColor(if (m.usesArabicStyle) t.text else t.accent)
        title.typeface = if (t.pattern == Pattern.CHALK) Typeface.create("casual", Typeface.BOLD)
        else Typeface.create("serif", Typeface.BOLD)

        val today = lib.todayMetaphor()
        val deck = lib.deck()
        val label = buildList {
            if (m.id == today.id) add("TODAY")
            if (m.id == today.id && lib.scheduledFor(lib.today()) != null) add("CHOSEN BY YOU")
            else if (m.id == today.id) add("DAY ${lib.rotationIndex() + 1} OF ${deck.size}")
            add(m.category.label.uppercase())
            if (m.reference.isNotBlank()) add(m.reference.uppercase())
        }.distinct().joinToString("  ·  ")
        dayLabel.text = label

        arabic.visibility = if (m.arabic.isBlank()) View.GONE else View.VISIBLE
        arabic.text = when (m.category) {
            Category.QURAN -> "﴿ ${m.arabic} ﴾"
            Category.HADITH -> "« ${m.arabic} »"
            else -> m.arabic
        }
        title.text = m.title
        setOrHide(meaning, m.meaning)
        setOrHide(bangla, m.bangla)
        setOrHide(tip, m.tip)
        tipLabel.visibility = tip.visibility

        val done = lib.isPractised(m.id)
        practiseBtn.text = if (done) "✓ Practised" else "Mark practised"
        practiseBtn.alpha = if (done) 0.75f else 1f
        editBtn.visibility = if (m.category == Category.PERSONAL) View.VISIBLE else View.GONE

        val count = lib.practisedCount(deck)
        progressText.text = "Practised $count of ${deck.size}  ·  Today is day ${lib.rotationIndex() + 1} of ${deck.size}"
        progressBar.max = deck.size
        progressBar.progress = count

        renderPreview(m)
    }

    private fun setOrHide(v: TextView, text: String) {
        v.text = text
        v.visibility = if (text.isBlank()) View.GONE else View.VISIBLE
    }

    private fun renderPreview(m: Metaphor) {
        val gen = previewGen.incrementAndGet()
        val (w, h) = WallpaperSetter.screenSize(this)
        bg.execute {
            if (gen != previewGen.get()) return@execute
            val bmp: Bitmap = try {
                LockScreenRenderer.render(applicationContext, m, w / 3, h / 3)
            } catch (e: Exception) {
                return@execute
            }
            runOnUiThread {
                if (gen == previewGen.get() && !isFinishing) preview.setImageBitmap(bmp)
            }
        }
    }

    // ------------------------------------------------------------ choosing days

    private fun pickDay() {
        val d = LocalDate.now()
        DatePickerDialog(this, { _, y, mo, day ->
            chooseDay(LocalDate.of(y, mo + 1, day).toEpochDay())
        }, d.year, d.monthValue - 1, d.dayOfMonth).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000
        }.show()
    }

    private fun chooseDay(day: Long) {
        lib.schedule(day, shownId)
        if (day == lib.today()) {
            setLockScreen(force = true)
        } else {
            Toast.makeText(this, "Will show on ${formatDay(day)}", Toast.LENGTH_SHORT).show()
        }
        show(shownId)
    }

    private fun showPlanned() {
        val items = lib.upcoming()
        if (items.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Planned days")
                .setMessage("Nothing planned yet.\n\nOpen any metaphor and tap \"Show this today\" or \"Pick a day…\". " +
                    "Days without a plan follow the daily rotation.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        val labels = items.map { (d, m) -> "${formatDay(d)}\n${m.title}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Planned days (tap to remove)")
            .setItems(labels) { _, which ->
                val (d, m) = items[which]
                AlertDialog.Builder(this)
                    .setMessage("Remove \"${m.title}\" from ${formatDay(d)}?")
                    .setPositiveButton("Remove") { _, _ ->
                        lib.unschedule(d)
                        if (d == lib.today()) setLockScreen(force = true)
                        show(shownId)
                    }
                    .setNegativeButton("Keep", null)
                    .show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun formatDay(day: Long): String =
        if (day == lib.today()) "Today" else LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEE d MMM yyyy"))

    // ------------------------------------------------------------ lock screen

    private fun setLockScreen(force: Boolean) {
        status.text = "Updating lock screen…"
        bg.execute {
            val ok = try {
                WallpaperSetter.applyToday(applicationContext, force)
            } catch (e: Exception) {
                false
            }
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                status.text = (if (ok) "Lock screen wallpaper set: \"${lib.todayMetaphor().title}\". Next change: 6:00 AM."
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

    companion object {
        const val EXTRA_ID = "metaphor_id"
    }
}
