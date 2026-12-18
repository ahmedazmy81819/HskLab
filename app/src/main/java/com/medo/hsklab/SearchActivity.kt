package com.medo.hsklab

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText

/**
 * One search box over every deck: hanzi, pinyin (tones optional), Arabic or English.
 * Results are grouped by level; tap a level to see its words.
 */
class SearchActivity : AppCompatActivity() {

    companion object {
        private const val MAX_RESULTS = 120
    }

    private lateinit var results: LinearLayout
    private lateinit var emptyState: View
    private lateinit var emptyText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        setContentView(R.layout.activity_search)
        applyInsets()

        results = findViewById(R.id.resultList)
        emptyState = findViewById(R.id.emptyState)
        emptyText = findViewById(R.id.emptyText)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val input = findViewById<TextInputEditText>(R.id.searchInput)
        input.doAfterTextChanged { text -> runSearch(text?.toString().orEmpty()) }
        input.requestFocus()
        @Suppress("DEPRECATION")
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
    }

    private fun applyInsets() {
        val header = findViewById<View>(R.id.searchHeader)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            header.updatePadding(top = bars.top + dp(8))
            results.updatePadding(bottom = bars.bottom + dp(20))
            insets
        }
    }

    private fun runSearch(query: String) {
        results.removeAllViews()
        if (query.isBlank()) {
            emptyState.isVisible = false
            return
        }
        val hits = SearchIndex.search(this, query).take(MAX_RESULTS)
        emptyState.isVisible = hits.isEmpty()
        emptyText.text = getString(R.string.search_no_results)

        val byLevel = linkedMapOf<Int, MutableList<SearchHit>>()
        hits.forEach { byLevel.getOrPut(it.level) { mutableListOf() }.add(it) }

        val inflater = LayoutInflater.from(this)
        byLevel.forEach { (level, group) ->
            val wordsBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            group.forEach { hit -> wordsBox.addView(resultCard(inflater, hit)) }

            val header = inflater.inflate(R.layout.item_search_group, results, false)
            header.findViewById<TextView>(R.id.groupTitle).apply {
                text = group.first().levelTitle
                setTextColor(ContextCompat.getColor(this@SearchActivity, levelColor(level)))
            }
            header.findViewById<TextView>(R.id.groupPreview).text =
                group.take(8).joinToString("، ") { it.word.hanzi }
            header.findViewById<TextView>(R.id.groupCount).text =
                getString(R.string.search_count, group.size)
            val chevron = header.findViewById<TextView>(R.id.groupChevron)
            header.setOnClickListener { toggleGroup(wordsBox, chevron) }

            results.addView(header)
            results.addView(wordsBox)
        }
    }

    private fun toggleGroup(box: View, chevron: View) {
        val open = box.visibility == View.VISIBLE
        if (animationsEnabled()) {
            chevron.animate().rotation(if (open) 0f else -90f).setDuration(160).start()
            if (open) {
                box.animate().alpha(0f).setDuration(120).withEndAction {
                    box.visibility = View.GONE
                    box.alpha = 1f
                }.start()
            } else {
                box.alpha = 0f
                box.visibility = View.VISIBLE
                box.animate().alpha(1f).setDuration(180).start()
            }
        } else {
            box.visibility = if (open) View.GONE else View.VISIBLE
            chevron.rotation = if (open) 0f else -90f
        }
    }

    private fun resultCard(inflater: LayoutInflater, hit: SearchHit): View {
        val card = inflater.inflate(R.layout.item_search_result, results, false) as MaterialCardView
        card.findViewById<TextView>(R.id.resultHanzi).text = hit.word.hanzi
        card.findViewById<TextView>(R.id.resultPinyin).text = hit.word.pinyin
        card.findViewById<TextView>(R.id.resultSound).apply {
            text = hit.word.sound
            isVisible = hit.word.sound.isNotBlank()
        }
        card.findViewById<TextView>(R.id.resultArabic).text = hit.word.ar
        card.findViewById<TextView>(R.id.resultEnglish).apply {
            text = hit.word.en
            isVisible = hit.word.en.isNotBlank()
        }
        card.findViewById<TextView>(R.id.resultLevel).apply {
            text = hit.levelTitle
            setTextColor(ContextCompat.getColor(this@SearchActivity, levelColor(hit.level)))
        }
        return card
    }

    private fun levelColor(level: Int): Int = when (level) {
        Levels.HSK1 -> R.color.blue_text
        Levels.HSK2 -> R.color.amber_text
        else -> R.color.text_secondary
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        overridePendingTransition(R.anim.stay, R.anim.study_exit)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
