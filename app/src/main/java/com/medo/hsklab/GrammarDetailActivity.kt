package com.medo.hsklab

import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

/**
 * Renders one grammar section natively and walks through the whole grammar
 * document (intro -> HSK 1 -> HSK 2 -> appendices) with prev/next.
 */
class GrammarDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LEVEL = "level"
        const val EXTRA_SECTION = "section"
    }

    private lateinit var sequence: List<GrammarSection>
    private var position = 0

    private lateinit var content: LinearLayout
    private lateinit var detailLevel: TextView
    private lateinit var detailTitle: TextView
    private lateinit var positionText: TextView
    private lateinit var btnPrev: MaterialButton
    private lateinit var btnNext: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        setContentView(R.layout.activity_grammar_detail)
        applyInsets()

        content = findViewById(R.id.content)
        detailLevel = findViewById(R.id.detailLevel)
        detailTitle = findViewById(R.id.detailTitle)
        positionText = findViewById(R.id.positionText)
        btnPrev = findViewById(R.id.btnPrev)
        btnNext = findViewById(R.id.btnNext)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        btnPrev.setOnClickListener { goTo(position - 1) }
        btnNext.setOnClickListener { goTo(position + 1) }

        val levels = GrammarData.load(this)
        sequence = levels.flatMap { it.sections }
        val levelId = intent.getStringExtra(EXTRA_LEVEL) ?: "hsk1"
        val sectionIndex = intent.getIntExtra(EXTRA_SECTION, 0)
        position = sequence.indexOfFirst { it.levelId == levelId && it.index == sectionIndex }
            .coerceAtLeast(0)

        render(animate = true)
    }

    private fun applyInsets() {
        val header = findViewById<View>(R.id.detailHeader)
        val bar = findViewById<View>(R.id.navigationBar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            header.updatePadding(top = bars.top + dp(8))
            bar.updatePadding(bottom = bars.bottom + dp(10))
            insets
        }
    }

    private fun goTo(newPosition: Int) {
        if (newPosition !in sequence.indices || newPosition == position) return
        position = newPosition
        render(animate = true)
    }

    private fun render(animate: Boolean) {
        val section = sequence[position]

        detailLevel.text = section.levelTitle
        detailTitle.text = section.title.mdInline()
        positionText.text = getString(R.string.grammar_position, position + 1, sequence.size)

        val hasPrev = position > 0
        val hasNext = position < sequence.size - 1
        btnPrev.isEnabled = hasPrev
        btnNext.isEnabled = hasNext
        btnPrev.alpha = if (hasPrev) 1f else 0.35f
        btnNext.alpha = if (hasNext) 1f else 0.35f

        renderBlocks(section)

        if (animate && animationsEnabled()) {
            content.alpha = 0f
            content.translationY = dp(10).toFloat()
            content.animate().alpha(1f).translationY(0f).setDuration(220).start()
            findViewById<ScrollView>(R.id.detailScroll).scrollTo(0, 0)
        }
    }

    private fun renderBlocks(section: GrammarSection) {
        content.removeAllViews()
        section.blocks.forEach { block ->
            when (block) {
                is GrammarBlock.Heading -> content.addView(
                    text(
                        block.text.mdInline(),
                        size = if (block.size == 3) 18f else 16f,
                        colorRes = if (block.size == 3) R.color.accent else R.color.text_primary,
                        bold = true,
                        marginTop = if (block.size == 3) 22 else 14
                    )
                )
                is GrammarBlock.Paragraph -> content.addView(
                    text(stylize(block.text), size = 14f, spacing = 1.35f, marginTop = 8)
                )
                is GrammarBlock.Bullet -> {
                    val bullet = SpannableStringBuilder("•  ")
                    if (block.text.contains('＿')) {
                        bullet.setSpan(
                            ForegroundColorSpan(color(R.color.accent)), 0, 1,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                    content.addView(
                        text(bullet.append(stylize(block.text)), size = 14f, spacing = 1.3f, marginTop = 6)
                    )
                }
                is GrammarBlock.Example -> content.addView(exampleView(block))
                is GrammarBlock.Formula -> content.addView(formulaView(block.text))
                is GrammarBlock.Quote -> content.addView(quoteView(block.text))
                is GrammarBlock.Table -> content.addView(tableView(block.rows))
                GrammarBlock.Divider -> content.addView(divider())
            }
        }
    }

    // ---------- block views ----------

    private fun text(
        value: CharSequence,
        size: Float,
        colorRes: Int = R.color.text_primary,
        bold: Boolean = false,
        spacing: Float = 1.25f,
        marginTop: Int = 4
    ): TextView = TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setTextColor(color(colorRes))
        setLineSpacing(0f, spacing)
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        if (bold) setTypeface(typeface, Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(marginTop) }
    }

    /** Inline markdown + study aids: exercise blanks glow in the accent colour. */
    private fun stylize(value: String): CharSequence {
        val sb = SpannableStringBuilder(value.mdInline())
        for (m in Regex("＿{2,}").findAll(sb)) {
            val end = m.range.last + 1
            sb.setSpan(ForegroundColorSpan(color(R.color.accent)), m.range.first, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.BOLD), m.range.first, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return sb
    }

    private fun exampleView(ex: GrammarBlock.Example): View {
        val card = MaterialCardView(this).apply {
            radius = dp(14).toFloat()
            setCardBackgroundColor(color(R.color.surface_high))
            strokeWidth = 0
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        // Chinese in warm amber, pinyin in blue, Arabic translation in neutral - three jobs, three colours
        box.addView(text(ex.zh, size = 17f, colorRes = R.color.amber_text, bold = true, marginTop = 0))
        if (ex.pinyin.isNotBlank()) {
            box.addView(text(ex.pinyin, size = 13f, colorRes = R.color.blue_text, marginTop = 2).apply {
                setTypeface(typeface, Typeface.ITALIC)
            })
        }
        if (ex.ar.isNotBlank()) {
            box.addView(text(ex.ar, size = 13f, colorRes = R.color.text_secondary, marginTop = 2))
        }
        card.addView(box)
        return card
    }

    private fun formulaView(value: String): View {
        val tv = text(value, size = 13f, colorRes = R.color.blue_text, marginTop = 10)
        tv.typeface = Typeface.MONOSPACE
        tv.setBackgroundResource(R.drawable.bg_formula)
        tv.setPadding(dp(14), dp(12), dp(14), dp(12))
        return tv
    }

    private fun quoteView(value: String): View {
        val tv = text(value.mdInline(), size = 13f, colorRes = R.color.text_secondary, spacing = 1.3f)
        tv.setBackgroundResource(R.drawable.bg_quote)
        tv.setPadding(dp(16), dp(12), dp(16), dp(12))
        tv.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) }
        return tv
    }

    private fun tableView(rows: List<List<String>>): View {
        val cols = rows.maxOfOrNull { it.size } ?: 0
        if (cols == 0) return divider()

        // Excel-like column widths: proportional to the longest cell in each column.
        val weights = IntArray(cols) { c ->
            rows.maxOf { row -> (row.getOrNull(c) ?: "").length }.coerceIn(5, 34)
        }
        // Weighted LinearLayout children are measured with width 0 in the first pass,
        // which collapses their height - so compute the pixel widths ourselves.
        val available = resources.displayMetrics.widthPixels - dp(20) * 2 - dp(1) * (cols - 1)
        val widths = IntArray(cols) { c ->
            (available.toLong() * weights[c] / weights.sum()).toInt()
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_table)
            clipToOutline = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }

        rows.forEachIndexed { i, row ->
            val header = i == 0
            container.addView(tableRow(row, widths, header, i))
            if (i < rows.size - 1) {
                container.addView(View(this).apply {
                    setBackgroundColor(color(R.color.border))
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
                })
            }
        }
        return container
    }

    /** One grid row: fixed-width cells, the column line is painted by the cell background. */
    private fun tableRow(
        cells: List<String>,
        widths: IntArray,
        header: Boolean,
        rowIndex: Int
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(
                color(
                    when {
                        header -> R.color.blue_soft
                        rowIndex % 2 == 0 -> R.color.surface_high
                        else -> R.color.surface
                    }
                )
            )
        }
        for (c in widths.indices) {
            val value = cells.getOrNull(c) ?: ""
            row.addView(TextView(this).apply {
                text = value.mdInline()
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setTextColor(
                    color(
                        when {
                            header -> R.color.accent
                            c == 0 -> R.color.text_primary
                            else -> R.color.text_secondary
                        }
                    )
                )
                setLineSpacing(0f, 1.25f)
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                if (header || c == 0) setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(10), dp(9), dp(10), dp(9))
                if (c > 0) setBackgroundResource(R.drawable.bg_table_cell)
                layoutParams = LinearLayout.LayoutParams(
                    widths[c], ViewGroup.LayoutParams.WRAP_CONTENT
                )
            })
        }
        return row
    }

    private fun divider(): View = View(this).apply {
        setBackgroundColor(color(R.color.border))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ).apply { topMargin = dp(16); bottomMargin = dp(4) }
    }

    private fun color(res: Int): Int = ContextCompat.getColor(this, res)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
