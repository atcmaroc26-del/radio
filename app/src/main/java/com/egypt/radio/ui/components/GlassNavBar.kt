package com.egypt.radio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class GlassNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Bottom navigation.
 *
 * Deliberately conventional rather than floating: a full-width bar that meets
 * the system gesture inset, with a hairline top divider, so it reads as
 * chrome and not as a card. The selected tab gets a small accent capsule
 * behind the icon plus a bolder label - motion is short and damped so it
 * feels snappy rather than bouncy.
 */
@Composable
fun GlassNavBar(
    items: List<GlassNavItem>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // The bar lives in the Scaffold's bottomBar slot, so it owns the inset.
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 14.dp, end = 14.dp, top = 8.dp)
    ) {
        // Floating olive pill, like the reference's nav card - not an
        // edge-to-edge system bar.
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                NavTab(
                    item = item,
                    selected = item.route == selectedRoute,
                    accent = accent,
                    onClick = { onSelect(item.route) }
                )
            }
        }
        }
        Box(Modifier.height(navInset + 8.dp))
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavTab(
    item: GlassNavItem,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    // Colour and the capsule fade together; size changes are sub-pixel and
    // therefore skipped to avoid layout jitter between tabs.
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            accent
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
        },
        animationSpec = tween(180),
        label = "nav_color"
    )
    val capsuleColor by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = tween(180),
        label = "nav_capsule"
    )
    val iconLift by animateDpAsState(
        targetValue = if (selected) (-1).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
        label = "nav_lift"
    )

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Selected tab is a solid lime pill with a dark glyph - the same
            // "one filled control" language as the player's play button.
            Box(
                modifier = Modifier
                    .size(width = 46.dp, height = 28.dp)
                    .clip(CircleShape)
                    .background(capsuleColor)
            )
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                modifier = Modifier
                    .offset(y = iconLift)
                    .size(22.dp),
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else contentColor
            )
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
