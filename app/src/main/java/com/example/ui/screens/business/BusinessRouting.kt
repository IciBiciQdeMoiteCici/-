package com.example.ui.screens.business

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionPolicy
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.ui.MarketplaceExtensionsViewModel
import com.example.ui.UiState
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.screens.CardSection
import com.example.ui.screens.LinkRow
import kotlinx.coroutines.flow.StateFlow

object BusinessRoutes {
    const val SUBSCRIPTIONS = "business_plans"
    const val DASHBOARD = "business_dashboard"
    const val PORTFOLIO_PROJECTS = "business_portfolio_projects"
    const val SCHEDULE = "business_schedule"
    const val AI_ASSISTANT = "ai_client_assistant"
    const val REFERRALS = "referrals"
    internal const val BOOST = "boost_campaign?listingId={listingId}"

    fun boost(listingId: String = "") = "boost_campaign?listingId=${Uri.encode(listingId)}"
}

class BusinessNavigationHost(
    val currentUserId: String,
    val myListingsFlow: StateFlow<UiState<List<ServiceListing>>>,
    val allListingsFlow: StateFlow<UiState<List<ServiceListing>>>,
    val userProfileFlow: StateFlow<UserProfile>,
    val ownerRatingsMapFlow: StateFlow<Map<String, UserRatingSummary>>,
    val openListing: (String) -> Unit,
    val openUser: (String) -> Unit,
    val showMessage: (String) -> Unit
)

