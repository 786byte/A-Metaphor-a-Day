package com.aura.daily

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Draws a metaphor as a lock-screen image on the chosen background. */
object LockScreenRenderer {

    // The text sits between these fractions of the screen height, below the
    // lock-screen clock and widgets and above the bottom shortcuts.
    private const val TOP = 0.40f
    private const val BOTTOM = 0.86f

    fun render(context: Context, m: Metaphor, width: Int, height: Int): Bitmap {
        val lib = Library(context)
        val style = lib.styleFor(m)
        val theme = style.theme
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rnd = Random(m.id.hashCode())
        val s0 = width / 1080f

        drawBackground(canvas, style, width, height, rnd)
        if (m.usesArabicStyle) drawArch(canvas, theme, width, height, s0)

        val fonts = Fonts(context, theme)
        val margin = width * if (m.usesArabicStyle) 0.13f else 0.09f
        val contentW = (width - 2 * margin).toInt()
        val top = height * TOP
        val bottom = height * BOTTOM

        var scale = s0
        var blocks: List<Block>
        var total: Float
        while (true) {
            blocks = buildBlocks(m, lib.textMode, theme, fonts, scale, contentW)
            total = blocks.sumOf { (it.height + it.gapAfter).toDouble() }.toFloat()
            if (total <= bottom - top || scale < s0 * 0.35f) break
            scale *= 0.93f
        }

        // Chalk text is drawn on its own layer so it can be "dusted".
        val chalk = theme.pattern == Pattern.CHALK
        val layer = if (chalk) Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888) else null
        val tc = if (layer != null) Canvas(layer) else canvas

        var y = top + (bottom - top - total) * 0.45f
        for (b in blocks) {
            b.draw(tc, margin, y, contentW)
            y += b.height + b.gapAfter
        }

