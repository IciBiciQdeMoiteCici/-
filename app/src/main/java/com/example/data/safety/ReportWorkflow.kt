package com.example.data.safety

import com.example.data.directory.WorkflowResult

/** Reporting something. The database compares the quote with the real text and refuses an invented one. */
object ReportWorkflow {

    const val MAX_DETAILS = 1000
    const val MIN_DETAILS = 5

    fun submit(
        target: ReportTarget,
        reporterId: String,
        reason: ReportReason?,
        details: String,
        earlier: List<ContentReport>
    ): WorkflowResult<ContentReport> {
        val text = details.trim()
        return when {
            reporterId.isBlank() -> WorkflowResult.Refused("Влезте в профила си, за да подадете сигнал")
            target.ownerId == reporterId -> WorkflowResult.Refused("Не можете да подадете сигнал за себе си")
            reason == null -> WorkflowResult.Refused("Изберете причина")
            reason == ReportReason.OTHER && text.length < MIN_DETAILS -> WorkflowResult.Refused("Опишете накратко проблема")
            text.length > MAX_DETAILS -> WorkflowResult.Refused("Текстът е твърде дълъг")
            isWaiting(target, reporterId, earlier) ->
                WorkflowResult.Refused("Вече подадохте сигнал за това и той чака преглед")
            else -> WorkflowResult.Done(ContentReport(target, reporterId, reason, text))
        }
    }

    fun isWaiting(target: ReportTarget, reporterId: String, reports: List<ContentReport>): Boolean {
        val id = ContentReport.idOf(reporterId, target)
        return reports.any { it.id == id && it.status == ReportStatus.PENDING }
    }
}

/**
 * The decisions of the moderators. Nobody decides about themselves. The security rules check all of it
 * again; this only explains a refusal before anything is sent.
 */
object ModerationWorkflow {

    /** The owner of a hidden listing reads the reason, so it may not be empty. */
    const val MAX_REASON = 500
    private const val MIN_REASON = 2

    const val LISTING_ANSWER = "Обявата е скрита. Благодарим за сигнала."
    const val REVIEW_ANSWER = "Отзивът е премахнат. Благодарим за сигнала."
    const val CLOSED_ANSWER = "Прегледахме сигнала и взехме мерки. Благодарим ви."

    fun reject(report: ContentReport, moderatorId: String, reason: String): WorkflowResult<ModerationDecision> {
        val text = reason.trim()
        return problem(report.target, moderatorId, report) ?: when {
            text.length < MIN_REASON -> WorkflowResult.Refused("Посочете причина за отказа")
            else -> decision(ModerationAction.REPORT_REJECTED, report.target, moderatorId, report, answer = text, reason = text)
        }
    }

    /** Dealt with in another way, for example the account was stopped. */
    fun close(report: ContentReport, moderatorId: String, answer: String = ""): WorkflowResult<ModerationDecision> {
        val text = answer.trim().takeIf { it.length >= MIN_REASON } ?: CLOSED_ANSWER
        return problem(report.target, moderatorId, report)
            ?: decision(ModerationAction.REPORT_CLOSED, report.target, moderatorId, report, answer = text, reason = text)
    }

    fun hideListing(
        target: ReportTarget,
        moderatorId: String,
        reason: String,
        report: ContentReport? = null
    ): WorkflowResult<ModerationDecision> {
        val text = reason.trim()
        return problem(target, moderatorId, report) ?: when {
            target.type != ReportType.LISTING -> WorkflowResult.Refused("Сигналът не е за обява")
            text.length < MIN_REASON -> WorkflowResult.Refused("Посочете причина. Собственикът на обявата ще я прочете.")
            else -> decision(ModerationAction.LISTING_HIDDEN, target, moderatorId, report, LISTING_ANSWER, text)
        }
    }

    fun showListing(target: ReportTarget, moderatorId: String): WorkflowResult<ModerationDecision> =
        problem(target, moderatorId, null) ?: decision(ModerationAction.LISTING_SHOWN, target, moderatorId, null, "", "")

    fun removeReview(report: ContentReport, moderatorId: String, reason: String): WorkflowResult<ModerationDecision> {
        val text = reason.trim()
        return problem(report.target, moderatorId, report) ?: when {
            !report.target.type.isReview -> WorkflowResult.Refused("Сигналът не е за отзив")
            text.length < MIN_REASON -> WorkflowResult.Refused("Посочете причина за премахването")
            else -> decision(ModerationAction.REVIEW_REMOVED, report.target, moderatorId, report, REVIEW_ANSWER, text)
        }
    }

    private fun decision(
        action: ModerationAction,
        target: ReportTarget,
        moderatorId: String,
        report: ContentReport?,
        answer: String,
        reason: String
    ) = WorkflowResult.Done(
        ModerationDecision(action, target, moderatorId, report, answer.take(ReportWorkflow.MAX_DETAILS), reason.take(MAX_REASON))
    )

    const val OWN_CASE = "Това се отнася за вас. Друг модератор трябва да реши."

    /** Whether [userId] wrote it, owns it or is the one it is about. */
    fun concerns(target: ReportTarget, userId: String): Boolean = target.ownerId == userId || isReviewAbout(target, userId)

    private fun problem(target: ReportTarget, moderatorId: String, report: ContentReport?): WorkflowResult.Refused? = when {
        concerns(target, moderatorId) -> WorkflowResult.Refused(OWN_CASE)
        report != null && report.status != ReportStatus.PENDING -> WorkflowResult.Refused("Сигналът вече е приключен")
        else -> null
    }

    /** The ID of a review about a person is made of both people: the one it is about, then the author. */
    private fun isReviewAbout(target: ReportTarget, userId: String): Boolean =
        target.type == ReportType.PROFILE_REVIEW && target.id == "${userId}_${target.ownerId}"
}
