package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.safety.ErasureStep
import com.example.ui.AccountDeletionState
import com.example.ui.rememberSignInNumber
import com.example.ui.theme.UslugiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Runs on SDK 34: Robolectric's SDK 36 sandbox needs Java 21. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class AccountDeletionScreensTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** What was pressed, in order. */
    private val pressed = mutableListOf<String>()

    private fun show(content: @Composable () -> Unit) = compose.setContent { UslugiTheme { content() } }

    private fun showPage(orders: Int = 0, state: AccountDeletionState.Idle = AccountDeletionState.Idle()) = show {
        AccountDeletionScreen("ivan@example.com", orders, state, onBack = { pressed += "back" }, onDelete = { pressed += "delete" })
    }

    private fun showProgress(state: AccountDeletionState) = show {
        AccountDeletionProgressScreen(
            state, onRetry = { pressed += "retry" }, onConfirmAgain = { pressed += "confirm" },
            onSignOut = { pressed += "sign out" }, onFinish = { pressed += "finish" }
        )
    }

    @Test
    fun `nothing can be deleted before the person ticks that it is final`() {
        showPage()
        compose.onNodeWithTag("directory_form_submit").assertIsNotEnabled()
        compose.onNodeWithTag("deletion_understood").performScrollTo().performClick()
        compose.onNodeWithTag("directory_form_submit").assertIsEnabled().performClick()
        assertEquals(listOf("delete"), pressed)
    }

    @Test
    fun `the page says what goes, what stays and whose account it is`() {
        showPage()
        listOf("ivan@example.com", "Какво се изтрива", "Какво остава").forEach { compose.onNodeWithText(it).assertExists() }
        listOf("Чатовете и съобщенията ви", "За 12 месеца", "До 180 дни", "Google акаунтът ви не се променя", "Незавършените стават „Отменена“").forEach {
            compose.onNodeWithText(it, substring = true).assertExists()
        }
        compose.onNodeWithTag("deletion_open_orders").assertDoesNotExist()
    }

    @Test
    fun `open orders are counted before the person decides`() {
        showPage(orders = 1)
        compose.onNode(hasText("Имате 1 незавършена поръчка.", substring = true)).assertExists()
    }

    @Test
    fun `while Google asks, the page stays where it is`() {
        compose.mainClock.autoAdvance = false
        showPage(state = AccountDeletionState.Idle(isBusy = true))
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag("directory_form_back").performClick()
        compose.onNodeWithTag("directory_form_submit").assertIsNotEnabled()
        assertTrue(pressed.isEmpty())
    }

    @Test
    fun `a problem is written above the button`() {
        showPage(state = AccountDeletionState.Idle(problem = "Избрахте друг Google акаунт. Нищо не е изтрито."))
        compose.onNodeWithTag("directory_form_problem").assertExists()
        compose.onNodeWithText("Нищо не е изтрито", substring = true).assertExists()
    }

    @Test
    fun `the progress names the step and offers no way around it`() {
        compose.mainClock.autoAdvance = false
        showProgress(AccountDeletionState.Running(ErasureStep.REVIEWS))
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Стъпка 3 от 6").assertExists()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Стъпка 3 от 6").assertExists()
        assertTrue(pressed.isEmpty())
    }

    @Test
    fun `an interrupted deletion can only go on`() {
        showProgress(AccountDeletionState.Interrupted("Няма стабилна интернет връзка."))
        compose.onNodeWithText("Няма стабилна интернет връзка.").assertExists()
        compose.onNodeWithTag("deletion_signout").assertDoesNotExist()
        compose.onNodeWithTag("deletion_retry").performClick()
        assertEquals(listOf("retry"), pressed)
    }

    @Test
    fun `the last confirmation can be given or left for later`() {
        showProgress(AccountDeletionState.ConfirmAgain(problem = "Избрахте друг Google акаунт."))
        compose.onNodeWithText("Избрахте друг Google акаунт.").assertExists()
        compose.onNodeWithTag("deletion_confirm_again").performClick()
        compose.onNodeWithTag("deletion_signout").performClick()
        assertEquals(listOf("confirm", "sign out"), pressed)
    }

    @Test
    fun `at the end the app says that the account is deleted`() {
        showProgress(AccountDeletionState.Done)
        compose.onNodeWithText("Акаунтът ви е изтрит").assertExists()
        assertEquals(0, compose.onAllNodesWithText("Опитай отново").fetchSemanticsNodes().size)
        compose.onNodeWithTag("deletion_done").performClick()
        assertEquals(listOf("finish"), pressed)
    }

    /** Pages that were open before a sign-out or a deletion have lost their connection to the database. */
    @Test
    fun `every sign-in gets pages of its own, and turning the phone keeps them`() {
        val phone = StateRestorationTester(compose)
        var isSignedIn by mutableStateOf(true)
        var number = -1
        phone.setContent { number = rememberSignInNumber(isSignedIn) }
        fun seen() = compose.runOnIdle { number }
        fun signIn(now: Boolean) = compose.runOnIdle { isSignedIn = now }

        val first = seen()
        phone.emulateSavedInstanceStateRestore()
        assertEquals(first, seen())

        signIn(false)
        compose.waitForIdle()
        signIn(true)
        val second = seen()
        assertTrue("$first, then $second", second > first)
        phone.emulateSavedInstanceStateRestore()
        assertEquals(second, seen())

        // Turned while nobody is signed in: still never an old number again.
        signIn(false)
        compose.waitForIdle()
        phone.emulateSavedInstanceStateRestore()
        signIn(true)
        assertTrue(seen() > second)
    }
}
