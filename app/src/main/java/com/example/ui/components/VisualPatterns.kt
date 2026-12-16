package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Radius
import com.example.ui.theme.extended

/*
 * Skeleton placeholders. Each mirrors the real layout it stands in for, so content lands where
 * the eye already is.
 */

@Composable
private fun SkeletonSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Зареждане" },
        shape = RoundedCornerShape(Radius.lg),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder)
    ) {
        content()
    }
}

/** Placeholder for a banner-sized block (promo, profile header). */
@Composable
fun HeroSkeletonCard(modifier: Modifier = Modifier) {
    SkeletonSurface(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            SkeletonBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                shape = RoundedCornerShape(Radius.md)
            )
            Spacer(modifier = Modifier.height(14.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.62f).height(18.dp))
            Spacer(modifier = Modifier.height(8.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.84f).height(12.dp))
        }
    }
}

/** Placeholder for a thumbnail row (requests, compact lists). */
@Composable
fun CompactRowSkeleton(modifier: Modifier = Modifier) {
    SkeletonSurface(modifier = modifier) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonBlock(modifier = Modifier.size(72.dp), shape = RoundedCornerShape(Radius.sm))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.86f).height(14.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.5f).height(11.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.3f).height(14.dp))
            }
        }
    }
}

/** Placeholder matching [ServiceListingCard]. */
@Composable
fun ListingCardSkeleton(modifier: Modifier = Modifier) {
    SkeletonSurface(modifier = modifier) {
        Column {
            SkeletonBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                shape = RoundedCornerShape(topStart = Radius.lg, topEnd = Radius.lg)
            )
            Column(modifier = Modifier.padding(16.dp)) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.42f).height(11.dp))
                Spacer(modifier = Modifier.height(10.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.88f).height(16.dp))
                Spacer(modifier = Modifier.height(8.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.7f).height(12.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonBlock(modifier = Modifier.size(34.dp), shape = CircleShape)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.5f).height(12.dp))
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.32f).height(10.dp))
                    }
                    SkeletonBlock(modifier = Modifier.width(64.dp).height(18.dp))
                }
            }
        }
    }
}

/** Placeholder for chat, order and notification rows. */
@Composable
fun CompactListItemSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .semantics { contentDescription = "Зареждане" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkeletonBlock(modifier = Modifier.size(48.dp), shape = CircleShape)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.55f).height(13.dp))
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.8f).height(11.dp))
        }
    }
}

/** Box that centres a skeleton group with the standard screen padding. */
@Composable
fun SkeletonColumn(
    count: Int,
    modifier: Modifier = Modifier,
    item: @Composable () -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) { item() }
    }
}

@Composable
internal fun CenteredBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center, content = content)
}
