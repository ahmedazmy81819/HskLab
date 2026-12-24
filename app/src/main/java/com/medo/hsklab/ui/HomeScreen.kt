package com.medo.hsklab.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.edit
import com.medo.hsklab.Levels
import com.medo.hsklab.R
import com.medo.hsklab.StudyStore
import com.medo.hsklab.UpdateChecker
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    onOpenLevel: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenGrammar: () -> Unit,
) {
    val context = LocalContext.current
    val summaries = remember {
        listOf(Levels.HSK1, Levels.HSK2, Levels.DICTIONARY).associateWith { level ->
            val store = StudyStore(context, level)
            val total = Levels.words(level).size
            val correct = store.evaluations.count { it.value }
            val wrong = store.evaluations.size - correct
            Triple(total, correct, wrong)
        }
    }

    val scope = rememberCoroutineScope()
    var pendingUpdate by remember { mutableStateOf<UpdateChecker.Update?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }

    // Same behaviour as the original MainActivity.onStart: check at most every 10 minutes.
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("update_check", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("last", 0L) < 10 * 60 * 1000L) return@LaunchedEffect
        prefs.edit { putLong("last", now) }
        val installed = UpdateChecker.installedVersionCode(context)
        val update = withContext(Dispatchers.IO) { UpdateChecker.fetch() } ?: return@LaunchedEffect
        if (update.versionCode > installed) pendingUpdate = update
    }

    fun startDownload(update: UpdateChecker.Update) {
        downloading = true
        progress = 0
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                UpdateChecker.download(context, update.apkUrl) { pct ->
                    // Called on the IO thread; hop to main before touching Compose state.
                    scope.launch { progress = pct }
                }
            }
            downloading = false
            pendingUpdate = null
            if (file != null) installApk(context)
            else Toast.makeText(context, R.string.update_failed, Toast.LENGTH_LONG).show()
        }
    }

    pendingUpdate?.let { update ->
        if (downloading) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.update_downloading)) },
                text = {
                    Column {
                        LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                        Text(
                            "$progress%",
                            color = AppColors.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                },
                confirmButton = {},
            )
        } else {
            val installed = remember { UpdateChecker.installedVersionCode(context) }
            val history = update.historySince(installed)
            val message = stringResource(R.string.update_message) + buildString {
                if (history.isNotEmpty()) {
                    append("\n")
                    history.forEach { release ->
                        append("\n• ").append(release.versionName).append(": ").append(release.notes)
                    }
                } else if (update.notes.isNotBlank()) {
                    append("\n\n").append(update.notes)
                }
            }
            AlertDialog(
                onDismissRequest = { pendingUpdate = null },
                title = { Text(stringResource(R.string.update_title, update.versionName.ifBlank { "جديد" })) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { startDownload(update) }) {
                        Text(stringResource(R.string.update_now))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingUpdate = null }) {
                        Text(stringResource(R.string.later))
                    }
                },
            )
        }
    }

    GradientBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Entrance(0) {
                Box(Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            stringResource(R.string.main_kicker),
                            color = AppColors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp,
                        )
                        Text(
                            stringResource(R.string.main_title),
                            color = AppColors.textPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Text(
                            stringResource(R.string.main_subtitle),
                            color = AppColors.textSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    Watermark()
                }
            }

            Entrance(1) {
                AppCard(
                    onClick = onOpenSearch,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.padding(top = 20.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            tint = AppColors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            stringResource(R.string.search_card_hint),
                            color = AppColors.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                }
            }

            Entrance(2) {
                LevelCard(
                    badge = { Badge("1", AppColors.blueText, AppColors.blueSoft, AppColors.badgeBlueBorder, 26.sp) },
                    title = Levels.title(Levels.HSK1),
                    subtitle = summaryText(summaries.getValue(Levels.HSK1)),
                    onClick = { onOpenLevel(Levels.HSK1) },
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            Entrance(3) {
                LevelCard(
                    badge = { Badge("2", AppColors.amberText, AppColors.amberSoft, AppColors.badgeAmberBorder, 26.sp) },
                    title = Levels.title(Levels.HSK2),
                    subtitle = summaryText(summaries.getValue(Levels.HSK2)),
                    onClick = { onOpenLevel(Levels.HSK2) },
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Entrance(4) {
                LevelCard(
                    badge = { Badge("汉", AppColors.textPrimary, AppColors.surfaceHigh, AppColors.border, 24.sp) },
                    title = stringResource(R.string.dictionary_title),
                    subtitle = summaryText(summaries.getValue(Levels.DICTIONARY)),
                    onClick = { onOpenLevel(Levels.DICTIONARY) },
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Entrance(5) {
                LevelCard(
                    badge = { Badge("文", AppColors.textPrimary, AppColors.surfaceHigh, AppColors.border, 24.sp) },
                    title = stringResource(R.string.grammar_title),
                    subtitle = stringResource(R.string.grammar_subtitle),
                    onClick = onOpenGrammar,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Entrance(6) {
                Text(
                    stringResource(R.string.progress_saved_hint),
                    color = AppColors.textSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
                )
            }
        }
    }
}

@Composable
private fun summaryText(summary: Triple<Int, Int, Int>): String {
    val (total, correct, wrong) = summary
    return if (correct + wrong == 0) {
        stringResource(R.string.words_count, total)
    } else {
        stringResource(R.string.words_count_progress, total, correct, wrong)
    }
}

private fun installApk(context: Context) {
    val file = File(context.cacheDir, "update.apk")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
    Toast.makeText(context, R.string.update_install_hint, Toast.LENGTH_LONG).show()
}
