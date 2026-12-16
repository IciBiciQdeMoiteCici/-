package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.directory.WorkflowResult
import com.example.data.remote.ServiceListing
import com.example.data.remote.friendlyFirestoreMessage
import com.example.data.safety.BlockedPerson
import com.example.data.safety.ContentReport
import com.example.data.safety.DeletedPerson
import com.example.data.safety.LegalLinks
import com.example.data.safety.ModerationDecision
import com.example.data.safety.ModerationWorkflow
import com.example.data.safety.ReportReason
import com.example.data.safety.ReportTarget
import com.example.data.safety.ReportType
import com.example.data.safety.ReportWorkflow
import com.example.data.safety.SafetyConflictException
import com.example.data.safety.SafetyRefusedException
import com.example.data.safety.SafetyRepository
import com.example.data.safety.TermsMemory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val KEEP_LISTENING_MS = 5_000L
private const val ASK_AGAIN_MS = 30_000L

/** What is being reported, and the name of the person it comes from. */
data class ReportSubject(val target: ReportTarget, val author: String)

/** What waits for a moderator, and the listings that are hidden now. */
data class ReportQueue(val reports: List<ContentReport>, val hidden: List<ServiceListing>) {
    val size: Int get() = reports.size
}

sealed interface TermsState {
    data object Checking : TermsState

    /** The app is open: the terms are accepted, or there are none to accept yet. */
    data object Open : TermsState

    data class Asked(val isBusy: Boolean = false, val problem: String? = null) : TermsState
}

