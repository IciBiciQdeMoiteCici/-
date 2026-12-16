package com.example.data.directory

import com.example.data.remote.ServiceCategory
import java.security.SecureRandom

/** The result of a workflow step: the changed values, or the reason the step was refused. */
sealed interface WorkflowResult<out T> {
    data class Done<T>(val value: T) : WorkflowResult<T>
    data class Refused(val reason: String) : WorkflowResult<Nothing>
}

enum class RequestStatus(val label: String) {
    PENDING("Чака проверка"),
    APPROVED("Одобрена"),
    REJECTED("Отказана")
}

/**
 * How a person proves they run the business. A moderator checks the claimant's code through a
 * channel the business itself controls; the app sends no codes on its own.
 */
enum class VerificationMethod(
    val label: String,
    /** What the claimant does. */
    val instruction: String,
    /** What the moderator does before approving. */
    val check: String
) {
    WEBSITE_TOKEN(
        "Код на сайта на фирмата",
        "Поставете кода на видимо място на сайта на фирмата. Модератор ще отвори сайта и ще го провери.",
        "Отворете сайта от записа и намерете кода на него."
    ),
    CODE_BY_LISTED_LANDLINE(
        "Код по стационарния телефон на фирмата",
        "Модератор ще се обади на стационарния телефон, посочен в каталога. Продиктувайте му кода.",
        "Обадете се на стационарния телефон от записа и поискайте кода."
    ),
    CODE_BY_DOMAIN_EMAIL(
        "Код от имейл на домейна на фирмата",
        "Модератор ще пише на имейла, публикуван на сайта на фирмата. Отговорете с кода от същия адрес.",
        "Пишете на имейла, публикуван на сайта на фирмата. Кодът трябва да дойде от същия адрес."
    ),
    REGISTRY_CONTACT(
        "Чрез Търговския регистър",
        "Посочете ЕИК в бележката. Модератор ще сравни данните и ще поиска кода чрез контакта или адреса, вписан в регистъра.",
        "Намерете фирмата в Търговския регистър по ЕИК и поискайте кода чрез контакта или адреса, вписан там."
    )
}

data class ClaimRequest(
    val entryId: String,
    val entryName: String,
    val userId: String,
    val method: VerificationMethod,
    /** Shown to the claimant and the moderators only. */
    val code: String,
    /** The claimant's role in the business. */
    val role: String,
    val note: String = "",
    val submittedOnDay: Long,
    val status: RequestStatus = RequestStatus.PENDING,
    val decidedOnDay: Long? = null,
    val decisionNote: String = "",
    val lastAuditId: String = ""
) {
    /** One request per person and business, so nobody can flood the queue. */
    val id: String get() = idOf(entryId, userId)

    companion object {
        fun idOf(entryId: String, userId: String): String = "${entryId}_$userId"
    }
}

/**
 * Claiming: a business owner proves control and then manages the entry. A pending claim changes
 * nothing about the entry, so a false claim can neither block the real owner nor be seen by others.
 */
object ClaimWorkflow {

    const val MAX_ROLE = 80
    const val MAX_NOTE = 500

    /** No letters or digits that look or sound alike. */
    private const val CODE_LETTERS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    fun newCode(random: SecureRandom = SecureRandom()): String =
        "UBG-" + (1..8).map { CODE_LETTERS[random.nextInt(CODE_LETTERS.length)] }.joinToString("")

    fun methodsFor(entry: DirectoryEntry): List<VerificationMethod> = buildList {
        if (entry.website.isNotBlank()) {
            add(VerificationMethod.WEBSITE_TOKEN)
            add(VerificationMethod.CODE_BY_DOMAIN_EMAIL)
        }
        val phoneKind = entry.phone?.kind
        // A mobile number may be someone's private phone, so it is never used for the check.
        if (phoneKind != null && phoneKind != PhoneKind.MOBILE && phoneKind != PhoneKind.PREMIUM) {
            add(VerificationMethod.CODE_BY_LISTED_LANDLINE)
        }
        add(VerificationMethod.REGISTRY_CONTACT)
    }

