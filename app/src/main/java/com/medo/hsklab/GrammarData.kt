package com.medo.hsklab

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class GrammarLevel(val id: String, val title: String, val sections: List<GrammarSection>)

data class GrammarSection(
    val levelId: String,
    val levelTitle: String,
    val index: Int,
    val title: String,
    val blocks: List<GrammarBlock>
)

/** One rendered piece of a grammar section. */
sealed interface GrammarBlock {
    val text: String

    data class Heading(val size: Int, override val text: String) : GrammarBlock
    data class Paragraph(override val text: String) : GrammarBlock
    data class Bullet(override val text: String) : GrammarBlock
    data class Formula(override val text: String) : GrammarBlock
    data class Quote(override val text: String) : GrammarBlock

    data class Example(val zh: String, val pinyin: String, val ar: String) : GrammarBlock {
        override val text get() = "$zh $pinyin $ar"
    }

    data class Table(val rows: List<List<String>>) : GrammarBlock {
        override val text get() = rows.joinToString(" ") { it.joinToString(" ") }
    }

    data object Divider : GrammarBlock {
        override val text get() = ""
    }
}

/** Loads the grammar content from assets/grammar.json. */
object GrammarData {
    private var cache: List<GrammarLevel>? = null

    fun levelTitle(id: String): String = when (id) {
        "hsk1" -> "HSK 1"
        "hsk2" -> "HSK 2"
        "appendix" -> "الملاحق"
        else -> "البداية"
    }

    fun load(context: Context): List<GrammarLevel> {
        cache?.let { return it }
        val raw = context.assets.open("grammar.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).getJSONArray("levels")
        val levels = mutableListOf<GrammarLevel>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getString("id")
            val title = levelTitle(id)
            val sarr = o.getJSONArray("sections")
            val sections = mutableListOf<GrammarSection>()
            for (j in 0 until sarr.length()) {
                val s = sarr.getJSONObject(j)
                sections += GrammarSection(
                    levelId = id,
                    levelTitle = title,
                    index = j,
                    title = s.getString("title"),
                    blocks = parseBlocks(s.getJSONArray("blocks"))
                )
            }
            levels += GrammarLevel(id, title, sections)
        }
        cache = levels
        return levels
    }

    private fun parseBlocks(arr: JSONArray): List<GrammarBlock> {
        val out = mutableListOf<GrammarBlock>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += when (o.getString("t")) {
                "h3" -> GrammarBlock.Heading(3, o.getString("x"))
                "h4" -> GrammarBlock.Heading(4, o.getString("x"))
                "p" -> GrammarBlock.Paragraph(o.getString("x"))
                "li" -> GrammarBlock.Bullet(o.getString("x"))
                "ex" -> GrammarBlock.Example(o.getString("zh"), o.getString("py"), o.optString("ar"))
                "formula" -> GrammarBlock.Formula(o.getString("x"))
                "quote" -> GrammarBlock.Quote(o.getString("x"))
                "table" -> {
                    val rarr = o.getJSONArray("rows")
                    val rows = (0 until rarr.length()).map { r ->
                        val row = rarr.getJSONArray(r)
                        (0 until row.length()).map { c -> row.getString(c) }
                    }
                    GrammarBlock.Table(rows)
                }
                else -> GrammarBlock.Divider
            }
        }
        return out
    }
}
