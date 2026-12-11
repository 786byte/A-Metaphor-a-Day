package com.aura.daily

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import kotlin.random.Random

/** Draws a metaphor as a chalkboard image sized for the lock screen. */
object LockScreenRenderer {

    private const val CHALK_WHITE = 0xFFF4F1E8.toInt()
    private const val CHALK_YELLOW = 0xFFF6E7A1.toInt()
    private const val CHALK_PINK = 0xFFF5B8C4.toInt()

    fun render(context: Context, index: Int, width: Int, height: Int): Bitmap {
        val m = Metaphors.all[index]
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rnd = Random(index * 7919 + 17)

        drawBoard(canvas, width, height, rnd)

        val bangla = ResourcesCompat.getFont(context, R.font.noto_sans_bengali)
            ?: Typeface.DEFAULT
        val hand = Typeface.create("casual", Typeface.BOLD)
        val body = Typeface.create("sans-serif", Typeface.NORMAL)
        val label = Typeface.create("sans-serif-medium", Typeface.NORMAL)

        // Text is drawn on its own layer so it can be "dusted" like chalk.
        val textLayer = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val tc = Canvas(textLayer)

        val margin = width * 0.09f
        val contentW = (width - 2 * margin).toInt()
        val top = height * 0.30f      // keep clear of the lock-screen clock
        val bottom = height * 0.86f   // keep clear of lock-screen shortcuts

        var scale = width / 1080f
        var blocks: List<Block>
        var total: Float
        while (true) {
            blocks = buildBlocks(m, index, scale, contentW, hand, body, label, bangla)
            total = blocks.sumOf { (it.height + it.gapAfter).toDouble() }.toFloat()
            if (total <= bottom - top || scale < 0.5f) break
            scale *= 0.93f
        }

        var y = maxOf(top, top + (bottom - top - total) * 0.45f)
        for (b in blocks) {
            b.draw(tc, margin, y, contentW)
            y += b.height + b.gapAfter
        }

        chalkify(textLayer, rnd, width * height / 30)
        canvas.drawBitmap(textLayer, 0f, 0f, null)
        textLayer.recycle()
        return bmp
    }

    private fun drawBoard(c: Canvas, w: Int, h: Int, rnd: Random) {
        val bg = Paint()
        bg.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xFF1F3D30.toInt(), 0xFF2B5240.toInt(), 0xFF1C382C.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // Old erased-chalk smudges.
        val smudge = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(22) {
            val cx = rnd.nextFloat() * w
            val cy = rnd.nextFloat() * h
            val r = w * (0.15f + rnd.nextFloat() * 0.35f)
            val a = 6 + rnd.nextInt(10)
            smudge.shader = RadialGradient(
                cx, cy, r, Color.argb(a, 255, 255, 255), Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            c.drawCircle(cx, cy, r, smudge)
        }

        // Fine dust grain.
        val n = w * h / 45
        val pts = FloatArray(n * 2) { i -> if (i % 2 == 0) rnd.nextFloat() * w else rnd.nextFloat() * h }
        val dust = Paint().apply { color = Color.argb(14, 255, 255, 255); strokeWidth = 2f }
        c.drawPoints(pts, dust)

        // Vignette.
        val vig = Paint()
        vig.shader = RadialGradient(
            w / 2f, h / 2f, h * 0.75f,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(120, 0, 0, 0)),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vig)
    }

    /** Knock tiny holes into the text so it looks like chalk on a board. */
    private fun chalkify(layer: Bitmap, rnd: Random, count: Int) {
        val c = Canvas(layer)
        val eraser = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            strokeWidth = maxOf(2f, layer.width / 540f)
        }
        val w = layer.width
        val h = layer.height
        for (alpha in intArrayOf(70, 150)) {
            eraser.color = Color.argb(alpha, 0, 0, 0)
            val pts = FloatArray(count) { i -> if (i % 2 == 0) rnd.nextFloat() * w else rnd.nextFloat() * h }
            c.drawPoints(pts, eraser)
        }
    }

    private abstract class Block(val gapAfter: Float) {
        abstract val height: Float
        abstract fun draw(c: Canvas, x: Float, y: Float, w: Int)
    }

    private class TextBlock(
        text: CharSequence, paint: TextPaint, width: Int,
        align: Layout.Alignment, gapAfter: Float, spacing: Float = 1.12f,
    ) : Block(gapAfter) {
        val layout: StaticLayout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(align)
            .setLineSpacing(0f, spacing)
            .setIncludePad(true)
            .build()
        override val height: Float get() = layout.height.toFloat()
        override fun draw(c: Canvas, x: Float, y: Float, w: Int) {
            c.save(); c.translate(x, y); layout.draw(c); c.restore()
        }
    }

    private class Squiggle(val s: Float, gapAfter: Float) : Block(gapAfter) {
        override val height: Float get() = 24f * s
        override fun draw(c: Canvas, x: Float, y: Float, w: Int) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = CHALK_WHITE; alpha = 200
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

    private fun paint(tf: Typeface, sizePx: Float, color: Int, tracking: Float = 0f) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = sizePx; this.color = color
            letterSpacing = tracking
        }

    private fun buildBlocks(
        m: Metaphor, index: Int, s: Float, w: Int,
        hand: Typeface, body: Typeface, label: Typeface, bangla: Typeface,
    ): List<Block> {
        val center = Layout.Alignment.ALIGN_CENTER
        return listOf(
            TextBlock(
                "AURA DAILY  ·  DAY ${index + 1} OF ${Metaphors.count}",
                paint(label, 30f * s, CHALK_WHITE, 0.18f).apply { alpha = 170 },
                w, center, 34f * s,
            ),
            TextBlock(m.title, paint(hand, 78f * s, CHALK_WHITE), w, center, 22f * s, 1.05f),
            Squiggle(s, 34f * s),
            TextBlock(m.meaning, paint(body, 42f * s, CHALK_WHITE), w, center, 40f * s),
            TextBlock(m.bangla, paint(bangla, 46f * s, CHALK_YELLOW), w, center, 60f * s, 1.25f),
            TextBlock(
                "TRY THIS IN CLASS",
                paint(label, 30f * s, CHALK_PINK, 0.18f), w, center, 14f * s,
            ),
            TextBlock(m.tip, paint(body, 38f * s, CHALK_WHITE).apply { alpha = 235 }, w, center, 0f),
        )
    }
}
