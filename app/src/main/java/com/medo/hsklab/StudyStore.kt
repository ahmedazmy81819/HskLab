package com.medo.hsklab

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Saved progress for one HSK level:
 * - [evaluations]: word id -> true (correct) / false (wrong)
 * - [wrongIds]: the ordered "wrong answers" batch
 * - [questions]: the current question order (ids), so shuffles and filters survive restarts
 * - [index]: position inside [questions]
 */
class StudyStore(context: Context, level: Int) {
    private val prefs = context.getSharedPreferences("hsk_progress", Context.MODE_PRIVATE)
    private val key = Levels.prefsKey(level)
    private val wordCount = Levels.words(level).size

    val evaluations = HashMap<Int, Boolean>()
    val wrongIds = mutableListOf<Int>()
    val questions = mutableListOf<Int>()
    var index = 0
    var wrongOnly = false

    init {
        load()
    }

    private fun load() {
        prefs.getString("$key.evals", null)?.let { raw ->
            val obj = JSONObject(raw)
            for (k in obj.keys()) {
                val id = k.toIntOrNull() ?: continue
                if (id in 0 until wordCount) evaluations[id] = obj.getBoolean(k)
            }
        }
        prefs.getString("$key.wrong", null)?.let { raw ->
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val id = arr.optInt(i, -1)
                if (id in 0 until wordCount && !wrongIds.contains(id)) wrongIds.add(id)
            }
        }
        prefs.getString("$key.questions", null)?.let { raw ->
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val id = arr.optInt(i, -1)
                if (id in 0 until wordCount && !questions.contains(id)) questions.add(id)
            }
        }
        index = prefs.getInt("$key.index", 0)
        wrongOnly = prefs.getBoolean("$key.mode", false)
        if (questions.isEmpty()) questions.addAll(0 until wordCount)
        index = index.coerceIn(0, questions.size - 1)
    }

    fun save() {
        val evals = JSONObject()
        evaluations.forEach { (id, value) -> evals.put(id.toString(), value) }
        prefs.edit()
            .putString("$key.evals", evals.toString())
            .putString("$key.wrong", JSONArray(wrongIds).toString())
            .putString("$key.questions", JSONArray(questions).toString())
            .putInt("$key.index", index)
            .putBoolean("$key.mode", wrongOnly)
            .apply()
    }

    fun reset() {
        evaluations.clear()
        wrongIds.clear()
        questions.clear()
        questions.addAll(0 until wordCount)
        index = 0
        wrongOnly = false
        save()
    }
}