    fun submit(entry: DirectoryEntry, request: ClaimRequest): WorkflowResult<ClaimRequest> {
        val clean = request.copy(role = request.role.trim(), note = request.note.trim())
        return when {
            request.entryId != entry.id -> WorkflowResult.Refused("Заявката е за друг запис")
            request.userId.isBlank() -> WorkflowResult.Refused("Влезте в профила си, за да подадете заявка")
            request.status != RequestStatus.PENDING -> WorkflowResult.Refused("Заявката вече е обработена")
            !entry.isVisible -> WorkflowResult.Refused("Записът не е активен")
            entry.claim == ClaimStatus.CLAIMED -> WorkflowResult.Refused("Фирмата вече се управлява от собственика си")
            request.method !in methodsFor(entry) -> WorkflowResult.Refused("Този начин на проверка не е възможен за записа")
            clean.role.length < 2 -> WorkflowResult.Refused("Посочете каква е връзката ви с фирмата")
            clean.role.length > MAX_ROLE || clean.note.length > MAX_NOTE -> WorkflowResult.Refused("Текстът е твърде дълъг")
            else -> WorkflowResult.Done(clean)
        }
    }

    /** Only after the code was confirmed through the company's own channel, and never for oneself. */
    fun approve(entry: DirectoryEntry, request: ClaimRequest, moderatorId: String, day: Long): WorkflowResult<Pair<DirectoryEntry, ClaimRequest>> = when {
        request.entryId != entry.id -> WorkflowResult.Refused("Заявката е за друг запис")
        request.status != RequestStatus.PENDING -> WorkflowResult.Refused("Няма чакаща заявка")
        request.userId == moderatorId -> WorkflowResult.Refused("Не можете да одобрите собствената си заявка. Друг модератор трябва да я провери.")
        !entry.isVisible -> WorkflowResult.Refused("Записът не е активен")
        entry.claim == ClaimStatus.CLAIMED -> WorkflowResult.Refused("Фирмата вече има потвърден собственик")
        else -> WorkflowResult.Done(
            entry.copy(
                claim = ClaimStatus.CLAIMED,
                ownerUserId = request.userId,
                verification = VerificationLevel.OWNER_VERIFIED,
                quality = DataQuality.CONFIRMED_BY_OWNER,
                ownerVerifiedOnDay = day,
                lastVerifiedOnDay = day
            ) to request.copy(status = RequestStatus.APPROVED, decidedOnDay = day, decisionNote = "")
        )
    }

    /** A refusal must give the reason, so the person knows what to fix. */
    fun reject(request: ClaimRequest, day: Long, reason: String): WorkflowResult<ClaimRequest> = when {
        reason.isBlank() -> WorkflowResult.Refused("Посочете причина за отказа")
        request.status != RequestStatus.PENDING -> WorkflowResult.Refused("Няма чакаща заявка")
        else -> WorkflowResult.Done(
            request.copy(status = RequestStatus.REJECTED, decidedOnDay = day, decisionNote = reason.trim().take(MAX_NOTE))
        )
    }

    /**
     * Takes the entry back from a wrongly approved or former owner. What they supplied is dropped
     * and the entry is hidden until a moderator has checked the remaining facts again.
     */
    fun revoke(entry: DirectoryEntry): WorkflowResult<DirectoryEntry> =
        if (entry.claim != ClaimStatus.CLAIMED) {
            WorkflowResult.Refused("Записът няма потвърден собственик")
        } else {
            WorkflowResult.Done(
                entry.copy(
                    claim = ClaimStatus.UNCLAIMED,
                    ownerUserId = "",
                    ownerVerifiedOnDay = null,
                    verification = VerificationLevel.UNVERIFIED,
                    quality = DataQuality.NOT_REVIEWED,
                    phone = entry.phone?.takeIf { it.basis != ContactBasis.SUPPLIED_BY_BUSINESS },
                    website = "",
                    description = "",
                    descriptionOrigin = DescriptionOrigin.NEUTRAL_FACTS,
                    serviceArea = ServiceArea.LOCAL,
                    publication = PublicationStatus.RESTRICTED
                )
            )
        }
}

