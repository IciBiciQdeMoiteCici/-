package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.directory.BulgarianPhone
import com.example.data.directory.ClaimWorkflow
import com.example.data.directory.CorrectableField
import com.example.data.directory.CorrectionWorkflow
import com.example.data.directory.DescriptionOrigin
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.OwnerEdits
import com.example.data.directory.RequestReason
import com.example.data.directory.RequestType
import com.example.data.directory.RequestWorkflow
import com.example.data.directory.ServiceArea
import com.example.data.directory.VerificationMethod
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCategory
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.BottomActions
import com.example.ui.components.ButtonTone
import com.example.ui.components.CheckOption
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.FormGroup
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.RadioOption
import com.example.ui.components.SegmentItem
import com.example.ui.components.SegmentedTabs
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

private val QUICK_ROLES = listOf("Собственик", "Управител", "Упълномощен служител")
private val REGISTRY_NUMBER = Regex("""(?<!\d)\d{9}(\d{4})?(?!\d)""")

/** Every form that is a page: a back arrow, the fields, the problem if there is one, and one button. */
@Composable
internal fun FormPage(
    title: String,
    subtitle: String?,
    submitText: String,
    isBusy: Boolean,
    hasChanges: Boolean,
    problem: String?,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    problemTone: PillTone = PillTone.Danger,
    submitTone: ButtonTone = ButtonTone.Primary,
    canSubmit: Boolean = true,
    busyText: String = "Изпращане…",
    content: @Composable ColumnScope.() -> Unit
) {
    var askToLeave by rememberSaveable { mutableStateOf(false) }
    val leave = { if (hasChanges) askToLeave = true else onBack() }
    BackHandler(onBack = leave)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        AppTopBar(title = title, subtitle = subtitle, onBack = leave, backTag = "directory_form_back")
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.screen)
                    .padding(bottom = Space.xl),
                content = content
            )
        }
        if (problem != null) {
            InlineMessage(
                text = problem,
                tone = problemTone,
                modifier = Modifier
                    .padding(horizontal = Space.screen, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("directory_form_problem")
            )
        }
        BottomActions {
            AppButton(
                text = submitText,
                onClick = onSubmit,
                enabled = canSubmit,
                loading = isBusy,
                loadingText = busyText,
                tone = submitTone,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("directory_form_submit")
            )
        }
    }
    if (askToLeave) {
        AlertDialog(
            onDismissRequest = { askToLeave = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("Да излезем ли?") },
            text = { Text("Написаното няма да бъде запазено.") },
            confirmButton = {
                AppButton(
                    text = "Излез",
                    onClick = {
                        askToLeave = false
                        onBack()
                    },
                    tone = ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("directory_form_leave")
                )
            },
            dismissButton = { AppTextButton(text = "Продължи", onClick = { askToLeave = false }) }
        )
    }
}

@Composable
internal fun PrivacyNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Space.lg)
    )
}

