package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.auth.GoogleAuthManager
import com.example.data.remote.UserProfile
import com.example.data.safety.DeletedPerson
import com.example.data.safety.ReportWorkflow
import com.example.ui.components.PersonSafety
import com.example.ui.screens.AccountDeletionScreen
import com.example.ui.screens.BlockedPeopleScreen
import com.example.ui.screens.MyReportsScreen
import com.example.ui.screens.ReportScreen
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Addresses of the pages about the account, reports and blocked people. */
object SafetyRoutes {
    const val DELETE_ACCOUNT = "account/delete"
    const val REPORT = "safety/report"
    const val MY_REPORTS = "safety/reports"
    const val BLOCKED = "safety/blocked"
}

/** The report form, the person's own reports and the people they have blocked. */
fun NavGraphBuilder.safetyRoutes(
    nav: NavController,
    safety: SafetyViewModel,
    observeProfile: (userId: String) -> Flow<UserProfile?>,
    openUser: (userId: String) -> Unit
) {

    /** Goes back only if the person is still on that page: sending may finish after they left it. */
    fun leave(page: NavBackStackEntry) {
        if (nav.currentBackStackEntry?.id == page.id) nav.popBackStack()
    }

    composable(SafetyRoutes.REPORT) { page ->
        val subject by safety.subject.collectAsStateWithLifecycle()
        val reports by safety.myReports.collectAsStateWithLifecycle()
        val isBusy by safety.busy.collectAsStateWithLifecycle()
        val reported = subject
        if (reported == null) {
            // The phone closed the app in the meantime, and with it went what was to be reported.
            LaunchedEffect(Unit) { leave(page) }
        } else {
            ReportScreen(
                subject = reported,
                isWaiting = ReportWorkflow.isWaiting(
                    reported.target,
                    safety.currentUserId,
                    (reports as? DirectoryState.Ready)?.data.orEmpty()
                ),
                isBusy = isBusy,
                onBack = { leave(page) },
                onSubmit = { reason, details, onResult ->
                    safety.sendReport(reported, reason, details) { problem ->
                        onResult(problem)
                        if (problem == null) leave(page)
                    }
                },
                onOpenMyReports = {
                    nav.navigate(SafetyRoutes.MY_REPORTS) { popUpTo(SafetyRoutes.REPORT) { inclusive = true } }
                }
            )
        }
    }

    composable(SafetyRoutes.MY_REPORTS) { page ->
        val reports by safety.myReports.collectAsStateWithLifecycle()
        val isBusy by safety.busy.collectAsStateWithLifecycle()
        MyReportsScreen(
            state = reports,
            isBusy = isBusy,
            onBack = { leave(page) },
            onDelete = safety::deleteReport
        )
    }

    composable(SafetyRoutes.BLOCKED) { page ->
        val blocked by safety.blocked.collectAsStateWithLifecycle()
        val isBusy by safety.busy.collectAsStateWithLifecycle()
        BlockedPeopleScreen(
            state = blocked,
            isBusy = isBusy,
            observeProfile = observeProfile,
            onBack = { leave(page) },
            onOpenUser = openUser,
            onUnblock = safety::unblock
        )
    }
}

/**
 * What the signed-in person can do about somebody else, and whether that person is still there.
 * Null for nobody and for themselves.
 */
@Composable
fun rememberPersonSafety(safety: SafetyViewModel, userId: String, name: String, onReport: () -> Unit): PersonSafety? {
    if (userId.isBlank() || userId == safety.currentUserId) return null
    val blocked by safety.blockedIds.collectAsStateWithLifecycle()
    val hasLeft by remember(userId) { safety.observeHasLeft(userId) }
        .collectAsStateWithLifecycle(initialValue = userId == DeletedPerson.ID)
    return PersonSafety(
        onReport = onReport,
        onBlock = { safety.block(userId, name) },
        onUnblock = { safety.unblock(userId, name) },
        isBlocked = userId in blocked.orEmpty(),
        hasLeft = hasLeft
    )
}

/**
 * Grows each time nobody is signed in, so that every sign-in gets pages of its own. Those from before have lost
 * their connection to the database: the person signed out, or an account was deleted on this phone.
 */
@Composable
fun rememberSignInNumber(isSignedIn: Boolean): Int {
    var number by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(isSignedIn) { if (!isSignedIn) number++ }
    return number
}

/** The page before the deletion. What follows replaces the whole app, see MainActivity. */
@Composable
fun AccountDeletionPage(
    user: FirebaseUser,
    marketplace: MarketplaceViewModel,
    deletion: AccountDeletionViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    // Google's question belongs to this page. If the page goes away, nothing has been deleted.
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val unfinishedOrders by marketplace.pendingOrdersActionCount.collectAsStateWithLifecycle()
    val state by deletion.state.collectAsStateWithLifecycle()
    AccountDeletionScreen(
        userEmail = user.email,
        unfinishedOrders = unfinishedOrders,
        state = state as? AccountDeletionState.Idle ?: AccountDeletionState.Idle(isBusy = true),
        onBack = {
            deletion.forgetProblem()
            onBack()
        },
        onDelete = {
            scope.launch {
                deletion.confirmAndDelete(user.uid) { GoogleAuthManager.confirmIdentity(context, credentialManager) }
            }
        }
    )
}
