package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.remote.ListingType
import com.example.data.remote.ServiceListing
import com.example.ui.theme.UslugiTheme
import kotlin.math.roundToInt
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The listing screen's bottom buttons must never cut a label off with "…": at every phone width
 * and text size the bar picks labels and widths that fit. Native graphics, so labels are measured
 * with real fonts. Runs on SDK 34: Robolectric's SDK 36 sandbox needs Java 21.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w720dp-h1280dp")
class DetailActionBarTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private enum class Viewer { VisitorOnOffer, VisitorOnRequest, Owner }

    private data class Case(val width: Dp, val fontScale: Float, val viewer: Viewer, val sending: Boolean) {
        override fun toString() =
            "${width.value.roundToInt()} dp, text ${(fontScale * 100).roundToInt()}%, $viewer" +
                if (sending) ", sending" else ""
    }

    private var case by mutableStateOf(Case(411.dp, 1f, Viewer.VisitorOnOffer, sending = false))

    private val offer = ServiceListing(
        id = "offer-1",
        ownerId = "owner-1",
        ownerName = "Георги Димитров",
        title = "Ремонт на баня до ключ",
        listingType = ListingType.OFFER.name,
        basicPriceBgn = 1200,
        basicDays = 10,
        standardPriceBgn = 1200,
        standardDays = 10,
        premiumPriceBgn = 1200,
        premiumDays = 10
    )
    private val request = offer.copy(id = "request-1", listingType = ListingType.REQUEST.name)

    private fun showListing() {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, case.fontScale)) {
                UslugiTheme {
                    Box(modifier = Modifier.width(case.width)) {
                        ServiceDetailScreen(
                            currentUserId = if (case.viewer == Viewer.Owner) offer.ownerId else "visitor-1",
                            service = if (case.viewer == Viewer.VisitorOnRequest) request else offer,
                            ownerPublicProfile = null,
                            ownerRating = null,
                            reviews = emptyList(),
                            isFavorite = false,
                            isSavingOrder = case.sending,
                            onBack = {},
                            onToggleFavorite = {},
                            onEditService = {},
                            onDeleteService = {},
                            onOpenOwnerProfile = {},
                            onOpenChat = { _, _, _ -> },
                            onPlaceOrder = { _, _, _, _, _ -> },
                            onShowMessage = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun assertNoLabelCutOff() {
        for (tag in listOf("detail_chat_btn", "detail_order_btn", "detail_delete_btn", "detail_edit_btn")) {
            val textNodes = compose.onAllNodes(
                hasAnyAncestor(hasTestTag(tag)) and
                    SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                useUnmergedTree = true
            ).fetchSemanticsNodes()
            for (node in textNodes) {
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                val layout = layouts.single()
                // Cut off means shortened with "…", or text wider than the room it was given.
                // (Not hasVisualOverflow: here it compares the paragraph's width, not the text's.)
                val textWidth = layout.multiParagraph.intrinsics.maxIntrinsicWidth
                val room = layout.layoutInput.constraints.maxWidth
                assertFalse(
                    "\"${layout.layoutInput.text}\" in $tag is cut off ($case): needs $textWidth px, has $room px",
                    layout.isLineEllipsized(0) || textWidth > room
                )
            }
        }
    }

    @Test
    fun `bottom buttons never cut their labels off`() {
        showListing()
        for (viewer in Viewer.entries) {
            for (width in listOf(320.dp, 360.dp, 393.dp, 411.dp, 480.dp, 600.dp)) {
                for (fontScale in listOf(1f, 1.15f, 1.3f, 1.5f)) {
                    for (sending in if (viewer == Viewer.Owner) listOf(false) else listOf(false, true)) {
                        case = Case(width, fontScale, viewer, sending)
                        compose.waitForIdle()
                        assertNoLabelCutOff()
                        if (sending) {
                            // Shown beside the spinner, or read out by screen readers when the spinner shows alone.
                            compose.onNodeWithTag("detail_order_btn")
                                .assert(hasText("Изпращане…") or hasContentDescription("Изпращане…"))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `wide screens keep the full labels`() {
        case = Case(600.dp, 1f, Viewer.VisitorOnOffer, sending = false)
        showListing()
        compose.onNodeWithTag("detail_chat_btn").assert(hasText("Съобщение"))
        compose.onNodeWithTag("detail_order_btn").assert(hasText("Изпрати запитване"))
    }
}
