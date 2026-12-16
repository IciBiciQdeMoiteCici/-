package com.example

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Whatever somebody has saved as an ID or a name, the right page opens. The page patterns are those of MainActivity. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppPagesTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var nav: NavHostController

    private fun start() {
        compose.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = "home") {
                composable("home") { Text("Начало") }
                composable("service/{serviceId}") { Text("Обява") }
                composable("edit/{serviceId}") { Text("Редакция") }
                composable("user/{userId}") { Text("Човек") }
                composable("chat/{peerId}?peerName={peerName}&serviceTitle={serviceTitle}") { Text("Чат") }
            }
        }
        compose.waitForIdle()
    }

    private fun open(page: String) = compose.runOnUiThread { nav.navigate(page) }

    private fun given(name: String) = nav.currentBackStackEntry?.arguments?.getString(name)

    @Test
    fun `a page opens with exactly the ID and the names it was asked for`() {
        start()
        for (text in listOf("AbCdEfGhIjKlMnOpQrSt", "a/b", "/", "a?b=c&d", "a#b", "a%2Fb", "100%", "a\nb", "a b", "Кирилица 🙂", "{serviceId}", "..")) {
            open(AppPages.listing(text))
            assertEquals("service/{serviceId}" to text, nav.currentDestination?.route to given("serviceId"))
            open(AppPages.editListing(text))
            assertEquals("edit/{serviceId}" to text, nav.currentDestination?.route to given("serviceId"))
            open(AppPages.person(text))
            assertEquals("user/{userId}" to text, nav.currentDestination?.route to given("userId"))
            open(AppPages.chat(text, text, text))
            assertEquals(listOf(text, text, text), listOf(given("peerId"), given("peerName"), given("serviceTitle")))
        }
    }

    @Test
    fun `without this a slash in an ID would close the app`() {
        start()
        assertThrows(IllegalArgumentException::class.java) { open("service/a/b") }
    }
}
