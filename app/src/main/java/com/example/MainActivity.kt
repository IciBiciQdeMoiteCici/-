package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.VisibleForTesting
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.FirebaseAiMarketplaceService
import com.example.auth.GoogleAuthManager
import com.example.auth.configureAppCheck
import com.example.billing.PlayBillingManager
import com.example.data.analytics.AnalyticsEventType
import com.example.data.directory.DirectoryFilter
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.FirestoreDirectoryRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.monetization.SubscriptionPlan
import com.example.data.remote.FirestoreMarketplaceRepository
import com.example.data.remote.ListingStatus
import com.example.data.remote.MarketplaceExtensionsRepository
import com.example.data.remote.NotificationType
import com.example.data.remote.ProfileReview
import com.example.data.remote.ProfessionShortcuts
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.UserProfile
import com.example.data.safety.DeletedPerson
import com.example.data.safety.ErasureStep
import com.example.data.safety.FirebaseOwnAccount
import com.example.data.safety.FirestoreAccountEraser
import com.example.data.safety.FirestoreSafetyRepository
import com.example.data.safety.LegalLinks
import com.example.data.safety.ReportTarget
import com.example.data.safety.ReportType
import com.example.notifications.MessageNotificationHelper
import com.example.ui.AccountDeletionPage
import com.example.ui.AccountDeletionState
import com.example.ui.AccountDeletionViewModel
import com.example.ui.DirectoryHost
import com.example.ui.DirectoryRoutes
import com.example.ui.DirectorySort
import com.example.ui.DirectoryState
import com.example.ui.DirectoryViewModel
import com.example.ui.IncomingMessageBanner
import com.example.ui.ListingTypeFilter
import com.example.ui.MarketplaceExtensionsViewModel
import com.example.ui.MarketplaceViewModel
import com.example.ui.ProfileInitState
import com.example.ui.ReportSubject
import com.example.ui.SafetyRoutes
import com.example.ui.SafetyViewModel
import com.example.ui.ServiceModeFilter
import com.example.ui.SortOption
import com.example.ui.TermsState
import com.example.data.remote.OrderStatus
import com.example.ui.UiState
import com.example.ui.components.AppButton
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.CompactRowSkeleton
import com.example.ui.components.CountBadge
import com.example.ui.components.EmptyState
import com.example.ui.components.FullScreenDialog
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HeroSkeletonCard
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.directoryRoutes
import com.example.ui.rememberPersonSafety
import com.example.ui.rememberSignInNumber
import com.example.ui.safetyRoutes
import com.example.ui.screens.AccountDeletionProgressScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.CreateServiceScreen
import com.example.ui.screens.DirectoryProfileCard
import com.example.ui.screens.DirectoryTab
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublicProfileScreen
import com.example.ui.screens.SafetyProfileCard
import com.example.ui.screens.ServiceDetailScreen
import com.example.ui.screens.TermsScreen
import com.example.ui.screens.business.BookAppointmentDialog
import com.example.ui.screens.business.BusinessNavigationHost
import com.example.ui.screens.business.BusinessProfileCard
import com.example.ui.screens.business.BusinessRoutes
import com.example.ui.screens.business.businessRoutes
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.UslugiTheme
import com.example.ui.theme.extended
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

