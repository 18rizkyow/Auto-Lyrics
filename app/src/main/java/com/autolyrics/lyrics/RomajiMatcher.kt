package com.autolyrics.lyrics

import java.text.Normalizer
import kotlin.math.abs

/**
 * Attaches ready-made romaji to lyric lines. NetEase's Japanese and romaji tracks
 * share timestamps; the song being shown may come from another source, so the
 * final match is by the Japanese text itself.
 */
object RomajiMatcher {

    private const val SAME_MOMENT_MS = 300L

    /** True when a Japanese song has lines the local converter cannot write out. */
    fun needsDictionary(lines: List<String>): Boolean =
        lines.any { line -> line.any { it in '぀'..'ヿ' } } &&
            lines.any { line -> line.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN } }

    /** Japanese text (normalised) to romaji, from two LRC tracks of the same recording. */
    fun pair(japaneseLrc: String, romajiLrc: String): Map<String, String> {
        val romaji = LrcParser.parse(romajiLrc).filter { it.text != "♪" }
        return LrcParser.parse(japaneseLrc).mapNotNull { line ->
            val key = key(line.text)
            val match = romaji.minByOrNull { abs(it.timeMs - line.timeMs) }
            if (key.isEmpty() || match == null || abs(match.timeMs - line.timeMs) > SAME_MOMENT_MS) null
            else key to match.text
        }.toMap()
    }

    /** One entry per line, null where no romaji is known. Null when nothing matched. */
    fun align(lines: List<String>, pairs: Map<String, String>): List<String?>? =
        lines.map { pairs[key(it)] }.takeIf { result -> result.any { it != null } }

    private fun key(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFKC).filter { it.isLetterOrDigit() }.lowercase()
}
