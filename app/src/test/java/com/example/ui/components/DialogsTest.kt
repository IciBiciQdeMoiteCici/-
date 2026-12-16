package com.example.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.theme.UslugiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs on SDK 34: Robolectric's SDK 36 sandbox needs Java 21.
 *
 * Dialogs that contain a text field (the review dialog, for one) are not covered here: under
 * Robolectric a Compose text field inside a dialog window never reaches idle, even a bare one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class DialogsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `photo viewer steps through photos with buttons`() {
        compose.setContent {
            UslugiTheme {
                PhotoViewerDialog(images = listOf("first", "second"), startIndex = 0, onDismiss = {})
            }
        }

        compose.onNodeWithText("1 / 2").assertExists()
        compose.onNodeWithTag("photo_viewer_prev").assertIsNotEnabled()
        compose.onNodeWithTag("photo_viewer_next").assertIsEnabled().performClick()
        compose.onNodeWithText("2 / 2").assertExists()
        compose.onNodeWithTag("photo_viewer_next").assertIsNotEnabled()
        compose.onNodeWithTag("photo_viewer_prev").performClick()
        compose.onNodeWithText("1 / 2").assertExists()
    }
}
