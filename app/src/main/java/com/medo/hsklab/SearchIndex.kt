package com.medo.hsklab

import android.content.Context
import java.util.Locale

data class SearchHit(val word: Word, val level: Int, val levelTitle: String)

/**
 * Searches every deck at once by hanzi, pinyin (tone marks optional), Arabic
 * meaning, Arabic pronunciation or English.
 */
object SearchIndex {

    private val TASHKEEL = Regex("[\u064B-\u065F\u0670]")

    private val TONES = mapOf(
        'ā' to 'a', 'á' to 'a', 'ǎ' to 'a', 'à' to 'a',
        'ē' to 'e', 'é' to 'e', 'ě' to 'e', 'è' to 'e',
        'ī' to 'i', 'í' to 'i', 'ǐ' to 'i', 'ì' to 'i',
        'ō' to 'o', 'ó' to 'o', 'ǒ' to 'o', 'ò' to 'o',
        'ū' to 'u', 'ú' to 'u', 'ǔ' to 'u', 'ù' to 'u',
        'ǖ' to 'u', 'ǘ' to 'u', 'ǚ' to 'u', 'ǜ' to 'u', 'ü' to 'u'
    )

    fun normalizePinyin(value: String): String = buildString {
        for (ch in value.lowercase()) {
            when {
                TONES.containsKey(ch) -> append(TONES[ch])
                ch == 'v' -> append('u')
                ch in 'a'..'z' -> append(ch)
            }
        }
    }

    fun normalizeArabic(value: String): String = TASHKEEL.replace(value, "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه')

    fun search(context: Context, rawQuery: String): List<SearchHit> {
        val query = rawQuery.trim()
        if (query.isEmpty()) return emptyList()
        val qPinyin = normalizePinyin(query)
        val qArabic = normalizeArabic(query)
        val qLower = query.lowercase(Locale.ROOT)

        val scored = mutableListOf<Pair<Int, SearchHit>>()
        for (level in listOf(Levels.HSK1, Levels.HSK2, Levels.DICTIONARY)) {
            Levels.words(level).forEach { word ->
                val pinyin = normalizePinyin(word.pinyin)
                val score = when {
                    word.hanzi.contains(query) -> 0
                    qPinyin.isNotEmpty() && pinyin == qPinyin -> 1
                    qPinyin.isNotEmpty() && pinyin.startsWith(qPinyin) -> 2
                    qPinyin.isNotEmpty() && pinyin.contains(qPinyin) -> 3
                    normalizeArabic(word.ar).contains(qArabic) && qArabic.isNotEmpty() -> 4
                    normalizeArabic(word.sound).contains(qArabic) && qArabic.isNotEmpty() -> 5
                    word.en.lowercase(Locale.ROOT).contains(qLower) -> 6
                    else -> -1
                }
                if (score >= 0) scored += score to SearchHit(word, level, Levels.title(level))
            }
        }
        return scored.sortedWith(compareBy({ it.first }, { it.second.word.hanzi })).map { it.second }
    }
}
