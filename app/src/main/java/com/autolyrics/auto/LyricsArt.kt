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
 * Draws the current lyric (bright) and the next two (dim) into a square picture
 * that is sent to the car in place of the album art.
 */
class LyricsArt {

    private var cachedLines: List<LyricLine>? = null
    private var cachedIndex = 0
    private var cachedCover: Bitmap? = null
    private var cachedResult: Bitmap? = null

    private var colorCover: Bitmap? = null
    private var background = DEFAULT_BACKGROUND

    /** [index] is the current line, or -1 before the first line starts. */
    fun render(lines: List<LyricLine>, index: Int, cover: Bitmap?): Bitmap {
        val cached = cachedResult
        if (cached != null && cachedLines === lines && cachedIndex == index && cachedCover === cover) {
            return cached
        }

        val rows = ArrayList<Pair<String, Boolean>>()
        if (index < 0) rows.add("♪" to true)
        for (i in maxOf(index, 0)..(index + UPCOMING)) {
            val line = lines.getOrNull(i) ?: continue
            rows.add(line.text.ifBlank { "♪" } to (i == index))
        }

        val blocks = rows.map { (text, current) -> layout(text, current) }
        val height = blocks.sumOf { it.height } + GAP * (blocks.size - 1)

        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundFor(cover))
        canvas.translate(MARGIN.toFloat(), maxOf(MARGIN, (SIZE - height) / 2).toFloat())
        for (block in blocks) {
            block.draw(canvas)
            canvas.translate(0f, (block.height + GAP).toFloat())
        }

        cachedLines = lines
        cachedIndex = index
        cachedCover = cover
        cachedResult = bitmap
        return bitmap
    }

    private fun layout(text: String, current: Boolean): StaticLayout {
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            color = if (current) Color.WHITE else DIM
            textSize = if (current) CURRENT_TEXT else NEXT_TEXT
            typeface = Typeface.DEFAULT_BOLD
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, SIZE - 2 * MARGIN)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(if (current) 4 else 2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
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
        const val MARGIN = 32
        const val GAP = 22
        const val UPCOMING = 2
        const val CURRENT_TEXT = 46f
        const val NEXT_TEXT = 34f
        val DIM = Color.argb(150, 255, 255, 255)
        val DEFAULT_BACKGROUND = Color.rgb(40, 40, 48)
    }
}
