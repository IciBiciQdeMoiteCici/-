package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.location.BulgarianLocations

/** How many district chips to show before "Още райони" sends people to the full picker. */
private const val MAX_DISTRICT_CHIPS = 8

/**
 * Quick place chips built around [anchor], the place the person has chosen (or their profile
 * place). The first row holds [leadingAreas] and city-level places near the anchor; when the
 * anchor's city has districts, a second row lets them narrow down to one. Another city's
 * districts never appear here.
 *
 * Tags: every chip is tagged [tagPrefix] + its stored label, for example "onboarding_city_Варна".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceQuickPicks(
    selected: Set<String>,
    anchor: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    leadingAreas: List<String> = emptyList(),
    tagPrefix: String = "place_chip_",
    multiSelect: Boolean = false,
    onMore: (() -> Unit)? = null
) {
    val anchorCity = remember(anchor) {
        BulgarianLocations.cityOf(anchor).ifEmpty { anchor.trim().takeUnless { BulgarianLocations.isArea(it) }.orEmpty() }
    }
    val cities = remember(anchorCity) { BulgarianLocations.quickCities(anchorCity) }
    val subAreas = remember(anchorCity) { BulgarianLocations.subAreasOf(anchorCity) }
    val visibleSubAreas = remember(subAreas, selected) {
        val first = subAreas.take(MAX_DISTRICT_CHIPS)
        first + subAreas.drop(MAX_DISTRICT_CHIPS).filter { it in selected }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (leadingAreas + cities).distinct().forEach { label ->
                val isSelected = label in selected
                AppFilterChip(
                    selected = isSelected,
                    onClick = { onPick(label) },
                    label = label,
                    leadingIcon = when {
                        isSelected -> Icons.Rounded.Check
                        BulgarianLocations.isArea(label) -> Icons.Rounded.Public
                        else -> null
                    },
                    modifier = Modifier.testTag(tagPrefix + label)
                )
            }
        }
        if (visibleSubAreas.isNotEmpty()) {
            Text(
                text = if (multiSelect) {
                    "Райони ${BulgarianLocations.inPlace(anchorCity)}"
                } else {
                    "Район ${BulgarianLocations.inPlace(anchorCity)} (по желание)"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleSubAreas.forEach { label ->
                    val isSelected = label in selected
                    AppFilterChip(
                        selected = isSelected,
                        onClick = { onPick(label) },
                        label = BulgarianLocations.shortName(label),
                        leadingIcon = if (isSelected) Icons.Rounded.Check else null,
                        modifier = Modifier.testTag(tagPrefix + label)
                    )
                }
                if (onMore != null && subAreas.size > visibleSubAreas.size) {
                    AppFilterChip(
                        selected = false,
                        onClick = onMore,
                        label = "Още райони",
                        trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        modifier = Modifier.testTag(tagPrefix + "more")
                    )
                }
            }
        }
    }
}
