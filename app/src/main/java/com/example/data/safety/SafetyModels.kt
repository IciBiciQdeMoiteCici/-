package com.example.data.safety

import com.google.firebase.Timestamp

/**
 * What stays in an order when one of the two people deletes their account. The security rules accept
 * exactly these words and nothing else.
 */
object DeletedPerson {
    const val ID = "deleted"
    const val NAME = "Изтрит потребител"
    const val TEXT = "Изтрито заедно с акаунта."

    /** Shown to somebody who still has a page with this person open. */
    const val MESSAGE = "Този човек вече не използва УслугиБГ."
}

enum class ReportType(val label: String) {
    LISTING("Обява"),
    USER("Профил"),
    MESSAGE("Съобщение"),
    SERVICE_REVIEW("Отзив за услуга"),
    PROFILE_REVIEW("Отзив за човек");

    val isReview: Boolean get() = this == SERVICE_REVIEW || this == PROFILE_REVIEW
}

enum class ReportReason(val label: String) {
    FRAUD("Измама или представяне за друг"),
    FALSE_INFO("Невярна или подвеждаща информация"),
    ABUSE("Обиди, заплахи или тормоз"),
    SPAM("Спам или нежелана реклама"),
    ILLEGAL("Незаконна услуга или стока"),
    INAPPROPRIATE("Неприлично или насилствено съдържание"),
    PERSONAL_DATA("Лични данни без съгласие"),
    CHILD_SAFETY("Застрашава дете"),
    OTHER("Друго")
}

enum class ReportStatus(val label: String) {
    PENDING("Чака преглед"),
    APPROVED("Приключен"),
    REJECTED("Отказан")
}

/** One thing that can be reported. [quote] is what it said, exactly as stored. */
data class ReportTarget(
    val type: ReportType,
    val id: String,
    /** The chat of a message or the listing of a review. Empty for everything else. */
    val parentId: String = "",
    /** Who wrote it or whom it belongs to. */
    val ownerId: String,
    val quote: String = ""
) {
    /** The person on whose profile it stands. The ID of a review about a person is made of both people. */
    val profileId: String
        get() = if (type == ReportType.PROFILE_REVIEW) id.removeSuffix("_$ownerId") else ownerId
}

data class ContentReport(
    val target: ReportTarget,
    val reporterId: String,
    val reason: ReportReason,
    val details: String = "",
    val status: ReportStatus = ReportStatus.PENDING,
    /** The moderator's answer. The person who reported reads it. */
    val decisionNote: String = "",
    val createdAt: Timestamp? = null
) {
    /** One report per person and item, so nobody can flood the queue. */
    val id: String get() = idOf(reporterId, target)

    companion object {
        fun idOf(reporterId: String, target: ReportTarget): String = "${reporterId}_${target.type.name}_${target.id}"
    }
}

/** What moderators can do. Every one of these leaves an entry in a log that nobody can edit. */
enum class ModerationAction(val label: String) {
    REPORT_REJECTED("Отказан сигнал"),
    REPORT_CLOSED("Приключен сигнал"),
    LISTING_HIDDEN("Скрита обява"),
    LISTING_SHOWN("Обявата е показана отново"),
    REVIEW_REMOVED("Премахнат отзив")
}

/** One decision. The change, the answer to the report and the log entry are saved together or not at all. */
data class ModerationDecision(
    val action: ModerationAction,
    val target: ReportTarget,
    val moderatorId: String,
    /** The report this answers, if any. */
    val report: ContentReport? = null,
    /** For the person who reported. */
    val answer: String = "",
    /** For the log, and for the owner of a listing that is hidden. */
    val reason: String = ""
)

data class BlockedPerson(val userId: String, val since: Timestamp? = null)
