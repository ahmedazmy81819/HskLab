package com.medo.hsklab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchIndexTest {

    @Test
    fun pinyinNormalizationStripsTonesAndMapsUmlaut() {
        assertEquals("nihao", SearchIndex.normalizePinyin("Nǐ hǎo"))
        assertEquals("lu", SearchIndex.normalizePinyin("lǜ"))
        assertEquals("nu", SearchIndex.normalizePinyin("nv"))
        assertEquals("zenmeyang", SearchIndex.normalizePinyin("zěnmeyàng"))
    }

    @Test
    fun arabicNormalizationDropsTashkeelAndUnifiesLetters() {
        assertEquals("شكرا", SearchIndex.normalizeArabic("شكراً"))
        assertEquals("انا", SearchIndex.normalizeArabic("أنا"))
        assertEquals("مدرسه", SearchIndex.normalizeArabic("مدرسة"))
        assertEquals("ايمان", SearchIndex.normalizeArabic("إيمان"))
    }

    @Test
    fun emptyOrBlankQueryReturnsNothing() {
        assertTrue(SearchIndex.search("").isEmpty())
        assertTrue(SearchIndex.search("   ").isEmpty())
    }

    @Test
    fun exactHanziRanksFirst() {
        assertEquals("怎么", SearchIndex.search("怎么").first().word.hanzi)
        assertEquals("我", SearchIndex.search("我").first().word.hanzi)
    }

    @Test
    fun toneMarkedPinyinFindsWordWithoutTones() {
        assertEquals("怎么", SearchIndex.search("zenme").first().word.hanzi)
        assertTrue(SearchIndex.search("wǒ").any { it.word.hanzi == "我" })
    }

    @Test
    fun arabicMeaningSearch() {
        assertTrue(SearchIndex.search("شكرا").any { it.word.hanzi == "谢谢" })
        assertTrue(SearchIndex.search("ازيك").any { it.word.hanzi == "你好" })
    }

    @Test
    fun englishSearchIsCaseInsensitive() {
        assertTrue(SearchIndex.search("HELLO").any { it.word.hanzi == "你好" || it.word.hanzi == "喂" })
    }

    @Test
    fun searchCoversAllThreeDecks() {
        val levels = SearchIndex.search("shì").map { it.level }.toSet()
        assertTrue(levels.isNotEmpty())
        val dictHits = SearchIndex.search("安娜")
        assertTrue(dictHits.any { it.level == Levels.DICTIONARY && it.levelTitle == "القاموس" })
        val hsk1Hits = SearchIndex.search("谢谢")
        assertTrue(hsk1Hits.any { it.level == Levels.HSK1 && it.levelTitle == "HSK 1" })
    }
}
