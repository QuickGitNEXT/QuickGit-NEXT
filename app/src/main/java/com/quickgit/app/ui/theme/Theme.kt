package com.quickgit.app.ui.theme

import com.quickgit.chrome.theme.NamedPalette
import com.quickgit.chrome.theme.NamedPalettes

import android.app.Activity
import android.app.ActivityManager
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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
import androidx.compose.ui.graphics.lerp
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

/** Saturated blue theme (light) — clearly blue surfaces + strong primary. */
private val BlueLightColors = lightColorScheme(
    primary = Color(0xFF0B57D0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF1A73E8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2E3FC),
    onSecondaryContainer = Color(0xFF041E49),
    tertiary = Color(0xFF174EA6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFAECBFA),
    onTertiaryContainer = Color(0xFF041E49),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFE8F0FE),
    onBackground = Color(0xFF041E49),
    surface = Color(0xFFF0F4FF),
    onSurface = Color(0xFF041E49),
    surfaceVariant = Color(0xFFC2D7F8),
    onSurfaceVariant = Color(0xFF174EA6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE8F0FE),
    surfaceContainer = Color(0xFFD3E3FD),
    surfaceContainerHigh = Color(0xFFC2D7F8),
    surfaceContainerHighest = Color(0xFFAECBFA),
    outline = Color(0xFF5F6368),
    outlineVariant = Color(0xFFAECBFA),
    surfaceTint = Color(0xFF0B57D0)
)

/** Saturated blue theme (dark). */
private val BlueDarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF174EA6),
    onPrimaryContainer = Color(0xFFD2E3FC),
    secondary = Color(0xFFAECBFA),
    onSecondary = Color(0xFF062E6F),
    secondaryContainer = Color(0xFF0B57D0),
    onSecondaryContainer = Color(0xFFD2E3FC),
    tertiary = Color(0xFF8AB4F8),
    onTertiary = Color(0xFF062E6F),
    tertiaryContainer = Color(0xFF174EA6),
    onTertiaryContainer = Color(0xFFD2E3FC),
    error = Color(0xFFF28B82),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF0B1B33),
    onBackground = Color(0xFFD2E3FC),
    surface = Color(0xFF0F2444),
    onSurface = Color(0xFFD2E3FC),
    surfaceVariant = Color(0xFF1A3A66),
    onSurfaceVariant = Color(0xFFAECBFA),
    surfaceContainerLowest = Color(0xFF071222),
    surfaceContainerLow = Color(0xFF0B1B33),
    surfaceContainer = Color(0xFF0F2444),
    surfaceContainerHigh = Color(0xFF1A3A66),
    surfaceContainerHighest = Color(0xFF244A7A),
    outline = Color(0xFF8AB4F8),
    outlineVariant = Color(0xFF1A3A66),
    surfaceTint = Color(0xFF8AB4F8)
)

// Solarized (Ethan Schoonover)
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
private val SolarViolet = Color(0xFF6C71C4)
private val SolarRed = Color(0xFFDC322F)

private val SolarizedLightColors = lightColorScheme(
    primary = SolarBlue, onPrimary = Color.White,
    primaryContainer = Color(0xFFD0E6F7), onPrimaryContainer = SolarBase03,
    secondary = SolarCyan, onSecondary = Color.White,
    secondaryContainer = Color(0xFFC5EBE7), onSecondaryContainer = SolarBase03,
    tertiary = SolarViolet, onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E0F5), onTertiaryContainer = SolarBase03,
    error = SolarRed, onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    background = SolarBase3, onBackground = SolarBase00,
    surface = SolarBase3, onSurface = SolarBase00,
    surfaceVariant = SolarBase2, onSurfaceVariant = SolarBase01,
    surfaceContainerLowest = Color(0xFFFFFCF5), surfaceContainerLow = SolarBase3,
    surfaceContainer = SolarBase2, surfaceContainerHigh = Color(0xFFE6DFC8),
    surfaceContainerHighest = Color(0xFFDDD6BD),
    outline = SolarBase1, outlineVariant = Color(0xFFD6CFB8), surfaceTint = SolarBlue
)

