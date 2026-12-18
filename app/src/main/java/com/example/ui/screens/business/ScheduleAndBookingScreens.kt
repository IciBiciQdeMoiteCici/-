package com.example.ui.screens.business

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.schedule.BookingRequest
import com.example.data.schedule.BookingStatus
import com.example.data.schedule.ProviderAvailabilitySettings
import com.example.data.schedule.ScheduleSlot
import com.example.data.schedule.ScheduleValidator
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val DAY_LABELS = listOf(
    1 to "Пон",
    2 to "Вт",
    3 to "Ср",
    4 to "Чет",
    5 to "Пет",
    6 to "Съб",
    7 to "Нед"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleSettingsScreen(
    currentUserId: String,
    initialSettings: ProviderAvailabilitySettings,
    bookings: List<BookingRequest>,
    onSaveSettings: (ProviderAvailabilitySettings) -> Unit,
    onUpdateBookingStatus: (BookingRequest, BookingStatus) -> Unit,
    onBack: () -> Unit
) {
    var calendarEnabled by remember(initialSettings) { mutableStateOf(initialSettings.calendarEnabled) }
    var phoneEnabled by remember(initialSettings) { mutableStateOf(initialSettings.phoneContactEnabled) }
    var chatEnabled by remember(initialSettings) { mutableStateOf(initialSettings.chatContactEnabled) }
    var bookingContactEnabled by remember(initialSettings) { mutableStateOf(initialSettings.bookingContactEnabled) }
    var workingDays by remember(initialSettings) { mutableStateOf(initialSettings.workingDays.toSet()) }
    var startHour by remember(initialSettings) { mutableIntStateOf(initialSettings.startHour) }
    var endHour by remember(initialSettings) { mutableIntStateOf(initialSettings.endHour) }
    var slotMinutes by remember(initialSettings) { mutableIntStateOf(initialSettings.slotMinutes) }
    var note by remember(initialSettings) { mutableStateOf(initialSettings.note) }

    val dateFormatter = remember { SimpleDateFormat("dd.MM · HH:mm", Locale.forLanguageTag("bg-BG")) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "График и контакти",
                subtitle = "Опционален календар за всички планове",
                onBack = onBack,
                backTag = "schedule_back_btn"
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Начини за контакт с клиенти", style = MaterialTheme.typography.titleMedium)
                        ToggleSettingRow(
                            title = "Контакт по телефон",
                            subtitle = "Показва бутон „Обади се“ на обявите и профила ви",
                            checked = phoneEnabled,
                            onCheckedChange = { phoneEnabled = it },
                            tag = "toggle_phone_contact"
                        )
                        ToggleSettingRow(
                            title = "Директен чат",
                            subtitle = "Позволява на клиенти да ви пишат директно в приложението",
                            checked = chatEnabled,
                            onCheckedChange = { chatEnabled = it },
                            tag = "toggle_chat_contact"
                        )
                        ToggleSettingRow(
                            title = "Календар за заетост (опционално)",
                            subtitle = "Когато е изключен, календарът и бутонът „Запази час“ не се показват на клиентите",
                            checked = calendarEnabled,
                            onCheckedChange = { calendarEnabled = it },
                            tag = "toggle_calendar_enabled"
                        )
                        if (calendarEnabled) {
                            ToggleSettingRow(
                                title = "Резервиране на час",
                                subtitle = "Клиентите могат да избират свободен интервал от графика ви",
                                checked = bookingContactEnabled,
                                onCheckedChange = { bookingContactEnabled = it },
                                tag = "toggle_booking_contact"
                            )
                        }
                        if (!phoneEnabled && !chatEnabled && !(calendarEnabled && bookingContactEnabled)) {
                            InlineMessage(
                                text = "Внимание: всички канали за контакт са изключени. Клиентите няма да виждат телефон, чат или записване на час.",
                                tone = PillTone.Warning
                            )
                        }
                    }
                }
            }

            if (calendarEnabled) {
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Space.md),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Работни дни и часове", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DAY_LABELS.forEach { (iso, label) ->
                                    val selected = iso in workingDays
                                    AppFilterChip(
                                        selected = selected,
                                        onClick = {
                                            workingDays = if (selected) workingDays - iso else workingDays + iso
                                        },
                                        label = label
                                    )
                                }
                            }
                            Text("Начален и краен час", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(8 to 17, 9 to 18, 10 to 19, 8 to 20).forEach { (s, e) ->
                                    AppFilterChip(
                                        selected = startHour == s && endHour == e,
                                        onClick = { startHour = s; endHour = e },
                                        label = String.format(Locale.US, "%02d:00 – %02d:00", s, e)
                                    )
                                }
                            }
                            Text("Продължителност на слот", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(30 to "30 мин", 60 to "1 час", 120 to "2 часа").forEach { (mins, label) ->
                                    AppFilterChip(
                                        selected = slotMinutes == mins,
                                        onClick = { slotMinutes = mins },
                                        label = label
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                label = { Text("Бележка за клиенти (по избор)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                AppButton(
                    text = "Запази настройките",
                    onClick = {
                        onSaveSettings(
                            initialSettings.copy(
                                providerId = currentUserId,
                                calendarEnabled = calendarEnabled,
                                phoneContactEnabled = phoneEnabled,
                                chatContactEnabled = chatEnabled,
                                bookingContactEnabled = bookingContactEnabled,
                                workingDays = workingDays.sorted(),
                                startHour = startHour,
                                endHour = endHour,
                                slotMinutes = slotMinutes,
                                note = note.trim()
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_schedule_settings_btn")
                )
            }

            item {
                Text("Резервирани часове (${bookings.size})", style = MaterialTheme.typography.titleLarge)
            }

            if (bookings.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Няма запазени часове",
                        subtitle = "Тук ще виждате входящите заявки от клиенти и часовете, които сте резервирали."
                    )
                }
            } else {
                items(bookings, key = { it.id }) { booking ->
                    val status = booking.resolvedStatus()
                    val isProvider = booking.providerId == currentUserId
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Space.md),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isProvider) "Клиент: ${booking.clientName}" else "Майстор: ${booking.providerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = status.displayName,
                                    tone = when (status) {
                                        BookingStatus.CONFIRMED -> PillTone.Success
                                        BookingStatus.PENDING -> PillTone.Warning
                                        BookingStatus.COMPLETED -> PillTone.Primary
                                        else -> PillTone.Neutral
                                    }
                                )
                            }
                            if (booking.listingTitle.isNotBlank()) {
                                Text(booking.listingTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "Час: ${dateFormatter.format(Date(booking.startAtMillis))}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            if (booking.notes.isNotBlank()) {
                                Text(booking.notes, style = MaterialTheme.typography.bodySmall)
                            }
                            if (isProvider && status == BookingStatus.PENDING) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppButton(
                                        text = "Потвърди",
                                        onClick = { onUpdateBookingStatus(booking, BookingStatus.CONFIRMED) },
                                        leadingIcon = Icons.Rounded.CheckCircle,
                                        height = ControlHeight.small,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AppOutlinedButton(
                                        text = "Откажи",
                                        onClick = { onUpdateBookingStatus(booking, BookingStatus.REJECTED) },
                                        leadingIcon = Icons.Rounded.Close,
                                        contentColor = MaterialTheme.colorScheme.error,
                                        height = ControlHeight.small,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else if (isProvider && status == BookingStatus.CONFIRMED) {
                                AppOutlinedButton(
                                    text = "Отбележи като завършена",
                                    onClick = { onUpdateBookingStatus(booking, BookingStatus.COMPLETED) },
                                    leadingIcon = Icons.Rounded.EventAvailable,
                                    height = ControlHeight.small,
                                    modifier = Modifier.fillMaxWidth()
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
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookAppointmentDialog(
    providerName: String,
    availability: ProviderAvailabilitySettings,
    existingBookings: List<BookingRequest>,
    onDismiss: () -> Unit,
    onConfirm: (startAtMillis: Long, endAtMillis: Long, notes: String) -> Unit
) {
    val upcomingDays = remember {
        val base = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        (0 until 7).map { offset ->
            val cal = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            cal.timeInMillis
        }
    }
    var selectedDayIndex by remember { mutableIntStateOf(0) }
    val dayFmt = remember { SimpleDateFormat("EEE, d MMM", Locale.forLanguageTag("bg-BG")) }
    val slots: List<ScheduleSlot> = remember(selectedDayIndex, availability, existingBookings) {
        ScheduleValidator.buildSlotsForDay(
            dayMidnightMillis = upcomingDays[selectedDayIndex],
            settings = availability,
            existingBookings = existingBookings
        )
    }
    var selectedSlot by remember(slots) {
        mutableStateOf(slots.firstOrNull { !it.occupied })
    }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Запази час при $providerName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Изберете ден", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    upcomingDays.forEachIndexed { idx, millis ->
                        AppFilterChip(
                            selected = idx == selectedDayIndex,
                            onClick = { selectedDayIndex = idx },
                            label = dayFmt.format(Date(millis))
                        )
                    }
                }
                HairlineDivider()
                Text("Свободни часове", style = MaterialTheme.typography.labelLarge)
                if (slots.isEmpty()) {
                    InlineMessage(
                        text = "За избрания ден няма свободни интервали. Опитайте друг ден.",
                        tone = PillTone.Neutral
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        slots.forEach { slot ->
                            val isChosen = selectedSlot?.startAtMillis == slot.startAtMillis
                            Surface(
                                onClick = { if (!slot.occupied) selectedSlot = slot },
                                enabled = !slot.occupied,
                                shape = RoundedCornerShape(Radius.sm),
                                color = when {
                                    slot.occupied -> MaterialTheme.colorScheme.surfaceContainer
                                    isChosen -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Text(
                                    text = if (slot.occupied) "${slot.label} (Зает)" else slot.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        slot.occupied -> MaterialTheme.colorScheme.onSurfaceVariant
                                        isChosen -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Описание / адрес (по избор)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val slot = selectedSlot
            AppButton(
                text = "Запази час",
                onClick = { if (slot != null) onConfirm(slot.startAtMillis, slot.endAtMillis, notes) },
                enabled = slot != null && !slot.occupied,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("confirm_booking_slot_btn")
            )
        },
        dismissButton = {
            AppTextButton(text = "Отказ", onClick = onDismiss)
        }
    )
}
