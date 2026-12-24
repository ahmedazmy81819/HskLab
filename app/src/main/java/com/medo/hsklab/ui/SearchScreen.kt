package com.medo.hsklab.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medo.hsklab.Levels
import com.medo.hsklab.R
import com.medo.hsklab.SearchHit
import com.medo.hsklab.SearchIndex

private const val MAX_RESULTS = 120

@Composable
fun SearchScreen(onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val hits = remember(query) {
        if (query.isBlank()) emptyList() else SearchIndex.search(query).take(MAX_RESULTS)
    }
    val groups = remember(hits) { hits.groupBy { it.level } }
    var expandedLevels by rememberSaveable { mutableStateOf(listOf<Int>()) }

    GradientBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.cd_back),
                        tint = AppColors.textPrimary,
                    )
                }
                Text(
                    stringResource(R.string.search_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.textPrimary,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 4.dp, end = 16.dp)
                    .focusRequester(focusRequester),
                placeholder = { Text(stringResource(R.string.search_hint), fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = AppColors.textSecondary,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = AppColors.textPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.surface,
                    unfocusedContainerColor = AppColors.surface,
                    focusedBorderColor = AppColors.accent,
                    unfocusedBorderColor = AppColors.border,
                    focusedTextColor = AppColors.textPrimary,
                    unfocusedTextColor = AppColors.textPrimary,
                    cursorColor = AppColors.accent,
                ),
            )

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (query.isNotBlank() && hits.isEmpty()) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "字",
                            color = AppColors.textPrimary.copy(alpha = 0.3f),
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.search_no_results),
                            color = AppColors.textSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp),
                    ) {
                        groups.forEach { (level, group) ->
                            SearchGroup(
                                level = level,
                                group = group,
                                open = level in expandedLevels,
                                onToggle = {
                                    expandedLevels = if (level in expandedLevels) {
                                        expandedLevels - level
                                    } else {
                                        expandedLevels + level
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchGroup(level: Int, group: List<SearchHit>, open: Boolean, onToggle: () -> Unit) {
    val enabled = animationsEnabled()
    val chevronRotation by animateFloatAsState(
        if (open) 0f else -90f,
        tween(if (enabled) 160 else 0),
        label = "chevron",
    )
    AppCard(onClick = onToggle, shape = RoundedCornerShape(16.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                group.first().levelTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = levelColor(level),
            )
            Text(
                group.take(8).joinToString("، ") { it.word.hanzi },
                fontSize = 12.sp,
                color = AppColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 10.dp),
            )
            Text(
                stringResource(R.string.search_count, group.size),
                fontSize = 12.sp,
                color = AppColors.textSecondary,
                modifier = Modifier.padding(start = 8.dp),
            )
            Text(
                "‹",
                fontSize = 20.sp,
                color = AppColors.textSecondary,
                modifier = Modifier.padding(start = 8.dp).rotate(chevronRotation),
            )
        }
    }
    AnimatedVisibility(
        visible = open,
        enter = expandVertically(tween(if (enabled) 180 else 0)) + fadeIn(tween(if (enabled) 180 else 0)),
        exit = shrinkVertically(tween(if (enabled) 120 else 0)) + fadeOut(tween(if (enabled) 120 else 0)),
    ) {
        Column(Modifier.padding(bottom = 8.dp)) {
            group.forEach { hit -> SearchResultCard(hit) }
        }
    }
}

@Composable
private fun SearchResultCard(hit: SearchHit) {
    AppCard(modifier = Modifier.padding(bottom = 10.dp), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    hit.word.hanzi,
                    color = AppColors.amberText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    hit.levelTitle,
                    color = levelColor(hit.level),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(Modifier.padding(top = 2.dp)) {
                Text(hit.word.pinyin, color = AppColors.blueText, fontSize = 14.sp, fontStyle = FontStyle.Italic)
                if (hit.word.sound.isNotBlank()) {
                    Text(
                        hit.word.sound,
                        color = AppColors.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
            Text(hit.word.ar, color = AppColors.textPrimary, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
            if (hit.word.en.isNotBlank()) {
                Text(
                    hit.word.en,
                    color = AppColors.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

private fun levelColor(level: Int): Color = when (level) {
    Levels.HSK1 -> AppColors.blueText
    Levels.HSK2 -> AppColors.amberText
    else -> AppColors.textSecondary
}