/** Blocked people, reports, the moderators' decisions about them and the terms of use. */
class SafetyViewModel(
    private val repository: SafetyRepository,
    val currentUserId: String,
    private val memory: TermsMemory,
    private val links: LegalLinks = LegalLinks.CURRENT
) : ViewModel() {

    /* ── Blocked people ── */

    /** Listens all the time: lists and notifications depend on it. After a lost connection it tries again. */
    val blocked: StateFlow<DirectoryState<List<BlockedPerson>>> =
        repository.observeBlocked(currentUserId)
            .map<List<BlockedPerson>, DirectoryState<List<BlockedPerson>>> { DirectoryState.Ready(it) }
            .retryWhen { error, _ ->
                if (error is SafetyRefusedException) return@retryWhen false
                emit(stateOf(error))
                delay(ASK_AGAIN_MS)
                true
            }
            .catch { emit(stateOf(it)) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, DirectoryState.Loading)

    /** Null until the list is known. When it cannot be read any more, the last known one still counts. */
    val blockedIds: StateFlow<Set<String>?> =
        blocked.runningFold<DirectoryState<List<BlockedPerson>>, Set<String>?>(null) { known, state ->
            when (state) {
                is DirectoryState.Ready -> state.data.map { it.userId }.toSet()
                DirectoryState.Loading -> known
                DirectoryState.Unavailable, is DirectoryState.Failed -> known.orEmpty()
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun block(userId: String, name: String) {
        if (userId == currentUserId || userId == DeletedPerson.ID || userId.isBlank()) return
        act("Блокирахте $name.") { repository.block(currentUserId, userId) }
    }

    fun unblock(userId: String, name: String) = act("Отблокирахте $name.") { repository.unblock(currentUserId, userId) }

    /** False as long as it is not certain, so nobody is said to have left because of a lost connection. */
    fun observeHasLeft(userId: String): Flow<Boolean> = repository.observeHasLeft(userId).catch { emit(false) }

    /* ── The person's own reports ── */

    val myReports: StateFlow<DirectoryState<List<ContentReport>>> = repository.observeMyReports(currentUserId).asState()

    private val _subject = MutableStateFlow<ReportSubject?>(null)

    /** Kept here and not in the page's address, because a message can be long. */
    val subject: StateFlow<ReportSubject?> = _subject.asStateFlow()

    fun startReport(subject: ReportSubject) {
        _subject.value = subject
    }

    fun sendReport(subject: ReportSubject, reason: ReportReason?, details: String, onResult: (String?) -> Unit) =
        act("Сигналът е изпратен. Отговорът ще е в Профил → „Моите сигнали“.", onResult, REPORT_REFUSED) {
            val earlier = (myReports.value as? DirectoryState.Ready)?.data.orEmpty()
            repository.submitReport(ReportWorkflow.submit(subject.target, currentUserId, reason, details, earlier).orRefuse())
        }

    fun deleteReport(report: ContentReport) = act("Сигналът е изтрит") { repository.deleteReport(report) }

    /* ── Moderation. The database checks the role again; hiding the pages is only a convenience. ── */

    val queue: StateFlow<DirectoryState<ReportQueue>> =
        combine(repository.observeOpenReports(), repository.observeHiddenListings(), ::ReportQueue).asState()

    fun rejectReport(report: ContentReport, reason: String) =
        decide("Сигналът е отказан") { ModerationWorkflow.reject(report, currentUserId, reason) }

    fun closeReport(report: ContentReport, answer: String) =
        decide("Сигналът е приключен") { ModerationWorkflow.close(report, currentUserId, answer) }

    fun hideListing(report: ContentReport, reason: String) =
        decide("Обявата е скрита") { ModerationWorkflow.hideListing(report.target, currentUserId, reason, report) }

    fun removeReview(report: ContentReport, reason: String) =
        decide("Отзивът е премахнат") { ModerationWorkflow.removeReview(report, currentUserId, reason) }

    fun showListing(listing: ServiceListing) = decide("Обявата е показана отново") {
        val target = ReportTarget(ReportType.LISTING, listing.id, ownerId = listing.ownerId, quote = listing.title)
        ModerationWorkflow.showListing(target, currentUserId)
    }

    private fun decide(done: String, decision: () -> WorkflowResult<ModerationDecision>) =
        act(done) { repository.save(decision().orRefuse()) }

    /* ── Terms of use ── */

    private val _terms = MutableStateFlow(if (links.hasTerms) TermsState.Checking else TermsState.Open)
    val terms: StateFlow<TermsState> = _terms.asStateFlow()

    init {
        if (links.hasTerms) viewModelScope.launch { askAboutTerms() }
    }

    /**
     * Without an answer the person gets in, because nothing can be published without a connection
     * anyway. The question is repeated until there is an answer.
     */
    private suspend fun askAboutTerms() {
        val remembered = load { memory.remembersTerms(currentUserId, links.termsVersion) }
        if ((remembered as? DirectoryState.Ready)?.data == true) {
            _terms.value = TermsState.Open
            return
        }
        while (true) {
            when (val accepted = load { repository.hasAccepted(currentUserId, links.termsVersion) }) {
                is DirectoryState.Ready -> {
                    if (accepted.data) openAndRemember() else _terms.value = TermsState.Asked()
                    return
                }
                // Older security rules are live: there is no place yet where the answer could be kept.
                DirectoryState.Unavailable -> {
                    _terms.value = TermsState.Open
                    return
                }
                else -> {
                    _terms.value = TermsState.Open
                    delay(ASK_AGAIN_MS)
                }
            }
        }
    }

    fun acceptTerms() {
        if ((_terms.value as? TermsState.Asked)?.isBusy != false) return
        _terms.value = TermsState.Asked(isBusy = true)
        viewModelScope.launch {
            val saved = load { repository.accept(currentUserId, links.termsVersion) }
            if (saved is DirectoryState.Ready) openAndRemember() else _terms.value = TermsState.Asked(problem = problemOf(saved))
        }
    }

    private suspend fun openAndRemember() {
        _terms.value = TermsState.Open
        load { memory.rememberTerms(currentUserId, links.termsVersion) }
    }

    /* ── Running actions ── */

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    private fun <T> WorkflowResult<T>.orRefuse(): T = when (this) {
        is WorkflowResult.Done -> value
        is WorkflowResult.Refused -> throw SafetyConflictException(reason)
    }

    /** [onResult] gets null when it worked, or the problem to show beside the form. */
    private fun act(
        done: String,
        onResult: ((String?) -> Unit)? = null,
        refused: String = REFUSED,
        block: suspend () -> Unit
    ) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val result = load { block() }
            _busy.value = false
            if (result is DirectoryState.Ready) {
                _message.value = done
                onResult?.invoke(null)
            } else {
                val problem = problemOf(result, refused)
                if (onResult != null) onResult(problem) else _message.value = problem
            }
        }
    }

    private fun <T> Flow<T>.asState(): StateFlow<DirectoryState<T>> =
        map<T, DirectoryState<T>> { DirectoryState.Ready(it) }
            .catch { emit(stateOf(it)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(KEEP_LISTENING_MS), DirectoryState.Loading)

    private suspend fun <T> load(block: suspend () -> T): DirectoryState<T> = try {
        DirectoryState.Ready(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        stateOf(error)
    }

    private fun stateOf(error: Throwable): DirectoryState<Nothing> =
        if (error is SafetyRefusedException) DirectoryState.Unavailable else DirectoryState.Failed(safetyProblem(error))

    private fun problemOf(state: DirectoryState<*>, refused: String = REFUSED): String =
        (state as? DirectoryState.Failed)?.message ?: refused

    private companion object {
        const val REPORT_REFUSED = "Сигналът не беше приет. Съдържанието може вече да е променено или изтрито."
    }
}

private const val REFUSED = "Сървърът не прие заявката. Опитайте отново след малко."

/** What the person reads about an error. The technical text of an exception is never shown. */
internal fun safetyProblem(error: Throwable): String {
    if (error is SafetyConflictException) return error.message
    if (error is SafetyRefusedException) return REFUSED
    val known = friendlyFirestoreMessage(error)
    return if (known != error.localizedMessage) known else "Нещо се обърка. Опитайте отново."
}
