package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.IdentityCheck
import com.example.data.safety.AccountEraser
import com.example.data.safety.ErasureStep
import com.example.data.safety.OwnAccount
import com.example.data.safety.SignInRemoval
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AccountDeletionState {

    /** Nothing is being deleted. [problem] says why the last attempt did not begin or could not finish. */
    data class Idle(
        val isBusy: Boolean = false,
        val problem: String? = null,
        val note: String? = null
    ) : AccountDeletionState

    /** [step] is null for the last one: the sign-in itself and what is kept on this phone. */
    data class Running(val step: ErasureStep?) : AccountDeletionState

    data class Interrupted(val problem: String) : AccountDeletionState

    /** Everything is deleted except the sign-in itself, for which Google has to ask once more. */
    data class ConfirmAgain(val isBusy: Boolean = false, val problem: String? = null) : AccountDeletionState

    data object Done : AccountDeletionState
}

/**
 * Deletes the signed-in person's account. It belongs to the whole app and not to one person, because it
 * has to outlive the sign-in that it deletes.
 *
 * The order matters: first the note that the account is being deleted, then the data, then the phone and
 * the sign-in last. While the sign-in exists, the next start of the app finds the note and goes on.
 */
class AccountDeletionViewModel(
    private val account: OwnAccount,
    /** Asked for each time, because clearing the phone closes the database that the last one used. */
    private val newEraser: () -> AccountEraser
) : ViewModel() {

    private val _state = MutableStateFlow<AccountDeletionState>(AccountDeletionState.Idle())
    val state: StateFlow<AccountDeletionState> = _state.asStateFlow()

    /** Whose deletion has begun and is not finished. Whoever it is must not get into the app again. */
    private val _unfinished = MutableStateFlow<String?>(null)
    val unfinished: StateFlow<String?> = _unfinished.asStateFlow()

    private var job: Job? = null

    /**
     * Called in the page's own scope: if the page goes away while Google asks, for example because the
     * phone was turned, the question goes with it and nothing has been deleted.
     */
    suspend fun confirmAndDelete(userId: String, confirm: suspend () -> IdentityCheck) {
        if ((_state.value as? AccountDeletionState.Idle)?.isBusy != false) return
        _state.value = AccountDeletionState.Idle(isBusy = true)
        when (val check = orIdleAgain(confirm)) {
            IdentityCheck.Confirmed -> begin(userId)
            IdentityCheck.Cancelled -> _state.value = AccountDeletionState.Idle(note = NOT_CONFIRMED)
            is IdentityCheck.Failed ->
                _state.value = AccountDeletionState.Idle(problem = "${check.message} $NOTHING_DELETED")
        }
    }

    private suspend fun orIdleAgain(confirm: suspend () -> IdentityCheck): IdentityCheck = try {
        confirm()
    } catch (error: CancellationException) {
        _state.value = AccountDeletionState.Idle()
        throw error
    }

    private fun begin(userId: String) = start {
        try {
            newEraser().begin(userId)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _state.value = AccountDeletionState.Idle(problem = "Изтриването не започна. ${safetyProblem(error)}")
            return@start
        }
        _unfinished.value = userId
        erase(userId)
    }

    /** Goes on with a deletion that began earlier: before a crash, without a connection or on another phone. */
    fun resume(userId: String) {
        if (_state.value !is AccountDeletionState.Idle || account.userId != userId) return
        _unfinished.value = userId
        start { erase(userId) }
    }

    fun retry() {
        val userId = _unfinished.value ?: return
        if (_state.value is AccountDeletionState.Interrupted) start { erase(userId) }
    }

    /** The second question of Google, when the first one was too long ago for the sign-in to be deleted. */
    suspend fun confirmAgain(confirm: suspend () -> IdentityCheck) {
        if ((_state.value as? AccountDeletionState.ConfirmAgain)?.isBusy != false) return
        _state.value = AccountDeletionState.ConfirmAgain(isBusy = true)
        val check = try {
            confirm()
        } catch (error: CancellationException) {
            _state.value = AccountDeletionState.ConfirmAgain()
            throw error
        }
        when (check) {
            IdentityCheck.Confirmed -> start { removeSignIn() }
            IdentityCheck.Cancelled -> _state.value = AccountDeletionState.ConfirmAgain()
            is IdentityCheck.Failed -> _state.value = AccountDeletionState.ConfirmAgain(problem = check.message)
        }
    }

    /** Back to the sign-in page: after the last page, or when the person cannot confirm again now. */
    fun leave() {
        job?.cancel()
        _state.value = AccountDeletionState.Idle()
    }

    /** The message belongs to one attempt and not to the next visit of the page. */
    fun forgetProblem() {
        if ((_state.value as? AccountDeletionState.Idle)?.isBusy == false) _state.value = AccountDeletionState.Idle()
    }

    private fun start(block: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch { block() }
    }

    private suspend fun erase(userId: String) {
        _state.value = AccountDeletionState.Running(ErasureStep.LISTINGS)
        try {
            newEraser().erase(userId) { step -> _state.value = AccountDeletionState.Running(step) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            stopWith(AccountDeletionState.Interrupted(safetyProblem(error)))
            return
        }
        removeSignIn()
    }

    private suspend fun removeSignIn() {
        _state.value = AccountDeletionState.Running(step = null)
        // The phone first: if the app is closed here, the next start still knows whose deletion to finish.
        account.clearPhone()
        when (val result = account.deleteSignIn()) {
            SignInRemoval.Deleted -> {
                _unfinished.value = null
                _state.value = AccountDeletionState.Done
            }
            SignInRemoval.NeedsConfirmation -> stopWith(AccountDeletionState.ConfirmAgain())
            is SignInRemoval.Failed -> stopWith(AccountDeletionState.Interrupted(result.message))
        }
    }

    /**
     * Firebase may have signed the person out by itself, most likely because another phone has deleted the
     * sign-in. Then signing in again would make a new account, so the message names both cases.
     */
    private fun stopWith(next: AccountDeletionState) {
        _state.value = if (account.userId != null) next else AccountDeletionState.Idle(problem = SIGN_IN_AGAIN)
    }

    private companion object {
        const val NOTHING_DELETED = "Нищо не е изтрито."
        const val NOT_CONFIRMED = "Не потвърдихте с Google. Нищо не е изтрито."
        const val SIGN_IN_AGAIN =
            "Изтриването не завърши на този телефон. Ако вече изтрихте акаунта си от друг телефон, всичко е готово. " +
                "Ако не сте, влезте още веднъж със същия Google акаунт и ще продължи само."
    }
}