private val SolarizedDarkColors = darkColorScheme(
    primary = SolarBlue, onPrimary = Color.White,
    primaryContainer = Color(0xFF0A4A6E), onPrimaryContainer = SolarBase2,
    secondary = SolarCyan, onSecondary = SolarBase03,
    secondaryContainer = Color(0xFF0D5C56), onSecondaryContainer = SolarBase2,
    tertiary = SolarViolet, onTertiary = Color.White,
    tertiaryContainer = Color(0xFF3D4080), onTertiaryContainer = SolarBase2,
    error = SolarRed, onError = Color.White,
    errorContainer = Color(0xFF8B1E1C), onErrorContainer = SolarBase2,
    background = SolarBase03, onBackground = SolarBase0,
    surface = SolarBase03, onSurface = SolarBase0,
    surfaceVariant = SolarBase02, onSurfaceVariant = SolarBase1,
    surfaceContainerLowest = Color(0xFF001E26), surfaceContainerLow = SolarBase03,
    surfaceContainer = SolarBase02, surfaceContainerHigh = Color(0xFF0A3A44),
    surfaceContainerHighest = Color(0xFF124A56),
    outline = SolarBase01, outlineVariant = Color(0xFF1A4550), surfaceTint = SolarBlue
)

// Nord
private val Nord0 = Color(0xFF2E3440)
private val Nord1 = Color(0xFF3B4252)
private val Nord2 = Color(0xFF434C5E)
private val Nord3 = Color(0xFF4C566A)
private val Nord4 = Color(0xFFD8DEE9)
private val Nord5 = Color(0xFFE5E9F0)
private val Nord6 = Color(0xFFECEFF4)
private val Nord7 = Color(0xFF8FBCBB)
private val Nord8 = Color(0xFF88C0D0)
private val Nord9 = Color(0xFF81A1C1)
private val Nord10 = Color(0xFF5E81AC)
private val Nord11 = Color(0xFFBF616A)
private val Nord13 = Color(0xFFEBCB8B)
private val Nord14 = Color(0xFFA3BE8C)

private val NordLightColors = lightColorScheme(
    primary = Nord10, onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E3F5), onPrimaryContainer = Nord0,
    secondary = Nord9, onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E8F2), onSecondaryContainer = Nord0,
    tertiary = Nord7, onTertiary = Nord0,
    tertiaryContainer = Color(0xFFD9EFEE), onTertiaryContainer = Nord0,
    error = Nord11, onError = Color.White,
    errorContainer = Color(0xFFF5D6D9), onErrorContainer = Nord0,
    background = Nord6, onBackground = Nord0,
    surface = Nord6, onSurface = Nord0,
    surfaceVariant = Nord5, onSurfaceVariant = Nord3,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Nord6,
    surfaceContainer = Nord5, surfaceContainerHigh = Nord4,
    surfaceContainerHighest = Color(0xFFC9D1DE),
    outline = Nord3, outlineVariant = Color(0xFFC9D1DE), surfaceTint = Nord10
)

private val NordDarkColors = darkColorScheme(
    primary = Nord8, onPrimary = Nord0,
    primaryContainer = Nord10, onPrimaryContainer = Nord6,
    secondary = Nord9, onSecondary = Nord0,
    secondaryContainer = Nord2, onSecondaryContainer = Nord4,
    tertiary = Nord7, onTertiary = Nord0,
    tertiaryContainer = Nord1, onTertiaryContainer = Nord4,
    error = Nord11, onError = Nord0,
    errorContainer = Color(0xFF5A2A30), onErrorContainer = Nord4,
    background = Nord0, onBackground = Nord4,
    surface = Nord0, onSurface = Nord4,
    surfaceVariant = Nord1, onSurfaceVariant = Nord4,
    surfaceContainerLowest = Color(0xFF242933), surfaceContainerLow = Nord0,
    surfaceContainer = Nord1, surfaceContainerHigh = Nord2,
    surfaceContainerHighest = Nord3,
    outline = Nord3, outlineVariant = Nord2, surfaceTint = Nord8
)