/** Claiming a business: how the claimant will prove that they run it. Sending it changes nothing yet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClaimScreen(
    entry: DirectoryEntry,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (method: VerificationMethod, code: String, role: String, note: String, onResult: (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val methods = remember(entry) { ClaimWorkflow.methodsFor(entry) }
    val code = rememberSaveable { ClaimWorkflow.newCode() }
    var chosen by rememberSaveable { mutableStateOf(methods.first()) }
    val method = chosen.takeIf { it in methods } ?: methods.first()
    var role by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }

    FormPage(
        title = "Заявяване на профил",
        subtitle = entry.name,
        submitText = "Изпрати заявката",
        isBusy = isBusy,
        hasChanges = role.isNotBlank() || note.isNotBlank(),
        problem = problem,
        onBack = onBack,
        onSubmit = {
            problem = when {
                role.trim().length < 2 -> "Посочете каква е връзката ви с фирмата."
                method == VerificationMethod.REGISTRY_CONTACT && !REGISTRY_NUMBER.containsMatchIn(note) ->
                    "Напишете ЕИК на фирмата в бележката."
                !agreed -> "Потвърдете, че имате право да представлявате фирмата."
                else -> null
            }
            if (problem == null) onSubmit(method, code, role, note) { problem = it }
        },
        modifier = modifier
    ) {
        Text(
            text = "Модератор проверява дали наистина управлявате фирмата, за да не може друг да се представи за нея. " +
                "Заявяването е безплатно.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        FormGroup(title = "Как ще го потвърдите") {
            Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                methods.forEach { option ->
                    RadioOption(
                        title = option.label,
                        body = option.instruction,
                        selected = option == method,
                        onClick = {
                            chosen = option
                            problem = null
                        },
                        modifier = Modifier.testTag("claim_method_${option.name}")
                    )
                }
            }
        }
        FormGroup(title = "Вашият код", hint = "Ще го намерите и по-късно в „Моите заявки“.") {
            CodeCard(code)
        }
        FormGroup(title = "Вие и фирмата") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QUICK_ROLES.forEach { quick ->
                    AppFilterChip(
                        selected = role == quick,
                        onClick = {
                            role = quick
                            problem = null
                        },
                        label = quick
                    )
                }
            }
            OutlinedTextField(
                value = role,
                onValueChange = {
                    if (it.length <= ClaimWorkflow.MAX_ROLE) role = it
                    problem = null
                },
                label = { Text("Вашата роля във фирмата") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                shape = RoundedCornerShape(Radius.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("claim_role")
            )
            LongTextField(
                value = note,
                onValueChange = {
                    note = it
                    problem = null
                },
                label = if (method == VerificationMethod.REGISTRY_CONTACT) "ЕИК и бележка за модератора" else "Бележка за модератора (по желание)",
                max = ClaimWorkflow.MAX_NOTE,
                tag = "claim_note"
            )
            CheckOption(
                title = "Управлявам фирмата или съм упълномощен да я представлявам.",
                checked = agreed,
                onClick = {
                    agreed = !agreed
                    problem = null
                },
                modifier = Modifier.testTag("claim_agree")
            )
        }
        PrivacyNote(
            "Заявката се вижда само от вас и от модераторите на УслугиБГ. Можете да я изтриете, докато не е одобрена. " +
                "След одобрение посетителите ще виждат, че фирмата се управлява от вашия профил в УслугиБГ."
        )
    }
}

/** The claim code in large letters, with a button that copies it. */
@Composable
internal fun CodeCard(code: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = Space.md, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = code,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .weight(1f)
                    .testTag("claim_code")
            )
            AppTextButton(
                text = "Копирай",
                leadingIcon = Icons.Rounded.ContentCopy,
                onClick = {
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
                        ?.setPrimaryClip(ClipData.newPlainText("Код за проверка", code))
                }
            )
        }
    }
}