internal sealed class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    data object Home : TopTab("home", "Начало", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home")
    data object Explore : TopTab("explore", "Търсене", Icons.Rounded.Search, Icons.Outlined.Search, "nav_explore")
    data object Create : TopTab("create", "Публикувай", Icons.Rounded.Add, Icons.Rounded.Add, "nav_create")
    data object Messages : TopTab("messages", "Съобщения", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages")
    data object Profile : TopTab("profile", "Профил", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

private val TOP_TABS = listOf(TopTab.Home, TopTab.Explore, TopTab.Create, TopTab.Messages, TopTab.Profile)

private val TOP_LEVEL_ROUTES = setOf("home", "explore", "create", "messages", "profile")

/** Addresses of the pages about one listing or one person. In an address / # ? and % have a meaning, so nothing is put in as it is. */
internal object AppPages {
    fun listing(id: String) = "service/${Uri.encode(id)}"
    fun editListing(id: String) = "edit/${Uri.encode(id)}"
    fun person(id: String) = "user/${Uri.encode(id)}"
    fun chat(personId: String, name: String, about: String) =
        "chat/${Uri.encode(personId)}?peerName=${Uri.encode(name)}&serviceTitle=${Uri.encode(about)}"
}

private sealed interface PendingAppNavigation {
    val notificationId: String

    data class Chat(
        val peerId: String,
        val peerName: String,
        val serviceTitle: String,
        override val notificationId: String = ""
    ) : PendingAppNavigation

    data class Service(
        val serviceId: String,
        override val notificationId: String = ""
    ) : PendingAppNavigation

    data class User(
        val userId: String,
        override val notificationId: String = ""
    ) : PendingAppNavigation

    data class Orders(
        override val notificationId: String = ""
    ) : PendingAppNavigation

    data class Notifications(
        override val notificationId: String = ""
    ) : PendingAppNavigation

    data class TopTabTarget(
        val route: String,
        override val notificationId: String = ""
    ) : PendingAppNavigation
}

class MainActivity : ComponentActivity() {
    private val pendingNavigation = mutableStateOf<PendingAppNavigation?>(null)

    private fun extractAppNavigation(intent: Intent?): PendingAppNavigation? {
        if (intent == null) return null
        val notifId = (
            intent.getStringExtra(MessageNotificationHelper.EXTRA_NOTIFICATION_ID)
                ?: intent.getStringExtra("notificationId")
            ).orEmpty().trim()

        val shortcutRoute = intent.getStringExtra(MessageNotificationHelper.EXTRA_SHORTCUT_ROUTE)
            .orEmpty().trim()
        when (shortcutRoute) {
            "orders" -> return PendingAppNavigation.Orders(notifId)
            "notifications" -> return PendingAppNavigation.Notifications(notifId)
            "home", "explore", "create", "messages", "profile" ->
                return PendingAppNavigation.TopTabTarget(shortcutRoute, notifId)
        }

        val navType = (
            intent.getStringExtra(MessageNotificationHelper.EXTRA_NAV_TYPE)
                ?: intent.getStringExtra("targetType")
            ).orEmpty().trim()
        val targetId = (
            intent.getStringExtra(MessageNotificationHelper.EXTRA_NAV_ROUTE)
                ?: intent.getStringExtra("targetId")
                ?: intent.getStringExtra("route")
            ).orEmpty().trim()
        val peerId = (
            intent.getStringExtra(MessageNotificationHelper.EXTRA_CHAT_PEER_ID)
                ?: intent.getStringExtra("peerId")
                ?: intent.getStringExtra("senderId")
            ).orEmpty().trim()
        val peerName = (
            intent.getStringExtra(MessageNotificationHelper.EXTRA_CHAT_PEER_NAME)
                ?: intent.getStringExtra("peerName")
                ?: intent.getStringExtra("senderName")
            ).orEmpty().ifBlank { "Потребител" }
        val serviceTitle = (
            intent.getStringExtra(MessageNotificationHelper.EXTRA_CHAT_SERVICE_TITLE)
                ?: intent.getStringExtra("serviceTitle")
            ).orEmpty().ifBlank { "Услуга" }
        val serviceId = (
            intent.getStringExtra(MessageNotificationHelper.EXTRA_SERVICE_ID)
                ?: intent.getStringExtra("serviceId")
            ).orEmpty().trim()
        val userId = (
            intent.getStringExtra(MessageNotificationHelper.EXTRA_TARGET_USER_ID)
                ?: intent.getStringExtra("userId")
                ?: intent.getStringExtra("targetUserId")
            ).orEmpty().trim()
        val typeRaw = intent.getStringExtra("type").orEmpty().trim()

        return when (navType) {
            "chat" -> if (peerId.isNotBlank()) {
                PendingAppNavigation.Chat(peerId, peerName, serviceTitle, notifId)
            } else {
                PendingAppNavigation.TopTabTarget("messages", notifId)
            }
            "orders" -> PendingAppNavigation.Orders(notifId)
            "service" -> {
                val sid = serviceId.ifBlank { targetId }
                if (sid.isNotBlank()) PendingAppNavigation.Service(sid, notifId)
                else PendingAppNavigation.TopTabTarget("explore", notifId)
            }
            "user" -> {
                val uid = userId.ifBlank { targetId }
                if (uid.isNotBlank()) PendingAppNavigation.User(uid, notifId)
                else PendingAppNavigation.TopTabTarget("profile", notifId)
            }
            "notifications" -> PendingAppNavigation.Notifications(notifId)
            else -> when {
                peerId.isNotBlank() -> PendingAppNavigation.Chat(peerId, peerName, serviceTitle, notifId)
                typeRaw == "ORDER_NEW" || typeRaw == "ORDER_STATUS" -> PendingAppNavigation.Orders(notifId)
                typeRaw == "MESSAGE" -> PendingAppNavigation.TopTabTarget("messages", notifId)
                typeRaw == "REVIEW" && userId.isNotBlank() -> PendingAppNavigation.User(userId, notifId)
                notifId.isNotBlank() -> PendingAppNavigation.Notifications(notifId)
                else -> null
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractAppNavigation(intent)?.let { pendingNavigation.value = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        // Transparent bars with dark icons: every screen draws its own paper-coloured header and
        // white bottom surfaces, so content and system bars read as one surface.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            )
        )
        MessageNotificationHelper.ensureChannels(this)
        extractAppNavigation(intent)?.let { pendingNavigation.value = it }

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            val currentUser by GoogleAuthManager.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            val signInNumber = rememberSignInNumber(isSignedIn = currentUser != null)

            var authLoading by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }

            val deletion: AccountDeletionViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        AccountDeletionViewModel(FirebaseOwnAccount(app)) { FirestoreAccountEraser(app) }
                    }
                }
            )
            val deletionState by deletion.state.collectAsStateWithLifecycle()
            val unfinishedDeletion by deletion.unfinished.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                // Never right after a deletion: it would make a new account by itself.
                if (Firebase.auth.currentUser == null && deletion.state.value is AccountDeletionState.Idle) {
                    authLoading = true
                    GoogleAuthManager.attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            authLoading = false
                            authError = null
                        },
                        onUnauthenticated = {
                            authLoading = false
                        }
                    )
                }
            }

            UslugiTheme {
                val user = currentUser
                val notDeleting = deletionState as? AccountDeletionState.Idle
                if (notDeleting == null || (user != null && user.uid == unfinishedDeletion)) {
                    if (notDeleting != null && user != null) {
                        LaunchedEffect(user.uid) { deletion.resume(user.uid) }
                    }
                    AccountDeletionProgressScreen(
                        state = if (notDeleting == null) deletionState else AccountDeletionState.Running(ErasureStep.LISTINGS),
                        onRetry = deletion::retry,
                        onConfirmAgain = {
                            scope.launch {
                                deletion.confirmAgain { GoogleAuthManager.confirmIdentity(context, credentialManager) }
                            }
                        },
                        onSignOut = {
                            GoogleAuthManager.signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = deletion::leave
                            )
                        },
                        onFinish = deletion::leave
                    )
                } else if (user == null) {
                    AuthScreen(
                        isLoading = authLoading,
                        errorMessage = authError ?: notDeleting.problem,
                        onGoogleSignInClick = {
                            authLoading = true
                            authError = null
                            GoogleAuthManager.signInWithGoogle(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    authLoading = false
                                    authError = null
                                },
                                onAuthError = { msg ->
                                    authLoading = false
                                    authError = msg
                                },
                                onAuthCancelled = {
                                    authLoading = false
                                }
                            )
                        }
                    )
                } else {
                    key(user.uid) {
                        AuthenticatedMarketplaceApp(
                            user = user,
                            session = "${user.uid}_$signInNumber",
                            deletion = deletion,
                            pendingNavigation = pendingNavigation.value,
                            onConsumePendingNavigation = { pendingNavigation.value = null },
                            onSignOut = {
                                GoogleAuthManager.signOut(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMarketplaceApp(
    user: FirebaseUser,
    session: String,
    deletion: AccountDeletionViewModel,
    pendingNavigation: PendingAppNavigation?,
    onConsumePendingNavigation: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    // Reports, blocked people and the terms. The rest of the app hides what blocked people write.
    val safety: SafetyViewModel = viewModel(
        key = "safety_$session",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                SafetyViewModel(FirestoreSafetyRepository(app), user.uid, UserPreferencesRepository(app))
            }
        }
    )
    val viewModel: MarketplaceViewModel = viewModel(
        key = session,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = FirestoreMarketplaceRepository(app)
                MarketplaceViewModel(repo, UserPreferencesRepository(app), user.uid, user, safety.blockedIds)
            }
        }
    )

    // The business directory has its own repository and its own collections. It shares with the rest
    // of the app only the reviews people received in УслугиБГ.
    val directory: DirectoryViewModel = viewModel(
        key = "directory_$session",
        factory = viewModelFactory {
            initializer {
                DirectoryViewModel(FirestoreDirectoryRepository(), user.uid, viewModel.allProfileReviewsState)
            }
        }
    )

    val extViewModel: MarketplaceExtensionsViewModel = viewModel(
        key = "ext_$session",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                MarketplaceExtensionsViewModel(
                    repository = MarketplaceExtensionsRepository(app),
                    aiService = FirebaseAiMarketplaceService(),
                    billingManager = PlayBillingManager(app),
                    currentUserId = user.uid,
                    myListingsFlow = viewModel.myServicesState
                )
            }
        }
    )

    val handleSignOut: () -> Unit = {
        coroutineScope.launch {
            viewModel.cleanupBeforeSignOut()
            onSignOut()
        }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profileInitState by viewModel.profileInitState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }
    LaunchedEffect(extViewModel) {
        extViewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    val directoryMessage by directory.message.collectAsStateWithLifecycle()
    LaunchedEffect(directoryMessage) {
        val msg = directoryMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            directory.clearMessage()
        }
    }
    val safetyMessage by safety.message.collectAsStateWithLifecycle()
    LaunchedEffect(safetyMessage) {
        val msg = safetyMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            safety.clearMessage()
        }
    }

    LaunchedEffect(profileInitState) {
        if (profileInitState is ProfileInitState.Leaving) deletion.resume(user.uid)
    }

    val loadedProfile: UserProfile? = (profileState as? UiState.Success)?.data
    val profileErrorMessage: String? = when {
        profileState is UiState.Error -> (profileState as UiState.Error).message
        loadedProfile == null && profileInitState is ProfileInitState.Error ->
            (profileInitState as ProfileInitState.Error).message
        loadedProfile == null && profileState is UiState.Success && profileInitState is ProfileInitState.Ready ->
            "Профилът не беше открит в базата данни. Моля, опитайте отново."
        else -> null
    }

    if (profileErrorMessage != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EmptyState(
                    title = "Профилът не се зареди",
                    subtitle = profileErrorMessage,
                    art = { SceneIllustration(SceneArt.Error, it) }
                )
                AppButton(
                    text = "Опитай отново",
                    onClick = { viewModel.retryProfileInitialization() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_retry_btn")
                )
                AppOutlinedButton(
                    text = "Изход и повторен вход",
                    onClick = handleSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_error_signout_btn")
                )
            }
        }
        return
    }

    val terms by safety.terms.collectAsStateWithLifecycle()
    if (loadedProfile == null || terms is TermsState.Checking) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeroSkeletonCard()
                CompactRowSkeleton()
                CompactRowSkeleton()
            }
        }
        return
    }

    val askedTerms = terms as? TermsState.Asked
    if (askedTerms != null || !loadedProfile.onboardingCompleted) {
        var showDeletion by rememberSaveable { mutableStateOf(false) }
        Box(modifier = Modifier.fillMaxSize()) {
            if (askedTerms != null) TermsScreen(
                links = LegalLinks.CURRENT,
                state = askedTerms,
                onAccept = safety::acceptTerms,
                onSignOut = handleSignOut,
                onDeleteAccount = { showDeletion = true }
            ) else OnboardingScreen(
                initialProfile = loadedProfile,
                userEmail = user.email,
                isSaving = isSaving,
                onCompleteOnboarding = { name, city, role, cats, custom, headline, bio, rate, portDesc, portImgs ->
                    viewModel.completeOnboarding(
                        displayName = name,
                        city = city,
                        role = role,
                        interestedCategories = cats,
                        customServices = custom,
                        headline = headline,
                        bio = bio,
                        hourlyRateBgn = rate,
                        portfolioDescription = portDesc,
                        portfolioImages = portImgs,
                        onCompleted = {}
                    )
                },
                onSignOut = handleSignOut,
                onDeleteAccount = { showDeletion = true },
                modifier = Modifier.fillMaxSize()
            )
            if (showDeletion) {
                FullScreenDialog(onDismissRequest = { showDeletion = false }) {
                    AccountDeletionPage(user, viewModel, deletion, onBack = { showDeletion = false })
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 76.dp)
            )
        }
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val pendingOrdersActionCount by viewModel.pendingOrdersActionCount.collectAsStateWithLifecycle()
    val completedOrdersCount = remember(ordersState) {
        (ordersState as? UiState.Success)?.data?.count { OrderStatus.fromKey(it.status) == OrderStatus.COMPLETED } ?: 0
    }
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
    val isFcmRegistered by viewModel.isFcmRegistered.collectAsStateWithLifecycle()
    val servicesState by viewModel.servicesState.collectAsStateWithLifecycle()
    val myServicesState by viewModel.myServicesState.collectAsStateWithLifecycle()
    val filteredServicesState by viewModel.filteredServicesState.collectAsStateWithLifecycle()
    val ownerRatingsMap by viewModel.ownerRatingsMap.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val threadsState by viewModel.threadsState.collectAsStateWithLifecycle()
    val unreadThreadsCount by viewModel.unreadThreadsCount.collectAsStateWithLifecycle()
    val incomingBanner by viewModel.incomingMessageBanner.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedSubcategories by viewModel.selectedSubcategories.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val priceFilter by viewModel.priceFilter.collectAsStateWithLifecycle()
    val pricingTypeFilter by viewModel.pricingTypeFilter.collectAsStateWithLifecycle()
    val listingTypeFilter by viewModel.listingTypeFilter.collectAsStateWithLifecycle()
    val serviceModeFilter by viewModel.serviceModeFilter.collectAsStateWithLifecycle()
    val requestedProfileSection by viewModel.requestedProfileSection.collectAsStateWithLifecycle()
    val effectivePlan by extViewModel.effectivePlan.collectAsStateWithLifecycle()
    val activeListingsCount by extViewModel.activeListingsCount.collectAsStateWithLifecycle()
    val sponsoredListingIds by extViewModel.sponsoredListingIds.collectAsStateWithLifecycle()
    val basicListingStats by extViewModel.basicListingStats.collectAsStateWithLifecycle()
    val myPromoWallet by extViewModel.promoWallet.collectAsStateWithLifecycle()
    val myAvailability by extViewModel.myAvailability.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(MessageNotificationHelper.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            viewModel.syncFcmToken()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.systemNotificationEvents.collect { event ->
            MessageNotificationHelper.showAppNotification(
                context = context,
                notificationKey = event.notificationKey,
                type = event.type,
                title = event.title,
                body = event.body,
                targetType = event.targetType,
                targetId = event.targetId,
                peerId = event.peerId,
                peerName = event.peerName,
                serviceId = event.serviceId,
                serviceTitle = event.serviceTitle,
                userId = event.userId,
                firestoreNotifId = event.firestoreNotifId
            )
        }
    }

    val totalThreadsCount = remember(threadsState) {
        (threadsState as? UiState.Success)?.data?.size ?: 0
    }

    val isTopLevelRoute = currentRoute == null || currentRoute in setOf("home", "explore", "create", "messages", "profile")

    fun navigateTopTab(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = currentRoute != "create"
            }
            launchSingleTop = true
            restoreState = route != "create"
        }
    }

    fun openChat(peerId: String, peerName: String, serviceTitle: String) {
        if (peerId.isBlank() || peerId == viewModel.currentUserId || peerId == DeletedPerson.ID) return
        navController.navigate(AppPages.chat(peerId, peerName.ifBlank { "Потребител" }, serviceTitle.ifBlank { "Услуга" })) {
            launchSingleTop = true
        }
    }

    fun report(target: ReportTarget, author: String) {
        safety.startReport(ReportSubject(target, author.ifBlank { "Потребител" }))
        navController.navigate(SafetyRoutes.REPORT) { launchSingleTop = true }
    }

    fun reportProfileReview(review: ProfileReview) = report(
        ReportTarget(ReportType.PROFILE_REVIEW, review.id, ownerId = review.authorId, quote = review.comment),
        review.authorName
    )

    LaunchedEffect(pendingNavigation) {
        val pending = pendingNavigation ?: return@LaunchedEffect
        if (pending.notificationId.isNotBlank()) {
            viewModel.markNotificationRead(pending.notificationId)
        }
        when (pending) {
            is PendingAppNavigation.Chat -> openChat(pending.peerId, pending.peerName, pending.serviceTitle)
            is PendingAppNavigation.Service -> navController.navigate(AppPages.listing(pending.serviceId)) {
                launchSingleTop = true
            }
            is PendingAppNavigation.User -> navController.navigate(AppPages.person(pending.userId)) {
                launchSingleTop = true
            }
            is PendingAppNavigation.Orders -> navController.navigate("orders") {
                launchSingleTop = true
            }
            is PendingAppNavigation.Notifications -> navController.navigate("notifications") {
                launchSingleTop = true
            }
            is PendingAppNavigation.TopTabTarget -> navigateTopTab(pending.route)
        }
        onConsumePendingNavigation()
    }

    LaunchedEffect(backStackEntry) {
        val route = backStackEntry?.destination?.route
        if (route != null && route.startsWith("chat/")) {
            val peerId = backStackEntry?.arguments?.getString("peerId").orEmpty()
            if (peerId.isNotBlank()) {
                viewModel.setActiveChatThreadId(viewModel.buildThreadId(peerId))
            } else {
                viewModel.setActiveChatThreadId(null)
            }
        } else {
            viewModel.setActiveChatThreadId(null)
        }
    }

    val reducedMotion = LocalReducedMotion.current
    var focusExploreSearch by remember { mutableStateOf(false) }
    val currentProfile by rememberUpdatedState(userProfile)

    fun openBusinesses(place: String) {
        viewModel.setSearchQuery("")
        viewModel.selectCategory(null)
        viewModel.selectListingTypeFilter(ListingTypeFilter.ALL)
        viewModel.selectCity(place.ifBlank { ServiceCatalog.ALL_LOCATIONS })
        navigateTopTab("explore")
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    AnimatedVisibility(
                        visible = isTopLevelRoute && !useRail,
                        enter = if (reducedMotion) fadeIn(snap()) else slideInVertically(tween(Motion.STANDARD, easing = Motion.EmphasizedDecelerate)) { it },
                        exit = if (reducedMotion) fadeOut(snap()) else slideOutVertically(tween(Motion.FAST, easing = Motion.EmphasizedAccelerate)) { it }
                    ) {
                        AppBottomBar(
                            currentRoute = currentRoute ?: "home",
                            unreadMessagesCount = unreadThreadsCount,
                            onSelectTab = { tab -> navigateTopTab(tab.route) }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        // The bottom bar already covers the navigation bar: screens below must not
                        // add it again, and imePadding() only lifts content by what the bar does not cover.
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (isTopLevelRoute && useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                            header = {
                                FloatingActionButton(
                                    onClick = { navigateTopTab("create") },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation(),
                                    modifier = Modifier
                                        .padding(top = 12.dp)
                                        .testTag(TopTab.Create.tag)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = TopTab.Create.label)
                                }
                            }
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            TOP_TABS.filter { it != TopTab.Create }.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        if (tab == TopTab.Messages && unreadThreadsCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                                    ) {
                                                        Text(if (unreadThreadsCount > 99) "99+" else unreadThreadsCount.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = null
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                        VerticalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }

                    // Tabs swap with a quick fade-through; pushed screens use a short shared-axis slide.
                    // With animations turned off in system settings everything becomes a plain fade.
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        enterTransition = {
                            when {
                                reducedMotion -> fadeIn(tween(Motion.FAST))
                                initialState.destination.route in TOP_LEVEL_ROUTES &&
                                    targetState.destination.route in TOP_LEVEL_ROUTES ->
                                    fadeIn(tween(Motion.STANDARD, delayMillis = 70, easing = Motion.Standard)) +
                                        scaleIn(tween(Motion.STANDARD, delayMillis = 70, easing = Motion.EmphasizedDecelerate), initialScale = 0.985f)
                                else -> slideInHorizontally(tween(Motion.EMPHASIZED, easing = Motion.EmphasizedDecelerate)) { it / 10 } +
                                    fadeIn(tween(Motion.STANDARD, easing = Motion.Standard))
                            }
                        },
                        exitTransition = {
                            when {
                                reducedMotion -> fadeOut(tween(Motion.INSTANT))
                                initialState.destination.route in TOP_LEVEL_ROUTES &&
                                    targetState.destination.route in TOP_LEVEL_ROUTES ->
                                    fadeOut(tween(Motion.INSTANT, easing = Motion.Standard))
                                else -> slideOutHorizontally(tween(Motion.EMPHASIZED, easing = Motion.EmphasizedAccelerate)) { -it / 14 } +
                                    fadeOut(tween(Motion.FAST, easing = Motion.Standard))
                            }
                        },
                        popEnterTransition = {
                            when {
                                reducedMotion -> fadeIn(tween(Motion.FAST))
                                initialState.destination.route in TOP_LEVEL_ROUTES &&
                                    targetState.destination.route in TOP_LEVEL_ROUTES ->
                                    fadeIn(tween(Motion.STANDARD, delayMillis = 70, easing = Motion.Standard))
                                else -> slideInHorizontally(tween(Motion.EMPHASIZED, easing = Motion.EmphasizedDecelerate)) { -it / 14 } +
                                    fadeIn(tween(Motion.STANDARD, easing = Motion.Standard))
                            }
                        },
                        popExitTransition = {
                            when {
                                reducedMotion -> fadeOut(tween(Motion.INSTANT))
                                initialState.destination.route in TOP_LEVEL_ROUTES &&
                                    targetState.destination.route in TOP_LEVEL_ROUTES ->
                                    fadeOut(tween(Motion.INSTANT))
                                else -> slideOutHorizontally(tween(Motion.STANDARD, easing = Motion.EmphasizedAccelerate)) { it / 10 } +
                                    fadeOut(tween(Motion.FAST, easing = Motion.Standard))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        composable("home") {
                            val directoryHome by directory.home.collectAsStateWithLifecycle()
                            LaunchedEffect(userProfile.city, userProfile.interestedCategories) {
                                directory.loadHome(userProfile.city, userProfile.interestedCategories.toSet())
                            }
                            val myCount = (myServicesState as? UiState.Success)?.data?.size ?: 0
                            HomeScreen(
                                currentUserId = viewModel.currentUserId,
                                profile = userProfile,
                                servicesState = servicesState,
                                ordersState = ordersState,
                                favoriteIds = favoriteIds,
                                ownerRatings = ownerRatingsMap,
                                myServicesCount = myCount,
                                pendingOrdersCount = pendingOrdersActionCount,
                                unreadMessagesCount = unreadThreadsCount,
                                onServiceClick = { id -> navController.navigate(AppPages.listing(id)) },
                                onNavigateToExplore = { navigateTopTab("explore") },
                                onOpenExploreWithType = { filter ->
                                    viewModel.selectListingTypeFilter(filter)
                                    navigateTopTab("explore")
                                },
                                onNavigateToCreate = { navigateTopTab("create") },
                                onNavigateToOrders = { navController.navigate("orders") { launchSingleTop = true } },
                                onNavigateToMessages = { navigateTopTab("messages") },
                                onNavigateToMyListings = {
                                    viewModel.requestProfileSection(0)
                                    navigateTopTab("profile")
                                },
                                onNavigateToFavorites = {
                                    viewModel.requestProfileSection(1)
                                    navigateTopTab("profile")
                                },
                                onNavigateToProfile = { navigateTopTab("profile") },
                                unreadNotificationsCount = unreadNotificationsCount,
                                onOpenNotifications = { navController.navigate("notifications") { launchSingleTop = true } },
                                onOpenSearch = {
                                    focusExploreSearch = true
                                    navigateTopTab("explore")
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenCategory = { category ->
                                    viewModel.selectCategory(category)
                                    navigateTopTab("explore")
                                },
                                onOpenProviderProfile = { uid ->
                                    if (uid.isNotBlank()) navController.navigate(AppPages.person(uid))
                                },
                                onOpenProfession = { category, subcategories ->
                                    viewModel.selectCategoryAndSubcategories(category, subcategories)
                                    navigateTopTab("explore")
                                },
                                businesses = directoryHome,
                                onOpenBusiness = { id -> navController.navigate(DirectoryRoutes.business(id)) },
                                onOpenDirectory = { navController.navigate(DirectoryRoutes.CATALOGUE) { launchSingleTop = true } },
                                sponsoredListingIds = sponsoredListingIds,
                                onOpenAiAssistant = {
                                    navController.navigate(BusinessRoutes.AI_ASSISTANT) { launchSingleTop = true }
                                },
                                onListingImpression = { listing ->
                                    extViewModel.trackEvent(
                                        AnalyticsEventType.IMPRESSION,
                                        ownerId = listing.ownerId,
                                        listingId = listing.id
                                    )
                                }
                            )
                        }

                        composable("explore") {
                            val listing by directory.listing.collectAsStateWithLifecycle()
                            val loadingMore by directory.loadingMore.collectAsStateWithLifecycle()
                            val profession = remember(selectedCategory, selectedSubcategories) {
                                ProfessionShortcuts.matching(selectedCategory, selectedSubcategories)
                                    ?.let(DirectoryProfessions::forShortcut)
                            }
                            val directorySort = if (sortOption == SortOption.NEWEST) DirectorySort.NEWEST else DirectorySort.RATING
                            val remoteOnly = serviceModeFilter == ServiceModeFilter.REMOTE
                            LaunchedEffect(searchQuery, selectedCategory, profession, selectedCity, remoteOnly, directorySort) {
                                directory.search(
                                    DirectoryFilter(
                                        text = searchQuery,
                                        category = selectedCategory,
                                        profession = profession?.id,
                                        place = selectedCity.takeIf { it != ServiceCatalog.ALL_LOCATIONS && it != "Всички градове" }.orEmpty(),
                                        remoteOnly = remoteOnly
                                    ),
                                    directorySort
                                )
                            }
                            ExploreScreen(
                                currentUserId = viewModel.currentUserId,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                selectedSubcategories = selectedSubcategories,
                                selectedCity = selectedCity,
                                sortOption = sortOption,
                                priceFilter = priceFilter,
                                pricingTypeFilter = pricingTypeFilter,
                                listingTypeFilter = listingTypeFilter,
                                filteredServicesState = filteredServicesState,
                                favoriteIds = favoriteIds,
                                ownerRatings = ownerRatingsMap,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectCategoryAndSubcategories = viewModel::selectCategoryAndSubcategories,
                                onToggleSubcategory = viewModel::toggleSubcategory,
                                onClearSubcategories = viewModel::clearSubcategories,
                                onSelectCity = viewModel::selectCity,
                                onSelectSortOption = viewModel::selectSortOption,
                                onSelectPriceFilter = viewModel::selectPriceFilter,
                                onSelectPricingTypeFilter = viewModel::selectPricingTypeFilter,
                                onSelectListingTypeFilter = viewModel::selectListingTypeFilter,
                                onClearFilters = viewModel::clearFilters,
                                onServiceClick = { id -> navController.navigate(AppPages.listing(id)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onNavigateToCreate = { navigateTopTab("create") },
                                autoFocusSearch = focusExploreSearch,
                                onAutoFocusConsumed = { focusExploreSearch = false },
                                homeCity = if (userProfile.onboardingCompleted) userProfile.city else "",
                                serviceModeFilter = serviceModeFilter,
                                onSelectServiceModeFilter = viewModel::selectServiceModeFilter,
                                directory = DirectoryTab(
                                    selected = false,
                                    state = listing,
                                    loadingMore = loadingMore,
                                    profession = profession,
                                    remoteOnly = remoteOnly,
                                    sort = directorySort,
                                    onSelectSort = {},
                                    onOpenCatalogue = { navController.navigate(DirectoryRoutes.CATALOGUE) { launchSingleTop = true } },
                                    onSelect = {},
                                    onSelectProfession = {},
                                    onToggleRemote = {},
                                    onRetry = directory::retry,
                                    onLoadMore = directory::loadMore,
                                    onOpenBusiness = { id -> navController.navigate(DirectoryRoutes.business(id)) },
                                    onOpenAbout = { navController.navigate(DirectoryRoutes.ABOUT) { launchSingleTop = true } }
                                ),
                                sponsoredListingIds = sponsoredListingIds,
                                onOpenAiAssistant = {
                                    navController.navigate(BusinessRoutes.AI_ASSISTANT) { launchSingleTop = true }
                                },
                                onListingImpression = { listing ->
                                    extViewModel.trackEvent(
                                        AnalyticsEventType.IMPRESSION,
                                        ownerId = listing.ownerId,
                                        listingId = listing.id
                                    )
                                }
                            )
                        }

                        composable("create") {
                            CreateServiceScreen(
                                editingService = null,
                                defaultCity = userProfile.city,
                                defaultPhone = userProfile.phone,
                                userCustomServices = userProfile.customServices,
                                ownerName = userProfile.displayName,
                                isSaving = isSaving,
                                effectivePlan = effectivePlan,
                                activeListingsCount = activeListingsCount,
                                onUpgradePlan = {
                                    navController.navigate(BusinessRoutes.SUBSCRIPTIONS) { launchSingleTop = true }
                                },
                                onSave = { existingId, cities, phone, title, listingType, cat, subcats, customCat, pricingType, desc, tags, imgs, bT, bD, bP, bDays, sT, sD, sP, sDays, pT, pD, pP, pDays, listingStatus, companyName, companyAddress, companyWebsite, workingHours, onReset ->
                                    viewModel.saveService(
                                        existingId = existingId,
                                        ownerCities = cities,
                                        ownerPhone = phone,
                                        title = title,
                                        listingType = listingType,
                                        category = cat,
                                        subcategories = subcats,
                                        customCategory = customCat,
                                        pricingType = pricingType,
                                        description = desc,
                                        tags = tags,
                                        galleryImages = imgs,
                                        basicTitle = bT,
                                        basicDesc = bD,
                                        basicPriceBgn = bP,
                                        basicDays = bDays,
                                        standardTitle = sT,
                                        standardDesc = sD,
                                        standardPriceBgn = sP,
                                        standardDays = sDays,
                                        premiumTitle = pT,
                                        premiumDesc = pD,
                                        premiumPriceBgn = pP,
                                        premiumDays = pDays,
                                        listingStatus = listingStatus,
                                        companyName = companyName,
                                        companyAddress = companyAddress,
                                        companyWebsite = companyWebsite,
                                        workingHours = workingHours
                                    ) { savedId ->
                                        onReset()
                                        navController.navigate(AppPages.listing(savedId)) {
                                            popUpTo("home")
                                        }
                                    }
                                }
                            )
                        }

                        composable(
                            route = "edit/{serviceId}",
                            arguments = listOf(navArgument("serviceId") { type = NavType.StringType })
                        ) { entry ->
                            val serviceId = entry.arguments?.getString("serviceId").orEmpty()
                            val fallbackEditService = (myServicesState as? UiState.Success)?.data
                                ?.firstOrNull { it.id == serviceId }
                                ?: (servicesState as? UiState.Success)?.data?.firstOrNull { it.id == serviceId }
                            val liveEditService by viewModel.observeService(serviceId)
                                .collectAsStateWithLifecycle(initialValue = fallbackEditService)
                            val editingService = liveEditService ?: fallbackEditService

                            CreateServiceScreen(
                                editingService = editingService,
                                defaultCity = userProfile.city,
                                defaultPhone = userProfile.phone,
                                userCustomServices = userProfile.customServices,
                                ownerName = userProfile.displayName,
                                isSaving = isSaving,
                                effectivePlan = effectivePlan,
                                activeListingsCount = activeListingsCount,
                                onUpgradePlan = {
                                    navController.navigate(BusinessRoutes.SUBSCRIPTIONS) { launchSingleTop = true }
                                },
                                onSave = { existingId, cities, phone, title, listingType, cat, subcats, customCat, pricingType, desc, tags, imgs, bT, bD, bP, bDays, sT, sD, sP, sDays, pT, pD, pP, pDays, listingStatus, companyName, companyAddress, companyWebsite, workingHours, _ ->
                                    viewModel.saveService(
                                        existingId = existingId,
                                        ownerCities = cities,
                                        ownerPhone = phone,
                                        title = title,
                                        listingType = listingType,
                                        category = cat,
                                        subcategories = subcats,
                                        customCategory = customCat,
                                        pricingType = pricingType,
                                        description = desc,
                                        tags = tags,
                                        galleryImages = imgs,
                                        basicTitle = bT,
                                        basicDesc = bD,
                                        basicPriceBgn = bP,
                                        basicDays = bDays,
                                        standardTitle = sT,
                                        standardDesc = sD,
                                        standardPriceBgn = sP,
                                        standardDays = sDays,
                                        premiumTitle = pT,
                                        premiumDesc = pD,
                                        premiumPriceBgn = pP,
                                        premiumDays = pDays,
                                        listingStatus = listingStatus,
                                        companyName = companyName,
                                        companyAddress = companyAddress,
                                        companyWebsite = companyWebsite,
                                        workingHours = workingHours
                                    ) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("messages") {
                            MessagesScreen(
                                currentUserId = viewModel.currentUserId,
                                threadsState = threadsState,
                                pendingOrdersCount = pendingOrdersActionCount,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onOpenChat = ::openChat,
                                onNavigateToOrders = { navController.navigate("orders") { launchSingleTop = true } }
                            )
                        }

                        composable("profile") {
                            val myProfileReviews by remember {
                                viewModel.observeProfileReviews(viewModel.currentUserId)
                            }.collectAsStateWithLifecycle(initialValue = emptyList())

                            ProfileScreen(
                                currentUserId = viewModel.currentUserId,
                                userEmail = user.email,
                                profile = userProfile,
                                myServicesState = myServicesState,
                                allServicesState = servicesState,
                                profileReviews = myProfileReviews,
                                ownerRatings = ownerRatingsMap,
                                favoriteIds = favoriteIds,
                                messagesCount = totalThreadsCount,
                                pendingOrdersCount = pendingOrdersActionCount,
                                completedOrdersCount = completedOrdersCount,
                                onOpenMessages = { navigateTopTab("messages") },
                                appPreferences = appPreferences,
                                hasNotificationPermission = hasNotificationPermission,
                                isPushRegistered = isFcmRegistered,
                                requestedProfileSection = requestedProfileSection,
                                onConsumeRequestedProfileSection = viewModel::consumeRequestedProfileSection,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onToggleNotifyMessages = viewModel::setNotifyMessages,
                                onToggleNotifyOrders = viewModel::setNotifyOrders,
                                onToggleNotifyReviews = viewModel::setNotifyReviews,
                                onToggleNotifySystem = viewModel::setNotifySystem,
                                onOpenOrders = { navController.navigate("orders") { launchSingleTop = true } },
                                onOpenNotifications = { navController.navigate("notifications") { launchSingleTop = true } },
                                onUpdateProfile = viewModel::updateProfile,
                                onServiceClick = { id -> navController.navigate(AppPages.listing(id)) },
                                onEditService = { id -> navController.navigate(AppPages.editListing(id)) },
                                onUpdateServiceStatus = viewModel::updateServiceStatus,
                                onDeleteService = { id -> viewModel.deleteService(id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onNavigateToCreate = { navigateTopTab("create") },
                                onSignOut = handleSignOut,
                                onDeleteAccount = { navController.navigate(SafetyRoutes.DELETE_ACCOUNT) { launchSingleTop = true } },
                                directoryCard = { cardModifier ->
                                    val myClaims by directory.myClaims.collectAsStateWithLifecycle()
                                    val myRequests by directory.myRequests.collectAsStateWithLifecycle()
                                    val isModerator by directory.isModerator.collectAsStateWithLifecycle()
                                    val waiting = if (isModerator) {
                                        val queue by directory.queue.collectAsStateWithLifecycle()
                                        val reports by safety.queue.collectAsStateWithLifecycle()
                                        ((queue as? DirectoryState.Ready)?.data?.size ?: 0) +
                                            ((reports as? DirectoryState.Ready)?.data?.size ?: 0)
                                    } else null
                                    LaunchedEffect(Unit) { directory.checkRole() }
                                    DirectoryProfileCard(
                                        ownRequests = myClaims.size + myRequests.size,
                                        waiting = waiting,
                                        onOpenMyRequests = { navController.navigate(DirectoryRoutes.MINE) { launchSingleTop = true } },
                                        onOpenModeration = { navController.navigate(DirectoryRoutes.MODERATION) { launchSingleTop = true } },
                                        onFindBusiness = { openBusinesses(userProfile.city) },
                                        modifier = cardModifier
                                    )
                                },
                                safetyCard = { cardModifier ->
                                    val blockedIds by safety.blockedIds.collectAsStateWithLifecycle()
                                    SafetyProfileCard(
                                        blockedCount = blockedIds?.size ?: 0,
                                        onOpenReports = { navController.navigate(SafetyRoutes.MY_REPORTS) { launchSingleTop = true } },
                                        onOpenBlocked = { navController.navigate(SafetyRoutes.BLOCKED) { launchSingleTop = true } },
                                        modifier = cardModifier
                                    )
                                },
                                onReportReview = ::reportProfileReview,
                                businessCard = { cardModifier ->
                                    BusinessProfileCard(
                                        effectivePlan = effectivePlan,
                                        activeListingsCount = activeListingsCount,
                                        sponsoredCount = sponsoredListingIds.size,
                                        promoCreditsFormatted = myPromoWallet?.formattedBalance() ?: "0,00 €",
                                        calendarEnabled = myAvailability.calendarEnabled,
                                        onOpenPlans = { navController.navigate(BusinessRoutes.SUBSCRIPTIONS) { launchSingleTop = true } },
                                        onOpenDashboard = { navController.navigate(BusinessRoutes.DASHBOARD) { launchSingleTop = true } },
                                        onOpenBoost = { navController.navigate(BusinessRoutes.boost()) { launchSingleTop = true } },
                                        onOpenPortfolio = { navController.navigate(BusinessRoutes.PORTFOLIO_PROJECTS) { launchSingleTop = true } },
                                        onOpenSchedule = { navController.navigate(BusinessRoutes.SCHEDULE) { launchSingleTop = true } },
                                        onOpenReferrals = { navController.navigate(BusinessRoutes.REFERRALS) { launchSingleTop = true } },
                                        onOpenAiAssistant = { navController.navigate(BusinessRoutes.AI_ASSISTANT) { launchSingleTop = true } },
                                        modifier = cardModifier
                                    )
                                },
                                basicListingStats = basicListingStats,
                                sponsoredListingIds = sponsoredListingIds,
                                effectivePlan = effectivePlan,
                                onBoostListing = { id -> navController.navigate(BusinessRoutes.boost(id)) { launchSingleTop = true } },
                                onUpgradePlan = { navController.navigate(BusinessRoutes.SUBSCRIPTIONS) { launchSingleTop = true } }
                            )
                        }

                        composable(SafetyRoutes.DELETE_ACCOUNT) {
                            AccountDeletionPage(user, viewModel, deletion, onBack = { navController.popBackStack() })
                        }

                        safetyRoutes(
                            nav = navController,
                            safety = safety,
                            observeProfile = viewModel::observePublicProfile,
                            openUser = { uid -> if (uid.isNotBlank()) navController.navigate(AppPages.person(uid)) }
                        )

                        composable("orders") {
                            OrdersScreen(
                                currentUserId = viewModel.currentUserId,
                                ordersState = ordersState,
                                onBack = { navController.popBackStack() },
                                onUpdateOrderStatus = { orderId, newStatus ->
                                    viewModel.updateOrderStatus(orderId, newStatus)
                                    if (newStatus == OrderStatus.COMPLETED) {
                                        val order = (ordersState as? UiState.Success)?.data?.firstOrNull { it.id == orderId }
                                        if (order != null && order.sellerId.isNotBlank()) {
                                            extViewModel.trackEvent(
                                                AnalyticsEventType.COMPLETED_ORDER,
                                                ownerId = order.sellerId,
                                                listingId = order.serviceId,
                                                metadata = order.id
                                            )
                                        }
                                    }
                                },
                                onSubmitReview = viewModel::submitReview,
                                onOpenChat = ::openChat,
                                onOpenService = { id -> navController.navigate(AppPages.listing(id)) }
                            )
                        }

                        composable("notifications") {
                            NotificationsScreen(
                                notificationsState = notificationsState,
                                onBack = { navController.popBackStack() },
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onDeleteNotification = viewModel::deleteNotification,
                                onNotificationClick = { notif ->
                                    if (!notif.read) {
                                        viewModel.markNotificationRead(notif.id)
                                    }
                                    val notifType = NotificationType.fromKey(notif.type)
                                    when {
                                        notif.targetType == "chat" && notif.peerId.isNotBlank() ->
                                            openChat(notif.peerId, notif.peerName, notif.serviceTitle)
                                        notif.targetType == "orders" ->
                                            navController.navigate("orders") { launchSingleTop = true }
                                        notif.targetType == "service" && notif.serviceId.isNotBlank() ->
                                            navController.navigate(AppPages.listing(notif.serviceId)) { launchSingleTop = true }
                                        notif.targetType == "user" && notif.userId.isNotBlank() ->
                                            navController.navigate(AppPages.person(notif.userId)) { launchSingleTop = true }
                                        notifType == NotificationType.MESSAGE ->
                                            navigateTopTab("messages")
                                        notifType == NotificationType.ORDER_NEW || notifType == NotificationType.ORDER_STATUS ->
                                            navController.navigate("orders") { launchSingleTop = true }
                                    }
                                }
                            )
                        }

                        composable(
                            route = "service/{serviceId}",
                            arguments = listOf(navArgument("serviceId") { type = NavType.StringType })
                        ) { entry ->
                            val serviceId = entry.arguments?.getString("serviceId").orEmpty()
                            val fallbackService = (servicesState as? UiState.Success)?.data
                                ?.firstOrNull { it.id == serviceId }
                                ?: (myServicesState as? UiState.Success)?.data?.firstOrNull { it.id == serviceId }
                            var hasAnswer by remember(serviceId) { mutableStateOf(false) }
                            var isDeleting by remember(serviceId) { mutableStateOf(false) }
                            var showBookingDialog by remember(serviceId) { mutableStateOf(false) }
                            val liveService by remember(serviceId) {
                                viewModel.observeService(serviceId).onEach { hasAnswer = true }
                            }.collectAsStateWithLifecycle(initialValue = fallbackService)
                            val resolvedService = liveService ?: fallbackService
                            val ownerId = resolvedService?.ownerId.orEmpty()
                            LaunchedEffect(resolvedService?.id, ownerId) {
                                val target = resolvedService
                                if (target != null && ownerId.isNotBlank() && ownerId != viewModel.currentUserId) {
                                    extViewModel.trackEvent(
                                        AnalyticsEventType.LISTING_VIEW,
                                        ownerId = ownerId,
                                        listingId = target.id
                                    )
                                }
                            }
                            val providerAvailability by remember(ownerId) {
                                if (ownerId.isNotBlank()) extViewModel.observeProviderAvailability(ownerId) else flowOf(null)
                            }.collectAsStateWithLifecycle(initialValue = null)
                            val providerBookings by remember(ownerId) {
                                if (ownerId.isNotBlank()) extViewModel.observeProviderBookings(ownerId) else flowOf(emptyList())
                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                            val ownerSafety = rememberPersonSafety(safety, ownerId, resolvedService?.ownerName.orEmpty()) {
                                resolvedService?.let {
                                    report(ReportTarget(ReportType.LISTING, it.id, ownerId = it.ownerId, quote = it.title), it.ownerName)
                                }
                            }
                            val ownerPublicProfileFlow = remember(ownerId) {
                                if (ownerId.isNotBlank()) viewModel.observePublicProfile(ownerId) else flowOf(null)
                            }
                            val ownerPublicProfile by ownerPublicProfileFlow
                                .collectAsStateWithLifecycle(initialValue = null)
                            val reviews by viewModel.observeReviews(serviceId)
                                .collectAsStateWithLifecycle(initialValue = emptyList())

                            ServiceDetailScreen(
                                currentUserId = viewModel.currentUserId,
                                service = resolvedService,
                                ownerPublicProfile = ownerPublicProfile,
                                ownerRating = ownerRatingsMap[ownerId],
                                reviews = reviews,
                                isFavorite = serviceId in favoriteIds,
                                isSavingOrder = isSaving,
                                onBack = { navController.popBackStack() },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onEditService = { id -> navController.navigate(AppPages.editListing(id)) },
                                onUpdateServiceStatus = viewModel::updateServiceStatus,
                                onDeleteService = { id ->
                                    isDeleting = true
                                    viewModel.deleteService(id) {
                                        navController.popBackStack()
                                    }
                                },
                                isMissing = hasAnswer && !isDeleting,
                                safety = ownerSafety,
                                onReportReview = { review ->
                                    report(
                                        ReportTarget(ReportType.SERVICE_REVIEW, review.id, serviceId, review.authorId, review.comment),
                                        review.authorName
                                    )
                                },
                                onOpenOwnerProfile = { uid ->
                                    if (uid.isNotBlank()) navController.navigate(AppPages.person(uid))
                                },
                                onOpenChat = ::openChat,
                                onPlaceOrder = { svc, tier, price, days, req ->
                                    extViewModel.trackEvent(
                                        AnalyticsEventType.SERVICE_REQUEST,
                                        ownerId = svc.ownerId,
                                        listingId = svc.id
                                    )
                                    viewModel.placeOrder(svc, tier, price, days, req) {
                                        openChat(svc.ownerId, svc.ownerName, svc.title)
                                    }
                                },
                                onShowMessage = viewModel::showMessage,
                                isSponsored = serviceId in sponsoredListingIds,
                                availability = providerAvailability,
                                onBookSlot = if (ownerId.isNotBlank()) { { showBookingDialog = true } } else null,
                                onContactClicked = { kind ->
                                    extViewModel.trackEvent(
                                        AnalyticsEventType.CONTACT_CLICK,
                                        ownerId = ownerId,
                                        listingId = serviceId,
                                        metadata = kind
                                    )
                                }
                            )

                            val svc = resolvedService
                            val avail = providerAvailability
                            if (showBookingDialog && svc != null && avail != null) {
                                BookAppointmentDialog(
                                    providerName = svc.ownerName.ifBlank { "Специалист" },
                                    availability = avail,
                                    existingBookings = providerBookings,
                                    onDismiss = { showBookingDialog = false },
                                    onConfirm = { startMs, endMs, notes ->
                                        extViewModel.createBooking(
                                            providerId = svc.ownerId,
                                            providerName = svc.ownerName.ifBlank { "Специалист" },
                                            clientName = userProfile.displayName.ifBlank { "Клиент" },
                                            listingId = svc.id,
                                            listingTitle = svc.title,
                                            startAtMillis = startMs,
                                            endAtMillis = endMs,
                                            notes = notes
                                        ) {
                                            showBookingDialog = false
                                        }
                                    }
                                )
                            }
                        }

                        composable(
                            route = "user/{userId}",
                            arguments = listOf(navArgument("userId") { type = NavType.StringType })
                        ) { entry ->
                            val targetUserId = entry.arguments?.getString("userId").orEmpty()
                            var showBookingDialog by remember(targetUserId) { mutableStateOf(false) }
                            LaunchedEffect(targetUserId) {
                                if (targetUserId.isNotBlank() && targetUserId != viewModel.currentUserId) {
                                    extViewModel.trackEvent(
                                        AnalyticsEventType.PROFILE_VISIT,
                                        ownerId = targetUserId
                                    )
                                }
                            }
                            val profileFlow = remember(targetUserId) {
                                if (targetUserId.isNotBlank()) viewModel.observePublicProfile(targetUserId) else flowOf(null)
                            }
                            val publicProfile by profileFlow.collectAsStateWithLifecycle(initialValue = null)
                            val profileReviewsFlow = remember(targetUserId) {
                                if (targetUserId.isNotBlank()) viewModel.observeProfileReviews(targetUserId) else flowOf(emptyList())
                            }
                            val profileReviews by profileReviewsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                            val structuredPortfolio by remember(targetUserId) {
                                if (targetUserId.isNotBlank()) extViewModel.observeProviderPortfolio(targetUserId) else flowOf(emptyList())
                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                            val providerAvailability by remember(targetUserId) {
                                if (targetUserId.isNotBlank()) extViewModel.observeProviderAvailability(targetUserId) else flowOf(null)
                            }.collectAsStateWithLifecycle(initialValue = null)
                            val providerBookings by remember(targetUserId) {
                                if (targetUserId.isNotBlank()) extViewModel.observeProviderBookings(targetUserId) else flowOf(emptyList())
                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                            val userListings = remember(servicesState, myServicesState, targetUserId) {
                                val all = (servicesState as? UiState.Success)?.data.orEmpty()
                                val mine = (myServicesState as? UiState.Success)?.data.orEmpty()
                                (all + mine).distinctBy { it.id }.filter { it.ownerId == targetUserId }
                            }

                            val profileThreadId = remember(targetUserId) {
                                if (targetUserId.isNotBlank()) viewModel.buildThreadId(targetUserId) else ""
                            }
                            val profileThread by remember(profileThreadId) {
                                if (profileThreadId.isNotBlank()) viewModel.observeThread(profileThreadId) else flowOf(null)
                            }.collectAsStateWithLifecycle(initialValue = null)
                            val targetName = publicProfile?.displayName?.takeIf { it.isNotBlank() }
                                ?: userListings.firstOrNull()?.ownerName?.takeIf { it.isNotBlank() }
                                ?: "Потребител"
                            val targetSafety = rememberPersonSafety(safety, targetUserId, targetName) {
                                report(ReportTarget(ReportType.USER, targetUserId, ownerId = targetUserId, quote = targetName), targetName)
                            }

                            PublicProfileScreen(
                                currentUserId = viewModel.currentUserId,
                                targetUserId = targetUserId,
                                publicProfile = publicProfile ?: if (targetUserId == viewModel.currentUserId) userProfile else null,
                                userListings = userListings,
                                profileReviews = profileReviews,
                                ownerRatings = ownerRatingsMap,
                                favoriteIds = favoriteIds,
                                thread = profileThread,
                                isSavingReview = isSaving,
                                onBack = { navController.popBackStack() },
                                onServiceClick = { id -> navController.navigate(AppPages.listing(id)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenChat = ::openChat,
                                onMarkServiceCompleted = viewModel::markServiceCompletedByMe,
                                onConfirmServiceCompletion = viewModel::confirmServiceCompletion,
                                onMarkCompletionPromptHandled = viewModel::markCompletionPromptHandled,
                                onSubmitProfileReview = { rating, orderContext, comment ->
                                    viewModel.submitProfileReview(targetUserId, rating, orderContext, comment)
                                },
                                onDeleteProfileReview = {
                                    viewModel.deleteProfileReview(targetUserId)
                                },
                                onShowMessage = viewModel::showMessage,
                                safety = targetSafety,
                                onReportReview = ::reportProfileReview,
                                structuredPortfolio = structuredPortfolio,
                                availability = providerAvailability,
                                sponsoredListingIds = sponsoredListingIds,
                                onBookSlot = if (targetUserId.isNotBlank()) { { showBookingDialog = true } } else null,
                                onContactClicked = { kind ->
                                    extViewModel.trackEvent(
                                        AnalyticsEventType.CONTACT_CLICK,
                                        ownerId = targetUserId,
                                        metadata = kind
                                    )
                                },
                                onListingImpression = { listing ->
                                    extViewModel.trackEvent(
                                        AnalyticsEventType.IMPRESSION,
                                        ownerId = listing.ownerId,
                                        listingId = listing.id
                                    )
                                }
                            )

                            val avail = providerAvailability
                            if (showBookingDialog && avail != null) {
                                val fallbackListing = userListings.firstOrNull()
                                BookAppointmentDialog(
                                    providerName = targetName,
                                    availability = avail,
                                    existingBookings = providerBookings,
                                    onDismiss = { showBookingDialog = false },
                                    onConfirm = { startMs, endMs, notes ->
                                        extViewModel.createBooking(
                                            providerId = targetUserId,
                                            providerName = targetName,
                                            clientName = userProfile.displayName.ifBlank { "Клиент" },
                                            listingId = fallbackListing?.id.orEmpty(),
                                            listingTitle = fallbackListing?.title ?: "Запазване на час",
                                            startAtMillis = startMs,
                                            endAtMillis = endMs,
                                            notes = notes
                                        ) {
                                            showBookingDialog = false
                                        }
                                    }
                                )
                            }
                        }

                        directoryRoutes(
                            nav = navController,
                            directory = directory,
                            host = DirectoryHost(
                                currentUserId = viewModel.currentUserId,
                                observeProfile = viewModel::observePublicProfile,
                                openUser = { uid -> if (uid.isNotBlank()) navController.navigate(AppPages.person(uid)) },
                                openChat = ::openChat,
                                openSearch = { openBusinesses("") },
                                showMessage = viewModel::showMessage,
                                safety = safety,
                                openListing = { id -> if (id.isNotBlank()) navController.navigate(AppPages.listing(id)) },
                                homePlace = { currentProfile.city },
                                searchIn = { place ->
                                    focusExploreSearch = true
                                    openBusinesses(place)
                                }
                            )
                        )

                        businessRoutes(
                            nav = navController,
                            extVm = extViewModel,
                            host = BusinessNavigationHost(
                                currentUserId = viewModel.currentUserId,
                                myListingsFlow = viewModel.myServicesState,
                                allListingsFlow = viewModel.servicesState,
                                userProfileFlow = viewModel.userProfile,
                                ownerRatingsMapFlow = viewModel.ownerRatingsMap,
                                openListing = { id -> if (id.isNotBlank()) navController.navigate(AppPages.listing(id)) },
                                openUser = { uid -> if (uid.isNotBlank()) navController.navigate(AppPages.person(uid)) },
                                showMessage = viewModel::showMessage
                            )
                        )

                        composable(
                            route = "chat/{peerId}?peerName={peerName}&serviceTitle={serviceTitle}",
                            arguments = listOf(
                                navArgument("peerId") { type = NavType.StringType },
                                navArgument("peerName") { type = NavType.StringType; defaultValue = "Потребител" },
                                navArgument("serviceTitle") { type = NavType.StringType; defaultValue = "Услуга" }
                            )
                        ) { entry ->
                            val peerId = entry.arguments?.getString("peerId").orEmpty()
                            val peerName = Uri.decode(entry.arguments?.getString("peerName") ?: "Потребител")
                            val serviceTitle = Uri.decode(entry.arguments?.getString("serviceTitle") ?: "Услуга")
                            val threadId = remember(peerId) { viewModel.buildThreadId(peerId) }
                            val thread by remember(threadId) {
                                viewModel.observeThread(threadId)
                            }.collectAsStateWithLifecycle(initialValue = null)
                            val peerReviews by remember(peerId) {
                                if (peerId.isNotBlank()) viewModel.observeProfileReviews(peerId) else flowOf(emptyList())
                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                            val existingOwnReview = remember(peerReviews) {
                                peerReviews.firstOrNull { it.authorId == viewModel.currentUserId }
                            }
                            val messages by viewModel.observeMessages(threadId)
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            val peerSafety = rememberPersonSafety(safety, peerId, peerName) {
                                report(ReportTarget(ReportType.USER, peerId, ownerId = peerId, quote = peerName), peerName)
                            }

                            ChatThreadScreen(
                                currentUserId = viewModel.currentUserId,
                                peerId = peerId,
                                peerName = peerName,
                                serviceTitle = serviceTitle,
                                thread = thread,
                                existingOwnReview = existingOwnReview,
                                messages = messages,
                                isBusy = isSaving,
                                onBack = { navController.popBackStack() },
                                onOpenPeerProfile = { uid ->
                                    if (uid.isNotBlank()) navController.navigate(AppPages.person(uid))
                                },
                                onMarkAsRead = { viewModel.markThreadAsRead(threadId) },
                                onSendMessage = { text ->
                                    viewModel.sendMessage(peerId, peerName, serviceTitle, text)
                                    if (peerId.isNotBlank() && peerId != viewModel.currentUserId) {
                                        extViewModel.trackEvent(
                                            AnalyticsEventType.MESSAGE_STARTED,
                                            ownerId = peerId,
                                            metadata = threadId
                                        )
                                    }
                                },
                                onMarkServiceCompleted = {
                                    viewModel.markServiceCompletedByMe(peerId, peerName, serviceTitle)
                                },
                                onConfirmServiceCompletion = {
                                    viewModel.confirmServiceCompletion(peerId, peerName, serviceTitle)
                                },
                                onMarkCompletionPromptHandled = {
                                    viewModel.markCompletionPromptHandled(threadId)
                                },
                                onSubmitCompletionRating = { rating, orderContext, comment ->
                                    viewModel.submitProfileReview(peerId, rating, orderContext, comment)
                                },
                                safety = peerSafety,
                                onReportMessage = { message ->
                                    report(
                                        ReportTarget(ReportType.MESSAGE, message.id, threadId, message.senderId, message.text),
                                        peerName
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Animated incoming message banner overlay — appears immediately when a new/unread message arrives
        IncomingMessageOverlayBanner(
            banner = incomingBanner,
            onGoToChat = { activeBanner ->
                viewModel.dismissIncomingBanner()
                openChat(activeBanner.peerId, activeBanner.peerName, activeBanner.serviceTitle)
            },
            onDismiss = viewModel::dismissIncomingBanner,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun IncomingMessageOverlayBanner(
    banner: IncomingMessageBanner?,
    onGoToChat: (IncomingMessageBanner) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var cachedBanner by remember { mutableStateOf<IncomingMessageBanner?>(null) }
    if (banner != null) {
        cachedBanner = banner
    }
    val reducedMotion = LocalReducedMotion.current

    AnimatedVisibility(
        visible = banner != null,
        enter = if (reducedMotion) {
            fadeIn(tween(Motion.FAST))
        } else {
            slideInVertically(tween(Motion.EMPHASIZED, easing = Motion.EmphasizedDecelerate)) { -it } +
                fadeIn(tween(Motion.STANDARD))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(Motion.INSTANT))
        } else {
            slideOutVertically(tween(Motion.STANDARD, easing = Motion.EmphasizedAccelerate)) { -it } +
                fadeOut(tween(Motion.FAST))
        },
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val displayed = banner ?: cachedBanner
        if (displayed != null) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(Radius.lg),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .testTag("incoming_message_banner")
                ) {
                    Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(name = displayed.peerName, size = 44.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ново съобщение",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = displayed.peerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = displayed.messageText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("incoming_banner_dismiss_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Затвори известието",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            AppButton(
                                text = "Отвори чата",
                                onClick = { onGoToChat(displayed) },
                                tone = com.example.ui.components.ButtonTone.Secondary,
                                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                height = ControlHeight.medium,
                                modifier = Modifier.testTag("incoming_banner_open_chat_btn")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom navigation: four destinations with an animated indicator pill and a navy
 * "Публикувай" action in the centre. Each item is a tab for TalkBack and keeps its test tag.
 */
@VisibleForTesting(otherwise = VisibleForTesting.PRIVATE)
@Composable
internal fun AppBottomBar(
    currentRoute: String,
    unreadMessagesCount: Int,
    onSelectTab: (TopTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HairlineDivider()
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                val density = LocalDensity.current
                val textMeasurer = rememberTextMeasurer()
                val baseLabelStyle = MaterialTheme.typography.labelMedium
                val barWidth = minOf(maxWidth, 640.dp)
                val slotAvailablePx = with(density) { ((barWidth / TOP_TABS.size) - 6.dp).toPx() }
                val labelFontSize = remember(barWidth, density.fontScale, baseLabelStyle) {
                    val candidates = listOf(12f, 11.5f, 11f, 10.5f, 10f, 9.5f, 9f, 8.5f, 8f)
                    val fitted = candidates.firstOrNull { candidateSp ->
                        val style = baseLabelStyle.copy(
                            fontSize = candidateSp.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        TOP_TABS.all { tab ->
                            textMeasurer.measure(
                                text = tab.label,
                                style = style,
                                maxLines = 1,
                                softWrap = false
                            ).size.width <= slotAvailablePx
                        }
                    } ?: 8f
                    fitted.sp
                }
                Row(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .height(68.dp)
                        .align(Alignment.Center)
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TOP_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        if (tab == TopTab.Create) {
                            BottomBarCreateItem(
                                tab = tab,
                                selected = selected,
                                labelFontSize = labelFontSize,
                                onClick = { onSelectTab(tab) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tab.tag)
                            )
                        } else {
                            BottomBarItem(
                                tab = tab,
                                selected = selected,
                                labelFontSize = labelFontSize,
                                badgeCount = if (tab == TopTab.Messages) unreadMessagesCount else 0,
                                onClick = { onSelectTab(tab) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Height of the icon row in every bottom-bar item, so all five labels sit on one line. */
private val NavIconRowHeight = 32.dp

@Composable
private fun BottomBarItem(
    tab: TopTab,
    selected: Boolean,
    labelFontSize: TextUnit,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val indicator by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.75f, stiffness = 520f),
        label = "nav_indicator_${tab.route}"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(Motion.FAST),
        label = "nav_fg_${tab.route}"
    )
    val indicatorColor = MaterialTheme.colorScheme.primaryContainer

    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                if (badgeCount > 0) stateDescription = "$badgeCount непрочетени"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 60.dp, height = NavIconRowHeight)
                .pressScale(interaction, 0.92f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 32.dp)
                    .graphicsLayer {
                        scaleX = 0.45f + 0.55f * indicator
                        alpha = indicator
                    }
                    .background(indicatorColor, RoundedCornerShape(Radius.pill))
            )
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 32.dp)
                    .clip(RoundedCornerShape(Radius.pill))
                    .indication(interaction, ripple()),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (badgeCount > 0) {
                CountBadge(
                    count = badgeCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = (-6).dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = labelFontSize,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun BottomBarCreateItem(
    tab: TopTab,
    selected: Boolean,
    labelFontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val labelColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(Motion.FAST),
        label = "create_nav_label"
    )
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Laid out in the same icon row as the other tabs so the labels line up; the taller
        // pill reaches 2 dp above and below that row.
        Box(
            modifier = Modifier.size(width = 52.dp, height = NavIconRowHeight),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(width = 52.dp, height = 36.dp)
                    .pressScale(interaction, 0.9f)
                    .clip(RoundedCornerShape(Radius.sm))
                    .background(MaterialTheme.colorScheme.primary)
                    .indication(interaction, ripple(color = Color.White)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = labelFontSize,
                fontWeight = FontWeight.SemiBold
            ),
            color = labelColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}
