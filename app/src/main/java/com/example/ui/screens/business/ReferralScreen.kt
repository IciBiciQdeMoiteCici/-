package com.example.ui.screens.business

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.referral.PromoWallet
import com.example.data.referral.ReferralInvite
import com.example.data.referral.ReferralInviteStatus
import com.example.data.referral.ReferralPolicy
import com.example.data.referral.ReferralProfile
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Space

@Composable
fun ReferralScreen(
    currentUserId: String,
    profile: ReferralProfile?,
    invites: List<ReferralInvite>,
    wallet: PromoWallet?,
    onRedeemCode: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val code = profile?.referralCode?.takeIf { it.isNotBlank() } ?: ReferralPolicy.generateCodeForUser(currentUserId)
    var codeCopied by remember { mutableStateOf(false) }
    var inputCode by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "Покани и промо кредити",
                subtitle = "Програма „Препоръчай приятел“",
                onBack = onBack,
                backTag = "referrals_back_btn"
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Баланс промо кредити", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = wallet?.formattedBalance() ?: "0,00 €",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Промо кредитите (+3 € за вас / +3 € за поканения) са предназначени единствено за издигане и промотиране на обяви в УслугиБГ.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        InlineMessage(
                            text = "Автоматичното начисляване на кредити е временно изключено до финалното дефиниране на 4-та стъпка за квалификация и сървърната проверка.",
                            tone = PillTone.Warning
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
                        Text("Вашият код за покана", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = code,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppOutlinedButton(
                                text = if (codeCopied) "Копиран" else "Копирай",
                                onClick = {
                                    clipboard.setText(AnnotatedString(code))
                                    codeCopied = true
                                },
                                leadingIcon = Icons.Rounded.ContentCopy,
                                height = ControlHeight.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("copy_referral_code_btn")
                            )
                            AppButton(
                                text = "Сподели",
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Присъедини се към УслугиБГ с моя код $code за +3 € промо кредити!"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Сподели код за покана"))
                                },
                                leadingIcon = Icons.Rounded.Share,
                                height = ControlHeight.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_referral_code_btn")
                            )
                        }
                        HairlineDivider()
                        Text("Стъпки за квалификация", style = MaterialTheme.typography.labelLarge)
                        ReferralPolicy.STEP_TITLES.forEach { step ->
                            Text(step, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (profile?.usedReferral != true) {
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Space.md),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Имате код от приятел?", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = inputCode,
                                onValueChange = { inputCode = it.uppercase() },
                                label = { Text("Код за покана (напр. UBG-XXXXXX)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("redeem_referral_input")
                            )
                            AppButton(
                                text = "Приложи кода",
                                onClick = { onRedeemCode(inputCode) },
                                enabled = inputCode.trim().length >= 5,
                                height = ControlHeight.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("redeem_referral_btn")
                            )
                        }
                    }
                }
            }

            item {
                Text("Поканени приятели (${invites.size})", style = MaterialTheme.typography.titleLarge)
            }

            if (invites.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CardGiftcard,
                        title = "Все още няма поканени приятели",
                        subtitle = "Споделете вашия код, за да проследявате напредъка по стъпки 1–4 тук."
                    )
                }
            } else {
                items(invites, key = { it.id }) { invite ->
                    val status = ReferralInviteStatus.fromKey(invite.status)
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Space.md),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = invite.inviteeDisplayName.ifBlank { "Потребител" },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                StatusPill(
                                    text = status.displayName,
                                    tone = when (status) {
                                        ReferralInviteStatus.REWARD_ISSUED -> PillTone.Success
                                        ReferralInviteStatus.BLOCKED_ABUSE -> PillTone.Danger
                                        else -> PillTone.Warning
                                    }
                                )
                            }
                            Text(
                                text = "Завършени стъпки: ${invite.completedStepsCount()} от ${ReferralPolicy.REQUIRED_STEPS}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
