package com.example.data.safety

import com.example.data.directory.WorkflowResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val ANNA = "anna"
private const val BORIS = "boris"
private const val MODERATOR = "moderator"

/** Who may report what, what a moderator may decide, and what the database gets to see of it. */
class ReportWorkflowTest {

    private val listing = ReportTarget(ReportType.LISTING, "l1", ownerId = BORIS, quote = "Ремонт на покриви")
    private val message = ReportTarget(ReportType.MESSAGE, "m1", parentId = "anna_boris", ownerId = BORIS, quote = "Обидни думи")
    private val review = ReportTarget(ReportType.SERVICE_REVIEW, "r1", parentId = "l2", ownerId = BORIS, quote = "Лъжлив отзив")
    private val aboutAnna = ReportTarget(ReportType.PROFILE_REVIEW, "${ANNA}_$BORIS", ownerId = BORIS, quote = "Обиден отзив")

    private fun submit(
        target: ReportTarget = listing,
        reason: ReportReason? = ReportReason.FRAUD,
        details: String = "",
        earlier: List<ContentReport> = emptyList(),
        by: String = ANNA
    ) = ReportWorkflow.submit(target, by, reason, details, earlier)

    private fun report(target: ReportTarget = listing, status: ReportStatus = ReportStatus.PENDING) =
        ContentReport(target, ANNA, ReportReason.FRAUD, "Поиска пари предварително.", status)

    private fun <T> refusal(result: WorkflowResult<T>) = (result as WorkflowResult.Refused).reason
    private fun <T> value(result: WorkflowResult<T>) = (result as WorkflowResult.Done).value

    /* ── Reporting ── */

    @Test
    fun `a report names the item, its author and the reason`() {
        val sent = value(submit(details = "  Поиска пари предварително.  "))
        assertEquals(ContentReport(listing, ANNA, ReportReason.FRAUD, "Поиска пари предварително."), sent)
        assertEquals("anna_LISTING_l1", sent.id)
        assertEquals(ReportStatus.PENDING, sent.status)
    }

    @Test
    fun `nobody reports themselves`() {
        assertEquals("Не можете да подадете сигнал за себе си", refusal(submit(by = BORIS)))
    }

    @Test
    fun `a reason is needed, and Друго needs words`() {
        assertEquals("Изберете причина", refusal(submit(reason = null)))
        assertEquals("Опишете накратко проблема", refusal(submit(reason = ReportReason.OTHER, details = " ок ")))
        assertTrue(submit(reason = ReportReason.OTHER, details = "Не дойде") is WorkflowResult.Done)
        assertEquals("Текстът е твърде дълъг", refusal(submit(details = "а".repeat(ReportWorkflow.MAX_DETAILS + 1))))
    }

    @Test
    fun `the same thing is reported once until somebody answers`() {
        assertTrue(refusal(submit(earlier = listOf(report()))).startsWith("Вече подадохте сигнал"))
        for (answered in listOf(ReportStatus.APPROVED, ReportStatus.REJECTED)) {
            assertTrue(submit(earlier = listOf(report(status = answered))) is WorkflowResult.Done)
        }
        assertTrue("another item of the same person", submit(message, earlier = listOf(report())) is WorkflowResult.Done)
    }

    @Test
    fun `it is known on whose profile a reported item stands`() {
        assertEquals(BORIS, listing.profileId)
        assertEquals(BORIS, message.profileId)
        assertEquals("a review about Anna stands on her profile", ANNA, aboutAnna.profileId)
    }

    /* ── Deciding ── */

    @Test
    fun `the owner reads why a listing was hidden, the reporter only that it was`() {
        val decision = value(ModerationWorkflow.hideListing(listing, MODERATOR, " Измама с капаро ", report()))
        assertEquals(ModerationAction.LISTING_HIDDEN, decision.action)
        assertEquals("Измама с капаро", decision.reason)
        assertEquals(ModerationWorkflow.LISTING_ANSWER, decision.answer)
    }

