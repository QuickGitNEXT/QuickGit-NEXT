package com.quickgit.chrome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * True when Material Classic (A11) phone chrome is active —
 * Android 11-style bottom navigation, denser controls, restrained radii.
 */
val LocalClassicModeActive = staticCompositionLocalOf { false }

/** Android 11 / Material Design 2-inspired control metrics. */
object ClassicA11Metrics {
    val ButtonMinHeight = 40.dp
    val ButtonShape = RoundedCornerShape(4.dp)
    val ChipShape = RoundedCornerShape(8.dp)
    val BarHeight = 56.dp
    val IconSize = 24.dp
    val ContentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    val Elevation = 8.dp
}

/**
 * Fixed bottom navigation in the Android 11 style: elevated surface,
 * icon + label, selected uses primary colour, no floating capsule.
 */
@Composable
fun ClassicA11BottomNav(
    items: List<NextNavItem>,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    // Draw above the system navigation / gesture bar so tabs are never obscured.
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = scheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = ClassicA11Metrics.Elevation
    ) {
        Column {
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(ClassicA11Metrics.BarHeight)
                    .selectableGroup()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    ClassicA11NavItem(
                        item = item,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Content bottom inset: classic bar height + system navigation bar. */
@Composable
fun classicA11ContentBottomPadding(): androidx.compose.ui.unit.Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return ClassicA11Metrics.BarHeight + navBottom
}

@Composable
private fun ClassicA11NavItem(
    item: NextNavItem,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val color = if (item.selected) scheme.primary else scheme.onSurfaceVariant
    val shortLabel = when (item.label) {
        "Credentials" -> "Creds"
        else -> item.label.take(9)
    }
    Column(
        modifier = modifier
            .selectable(
                selected = item.selected,
                onClick = item.onClick,
                role = Role.Tab
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            item.icon,
            contentDescription = item.label,
            tint = color,
            modifier = Modifier.size(ClassicA11Metrics.IconSize)
        )
        Text(
            shortLabel,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun ClassicA11Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = ClassicA11Metrics.ButtonMinHeight),
        shape = ClassicA11Metrics.ButtonShape,
        contentPadding = ClassicA11Metrics.ContentPadding,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 4.dp),
        content = content
    )
}

@Composable
fun ClassicA11OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = ClassicA11Metrics.ButtonMinHeight),
        shape = ClassicA11Metrics.ButtonShape,
        contentPadding = ClassicA11Metrics.ContentPadding,
        content = content
    )
}

@Composable
fun ClassicA11TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = ClassicA11Metrics.ButtonMinHeight),
        shape = ClassicA11Metrics.ButtonShape,
        contentPadding = ClassicA11Metrics.ContentPadding,
        content = content
    )
}