/**
 * What the verified owner changes directly. The name, services and place decide where the business
 * is found, so changing them goes through a correction that a moderator checks.
 */
object OwnerEdits {

    const val MAX_DESCRIPTION = 1500
    const val MIN_DESCRIPTION = 40

    private fun ownerCheck(entry: DirectoryEntry, userId: String): String? = when {
        entry.claim != ClaimStatus.CLAIMED -> "Фирмата не е заявена"
        entry.ownerUserId.isBlank() || entry.ownerUserId != userId -> "Само собственикът може да променя записа"
        !entry.isVisible -> "Записът не е активен"
        else -> null
    }

    /** Applies all edits of one form, or none of them. */
    fun save(
        entry: DirectoryEntry,
        userId: String,
        phone: String,
        website: String,
        description: String,
        serviceArea: ServiceArea,
        day: Long
    ): WorkflowResult<DirectoryEntry> {
        var current = entry
        val steps = listOf<(DirectoryEntry) -> WorkflowResult<DirectoryEntry>>(
            { setPhone(it, userId, phone, day) },
            { setWebsite(it, userId, website, day) },
            { setDescription(it, userId, description, day) }
        )
        for (step in steps) {
            when (val result = step(current)) {
                is WorkflowResult.Done -> current = result.value
                is WorkflowResult.Refused -> return result
            }
        }
        return WorkflowResult.Done(current.copy(serviceArea = serviceArea))
    }

    /** The owner may publish any of their numbers, mobile included, because they supply it themselves. */
    fun setPhone(entry: DirectoryEntry, userId: String, raw: String, day: Long): WorkflowResult<DirectoryEntry> {
        ownerCheck(entry, userId)?.let { return WorkflowResult.Refused(it) }
        if (raw.isBlank()) return WorkflowResult.Done(entry.copy(phone = null, lastVerifiedOnDay = day))
        val checked = DirectoryQuality.checkPhone(raw, ContactBasis.SUPPLIED_BY_BUSINESS)
        val phone = checked.value ?: return WorkflowResult.Refused(checked.issues.firstOrNull()?.code?.message ?: "Невалиден номер")
        return WorkflowResult.Done(entry.copy(phone = phone, lastVerifiedOnDay = day))
    }

    fun setWebsite(entry: DirectoryEntry, userId: String, raw: String, day: Long): WorkflowResult<DirectoryEntry> {
        ownerCheck(entry, userId)?.let { return WorkflowResult.Refused(it) }
        val checked = DirectoryQuality.checkWebsite(raw)
        if (checked.issues.isNotEmpty() || checked.value.length > 300) return WorkflowResult.Refused("Невалиден адрес на сайт")
        return WorkflowResult.Done(entry.copy(website = checked.value, lastVerifiedOnDay = day))
    }

    fun setDescription(entry: DirectoryEntry, userId: String, text: String, day: Long): WorkflowResult<DirectoryEntry> {
        ownerCheck(entry, userId)?.let { return WorkflowResult.Refused(it) }
        val clean = text.trim()
        return when {
            clean.length > MAX_DESCRIPTION -> WorkflowResult.Refused("Описанието е твърде дълго (до $MAX_DESCRIPTION знака)")
            clean.isEmpty() -> WorkflowResult.Done(
                entry.copy(description = "", descriptionOrigin = DescriptionOrigin.NEUTRAL_FACTS, lastVerifiedOnDay = day)
                    .withFreshNeutralDescription()
            )
            clean.length < MIN_DESCRIPTION -> WorkflowResult.Refused("Опишете услугите с поне $MIN_DESCRIPTION знака или оставете полето празно")
            else -> WorkflowResult.Done(
                entry.copy(description = clean, descriptionOrigin = DescriptionOrigin.SUPPLIED_BY_BUSINESS, lastVerifiedOnDay = day)
            )
        }
    }
}

enum class RequestType(val label: String, val explanation: String) {
    CORRECTION("Корекция", "Нещо в записа е грешно или остаряло."),
    OBJECTION("Възражение", "Възразявате срещу показването на данни, които се отнасят до вас."),
    REMOVAL("Премахване", "Искате фирмата да не присъства в каталога."),
    REPORT("Сигнал", "Записът е подвеждащ, злонамерен или се представя за друга фирма.")
}

