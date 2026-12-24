package com.medo.hsklab

/**
 * Each level owns its own word list and its own saved progress.
 * HSK 1, HSK 2 and the full dictionary are completely separate decks.
 */
object Levels {
    const val HSK1 = 1
    const val HSK2 = 2
    const val DICTIONARY = 3

    fun words(level: Int): List<Word> = when (level) {
        HSK2 -> Hsk2Data.words
        DICTIONARY -> DictionaryData.words
        else -> Hsk1Data.words
    }

    fun title(level: Int): String = when (level) {
        DICTIONARY -> "القاموس"
        else -> "HSK $level"
    }

    fun subtitle(level: Int): String = when (level) {
        HSK2 -> "المستوى الثاني · مفردات أوسع"
        DICTIONARY -> "كلمات وعبارات مختارة من الدروس"
        else -> "المستوى الأول · الأساسيات"
    }

    fun prefsKey(level: Int): String = when (level) {
        HSK2 -> "hsk2"
        DICTIONARY -> "dictionary_v2"
        else -> "hsk1"
    }
}
