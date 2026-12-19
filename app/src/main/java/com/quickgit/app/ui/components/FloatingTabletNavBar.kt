package com.quickgit.app.ui.components

import com.quickgit.app.data.WideUiMode
import com.quickgit.app.ui.security.isChromebookDevice

import com.quickgit.app.ui.theme.GitGreen
import com.quickgit.chrome.NextFloatingNavBar
import com.quickgit.chrome.NextNavItem

import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.sqrt

/** Kept for existing call sites; the item type now lives in `chrome-shell` (shared with desktop). */
typealias FloatingNavItem = NextNavItem

/** Physical screen diagonal in inches (best-effort). */
fun Context.screenDiagonalInches(): Float {
    val m = resources.displayMetrics
    val xdpi = m.xdpi.takeIf { it > 0f } ?: m.densityDpi.toFloat()
    val ydpi = m.ydpi.takeIf { it > 0f } ?: m.densityDpi.toFloat()
    val w = m.widthPixels / xdpi.toDouble()
    val h = m.heightPixels / ydpi.toDouble()
    return sqrt(w * w + h * h).toFloat()
}

/** Diagonal inches at/above which AUTO wide UI uses Chromebook top chrome. */
const val LARGE_TABLET_CHROMEBOOK_DIAGONAL_INCHES = 12f

/**
 * True for large tablets (~12″ and up). Used so AUTO mode picks Chromebook shell
 * instead of the floating tablet nav on big screens.
 */
fun Context.isLargeTabletForChromebookUi(): Boolean {
    if (screenDiagonalInches() >= LARGE_TABLET_CHROMEBOOK_DIAGONAL_INCHES) return true
    // DPI can be wrong on some OEMs; sw ≥ 900dp is roughly 12″-class tablets
    return resources.configuration.smallestScreenWidthDp >= 900
}

/**
 * Resolve whether the ChromeOS-style top shell should be used for the current
 * [wideUiMode], hardware, and window size.
 */
fun Context.shouldUseChromebookShell(
    wideUiMode: WideUiMode,
    preferWideChrome: Boolean = true
): Boolean {
    val isCb = isChromebookDevice()
    return when (wideUiMode) {
        // Forced Chromebook mode always uses the top shell (never the floating bottom bar).
        WideUiMode.CHROMEBOOK -> true
        WideUiMode.NEXT -> false
        WideUiMode.AUTO -> preferWideChrome && (isCb || isLargeTabletForChromebookUi())
    }
}

/**
 * True for phone-class devices that should use the floating bottom navbar:
 * physical diagonal > 6.3″, or dp heuristics when DPI reporting is wrong.
 * Excludes tablets (smallest width ≥ 600dp) — see [isTabletInLargeMobileRange].
 */
fun Context.isLargePhoneForFloatingNav(): Boolean {
    val cfg = resources.configuration
    val sw = cfg.smallestScreenWidthDp
    if (sw >= 600) return false
    val longDp = max(cfg.screenWidthDp, cfg.screenHeightDp)
    val shortDp = minOf(cfg.screenWidthDp, cfg.screenHeightDp)
    val diag = screenDiagonalInches()
    return diag > 6.3f ||
        (longDp >= 780 && shortDp < 600) ||
        (sw >= 392 && longDp >= 740)
}

/**
 * Compact tablets (~6″–8″) use **large mobile / NEXT** floating nav, not tablet
 * desktop chrome. Above ~8.5″ stays tablet; 12″+ uses Chromebook shell in Auto.
 */
fun Context.isTabletInLargeMobileRange(): Boolean {
    if (isChromebookDevice()) return false
    if (isLargeTabletForChromebookUi()) return false
    val sw = resources.configuration.smallestScreenWidthDp
    if (sw < 600) return false // phone class handled by isLargePhoneForFloatingNav
    val diag = screenDiagonalInches()
    return diag >= 6f && diag < 8.5f
}

/** NEXT floating-nav experience: large phones or 6–8″ tablets. */
fun Context.usesLargeMobileNextUi(): Boolean =
    isTabletInLargeMobileRange() || isLargePhoneForFloatingNav()

/**
 * NEXT mode floating bottom navigation on Android (large phones and tablets).
 * The bar itself is the shared [NextFloatingNavBar]; this wrapper only supplies the
 * Android-specific bits: navigation-bar inset, theme accent, and Android 12+ blur.
 */
@Composable
fun FloatingTabletNavBar(
    items: List<FloatingNavItem>,
    modifier: Modifier = Modifier,
    /** Always match [RepoDetailBottomBar] chrome (icons 20.dp, labelSmall). */
    compact: Boolean = true
) {
    NextFloatingNavBar(
        items = items,
        accent = GitGreen,
        modifier = modifier,
        useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        insets = WindowInsets.navigationBars.asPaddingValues()
    )
}
