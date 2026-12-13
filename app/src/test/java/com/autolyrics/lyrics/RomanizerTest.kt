package com.autolyrics.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class RomanizerTest {
    private fun check(input: String, expected: String) = assertEquals(expected, Romanizer.romanize(input))

    @Test fun koreanWithFinalConsonants() = check("한글 사랑", "hangeul sarang")

    @Test fun koreanCarriesFinalIntoVowel() = check("한국어", "hangugeo")

    @Test fun mixedKoreanAndEnglish() = check("my 마음 OK", "my maeum OK")

    @Test fun hiraganaSmallTsuAndN() = check("がっこう まっちゃ せんせい", "gakkou matcha sensei")

    @Test fun katakanaLongVowelAndCombos() = check("コーヒー ファン キャット", "koohii fan kyatto")

    @Test fun latinTextIsUnchanged() = check("Hello, world!", "Hello, world!")

    @Test fun lineWithKanjiIsLeftAlone() = check("私はがくせい", "私はがくせい")
}