// Dracula
private val DracBg = Color(0xFF282A36)
private val DracCurrent = Color(0xFF44475A)
private val DracFg = Color(0xFFF8F8F2)
private val DracComment = Color(0xFF6272A4)
private val DracCyan = Color(0xFF8BE9FD)
private val DracGreen = Color(0xFF50FA7B)
private val DracOrange = Color(0xFFFFB86C)
private val DracPink = Color(0xFFFF79C6)
private val DracPurple = Color(0xFFBD93F9)
private val DracRed = Color(0xFFFF5555)
private val DracYellow = Color(0xFFF1FA8C)

private val DraculaLightColors = lightColorScheme(
    primary = Color(0xFF7C5CBF), onPrimary = Color.White,
    primaryContainer = Color(0xFFE8DEFF), onPrimaryContainer = Color(0xFF2A1A4A),
    secondary = Color(0xFFC44E99), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD6EC), onSecondaryContainer = Color(0xFF3A1530),
    tertiary = Color(0xFF00838F), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB2EBF2), onTertiaryContainer = Color(0xFF002F34),
    error = Color(0xFFC62828), onError = Color.White,
    errorContainer = Color(0xFFFFCDD2), onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7F5FB), onBackground = Color(0xFF1E1F29),
    surface = Color(0xFFF7F5FB), onSurface = Color(0xFF1E1F29),
    surfaceVariant = Color(0xFFE8E4F0), onSurfaceVariant = Color(0xFF4A4760),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF7F5FB),
    surfaceContainer = Color(0xFFEDE9F5), surfaceContainerHigh = Color(0xFFE2DCEF),
    surfaceContainerHighest = Color(0xFFD6CFE8),
    outline = Color(0xFF7A7590), outlineVariant = Color(0xFFD6CFE8), surfaceTint = Color(0xFF7C5CBF)
)

private val DraculaDarkColors = darkColorScheme(
    primary = DracPurple, onPrimary = DracBg,
    primaryContainer = Color(0xFF5A3F8C), onPrimaryContainer = DracFg,
    secondary = DracPink, onSecondary = DracBg,
    secondaryContainer = Color(0xFF7A3A60), onSecondaryContainer = DracFg,
    tertiary = DracCyan, onTertiary = DracBg,
    tertiaryContainer = Color(0xFF2A6A75), onTertiaryContainer = DracFg,
    error = DracRed, onError = DracBg,
    errorContainer = Color(0xFF7A2222), onErrorContainer = DracFg,
    background = DracBg, onBackground = DracFg,
    surface = DracBg, onSurface = DracFg,
    surfaceVariant = DracCurrent, onSurfaceVariant = DracComment,
    surfaceContainerLowest = Color(0xFF1E1F29), surfaceContainerLow = DracBg,
    surfaceContainer = DracCurrent, surfaceContainerHigh = Color(0xFF505368),
    surfaceContainerHighest = Color(0xFF5C5F75),
    outline = DracComment, outlineVariant = Color(0xFF3A3C4E), surfaceTint = DracPurple
)

// Catppuccin Latte / Mocha
private val CatLatteBase = Color(0xFFEFF1F5)
private val CatLatteText = Color(0xFF4C4F69)
private val CatLatteBlue = Color(0xFF1E66F5)
private val CatLatteMauve = Color(0xFF8839EF)
private val CatLatteRed = Color(0xFFD20F39)
private val CatLatteSurface = Color(0xFFCCD0DA)
private val CatMochaBase = Color(0xFF1E1E2E)
private val CatMochaText = Color(0xFFCDD6F4)
private val CatMochaBlue = Color(0xFF89B4FA)
private val CatMochaMauve = Color(0xFFCBA6F7)
private val CatMochaRed = Color(0xFFF38BA8)
private val CatMochaSurface = Color(0xFF313244)
private val CatMochaOverlay = Color(0xFF45475A)

