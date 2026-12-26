package com.quickgit.chrome

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One destination in the Material (formerly NEXT) floating navigation bar. */
data class NextNavItem(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

/** Alias for the renamed Material mode catalogue. */
typealias MaterialNavItem = NextNavItem

/**
 * Geometry for Material mode floating nav — Material 3 Expressive:
 * larger corner radius, roomier hit targets, active pill indicator under the icon.
 */
object NextFloatingNavMetrics {
    val MaxBarWidth = 580.dp
    val OuterHorizontalPadding = 20.dp
    val OuterVerticalPadding = 8.dp
    val ItemVerticalPadding = 6.dp
    val ItemHorizontalPadding = 2.dp
    val IconSize = 24.dp
    val CornerRadius = 28.dp
    val ActivePillHeight = 32.dp
    val ActivePillWidth = 56.dp
}

typealias MaterialFloatingNavMetrics = NextFloatingNavMetrics

/**
 * Material mode floating bottom navigation (formerly NEXT mode).
 * Material 3 Expressive redesign: soft elevated capsule, 24dp icons,
 * active tonal pill behind the selected icon, roomier spacing.
 *
 * Shared by Android large phones/tablets and desktop Material mode.
 */
@Composable
fun NextFloatingNavBar(
    items: List<NextNavItem>,
    accent: Color,
    modifier: Modifier = Modifier,
    useBlur: Boolean = false,
    maxBarWidth: Dp = NextFloatingNavMetrics.MaxBarWidth,
    insets: PaddingValues = PaddingValues(0.dp)
) {
    val shape = RoundedCornerShape(NextFloatingNavMetrics.CornerRadius)
    val barMax = maxBarWidth.coerceAtMost(NextFloatingNavMetrics.MaxBarWidth)
    val scheme = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(insets)
            .padding(
                horizontal = NextFloatingNavMetrics.OuterHorizontalPadding,
                vertical = NextFloatingNavMetrics.OuterVerticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        val barWidth = barMax.coerceAtMost(maxWidth)
        Box(
            Modifier
                .width(barWidth)
                .clip(shape)
        ) {
            if (useBlur) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(scheme.surfaceContainerHighest.copy(alpha = 0.5f))
                        .blur(24.dp)
                )
            }
            Surface(
                shape = shape,
                color = scheme.surfaceContainerHighest.copy(
                    alpha = if (useBlur) 0.82f else 0.97f
                ),
                tonalElevation = 3.dp,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        MaterialNavBarItem(
                            item = item,
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/** Preferred name for hosts that already know the mode as Material. */
@Composable
fun MaterialFloatingNavBar(
    items: List<NextNavItem>,
    accent: Color,
    modifier: Modifier = Modifier,
    useBlur: Boolean = false,
    maxBarWidth: Dp = NextFloatingNavMetrics.MaxBarWidth,
    insets: PaddingValues = PaddingValues(0.dp)
) = NextFloatingNavBar(items, accent, modifier, useBlur, maxBarWidth, insets)

@Composable
private fun MaterialNavBarItem(
    item: NextNavItem,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val contentColor by animateColorAsState(
        if (item.selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "navContent"
    )
    val pillWidth by animateDpAsState(
        if (item.selected) NextFloatingNavMetrics.ActivePillWidth else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillWidth"
    )
    val shortLabel = when (item.label) {
        "Credentials" -> "Creds"
        "Profiles", "Settings", "Browse", "Search", "Repos", "Clone", "Users", "Logs",
        "Creds", "Changes", "Files", "Branches", "Issues", "PRs", "Actions", "Releases", "Wiki" -> item.label
        else -> item.label.take(8)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = item.onClick
            )
            .padding(
                vertical = NextFloatingNavMetrics.ItemVerticalPadding,
                horizontal = NextFloatingNavMetrics.ItemHorizontalPadding
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(NextFloatingNavMetrics.ActivePillHeight)
                .widthIn(min = NextFloatingNavMetrics.ActivePillHeight)
        ) {
            // M3E active indicator: horizontal tonal pill behind the icon
            Box(
                Modifier
                    .height(NextFloatingNavMetrics.ActivePillHeight)
                    .width(pillWidth)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = if (item.selected) 0.18f else 0f))
            )
            Icon(
                item.icon,
                contentDescription = item.label,
                tint = contentColor,
                modifier = Modifier.size(NextFloatingNavMetrics.IconSize)
            )
        }
        Text(
            shortLabel,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
            fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