    @Test
    fun `decisions that somebody will read need a reason`() {
        assertTrue(ModerationWorkflow.hideListing(listing, MODERATOR, " ", report()) is WorkflowResult.Refused)
        assertTrue(ModerationWorkflow.reject(report(), MODERATOR, "") is WorkflowResult.Refused)
        assertTrue(ModerationWorkflow.removeReview(report(review), MODERATOR, "") is WorkflowResult.Refused)
        assertEquals(
            "closing has an answer of its own",
            ModerationWorkflow.CLOSED_ANSWER, value(ModerationWorkflow.close(report(), MODERATOR, " ")).answer
        )
    }

    @Test
    fun `each decision fits only its own kind`() {
        assertTrue(ModerationWorkflow.hideListing(message, MODERATOR, "Обиди", report(message)) is WorkflowResult.Refused)
        assertTrue(ModerationWorkflow.removeReview(report(listing), MODERATOR, "Обиди") is WorkflowResult.Refused)
        assertTrue(ModerationWorkflow.removeReview(report(aboutAnna), MODERATOR, "Обиди") is WorkflowResult.Done)
    }

    @Test
    fun `nobody decides about themselves`() {
        val decisions = listOf(
            ModerationWorkflow.reject(report(listing), BORIS, "Няма нарушение"),
            ModerationWorkflow.close(report(message), BORIS),
            ModerationWorkflow.hideListing(listing, BORIS, "Причина", report(listing)),
            ModerationWorkflow.showListing(listing, BORIS),
            ModerationWorkflow.removeReview(report(review), BORIS, "Причина"),
            // The one a review is about may not remove it either.
            ModerationWorkflow.removeReview(report(aboutAnna), ANNA, "Причина")
        )
        decisions.forEach { assertEquals(ModerationWorkflow.OWN_CASE, refusal(it)) }
    }

    @Test
    fun `an answered report stays answered`() {
        val closed = report(status = ReportStatus.APPROVED)
        assertEquals("Сигналът вече е приключен", refusal(ModerationWorkflow.reject(closed, MODERATOR, "Няма нарушение")))
        assertEquals("Сигналът вече е приключен", refusal(ModerationWorkflow.hideListing(listing, MODERATOR, "Измама", closed)))
    }

    /* ── What is stored ── */

    @Test
    fun `a stored report is read back as it was sent`() {
        for (target in listOf(listing, message, review, aboutAnna)) {
            val sent = report(target)
            assertEquals(sent, ReportDocument.report(ReportDocument.fields(sent, target.quote)))
        }
    }

    @Test
    fun `a report of a newer version is skipped instead of being shown half-right`() {
        val stored = ReportDocument.fields(report(), listing.quote)
        for (field in listOf("targetType", "reason", "status")) assertNull(ReportDocument.report(stored + (field to "NEW_IN_2027")))
        assertNull(ReportDocument.report(emptyMap()))
    }

    @Test
    fun `the app writes exactly the fields that the security rules accept`() {
        val rules = File("../firestore.rules").readText()

        /** The field names that the rule called [function] asks for. */
        fun fieldsIn(function: String): Set<String> {
            val list = rules.substringAfter("function $function(", "").substringAfter("hasAll([", "").substringBefore(']')
            return Regex("'([A-Za-z]+)'").findAll(list).map { it.groupValues[1] }.toSet()
        }

        val sent = ReportDocument.fields(report(), listing.quote).keys + setOf("createdAt", "updatedAt")
        val decision = value(ModerationWorkflow.hideListing(listing, MODERATOR, "Измама", report()))
        val logged = ReportDocument.logEntry(decision).keys + "createdAt"
        assertEquals(fieldsIn("isNewReport"), sent)
        assertEquals(fieldsIn("isTrueEntry"), logged)
    }
}
