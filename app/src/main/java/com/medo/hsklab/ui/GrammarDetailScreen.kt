package com.medo.hsklab.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medo.hsklab.GrammarBlock
import com.medo.hsklab.GrammarData
import com.medo.hsklab.R
import kotlinx.coroutines.launch

@Composable
fun GrammarDetailScreen(levelId: String, sectionIndex: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val sequence = remember { GrammarData.load(context).flatMap { it.sections } }
    var position by rememberSaveable {
        mutableIntStateOf(
            sequence.indexOfFirst { it.levelId == levelId && it.index == sectionIndex }.coerceAtLeast(0),
        )
    }
    val section = sequence[position]
    val scrollState = rememberScrollState()

    val contentAlpha = remember { Animatable(1f) }
    val contentShift = remember { Animatable(0f) }
    val enabled = animationsEnabled()
    LaunchedEffect(position) {
        scrollState.scrollTo(0)
        if (enabled) {
            contentAlpha.snapTo(0f)
            contentShift.snapTo(10f)
            launch { contentAlpha.animateTo(1f, tween(220)) }
            contentShift.animateTo(0f, tween(220))
        }
    }

    GradientBackground {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 8.dp, top = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.cd_back),
                        tint = AppColors.textPrimary,
                    )
                }
                Column(Modifier.padding(start = 4.dp)) {
                    Text(section.levelTitle, color = AppColors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        section.title.mdInline(),
                        color = AppColors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 32.dp)
                    .graphicsLayer {
                        alpha = contentAlpha.value
                        translationY = contentShift.value.dp.toPx()
                    },
            ) {
                section.blocks.forEach { block -> GrammarBlockView(block) }
            }

            Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.border))

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(AppColors.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleNavButton(
                    icon = R.drawable.ic_chevron_right,
                    contentDescription = stringResource(R.string.nav_prev),
                    enabled = position > 0,
                    onClick = { position-- },
                )
                Text(
                    stringResource(R.string.grammar_position, position + 1, sequence.size),
                    color = AppColors.textSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                CircleNavButton(
                    icon = R.drawable.ic_chevron_left,
                    contentDescription = stringResource(R.string.nav_next),
                    enabled = position < sequence.size - 1,
                    onClick = { position++ },
                )
            }
        }
    }
}

@Composable
private fun CircleNavButton(icon: Int, contentDescription: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(AppColors.surfaceHigh)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.35f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = contentDescription,
            tint = AppColors.textPrimary,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun GrammarBlockView(block: GrammarBlock) {
    when (block) {
        is GrammarBlock.Heading -> Text(
            block.text.mdInline(),
            color = if (block.size == 3) AppColors.accent else AppColors.textPrimary,
            fontSize = if (block.size == 3) 18.sp else 16.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 24.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (block.size == 3) 22.dp else 14.dp),
        )

        is GrammarBlock.Paragraph -> Text(
            block.text.mdInline(highlightBlanks = true),
            color = AppColors.textPrimary,
            fontSize = 14.sp,
            lineHeight = (14 * 1.35).sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )

        is GrammarBlock.Bullet -> {
            val accentBullet = block.text.contains('＿')
            val text = buildAnnotatedString {
                withStyle(SpanStyle(color = if (accentBullet) AppColors.accent else AppColors.textPrimary)) {
                    append("•  ")
                }
                append(block.text.mdInline(highlightBlanks = true))
            }
            Text(
                text,
                color = AppColors.textPrimary,
                fontSize = 14.sp,
                lineHeight = (14 * 1.3).sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )
        }

        is GrammarBlock.Example -> Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AppColors.surfaceHigh)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            // Chinese in warm amber, pinyin in blue, Arabic in neutral - three jobs, three colours.
            Text(block.zh, color = AppColors.amberText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            if (block.pinyin.isNotBlank()) {
                Text(
                    block.pinyin,
                    color = AppColors.blueText,
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (block.ar.isNotBlank()) {
                Text(block.ar, color = AppColors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }

        is GrammarBlock.Formula -> Text(
            block.text,
            color = AppColors.blueText,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AppColors.blueSoft)
                .border(1.dp, AppColors.badgeBlueBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        )

        is GrammarBlock.Quote -> Text(
            block.text.mdInline(),
            color = AppColors.textSecondary,
            fontSize = 13.sp,
            lineHeight = (13 * 1.3).sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AppColors.surface)
                .drawBehind {
                    // The original bg_quote had a 3dp accent strip on the physical right edge.
                    drawRect(AppColors.accent, topLeft = androidx.compose.ui.geometry.Offset(size.width - 3.dp.toPx(), 0f), size = Size(3.dp.toPx(), size.height))
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )

        is GrammarBlock.Table -> {
            val rows = block.rows
            val cols = rows.maxOfOrNull { it.size } ?: 0
            if (cols == 0) {
                GrammarDivider()
            } else {
                // Excel-like column widths: proportional to the longest cell in each column.
                val weights = IntArray(cols) { c ->
                    rows.maxOf { row -> (row.getOrNull(c) ?: "").length }.coerceIn(5, 34)
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.surfaceHigh)
                        .border(1.dp, AppColors.border, RoundedCornerShape(12.dp)),
                ) {
                    rows.forEachIndexed { i, row ->
                        val header = i == 0
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        header -> AppColors.blueSoft
                                        i % 2 == 0 -> AppColors.surfaceHigh
                                        else -> AppColors.surface
                                    },
                                ),
                        ) {
                            for (c in 0 until cols) {
                                val value = row.getOrNull(c) ?: ""
                                Box(
                                    Modifier
                                        .weight(weights[c].toFloat())
                                        .then(
                                            if (c > 0) {
                                                Modifier.drawBehind {
                                                    // bg_table_cell: 1dp line on the physical left of the cell.
                                                    drawRect(AppColors.border, size = Size(1.dp.toPx(), size.height))
                                                }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                ) {
                                    Text(
                                        value.mdInline(),
                                        color = when {
                                            header -> AppColors.accent
                                            c == 0 -> AppColors.textPrimary
                                            else -> AppColors.textSecondary
                                        },
                                        fontSize = 12.5.sp,
                                        lineHeight = (12.5 * 1.25).sp,
                                        fontWeight = if (header || c == 0) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                        if (i < rows.size - 1) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.border))
                        }
                    }
                }
            }
        }

        GrammarBlock.Divider -> GrammarDivider()
    }
}

@Composable
private fun GrammarDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp)
            .height(1.dp)
            .background(AppColors.border),
    )
}
