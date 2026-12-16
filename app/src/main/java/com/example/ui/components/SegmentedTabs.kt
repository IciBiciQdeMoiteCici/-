package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius

data class SegmentItem(
    val label: String,
    val tag: String? = null,
    val icon: ImageVector? = null
)

/**
 * Pill-track tabs with a sliding white thumb. The row grows with the font scale; the thumb follows it.
 * Icons are dropped below 360dp so labels keep their room.
 */
@Composable
fun SegmentedTabs(
    items: List<SegmentItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val reduced = LocalReducedMotion.current
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val segment = (maxWidth - 8.dp) / items.size
        val showIcons = maxWidth >= 360.dp
        val thumbOffset by animateDpAsState(
            targetValue = segment * safeIndex,
            animationSpec = if (reduced) snap() else tween(Motion.STANDARD, easing = Motion.Standard),
            label = "segmented_tabs_thumb"
        )
        Surface(
            shape = RoundedCornerShape(Radius.md),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(4.dp)) {
                Box(modifier = Modifier.matchParentSize()) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                            .width(segment)
                            .fillMaxHeight()
                            .shadow(1.dp, RoundedCornerShape(Radius.sm))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(Radius.sm))
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ControlHeight.medium)
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == safeIndex
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = if (reduced) snap() else tween(Motion.FAST),
                            label = "segmented_tabs_fg_$index"
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ControlHeight.medium)
                                .clip(RoundedCornerShape(Radius.sm))
                                .selectable(
                                    selected = isSelected,
                                    onClick = { onSelect(index) },
                                    role = Role.Tab
                                )
                                .tagIf(item.tag)
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showIcons && item.icon != null) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