fun NavGraphBuilder.businessRoutes(
    nav: NavController,
    extVm: MarketplaceExtensionsViewModel,
    host: BusinessNavigationHost
) {
    fun leave(page: NavBackStackEntry) {
        if (nav.currentBackStackEntry?.id == page.id) {
            nav.popBackStack()
        }
    }

    fun open(route: String) = nav.navigate(route) { launchSingleTop = true }

    composable(BusinessRoutes.SUBSCRIPTIONS) { page ->
        val sub by extVm.mySubscription.collectAsStateWithLifecycle()
        val effectivePlan by extVm.effectivePlan.collectAsStateWithLifecycle()
        val activeCount by extVm.activeListingsCount.collectAsStateWithLifecycle()
        val billingReady by extVm.billingReady.collectAsStateWithLifecycle()
        val billingMsg by extVm.billingStatusMessage.collectAsStateWithLifecycle()

        SubscriptionPlansScreen(
            subscription = sub,
            effectivePlan = effectivePlan,
            activeListingsCount = activeCount,
            billingReady = billingReady,
            billingStatusMessage = billingMsg,
            onSelectPlan = extVm::startSubscriptionPurchase,
            onOpenDashboard = { open(BusinessRoutes.DASHBOARD) },
            onOpenBoost = { open(BusinessRoutes.boost()) },
            onBack = { leave(page) }
        )
    }

    composable(
        route = BusinessRoutes.BOOST,
        arguments = listOf(navArgument("listingId") {
            type = NavType.StringType
            defaultValue = ""
        })
    ) { page ->
        val initialListingId = page.arguments?.getString("listingId").orEmpty()
        val myListingsState by host.myListingsFlow.collectAsStateWithLifecycle()
        val myListings = (myListingsState as? UiState.Success)?.data.orEmpty()
        val campaigns by extVm.myBoostCampaigns.collectAsStateWithLifecycle()
        val billingReady by extVm.billingReady.collectAsStateWithLifecycle()
        val billingMsg by extVm.billingStatusMessage.collectAsStateWithLifecycle()

        BoostCampaignScreen(
            myListings = myListings,
            campaigns = campaigns,
            initialListingId = initialListingId,
            billingReady = billingReady,
            billingStatusMessage = billingMsg,
            onLaunchBoost = extVm::startBoostPurchase,
            onPauseCampaign = extVm::pauseBoostCampaign,
            onBack = { leave(page) }
        )
    }

    composable(BusinessRoutes.DASHBOARD) { page ->
        val effectivePlan by extVm.effectivePlan.collectAsStateWithLifecycle()
        val summary by extVm.dashboardSummary.collectAsStateWithLifecycle()
        val range by extVm.analyticsRange.collectAsStateWithLifecycle()
        val insightState by extVm.aiInsightState.collectAsStateWithLifecycle()
        val incoming by extVm.incomingAiRequestsForMe.collectAsStateWithLifecycle()
        val myListingsState by host.myListingsFlow.collectAsStateWithLifecycle()
        val myListings = (myListingsState as? UiState.Success)?.data.orEmpty()
        val profile by host.userProfileFlow.collectAsStateWithLifecycle()

        BusinessDashboardScreen(
            effectivePlan = effectivePlan,
            summary = summary,
            selectedRange = range,
            aiInsightState = insightState,
            incomingRequests = incoming,
            myListings = myListings,
            onSelectRange = extVm::setAnalyticsRange,
            onRunAiInsight = { extVm.generateAiPerformanceInsight(myListings) },
            onSubmitOffer = { req, listingId, price, timeline, msg ->
                extVm.submitProviderOffer(
                    request = req,
                    providerName = profile.displayName.ifBlank { "Специалист" },
                    listingId = listingId,
                    priceEur = price,
                    timelineLabel = timeline,
                    message = msg
                )
            },
            onOpenPlans = { open(BusinessRoutes.SUBSCRIPTIONS) },
            onOpenBoost = { open(BusinessRoutes.boost()) },
            onBack = { leave(page) }
        )
    }

    composable(BusinessRoutes.PORTFOLIO_PROJECTS) { page ->
        val effectivePlan by extVm.effectivePlan.collectAsStateWithLifecycle()
        val projects by extVm.myPortfolioProjects.collectAsStateWithLifecycle()

        PortfolioProjectsScreen(
            effectivePlan = effectivePlan,
            projects = projects,
            onSaveProject = { proj, done -> extVm.savePortfolioProject(proj, done) },
            onDeleteProject = extVm::deletePortfolioProject,
            onOpenPlans = { open(BusinessRoutes.SUBSCRIPTIONS) },
            onBack = { leave(page) }
        )
    }

    composable(BusinessRoutes.SCHEDULE) { page ->
        val availability by extVm.myAvailability.collectAsStateWithLifecycle()
        val bookings by extVm.myBookings.collectAsStateWithLifecycle()

        ScheduleSettingsScreen(
            currentUserId = host.currentUserId,
            initialSettings = availability,
            bookings = bookings,
            onSaveSettings = { settings -> extVm.saveAvailability(settings) },
            onUpdateBookingStatus = extVm::updateBookingStatus,
            onBack = { leave(page) }
        )
    }

    composable(BusinessRoutes.AI_ASSISTANT) { page ->
        val profile by host.userProfileFlow.collectAsStateWithLifecycle()
        val allListingsState by host.allListingsFlow.collectAsStateWithLifecycle()
        val allListings = (allListingsState as? UiState.Success)?.data.orEmpty()
        val ratings by host.ownerRatingsMapFlow.collectAsStateWithLifecycle()
        val conversation by extVm.aiConversation.collectAsStateWithLifecycle()
        val aiState by extVm.aiClientUiState.collectAsStateWithLifecycle()
        val recs by extVm.aiRecommendations.collectAsStateWithLifecycle()
        val myReqs by extVm.myAiRequests.collectAsStateWithLifecycle()
        val receivedOffers by extVm.offersForMyRequests.collectAsStateWithLifecycle()
        val profilesByUid = emptyMap<String, UserProfile>()

        AiClientAssistantScreen(
            clientName = profile.displayName.ifBlank { "Клиент" },
            defaultCity = profile.city,
            conversation = conversation,
            uiState = aiState,
            recommendations = recs,
            myRequests = myReqs,
            receivedOffers = receivedOffers,
            allListings = allListings,
            profilesByUid = profilesByUid,
            ratingsByUid = ratings,
            onAnalyze = { text, bmp, city, budget ->
                extVm.sendToAiAssistant(
                    problemText = text,
                    bitmap = bmp,
                    city = city,
                    budgetEur = budget,
                    allListings = allListings,
                    profilesByUid = profilesByUid,
                    ratingsByUid = ratings
                )
            },
            onRefreshMatches = { cat, sub, city, budget ->
                extVm.refreshSmartMatches(
                    category = cat,
                    subcategory = sub,
                    city = city,
                    budgetEur = budget,
                    allListings = allListings,
                    profilesByUid = profilesByUid,
                    ratingsByUid = ratings
                )
            },
            onSendInquiry = { desc, cat, sub, city, budget, timeframe, selected ->
                extVm.dispatchAiInquiry(
                    clientName = profile.displayName.ifBlank { "Клиент" },
                    problemDescription = desc,
                    category = cat,
                    subcategory = sub,
                    city = city,
                    budgetEur = budget,
                    timeframe = timeframe,
                    clarifyingAnswers = "",
                    selectedMatches = selected
                )
            },
            onAcceptOffer = extVm::acceptProviderOffer,
            onOpenListing = host.openListing,
            onOpenProfile = host.openUser,
            onReset = extVm::resetAiAssistant,
            onBack = { leave(page) }
        )
    }

    composable(BusinessRoutes.REFERRALS) { page ->
        val refProfile by extVm.referralProfile.collectAsStateWithLifecycle()
        val invites by extVm.myReferralInvites.collectAsStateWithLifecycle()
        val wallet by extVm.promoWallet.collectAsStateWithLifecycle()
        val profile by host.userProfileFlow.collectAsStateWithLifecycle()
        val myListingsState by host.myListingsFlow.collectAsStateWithLifecycle()
        val hasActivity = (myListingsState as? UiState.Success)?.data?.isNotEmpty() == true

        ReferralScreen(
            currentUserId = host.currentUserId,
            profile = refProfile,
            invites = invites,
            wallet = wallet,
            onRedeemCode = { code ->
                val fp = "${Build.MANUFACTURER}_${Build.MODEL}_${host.currentUserId.take(4)}"
                extVm.redeemReferralCode(
                    rawCode = code,
                    inviteeName = profile.displayName.ifBlank { "Потребител" },
                    profileCompleted = profile.onboardingCompleted || profile.city.isNotBlank(),
                    hasActivity = hasActivity,
                    deviceFingerprint = fp
                )
            },
            onBack = { leave(page) }
        )
    }
}

