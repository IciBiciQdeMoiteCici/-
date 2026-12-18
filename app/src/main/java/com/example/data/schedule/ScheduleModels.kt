package com.example.data.schedule

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.concurrent.TimeUnit

@Keep
@IgnoreExtraProperties
data class ProviderAvailabilitySettings(
    @DocumentId val id: String = "",
    val providerId: String = "",
    val calendarEnabled: Boolean = false,
    val phoneContactEnabled: Boolean = true,
    val chatContactEnabled: Boolean = true,
    val bookingContactEnabled: Boolean = true,
    /** 1 = понеделник .. 7 = неделя */
    val workingDays: List<Int> = listOf(1, 2, 3, 4, 5),
    val startHour: Int = 9,
    val endHour: Int = 18,
    val slotMinutes: Int = 60,
    val note: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class BookingStatus(val displayName: String) {
    PENDING("Изчаква потвърждение"),
    CONFIRMED("Потвърдена"),
    REJECTED("Отказана"),
    CANCELLED("Отменена"),
    COMPLETED("Завършена");

    companion object {
        fun fromKey(key: String?): BookingStatus =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class BookingRequest(
    @DocumentId val id: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val participantUids: List<String> = emptyList(),
    val listingId: String = "",
    val listingTitle: String = "",
    val startAtMillis: Long = 0L,
    val endAtMillis: Long = 0L,
    val notes: String = "",
    val status: String = BookingStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): BookingStatus = BookingStatus.fromKey(status)
}

data class ScheduleSlot(
    val startAtMillis: Long,
    val endAtMillis: Long,
    val label: String,
    val occupied: Boolean
)

object ScheduleValidator {

    fun hasAnyContactMethod(settings: ProviderAvailabilitySettings?): Boolean {
        if (settings == null) return true
        return settings.phoneContactEnabled ||
            settings.chatContactEnabled ||
            (settings.calendarEnabled && settings.bookingContactEnabled)
    }

    fun isBookingActionVisible(settings: ProviderAvailabilitySettings?): Boolean =
        settings?.calendarEnabled == true && settings.bookingContactEnabled

    fun hasBookingConflict(
        existingBookings: List<BookingRequest>,
        startAtMillis: Long,
        endAtMillis: Long,
        excludeBookingId: String = ""
    ): Boolean {
        if (endAtMillis <= startAtMillis) return true
        return existingBookings.any { existing ->
            existing.id != excludeBookingId &&
                (existing.resolvedStatus() == BookingStatus.CONFIRMED ||
                    existing.resolvedStatus() == BookingStatus.PENDING) &&
                startAtMillis < existing.endAtMillis &&
                endAtMillis > existing.startAtMillis
        }
    }

    /** Maps Calendar.DAY_OF_WEEK to ISO 1..7 (Monday..Sunday). */
    fun isoDayOfWeek(calendar: Calendar): Int = when (calendar.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    fun buildSlotsForDay(
        dayMidnightMillis: Long,
        settings: ProviderAvailabilitySettings,
        existingBookings: List<BookingRequest>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ScheduleSlot> {
        if (!settings.calendarEnabled) return emptyList()
        val cal = Calendar.getInstance().apply { timeInMillis = dayMidnightMillis }
        val dayNum = isoDayOfWeek(cal)
        if (dayNum !in settings.workingDays) return emptyList()

        val startHour = settings.startHour.coerceIn(0, 22)
        val endHour = settings.endHour.coerceIn(startHour + 1, 23)
        val stepMinutes = settings.slotMinutes.coerceIn(30, 240)
        val stepMillis = TimeUnit.MINUTES.toMillis(stepMinutes.toLong())

        cal.set(Calendar.HOUR_OF_DAY, startHour)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val endBoundary = Calendar.getInstance().apply {
            timeInMillis = dayMidnightMillis
            set(Calendar.HOUR_OF_DAY, endHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val slots = mutableListOf<ScheduleSlot>()
        var cursor = cal.timeInMillis
        while (cursor + stepMillis <= endBoundary) {
            val slotEnd = cursor + stepMillis
            if (cursor > nowMillis) {
                val cStart = Calendar.getInstance().apply { timeInMillis = cursor }
                val cEnd = Calendar.getInstance().apply { timeInMillis = slotEnd }
                val label = String.format(
                    java.util.Locale.US,
                    "%02d:%02d – %02d:%02d",
                    cStart.get(Calendar.HOUR_OF_DAY),
                    cStart.get(Calendar.MINUTE),
                    cEnd.get(Calendar.HOUR_OF_DAY),
                    cEnd.get(Calendar.MINUTE)
                )
                val busy = hasBookingConflict(existingBookings, cursor, slotEnd)
                slots.add(ScheduleSlot(cursor, slotEnd, label, busy))
            }
            cursor = slotEnd
        }
        return slots
    }
}
