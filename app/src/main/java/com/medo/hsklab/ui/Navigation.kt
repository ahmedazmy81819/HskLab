package com.medo.hsklab.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue

sealed interface Screen {
    data object Home : Screen
    data class Study(val level: Int) : Screen
    data object Search : Screen
    data object Grammar : Screen
    data class GrammarDetail(val levelId: String, val index: Int) : Screen

    /** Bundle-safe key for the saveable state holder. */
    val key: String
        get() = when (this) {
            Home -> "home"
            is Study -> "study-$level"
            Search -> "search"
            Grammar -> "grammar"
            is GrammarDetail -> "grammar-detail-$levelId-$index"
        }
}

/** Bundle-safe encoding of a screen for the saved back stack. */
fun encodeScreen(screen: Screen): String = when (screen) {
    Screen.Home -> "home"
    Screen.Search -> "search"
    Screen.Grammar -> "grammar"
    is Screen.Study -> "study:${screen.level}"
    is Screen.GrammarDetail -> "grammar-detail:${screen.levelId}:${screen.index}"
}

/** Inverse of [encodeScreen]; null for an unknown or malformed value. */
fun decodeScreen(raw: String): Screen? = when {
    raw == "home" -> Screen.Home
    raw == "search" -> Screen.Search
    raw == "grammar" -> Screen.Grammar
    raw.startsWith("study:") -> raw.removePrefix("study:").toIntOrNull()?.let { Screen.Study(it) }
    raw.startsWith("grammar-detail:") -> {
        val parts = raw.removePrefix("grammar-detail:").split(':')
        val index = parts.getOrNull(1)?.toIntOrNull()
        if (parts.size == 2 && parts[0].isNotEmpty() && index != null) {
            Screen.GrammarDetail(parts[0], index)
        } else {
            null
        }
    }
    else -> null
}

private val ScreenStackSaver = Saver<List<Screen>, ArrayList<String>>(
    save = { stack -> ArrayList(stack.map(::encodeScreen)) },
    restore = { saved -> saved.mapNotNull(::decodeScreen).ifEmpty { listOf(Screen.Home) } },
)

/**
 * Tiny hand-rolled navigation: the old app used five activities, this uses one
 * activity and a back stack of screens. The stack itself is saveable, and the
 * SaveableStateHolder keeps each screen's rememberSaveable state (scroll,
 * grammar tab/query, search query) alive while it sits under another screen.
 */
@Composable
fun HskApp() {
    var stack by rememberSaveable(stateSaver = ScreenStackSaver) {
        mutableStateOf(listOf<Screen>(Screen.Home))
    }
    val stateHolder = rememberSaveableStateHolder()

    fun push(screen: Screen) {
        stack = stack + screen
    }

    fun pop() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    BackHandler(enabled = stack.size > 1) { pop() }

    AnimatedContent(
        targetState = stack.last(),
        transitionSpec = {
            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
        },
        label = "screen",
    ) { screen ->
        stateHolder.SaveableStateProvider(screen.key) {
            when (screen) {
                Screen.Home -> HomeScreen(
                    onOpenLevel = { push(Screen.Study(it)) },
                    onOpenSearch = { push(Screen.Search) },
                    onOpenGrammar = { push(Screen.Grammar) },
                )

                is Screen.Study -> StudyScreen(level = screen.level, onBack = ::pop)
                Screen.Search -> SearchScreen(onBack = ::pop)
                Screen.Grammar -> GrammarScreen(
                    onBack = ::pop,
                    onOpenSection = { levelId, index -> push(Screen.GrammarDetail(levelId, index)) },
                )

                is Screen.GrammarDetail -> GrammarDetailScreen(
                    levelId = screen.levelId,
                    sectionIndex = screen.index,
                    onBack = ::pop,
                )
            }
        }
    }
}