private val CatppuccinLightColors = lightColorScheme(
    primary = CatLatteBlue, onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF), onPrimaryContainer = Color(0xFF001A41),
    secondary = CatLatteMauve, onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEDCFF), onSecondaryContainer = Color(0xFF2A0054),
    tertiary = Color(0xFF179299), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC5F0F2), onTertiaryContainer = Color(0xFF002022),
    error = CatLatteRed, onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    background = CatLatteBase, onBackground = CatLatteText,
    surface = CatLatteBase, onSurface = CatLatteText,
    surfaceVariant = Color(0xFFE6E9EF), onSurfaceVariant = Color(0xFF5C5F77),
    surfaceContainerLowest = Color.White, surfaceContainerLow = CatLatteBase,
    surfaceContainer = Color(0xFFE6E9EF), surfaceContainerHigh = CatLatteSurface,
    surfaceContainerHighest = Color(0xFFBCC0CC),
    outline = Color(0xFF8C8FA1), outlineVariant = CatLatteSurface, surfaceTint = CatLatteBlue
)

private val CatppuccinDarkColors = darkColorScheme(
    primary = CatMochaBlue, onPrimary = Color(0xFF0B2545),
    primaryContainer = Color(0xFF3B5F8F), onPrimaryContainer = CatMochaText,
    secondary = CatMochaMauve, onSecondary = Color(0xFF2A1A40),
    secondaryContainer = Color(0xFF5A4080), onSecondaryContainer = CatMochaText,
    tertiary = Color(0xFF94E2D5), onTertiary = Color(0xFF003733),
    tertiaryContainer = Color(0xFF2A5A55), onTertiaryContainer = CatMochaText,
    error = CatMochaRed, onError = Color(0xFF490015),
    errorContainer = Color(0xFF7A3040), onErrorContainer = CatMochaText,
    background = CatMochaBase, onBackground = CatMochaText,
    surface = CatMochaBase, onSurface = CatMochaText,
    surfaceVariant = CatMochaSurface, onSurfaceVariant = Color(0xFFA6ADC8),
    surfaceContainerLowest = Color(0xFF11111B), surfaceContainerLow = CatMochaBase,
    surfaceContainer = CatMochaSurface, surfaceContainerHigh = CatMochaOverlay,
    surfaceContainerHighest = Color(0xFF585B70),
    outline = Color(0xFF6C7086), outlineVariant = CatMochaOverlay, surfaceTint = CatMochaBlue
)

// Gruvbox
private val GruvDarkBg = Color(0xFF282828)
private val GruvDarkFg = Color(0xFFEBDBB2)
private val GruvLightBg = Color(0xFFFBF1C7)
private val GruvLightFg = Color(0xFF3C3836)
private val GruvBlue = Color(0xFF458588)
private val GruvAqua = Color(0xFF689D6A)
private val GruvOrange = Color(0xFFD65D0E)
private val GruvRed = Color(0xFFCC241D)
private val GruvYellow = Color(0xFFD79921)
private val GruvPurple = Color(0xFFB16286)

private val GruvboxLightColors = lightColorScheme(
    primary = GruvBlue, onPrimary = Color.White,
    primaryContainer = Color(0xFFD0E8E9), onPrimaryContainer = Color(0xFF0F2A2B),
    secondary = GruvAqua, onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8EED9), onSecondaryContainer = Color(0xFF1A331B),
    tertiary = GruvOrange, onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0C8), onTertiaryContainer = Color(0xFF3A1A00),
    error = GruvRed, onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    background = GruvLightBg, onBackground = GruvLightFg,
    surface = GruvLightBg, onSurface = GruvLightFg,
    surfaceVariant = Color(0xFFEBDBB2), onSurfaceVariant = Color(0xFF504945),
    surfaceContainerLowest = Color(0xFFFFF8E1), surfaceContainerLow = GruvLightBg,
    surfaceContainer = Color(0xFFF2E5BC), surfaceContainerHigh = Color(0xFFEBDBB2),
    surfaceContainerHighest = Color(0xFFD5C4A1),
    outline = Color(0xFF7C6F64), outlineVariant = Color(0xFFD5C4A1), surfaceTint = GruvBlue
)

