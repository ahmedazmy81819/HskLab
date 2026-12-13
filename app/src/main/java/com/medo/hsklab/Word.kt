package com.medo.hsklab

/** A single vocabulary entry shown on a flashcard. */
data class Word(
    val hanzi: String,
    val ar: String,
    val pinyin: String,
    val sound: String,
    val en: String
)
