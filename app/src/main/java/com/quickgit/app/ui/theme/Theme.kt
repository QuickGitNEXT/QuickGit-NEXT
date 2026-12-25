package com.quickgit.app.ui.theme

import android.app.Activity
import android.app.ActivityManager
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.quickgit.app.ui.security.isChromebookDevice
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/** Brand accents kept for git status UI (diff / dirty / warning). */
val GitBlue = Color(0xFF2E6BE6)
val GitGreen = Color(0xFF2DA44E)
val GitRed = Color(0xFFCF222E)
val GitAmber = Color(0xFFBF8700)

/** Google Chrome blue (Chromebook shell). */
val ChromeBlue = Color(0xFF1A73E8)
val ChromeBlueLight = Color(0xFF8AB4F8)

/** Static light scheme (pre–Android 12 or when dynamic color is off). */
private val LightColors = lightColorScheme(
    primary = GitBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E3FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = GitGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB8F1C5),
    onSecondaryContainer = Color(0xFF00210F),
    tertiary = Color(0xFF7B5800),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDF9A),
    onTertiaryContainer = Color(0xFF261A00),
    error = GitRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF43474E),
    outline = Color(0xFF74777F)
)

private val ChromeLightColors = lightColorScheme(
    primary = ChromeBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2E3FC),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF5F6368),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EAED),
    onSecondaryContainer = Color(0xFF202124),
    tertiary = Color(0xFF188038),
    onTertiary = Color.White,
    error = Color(0xFFD93025),
    onError = Color.White,
    background = Color(0xFFF1F3F4),
    onBackground = Color(0xFF202124),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF202124),
    surfaceVariant = Color(0xFFE8EAED),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFFDADCE0)
)

private val ChromeDarkColors = darkColorScheme(
    primary = ChromeBlueLight,
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF174EA6),
    onPrimaryContainer = Color(0xFFD2E3FC),
    secondary = Color(0xFF9AA0A6),
    onSecondary = Color(0xFF202124),
    background = Color(0xFF202124),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF292A2D),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF3C4043),
    onSurfaceVariant = Color(0xFF9AA0A6),
    outline = Color(0xFF5F6368)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FA8FF),
    onPrimary = Color(0xFF003063),
    primaryContainer = Color(0xFF00468C),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFF56D364),
    onSecondary = Color(0xFF003919),
    secondaryContainer = Color(0xFF005227),
    onSecondaryContainer = Color(0xFFB8F1C5),
    tertiary = Color(0xFFF5BE48),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF5C4300),
    onTertiaryContainer = Color(0xFFFFDF9A),
    error = Color(0xFFFF7B72),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE1E2E8),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE1E2E8),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C6CF),
    outline = Color(0xFF8D9199)
)

/** True black OLED theme — #000 backgrounds, near-black elevated surfaces. */
private val AmoledColors = darkColorScheme(
    primary = Color(0xFF6FA8FF),
    onPrimary = Color(0xFF003063),
    primaryContainer = Color(0xFF00468C),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFF56D364),
    onSecondary = Color(0xFF003919),
    secondaryContainer = Color(0xFF005227),
    onSecondaryContainer = Color(0xFFB8F1C5),
    tertiary = Color(0xFFF5BE48),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF5C4300),
    onTertiaryContainer = Color(0xFFFFDF9A),
    error = Color(0xFFFF7B72),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFB0B3B8),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF242424),
    outline = Color(0xFF3C4043),
    outlineVariant = Color(0xFF2A2A2A),
    inverseSurface = Color(0xFFE8EAED),
    inverseOnSurface = Color(0xFF000000),
    surfaceTint = Color(0xFF6FA8FF)
)

/** Chrome / Chromebook AMOLED — true black + Chrome blue accents. */
private val ChromeAmoledColors = darkColorScheme(
    primary = ChromeBlueLight,
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF174EA6),
    onPrimaryContainer = Color(0xFFD2E3FC),
    secondary = Color(0xFF9AA0A6),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFF9AA0A6),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF242424),
    outline = Color(0xFF3C4043),
    outlineVariant = Color(0xFF2A2A2A),
    surfaceTint = ChromeBlueLight
)