private val GruvboxDarkColors = darkColorScheme(
    primary = Color(0xFF83A598), onPrimary = GruvDarkBg,
    primaryContainer = Color(0xFF2A4A4C), onPrimaryContainer = GruvDarkFg,
    secondary = Color(0xFF8EC07C), onSecondary = GruvDarkBg,
    secondaryContainer = Color(0xFF3A5A3C), onSecondaryContainer = GruvDarkFg,
    tertiary = Color(0xFFFE8019), onTertiary = GruvDarkBg,
    tertiaryContainer = Color(0xFF6A3A10), onTertiaryContainer = GruvDarkFg,
    error = Color(0xFFFB4934), onError = GruvDarkBg,
    errorContainer = Color(0xFF7A2018), onErrorContainer = GruvDarkFg,
    background = GruvDarkBg, onBackground = GruvDarkFg,
    surface = GruvDarkBg, onSurface = GruvDarkFg,
    surfaceVariant = Color(0xFF3C3836), onSurfaceVariant = Color(0xFFA89984),
    surfaceContainerLowest = Color(0xFF1D2021), surfaceContainerLow = GruvDarkBg,
    surfaceContainer = Color(0xFF3C3836), surfaceContainerHigh = Color(0xFF504945),
    surfaceContainerHighest = Color(0xFF665C54),
    outline = Color(0xFF928374), outlineVariant = Color(0xFF504945), surfaceTint = Color(0xFF83A598)
)

// Tokyo Night
private val TnBg = Color(0xFF1A1B26)
private val TnBgDark = Color(0xFF16161E)
private val TnFg = Color(0xFFA9B1D6)
private val TnBlue = Color(0xFF7AA2F7)
private val TnCyan = Color(0xFF7DCFFF)
private val TnPurple = Color(0xFFBB9AF7)
private val TnRed = Color(0xFFF7768E)
private val TnGreen = Color(0xFF9ECE6A)
private val TnComment = Color(0xFF565F89)

private val TokyoNightLightColors = lightColorScheme(
    primary = Color(0xFF2E7DE9), onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF), onPrimaryContainer = Color(0xFF001A41),
    secondary = Color(0xFF9854F1), onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEDCFF), onSecondaryContainer = Color(0xFF2A0054),
    tertiary = Color(0xFF007197), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB8EAFF), onTertiaryContainer = Color(0xFF001F2A),
    error = Color(0xFFF52A65), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    background = Color(0xFFE1E2E7), onBackground = Color(0xFF3760BF),
    surface = Color(0xFFE1E2E7), onSurface = Color(0xFF3760BF),
    surfaceVariant = Color(0xFFC4C8DA), onSurfaceVariant = Color(0xFF565A6E),
    surfaceContainerLowest = Color(0xFFD5D6DB), surfaceContainerLow = Color(0xFFE1E2E7),
    surfaceContainer = Color(0xFFC4C8DA), surfaceContainerHigh = Color(0xFFB4B8CB),
    surfaceContainerHighest = Color(0xFFA4A8BC),
    outline = Color(0xFF6B7089), outlineVariant = Color(0xFFB4B8CB), surfaceTint = Color(0xFF2E7DE9)
)

