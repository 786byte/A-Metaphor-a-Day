package com.aura.daily

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import java.util.concurrent.Executors

class SettingsActivity : AppCompatActivity() {

    private lateinit var lib: Library
    private var changed = false
    private val bg = Executors.newSingleThreadExecutor()
    private var photoGroup: Group = Group.GENERAL
    private val sections = mutableMapOf<Group, Section>()

    private class Section(
        val swatches: LinearLayout,
        val darkenRow: View,
        val darken: SeekBar,
        val preview: ImageView,
    )

    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) savePhoto(photoGroup, uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        lib = Library(this)

        // Lock screen text.
        val modes = findViewById<RadioGroup>(R.id.textMode)
        modes.check(when (lib.textMode) {
            TextMode.FULL -> R.id.modeFull
            TextMode.TITLE_BANGLA -> R.id.modeBangla
            else -> R.id.modeTitle
        })
        modes.setOnCheckedChangeListener { _, id ->
            lib.textMode = when (id) {
                R.id.modeFull -> TextMode.FULL
                R.id.modeBangla -> TextMode.TITLE_BANGLA
                else -> TextMode.TITLE
            }
            changed = true
            refreshPreviews()
        }

        // Backgrounds.
        val holder = findViewById<LinearLayout>(R.id.bgSections)
        Group.values().forEach { holder.addView(buildSection(it)) }

        // Rotation.
        val boxes = findViewById<LinearLayout>(R.id.categoryBoxes)
        Category.values().forEach { c ->
            boxes.addView(CheckBox(this).apply {
                text = when (c) {
                    Category.TEACHING -> "Teaching metaphors (${lib.inCategory(c).size})"
                    Category.QURAN -> "Quran (${lib.inCategory(c).size})"
                    Category.HADITH -> "Hadith (${lib.inCategory(c).size})"
                    Category.PERSONAL -> "My own (${lib.inCategory(c).size})"
                }
                setTextColor(ContextCompat.getColor(context, R.color.chalk))
                buttonTintList = ContextCompat.getColorStateList(context, R.color.chalk_yellow)
                isChecked = lib.isEnabled(c)
                setOnCheckedChangeListener { b, on ->
                    val others = Category.values().filter { it != c && lib.isEnabled(it) }
                    if (!on && others.isEmpty()) {
                        b.isChecked = true
                        Toast.makeText(context, "Keep at least one", Toast.LENGTH_SHORT).show()
                    } else {
                        lib.setEnabled(c, on); changed = true
                    }
                }
            })
        }
        findViewById<CheckBox>(R.id.mix).apply {
            isChecked = lib.mixCategories
            setOnCheckedChangeListener { _, on -> lib.mixCategories = on; changed = true }
        }

        refreshSwatches()
        refreshPreviews()
    }

    override fun onPause() {
        super.onPause()
        if (changed) {
            changed = false
            Scheduler.applyNow(this)
        }
    }

    override fun onDestroy() {
        bg.shutdown()
        super.onDestroy()
    }

    // ------------------------------------------------------------ background section

    private fun buildSection(g: Group): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(TextView(this, null, 0, R.style.SectionHeader).apply {
            text = "BACKGROUND · ${g.label.uppercase()}"
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(26); bottomMargin = dp(8) })

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        box.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        })

        val photoBtn = Button(this, null, 0, R.style.ChalkButton).apply {
            text = "Choose a photo from my gallery…"
            setOnClickListener {
                photoGroup = g
                pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        box.addView(photoBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(10) })

        val darkenRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        darkenRow.addView(TextView(this).apply {
            text = "Darken photo"
            setTextColor(ContextCompat.getColor(context, R.color.chalk))
        })
        val seek = SeekBar(this).apply {
            max = 90
            progress = lib.darken(g)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, v: Int, fromUser: Boolean) {}
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {
                    lib.setDarken(g, progress); changed = true; refreshPreviews()
                }
            })
        }
        darkenRow.addView(seek, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(darkenRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(8) })

        val preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Preview"
        }
        box.addView(preview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(300))
            .apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(12) })

        sections[g] = Section(row, darkenRow, seek, preview)
        return box
    }

    private fun refreshSwatches() {
        for ((g, sec) in sections) {
            sec.swatches.removeAllViews()
            val selected = lib.themeId(g)
            Themes.all.forEach { t ->
                val isPhoto = t.id == Themes.PHOTO_ID
                if (isPhoto && !lib.photoFile(g).exists()) return@forEach
                sec.swatches.addView(swatch(t, g, t.id == selected))
            }
            sec.darkenRow.visibility = if (selected == Themes.PHOTO_ID) View.VISIBLE else View.GONE
        }
    }

    private fun swatch(t: BgTheme, g: Group, selected: Boolean): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, 0, dp(10), 0)
        }
        val tile = TextView(this).apply {
            gravity = Gravity.CENTER
            text = if (t.id == Themes.PHOTO_ID) "📷" else if (g == Group.ARABIC) "ب" else "Aa"
            setTextColor(t.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(t.top, t.mid, t.bottom)).apply {
                cornerRadius = dp(10).toFloat()
                if (selected) setStroke(dp(3), ContextCompat.getColor(context, R.color.chalk_yellow))
                else setStroke(dp(1), Color.argb(90, 255, 255, 255))
            }
        }
        col.addView(tile, LinearLayout.LayoutParams(dp(64), dp(96)))
        col.addView(TextView(this).apply {
            text = t.name
            setTextColor(ContextCompat.getColor(context, if (selected) R.color.chalk_yellow else R.color.chalk_dim))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(74), ViewGroup.LayoutParams.WRAP_CONTENT))
        col.setOnClickListener {
            lib.setThemeId(g, t.id)
            changed = true
            refreshSwatches()
            refreshPreviews()
        }
        return col
    }

    private fun sampleFor(g: Group): Metaphor {
        val today = lib.todayMetaphor()
        if (lib.groupOf(today) == g && today.background.isBlank()) return today
        return if (g == Group.ARABIC) IslamicMetaphors.quran[0] else Library.TEACHING[0]
    }

    private fun refreshPreviews() {
        val (w, h) = WallpaperSetter.screenSize(this)
        for ((g, sec) in sections) {
            val m = sampleFor(g)
            bg.execute {
                val bmp: Bitmap = try {
                    LockScreenRenderer.render(applicationContext, m, w / 4, h / 4)
                } catch (e: Exception) {
                    return@execute
                }
                runOnUiThread { if (!isFinishing) sec.preview.setImageBitmap(bmp) }
            }
        }
    }

    // ------------------------------------------------------------ photos

    /** Copies the picked image into the app (scaled down) so the 6 AM job can always read it. */
    private fun savePhoto(g: Group, uri: Uri) {
        val (w, h) = WallpaperSetter.screenSize(this)
        bg.execute {
            val ok = try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= w && bounds.outHeight / (sample * 2) >= h) sample *= 2
                val img = contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
                if (img == null) false else {
                    val upright = rotateUpright(img, uri)
                    lib.photoFile(g).outputStream().use { upright.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                    upright.recycle()
                    true
                }
            } catch (e: Exception) {
                false
            }
            runOnUiThread {
                if (ok) {
                    lib.setThemeId(g, Themes.PHOTO_ID)
                    changed = true
                    refreshSwatches()
                    refreshPreviews()
                } else {
                    Toast.makeText(this, "Couldn't open that picture", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** Camera photos are often stored sideways with an EXIF "rotate" note. */
    private fun rotateUpright(img: Bitmap, uri: Uri): Bitmap {
        val deg = try {
            contentResolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
        } catch (e: Exception) {
            0
        }
        if (deg == 0) return img
        val m = Matrix().apply { postRotate(deg.toFloat()) }
        val out = Bitmap.createBitmap(img, 0, 0, img.width, img.height, m, true)
        if (out != img) img.recycle()
        return out
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
