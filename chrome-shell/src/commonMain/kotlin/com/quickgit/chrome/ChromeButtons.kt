package com.quickgit.chrome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Chrome OS / Chromebook-oriented control metrics.
 * Soft 8–12dp corners, flat elevation, readable min height — used on hardware
 * Chromebooks, Googlebooks, and Chromebook layout mode (Android + desktop).
 */
object ChromeControlMetrics {
    val ButtonShape: Shape = RoundedCornerShape(8.dp)
    val ChipShape: Shape = RoundedCornerShape(8.dp)
    val IconButtonShape: Shape = CircleShape
    val ButtonMinHeight = 36.dp
    val ButtonHorizontalPadding = 14.dp
    val ButtonVerticalPadding = 8.dp
    val ToolbarIconSize = 36.dp
    val ToolbarIconInner = 20.dp
}

/** Primary action — filled, flat, 8dp corners. */
@Composable
fun ChromeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = ChromeControlMetrics.ButtonMinHeight),
        enabled = enabled,
        shape = ChromeControlMetrics.ButtonShape,
        contentPadding = PaddingValues(
            horizontal = ChromeControlMetrics.ButtonHorizontalPadding,
            vertical = ChromeControlMetrics.ButtonVerticalPadding
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 1.dp
        ),
        content = content
    )
}

/** Secondary action — tonal fill, same chrome corners. */
@Composable
fun ChromeTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = ChromeControlMetrics.ButtonMinHeight),
        enabled = enabled,
        shape = ChromeControlMetrics.ButtonShape,
        contentPadding = PaddingValues(
            horizontal = ChromeControlMetrics.ButtonHorizontalPadding,
            vertical = ChromeControlMetrics.ButtonVerticalPadding
        ),
        content = content
    )
}

/** Outline action with a clearer border on light/dark chrome surfaces. */
@Composable
fun ChromeOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = ChromeControlMetrics.ButtonMinHeight),
        enabled = enabled,
        shape = ChromeControlMetrics.ButtonShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(
            horizontal = ChromeControlMetrics.ButtonHorizontalPadding,
            vertical = ChromeControlMetrics.ButtonVerticalPadding
        ),
        content = content
    )
}

@Composable
fun ChromeTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = ChromeControlMetrics.ButtonMinHeight),
        enabled = enabled,
        shape = ChromeControlMetrics.ButtonShape,
        content = content
    )
}

/**
 * Toolbar / header icon control — soft circular chip with tonal surface so
 * icons stay readable on Chrome tab strips (light grey or dark).
 */
@Composable
fun ChromeToolbarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = ChromeControlMetrics.ToolbarIconSize,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ChromeControlMetrics.IconButtonShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.size(size)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.size(size),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            content()
        }
    }
}

/** Convenience icon-only chrome toolbar button. */
@Composable
fun ChromeToolbarIconButton(
    imageVector: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = ChromeControlMetrics.ToolbarIconSize,
    iconSize: Dp = ChromeControlMetrics.ToolbarIconInner
) {
    ChromeToolbarIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = size
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize)
        )
    }
}
