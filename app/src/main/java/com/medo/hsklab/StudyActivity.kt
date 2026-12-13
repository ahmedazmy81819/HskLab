package com.medo.hsklab

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.util.Collections

/**
 * Flashcard trainer for one HSK level. Mirrors the original web app behaviour:
 * reveal, evaluate, navigate, shuffle, wrong-only batch, reset - all persisted.
 */
class StudyActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LEVEL = "extra_level"
    }

    private var level = Levels.HSK1
    private lateinit var words: List<Word>
    private lateinit var store: StudyStore

    private lateinit var progressText: TextView
    private lateinit var progressBar: LinearProgressIndicator
    private lateinit var chipCorrect: TextView
    private lateinit var chipWrong: TextView
    private lateinit var hanziText: TextView
    private lateinit var answerBox: View
    private lateinit var meaningAr: TextView
    private lateinit var pinyinText: TextView
    private lateinit var soundRow: View
    private lateinit var soundText: TextView
    private lateinit var englishRow: View
    private lateinit var englishText: TextView
    private lateinit var btnWrongBatch: MaterialButton
    private lateinit var btnCorrect: MaterialButton
    private lateinit var btnWrong: MaterialButton
    private lateinit var flashcard: MaterialCardView
    private lateinit var evalBadge: TextView

    private var evaluating = false
    private var lastCorrect = -1
    private var lastWrong = -1
    private var lastBatch = -1

    private val advanceRunnable = Runnable { advanceAfterFeedback() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        level = intent.getIntExtra(EXTRA_LEVEL, Levels.HSK1)
        words = Levels.words(level)
        store = StudyStore(this, level)

        setupEdgeToEdge()
        setContentView(R.layout.activity_study)
        applyInsets()
        bindViews()
        bindActions()

        findViewById<TextView>(R.id.levelTitle).text = Levels.title(level)
        render()
    }

    override fun onDestroy() {
        if (::flashcard.isInitialized) flashcard.removeCallbacks(advanceRunnable)
        super.onDestroy()
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.stay, R.anim.study_exit)
    }

    private fun applyInsets() {
        val header = findViewById<View>(R.id.studyHeader)
        val actionBar = findViewById<View>(R.id.actionBar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            header.updatePadding(top = bars.top + dp(8))
            actionBar.updatePadding(bottom = bars.bottom + dp(12))
            insets
        }
    }

    private fun bindViews() {
        progressText = findViewById(R.id.progressText)
        progressBar = findViewById(R.id.progressBar)
        chipCorrect = findViewById(R.id.chipCorrect)
        chipWrong = findViewById(R.id.chipWrong)
        hanziText = findViewById(R.id.hanziText)
        answerBox = findViewById(R.id.answerBox)
        meaningAr = findViewById(R.id.meaningAr)
        pinyinText = findViewById(R.id.pinyinText)
        soundRow = findViewById(R.id.soundRow)
        soundText = findViewById(R.id.soundText)
        englishRow = findViewById(R.id.englishRow)
        englishText = findViewById(R.id.englishText)
        btnWrongBatch = findViewById(R.id.btnWrongBatch)
        btnCorrect = findViewById(R.id.btnCorrect)
        btnWrong = findViewById(R.id.btnWrong)
        flashcard = findViewById(R.id.flashcard)
        evalBadge = findViewById(R.id.evalBadge)
    }

    private fun bindActions() {
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        flashcard.setOnClickListener { toggleReveal() }
        findViewById<View>(R.id.btnShuffle).setOnClickListener { shuffleQuestions() }
        findViewById<View>(R.id.btnWrongOnly).setOnClickListener { filterWrong() }
        btnWrongBatch.setOnClickListener { reloadWrong() }
        findViewById<View>(R.id.btnReset).setOnClickListener { confirmReset() }
        findViewById<View>(R.id.btnPrev).setOnClickListener { navigate(-1) }
        findViewById<View>(R.id.btnNext).setOnClickListener { navigate(1) }
        btnWrong.setOnClickListener { evaluate(false) }
        btnCorrect.setOnClickListener { evaluate(true) }
    }

    private fun render() {
        if (store.questions.isEmpty()) return
        val wordId = store.questions[store.index]
        val word = words[wordId]

        progressText.text = getString(R.string.progress_format, store.index + 1, store.questions.size)
        progressBar.max = store.questions.size
        progressBar.setProgressCompat(store.index + 1, true)

        hanziText.text = word.hanzi
        meaningAr.text = word.ar
        pinyinText.text = word.pinyin
        soundText.text = word.sound
        englishText.text = word.en
        soundRow.isVisible = word.sound.isNotBlank()
        englishRow.isVisible = word.en.isNotBlank()

        answerBox.visibility = View.GONE
        flashcard.strokeColor = color(R.color.border)
        showBadge(store.evaluations[wordId], animate = false)
        popIn(hanziText)

        updateScores()
        updateEvalButtons(wordId)
    }

    private fun updateScores() {
        val correct = store.evaluations.count { it.value }
        val wrong = store.evaluations.count { !it.value }
        chipCorrect.text = getString(R.string.score_correct, correct)
        chipWrong.text = getString(R.string.score_wrong, wrong)
        btnWrongBatch.text = getString(R.string.action_wrong_batch, store.wrongIds.size)

        if (lastCorrect in 0..Int.MAX_VALUE && correct != lastCorrect) bump(chipCorrect)
        if (lastWrong in 0..Int.MAX_VALUE && wrong != lastWrong) bump(chipWrong)
        if (lastBatch in 0..Int.MAX_VALUE && store.wrongIds.size != lastBatch) bump(btnWrongBatch)
        lastCorrect = correct
        lastWrong = wrong
        lastBatch = store.wrongIds.size
    }

    private fun updateEvalButtons(wordId: Int) {
        val evaluation = store.evaluations[wordId]
        setActive(btnCorrect, evaluation == true)
        setActive(btnWrong, evaluation == false)
    }

    private fun setActive(button: MaterialButton, active: Boolean) {
        button.strokeWidth = if (active) dp(3) else 0
        if (active) {
            button.strokeColor = ContextCompat.getColorStateList(this, R.color.white)
        }
        val target = if (active) 1.03f else 1f
        if (animationsEnabled()) {
            button.animate().scaleX(target).scaleY(target).setDuration(160)
                .setInterpolator(DecelerateInterpolator()).start()
        } else {
            button.scaleX = target
            button.scaleY = target
        }
    }

    private fun showBadge(evaluation: Boolean?, animate: Boolean) {
        evalBadge.animate().cancel()
        if (evaluation == null) {
            evalBadge.visibility = View.GONE
            return
        }
        evalBadge.setText(if (evaluation) R.string.mark_correct else R.string.mark_wrong)
        evalBadge.setTextColor(color(if (evaluation) R.color.success_text else R.color.danger_text))
        evalBadge.setBackgroundResource(
            if (evaluation) R.drawable.bg_chip_correct else R.drawable.bg_chip_wrong
        )
        evalBadge.visibility = View.VISIBLE
        if (animate && animationsEnabled()) {
            evalBadge.alpha = 0f
            evalBadge.scaleX = 0.6f
            evalBadge.scaleY = 0.6f
            evalBadge.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(240)
                .setInterpolator(OvershootInterpolator(1.6f)).start()
        } else {
            evalBadge.alpha = 1f
            evalBadge.scaleX = 1f
            evalBadge.scaleY = 1f
        }
    }

    private fun toggleReveal() {
        if (animationsEnabled()) {
            TransitionManager.beginDelayedTransition(flashcard, AutoTransition().setDuration(220))
        }
        answerBox.visibility = if (answerBox.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun evaluate(isCorrect: Boolean) {
        if (evaluating || store.questions.isEmpty()) return
        val wordId = store.questions[store.index]

        store.evaluations[wordId] = isCorrect
        if (isCorrect) {
            store.wrongIds.remove(wordId)
        } else if (!store.wrongIds.contains(wordId)) {
            store.wrongIds.add(wordId)
        }

        showBadge(isCorrect, animate = true)
        flashStroke(if (isCorrect) R.color.success else R.color.danger)
        pulse(flashcard)
        updateScores()
        updateEvalButtons(wordId)

        if (animationsEnabled()) {
            evaluating = true
            flashcard.postDelayed(advanceRunnable, 420)
        } else {
            advanceAfterFeedback()
        }
    }

    private fun advanceAfterFeedback() {
        if (isFinishing || isDestroyed) {
            evaluating = false
            return
        }
        if (store.index < store.questions.size - 1) {
            store.index++
            store.save()
            render()
        } else {
            store.save()
            toast(R.string.last_word)
            render()
        }
        evaluating = false
    }

    private fun cancelPendingAdvance() {
        if (::flashcard.isInitialized) flashcard.removeCallbacks(advanceRunnable)
        evaluating = false
    }

    private fun navigate(step: Int) {
        if (store.questions.isEmpty()) return
        cancelPendingAdvance()
        val size = store.questions.size
        store.index = ((store.index + step) % size + size) % size
        store.save()
        render()
    }

    private fun shuffleQuestions() {
        if (store.questions.size <= 1) return
        cancelPendingAdvance()
        Collections.shuffle(store.questions)
        store.index = 0
        store.save()
        render()
    }

    private fun filterWrong() {
        if (store.wrongIds.isEmpty()) {
            toast(R.string.no_wrong)
            return
        }
        cancelPendingAdvance()
        store.questions.clear()
        store.questions.addAll(store.wrongIds)
        store.index = 0
        store.wrongOnly = true
        store.save()
        render()
    }

    private fun reloadWrong() {
        if (store.wrongIds.isEmpty()) {
            toast(R.string.empty_batch)
            return
        }
        cancelPendingAdvance()
        store.questions.clear()
        store.questions.addAll(store.wrongIds)
        store.index = 0
        store.wrongOnly = true
        store.save()
        render()
    }

    private fun confirmReset() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reset_title)
            .setMessage(R.string.reset_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.confirm) { _, _ ->
                cancelPendingAdvance()
                store.reset()
                render()
            }
            .show()
    }

    private fun popIn(view: View) {
        if (!animationsEnabled()) return
        view.animate().cancel()
        view.alpha = 0f
        view.scaleX = 0.96f
        view.scaleY = 0.96f
        view.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200)
            .setInterpolator(DecelerateInterpolator()).start()
    }

    private fun pulse(view: View) {
        if (!animationsEnabled()) return
        view.animate().cancel()
        view.animate().scaleX(1.015f).scaleY(1.015f).setDuration(110)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
            }.start()
    }

    private fun bump(view: View) {
        if (!animationsEnabled()) return
        view.animate().cancel()
        view.animate().scaleX(1.12f).scaleY(1.12f).setDuration(110)
            .withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
            }.start()
    }

    private fun flashStroke(colorRes: Int) {
        val target = color(colorRes)
        if (!animationsEnabled()) {
            flashcard.strokeColor = target
            return
        }
        ValueAnimator.ofObject(ArgbEvaluator(), color(R.color.border), target).apply {
            duration = 220
            addUpdateListener { flashcard.strokeColor = it.animatedValue as Int }
            start()
        }
    }

    private fun toast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }

    private fun color(res: Int): Int = ContextCompat.getColor(this, res)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