@Composable
internal fun LongTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    max: Int,
    tag: String,
    minLines: Int = 3,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= max) onValueChange(it) },
        label = { Text(label) },
        minLines = minLines,
        maxLines = 10,
        isError = isError,
        supportingText = {
            Text(text = "${value.length} / $max", textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(Radius.sm),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

/** What the form offers to correct. Place covers the town and its district in one step. */
private enum class CorrectionTopic(val label: String) {
    NAME("Име"), SERVICE("Услуга"), PLACE("Място"), PHONE("Телефон"), WEBSITE("Сайт"), DESCRIPTION("Описание")
}

/** Corrections, objections, removal requests and reports. Sending one never changes the record by itself. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DirectoryRequestScreen(
    entry: DirectoryEntry,
    initialType: RequestType,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        type: RequestType, field: CorrectableField?, value: String, reason: RequestReason?, details: String, onResult: (String?) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier,
    isOwner: Boolean = false
) {
    val topics = remember(entry, isOwner) {
        buildList {
            add(CorrectionTopic.NAME)
            add(CorrectionTopic.SERVICE)
            add(CorrectionTopic.PLACE)
            // The owner changes these directly, and other people can only ask to take them down.
            if (!isOwner && entry.phone != null) add(CorrectionTopic.PHONE)
            if (!isOwner) add(CorrectionTopic.WEBSITE)
            if (!isOwner && entry.descriptionOrigin == DescriptionOrigin.SUPPLIED_BY_BUSINESS) add(CorrectionTopic.DESCRIPTION)
        }
    }
    var type by rememberSaveable { mutableStateOf(initialType) }
    var topic by rememberSaveable { mutableStateOf<CorrectionTopic?>(null) }
    var reason by rememberSaveable { mutableStateOf<RequestReason?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var website by rememberSaveable { mutableStateOf("") }
    var place by rememberSaveable { mutableStateOf("") }
    var services by rememberSaveable { mutableStateOf(entry.professions.joinToString(",")) }
    var details by rememberSaveable { mutableStateOf("") }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    var pickPlace by rememberSaveable { mutableStateOf(false) }

    val send = {
        val (field, value) = when (topic) {
            null -> null to ""
            CorrectionTopic.NAME -> CorrectableField.NAME to name
            CorrectionTopic.SERVICE -> CorrectableField.SERVICE to services
            CorrectionTopic.PLACE -> {
                val sameTown = BulgarianLocations.cityOf(place) == entry.city && place != entry.city
                (if (sameTown) CorrectableField.DISTRICT else CorrectableField.CITY) to place
            }
            CorrectionTopic.PHONE -> CorrectableField.PHONE to ""
            CorrectionTopic.WEBSITE -> CorrectableField.WEBSITE to website
            CorrectionTopic.DESCRIPTION -> CorrectableField.DESCRIPTION to ""
        }
        val correction = type == RequestType.CORRECTION
        problem = when {
            !correction -> if (reason?.type != type) "Изберете причина." else null
            field == null -> "Изберете какво трябва да се поправи."
            topic == CorrectionTopic.NAME && value.isBlank() -> "Напишете вярното име."
            topic == CorrectionTopic.PLACE && value.isBlank() -> "Изберете вярното място."
            topic == CorrectionTopic.SERVICE && value == entry.professions.joinToString(",") -> "Променете избраните услуги."
            topic == CorrectionTopic.SERVICE && value.isBlank() -> "Изберете поне една услуга."
            value.isBlank() && details.isBlank() -> "Обяснете накратко защо трябва да се премахне."
            else -> null
        }
        if (problem == null) {
            onSubmit(type, field.takeIf { correction }, if (correction) value else "", reason.takeIf { !correction }, details) { problem = it }
        }
    }

    FormPage(
        title = if (type == RequestType.REPORT) "Сигнал до модератор" else "Заявка до модератор",
        subtitle = entry.name,
        submitText = "Изпрати",
        isBusy = isBusy,
        hasChanges = details.isNotBlank() || name.isNotBlank() || website.isNotBlank(),
        problem = problem,
        onBack = onBack,
        onSubmit = send,
        modifier = modifier
    ) {
        FormGroup(title = "Какво искате да направите", hint = type.explanation) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RequestType.entries.filter { it != RequestType.REPORT || !isOwner }.forEach { option ->
                    AppFilterChip(
                        selected = option == type,
                        onClick = {
                            type = option
                            problem = null
                        },
                        label = option.label,
                        modifier = Modifier.testTag("request_type_${option.name}")
                    )
                }
            }
        }
        if (type == RequestType.CORRECTION) {
            FormGroup(title = "Какво да се поправи") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    topics.forEach { option ->
                        AppFilterChip(
                            selected = option == topic,
                            onClick = {
                                topic = option
                                problem = null
                            },
                            label = option.label,
                            modifier = Modifier.testTag("correction_${option.name}")
                        )
                    }
                }
                when (topic) {
                    null -> Unit
                    CorrectionTopic.NAME -> ShortTextField(name, { name = it; problem = null }, "Вярното име", "Сега: ${entry.name}", "correction_value")
                    CorrectionTopic.WEBSITE -> ShortTextField(
                        value = website,
                        onValueChange = {
                            website = it
                            problem = null
                        },
                        label = "Верният адрес на сайта",
                        hint = if (entry.website.isBlank()) "Например example.com" else "Сега: ${entry.website}. Оставете празно, ако трябва да се премахне.",
                        tag = "correction_value",
                        keyboard = KeyboardType.Uri
                    )
                    CorrectionTopic.PLACE -> PickerRow(
                        icon = Icons.Rounded.LocationOn,
                        label = "Вярното място (сега: ${entry.district.ifBlank { entry.city }})",
                        value = place.ifBlank { "Изберете населено място или район" },
                        onClick = { pickPlace = true },
                        tag = "correction_place"
                    )
                    CorrectionTopic.SERVICE -> ServicesField(
                        chosen = services.split(',').filter { it.isNotBlank() },
                        initialCategory = ServiceCategory.fromKey(entry.category),
                        onChange = {
                            services = it.joinToString(",")
                            problem = null
                        }
                    )
                    CorrectionTopic.PHONE -> InlineMessage(
                        text = "Можем само да премахнем телефона. Нов номер добавя собственикът, след като заяви профила.",
                        tone = PillTone.Neutral
                    )
                    CorrectionTopic.DESCRIPTION -> InlineMessage(
                        text = "Описанието е от фирмата. Можем да го премахнем, ако е подвеждащо.",
                        tone = PillTone.Neutral
                    )
                }
            }
        } else {
            FormGroup(title = "Причина") {
                Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RequestReason.entries.filter { it.type == type }.forEach { option ->
                        RadioOption(
                            title = option.label,
                            selected = option == reason,
                            onClick = {
                                reason = option
                                problem = null
                            },
                            modifier = Modifier.testTag("request_reason_${option.name}")
                        )
                    }
                }
            }
        }
        FormGroup(title = "Подробности", hint = "Не пишете лични данни, които не са нужни за проверката.") {
            LongTextField(
                value = details,
                onValueChange = {
                    details = it
                    problem = null
                },
                label = if (type == RequestType.REPORT) "Какъв е проблемът" else "Какво трябва да знаем",
                max = RequestWorkflow.MAX_DETAILS,
                tag = "request_details"
            )
        }
        PrivacyNote(
            "Заявката се вижда само от вас и от модераторите на УслугиБГ. Решението и възможността да я изтриете са в „Моите заявки“." +
                if (type == RequestType.OBJECTION || type == RequestType.REMOVAL) {
                    " Модератор може да скрие записа, докато проверява."
                } else ""
        )
    }

    if (pickPlace) {
        CityPickerDialog(
            selectedCities = setOfNotNull(place.takeIf { it.isNotBlank() }),
            multiSelect = false,
            includeAllOption = false,
            onConfirm = { picked ->
                picked.firstOrNull()?.let {
                    place = it
                    problem = null
                }
            },
            onDismiss = { pickPlace = false },
            contextPlace = entry.city
        )
    }
}

@Composable
private fun ShortTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String?,
    tag: String,
    keyboard: KeyboardType = KeyboardType.Text,
    max: Int = RequestWorkflow.MAX_VALUE
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= max) onValueChange(it) },
        label = { Text(label) },
        supportingText = hint?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = if (keyboard == KeyboardType.Text) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            keyboardType = keyboard,
            imeAction = ImeAction.Next
        ),
        shape = RoundedCornerShape(Radius.sm),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

/** Up to five services from the directory's own list, so that a business is always found under them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServicesField(chosen: List<String>, initialCategory: ServiceCategory, onChange: (List<String>) -> Unit) {
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Първата избрана услуга определя категорията. До ${CorrectionWorkflow.MAX_PROFESSIONS} услуги.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (chosen.isNotEmpty()) {
            ServiceChips(chosen.mapNotNull(DirectoryProfessions::byId).map { it.id to it.label }, chosen, "chosen", onChange)
        }
        Text(text = "Добави от категория", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ServiceCategory.entries.filter { DirectoryProfessions.inCategory(it).isNotEmpty() }.forEach { option ->
                AppFilterChip(selected = option == category, onClick = { category = option }, label = option.shortName)
            }
        }
        ServiceChips(
            options = DirectoryProfessions.inCategory(category).filter { it.id !in chosen }.map { it.id to it.label },
            chosen = chosen,
            tagPrefix = "service",
            onChange = onChange
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceChips(options: List<Pair<String, String>>, chosen: List<String>, tagPrefix: String, onChange: (List<String>) -> Unit) {
    val isFull = chosen.size >= CorrectionWorkflow.MAX_PROFESSIONS
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (id, label) ->
            val picked = id in chosen
            AppFilterChip(
                selected = picked,
                onClick = { onChange(if (picked) chosen - id else chosen + id) },
                label = label,
                enabled = picked || !isFull,
                leadingIcon = if (picked) Icons.Rounded.Check else null,
                modifier = Modifier.testTag("${tagPrefix}_$id")
            )
        }
    }
}

/** What the verified owner changes directly. */
@Composable
fun OwnerEditScreen(
    entry: DirectoryEntry,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (phone: String, website: String, description: String, area: ServiceArea, onResult: (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val ownText = entry.description.takeIf { entry.descriptionOrigin == DescriptionOrigin.SUPPLIED_BY_BUSINESS }.orEmpty()
    val phoneNow = entry.phone?.let { BulgarianPhone.displayOf(it.e164) }.orEmpty()
    var phone by rememberSaveable { mutableStateOf(phoneNow) }
    var website by rememberSaveable { mutableStateOf(entry.website) }
    var description by rememberSaveable { mutableStateOf(ownText) }
    var area by rememberSaveable { mutableStateOf(entry.serviceArea) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }

    FormPage(
        title = "Фирмен профил",
        subtitle = entry.name,
        submitText = "Запази",
        isBusy = isBusy,
        hasChanges = phone != phoneNow || website != entry.website || description != ownText || area != entry.serviceArea,
        problem = problem,
        onBack = onBack,
        onSubmit = {
            problem = null
            onSave(phone, website, description, area) { problem = it }
        },
        modifier = modifier
    ) {
        Text(
            text = "Всички посетители на каталога виждат тези данни.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        FormGroup(title = "Контакти") {
            ShortTextField(
                value = phone,
                onValueChange = {
                    phone = it
                    problem = null
                },
                label = "Телефон за клиенти",
                hint = "Може и мобилен. Оставете празно, за да не се показва.",
                tag = "owner_phone",
                keyboard = KeyboardType.Phone,
                max = 30
            )
            ShortTextField(
                value = website,
                onValueChange = {
                    website = it
                    problem = null
                },
                label = "Сайт",
                hint = "Например example.com",
                tag = "owner_website",
                keyboard = KeyboardType.Uri
            )
        }
        FormGroup(title = "Описание", hint = "Какво предлагате, за кого и с какво сте полезни. Нужно е, за да участвате в подреждането на първите три.") {
            LongTextField(
                value = description,
                onValueChange = {
                    description = it
                    problem = null
                },
                label = "Описание на фирмата",
                max = OwnerEdits.MAX_DESCRIPTION,
                tag = "owner_description",
                minLines = 5
            )
        }
        FormGroup(title = "Къде работите") {
            val areas = ServiceArea.entries
            SegmentedTabs(
                items = areas.map { SegmentItem(label = it.shortLabel, tag = "owner_area_${it.name}") },
                selectedIndex = areas.indexOf(area),
                onSelect = { area = areas[it] }
            )
        }
    }
}

private val ServiceArea.shortLabel: String
    get() = when (this) {
        ServiceArea.LOCAL -> "На място"
        ServiceArea.REMOTE -> "Дистанционно"
        ServiceArea.NATIONWIDE -> "Цялата страна"
    }
