package com.example.ui.screens.business

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiClarificationMessage
import com.example.data.ai.AiClientRequest
import com.example.data.ai.AiProviderOffer
import com.example.data.ai.SmartMatchRecommendation
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.ui.AiClientUiState
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.ButtonTone
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.RatingInline
import com.example.ui.components.StatusPill
import com.example.ui.components.TagChip
import com.example.ui.components.formatEuro
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiClientAssistantScreen(
    clientName: String,
    defaultCity: String,
    conversation: List<AiClarificationMessage>,
    uiState: AiClientUiState,
    recommendations: List<SmartMatchRecommendation>,
    myRequests: List<AiClientRequest>,
    receivedOffers: List<AiProviderOffer>,
    allListings: List<ServiceListing>,
    profilesByUid: Map<String, UserProfile>,
    ratingsByUid: Map<String, UserRatingSummary>,
    onAnalyze: (text: String, bitmap: Bitmap?, city: String, budgetEur: Int) -> Unit,
    onRefreshMatches: (category: ServiceCategory?, subcategory: String, city: String, budgetEur: Int) -> Unit,
    onSendInquiry: (
        problemDesc: String,
        category: ServiceCategory,
        subcategory: String,
        city: String,
        budgetEur: Int,
        timeframe: String,
        selected: List<SmartMatchRecommendation>
    ) -> Unit,
    onAcceptOffer: (AiProviderOffer) -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var chosenCity by remember(defaultCity) {
        mutableStateOf(defaultCity.ifBlank { ServiceCatalog.ALL_LOCATIONS })
    }
    var showCityPicker by remember { mutableStateOf(false) }
    var budgetText by remember { mutableStateOf("") }
    var timeframe by remember { mutableStateOf("Възможно най-скоро") }
    var selectedMatchIds by remember(recommendations) {
        mutableStateOf(recommendations.take(3).map { it.listing.id }.toSet())
    }

    val lastClassification = (uiState as? AiClientUiState.Ready)?.classification
    val activeCategory = lastClassification?.category ?: ServiceCategory.OTHER
    val activeSubcategory = lastClassification?.subcategory.orEmpty()
    val budgetEur = budgetText.toIntOrNull() ?: 0

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeStream(stream, null, options)
                    }
                }.getOrNull()
            }
            if (bmp != null) selectedBitmap = bmp
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "AI Асистент за услуги",
                subtitle = "Безплатна помощ и подбор до 5 специалисти",
                onBack = onBack,
                backTag = "ai_assistant_back_btn",
                actions = {
                    IconButton(onClick = {
                        inputText = ""
                        selectedBitmap = null
                        onReset()
                    }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Нов разговор")
                    }
                }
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
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Опишете проблема или качете снимка", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "AI ще определи точната категория, ще зададе уточняващи въпроси и ще ви свърже с реални майстори или фирми. За спешни аварии или медицински въпроси се обръщайте към квалифициран специалист.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            label = { Text("Напр. тече ми сифонът под мивката в кухнята") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_problem_input")
                        )
                        if (selectedBitmap != null) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = selectedBitmap!!.asImageBitmap(),
                                    contentDescription = "Прикачена снимка",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(Radius.md))
                                )
                                IconButton(
                                    onClick = { selectedBitmap = null },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Премахни снимката", tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppOutlinedButton(
                                text = if (selectedBitmap == null) "Снимка" else "Смени снимка",
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                leadingIcon = Icons.Rounded.AddPhotoAlternate,
                                height = ControlHeight.medium,
                                modifier = Modifier.weight(1f)
                            )
                            AppOutlinedButton(
                                text = chosenCity,
                                onClick = { showCityPicker = true },
                                leadingIcon = Icons.Rounded.LocationOn,
                                height = ControlHeight.medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = budgetText,
                                onValueChange = { budgetText = it.filter { c -> c.isDigit() } },
                                label = { Text("Бюджет (€, опц.)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = timeframe,
                                onValueChange = { timeframe = it },
                                label = { Text("Срок") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        AppButton(
                            text = "Анализирай и предложи специалисти",
                            onClick = {
                                val textToSend = inputText.trim()
                                onAnalyze(textToSend, selectedBitmap, chosenCity, budgetEur)
                                inputText = ""
                            },
                            enabled = inputText.isNotBlank() || selectedBitmap != null,
                            loading = uiState is AiClientUiState.Analyzing,
                            loadingText = "AI анализира...",
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_analyze_btn")
                        )
                        if (uiState is AiClientUiState.Error) {
                            InlineMessage(text = uiState.message, tone = PillTone.Danger)
                        }
                    }
                }
            }

            if (conversation.isNotEmpty()) {
                item {
                    Text("Разговор с асистента", style = MaterialTheme.typography.titleLarge)
                }
                items(conversation, key = { it.id }) { msg ->
                    Surface(
                        shape = RoundedCornerShape(Radius.md),
                        color = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = if (msg.fromUser) null else BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (msg.fromUser) "Вие ($clientName)" else "AI Асистент",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            if (msg.suggestedCategory != null) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TagChip(text = msg.suggestedCategory.displayName, tone = PillTone.Primary)
                                    if (!msg.suggestedSubcategory.isNullOrBlank()) {
                                        TagChip(text = msg.suggestedSubcategory, tone = PillTone.Neutral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (recommendations.isNotEmpty()) {
                item {
                    Text(
                        text = "Препоръчани специалисти (до 5)",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                items(recommendations, key = { it.listing.id }) { rec ->
                    val checked = rec.listing.id in selectedMatchIds
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedMatchIds = if (isChecked) {
                                            selectedMatchIds + rec.listing.id
                                        } else {
                                            selectedMatchIds - rec.listing.id
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = rec.listing.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (rec.sponsored) {
                                            StatusPill(text = "Спонсорирано", tone = PillTone.Highlight, compact = true)
                                        }
                                    }
                                    Text(
                                        text = "${rec.listing.ownerName} · ${rec.listing.ownerCity}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (rec.ratingSummary != null && rec.ratingSummary.reviewCount > 0) {
                                RatingInline(average = rec.ratingSummary.averageRating, count = rec.ratingSummary.reviewCount)
                            }
                            if (rec.reasons.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rec.reasons.forEach { reason -> TagChip(text = reason) }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppOutlinedButton(
                                    text = "Виж обявата",
                                    onClick = { onOpenListing(rec.listing.id) },
                                    height = ControlHeight.small,
                                    modifier = Modifier.weight(1f)
                                )
                                AppOutlinedButton(
                                    text = "Профил",
                                    onClick = { onOpenProfile(rec.listing.ownerId) },
                                    height = ControlHeight.small,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                item {
                    val chosenMatches = recommendations.filter { it.listing.id in selectedMatchIds }
                    val userDesc = conversation.filter { it.fromUser }.joinToString(" | ") { it.text }.ifBlank { "Запитване чрез AI Асистент" }
                    AppButton(
                        text = "Изпрати запитване до избраните (${chosenMatches.size})",
                        onClick = {
                            onSendInquiry(
                                userDesc,
                                activeCategory,
                                activeSubcategory,
                                chosenCity,
                                budgetEur,
                                timeframe,
                                chosenMatches
                            )
                        },
                        enabled = chosenMatches.isNotEmpty(),
                        leadingIcon = Icons.Rounded.Send,
                        tone = ButtonTone.Highlight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_dispatch_inquiry_btn")
                    )
                }
            }

            if (receivedOffers.isNotEmpty()) {
                item {
                    Text("Получени оферти от специалисти (${receivedOffers.size})", style = MaterialTheme.typography.titleLarge)
                }
                items(receivedOffers, key = { it.id }) { offer ->
                    val accepted = offer.status == "ACCEPTED"
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(offer.providerName.ifBlank { "Специалист" }, style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    text = if (accepted) "Приета" else formatEuro(offer.priceEur),
                                    tone = if (accepted) PillTone.Success else PillTone.Primary
                                )
                            }
                            if (offer.timelineLabel.isNotBlank()) {
                                Text("Срок: ${offer.timelineLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(offer.message, style = MaterialTheme.typography.bodyMedium)
                            if (!accepted) {
                                AppButton(
                                    text = "Приеми офертата",
                                    onClick = { onAcceptOffer(offer) },
                                    leadingIcon = Icons.Rounded.CheckCircle,
                                    height = ControlHeight.small,
                                    modifier = Modifier.testTag("accept_offer_${offer.id}")
                                )
                            }
                        }
                    }
                }
            } else if (myRequests.isNotEmpty()) {
                item {
                    InlineMessage(
                        text = "Имате ${myRequests.size} изпратени запитвания. Когато специалист отговори с оферта, ще я видите тук за сравнение.",
                        tone = PillTone.Neutral
                    )
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCities = if (chosenCity.isBlank()) emptySet() else setOf(chosenCity),
            multiSelect = false,
            includeAllOption = true,
            onConfirm = { picked ->
                val city = picked.firstOrNull().orEmpty()
                chosenCity = city
                showCityPicker = false
                if (lastClassification != null) {
                    onRefreshMatches(activeCategory, activeSubcategory, city, budgetEur)
                }
            },
            onDismiss = { showCityPicker = false }
        )
    }
}
