package com.quickgit.chrome

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One destination in the NEXT floating navigation bar. */
data class NextNavItem(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit
)

/** Shared geometry for every NEXT floating bar (app destinations + repo sections). */
object NextFloatingNavMetrics {
    val MaxBarWidth = 560.dp
    val OuterHorizontalPadding = 28.dp
    val OuterVerticalPadding = 6.dp
    val ItemVerticalPadding = 3.dp
    val ItemHorizontalPadding = 1.dp
    val IconSize = 20.dp
    val CornerRadius = 22.dp
}

/**
 * NEXT mode floating bottom navigation — one implementation for Android large phones
 * and tablets (app destinations + repo section tabs) and desktop NEXT mode (app
 * destinations on the home list; repo sections when a repo is open).
 *
 * Material 3 pill with equal-weight items so every destination stays on-screen without
 * scrolling. Platform differences are parameters rather than forks:
 *
 * @param accent colour for the selected item (each host passes its theme's green).
 * @param useBlur Android 12+ only. Blur here only softens the bar's own tint layer, so
 *   hosts that can't blur just get a slightly more opaque surface.
 * @param maxBarWidth 560dp suits 5–6 phone/tablet items; desktop app destinations may pass more.
 * @param insets system-bar padding applied outside the bar (Android navigation bar).
 */
@Composable
fun NextFloatingNavBar(
    items: List<NextNavItem>,
    accent: Color,
    modifier: Modifier = Modifier,
    useBlur: Boolean = false,
    /** Kept for API compatibility; ignored — all NEXT bars share [NextFloatingNavMetrics.MaxBarWidth]. */
    maxBarWidth: Dp = NextFloatingNavMetrics.MaxBarWidth,
    insets: PaddingValues = PaddingValues(0.dp)
) {
    val shape = RoundedCornerShape(NextFloatingNavMetrics.CornerRadius)
    // Single fixed max width so app nav and repo-section bars always match end-to-end.
    val barMax = NextFloatingNavMetrics.MaxBarWidth

    // Fixed bar width on every host: min(560dp, available after outer padding).
    // Avoid fillMaxWidth(fraction) so app nav and repo-section pills always match.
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
                // BoxScope.matchParentSize() sizes to this Box after the Surface measures —
                // do not use fillMaxSize() here: under BottomCenter alignment the max height
                // is the full screen and the bar becomes a full-height panel.
                Box(
                    Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
                        .blur(20.dp)
                )
            }
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                    alpha = if (useBlur) 0.78f else 0.96f
                ),
                tonalElevation = 4.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        NextNavBarItem(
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

@Composable
private fun NextNavBarItem(
    item: NextNavItem,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val selectedBg = if (item.selected) accent.copy(alpha = 0.2f) else Color.Transparent
    val contentColor = if (item.selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
    // Labels are single-line under a 20dp icon, so long names are shortened.
    val shortLabel = when (item.label) {
        "Credentials" -> "Creds"
        // Keep full common labels; take(6) was clipping "Releases" → "Releas"
        "Profiles", "Settings", "Browse", "Search", "Repos", "Clone", "Users", "Logs",
        "Creds", "Changes", "Files", "Branches", "Issues", "PRs", "Actions", "Releases", "Wiki" -> item.label
        else -> item.label.take(8)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(selectedBg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = item.onClick
            )
            // Matches RepoDetailBottomBar item padding exactly.
            .padding(vertical = 3.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            item.icon,
            contentDescription = item.label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            shortLabel,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
            fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
