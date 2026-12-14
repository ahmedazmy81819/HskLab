package com.medo.hsklab

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Draw behind the system bars with light icons, matching the dark theme. */
fun AppCompatActivity.setupEdgeToEdge() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    @Suppress("DEPRECATION")
    window.statusBarColor = Color.TRANSPARENT
    @Suppress("DEPRECATION")
    window.navigationBarColor = Color.TRANSPARENT
    WindowInsetsControllerCompat(window, window.decorView).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
}

/** True unless the user (or the system) turned animations off for accessibility or battery. */
fun Context.animationsEnabled(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    ValueAnimator.areAnimatorsEnabled()
} else {
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
}

private val MD_INLINE = Regex("(\\*\\*[^*]+\\*\\*)|(\\*[^*]+\\*)|(`[^`]+`)")

/** Minimal inline markdown -> spans: **bold**, *italic*, `code`. */
fun CharSequence.mdInline(): CharSequence {
    val src = toString()
    val sb = SpannableStringBuilder()
    var last = 0
    for (m in MD_INLINE.findAll(src)) {
        sb.append(src, last, m.range.first)
        val part = m.value
        when {
            part.startsWith("**") -> sb.append(
                part.substring(2, part.length - 2),
                StyleSpan(Typeface.BOLD), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            part.startsWith("`") -> sb.append(
                part.substring(1, part.length - 1),
                TypefaceSpan("monospace"), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            else -> sb.append(
                part.substring(1, part.length - 1),
                StyleSpan(Typeface.ITALIC), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        last = m.range.last + 1
    }
    sb.append(src, last, src.length)
    return sb
}