enum class RequestReason(val label: String, val type: RequestType) {
    PERSONAL_DATA("Записът съдържа мои лични данни", RequestType.OBJECTION),
    OWN_SITUATION("Друга причина, свързана с мен", RequestType.OBJECTION),
    OWNER_REQUEST("Управлявам фирмата и не желая да присъства", RequestType.REMOVAL),
    BUSINESS_CLOSED("Фирмата е прекратила дейност", RequestType.REMOVAL),
    MISLEADING("Подвеждаща информация", RequestType.REPORT),
    IMPERSONATION("Представя се за друга фирма", RequestType.REPORT),
    FRAUD("Съмнение за измама", RequestType.REPORT),
    INAPPROPRIATE("Неподходящо съдържание", RequestType.REPORT)
}

enum class CorrectableField(val label: String) {
    NAME("Име"),
    SERVICE("Услуга"),
    CITY("Населено място"),
    DISTRICT("Район"),
    PHONE("Телефон"),
    WEBSITE("Сайт"),
    DESCRIPTION("Описание")
}

/** Anything a person asks the moderators to change, check or take down. */
data class DirectoryRequest(
    val entryId: String,
    val entryName: String,
    val userId: String,
    val type: RequestType,
    /** Set for corrections only. */
    val field: CorrectableField? = null,
    val proposedValue: String = "",
    /** Set for every other type. */
    val reason: RequestReason? = null,
    val details: String = "",
    val submittedOnDay: Long,
    val status: RequestStatus = RequestStatus.PENDING,
    val decidedOnDay: Long? = null,
    val decisionNote: String = "",
    val lastAuditId: String = ""
) {
    /** One open request of each type per person and business. */
    val id: String get() = "${entryId}_${userId}_${type.name}"
}

/** Submitting a request never changes the entry: only a moderator can hide, change or remove it. */
object RequestWorkflow {

    const val MAX_VALUE = 300
    const val MAX_DETAILS = 1000

    fun submit(entry: DirectoryEntry, request: DirectoryRequest): WorkflowResult<DirectoryRequest> {
        val clean = request.copy(proposedValue = request.proposedValue.trim(), details = request.details.trim())
        val correction = request.type == RequestType.CORRECTION
        return when {
            request.entryId != entry.id -> WorkflowResult.Refused("Заявката е за друг запис")
            request.userId.isBlank() -> WorkflowResult.Refused("Влезте в профила си, за да подадете заявка")
            !entry.isVisible -> WorkflowResult.Refused("Записът не е активен")
            clean.proposedValue.length > MAX_VALUE || clean.details.length > MAX_DETAILS -> WorkflowResult.Refused("Текстът е твърде дълъг")
            correction && request.field == null -> WorkflowResult.Refused("Изберете какво трябва да се поправи")
            correction && clean.proposedValue.isEmpty() && clean.details.isEmpty() ->
                WorkflowResult.Refused("Посочете вярната информация или обяснете какво да се премахне")
            !correction && request.reason?.type != request.type -> WorkflowResult.Refused("Изберете причина")
            request.type == RequestType.REPORT && clean.details.length < 10 -> WorkflowResult.Refused("Опишете накратко проблема")
            else -> WorkflowResult.Done(clean)
        }
    }

    fun reject(request: DirectoryRequest, day: Long, reason: String): WorkflowResult<DirectoryRequest> = when {
        reason.isBlank() -> WorkflowResult.Refused("Посочете причина за отказа")
        request.status != RequestStatus.PENDING -> WorkflowResult.Refused("Заявката вече е обработена")
        else -> WorkflowResult.Done(
            request.copy(status = RequestStatus.REJECTED, decidedOnDay = day, decisionNote = reason.trim().take(MAX_DETAILS))
        )
    }

