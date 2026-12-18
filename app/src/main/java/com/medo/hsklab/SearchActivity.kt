package com.medo.hsklab

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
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

/** One search box over every deck: hanzi, pinyin (tones optional), Arabic or English. */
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
        val hits = SearchIndex.search(this, query)
        emptyState.isVisible = hits.isEmpty()
        emptyText.text = getString(R.string.search_no_results)

        val inflater = LayoutInflater.from(this)
        hits.take(MAX_RESULTS).forEachIndexed { i, hit ->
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
                setTextColor(
                    ContextCompat.getColor(
                        this@SearchActivity,
                        when (hit.level) {
                            Levels.HSK1 -> R.color.blue_text
                            Levels.HSK2 -> R.color.amber_text
                            else -> R.color.text_secondary
                        }
                    )
                )
            }
            results.addView(card)

            if (animationsEnabled()) {
                card.alpha = 0f
                card.translationY = dp(8).toFloat()
                card.animate().alpha(1f).translationY(0f)
                    .setStartDelay(12L * i)
                    .setDuration(180).start()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        overridePendingTransition(R.anim.stay, R.anim.study_exit)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
