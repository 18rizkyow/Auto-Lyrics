package com.autolyrics.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RomajiMatcherTest {

    private val japanese = "[00:01.00]青い空\n[00:05.50]白い雲\n[00:09.00]hello"
    private val romaji = "[00:01.100]aoi sora\n[00:05.500]shiroi kumo"

    @Test fun pairsLinesByTime() {
        val pairs = RomajiMatcher.pair(japanese, romaji)
        assertEquals(listOf("aoi sora", "shiroi kumo"), pairs.values.toList())
    }

    @Test fun alignsToAnotherSourceByText() {
        val pairs = RomajiMatcher.pair(japanese, romaji)
        val aligned = RomajiMatcher.align(listOf("白い雲！", "知らない", "青い　空"), pairs)
        assertEquals(listOf("shiroi kumo", null, "aoi sora"), aligned)
    }

    @Test fun nothingMatchedIsNull() {
        assertNull(RomajiMatcher.align(listOf("別の歌"), RomajiMatcher.pair(japanese, romaji)))
    }

    @Test fun onlyJapaneseWithKanjiNeedsDictionary() {
        assertTrue(RomajiMatcher.needsDictionary(listOf("青いそら")))
        assertFalse(RomajiMatcher.needsDictionary(listOf("そら")))
        assertFalse(RomajiMatcher.needsDictionary(listOf("中文歌词")))
    }
}