/** Cohesive blue theme (light). */
private val BlueLightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF535F70),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7E3F7),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF0D47A1),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6E3FF),
    onTertiaryContainer = Color(0xFF001B3D),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFDDE2EB),
    onSurfaceVariant = Color(0xFF41474D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F4FA),
    surfaceContainer = Color(0xFFECF0F7),
    surfaceContainerHigh = Color(0xFFE6EAF2),
    surfaceContainerHighest = Color(0xFFE0E5EE),
    outline = Color(0xFF71787E),
    outlineVariant = Color(0xFFC1C7CE),
    surfaceTint = Color(0xFF1565C0)
)

/** Cohesive blue theme (dark). */
private val BlueDarkColors = darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFF90CAF9),
    onTertiary = Color(0xFF003063),
    tertiaryContainer = Color(0xFF00468C),
    onTertiaryContainer = Color(0xFFD6E3FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F1419),
    onBackground = Color(0xFFE1E2E8),
    surface = Color(0xFF0F1419),
    onSurface = Color(0xFFE1E2E8),
    surfaceVariant = Color(0xFF41474D),
    onSurfaceVariant = Color(0xFFC1C7CE),
    surfaceContainerLowest = Color(0xFF0A0E12),
    surfaceContainerLow = Color(0xFF171C22),
    surfaceContainer = Color(0xFF1B2026),
    surfaceContainerHigh = Color(0xFF252B32),
    surfaceContainerHighest = Color(0xFF30363D),
    outline = Color(0xFF8B9198),
    outlineVariant = Color(0xFF41474D),
    surfaceTint = Color(0xFF9ECAFF)
)

// Solarized palette (Ethan Schoonover) — https://ethanschoonover.com/solarized/
private val SolarBase03 = Color(0xFF002B36)
private val SolarBase02 = Color(0xFF073642)
private val SolarBase01 = Color(0xFF586E75)
private val SolarBase00 = Color(0xFF657B83)
private val SolarBase0 = Color(0xFF839496)
private val SolarBase1 = Color(0xFF93A1A1)
private val SolarBase2 = Color(0xFFEEE8D5)
private val SolarBase3 = Color(0xFFFDF6E3)
private val SolarBlue = Color(0xFF268BD2)
private val SolarCyan = Color(0xFF2AA198)
private val SolarGreen = Color(0xFF859900)
private val SolarYellow = Color(0xFFB58900)
private val SolarOrange = Color(0xFFCB4B16)
private val SolarRed = Color(0xFFDC322F)
private val SolarMagenta = Color(0xFFD33682)
private val SolarViolet = Color(0xFF6C71C4)

private val SolarizedLightColors = lightColorScheme(
    primary = SolarBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0E6F7),
    onPrimaryContainer = SolarBase03,
    secondary = SolarCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC5EBE7),
    onSecondaryContainer = SolarBase03,
    tertiary = SolarViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E0F5),
    onTertiaryContainer = SolarBase03,
    error = SolarRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = SolarBase3,
    onBackground = SolarBase00,
    surface = SolarBase3,
    onSurface = SolarBase00,
    surfaceVariant = SolarBase2,
    onSurfaceVariant = SolarBase01,
    surfaceContainerLowest = Color(0xFFFFFCF5),
    surfaceContainerLow = SolarBase3,
    surfaceContainer = SolarBase2,
    surfaceContainerHigh = Color(0xFFE6DFC8),
    surfaceContainerHighest = Color(0xFFDDD6BD),
    outline = SolarBase1,
    outlineVariant = Color(0xFFD6CFB8),
    surfaceTint = SolarBlue
)

