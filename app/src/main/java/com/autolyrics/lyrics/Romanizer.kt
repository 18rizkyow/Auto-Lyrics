package com.autolyrics.lyrics

/**
 * Writes Korean and Japanese kana in Latin letters. Kanji needs a dictionary, so a
 * line that still holds Chinese characters is left as it was.
 */
object Romanizer {

    private val INITIALS = arrayOf(
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s",
        "ss", "", "j", "jj", "ch", "k", "t", "p", "h"
    )
    private val VOWELS = arrayOf(
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae",
        "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i"
    )
    private val FINALS = arrayOf(
        "", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l",
        "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t"
    )
    /** How a final consonant sounds when the next syllable starts with a vowel. */
    private val CARRIED = arrayOf(
        "", "g", "kk", "ks", "n", "nj", "n", "d", "r", "lg", "lm", "lb", "ls", "lt",
        "lp", "r", "m", "b", "ps", "s", "ss", "ng", "j", "ch", "k", "t", "p", ""
    )
    private const val SILENT_INITIAL = 11
    private const val NG_FINAL = 21
    private val HANGUL = '가'..'힣'

    private val KANA: Map<String, String> = buildMap {
        fun row(kana: String, latin: String) {
            val parts = latin.split(" ")
            kana.forEachIndexed { i, c -> put(c.toString(), parts[i]) }
        }
        row("あいうえお", "a i u e o")
        row("かきくけこ", "ka ki ku ke ko")
        row("さしすせそ", "sa shi su se so")
        row("たちつてと", "ta chi tsu te to")
        row("なにぬねの", "na ni nu ne no")
        row("はひふへほ", "ha hi fu he ho")
        row("まみむめも", "ma mi mu me mo")
        row("やゆよ", "ya yu yo")
        row("らりるれろ", "ra ri ru re ro")
        row("わをん", "wa o n")
        row("がぎぐげご", "ga gi gu ge go")
        row("ざじずぜぞ", "za ji zu ze zo")
        row("だぢづでど", "da ji zu de do")
        row("ばびぶべぼ", "ba bi bu be bo")
        row("ぱぴぷぺぽ", "pa pi pu pe po")
        row("ぁぃぅぇぉゃゅょゎゔ", "a i u e o ya yu yo wa vu")
        for ((kana, stem) in listOf(
            "き" to "ky", "ぎ" to "gy", "し" to "sh", "じ" to "j", "ち" to "ch", "に" to "ny",
            "ひ" to "hy", "び" to "by", "ぴ" to "py", "み" to "my", "り" to "ry"
        )) {
            put("${kana}ゃ", "${stem}a")
            put("${kana}ゅ", "${stem}u")
            put("${kana}ょ", "${stem}o")
        }
        // Sounds mostly written in katakana for borrowed words
        put("ふぁ", "fa"); put("ふぃ", "fi"); put("ふぇ", "fe"); put("ふぉ", "fo")
        put("てぃ", "ti"); put("でぃ", "di"); put("しぇ", "she"); put("じぇ", "je"); put("ちぇ", "che")
        put("うぃ", "wi"); put("うぇ", "we"); put("うぉ", "wo")
    }

    /** The line in Latin letters, or unchanged when it cannot be fully converted. */
    fun romanize(line: String): String = try {
        val converted = kana(hangul(line))
        if (converted.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN }) line
        else converted
    } catch (_: Exception) {
        line
    }

    private fun hangul(text: String): String {
        if (text.none { it in HANGUL }) return text
        val out = StringBuilder()
        var carried: String? = null
        for ((i, c) in text.withIndex()) {
            if (c !in HANGUL) {
                out.append(c)
                continue
            }
            val code = c.code - HANGUL.first.code
            val initial = code / 588
            val vowel = (code % 588) / 28
            val final = code % 28
            out.append(carried ?: INITIALS[initial]).append(VOWELS[vowel])
            carried = null

            val next = text.getOrNull(i + 1)
            val vowelFollows = next != null && next in HANGUL &&
                (next.code - HANGUL.first.code) / 588 == SILENT_INITIAL
            if (final != 0 && final != NG_FINAL && vowelFollows) carried = CARRIED[final]
            else out.append(FINALS[final])
        }
        return out.toString()
    }

    private fun kana(text: String): String {
        // Katakana sits a fixed distance above hiragana
        val hira = String(CharArray(text.length) { i ->
            val c = text[i]
            if (c in 'ァ'..'ヶ') c - 0x60 else c
        })
        val out = StringBuilder()
        var i = 0
        var doubleNext = false
        while (i < hira.length) {
            val pair = if (i + 1 < hira.length) KANA[hira.substring(i, i + 2)] else null
            val latin = pair ?: KANA[hira[i].toString()]
            when {
                hira[i] == 'っ' -> doubleNext = true
                hira[i] == 'ー' && out.isNotEmpty() && out.last() in "aiueo" -> out.append(out.last())
                latin != null -> {
                    if (doubleNext) out.append(if (latin.startsWith("ch")) 't' else latin.first())
                    doubleNext = false
                    out.append(latin)
                    if (pair != null) i++
                }
                else -> {
                    doubleNext = false
                    out.append(text[i])
                }
            }
            i++
        }
        return out.toString()
    }
}
