package com.medo.hsklab

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.card.MaterialCardView
import com.google.android.material.tabs.TabLayout
import android.widget.EditText
import android.widget.TextView

/** Grammar browser: level tabs, search, and a list of sections. */
class GrammarActivity : AppCompatActivity() {

    private lateinit var levels: List<GrammarLevel>
    private lateinit var tabs: TabLayout
    private lateinit var search: EditText
    private lateinit var sectionList: LinearLayout
    private lateinit var emptyState: View
    private var tabIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        setContentView(R.layout.activity_grammar)
        applyInsets()

        levels = GrammarData.load(this)
        tabs = findViewById(R.id.tabs)
        search = findViewById(R.id.searchInput)
        sectionList = findViewById(R.id.sectionList)
        emptyState = findViewById(R.id.emptyState)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        levels.forEach { level ->
            tabs.addTab(tabs.newTab().setText(level.title))
        }
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                tabIndex = tab.position
                rebuild()
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        search.doAfterTextChanged { rebuild() }
        rebuild()
    }

    private fun applyInsets() {
        val header = findViewById<View>(R.id.grammarHeader)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            header.updatePadding(top = bars.top + dp(8))
            findViewById<View>(R.id.sectionList).updatePadding(bottom = bars.bottom + dp(20))
            insets
        }
    }

    private fun rebuild() {
        val query = search.text.toString().trim()
        val searching = query.isNotEmpty()
        val items = mutableListOf<Pair<GrammarSection, String>>()
        if (searching) {
            levels.forEach { level ->
                level.sections.forEach { section ->
                    if (section.matches(query)) items += section to level.title
                }
            }
        } else {
            levels.getOrNull(tabIndex)?.let { level ->
                level.sections.forEach { items += it to level.title }
            }
        }

        sectionList.removeAllViews()
        emptyState.isVisible = items.isEmpty()

        val inflater = LayoutInflater.from(this)
        items.forEachIndexed { i, (section, levelTitle) ->
            val card = inflater.inflate(R.layout.item_grammar_section, sectionList, false) as MaterialCardView
            card.findViewById<TextView>(R.id.sectionTitle).text = section.title.mdInline()
            val points = section.blocks.count { it is GrammarBlock.Heading && it.size == 3 }
            val meta = if (searching) {
                getString(R.string.grammar_meta_search, levelTitle, points)
            } else if (points > 0) {
                getString(R.string.grammar_points, points)
            } else {
                getString(R.string.grammar_reference)
            }
            card.findViewById<TextView>(R.id.sectionMeta).text = meta
            card.setOnClickListener { open(section) }
            sectionList.addView(card)

            if (animationsEnabled()) {
                card.alpha = 0f
                card.translationY = dp(10).toFloat()
                card.animate().alpha(1f).translationY(0f).setStartDelay(18L * i)
                    .setDuration(220).setInterpolator(DecelerateInterpolator()).start()
            }
        }
    }

    private fun GrammarSection.matches(query: String): Boolean {
        if (title.contains(query, ignoreCase = true)) return true
        return blocks.any { it.text.contains(query, ignoreCase = true) }
    }

    private fun open(section: GrammarSection) {
        startActivity(
            Intent(this, GrammarDetailActivity::class.java)
                .putExtra(GrammarDetailActivity.EXTRA_LEVEL, section.levelId)
                .putExtra(GrammarDetailActivity.EXTRA_SECTION, section.index)
        )
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.study_enter, R.anim.stay)
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        overridePendingTransition(R.anim.stay, R.anim.study_exit)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
