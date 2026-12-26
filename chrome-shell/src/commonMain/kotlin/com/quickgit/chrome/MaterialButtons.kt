package com.quickgit.chrome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * True when Material mode (formerly NEXT) is the active shell —
 * floating M3 Expressive nav, expressive shapes, tonal controls.
 * Hosts set this; screens can adapt menus/buttons without knowing the layout enum.
 */
val LocalMaterialModeActive = staticCompositionLocalOf { false }

/** M3 Expressive control metrics for Material mode. */
object MaterialControlMetrics {
    val ButtonMinHeight = 48.dp
    val IconButtonSize = 48.dp
    val IconSize = 24.dp
    val Shape = RoundedCornerShape(16.dp)
    val ShapePill = RoundedCornerShape(50)
    val ContentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    val MenuItemShape = RoundedCornerShape(12.dp)
}

@Composable
fun MaterialButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = MaterialControlMetrics.ButtonMinHeight),
        shape = MaterialControlMetrics.Shape,
        contentPadding = MaterialControlMetrics.ContentPadding,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 1.dp,
            pressedElevation = 0.dp
        ),
        content = content
    )
}

@Composable
fun MaterialTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = MaterialControlMetrics.ButtonMinHeight),
        shape = MaterialControlMetrics.Shape,
        contentPadding = MaterialControlMetrics.ContentPadding,
        content = content
    )
}

@Composable
fun MaterialOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = MaterialControlMetrics.ButtonMinHeight),
        shape = MaterialControlMetrics.Shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = MaterialControlMetrics.ContentPadding,
        content = content
    )
}

@Composable
fun MaterialTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = MaterialControlMetrics.ButtonMinHeight),
        shape = MaterialControlMetrics.Shape,
        contentPadding = MaterialControlMetrics.ContentPadding,
        content = content
    )
}

@Composable
fun MaterialIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(MaterialControlMetrics.IconButtonSize),
        colors = if (selected) {
            IconButtonDefaults.filledTonalIconButtonColors()
        } else {
            IconButtonDefaults.iconButtonColors()
        },
        content = content
    )
}

@Composable
fun MaterialToolbarIcon(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false
) {
    MaterialIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        selected = selected
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(MaterialControlMetrics.IconSize)
        )
    }
}