    /** Handled: the entry was hidden, erased or changed because of it, or a report was dealt with. */
    fun close(request: DirectoryRequest, day: Long, note: String = ""): WorkflowResult<DirectoryRequest> =
        if (request.status != RequestStatus.PENDING) {
            WorkflowResult.Refused("Заявката вече е обработена")
        } else {
            WorkflowResult.Done(
                request.copy(status = RequestStatus.APPROVED, decidedOnDay = day, decisionNote = note.trim().take(MAX_DETAILS))
            )
        }

    internal fun openProblem(entry: DirectoryEntry, request: DirectoryRequest): String? = when {
        request.entryId != entry.id -> "Заявката е за друг запис"
        request.status != RequestStatus.PENDING -> "Заявката вече е обработена"
        else -> null
    }
}

/**
 * Corrections suggested by anyone and applied by a moderator after checking. They can remove a phone
 * number or a description but never add one: only the verified owner supplies those, in [OwnerEdits].
 */
object CorrectionWorkflow {

    fun apply(entry: DirectoryEntry, request: DirectoryRequest, day: Long): WorkflowResult<Pair<DirectoryEntry, DirectoryRequest>> {
        RequestWorkflow.openProblem(entry, request)?.let { return WorkflowResult.Refused(it) }
        val value = request.proposedValue.trim()

        val updated: DirectoryEntry = when (request.field) {
            null -> return WorkflowResult.Refused("Заявката не е за корекция")
            CorrectableField.NAME -> {
                val checked = DirectoryQuality.checkName(value)
                if (checked.issues.any { it.code.blocksRecord }) return WorkflowResult.Refused("Името е невалидно")
                entry.copy(name = checked.value)
            }
            CorrectableField.SERVICE -> {
                val professions = value.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                val known = professions.mapNotNull(DirectoryProfessions::byId)
                if (known.isEmpty() || known.size != professions.size) return WorkflowResult.Refused("Услугата не е от списъка")
                if (known.size > MAX_PROFESSIONS) return WorkflowResult.Refused("Изберете до $MAX_PROFESSIONS услуги")
                entry.copy(category = known.first().category.name, professions = known.map { it.id }, subcategories = emptyList())
            }
            CorrectableField.CITY -> {
                val place = DirectoryQuality.checkPlace(value, "").value
                    ?: return WorkflowResult.Refused("Населеното място не е разпознато")
                entry.copy(city = place.city, district = place.district, province = DirectoryQuality.provinceOf(place.city))
            }
            CorrectableField.DISTRICT -> {
                if (value.isEmpty()) {
                    entry.copy(district = "")
                } else {
                    val checked = DirectoryQuality.checkPlace(entry.city, value)
                    val district = checked.value?.district.orEmpty()
                    if (district.isEmpty()) return WorkflowResult.Refused("Районът не е от този град")
                    entry.copy(district = district)
                }
            }
            CorrectableField.PHONE ->
                if (value.isEmpty()) entry.copy(phone = null)
                else return WorkflowResult.Refused("Телефон може да добави само собственикът, от профила на фирмата")
            CorrectableField.WEBSITE -> {
                val checked = DirectoryQuality.checkWebsite(value)
                if (checked.issues.isNotEmpty()) return WorkflowResult.Refused("Невалиден адрес на сайт")
                entry.copy(website = checked.value)
            }
            CorrectableField.DESCRIPTION ->
                if (value.isEmpty()) entry.copy(description = "", descriptionOrigin = DescriptionOrigin.NEUTRAL_FACTS)
                else return WorkflowResult.Refused("Описание може да добави само собственикът, от профила на фирмата")
        }
        return WorkflowResult.Done(
            updated.withFreshNeutralDescription().copy(lastVerifiedOnDay = day) to
                request.copy(status = RequestStatus.APPROVED, decidedOnDay = day)
        )
    }

    const val MAX_PROFESSIONS = 5
}

/**
 * Removal and objections. A moderator can hide the entry while checking. Approval erases the
 * business data and keeps only the source's record id and hashes, so no import can bring it back.
 */
object RemovalWorkflow {

    fun restrict(entry: DirectoryEntry): WorkflowResult<DirectoryEntry> =
        if (entry.isVisible) WorkflowResult.Done(entry.copy(publication = PublicationStatus.RESTRICTED))
        else WorkflowResult.Refused("Записът вече не се показва")