private val TokyoNightDarkColors = darkColorScheme(
    primary = TnBlue, onPrimary = TnBgDark,
    primaryContainer = Color(0xFF2A4A8C), onPrimaryContainer = TnFg,
    secondary = TnPurple, onSecondary = TnBgDark,
    secondaryContainer = Color(0xFF5A3A8C), onSecondaryContainer = TnFg,
    tertiary = TnCyan, onTertiary = TnBgDark,
    tertiaryContainer = Color(0xFF2A5A75), onTertiaryContainer = TnFg,
    error = TnRed, onError = TnBgDark,
    errorContainer = Color(0xFF7A3040), onErrorContainer = TnFg,
    background = TnBg, onBackground = TnFg,
    surface = TnBg, onSurface = TnFg,
    surfaceVariant = Color(0xFF24283B), onSurfaceVariant = TnComment,
    surfaceContainerLowest = TnBgDark, surfaceContainerLow = TnBg,
    surfaceContainer = Color(0xFF24283B), surfaceContainerHigh = Color(0xFF2F334D),
    surfaceContainerHighest = Color(0xFF3B4261),
    outline = TnComment, outlineVariant = Color(0xFF2F334D), surfaceTint = TnBlue
)

// One Dark / One Light
private val OdBg = Color(0xFF282C34)
private val OdFg = Color(0xFFABB2BF)
private val OdBlue = Color(0xFF61AFEF)
private val OdPurple = Color(0xFFC678DD)
private val OdCyan = Color(0xFF56B6C2)
private val OdRed = Color(0xFFE06C75)
private val OdGreen = Color(0xFF98C379)
private val OdGutter = Color(0xFF21252B)

private val OneDarkLightColors = lightColorScheme(
    primary = Color(0xFF4078F2), onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF), onPrimaryContainer = Color(0xFF001A41),
    secondary = Color(0xFFA626A4), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD6F5), onSecondaryContainer = Color(0xFF3A0038),
    tertiary = Color(0xFF0184BC), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB8EAFF), onTertiaryContainer = Color(0xFF001F2A),
    error = Color(0xFFE45649), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFAFAFA), onBackground = Color(0xFF383A42),
    surface = Color(0xFFFAFAFA), onSurface = Color(0xFF383A42),
    surfaceVariant = Color(0xFFE5E5E6), onSurfaceVariant = Color(0xFF696C77),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFE5E5E6), surfaceContainerHigh = Color(0xFFD4D4D5),
    surfaceContainerHighest = Color(0xFFC3C4C5),
    outline = Color(0xFF9D9D9F), outlineVariant = Color(0xFFD4D4D5), surfaceTint = Color(0xFF4078F2)
)

private val OneDarkDarkColors = darkColorScheme(
    primary = OdBlue, onPrimary = OdBg,
    primaryContainer = Color(0xFF2A5A8C), onPrimaryContainer = OdFg,
    secondary = OdPurple, onSecondary = OdBg,
    secondaryContainer = Color(0xFF5A3A6C), onSecondaryContainer = OdFg,
    tertiary = OdCyan, onTertiary = OdBg,
    tertiaryContainer = Color(0xFF2A5A60), onTertiaryContainer = OdFg,
    error = OdRed, onError = OdBg,
    errorContainer = Color(0xFF7A3040), onErrorContainer = OdFg,
    background = OdBg, onBackground = OdFg,
    surface = OdBg, onSurface = OdFg,
    surfaceVariant = Color(0xFF3E4451), onSurfaceVariant = Color(0xFF7F848E),
    surfaceContainerLowest = OdGutter, surfaceContainerLow = OdBg,
    surfaceContainer = Color(0xFF3E4451), surfaceContainerHigh = Color(0xFF4B5263),
    surfaceContainerHighest = Color(0xFF5C6370),
    outline = Color(0xFF7F848E), outlineVariant = Color(0xFF3E4451), surfaceTint = OdBlue
)