private val SolarizedDarkColors = darkColorScheme(
    primary = SolarBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0A4A6E),
    onPrimaryContainer = SolarBase2,
    secondary = SolarCyan,
    onSecondary = SolarBase03,
    secondaryContainer = Color(0xFF0D5C56),
    onSecondaryContainer = SolarBase2,
    tertiary = SolarViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF3D4080),
    onTertiaryContainer = SolarBase2,
    error = SolarRed,
    onError = Color.White,
    errorContainer = Color(0xFF8B1E1C),
    onErrorContainer = SolarBase2,
    background = SolarBase03,
    onBackground = SolarBase0,
    surface = SolarBase03,
    onSurface = SolarBase0,
    surfaceVariant = SolarBase02,
    onSurfaceVariant = SolarBase1,
    surfaceContainerLowest = Color(0xFF001E26),
    surfaceContainerLow = SolarBase03,
    surfaceContainer = SolarBase02,
    surfaceContainerHigh = Color(0xFF0A3A44),
    surfaceContainerHighest = Color(0xFF124A56),
    outline = SolarBase01,
    outlineVariant = Color(0xFF1A4550),
    surfaceTint = SolarBlue
)


/**
 * M3 Expressive–inspired shapes: larger corner radii than default M3.
 * MotionScheme.expressive() needs material3 1.5+ (AGP/compileSdk beyond this project).
 */
private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private val ExpressiveTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
)

/**
 * Material 3 theme with Material You dynamic color and expressive shapes/type.
 * Compatible with compileSdk 34 / AGP 8.5 (no material3 1.5 alpha).
 */
@Composable
fun QuickGitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    /**
     * App color style: ACCENT (Material You), AMOLED (true black), BLUE, or SOLARIZED.
     * Pass the persisted [com.quickgit.app.data.ColorStyle] name or use convenience flags.
     */
    colorStyle: String = "ACCENT",
    /** @deprecated Prefer [colorStyle] = "AMOLED". Kept for call-site compatibility. */
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val chromebook = context.isChromebookDevice()
    val style = when {
        amoled -> "AMOLED"
        else -> colorStyle.uppercase()
    }
    val effectiveDark = when (style) {
        "AMOLED" -> true
        "SOLARIZED", "BLUE" -> darkTheme
        else -> darkTheme
    }
    val colorScheme = when (style) {
        "AMOLED" -> if (chromebook) ChromeAmoledColors else AmoledColors
        "BLUE" -> if (darkTheme) BlueDarkColors else BlueLightColors
        "SOLARIZED" -> if (darkTheme) SolarizedDarkColors else SolarizedLightColors
        else -> when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            chromebook -> if (darkTheme) ChromeDarkColors else ChromeLightColors
            darkTheme -> DarkColors
            else -> LightColors
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            // Match status / nav bars to the Chromebook tab-strip surface so Googlebook
            // freeform chrome reads as one continuous title region (tabs + ☰).
            val titleBarArgb = colorScheme.surfaceContainer.toArgb()
            window.statusBarColor = titleBarArgb
            window.navigationBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !effectiveDark
                isAppearanceLightNavigationBars = !effectiveDark
            }
            // Chrome OS / Googlebook paints the system caption from TaskDescription.
            // Use surfaceContainer for both primary and background so the OS band
            // matches the in-app tab strip (unified Chrome-style title bar). Keep a
            // thin primary accent on the strip itself in ChromebookShell.
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val builder = ActivityManager.TaskDescription.Builder()
                        .setLabel(activity.title?.toString() ?: "QuickGitNEXT")
                        .setPrimaryColor(titleBarArgb)
                        .setBackgroundColor(titleBarArgb)
                    activity.setTaskDescription(builder.build())
                } else {
                    @Suppress("DEPRECATION")
                    activity.setTaskDescription(
                        ActivityManager.TaskDescription(
                            activity.title?.toString() ?: "QuickGitNEXT",
                            null as android.graphics.Bitmap?,
                            titleBarArgb
                        )
                    )
                }
            } catch (_: Throwable) {
                // Older ARC / translation layers may reject TaskDescription updates.
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ExpressiveTypography,
        shapes = ExpressiveShapes,
        content = content
    )
}
