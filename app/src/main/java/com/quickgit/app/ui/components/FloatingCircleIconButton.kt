package com.quickgit.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quickgit.chrome.LocalChromeShellActive
import com.quickgit.chrome.LocalMaterialModeActive
import com.quickgit.chrome.LocalClassicModeActive

/**
 * Top-bar action control.
 * - Chrome shell: flat 8dp tonal chip
 * - Material mode: M3 Expressive 16dp rounded tonal surface
 * - Classic: elevated circle
 */
@Composable
fun FloatingCircleIconButton(
    imageVector: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    enabled: Boolean = true
) {
    val chromeShell = LocalChromeShellActive.current
    val materialMode = LocalMaterialModeActive.current
    val classicMode = LocalClassicModeActive.current
    val shape = when {
        chromeShell -> RoundedCornerShape(8.dp)
        materialMode -> RoundedCornerShape(16.dp)
        classicMode -> RoundedCornerShape(4.dp) // A11-style squared chip
        else -> CircleShape
    }
    val tonal = when {
        chromeShell -> 0.dp
        materialMode -> 2.dp
        classicMode -> 1.dp
        else -> 3.dp
    }
    val shadow = when {
        chromeShell -> 0.dp
        materialMode -> 4.dp
        classicMode -> 2.dp
        else -> 6.dp
    }
    val color = when {
        chromeShell -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
        materialMode -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        classicMode -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        tonalElevation = tonal,
        shadowElevation = shadow,
        color = color,
        modifier = modifier.size(size).alpha(if (enabled) 1f else 0.45f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = when {
                    materialMode -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(if (materialMode) 24.dp else 22.dp)
            )
        }
    }
}
