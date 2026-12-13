package com.autolyrics.auto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.autolyrics.model.LyricLine
import com.autolyrics.util.AlbumColorExtractor

/**
 * Draws the current lyric line into a square picture that is sent to the car in
 * place of the album art.
 *
 * The split dashboard uses the picture as the card background and crops its top
 * and bottom, with the song name and buttons drawn over the middle. The line sits
 * in the free band above them.
 */
class LyricsArt {

    private var cachedLines: List<LyricLine>? = null
    private var cachedIndex = 0
    private var cachedCover: Bitmap? = null
    private var cachedFull = false
    private var cachedResult: Bitmap? = null

    private var colorCover: Bitmap? = null
    private var background = DEFAULT_BACKGROUND

    /**
     * [index] is the current line, or -1 before the first line starts. [full] draws
     * a page of lines for the full player instead of the single dashboard line.
     */
    fun render(lines: List<LyricLine>, index: Int, cover: Bitmap?, full: Boolean): Bitmap {
        val cached = cachedResult
        if (cached != null && cachedLines === lines && cachedIndex == index && cachedCover === cover && cachedFull == full
        ) {
            return cached
        }

        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundFor(cover))
        if (full) drawPage(canvas, lines, index) else drawSingle(canvas, lines, index)

        cachedLines = lines
        cachedIndex = index
        cachedCover = cover
        cachedFull = full
        cachedResult = bitmap
        return bitmap
    }

    private fun drawSingle(canvas: Canvas, lines: List<LyricLine>, index: Int) {
        val text = lines.getOrNull(index)?.text?.ifBlank { null } ?: "♪"
        val width = (SIZE - LEFT - RIGHT).toFloat()
        val paint = paint(Color.WHITE, MAX_TEXT)
        // Shrink long lines to fit, then cut off what still does not
        while (paint.textSize > MIN_TEXT && paint.measureText(text) > width) paint.textSize -= 1f
        val shown = TextUtils.ellipsize(text, paint, width, TextUtils.TruncateAt.END).toString()
        canvas.drawText(shown, LEFT.toFloat(), BASELINE, paint)
    }

    /** One earlier line, the current one bright, then the lines coming up. */
    private fun drawPage(canvas: Canvas, lines: List<LyricLine>, index: Int) {
        fun block(i: Int): StaticLayout {
            val current = i == index
            val text = lines.getOrNull(i)?.text?.ifBlank { null } ?: "♪"
            val paint = paint(if (current) Color.WHITE else DIM, if (current) PAGE_CURRENT else PAGE_OTHER)
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, SIZE - 2 * LEFT)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(if (current) 3 else 2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
        }

        val first = maxOf(index - 1, 0)
        var y = LEFT
        for (i in first until minOf(lines.size, maxOf(index, 0) + 4)) {
            val layout = block(i)
            if (y + layout.height > SIZE - LEFT) break
            canvas.save()
            canvas.translate(LEFT.toFloat(), y.toFloat())
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + GAP
        }
    }

    private fun paint(textColor: Int, size: Float) = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        typeface = Typeface.DEFAULT_BOLD
        textSize = size
    }

    private fun backgroundFor(cover: Bitmap?): Int {
        if (cover !== colorCover) {
            colorCover = cover
            background = cover
                ?.let { runCatching { AlbumColorExtractor.extract(it).dominant }.getOrNull() }
                ?: DEFAULT_BACKGROUND
        }
        return background
    }

    private companion object {
        const val SIZE = 480
        /** Cards narrower than they are tall crop the sides of the picture. */
        const val LEFT = 64
        const val RIGHT = 64
        const val BASELINE = 132f
        const val MAX_TEXT = 46f
        const val MIN_TEXT = 28f
        const val PAGE_CURRENT = 40f
        const val PAGE_OTHER = 32f
        const val GAP = 20
        val DIM = Color.argb(130, 255, 255, 255)
        val DEFAULT_BACKGROUND = Color.rgb(40, 40, 48)
    }
}
