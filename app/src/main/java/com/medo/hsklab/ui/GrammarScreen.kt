package com.medo.hsklab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medo.hsklab.GrammarData
import com.medo.hsklab.GrammarLevel
import com.medo.hsklab.GrammarSection
import com.medo.hsklab.R

@Composable
fun GrammarScreen(
    onBack: () -> Unit,
    onOpenSection: (String, Int) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val levels: List<GrammarLevel> = remember { GrammarData.load(context) }
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()

    val items: List<Pair<GrammarSection, String>> = remember(query, tabIndex, levels) {
        if (searching) {
            levels.flatMap { level ->
                level.sections
                    .filter { it.matches(query.trim()) }
                    .map { it to level.title }
            }
        } else {
            levels.getOrNull(tabIndex)?.sections?.map { it to levels[tabIndex].title } ?: emptyList()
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
                Text(
                    stringResource(R.string.grammar_title),
                    color = AppColors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.grammar_search_hint), color = AppColors.textSecondary, fontSize = 14.sp) },
                textStyle = androidx.compose.ui.text.TextStyle(color = AppColors.textPrimary, fontSize = 14.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.surface,
                    unfocusedContainerColor = AppColors.surface,
                    focusedBorderColor = AppColors.border,
                    unfocusedBorderColor = AppColors.border,
                    cursorColor = AppColors.accent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 4.dp, end = 16.dp),
            )

            // Tabs: same look as the original TabLayout (accent underline, dim inactive labels).
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp),
            ) {
                levels.forEachIndexed { i, level ->
                    val selected = i == tabIndex
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable {
                                tabIndex = i
                                if (query.isNotBlank()) query = ""
                            }
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            level.title,
                            color = if (selected) AppColors.textPrimary else AppColors.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                        )
                        Box(
                            Modifier
                                .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(
                                    if (selected) AppColors.accent else Color.Transparent,
                                    RoundedCornerShape(3.dp),
                                ),
                        )
                    }
                }
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                if (items.isEmpty()) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("文", color = AppColors.textPrimary, fontSize = 56.sp, fontWeight = FontWeight.Bold, modifier = Modifier.alpha(0.3f))
                        Text(
                            stringResource(R.string.grammar_no_results),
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
                        items.forEachIndexed { i, (section, levelTitle) ->
                            Entrance(i, stepMs = 18L) {
                                GrammarSectionCard(
                                    section = section,
                                    levelTitle = levelTitle,
                                    searching = searching,
                                    onClick = { onOpenSection(section.levelId, section.index) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarSectionCard(
    section: GrammarSection,
    levelTitle: String,
    searching: Boolean,
    onClick: () -> Unit,
) {
    val points = remember(section) { section.blocks.count { it is com.medo.hsklab.GrammarBlock.Heading && it.size == 3 } }
    val meta = when {
        searching -> stringResource(R.string.grammar_meta_search, levelTitle, points)
        points > 0 -> stringResource(R.string.grammar_points, points)
        else -> stringResource(R.string.grammar_reference)
    }
    AppCard(onClick = onClick, shape = RoundedCornerShape(18.dp), modifier = Modifier.padding(bottom = 10.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    section.title.mdInline(),
                    color = AppColors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(meta, color = AppColors.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Text("‹", color = AppColors.textSecondary, fontSize = 22.sp, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

private fun GrammarSection.matches(query: String): Boolean {
    if (title.contains(query, ignoreCase = true)) return true
    return blocks.any { it.text.contains(query, ignoreCase = true) }
}
