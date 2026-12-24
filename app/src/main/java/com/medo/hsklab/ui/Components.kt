package com.medo.hsklab.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Same spirit as the original Ui.animationsEnabled(): honour the system animation setting. */
@Composable
fun animationsEnabled(): Boolean = remember { ValueAnimator.areAnimatorsEnabled() }

@Composable
fun GradientBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AppColors.bg, AppColors.bgBottom))),
        content = content,
    )
}

/** Breathing 汉 mark, alpha 0.06 <-> 0.11, exactly like the original MainActivity animator. */
@Composable
fun BoxScope.Watermark(glyph: String = "汉") {
    val enabled = animationsEnabled()
    val alpha = if (enabled) {
        val transition = rememberInfiniteTransition(label = "watermark")
        transition.animateFloat(
            initialValue = 0.06f,
            targetValue = 0.11f,
            animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "watermarkAlpha",
        ).value
    } else {
        0.08f
    }
    Text(
        glyph,
        color = Color.White.copy(alpha = alpha),
        fontSize = 120.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.align(Alignment.TopEnd),
    )
}

/** Staggered fade + rise entrance, the Compose replacement for the original view animations. */
@Composable
fun Entrance(index: Int, stepMs: Long = 50L, content: @Composable () -> Unit) {
    val enabled = animationsEnabled()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (enabled) delay(stepMs * index)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(if (enabled) 300 else 0), label = "entranceAlpha")
    val shift by animateFloatAsState(
        if (shown) 0f else 16f,
        tween(if (enabled) 300 else 0, easing = FastOutSlowInEasing),
        label = "entranceShift",
    )
    Box(Modifier.graphicsLayer { this.alpha = alpha }.offset(y = shift.dp)) { content() }
}

@Composable
fun AppCard(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(AppColors.surface)
        .border(1.dp, AppColors.border, shape)
    Column(if (onClick != null) base.clickable(onClick = onClick) else base, content = content)
}

@Composable
fun Badge(
    text: String,
    textColor: Color,
    background: Color,
    borderColor: Color,
    fontSize: TextUnit,
) {
    Box(
        Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = textColor, fontSize = fontSize, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LevelCard(
    badge: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(onClick = onClick, shape = RoundedCornerShape(24.dp), modifier = modifier) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            badge()
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(title, color = AppColors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = AppColors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Text("‹", color = AppColors.textSecondary, fontSize = 26.sp)
        }
    }
}

/**
 * Minimal markdown, same subset as the original Ui.mdInline(): **bold**, *italic*, `code`.
 * With [highlightBlanks], runs of ＿ (the fill-in-the-blank marker) become accent bold.
 */
fun String.mdInline(highlightBlanks: Boolean = false): AnnotatedString {
    val src = this
    return buildAnnotatedString {
        var i = 0
        while (i < src.length) {
            when {
                src.startsWith("**", i) -> {
                    val end = src.indexOf("**", i + 2)
                    if (end > i) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(src.substring(i + 2, end)) }
                        i = end + 2
                    } else {
                        append("**"); i += 2
                    }
                }

                src[i] == '*' -> {
                    val end = src.indexOf('*', i + 1)
                    if (end > i) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(src.substring(i + 1, end)) }
                        i = end + 1
                    } else {
                        append('*'); i++
                    }
                }

                src[i] == '`' -> {
                    val end = src.indexOf('`', i + 1)
                    if (end > i) {
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(src.substring(i + 1, end)) }
                        i = end + 1
                    } else {
                        append('`'); i++
                    }
                }

                src[i] == '＿' -> {
                    var j = i
                    while (j < src.length && src[j] == '＿') j++
                    val run = src.substring(i, j)
                    if (highlightBlanks && run.length >= 2) {
                        withStyle(SpanStyle(color = AppColors.accent, fontWeight = FontWeight.Bold)) { append(run) }
                    } else {
                        append(run)
                    }
                    i = j
                }

                else -> {
                    append(src[i]); i++
                }
            }
        }
    }
}