@Composable
fun BusinessProfileCard(
    effectivePlan: SubscriptionPlan,
    activeListingsCount: Int,
    sponsoredCount: Int,
    promoCreditsFormatted: String,
    calendarEnabled: Boolean,
    onOpenPlans: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenBoost: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenReferrals: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxCap = effectivePlan.maxActiveListings
    val capLabel = if (maxCap == null) {
        "${effectivePlan.displayName} · Активни: $activeListingsCount (Без лимит)"
    } else {
        "${effectivePlan.displayName} · Активни: $activeListingsCount/$maxCap"
    }
    CardSection(title = "Бизнес, планове и AI", modifier = modifier.fillMaxWidth()) {
        LinkRow(
            icon = Icons.Rounded.WorkspacePremium,
            title = "Абонаментен план",
            body = capLabel,
            onClick = onOpenPlans,
            tag = "profile_business_plans",
            trailing = {
                StatusPill(
                    text = effectivePlan.displayName,
                    tone = when (effectivePlan) {
                        SubscriptionPlan.BASIC -> PillTone.Neutral
                        SubscriptionPlan.PRO -> PillTone.Primary
                        SubscriptionPlan.BUSINESS -> PillTone.Highlight
                    },
                    compact = true
                )
            }
        )
        LinkRow(
            icon = Icons.Rounded.Dashboard,
            title = "Business Dashboard & Анализи",
            body = if (SubscriptionPolicy.canAccessBusinessDashboard(effectivePlan)) {
                "Рекламни кампании, запитвания и AI анализ"
            } else {
                "Достъпно с план Pro или Business"
            },
            onClick = onOpenDashboard,
            tag = "profile_business_dashboard"
        )
        LinkRow(
            icon = Icons.Rounded.RocketLaunch,
            title = "Промотирай обява",
            body = if (sponsoredCount > 0) "Активни кампании: $sponsoredCount" else "Платено издигане (7, 14 или 30 дни)",
            onClick = onOpenBoost,
            tag = "profile_business_boost"
        )
        LinkRow(
            icon = Icons.Rounded.PhotoLibrary,
            title = "Портфолио с проекти",
            body = if (SubscriptionPolicy.canAccessPortfolioProjects(effectivePlan)) {
                "Снимки преди / след и реализирани обекти"
            } else {
                "Структурирани проекти за Pro и Business"
            },
            onClick = onOpenPortfolio,
            tag = "profile_business_portfolio"
        )
        LinkRow(
            icon = Icons.Rounded.CalendarMonth,
            title = "График и начини за контакт",
            body = if (calendarEnabled) "Календарът е включен" else "Телефон, чат и опционален календар",
            onClick = onOpenSchedule,
            tag = "profile_business_schedule"
        )
        LinkRow(
            icon = Icons.Rounded.AutoAwesome,
            title = "AI Асистент за клиенти",
            body = "Умно намиране и сравнение на оферти",
            onClick = onOpenAiAssistant,
            tag = "profile_business_ai"
        )
        LinkRow(
            icon = Icons.Rounded.CardGiftcard,
            title = "Покани и промо кредити",
            body = "Промо баланс: $promoCreditsFormatted (само за промотиране)",
            onClick = onOpenReferrals,
            tag = "profile_business_referrals"
        )
    }
}

