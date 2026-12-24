package com.medo.hsklab.ui

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medo.hsklab.Levels
import com.medo.hsklab.R
import com.medo.hsklab.StudyStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Flashcard trainer for one HSK level - the Compose rewrite of the original
 * StudyActivity: reveal, evaluate, navigate, shuffle, wrong-only batch, reset,
 * all persisted through StudyStore after every mutation.
 */
@Composable
fun StudyScreen(level: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val words = remember(level) { Levels.words(level) }
    val store = remember(level) { StudyStore(context, level) }
    val scope = rememberCoroutineScope()
    val animated = animationsEnabled()

    // Snapshot of the store in Compose state; sync() is called after every mutation.
    var index by remember { mutableIntStateOf(store.index) }
    var total by remember { mutableIntStateOf(store.questions.size) }
    var wordId by remember { mutableIntStateOf(store.questions.getOrElse(store.index) { -1 }) }
    var evaluation by remember { mutableStateOf(store.evaluations[wordId]) }
    var correct by remember { mutableIntStateOf(store.evaluations.count { it.value }) }
    var wrong by remember { mutableIntStateOf(store.evaluations.count { !it.value }) }
    var wrongBatch by remember { mutableIntStateOf(store.wrongIds.size) }

    fun sync() {
        index = store.index
        total = store.questions.size
        wordId = store.questions.getOrElse(store.index) { -1 }
        evaluation = store.evaluations[wordId]
        correct = store.evaluations.count { it.value }
        wrong = store.evaluations.count { !it.value }
        wrongBatch = store.wrongIds.size
    }

    val word = words.getOrNull(wordId)
    var revealed by rememberSaveable { mutableStateOf(false) }
    var evaluating by remember { mutableStateOf(false) }
    var advanceJob by remember { mutableStateOf<Job?>(null) }

    fun cancelPendingAdvance() {
        advanceJob?.cancel()
        advanceJob = null
        evaluating = false
    }

    fun advanceAfterFeedback() {
        if (store.index < store.questions.size - 1) {
            store.index++
            store.save()
        } else {
            store.save()
            Toast.makeText(context, R.string.last_word, Toast.LENGTH_SHORT).show()
        }
        revealed = false
        sync()
    }

    // Animations: card pulse, stroke flash, badge pop, hanzi pop-in, chip bumps.
    val cardScale = remember { Animatable(1f) }
    val badgeScale = remember { Animatable(1f) }
    var badgePop by remember { mutableIntStateOf(0) }
    var strokeTarget by remember { mutableStateOf(AppColors.border) }
    val strokeColor by animateColorAsState(strokeTarget, tween(220), label = "stroke")
    val hanziAlpha = remember { Animatable(1f) }
    val hanziScale = remember { Animatable(1f) }

    LaunchedEffect(badgePop) {
        if (badgePop > 0) {
            badgeScale.snapTo(0.6f)
            badgeScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }
    LaunchedEffect(strokeTarget) {
        if (strokeTarget != AppColors.border) {
            delay(450)
            strokeTarget = AppColors.border
        }
    }
    LaunchedEffect(wordId) {
        if (animated) {
            hanziAlpha.snapTo(0f)
            hanziScale.snapTo(0.96f)
            hanziAlpha.animateTo(1f, tween(200))
            hanziScale.animateTo(1f, tween(200))
        }
    }

    fun evaluate(isCorrect: Boolean) {
        if (evaluating || total == 0) return
        store.evaluations[wordId] = isCorrect
        if (isCorrect) {
            store.wrongIds.remove(wordId)
        } else if (!store.wrongIds.contains(wordId)) {
            store.wrongIds.add(wordId)
        }
        // Persist right away: the pending advance below can be cancelled by leaving the screen.
        store.save()
        sync()
        badgePop++
        strokeTarget = if (isCorrect) AppColors.success else AppColors.danger
        if (animated) {
            scope.launch {
                cardScale.animateTo(1.015f, tween(110))
                cardScale.animateTo(1f, tween(160))
            }
            evaluating = true
            advanceJob = scope.launch {
                delay(420)
                advanceAfterFeedback()
                evaluating = false
            }
        } else {
            advanceAfterFeedback()
        }
    }

    fun navigate(step: Int) {
        if (total == 0) return
        cancelPendingAdvance()
        store.index = ((store.index + step) % store.questions.size + store.questions.size) % store.questions.size
        store.save()
        revealed = false
        sync()
    }

    fun shuffleQuestions() {
        if (store.questions.size <= 1) return
        cancelPendingAdvance()
        store.questions.shuffle()
        store.index = 0
        store.save()
        revealed = false
        sync()
    }

    fun loadWrongBatch() {
        cancelPendingAdvance()
        store.questions.clear()
        store.questions.addAll(store.wrongIds)
        store.index = 0
        store.save()
        revealed = false
        sync()
    }

    var showResetDialog by remember { mutableStateOf(false) }

    GradientBackground {
        Column(Modifier.fillMaxSize()) {
            // Header: back, level + progress, score chips
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 8.dp, top = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.cd_back),
                        tint = AppColors.textPrimary,
                    )
                }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(
                        Levels.title(level),
                        color = AppColors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stringResource(R.string.progress_format, index + 1, total),
                        color = AppColors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                ScoreChip(
                    text = stringResource(R.string.score_correct, correct),
                    textColor = AppColors.successText,
                    background = AppColors.successSoft,
                    borderColor = AppColors.successBorder,
                    scale = bumpScale(correct),
                )
                Spacer(Modifier.size(8.dp))
                ScoreChip(
                    text = stringResource(R.string.score_wrong, wrong),
                    textColor = AppColors.dangerText,
                    background = AppColors.dangerSoft,
                    borderColor = AppColors.dangerBorder,
                    scale = bumpScale(wrong),
                )
            }

            LinearProgressIndicator(
                progress = { if (total > 0) (index + 1f) / total else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp)
                    .height(3.dp),
                color = AppColors.accent,
                trackColor = AppColors.surfaceHigh,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )

            // Quick controls
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ControlButton(
                    text = stringResource(R.string.action_shuffle),
                    icon = R.drawable.ic_shuffle,
                    textColor = AppColors.blueText,
                    background = AppColors.blueSoft,
                ) { shuffleQuestions() }
                ControlButton(
                    text = if (wrongBatch > 0) {
                        stringResource(R.string.action_wrong_only_count, wrongBatch)
                    } else {
                        stringResource(R.string.action_wrong_only)
                    },
                    icon = R.drawable.ic_filter,
                    textColor = if (wrongBatch > 0) AppColors.amberText else AppColors.textPrimary,
                    background = if (wrongBatch > 0) AppColors.amberSoft else AppColors.surfaceHigh,
                    scale = bumpScale(wrongBatch),
                ) {
                    if (store.wrongIds.isEmpty()) {
                        Toast.makeText(context, R.string.no_wrong, Toast.LENGTH_SHORT).show()
                    } else {
                        loadWrongBatch()
                    }
                }
                ControlButton(
                    text = stringResource(R.string.action_reset),
                    icon = R.drawable.ic_reset,
                    textColor = AppColors.dangerText,
                    background = AppColors.surface,
                    border = AppColors.border,
                ) { showResetDialog = true }
            }

            // Flashcard
            Box(
                Modifier
                    .weight(1f)
                    .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 16.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = cardScale.value
                            scaleY = cardScale.value
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .background(AppColors.surface)
                        .border(1.dp, strokeColor, RoundedCornerShape(28.dp))
                        .clickable { revealed = !revealed },
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(start = 24.dp, top = 44.dp, end = 24.dp, bottom = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (word == null) {
                            Text(
                                stringResource(R.string.empty_batch),
                                color = AppColors.textSecondary,
                                fontSize = 14.sp,
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    word.hanzi,
                                    color = AppColors.textPrimary,
                                    fontSize = when {
                                        word.hanzi.length <= 2 -> 72.sp
                                        word.hanzi.length == 3 -> 58.sp
                                        word.hanzi.length == 4 -> 46.sp
                                        else -> 36.sp
                                    },
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            alpha = hanziAlpha.value
                                            scaleX = hanziScale.value
                                            scaleY = hanziScale.value
                                        },
                                )
                                AnimatedVisibility(
                                    visible = revealed,
                                    enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                                    exit = shrinkVertically(tween(220)) + fadeOut(tween(220)),
                                ) {
                                    Column(
                                        Modifier.fillMaxWidth().padding(top = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        HorizontalDivider(color = AppColors.border)
                                        Text(
                                            word.ar,
                                            color = AppColors.accent,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                                        )
                                        Text(
                                            word.pinyin,
                                            color = AppColors.blueText,
                                            fontSize = 17.sp,
                                            fontStyle = FontStyle.Italic,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        )
                                        if (word.sound.isNotBlank()) {
                                            Row(Modifier.padding(top = 12.dp)) {
                                                Text(stringResource(R.string.label_sound), color = AppColors.textSecondary, fontSize = 13.sp)
                                                Text(word.sound, color = AppColors.textPrimary, fontSize = 13.sp)
                                            }
                                        }
                                        if (word.en.isNotBlank()) {
                                            Row(Modifier.padding(top = 2.dp)) {
                                                Text(stringResource(R.string.label_english), color = AppColors.textSecondary, fontSize = 13.sp)
                                                Text(word.en, color = AppColors.textPrimary, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                                Text(
                                    stringResource(R.string.tap_hint),
                                    color = AppColors.textSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                                )
                            }
                        }
                    }

                    // Result marker for the current card: mirrors the evaluation buttons
                    if (evaluation != null) {
                        val isCorrect = evaluation == true
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 16.dp)
                                .graphicsLayer {
                                    scaleX = badgeScale.value
                                    scaleY = badgeScale.value
                                }
                                .height(30.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (isCorrect) AppColors.successSoft else AppColors.dangerSoft)
                                .border(
                                    1.dp,
                                    if (isCorrect) AppColors.successBorder else AppColors.dangerBorder,
                                    RoundedCornerShape(50),
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(if (isCorrect) R.string.mark_correct else R.string.mark_wrong),
                                color = if (isCorrect) AppColors.successText else AppColors.dangerText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = AppColors.border)

            // Bottom actions
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(AppColors.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleNav(R.drawable.ic_chevron_right, stringResource(R.string.nav_prev)) { navigate(-1) }
                EvalButton(
                    text = stringResource(R.string.eval_wrong),
                    color = AppColors.danger,
                    active = evaluation == false,
                ) { evaluate(false) }
                EvalButton(
                    text = stringResource(R.string.eval_correct),
                    color = AppColors.success,
                    active = evaluation == true,
                ) { evaluate(true) }
                CircleNav(R.drawable.ic_chevron_left, stringResource(R.string.nav_next)) { navigate(1) }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.reset_title), color = AppColors.textPrimary) },
            text = { Text(stringResource(R.string.reset_message), color = AppColors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    cancelPendingAdvance()
                    store.reset()
                    revealed = false
                    sync()
                }) { Text(stringResource(R.string.confirm), color = AppColors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.cancel), color = AppColors.textSecondary)
                }
            },
            containerColor = AppColors.surface,
        )
    }
}

