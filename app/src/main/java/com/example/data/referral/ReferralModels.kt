package com.example.data.referral

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ReferralInviteStatus(val displayName: String) {
    INVITED("Изпратена покана"),
    IN_PROGRESS("В процес (стъпка 1–3)"),
    AWAITING_STEP_4("Изчаква 4-та стъпка / проверка"),
    BLOCKED_ABUSE("Отхвърлена (защита от злоупотреба)"),
    REWARD_ISSUED("Начислени кредити");

    companion object {
        fun fromKey(key: String?): ReferralInviteStatus =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: INVITED
    }
}

@Keep
@IgnoreExtraProperties
data class ReferralProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referralCode: String = "",
    val invitedCount: Int = 0,
    val qualifyingCount: Int = 0,
    val referredByCode: String = "",
    val referredByUid: String = "",
    val usedReferral: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralInvite(
    @DocumentId val id: String = "",
    val inviterUid: String = "",
    val referralCode: String = "",
    val inviteeUid: String = "",
    val inviteeDisplayName: String = "",
    val deviceFingerprint: String = "",
    val step1Installed: Boolean = true,
    val step2ProfileVerified: Boolean = false,
    val step3FirstActionDone: Boolean = false,
    val step4Completed: Boolean = false,
    val status: String = ReferralInviteStatus.IN_PROGRESS.name,
    val rewardCredited: Boolean = false,
    val rewardCents: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun completedStepsCount(): Int = listOf(
        step1Installed,
        step2ProfileVerified,
        step3FirstActionDone,
        step4Completed
    ).count { it }
}

@Keep
@IgnoreExtraProperties
data class PromoWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val balanceCents: Int = 0,
    val totalEarnedCents: Int = 0,
    val totalSpentOnBoostCents: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formattedBalance(): String {
        val euros = balanceCents / 100
        val cents = balanceCents % 100
        return String.format(java.util.Locale.US, "%d,%02d €", euros, cents)
    }
}

sealed interface ReferralValidationResult {
    data object Valid : ReferralValidationResult
    data class Rejected(val reason: String) : ReferralValidationResult
}

object ReferralPolicy {
    /**
     * Step 1 approved by user: in-app promo credits (+3 € / +3 €) usable only for boosting/promoting.
     * Steps 2 & 3 approved. Step 4 is NOT yet defined by the user — automatic payout stays disabled.
     */
    const val REWARD_ACTIVATION_ENABLED = false
    const val REWARD_AMOUNT_EUR_CENTS = 300
    const val REQUIRED_STEPS = 4

    val STEP_TITLES = listOf(
        "1. Регистрация с покана или код",
        "2. Попълнен и потвърден профил",
        "3. Първа реална активност (обява или запитване)",
        "4. Финално условие (очаква дефиниране преди активиране)"
    )

    fun generateCodeForUser(uid: String): String {
        val raw = uid.filter { it.isLetterOrDigit() }.uppercase()
        val suffix = (raw + "USLUGIBG").take(6)
        return "UBG-$suffix"
    }

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "")

    fun canCreateInvite(
        inviterUid: String,
        inviteeUid: String,
        code: String,
        existingInvites: List<ReferralInvite>,
        alreadyUsedReferral: Boolean,
        currentDeviceFingerprint: String = ""
    ): ReferralValidationResult {
        if (inviterUid.isBlank() || inviteeUid.isBlank()) {
            return ReferralValidationResult.Rejected("Невалиден профил за покана.")
        }
        if (inviterUid == inviteeUid) {
            return ReferralValidationResult.Rejected("Не можете да използвате собствен код за покана.")
        }
        if (alreadyUsedReferral) {
            return ReferralValidationResult.Rejected("Този профил вече е участвал в програма за покани.")
        }
        if (normalizeCode(code).length < 5) {
            return ReferralValidationResult.Rejected("Невалиден формат на кода за покана.")
        }
        if (existingInvites.any { it.inviteeUid == inviteeUid }) {
            return ReferralValidationResult.Rejected("Потребителят вече е регистриран чрез покана.")
        }
        if (currentDeviceFingerprint.isNotBlank() &&
            existingInvites.any { it.deviceFingerprint == currentDeviceFingerprint }
        ) {
            return ReferralValidationResult.Rejected("Устройството вече е използвано за реферална покана.")
        }
        return ReferralValidationResult.Valid
    }
}
