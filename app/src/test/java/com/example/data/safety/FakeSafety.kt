package com.example.data.safety

import com.example.data.remote.ServiceListing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * A stand-in for the database that answers like the real one: a decision about something already
 * decided is refused. All people in the tests are invented.
 */
class FakeSafety : SafetyRepository {

    /** Who has blocked whom. */
    val blocked = MutableStateFlow(emptyMap<String, List<BlockedPerson>>())
    val reports = MutableStateFlow(emptyList<ContentReport>())
    val hidden = MutableStateFlow(emptyList<ServiceListing>())

    /** People who deleted their account. */
    val gone = MutableStateFlow(emptySet<String>())
    val accepted = mutableSetOf<Pair<String, String>>()

    /** Everything moderators have decided, in order. */
    val decisions = mutableListOf<ModerationDecision>()

    /** Thrown by every call while set, as when the rules refuse or the connection is lost. */
    var failure: Exception? = null

    /** How often the server was asked about accepted terms. */
    var termsQuestions = 0

    private fun <T> answer(value: () -> T): T = failure?.let { throw it } ?: value()

    fun blockedBy(userId: String): List<String> = blocked.value[userId].orEmpty().map { it.userId }

    override fun observeBlocked(userId: String): Flow<List<BlockedPerson>> = blocked.map { all -> answer { all[userId].orEmpty() } }

    override suspend fun block(userId: String, otherId: String) = answer {
        blocked.value += userId to (blocked.value[userId].orEmpty() + BlockedPerson(otherId))
    }

    override suspend fun unblock(userId: String, otherId: String) = answer {
        blocked.value += userId to blocked.value[userId].orEmpty().filter { it.userId != otherId }
    }

    override fun observeHasLeft(userId: String): Flow<Boolean> = gone.map { answer { userId in it } }

    override suspend fun hasAccepted(userId: String, version: String): Boolean {
        termsQuestions++
        return answer { userId to version in accepted }
    }

    override suspend fun accept(userId: String, version: String) = answer {
        accepted += userId to version
        Unit
    }

    override suspend fun submitReport(report: ContentReport) = answer {
        reports.value = reports.value.filter { it.id != report.id } + report
    }

    override fun observeMyReports(userId: String) = reports.map { all -> answer { all.filter { it.reporterId == userId } } }
    override suspend fun deleteReport(report: ContentReport) = answer { reports.value = reports.value.filter { it.id != report.id } }
    override fun observeOpenReports() = reports.map { all -> answer { all.filter { it.status == ReportStatus.PENDING } } }
    override fun observeHiddenListings() = hidden.map { answer { it } }

    override suspend fun save(decision: ModerationDecision) = answer {
        val report = decision.report
        if (report != null) {
            val stored = reports.value.firstOrNull { it.id == report.id }
            if (stored?.status != ReportStatus.PENDING) throw SafetyConflictException("Сигналът вече е приключен или изтрит.")
            val status = if (decision.action == ModerationAction.REPORT_REJECTED) ReportStatus.REJECTED else ReportStatus.APPROVED
            reports.value = reports.value.map { if (it.id == report.id) it.copy(status = status, decisionNote = decision.answer) else it }
        }
        when (decision.action) {
            ModerationAction.LISTING_HIDDEN -> hidden.value += ServiceListing(
                id = decision.target.id, ownerId = decision.target.ownerId, title = decision.target.quote,
                hiddenByModerator = true, hiddenReason = decision.reason
            )
            ModerationAction.LISTING_SHOWN -> hidden.value = hidden.value.filter { it.id != decision.target.id }
            else -> Unit
        }
        decisions += decision
    }
}

/** What the phone remembers, for the length of one test. */
class FakeTermsMemory : TermsMemory {
    val remembered = mutableSetOf<Pair<String, String>>()

    override suspend fun remembersTerms(userId: String, version: String) = userId to version in remembered

    override suspend fun rememberTerms(userId: String, version: String) {
        remembered += userId to version
    }
}