@Composable
private fun ScoreChip(
    text: String,
    textColor: Color,
    background: Color,
    borderColor: Color,
    scale: Float,
) {
    Box(
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(28.dp)
            .widthIn(min = 56.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Scale bump when [value] changes (never on first composition) - the Compose version of bump(view). */
@Composable
private fun bumpScale(value: Int): Float {
    val anim = remember { Animatable(1f) }
    var previous by remember { mutableIntStateOf(value) }
    LaunchedEffect(value) {
        if (value == previous) return@LaunchedEffect
        previous = value
        anim.animateTo(1.12f, tween(110))
        anim.animateTo(1f, tween(140))
    }
    return anim.value
}

@Composable
private fun RowScope.ControlButton(
    text: String,
    @DrawableRes icon: Int,
    textColor: Color,
    background: Color,
    border: Color? = null,
    scale: Float = 1f,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .weight(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(44.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(20.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun RowScope.EvalButton(
    text: String,
    color: Color,
    active: Boolean,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(if (active) 1.03f else 1f, tween(160), label = "evalScale")
    Box(
        Modifier
            .weight(1f)
            .padding(start = 12.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(color)
            .then(if (active) Modifier.border(3.dp, Color.White, RoundedCornerShape(28.dp)) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CircleNav(@DrawableRes icon: Int, contentDescription: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(AppColors.surfaceHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = contentDescription,
            tint = AppColors.textPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}