    fun erase(entry: DirectoryEntry, day: Long): WorkflowResult<DirectoryEntry> {
        if (entry.name.isBlank()) return WorkflowResult.Refused("Записът вече е премахнат")
        return WorkflowResult.Done(entry.copy(
            name = "",
            category = "",
            subcategories = emptyList(),
            professions = emptyList(),
            city = "",
            district = "",
            province = "",
            neighborhood = "",
            serviceArea = ServiceArea.LOCAL,
            phone = null,
            website = "",
            description = "",
            descriptionOrigin = DescriptionOrigin.NEUTRAL_FACTS,
            images = emptyList(),
            sourceRecordUrl = "",
            registrationId = "",
            publication = PublicationStatus.REJECTED,
            claim = ClaimStatus.UNCLAIMED,
            ownerUserId = "",
            ownerVerifiedOnDay = null,
            verification = VerificationLevel.UNVERIFIED,
            quality = DataQuality.NOT_REVIEWED,
            lastVerifiedOnDay = day,
            suppressedAs = entry.suppressionKeys()
        ))
    }
}

/** A moderator's decision to show an entry: a new one, or one that was hidden during a check. */
object PublicationReview {

    fun approve(entry: DirectoryEntry, day: Long): WorkflowResult<DirectoryEntry> {
        if (entry.isVisible) return WorkflowResult.Refused("Записът вече е публикуван")
        if (entry.name.isBlank()) return WorkflowResult.Refused("Записът е премахнат по искане и не се връща")
        if (entry.reuse == ReusePermission.NOT_CONFIRMED) return WorkflowResult.Refused("Няма потвърдено право за ползване на данните")
        val blocking = DirectoryQuality.review(entry.copy(lastVerifiedOnDay = day), day).filter { it.severity == IssueSeverity.ERROR }
        if (blocking.isNotEmpty()) return WorkflowResult.Refused(blocking.first().code.message)
        val level = if (entry.isOwnerVerified) entry.verification else VerificationLevel.SOURCE_CHECKED
        return WorkflowResult.Done(
            entry.copy(publication = PublicationStatus.APPROVED_TO_PUBLISH, verification = level, lastVerifiedOnDay = day)
        )
    }
}

/** What happened, for the audit log. Ordinary users can neither read nor change the log. */
enum class AuditAction(val label: String) {
    IMPORTED("Внасяне"),
    CLAIM_APPROVED("Потвърден собственик"),
    CLAIM_REJECTED("Отказана заявка за собственост"),
    OWNERSHIP_REVOKED("Отнето управление"),
    OWNERSHIP_GIVEN_UP("Отказ от управление при изтрит акаунт"),
    CORRECTION_APPLIED("Приложена корекция"),
    REQUEST_CLOSED("Затворена заявка"),
    REQUEST_REJECTED("Отказана заявка"),
    APPROVED("Публикуване"),
    RESTRICTED("Скриване до проверка"),
    REMOVED("Премахване"),
    OWNER_EDITED("Промяна от собственика")
}

enum class AuditRole { MODERATOR, OWNER, IMPORT }

/** Says who did what and which fields changed, never the old or new values. */
data class AuditEntry(
    val action: AuditAction,
    val entryId: String,
    val actorId: String,
    val actorRole: AuditRole,
    /** The claim or request this decided, if any. */
    val requestId: String = "",
    val note: String = ""
)

/**
 * A description UslugiBG wrote from the facts is rewritten whenever the facts change, so it never
 * states an old name, category or place. Texts supplied by the business or a licensed source are kept.
 */
internal fun DirectoryEntry.withFreshNeutralDescription(): DirectoryEntry {
    if (descriptionOrigin != DescriptionOrigin.NEUTRAL_FACTS) return this
    val serviceCategory = ServiceCategory.entries.firstOrNull { it.name == this.category } ?: return this
    if (name.isBlank() || city.isBlank()) return this
    val services = professions.mapNotNull { DirectoryProfessions.byId(it)?.label }.ifEmpty { subcategories }
    return copy(description = DirectoryQuality.neutralDescription(name, serviceCategory, services, city))
}