        if (layer != null) {
            chalkify(layer, rnd, width * height / 30)
            canvas.drawBitmap(layer, 0f, 0f, null)
            layer.recycle()
        }
        return bmp
    }

    // ------------------------------------------------------------ text

    private class Fonts(context: Context, theme: BgTheme) {
        val bangla: Typeface = ResourcesCompat.getFont(context, R.font.noto_sans_bengali) ?: Typeface.DEFAULT
        val arabic: Typeface = ResourcesCompat.getFont(context, R.font.amiri_bold) ?: Typeface.DEFAULT_BOLD
        val title: Typeface = if (theme.pattern == Pattern.CHALK) Typeface.create("casual", Typeface.BOLD)
        else Typeface.create("serif", Typeface.BOLD)
        val body: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        val label: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun paint(tf: Typeface, sizePx: Float, color: Int, tracking: Float = 0f, alpha: Int = 255) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = sizePx; this.color = color
            letterSpacing = tracking; this.alpha = alpha
        }

    private fun buildBlocks(
        m: Metaphor, mode: Int, t: BgTheme, f: Fonts, s: Float, w: Int,
    ): List<Block> {
        val center = Layout.Alignment.ALIGN_CENTER
        val out = ArrayList<Block>()
        val arabicStyle = m.usesArabicStyle

        if (arabicStyle) {
            val label = m.reference.ifBlank { if (m.category == Category.PERSONAL) "" else m.category.label }
            if (label.isNotBlank()) {
                out += TextBlock(label.uppercase(), paint(f.label, 28f * s, t.accent, 0.2f, 220), w, center, 26f * s)
            }
            if (m.arabic.isNotBlank()) {
                val ar = when (m.category) {
                    Category.QURAN -> "﴿ ${m.arabic} ﴾"
                    Category.HADITH -> "« ${m.arabic} »"
                    else -> m.arabic
                }
                out += TextBlock(
                    ar, paint(f.arabic, 84f * s, t.accent), w, center, 30f * s, 1.32f,
                    TextDirectionHeuristics.RTL,
                )
            }
            out += Ornament(t.accent, s, 34f * s)
            out += TextBlock(m.title, paint(f.title, 54f * s, t.text), w, center, 0f, 1.08f)
        } else {
            out += TextBlock(m.title, paint(f.title, 96f * s, t.text), w, center, 30f * s, 1.08f)
            out += if (t.pattern == Pattern.CHALK) Squiggle(t.text, s, 0f) else Ornament(t.accent, s, 0f)
        }

        if (mode >= TextMode.TITLE_BANGLA && m.bangla.isNotBlank()) {
            out.last().gap(40f * s)
            out += TextBlock(m.bangla, paint(f.bangla, 44f * s, if (arabicStyle) t.text else t.accent),
                w, center, 0f, 1.25f)
        }
        if (mode >= TextMode.FULL) {
            if (m.meaning.isNotBlank()) {
                out.last().gap(36f * s)
                out += TextBlock(m.meaning, paint(f.body, 38f * s, t.text, alpha = 235), w, center, 0f)
            }
            if (m.tip.isNotBlank()) {
                out.last().gap(44f * s)
                out += TextBlock("TRY THIS IN CLASS", paint(f.label, 28f * s, t.accent, 0.18f), w, center, 12f * s)
                out += TextBlock(m.tip, paint(f.body, 36f * s, t.text, alpha = 230), w, center, 0f)
            }
        }
        return out
    }

    private abstract class Block(var gapAfter: Float) {
        abstract val height: Float
        abstract fun draw(c: Canvas, x: Float, y: Float, w: Int)
        fun gap(g: Float) { gapAfter = g }
    }

    private class TextBlock(
        text: CharSequence, paint: TextPaint, width: Int, align: Layout.Alignment,
        gapAfter: Float, spacing: Float = 1.12f,
        dir: TextDirectionHeuristic = TextDirectionHeuristics.FIRSTSTRONG_LTR,
    ) : Block(gapAfter) {
        val layout: StaticLayout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(align)
            .setTextDirection(dir)
            .setLineSpacing(0f, spacing)
            .setIncludePad(true)
            .build()
        override val height: Float get() = layout.height.toFloat()
        override fun draw(c: Canvas, x: Float, y: Float, w: Int) {
            c.save(); c.translate(x, y); layout.draw(c); c.restore()
        }
    }

    /** A hand-drawn chalk wave. */
    private class Squiggle(val color: Int, val s: Float, gapAfter: Float) : Block(gapAfter) {
        override val height: Float get() = 24f * s
        override fun draw(c: Canvas, x: Float, y: Float, w: Int) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color; alpha = 200
                style = Paint.Style.STROKE; strokeWidth = 5f * s
                strokeCap = Paint.Cap.ROUND
            }
            val len = w * 0.34f
            val sx = x + (w - len) / 2f
            val mid = y + height / 2f
            val path = Path().apply {
                moveTo(sx, mid)
                val seg = len / 6f
                for (i in 0 until 6) {
                    val dy = if (i % 2 == 0) -8f * s else 8f * s
                    quadTo(sx + seg * i + seg / 2, mid + dy, sx + seg * (i + 1), mid)
                }
            }
            c.drawPath(path, p)
        }
    }

    /** Line — eight-point star — line. */
    private class Ornament(val color: Int, val s: Float, gapAfter: Float) : Block(gapAfter) {
        override val height: Float get() = 34f * s
        override fun draw(c: Canvas, x: Float, y: Float, w: Int) {
            val cx = x + w / 2f
            val cy = y + height / 2f
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color; style = Paint.Style.STROKE; strokeWidth = 2.5f * s
            }
            val half = w * 0.2f
            val r = 13f * s
            c.drawLine(cx - half, cy, cx - r * 1.8f, cy, p)
            c.drawLine(cx + r * 1.8f, cy, cx + half, cy, p)
            p.style = Paint.Style.FILL
            c.drawPath(star8(cx, cy, r), p)
            c.drawCircle(cx - half, cy, 3.5f * s, p)
            c.drawCircle(cx + half, cy, 3.5f * s, p)
        }
    }

    /** An eight-point star made of two squares (Rub el Hizb shape). */
    private fun star8(cx: Float, cy: Float, r: Float): Path {
        val path = Path()
        for (k in 0 until 2) {
            val a0 = Math.PI / 4 * k
            for (i in 0 until 4) {
                val a = a0 + Math.PI / 2 * i
                val px = cx + r * cos(a).toFloat()
                val py = cy + r * sin(a).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
        path.fillType = Path.FillType.WINDING
        return path
    }

    // ------------------------------------------------------------ backgrounds

    private fun drawBackground(c: Canvas, style: Library.Style, w: Int, h: Int, rnd: Random) {
        val t = style.theme
        val wf = w.toFloat()
        val hf = h.toFloat()
        val s = w / 1080f

        val photo = style.photo
        if (photo != null && drawPhoto(c, photo, w, h)) {
            val shade = Paint().apply { color = Color.argb(style.darkenPercent * 255 / 100, 0, 0, 0) }
            c.drawRect(0f, 0f, wf, hf, shade)
            return
        }

        val bg = Paint()
        bg.shader = LinearGradient(0f, 0f, 0f, hf, intArrayOf(t.top, t.mid, t.bottom),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, wf, hf, bg)

        when (t.pattern) {
            Pattern.CHALK -> {
                val smudge = Paint(Paint.ANTI_ALIAS_FLAG)
                repeat(22) {
                    val cx = rnd.nextFloat() * w
                    val cy = rnd.nextFloat() * h
                    val r = w * (0.15f + rnd.nextFloat() * 0.35f)
                    smudge.shader = RadialGradient(cx, cy, r, Color.argb(6 + rnd.nextInt(10), 255, 255, 255),
                        Color.TRANSPARENT, Shader.TileMode.CLAMP)
                    c.drawCircle(cx, cy, r, smudge)
                }
                val n = w * h / 45
                val pts = FloatArray(n * 2) { i -> if (i % 2 == 0) rnd.nextFloat() * w else rnd.nextFloat() * h }
                c.drawPoints(pts, Paint().apply { color = Color.argb(14, 255, 255, 255); strokeWidth = 2f })
            }
            Pattern.GEOMETRIC -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = t.accent; alpha = 30; style = Paint.Style.STROKE; strokeWidth = 2f * s
                }
                val step = wf / 5f
                var row = 0
                var y = -step / 2
                while (y < hf + step) {
                    var x = if (row % 2 == 0) 0f else step / 2
                    while (x < wf + step) {
                        c.drawPath(star8(x, y, step * 0.36f), p)
                        c.drawCircle(x, y, step * 0.12f, p)
                        x += step
                    }
                    y += step / 2; row++
                }
                // A soft glow behind the text so the pattern stays in the background.
                val glow = Paint()
                glow.shader = RadialGradient(wf / 2, hf * 0.62f, hf * 0.42f,
                    intArrayOf(t.mid, Color.argb(160, Color.red(t.mid), Color.green(t.mid), Color.blue(t.mid)), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, wf, hf, glow)
            }
            Pattern.STARS -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                repeat(320) {
                    p.alpha = 40 + rnd.nextInt(200)
                    c.drawCircle(rnd.nextFloat() * wf, rnd.nextFloat() * hf, (0.6f + rnd.nextFloat() * 2.2f) * s, p)
                }
                p.color = t.accent
                repeat(10) {
                    p.alpha = 120 + rnd.nextInt(120)
                    val cx = rnd.nextFloat() * wf
                    val cy = rnd.nextFloat() * hf
                    val r = (8f + rnd.nextFloat() * 10f) * s
                    val sp = Path().apply {
                        moveTo(cx, cy - r); quadTo(cx, cy, cx + r, cy); quadTo(cx, cy, cx, cy + r)
                        quadTo(cx, cy, cx - r, cy); quadTo(cx, cy, cx, cy - r); close()
                    }
                    c.drawPath(sp, p)
                }
            }
            Pattern.PLAIN, Pattern.PHOTO -> Unit
        }

        // Vignette.
        val vig = Paint()
        vig.shader = RadialGradient(wf / 2, hf / 2, hf * 0.75f,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(110, 0, 0, 0)),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, wf, hf, vig)
    }

    /** A mihrab-style pointed arch framing the Arabic text. */
    private fun drawArch(c: Canvas, t: BgTheme, w: Int, h: Int, s: Float) {
        fun arch(inset: Float): Path {
            val x0 = w * 0.06f + inset
            val x1 = w * 0.94f - inset
            val cx = w / 2f
            val shoulder = h * (TOP - 0.01f) + inset
            val apex = h * (TOP - 0.075f) + inset
            val bottom = h * 0.92f - inset
            return Path().apply {
                moveTo(x0, bottom)
                lineTo(x0, shoulder)
                cubicTo(x0, shoulder - (shoulder - apex) * 0.55f, cx - (cx - x0) * 0.35f, apex + (shoulder - apex) * 0.15f, cx, apex)
                cubicTo(cx + (x1 - cx) * 0.35f, apex + (shoulder - apex) * 0.15f, x1, shoulder - (shoulder - apex) * 0.55f, x1, shoulder)
                lineTo(x1, bottom)
                close()
            }
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; alpha = 50 }
        c.drawPath(arch(0f), fill)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = t.accent; style = Paint.Style.STROKE; strokeWidth = 3f * s; alpha = 170
        }
        c.drawPath(arch(0f), p)
        p.strokeWidth = 1.5f * s; p.alpha = 90
        c.drawPath(arch(14f * s), p)
        // Star at the top of the arch.
        p.style = Paint.Style.FILL; p.alpha = 220
        c.drawPath(star8(w / 2f, h * (TOP - 0.075f) - 4f * s, 16f * s), p)
    }

    private fun drawPhoto(c: Canvas, file: File, w: Int, h: Int): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= w && bounds.outHeight / (sample * 2) >= h) sample *= 2
        val img = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return false
        val scale = maxOf(w / img.width.toFloat(), h / img.height.toFloat())
        val mtx = Matrix().apply {
            postScale(scale, scale)
            postTranslate((w - img.width * scale) / 2f, (h - img.height * scale) / 2f)
        }
        c.drawBitmap(img, mtx, Paint(Paint.FILTER_BITMAP_FLAG))
        img.recycle()
        return true
    }

    /** Knock tiny holes into the text so it looks like chalk on a board. */
    private fun chalkify(layer: Bitmap, rnd: Random, count: Int) {
        val c = Canvas(layer)
        val eraser = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            strokeWidth = maxOf(1.5f, layer.width / 540f)
        }
        val w = layer.width
        val h = layer.height
        for (alpha in intArrayOf(70, 150)) {
            eraser.color = Color.argb(alpha, 0, 0, 0)
            val pts = FloatArray(count) { i -> if (i % 2 == 0) rnd.nextFloat() * w else rnd.nextFloat() * h }
            c.drawPoints(pts, eraser)
        }
    }
}
