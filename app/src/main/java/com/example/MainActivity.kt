package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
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
import com.example.billing.PlayBillingManager
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FirestoreMarketplaceRepository
import com.example.data.remote.UserProfile
import com.example.notifications.MessageNotificationHelper
import com.example.ui.IncomingMessageBanner
import com.example.ui.MarketplaceViewModel
import com.example.ui.ProfileInitState
import com.example.ui.UiState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SubscriptionRequiredDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.CreateServiceScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublicProfileScreen
import com.example.ui.screens.ServiceDetailScreen
import com.example.ui.theme.UslugiTheme
import com.example.ui.theme.VibrantBluePrimary
import com.example.ui.theme.VioletTertiary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

private sealed class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
    val index: Int
) {
    data object Home : TopTab("home", "Начало", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home", 0)
    data object Explore : TopTab("explore", "Каталог", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore", 1)
    data object Create : TopTab("create", "Обява", Icons.Rounded.Add, Icons.Rounded.Add, "nav_create", 2)
    data object Messages : TopTab("messages", "Съобщения", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages", 3)
    data object Profile : TopTab("profile", "Профил", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile", 4)
}

private val TOP_TABS = listOf(TopTab.Home, TopTab.Explore, TopTab.Create, TopTab.Messages, TopTab.Profile)

private fun topTabIndex(route: String?): Int =
    TOP_TABS.firstOrNull { it.route == route }?.index ?: -1

private data class PendingChatNavigation(
    val peerId: String,
    val peerName: String,
    val serviceTitle: String
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class MainActivity : ComponentActivity() {
    private val pendingChatNavigation = mutableStateOf<PendingChatNavigation?>(null)

    private fun extractChatNavigation(intent: Intent?): PendingChatNavigation? {
        val peerId = intent?.getStringExtra(MessageNotificationHelper.EXTRA_CHAT_PEER_ID)?.trim().orEmpty()
        if (peerId.isBlank()) return null
        val peerName = intent?.getStringExtra(MessageNotificationHelper.EXTRA_CHAT_PEER_NAME)
            .orEmpty().ifBlank { "Потребител" }
        val serviceTitle = intent?.getStringExtra(MessageNotificationHelper.EXTRA_CHAT_SERVICE_TITLE)
            .orEmpty().ifBlank { "Услуга" }
        return PendingChatNavigation(peerId, peerName, serviceTitle)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractChatNavigation(intent)?.let { pendingChatNavigation.value = it }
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
        MessageNotificationHelper.ensureChannel(this)
        extractChatNavigation(intent)?.let { pendingChatNavigation.value = it }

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
                            pendingChatNavigation = pendingChatNavigation.value,
                            onConsumePendingChat = { pendingChatNavigation.value = null },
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
    pendingChatNavigation: PendingChatNavigation?,
    onConsumePendingChat: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: MarketplaceViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = FirestoreMarketplaceRepository(app)
                MarketplaceViewModel(app, repo, UserPreferencesRepository(app), user.uid, user)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profileInitState by viewModel.profileInitState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isBillingBusy by viewModel.isBillingBusy.collectAsStateWithLifecycle()
    val isPromoBusy by viewModel.isPromoBusy.collectAsStateWithLifecycle()
    val promoErrorMessage by viewModel.promoErrorMessage.collectAsStateWithLifecycle()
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
                    onClick = onSignOut,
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
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (!loadedProfile.onboardingCompleted) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingScreen(
                initialProfile = loadedProfile,
                userEmail = user.email,
                isSaving = isSaving,
                onCompleteOnboarding = { name, city, phone, role, cats, custom, headline, bio, rate, portDesc, portImgs ->
                    viewModel.completeOnboarding(
                        displayName = name,
                        city = city,
                        phone = phone,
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
                onSignOut = onSignOut,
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
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val priceFilter by viewModel.priceFilter.collectAsStateWithLifecycle()
    val listingTypeFilter by viewModel.listingTypeFilter.collectAsStateWithLifecycle()
    val hasActiveSubscription by viewModel.hasActiveSubscription.collectAsStateWithLifecycle()
    val showTrialPromoBanner by viewModel.showTrialPromoBanner.collectAsStateWithLifecycle()
    var subscriptionPromptMessage by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val latestRoute by rememberUpdatedState(currentRoute)

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(1000L)
                viewModel.incrementTrialDwellTime(
                    deltaSeconds = 1,
                    isOnProfileRoute = latestRoute == "profile"
                )
            }
        }
    }

    val isTrialBannerVisible = showTrialPromoBanner &&
        incomingBanner == null &&
        !hasActiveSubscription &&
        currentRoute != "profile"

    LaunchedEffect(isTrialBannerVisible) {
        if (isTrialBannerVisible) {
            delay(1500L)
            viewModel.markTrialPromoPresented()
        }
    }

    LaunchedEffect(currentRoute, hasActiveSubscription, showTrialPromoBanner) {
        if (showTrialPromoBanner && (currentRoute == "profile" || hasActiveSubscription)) {
            viewModel.dismissTrialPromoBanner()
        }
    }

    var hasNotificationPermission by remember {
        mutableStateOf(MessageNotificationHelper.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.systemNotificationEvents.collect { event ->
            MessageNotificationHelper.showIncomingMessageNotification(
                context = context,
                threadId = event.threadId,
                peerId = event.peerId,
                peerName = event.peerName,
                serviceTitle = event.serviceTitle,
                messageText = event.messageText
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

    LaunchedEffect(pendingChatNavigation) {
        val pending = pendingChatNavigation ?: return@LaunchedEffect
        openChat(pending.peerId, pending.peerName, pending.serviceTitle)
        onConsumePendingChat()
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
                        Column(modifier = Modifier.fillMaxWidth()) {
                            CenterAlignedTopAppBar(
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    scrolledContainerColor = MaterialTheme.colorScheme.background
                                ),
                                title = {
                                    val routeKey = currentRoute ?: "home"
                                    AnimatedContent(
                                        targetState = routeKey,
                                        transitionSpec = {
                                            (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.94f))
                                                .togetherWith(fadeOut(tween(150)))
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                                ),
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = titleIcon,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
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
                                }
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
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
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                                    ) {
                                                        Text(if (unreadThreadsCount > 9) "9+" else unreadThreadsCount.toString())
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
                        enterTransition = {
                            val fromIdx = topTabIndex(initialState.destination.route)
                            val toIdx = topTabIndex(targetState.destination.route)
                            if (fromIdx >= 0 && toIdx >= 0) {
                                val dir = if (toIdx >= fromIdx) 1 else -1
                                slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { dir * it / 5 } +
                                    fadeIn(tween(240)) +
                                    scaleIn(tween(260), initialScale = 0.98f)
                            } else {
                                slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 4 } +
                                    fadeIn(tween(240)) +
                                    scaleIn(tween(280), initialScale = 0.97f)
                            }
                        },
                        exitTransition = {
                            val fromIdx = topTabIndex(initialState.destination.route)
                            val toIdx = topTabIndex(targetState.destination.route)
                            if (fromIdx >= 0 && toIdx >= 0) {
                                val dir = if (toIdx >= fromIdx) 1 else -1
                                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -dir * it / 6 } +
                                    fadeOut(tween(180))
                            } else {
                                slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 7 } +
                                    fadeOut(tween(190))
                            }
                        },
                        popEnterTransition = {
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 5 } +
                                fadeIn(tween(240)) +
                                scaleIn(tween(260), initialScale = 0.98f)
                        },
                        popExitTransition = {
                            slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 4 } +
                                fadeOut(tween(200)) +
                                scaleOut(tween(260), targetScale = 0.97f)
                        },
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
                                filteredServicesState = filteredServicesState,
                                favoriteIds = favoriteIds,
                                ownerRatings = ownerRatingsMap,
                                selectedCategory = selectedCategory,
                                selectedCity = selectedCity,
                                listingTypeFilter = listingTypeFilter,
                                myServicesCount = myCount,
                                unreadMessagesCount = unreadThreadsCount,
                                hasActiveSubscription = hasActiveSubscription,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectCity = viewModel::selectCity,
                                onSelectListingTypeFilter = viewModel::selectListingTypeFilter,
                                onClearFilters = viewModel::clearFilters,
                                onServiceClick = { id -> navController.navigate("service/$id") },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onNavigateToExplore = { navigateTopTab("explore") },
                                onNavigateToCreate = { navigateTopTab("create") },
                                onNavigateToMessages = { navigateTopTab("messages") },
                                onNavigateToProfile = { navigateTopTab("profile") }
                            )
                        }

                        composable("explore") {
                            ExploreScreen(
                                currentUserId = viewModel.currentUserId,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                selectedCity = selectedCity,
                                sortOption = sortOption,
                                priceFilter = priceFilter,
                                listingTypeFilter = listingTypeFilter,
                                filteredServicesState = filteredServicesState,
                                favoriteIds = favoriteIds,
                                ownerRatings = ownerRatingsMap,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectCity = viewModel::selectCity,
                                onSelectSortOption = viewModel::selectSortOption,
                                onSelectPriceFilter = viewModel::selectPriceFilter,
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
                                hasActiveSubscription = hasActiveSubscription,
                                onOpenSubscription = { navigateTopTab("profile") },
                                isSaving = isSaving,
                                onSave = { existingId, cities, phone, title, listingType, cat, customCat, desc, tags, imgs, bT, bD, bP, bDays, sT, sD, sP, sDays, pT, pD, pP, pDays, onReset ->
                                    viewModel.saveService(
                                        existingId = existingId,
                                        ownerCities = cities,
                                        ownerPhone = phone,
                                        title = title,
                                        listingType = listingType,
                                        category = cat,
                                        customCategory = customCat,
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
                                        premiumDays = pDays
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
                            val editingService by viewModel.observeService(serviceId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            CreateServiceScreen(
                                editingService = editingService,
                                defaultCity = userProfile.city,
                                defaultPhone = userProfile.phone,
                                userCustomServices = userProfile.customServices,
                                isSaving = isSaving,
                                onSave = { existingId, cities, phone, title, listingType, cat, customCat, desc, tags, imgs, bT, bD, bP, bDays, sT, sD, sP, sDays, pT, pD, pP, pDays, _ ->
                                    viewModel.saveService(
                                        existingId = existingId,
                                        ownerCities = cities,
                                        ownerPhone = phone,
                                        title = title,
                                        listingType = listingType,
                                        category = cat,
                                        customCategory = customCat,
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
                                        premiumDays = pDays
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
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onOpenChat = ::openChat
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
                                onUpdateProfile = viewModel::updateProfile,
                                isBillingBusy = isBillingBusy,
                                isPromoBusy = isPromoBusy,
                                promoErrorMessage = promoErrorMessage,
                                onActivateSubscription = {
                                    viewModel.startGooglePlaySubscription(context.findActivity())
                                },
                                onRefreshSubscription = viewModel::refreshGooglePlaySubscriptionStatus,
                                onManagePlaySubscription = {
                                    PlayBillingManager.openManageSubscriptions(context)
                                },
                                onRedeemPromoCode = viewModel::redeemPromoCode,
                                onClearPromoError = viewModel::clearPromoError,
                                onCheckSubscriptionExpiration = viewModel::checkAndExpireSubscriptionIfNeeded,
                                onServiceClick = { id -> navController.navigate("service/$id") },
                                onEditService = { id -> navController.navigate("edit/$id") },
                                onDeleteService = { id -> viewModel.deleteService(id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onNavigateToCreate = { navigateTopTab("create") },
                                onSignOut = onSignOut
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
                                hasActiveSubscription = hasActiveSubscription,
                                onRequireSubscription = { msg -> subscriptionPromptMessage = msg },
                                isSavingOrder = isSaving,
                                onBack = { navController.popBackStack() },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onEditService = { id -> navController.navigate("edit/$id") },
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
                                hasActiveSubscription = hasActiveSubscription,
                                onRequireSubscription = { msg -> subscriptionPromptMessage = msg },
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
                                hasActiveSubscription = hasActiveSubscription,
                                isBusy = isSaving,
                                onOpenSubscription = {
                                    navController.popBackStack()
                                    navigateTopTab("profile")
                                },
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

        // One-time animated 1-minute free trial prompt for new users without an active subscription
        TrialPromoOverlayBanner(
            visible = isTrialBannerVisible,
            onGoToProfile = {
                viewModel.dismissTrialPromoBanner()
                navController.popBackStack("home", inclusive = false)
                navigateTopTab("profile")
            },
            onDismiss = viewModel::dismissTrialPromoBanner,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        val promptMsg = subscriptionPromptMessage
        if (promptMsg != null) {
            SubscriptionRequiredDialog(
                message = promptMsg,
                onDismiss = { subscriptionPromptMessage = null },
                onGoToProfile = {
                    subscriptionPromptMessage = null
                    navController.popBackStack("home", inclusive = false)
                    navigateTopTab("profile")
                }
            )
        }
    }
}

@Composable
private fun TrialPromoOverlayBanner(
    visible: Boolean,
    onGoToProfile: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "trial_promo_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trial_badge_pulse"
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) { -it } + fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.92f),
        exit = slideOutVertically(tween(220)) { -it } + fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.95f),
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                onClick = onGoToProfile,
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 14.dp,
                tonalElevation = 0.dp,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(VibrantBluePrimary, VioletTertiary)
                    )
                ),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .testTag("trial_promo_banner")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(VibrantBluePrimary, VioletTertiary)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "Безплатен пробен период",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Спечели 1 месец безплатен пробен период!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Можеш да го вземеш, като натиснеш на „Профил“.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("trial_promo_dismiss_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Затвори предложението",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onGoToProfile,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("trial_promo_go_profile_btn")
                        ) {
                            Text(
                                text = "Към Профил",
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
        enter = slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) { -it } + fadeIn(tween(220)),
        exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(180)),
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
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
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
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Ново съобщение",
                                        tint = MaterialTheme.colorScheme.primary,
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
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            tonalElevation = 0.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TOP_TABS.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val tabWeight = when (tab) {
                        TopTab.Messages -> 1.24f
                        TopTab.Explore -> 1.04f
                        else -> 0.91f
                    }
                    if (tab == TopTab.Create) {
                        FloatingCreateNavButton(
                            tab = tab,
                            selected = selected,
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val iconScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.88f
            selected -> 1.10f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_scale_${tab.route}"
    )
    val iconLift by animateDpAsState(
        targetValue = if (selected) (-1.5).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_lift_${tab.route}"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 24.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_indicator_${tab.route}"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_pill_${tab.route}"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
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
                .width(indicatorWidth)
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(VibrantBluePrimary, VioletTertiary)
                    )
                )
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .offset(y = iconLift)
                .clip(RoundedCornerShape(999.dp))
                .background(pillColor)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(
                                text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                fontSize = 10.sp
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier
                            .size(21.dp)
                            .scale(iconScale)
                    )
                }
            } else {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                    tint = contentColor,
                    modifier = Modifier
                        .size(21.dp)
                        .scale(iconScale)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.sp,
                letterSpacing = (-0.25).sp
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.90f
            selected -> 1.07f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "create_nav_scale"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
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
                .size(width = 50.dp, height = 34.dp)
                .scale(scale)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(VibrantBluePrimary, VioletTertiary)
                    )
                )
                .then(
                    if (selected) {
                        Modifier.border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primaryContainer,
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
                fontSize = 10.sp,
                letterSpacing = (-0.25).sp
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else labelColor,
            maxLines = 1,
            softWrap = false
        )
    }
}
