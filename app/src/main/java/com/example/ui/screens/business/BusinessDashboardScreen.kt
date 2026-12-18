package com.example.ui.screens.business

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiClientRequest
import com.example.data.analytics.AnalyticsTimeRange
import com.example.data.analytics.DashboardAnalyticsSummary
import com.example.data.monetization.BoostCampaignStatus
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionPolicy
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.ui.AiInsightState
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.ButtonTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEuro
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Space
import com.example.ui.theme.extended
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessDashboardScreen(
    effectivePlan: SubscriptionPlan,
    summary: DashboardAnalyticsSummary,
    selectedRange: AnalyticsTimeRange,
    aiInsightState: AiInsightState,
    incomingRequests: List<AiClientRequest>,
    myListings: List<ServiceListing>,
    onSelectRange: (AnalyticsTimeRange) -> Unit,
    onRunAiInsight: () -> Unit,
    onSubmitOffer: (request: AiClientRequest, listingId: String, priceEur: Int, timeline: String, message: String) -> Unit,
    onOpenPlans: () -> Unit,
    onOpenBoost: () -> Unit,
    onBack: () -> Unit
) {
    val canAccess = SubscriptionPolicy.canAccessBusinessDashboard(effectivePlan)
    var offerTarget by remember { mutableStateOf<AiClientRequest?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "Business Dashboard",
                subtitle = "План ${effectivePlan.displayName} · Реална статистика",
                onBack = onBack,
                backTag = "dashboard_back_btn"
            )
        }
    ) { innerPadding ->
        if (!canAccess) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(Space.screen),
                verticalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.Lock,
                    title = "Бизнес панелът е за PRO и Business",
                    subtitle = "С безплатния Basic план виждате преглежданията и съобщенията за всяка обява в профила си. Надградете до PRO (4,99 €/мес.) или Business (9,99 €/мес.) за пълна аналитика, конверсии и AI анализатор.",
                    actionLabel = "Виж абонаментните планове",
                    onAction = onOpenPlans
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = Space.screen, vertical = Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsTimeRange.entries.forEach { range ->
                        AppFilterChip(
                            selected = range == selectedRange,
                            onClick = { onSelectRange(range) },
                            label = range.label,
                            modifier = Modifier.testTag("analytics_range_${range.name}")
                        )
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(Space.md),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Представяне (${selectedRange.label})", style = MaterialTheme.typography.titleMedium)
                            if (SubscriptionPolicy.hasPriorityManagement(effectivePlan)) {
                                StatusPill(text = "Business приоритет", tone = PillTone.Highlight)
                            }
                        }
                        if (!summary.hasAnyActivity) {
                            InlineMessage(
                                text = "Все още няма реална активност за избрания период. Показаните метрики отчитат само реални действия от клиенти.",
                                tone = PillTone.Neutral
                            )
                        }
                        MetricRow("Импресии (уникални/ден)", "${summary.impressions}", "Отваряния на обяви", "${summary.listingViews}")
                        MetricRow("Прегледи на профила", "${summary.profileVisits}", "Натискания за контакт", "${summary.contactClicks}")
                        MetricRow("Започнати чатове", "${summary.messagesStarted}", "Запитвания (AI/клиент)", "${summary.serviceRequests}")
                        MetricRow("Изпратени оферти", "${summary.offersSubmitted}", "Приети оферти", "${summary.offersAccepted}")
                        MetricRow(
                            "Завършени поръчки",
                            "${summary.completedOrders}",
                            "CTR (клик/импресия)",
                            summary.ctrPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
                        )
                        HairlineDivider()
                        val convText = summary.inquiryConversionPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
                        val offerAccText = summary.offerAcceptancePercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"
                        Text(
                            text = "Конверсия към запитване: $convText · Успеваемост на офертите: $offerAccText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(Space.md),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("AI Анализатор на представянето", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (effectivePlan == SubscriptionPlan.BUSINESS) {
                                "Разширени AI препоръки за цени, оферти, заглавия и кампании въз основа на вашите реални метрики."
                            } else {
                                "Персонализиран AI анализ на силните и слабите места по вашите обяви и кампании."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AppButton(
                            text = "Анализирай с AI",
                            onClick = onRunAiInsight,
                            loading = aiInsightState is AiInsightState.Loading,
                            loadingText = "Анализираме...",
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_ai_analyst_btn")
                        )
                        when (aiInsightState) {
                            is AiInsightState.Error -> InlineMessage(text = aiInsightState.message, tone = PillTone.Danger)
                            is AiInsightState.Success -> {
                                HairlineDivider()
                                Text(aiInsightState.insight.headline, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(aiInsightState.insight.summary, style = MaterialTheme.typography.bodyMedium)
                                aiInsightState.insight.actionItems.forEachIndexed { idx, action ->
                                    Text("${idx + 1}. $action", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Рекламни кампании (${summary.campaignBreakdown.size})", style = MaterialTheme.typography.titleLarge)
                    AppOutlinedButton(
                        text = "Ново издигане",
                        onClick = onOpenBoost,
                        leadingIcon = Icons.Rounded.Campaign,
                        height = ControlHeight.small,
                        modifier = Modifier.testTag("dashboard_new_boost_btn")
                    )
                }
            }

            if (summary.campaignBreakdown.isEmpty()) {
                item {
                    InlineMessage(
                        text = "Няма активни или минали кампании за издигане на обяви.",
                        tone = PillTone.Neutral
                    )
                }
            } else {
                items(summary.campaignBreakdown, key = { it.campaignId }) { camp ->
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(camp.listingTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                StatusPill(
                                    text = camp.status.displayName,
                                    tone = if (camp.status == BoostCampaignStatus.ACTIVE) PillTone.Success else PillTone.Neutral
                                )
                            }
                            Text(
                                text = "Пакет ${camp.packageLabel} · Импресии: ${camp.impressions} · Прегледи: ${camp.views} · Контакти: ${camp.contactClicks} · Запитвания: ${camp.inquiries}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text("Статистика по обяви", style = MaterialTheme.typography.titleLarge)
            }

            if (summary.listingBreakdown.isEmpty()) {
                item {
                    InlineMessage(text = "Нямате обяви за показване.", tone = PillTone.Neutral)
                }
            } else {
                items(summary.listingBreakdown, key = { it.listingId }) { item ->
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.listingTitle, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = ServiceCategory.fromKey(item.category).displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Импресии: ${item.impressions} · Прегледи: ${item.views} · Контакти: ${item.contactClicks} · Запитвания/чатове: ${item.inquiriesTotal}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Inbox, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Получени AI запитвания (${incomingRequests.size})", style = MaterialTheme.typography.titleLarge)
                }
            }

            if (incomingRequests.isEmpty()) {
                item {
                    InlineMessage(
                        text = "Все още няма нови клиентски запитвания към вашия профил от AI асистента.",
                        tone = PillTone.Neutral
                    )
                }
            } else {
                items(incomingRequests, key = { it.id }) { req ->
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(req.clientName.ifBlank { "Клиент" }, style = MaterialTheme.typography.titleMedium)
                                StatusPill(text = ServiceCategory.fromKey(req.category).shortName, tone = PillTone.Primary)
                            }
                            Text(req.problemDescription, style = MaterialTheme.typography.bodyMedium)
                            val meta = listOfNotNull(
                                req.subcategory.takeIf { it.isNotBlank() },
                                req.city.takeIf { it.isNotBlank() },
                                req.budgetEur.takeIf { it > 0 }?.let { "Бюджет до ${formatEuro(it)}" },
                                req.timeframe.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            AppButton(
                                text = "Изпрати оферта",
                                onClick = { offerTarget = req },
                                leadingIcon = Icons.Rounded.Send,
                                height = ControlHeight.medium,
                                modifier = Modifier.testTag("send_ai_offer_${req.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    val target = offerTarget
    if (target != null) {
        SubmitOfferDialog(
            request = target,
            listings = myListings,
            onDismiss = { offerTarget = null },
            onSubmit = { listingId, price, timeline, message ->
                onSubmitOffer(target, listingId, price, timeline, message)
                offerTarget = null
            }
        )
    }
}

@Composable
private fun MetricRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(leftLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(leftValue, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(rightLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(rightValue, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun SubmitOfferDialog(
    request: AiClientRequest,
    listings: List<ServiceListing>,
    onDismiss: () -> Unit,
    onSubmit: (listingId: String, priceEur: Int, timeline: String, message: String) -> Unit
) {
    var selectedListingId by remember { mutableStateOf(listings.firstOrNull()?.id.orEmpty()) }
    var priceText by remember { mutableStateOf(request.budgetEur.takeIf { it > 0 }?.toString() ?: "") }
    var timeline by remember { mutableStateOf("До 2 дни") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Оферта към ${request.clientName.ifBlank { "клиента" }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (listings.isNotEmpty()) {
                    Text(
                        text = "Обява: ${listings.firstOrNull { it.id == selectedListingId }?.title.orEmpty()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Цена (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timeline,
                    onValueChange = { timeline = it },
                    label = { Text("Срок за изпълнение") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Описание на офертата") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val price = priceText.toIntOrNull() ?: 0
            AppButton(
                text = "Изпрати",
                onClick = { onSubmit(selectedListingId, price, timeline, message) },
                enabled = price > 0 && message.isNotBlank(),
                height = ControlHeight.medium,
                modifier = Modifier.testTag("confirm_send_ai_offer_btn")
            )
        },
        dismissButton = {
            AppTextButton(text = "Отказ", onClick = onDismiss)
        }
    )
}
