package com.example.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.directory.marketplaceProvenance
import com.example.ui.theme.UslugiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Runs on SDK 34: Robolectric's SDK 36 sandbox needs Java 21. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class DirectoryComponentsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `a marketplace listing is labelled as a user listing`() {
        compose.setContent {
            UslugiTheme { ProvenanceCard(provenance = marketplaceProvenance(), dateLine = "Публикувана на 14 декември 2026") }
        }
        compose.onNodeWithText("Обява от потребител на УслугиБГ").assertExists()
        compose.onNodeWithText("Непроверено").assertExists()
        compose.onNodeWithText("Публикувана на 14 декември 2026").assertExists()
    }

    @Test
    fun `Varna quick picks offer Varna districts and no Sofia districts`() {
        var picked: String? = null
        compose.setContent {
            UslugiTheme { PlaceQuickPicks(selected = setOf("Варна"), anchor = "Варна", onPick = { picked = it }, tagPrefix = "t_") }
        }
        compose.onNodeWithTag("t_Варна").assertExists()
        compose.onNodeWithTag("t_София — Лозенец").assertDoesNotExist()
        compose.onNodeWithTag("t_София — Младост").assertDoesNotExist()
        compose.onNodeWithTag("t_Варна — Приморски").performClick()
        assertEquals("Варна — Приморски", picked)
    }

    @Test
    fun `dates are written out in Bulgarian`() {
        assertEquals("14 декември 2026", formatEpochDay(LocalDate.of(2026, 12, 14).toEpochDay()))
    }
}
