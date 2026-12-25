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

/**
 * Single top-bar action/back control as a floating circular chip.
 * On Chromebook shell / Chrome mode, uses a flatter tonal chip so it matches
 * the Chrome OS toolbar controls instead of the elevated phone nav style.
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
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = if (chromeShell) RoundedCornerShape(8.dp) else CircleShape,
        tonalElevation = if (chromeShell) 0.dp else 3.dp,
        shadowElevation = if (chromeShell) 0.dp else 6.dp,
        color = if (chromeShell) {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
        },
        modifier = modifier.size(size).alpha(if (enabled) 1f else 0.45f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
