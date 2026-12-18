package com.example.ui.screens.business

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.monetization.BoostCampaign
import com.example.data.monetization.BoostCampaignStatus
import com.example.data.monetization.BoostPackage
import com.example.data.monetization.BoostPaymentStatus
import com.example.data.monetization.ProviderSubscription
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionPolicy
import com.example.data.monetization.SubscriptionStatus
import com.example.data.remote.ListingStatus
import com.example.data.remote.ServiceListing
import com.example.data.remote.resolvedListingStatus
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.ButtonTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended

@Composable
fun SubscriptionPlansScreen(
    subscription: ProviderSubscription?,
    effectivePlan: SubscriptionPlan,
    activeListingsCount: Int,
    billingReady: Boolean,
    billingStatusMessage: String?,
    onSelectPlan: (Activity, SubscriptionPlan) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenBoost: () -> Unit,
    onBack: () -> Unit
) {
    val activity = LocalContext.current as? Activity
    val effectiveStatus = SubscriptionPolicy.effectiveStatus(subscription)
    val maxCap = effectivePlan.maxActiveListings

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "Абонаментни планове",
                subtitle = "Текущ план: ${effectivePlan.displayName}",
                onBack = onBack,
                backTag = "subscriptions_back_btn"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = Space.screen, vertical = Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(Space.md),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Вашият план", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${effectivePlan.displayName} · ${effectivePlan.priceDisplay}", style = MaterialTheme.typography.titleLarge)
                            }
                            StatusPill(
                                text = effectiveStatus.displayName,
                                tone = when (effectiveStatus) {
                                    SubscriptionStatus.ACTIVE -> PillTone.Success
                                    SubscriptionStatus.PENDING_VERIFICATION -> PillTone.Warning
                                    else -> PillTone.Neutral
                                },
                                icon = Icons.Rounded.Verified
                            )
                        }
                        HairlineDivider()
                        val capText = if (maxCap == null) {
                            "Активни обяви: $activeListingsCount (Неограничен брой)"
                        } else {
                            "Активни обяви: $activeListingsCount от $maxCap възможни"
                        }
                        Text(capText, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                        if (maxCap != null) {
                            LinearProgressIndicator(
                                progress = { (activeListingsCount.toFloat() / maxCap.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = if (activeListingsCount >= maxCap) MaterialTheme.extended.warning else MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Лимитът важи само за активните обяви едновременно. При премахване или спиране на обява освобождавате място веднага.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (SubscriptionPolicy.canAccessBusinessDashboard(effectivePlan)) {
                            AppOutlinedButton(
                                text = "Отвори Business Dashboard",
                                onClick = onOpenDashboard,
                                leadingIcon = Icons.Rounded.AutoAwesome,
                                height = ControlHeight.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_dashboard_from_plans_btn")
                            )
                        }
                    }
                }
            }

            if (effectiveStatus == SubscriptionStatus.PENDING_VERIFICATION) {
                item {
                    InlineMessage(
                        text = "Плащането е изпратено към Google Play и очаква потвърждение от сървъра. Планът ще се активира автоматично след проверка.",
                        tone = PillTone.Warning
                    )
                }
            } else if (!billingReady && !billingStatusMessage.isNullOrBlank()) {
                item {
                    InlineMessage(text = billingStatusMessage, tone = PillTone.Neutral)
                }
            }

            items(SubscriptionPlan.entries, key = { it.name }) { plan ->
                val isCurrent = plan == effectivePlan
                val border = if (isCurrent) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(1.dp, MaterialTheme.extended.cardBorder)
                }
                Surface(
                    shape = RoundedCornerShape(Radius.lg),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = border,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_card_${plan.name}")
                ) {
                    Column(
                        modifier = Modifier.padding(Space.md),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.displayName, style = MaterialTheme.typography.titleLarge)
                                Text(plan.priceDisplay, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            if (isCurrent) {
                                StatusPill(text = "Текущ план", tone = PillTone.Success, icon = Icons.Rounded.CheckCircle)
                            } else if (plan == SubscriptionPlan.PRO) {
                                StatusPill(text = "Най-популярен", tone = PillTone.Highlight)
                            }
                        }
                        Text(plan.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HairlineDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            plan.features.forEach { feature ->
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Text(feature, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        if (!isCurrent) {
                            val btnLabel = when (plan) {
                                SubscriptionPlan.BASIC -> "Превключи на Basic (0 €)"
                                SubscriptionPlan.PRO -> "Избери PRO · 4,99 € / мес."
                                SubscriptionPlan.BUSINESS -> "Избери Business · 9,99 € / мес."
                            }
                            AppButton(
                                text = btnLabel,
                                onClick = { activity?.let { onSelectPlan(it, plan) } },
                                enabled = activity != null && (plan == SubscriptionPlan.BASIC || billingReady),
                                tone = if (plan == SubscriptionPlan.BUSINESS) ButtonTone.Highlight else ButtonTone.Primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("select_plan_${plan.name}")
                            )
                        }
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(Space.md),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Платено издигане (Boost) на обяви", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Абонаментът и издигането на обяви са отделни услуги. Можете да промотирате конкретна обява за 7, 14 или 30 дни независимо от плана си.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AppOutlinedButton(
                            text = "Издигни обява (от 2,49 €)",
                            onClick = onOpenBoost,
                            leadingIcon = Icons.Rounded.RocketLaunch,
                            height = ControlHeight.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_boost_from_plans_btn")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoostCampaignScreen(
    myListings: List<ServiceListing>,
    campaigns: List<BoostCampaign>,
    initialListingId: String,
    billingReady: Boolean,
    billingStatusMessage: String?,
    onLaunchBoost: (Activity, ServiceListing, BoostPackage) -> Unit,
    onPauseCampaign: (String) -> Unit,
    onBack: () -> Unit
) {
    val activity = LocalContext.current as? Activity
    val activeListings = remember(myListings) {
        myListings.filter { it.resolvedListingStatus() == ListingStatus.ACTIVE && !it.hiddenByModerator }
    }
    var selectedListingId by remember(activeListings, initialListingId) {
        mutableStateOf(
            activeListings.firstOrNull { it.id == initialListingId }?.id
                ?: activeListings.firstOrNull()?.id.orEmpty()
        )
    }
    var selectedPackage by remember { mutableStateOf(BoostPackage.DAYS_7) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "Издигане на обява",
                subtitle = "Повече видимост с етикет „Спонсорирано“",
                onBack = onBack,
                backTag = "boost_back_btn"
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = Space.screen, vertical = Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            if (!billingReady && !billingStatusMessage.isNullOrBlank()) {
                item {
                    InlineMessage(text = billingStatusMessage, tone = PillTone.Neutral)
                }
            }

            if (activeListings.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Campaign,
                        title = "Нямате активна обява",
                        subtitle = "Публикувайте или активирайте поне една обява, за да стартирате рекламна кампания за издигане."
                    )
                }
            } else {
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Space.md),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("1. Изберете обява за издигане", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                activeListings.forEach { svc ->
                                    AppFilterChip(
                                        selected = svc.id == selectedListingId,
                                        onClick = { selectedListingId = svc.id },
                                        label = svc.title.take(36),
                                        modifier = Modifier.testTag("boost_listing_chip_${svc.id}")
                                    )
                                }
                            }
                            HairlineDivider()
                            Text("2. Изберете пакет за издигане", style = MaterialTheme.typography.titleMedium)
                            BoostPackage.entries.forEach { pkg ->
                                val selected = pkg == selectedPackage
                                Surface(
                                    onClick = { selectedPackage = pkg },
                                    shape = RoundedCornerShape(Radius.md),
                                    color = if (selected) MaterialTheme.extended.highlightContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.extended.highlight else MaterialTheme.extended.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("boost_pkg_${pkg.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pkg.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                            Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        StatusPill(text = pkg.priceDisplay, tone = PillTone.Highlight)
                                    }
                                }
                            }
                            val targetListing = activeListings.firstOrNull { it.id == selectedListingId }
                            AppButton(
                                text = "Плати и издигни · ${selectedPackage.priceDisplay}",
                                onClick = {
                                    if (activity != null && targetListing != null) {
                                        onLaunchBoost(activity, targetListing, selectedPackage)
                                    }
                                },
                                enabled = activity != null && targetListing != null && billingReady,
                                leadingIcon = Icons.Rounded.RocketLaunch,
                                tone = ButtonTone.Highlight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_boost_purchase_btn")
                            )
                            Text(
                                text = "Спонсорираните обяви се показват първи само когато отговарят на активните филтри (категория, населено място, цена) и никога не променят реалния рейтинг.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (campaigns.isNotEmpty()) {
                item {
                    Text("Вашите кампании", style = MaterialTheme.typography.titleLarge)
                }
                items(campaigns, key = { it.id }) { camp ->
                    val resolved = camp.resolvedStatus()
                    val payment = BoostPaymentStatus.fromKey(camp.paymentStatus)
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Space.md),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = camp.listingTitle.ifBlank { "Обява" },
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = resolved.displayName,
                                    tone = when (resolved) {
                                        BoostCampaignStatus.ACTIVE -> PillTone.Success
                                        BoostCampaignStatus.PENDING_PAYMENT -> PillTone.Warning
                                        BoostCampaignStatus.PAUSED -> PillTone.Neutral
                                        BoostCampaignStatus.EXPIRED -> PillTone.Neutral
                                    }
                                )
                            }
                            Text(
                                text = "Пакет: ${camp.durationDays} дни · Плащане: ${payment.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (camp.isCurrentlySponsored()) {
                                val daysLeft = camp.remainingDays()
                                Text(
                                    text = "Остават $daysLeft дни активно издигане.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.extended.success
                                )
                                AppOutlinedButton(
                                    text = "Спри кампанията",
                                    onClick = { onPauseCampaign(camp.id) },
                                    leadingIcon = Icons.Rounded.PauseCircle,
                                    height = ControlHeight.small,
                                    modifier = Modifier.testTag("pause_campaign_${camp.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
