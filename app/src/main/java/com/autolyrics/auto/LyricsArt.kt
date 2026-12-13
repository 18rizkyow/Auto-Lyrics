package com.autolyrics.auto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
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
    private var cachedResult: Bitmap? = null

    private var colorCover: Bitmap? = null
    private var background = DEFAULT_BACKGROUND

    /** [index] is the current line, or -1 before the first line starts. */
    fun render(lines: List<LyricLine>, index: Int, cover: Bitmap?): Bitmap {
        val cached = cachedResult
        if (cached != null && cachedLines === lines && cachedIndex == index && cachedCover === cover) {
            return cached
        }

        val text = lines.getOrNull(index)?.text?.ifBlank { null } ?: "♪"
        val width = (SIZE - LEFT - RIGHT).toFloat()
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.DEFAULT_BOLD
            textSize = MAX_TEXT
        }
        // Shrink long lines to fit, then cut off what still does not
        while (paint.textSize > MIN_TEXT && paint.measureText(text) > width) paint.textSize -= 1f
        val shown = TextUtils.ellipsize(text, paint, width, TextUtils.TruncateAt.END).toString()

        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundFor(cover))
        canvas.drawText(shown, LEFT.toFloat(), BASELINE, paint)

        cachedLines = lines
        cachedIndex = index
        cachedCover = cover
        cachedResult = bitmap
        return bitmap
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
        const val LEFT = 32
        /** Wider on the right: the car draws the app badge there. */
        const val RIGHT = 80
        const val BASELINE = 132f
        const val MAX_TEXT = 46f
        const val MIN_TEXT = 32f
        val DEFAULT_BACKGROUND = Color.rgb(40, 40, 48)
    }
}
