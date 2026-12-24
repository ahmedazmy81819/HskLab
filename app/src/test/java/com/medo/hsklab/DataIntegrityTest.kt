package com.medo.hsklab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataIntegrityTest {

    private val decks = linkedMapOf(
        "HSK1" to Hsk1Data.words,
        "HSK2" to Hsk2Data.words,
        "dictionary" to DictionaryData.words,
    )

    @Test
    fun deckSizesMatchCuratedCounts() {
        assertEquals(150, Hsk1Data.words.size)
        assertEquals(149, Hsk2Data.words.size)
        assertEquals(348, DictionaryData.words.size)
    }

    @Test
    fun everyEntryHasRequiredFields() {
        for ((deck, words) in decks) {
            for (word in words) {
                assertTrue("$deck ${word.hanzi} hanzi", word.hanzi.isNotBlank())
                assertTrue("$deck ${word.hanzi} ar", word.ar.isNotBlank())
                assertTrue("$deck ${word.hanzi} pinyin", word.pinyin.isNotBlank())
                assertTrue("$deck ${word.hanzi} en", word.en.isNotBlank())
                assertFalse("$deck ${word.hanzi} has whitespace", word.hanzi.any { it.isWhitespace() })
                assertFalse("$deck ${word.hanzi} has latin", word.hanzi.any { it in 'a'..'z' || it in 'A'..'Z' })
            }
        }
    }

    @Test
    fun noDuplicateHanziInsideADeck() {
        for ((deck, words) in decks) {
            val duplicates = words.groupBy { it.hanzi }.filterValues { it.size > 1 }.keys
            assertTrue("$deck has duplicates: $duplicates", duplicates.isEmpty())
        }
    }

    @Test
    fun decksAreDisjoint() {
        val all = decks.values.flatten().map { it.hanzi }
        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun dictionaryHasNoLongOrGluedFragments() {
        for (word in DictionaryData.words) {
            assertTrue("${word.hanzi} is longer than 4 hanzi", word.hanzi.length <= 4)
            assertTrue("${word.hanzi} is not pure hanzi", word.hanzi.all { it in '\u4e00'..'\u9fff' })
            val blob = word.ar + " " + word.en
            for (marker in listOf("OCR", "ملزوقة", "...", "…")) {
                assertFalse("${word.hanzi} contains $marker", blob.contains(marker))
            }
        }
    }

    @Test
    fun knownTyposAreFixed() {
        assertEquals("zěnme", Hsk1Data.words.single { it.hanzi == "怎么" }.pinyin)

        assertTrue(Hsk2Data.words.any { it.hanzi == "因为……所以……" })
        assertFalse(Hsk2Data.words.any { it.hanzi.contains("so以") })

        val dui = Hsk2Data.words.filter { it.hanzi == "对" }
        assertEquals(1, dui.size)
        assertTrue(dui.single().sound.isNotBlank())
    }

    @Test
    fun everyWordCanBeFoundByHanziAndExactPinyin() {
        for ((deck, words) in decks) {
            for (word in words) {
                assertTrue(
                    "$deck ${word.hanzi} not found by hanzi",
                    SearchIndex.search(word.hanzi).any { it.word == word },
                )
                assertTrue(
                    "$deck ${word.hanzi} not found by pinyin ${word.pinyin}",
                    SearchIndex.search(word.pinyin).any { it.word == word },
                )
            }
        }
    }
}
