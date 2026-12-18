package com.medo.hsklab

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.io.File
import java.util.concurrent.Executors

/** Start screen: pick HSK 1, HSK 2 or the full dictionary. Also checks for updates. */
class MainActivity : AppCompatActivity() {

    private val updateExecutor = Executors.newSingleThreadExecutor()
    private var lastUpdateCheck = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainRoot)) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        findViewById<MaterialCardView>(R.id.cardHsk1).setOnClickListener { open(Levels.HSK1) }
        findViewById<MaterialCardView>(R.id.cardHsk2).setOnClickListener { open(Levels.HSK2) }
        findViewById<MaterialCardView>(R.id.cardDictionary).setOnClickListener { open(Levels.DICTIONARY) }
        findViewById<MaterialCardView>(R.id.cardGrammar).setOnClickListener {
            startActivity(Intent(this, GrammarActivity::class.java))
            @Suppress("DEPRECATION")
            overridePendingTransition(R.anim.study_enter, R.anim.stay)
        }
        findViewById<MaterialCardView>(R.id.cardSearch).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
            @Suppress("DEPRECATION")
            overridePendingTransition(R.anim.study_enter, R.anim.stay)
        }

        playEntrance()
    }

    override fun onStart() {
        super.onStart()
        // Check whenever the app comes back to the front, but at most every 10 minutes
        // so a dismissed update dialog does not nag on every resume.
        val now = System.currentTimeMillis()
        if (now - lastUpdateCheck > 10 * 60_000L) {
            lastUpdateCheck = now
            checkForUpdates()
        }
    }

    override fun onDestroy() {
        updateExecutor.shutdown()
        super.onDestroy()
    }

    private fun checkForUpdates() {
        updateExecutor.execute {
            val update = UpdateChecker.fetch() ?: return@execute
            if (update.versionCode <= UpdateChecker.installedVersionCode(this)) return@execute
            runOnUiThread { showUpdateDialog(update) }
        }
    }

    private fun showUpdateDialog(update: UpdateChecker.Update) {
        if (isFinishing || isDestroyed) return
        val installed = UpdateChecker.installedVersionCode(this)
        val history = update.historySince(installed)
        val message = buildString {
            append(getString(R.string.update_message))
            if (history.isNotEmpty()) {
                append("\n")
                history.forEach { release ->
                    append("\n• ").append(release.versionName).append(": ").append(release.notes)
                }
            } else if (update.notes.isNotBlank()) {
                append("\n\n").append(update.notes)
            }
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.update_title, update.versionName.ifBlank { "جديد" }))
            .setMessage(message)
            .setNegativeButton(R.string.later, null)
            .setPositiveButton(R.string.update_now) { _, _ -> downloadUpdate(update) }
            .show()
    }

    private fun downloadUpdate(update: UpdateChecker.Update) {
        val progressView = layoutInflater.inflate(R.layout.dialog_update_progress, null)
        val progress = progressView.findViewById<LinearProgressIndicator>(R.id.updateProgress)
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(progressView)
            .setCancelable(false)
            .show()

        updateExecutor.execute {
            val file = UpdateChecker.download(this, update.apkUrl) { pct ->
                runOnUiThread { progress.setProgressCompat(pct, true) }
            }
            runOnUiThread {
                dialog.dismiss()
                if (file != null) {
                    installApk(file)
                } else {
                    Toast.makeText(this, R.string.update_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun installApk(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        Toast.makeText(this, R.string.update_install_hint, Toast.LENGTH_LONG).show()
    }

    override fun onResume() {
        super.onResume()
        findViewById<TextView>(R.id.subHsk1).text = summary(Levels.HSK1)
        findViewById<TextView>(R.id.subHsk2).text = summary(Levels.HSK2)
        findViewById<TextView>(R.id.subDictionary).text = summary(Levels.DICTIONARY)
    }

    private fun playEntrance() {
        if (!animationsEnabled()) return
        val views = listOf(
            findViewById<View>(R.id.headerBlock),
            findViewById<View>(R.id.cardSearch),
            findViewById<View>(R.id.cardHsk1),
            findViewById<View>(R.id.cardHsk2),
            findViewById<View>(R.id.cardDictionary),
            findViewById<View>(R.id.cardGrammar),
            findViewById<View>(R.id.footerHint)
        )
        val lift = 20f * resources.displayMetrics.density
        views.forEachIndexed { i, v ->
            v.alpha = 0f
            v.translationY = lift
            v.animate().alpha(1f).translationY(0f)
                .setStartDelay(60L * i)
                .setDuration(320)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        // one slow "breath" of the 汉 watermark, then it settles back
        val mark = findViewById<View>(R.id.watermark)
        mark.alpha = 0.06f
        mark.animate().alpha(0.11f).setDuration(2400)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                mark.animate().alpha(0.06f).setDuration(2400)
                    .setInterpolator(AccelerateDecelerateInterpolator()).start()
            }.start()
    }

    private fun summary(level: Int): String {
        val store = StudyStore(this, level)
        val total = Levels.words(level).size
        val correct = store.evaluations.count { it.value }
        val wrong = store.evaluations.count { !it.value }
        return if (correct + wrong == 0) {
            getString(R.string.words_count, total)
        } else {
            getString(R.string.words_count_progress, total, correct, wrong)
        }
    }

    private fun open(level: Int) {
        startActivity(
            Intent(this, StudyActivity::class.java)
                .putExtra(StudyActivity.EXTRA_LEVEL, level)
        )
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.study_enter, R.anim.stay)
    }
}
