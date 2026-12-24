package com.medo.hsklab

import com.medo.hsklab.ui.Screen
import com.medo.hsklab.ui.decodeScreen
import com.medo.hsklab.ui.encodeScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenEncodingTest {

    @Test
    fun screensRoundTripThroughSavedStackEncoding() {
        val screens = listOf(
            Screen.Home,
            Screen.Search,
            Screen.Grammar,
            Screen.Study(Levels.HSK1),
            Screen.Study(Levels.HSK2),
            Screen.Study(Levels.DICTIONARY),
            Screen.GrammarDetail("hsk1", 0),
            Screen.GrammarDetail("appendix", 12),
        )
        for (screen in screens) {
            assertEquals(screen, decodeScreen(encodeScreen(screen)))
        }
    }

    @Test
    fun malformedValuesDecodeToNull() {
        val bad = listOf(
            "",
            "bogus",
            "study:",
            "study:x",
            "grammar-detail:",
            "grammar-detail:hsk1",
            "grammar-detail:hsk1:abc",
            "grammar-detail::2",
            "grammar-detail:hsk1:2:extra",
        )
        for (raw in bad) {
            assertNull("expected null for '$raw'", decodeScreen(raw))
        }
    }
}
