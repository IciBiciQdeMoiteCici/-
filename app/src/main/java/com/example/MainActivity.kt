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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.auth.GoogleAuthManager
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FirestoreMarketplaceRepository
import com.example.data.remote.NotificationType
import com.example.data.remote.UserProfile
import com.example.notifications.MessageNotificationHelper
import com.example.ui.IncomingMessageBanner
import com.example.ui.MarketplaceViewModel
import com.example.ui.ProfileInitState
import com.example.ui.UiState
import com.example.ui.components.CompactRowSkeleton
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.HeroSkeletonCard
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.CreateServiceScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublicProfileScreen
import com.example.ui.screens.ServiceDetailScreen
import com.example.ui.theme.CreateAccent
import com.example.ui.theme.CreateContainer
import com.example.ui.theme.ExploreAccent
import com.example.ui.theme.ExploreContainer
import com.example.ui.theme.HomeAccent
import com.example.ui.theme.HomeContainer
import com.example.ui.theme.MessagesAccent
import com.example.ui.theme.MessagesContainer
import com.example.ui.theme.ProfileAccent
import com.example.ui.theme.ProfileContainer
import com.example.ui.theme.UslugiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private sealed class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
    val accentColor: Color,
    val containerColor: Color
) {
    data object Home : TopTab("home", "Начало", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home", HomeAccent, HomeContainer)
    data object Explore : TopTab("explore", "Каталог", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore", ExploreAccent, ExploreContainer)
    data object Create : TopTab("create", "Обява", Icons.Rounded.Add, Icons.Rounded.Add, "nav_create", CreateAccent, CreateContainer)
    data object Messages : TopTab("messages", "Съобщения", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages", MessagesAccent, MessagesContainer)
    data object Profile : TopTab("profile", "Профил", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile", ProfileAccent, ProfileContainer)
}

private val TOP_TABS = listOf(TopTab.Home, TopTab.Explore, TopTab.Create, TopTab.Messages, TopTab.Profile)

private fun tabAccentColor(route: String?): Color =
    TOP_TABS.firstOrNull { it.route == route }?.accentColor ?: HomeAccent

private fun tabContainerColor(route: String?): Color =
    TOP_TABS.firstOrNull { it.route == route }?.containerColor ?: HomeContainer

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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                0xFFF4F6F9.toInt(),
                0xFFF4F6F9.toInt()
            ),
            navigationBarStyle = SystemBarStyle.light(
                0xFFF4F6F9.toInt(),
                0xFFF4F6F9.toInt()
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

            var authLoading by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                if (Firebase.auth.currentUser == null) {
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
                if (user == null) {
                    AuthScreen(
                        isLoading = authLoading,
                        errorMessage = authError,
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
    pendingNavigation: PendingAppNavigation?,
    onConsumePendingNavigation: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val viewModel: MarketplaceViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = FirestoreMarketplaceRepository(app)
                MarketplaceViewModel(repo, UserPreferencesRepository(app), user.uid, user)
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
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ErrorStateCard(message = profileErrorMessage)
                Button(
                    onClick = { viewModel.retryProfileInitialization() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_retry_btn")
                ) {
                    Text("Опитай отново")
                }
                OutlinedButton(
                    onClick = handleSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_error_signout_btn")
                ) {
                    Text("Изход и повторен вход")
                }
            }
        }
        return
    }

    if (loadedProfile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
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

    if (!loadedProfile.onboardingCompleted) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingScreen(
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
                modifier = Modifier.fillMaxSize()
            )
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
    val requestedProfileSection by viewModel.requestedProfileSection.collectAsStateWithLifecycle()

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
        if (peerId.isBlank() || peerId == viewModel.currentUserId) return
        val encodedName = Uri.encode(peerName.ifBlank { "Потребител" })
        val encodedTitle = Uri.encode(serviceTitle.ifBlank { "Услуга" })
        navController.navigate("chat/$peerId?peerName=$encodedName&serviceTitle=$encodedTitle") {
            launchSingleTop = true
        }
    }

    LaunchedEffect(pendingNavigation) {
        val pending = pendingNavigation ?: return@LaunchedEffect
        if (pending.notificationId.isNotBlank()) {
            viewModel.markNotificationRead(pending.notificationId)
        }
        when (pending) {
            is PendingAppNavigation.Chat -> openChat(pending.peerId, pending.peerName, pending.serviceTitle)
            is PendingAppNavigation.Service -> navController.navigate("service/${pending.serviceId}") {
                launchSingleTop = true
            }
            is PendingAppNavigation.User -> navController.navigate("user/${pending.userId}") {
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

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (isTopLevelRoute) {
                        val activeRoute = currentRoute ?: "home"
                        val activeAccent = tabAccentColor(activeRoute)
                        val activeContainer = tabContainerColor(activeRoute)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            CenterAlignedTopAppBar(
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    scrolledContainerColor = MaterialTheme.colorScheme.background
                                ),
                                title = {
                                    AnimatedContent(
                                        targetState = activeRoute,
                                        transitionSpec = {
                                            fadeIn(tween(110)).togetherWith(fadeOut(tween(90)))
                                        },
                                        label = "topbar_title_transition"
                                    ) { activeKey ->
                                        val (titleText, titleIcon) = when (activeKey) {
                                            "explore" -> "Каталог" to Icons.Rounded.Explore
                                            "create" -> "Нова обява" to Icons.Rounded.AddCircle
                                            "messages" -> "Съобщения" to Icons.Rounded.ChatBubble
                                            "profile" -> "Профил" to Icons.Rounded.Person
                                            else -> "УслугиБГ" to Icons.Rounded.HomeRepairService
                                        }
                                        val keyAccent = tabAccentColor(activeKey)
                                        val keyContainer = tabContainerColor(activeKey)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = keyContainer,
                                                border = BorderStroke(1.dp, keyAccent.copy(alpha = 0.25f)),
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = titleIcon,
                                                        contentDescription = null,
                                                        tint = keyAccent,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = titleText,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = (-0.3).sp
                                                ),
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { navController.navigate("notifications") { launchSingleTop = true } },
                                        modifier = Modifier.testTag("topbar_notifications_btn")
                                    ) {
                                        if (unreadNotificationsCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = CreateAccent,
                                                        contentColor = Color.White
                                                    ) {
                                                        Text(
                                                            text = unreadNotificationsCount.toString(),
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Notifications,
                                                    contentDescription = "Известия",
                                                    tint = activeAccent
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.Notifications,
                                                contentDescription = "Известия",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = activeContainer
                            )
                        }
                    }
                },
                bottomBar = {
                    if (isTopLevelRoute && !useRail) {
                        LuxuryFloatingNavBar(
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
                ) {
                    if (isTopLevelRoute && useRail) {
                        NavigationRail(
                            containerColor = Color.White
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            TOP_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = tab.accentColor,
                                        selectedTextColor = tab.accentColor,
                                        indicatorColor = tab.containerColor,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        if (tab == TopTab.Messages && unreadThreadsCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = MessagesAccent,
                                                        contentColor = Color.White
                                                    ) {
                                                        Text(unreadThreadsCount.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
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

                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        enterTransition = { fadeIn(tween(120)) },
                        exitTransition = { fadeOut(tween(100)) },
                        popEnterTransition = { fadeIn(tween(120)) },
                        popExitTransition = { fadeOut(tween(100)) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        composable("home") {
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
                                onServiceClick = { id -> navController.navigate("service/$id") },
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
                                onNavigateToProfile = { navigateTopTab("profile") }
                            )
                        }

                        composable("explore") {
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
                                onServiceClick = { id -> navController.navigate("service/$id") },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onNavigateToCreate = { navigateTopTab("create") }
                            )
                        }

                        composable("create") {
                            CreateServiceScreen(
                                editingService = null,
                                defaultCity = userProfile.city,
                                defaultPhone = userProfile.phone,
                                userCustomServices = userProfile.customServices,
                                isSaving = isSaving,
                                onSave = { existingId, cities, phone, title, listingType, cat, subcats, customCat, pricingType, desc, tags, imgs, bT, bD, bP, bDays, sT, sD, sP, sDays, pT, pD, pP, pDays, listingStatus, onReset ->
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
                                        listingStatus = listingStatus
                                    ) { savedId ->
                                        onReset()
                                        navController.navigate("service/$savedId") {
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
                                isSaving = isSaving,
                                onSave = { existingId, cities, phone, title, listingType, cat, subcats, customCat, pricingType, desc, tags, imgs, bT, bD, bP, bDays, sT, sD, sP, sDays, pT, pD, pP, pDays, listingStatus, _ ->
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
                                        listingStatus = listingStatus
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
                                onServiceClick = { id -> navController.navigate("service/$id") },
                                onEditService = { id -> navController.navigate("edit/$id") },
                                onUpdateServiceStatus = viewModel::updateServiceStatus,
                                onDeleteService = { id -> viewModel.deleteService(id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onNavigateToCreate = { navigateTopTab("create") },
                                onSignOut = handleSignOut
                            )
                        }

                        composable("orders") {
                            OrdersScreen(
                                currentUserId = viewModel.currentUserId,
                                ordersState = ordersState,
                                onBack = { navController.popBackStack() },
                                onUpdateOrderStatus = viewModel::updateOrderStatus,
                                onSubmitReview = viewModel::submitReview,
                                onOpenChat = ::openChat,
                                onOpenService = { id -> navController.navigate("service/$id") }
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
                                            navController.navigate("service/${notif.serviceId}") { launchSingleTop = true }
                                        notif.targetType == "user" && notif.userId.isNotBlank() ->
                                            navController.navigate("user/${notif.userId}") { launchSingleTop = true }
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
                            val liveService by viewModel.observeService(serviceId)
                                .collectAsStateWithLifecycle(initialValue = fallbackService)
                            val resolvedService = liveService ?: fallbackService
                            val ownerId = resolvedService?.ownerId.orEmpty()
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
                                onEditService = { id -> navController.navigate("edit/$id") },
                                onUpdateServiceStatus = viewModel::updateServiceStatus,
                                onDeleteService = { id ->
                                    viewModel.deleteService(id) {
                                        navController.popBackStack()
                                    }
                                },
                                onOpenOwnerProfile = { uid ->
                                    if (uid.isNotBlank()) navController.navigate("user/$uid")
                                },
                                onOpenChat = ::openChat,
                                onPlaceOrder = { svc, tier, price, days, req ->
                                    viewModel.placeOrder(svc, tier, price, days, req) {
                                        openChat(svc.ownerId, svc.ownerName, svc.title)
                                    }
                                },
                                onShowMessage = viewModel::showMessage
                            )
                        }

                        composable(
                            route = "user/{userId}",
                            arguments = listOf(navArgument("userId") { type = NavType.StringType })
                        ) { entry ->
                            val targetUserId = entry.arguments?.getString("userId").orEmpty()
                            val profileFlow = remember(targetUserId) {
                                if (targetUserId.isNotBlank()) viewModel.observePublicProfile(targetUserId) else flowOf(null)
                            }
                            val publicProfile by profileFlow.collectAsStateWithLifecycle(initialValue = null)
                            val profileReviewsFlow = remember(targetUserId) {
                                if (targetUserId.isNotBlank()) viewModel.observeProfileReviews(targetUserId) else flowOf(emptyList())
                            }
                            val profileReviews by profileReviewsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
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
                                onServiceClick = { id -> navController.navigate("service/$id") },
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
                                onShowMessage = viewModel::showMessage
                            )
                        }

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
                                    if (uid.isNotBlank()) navController.navigate("user/$uid")
                                },
                                onMarkAsRead = { viewModel.markThreadAsRead(threadId) },
                                onSendMessage = { text ->
                                    viewModel.sendMessage(peerId, peerName, serviceTitle, text)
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

    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(110)),
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val displayed = banner ?: cachedBanner
        if (displayed != null) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 12.dp,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.2.dp, MessagesAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .testTag("incoming_message_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MessagesContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Ново съобщение",
                                        tint = MessagesAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Получихте ново съобщение",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${displayed.peerName}: ${displayed.messageText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("incoming_banner_dismiss_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Затвори известието",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { onGoToChat(displayed) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MessagesAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("incoming_banner_open_chat_btn")
                            ) {
                                Text(
                                    text = "Отведи ме там",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LuxuryFloatingNavBar(
    currentRoute: String,
    unreadMessagesCount: Int,
    onSelectTab: (TopTab) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxWidth < 360.dp
        val labelSize = if (compact) 9.sp else 10.5.sp
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TOP_TABS.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val tabWeight = when (tab) {
                        TopTab.Messages -> 1.28f
                        TopTab.Explore -> 1.06f
                        else -> 0.89f
                    }
                    if (tab == TopTab.Create) {
                        FloatingCreateNavButton(
                            tab = tab,
                            selected = selected,
                            labelSize = labelSize,
                            onClick = { onSelectTab(tab) },
                            modifier = Modifier
                                .weight(tabWeight)
                                .testTag(tab.tag)
                        )
                    } else {
                        FloatingNavItem(
                            tab = tab,
                            selected = selected,
                            badgeCount = if (tab == TopTab.Messages) unreadMessagesCount else 0,
                            labelSize = labelSize,
                            onClick = { onSelectTab(tab) },
                            modifier = Modifier
                                .weight(tabWeight)
                                .testTag(tab.tag)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    tab: TopTab,
    selected: Boolean,
    badgeCount: Int,
    labelSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pillColor by animateColorAsState(
        targetValue = if (selected) tab.containerColor else Color.Transparent,
        animationSpec = tween(120),
        label = "nav_pill_${tab.route}"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) tab.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(120),
        label = "nav_fg_${tab.route}"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(if (selected) 24.dp else 0.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(tab.accentColor)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(pillColor)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = MessagesAccent,
                            contentColor = Color.White
                        ) {
                            Text(
                                text = badgeCount.toString(),
                                fontSize = 10.sp
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                    tint = contentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = labelSize,
                letterSpacing = (-0.2).sp
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FloatingCreateNavButton(
    tab: TopTab,
    selected: Boolean,
    labelSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val labelColor by animateColorAsState(
        targetValue = if (selected) CreateAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(120),
        label = "create_nav_label"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 34.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(CreateAccent, ExploreAccent)
                    )
                )
                .then(
                    if (selected) {
                        Modifier.border(
                            width = 2.dp,
                            color = CreateContainer,
                            shape = RoundedCornerShape(999.dp)
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Добави обява",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = labelSize,
                letterSpacing = (-0.2).sp
            ),
            color = labelColor,
            maxLines = 1,
            softWrap = false
        )
    }
}
