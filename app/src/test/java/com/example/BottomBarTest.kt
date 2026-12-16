package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.UslugiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Runs on SDK 34: Robolectric's SDK 36 sandbox needs Java 21. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class BottomBarTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `all five tab labels sit on one line`() {
        compose.setContent {
            UslugiTheme {
                AppBottomBar(currentRoute = "home", unreadMessagesCount = 2, onSelectTab = {})
            }
        }

        val labels = listOf("Начало", "Търсене", "Публикувай", "Съобщения", "Профил")
        val tops = labels.map { label ->
            label to compose.onNodeWithText(label, useUnmergedTree = true).getUnclippedBoundsInRoot().top
        }
        val expected = tops.first().second
        for ((label, top) in tops) {
            assertEquals("Top of the \"$label\" label (dp)", expected.value, top.value, 0.5f)
        }
    }
}