/** Expands a compact [NamedPalette] into a full Material 3 colour scheme. */
private fun namedScheme(p: NamedPalette, dark: Boolean): ColorScheme {
    // Contrast-aware ink on accent fills (light themes often use mid/light primaries).
    fun onForAccent(accent: Color): Color {
        val r = accent.red
        val g = accent.green
        val b = accent.blue
        fun lin(c: Float) = if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).let { it * it * it }
        val y = 0.2126f * lin(r) + 0.7152f * lin(g) + 0.0722f * lin(b)
        return if (y > 0.55f) Color(0xFF1B1B1B) else Color.White
    }
    val onPrimary = onForAccent(p.primary)
    val onSecondary = onForAccent(p.secondary)
    val onTertiary = onForAccent(p.tertiary)
    val onError = onForAccent(p.error)
    // Stronger container tint in light mode so named themes stay recognisable on white-ish surfaces.
    fun tint(accent: Color) = lerp(p.background, accent, if (dark) 0.28f else 0.22f)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.primary, onPrimary = onPrimary,
        primaryContainer = tint(p.primary), onPrimaryContainer = p.foreground,
        secondary = p.secondary, onSecondary = onSecondary,
        secondaryContainer = tint(p.secondary), onSecondaryContainer = p.foreground,
        tertiary = p.tertiary, onTertiary = onTertiary,
        tertiaryContainer = tint(p.tertiary), onTertiaryContainer = p.foreground,
        error = p.error, onError = onError,
        errorContainer = tint(p.error), onErrorContainer = p.foreground,
        background = p.background, onBackground = p.foreground,
        surface = p.background, onSurface = p.foreground,
        surfaceVariant = p.container, onSurfaceVariant = p.muted,
        surfaceContainerLowest = p.background,
        surfaceContainerLow = lerp(p.background, p.container, 0.5f),
        surfaceContainer = p.container,
        surfaceContainerHigh = p.containerHigh,
        surfaceContainerHighest = p.containerHigh,
        outline = p.outline, outlineVariant = p.containerHigh, surfaceTint = p.primary
    )
}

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

/** Chrome OS / Chromebook / Googlebook — tighter radii for denser chrome controls. */
private val ChromeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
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
     * App color style: ACCENT (Material You), AMOLED (true black), BLUE, or any named palette.
     * Pass the persisted [com.quickgit.app.data.ColorStyle] name or use convenience flags.
     */
    colorStyle: String = "ACCENT",
    /** @deprecated Prefer [colorStyle] = "AMOLED". Kept for call-site compatibility. */
    amoled: Boolean = false,
    /**
     * When true (Chromebook mode layout, or hardware Chromebook/Googlebook), use
     * Chrome-density shapes so buttons, chips, and fields match the shell chrome.
     */
    chromeUi: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val chromebook = context.isChromebookDevice()
    val useChromeShapes = chromebook || chromeUi
    val style = when {
        amoled -> "AMOLED"
        else -> colorStyle.uppercase()
    }
    val effectiveDark = if (style == "AMOLED") true else darkTheme
    // Prefer explicit light/dark pair for each named theme; force dark for AMOLED.
    val colorScheme = when (style) {
        "AMOLED" -> if (chromebook) ChromeAmoledColors else AmoledColors
        "BLUE" -> if (darkTheme) BlueDarkColors else BlueLightColors
        "SOLARIZED" -> if (darkTheme) SolarizedDarkColors else SolarizedLightColors
        "NORD" -> if (darkTheme) NordDarkColors else NordLightColors
        "DRACULA" -> if (darkTheme) DraculaDarkColors else DraculaLightColors
        "CATPPUCCIN" -> if (darkTheme) CatppuccinDarkColors else CatppuccinLightColors
        "GRUVBOX" -> if (darkTheme) GruvboxDarkColors else GruvboxLightColors
        "TOKYO_NIGHT" -> if (darkTheme) TokyoNightDarkColors else TokyoNightLightColors
        "ONE_DARK" -> if (darkTheme) OneDarkDarkColors else OneDarkLightColors
        // Table-driven themes (NamedPalettes.kt). Unknown names fall back to the accent scheme.
        else -> com.quickgit.chrome.theme.NamedPalettes[style]?.let { (dark, light) ->
            namedScheme(if (darkTheme) dark else light, darkTheme)
        } ?: when {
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
        shapes = if (useChromeShapes) ChromeShapes else ExpressiveShapes,
        content = content
    )
}
