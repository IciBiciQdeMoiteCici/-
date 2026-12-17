package com.example.data.directory

import androidx.annotation.Keep

/*
 * Business directory model. Directory entries describe real businesses taken from approved
 * sources or supplied by the businesses themselves. They are kept apart from marketplace
 * listings (offers and requests that signed-in people publish), never carry ratings, reviews,
 * orders or profile statistics, and always name where their facts came from.
 *
 * Entries are stored only in the collections named in [DirectoryCollections], inside the database
 * named in [DirectoryDatabase]. See docs/DIRECTORY_AND_COMPLIANCE.md.
 */

/** Where something shown in the app comes from. Every listing page says which one it is. */
enum class ListingOrigin {
    /** Published by a signed-in person through the marketplace (offers and requests). */
    MARKETPLACE_USER,

    /** A business entry from an approved data source; the business has not joined УслугиБГ. */
    DIRECTORY_IMPORTED,

    /** A directory entry whose owner proved control of the business and now manages it. */
    DIRECTORY_CLAIMED
}

/** How far the facts shown have been checked. */
enum class VerificationLevel(val label: String) {
    /** Nobody has checked the facts. */
    UNVERIFIED("Непроверено"),

    /** The facts were compared with the named source on the "last verified" date. */
    SOURCE_CHECKED("Проверено в източника"),

    /** The owner proved control of the business and confirmed the facts. */
    OWNER_VERIFIED("Потвърдено от собственика")
}

/** Whether a directory entry may be shown. Only [APPROVED_TO_PUBLISH] entries appear to users. */
enum class PublicationStatus(val label: String) {
    /** A moderator reviewed the record and its licence. It says nothing about the quality of the work. */
    APPROVED_TO_PUBLISH("Одобрено за публикуване"),
    PENDING_REVIEW("Чака преглед"),

    /** Hidden: an objection is being checked, or the right to show the data is in doubt. */
    RESTRICTED("Ограничено"),

    /** Not published. A removed business is also kept as an erased record in this state, so it cannot come back. */
    REJECTED("Отхвърлено")
}

/** A pending claim is not visible here on purpose: only the claimant and the moderators see it. */
enum class ClaimStatus { UNCLAIMED, CLAIMED }

/** Why the facts may be shown to the public. */
enum class ReusePermission(val label: String) {
    ALLOWED_BY_LICENCE_WITH_ATTRIBUTION("Лицензът на източника го позволява, с посочване на източника"),
    SUPPLIED_BY_OWNER("Данните са подадени от фирмата"),
    NOT_CONFIRMED("Няма потвърдено право за ползване")
}

/** What the quality review found about the service the business is listed under. */
enum class DataQuality(val label: String) {
    SERVICE_STATED_ON_WEBSITE("Услугата е посочена на сайта на фирмата"),
    SERVICE_STATED_IN_NAME("Услугата личи от името на фирмата"),
    CONFIRMED_BY_OWNER("Данните са потвърдени от фирмата"),
    NOT_REVIEWED("Услугата не е проверена")
}

/**
 * The legal footing for showing a phone number. A number without one is never shown: the app
 * never invents numbers and does not assume a sole trader's mobile is a public business line.
 */
enum class ContactBasis {
    NONE,

    /** Published by the business itself as its business line (own website or official register). */
    OFFICIAL_BUSINESS_SOURCE,

    /** Given by the business to УслугиБГ for publication (claim, onboarding or written consent). */
    SUPPLIED_BY_BUSINESS,

    /** Delivered by a licensed data provider whose terms allow republishing it. */
    LICENSED_PROVIDER
}

/** Who wrote the description shown. */
enum class DescriptionOrigin {
    /** Written by УслугиБГ from facts that may lawfully be used (name, services, place). */
    NEUTRAL_FACTS,

    /** Written or approved by the business. */
    SUPPLIED_BY_BUSINESS,

    /** Copied from a source whose licence allows reusing its text. */
    LICENSED_FROM_SOURCE
}

enum class ServiceArea { LOCAL, REMOTE, NATIONWIDE }

/** A phone number that passed validation, with the basis for publishing it. */
data class AuthorizedPhone(
    /** International form, e.g. "+35921234567". */
    val e164: String,
    val basis: ContactBasis,
    val kind: PhoneKind
)

/** A photo that may be shown: an https link, its licence and the credit line to display. */
data class AuthorizedImage(
    val url: String,
    val licence: String,
    val credit: String
)

/** One business in the directory. Dates are days since 1970-01-01 (UTC). */
@Keep
data class DirectoryEntry(
    val id: String,
    val name: String,
    /** A [com.example.data.remote.ServiceCategory] key, the same categories the marketplace uses. */
    val category: String,
    val subcategories: List<String> = emptyList(),
    /** [DirectoryProfession] ids. The first one decides the category. */
    val professions: List<String> = emptyList(),
    /** A place label from [com.example.data.location.BulgarianLocations]. */
    val city: String,
    val district: String = "",
    /** The province (област) of [city], so nearby towns can be offered. */
    val province: String = "",
    val neighborhood: String = "",
    val serviceArea: ServiceArea = ServiceArea.LOCAL,
    val phone: AuthorizedPhone? = null,
    val website: String = "",
    val description: String = "",
    val descriptionOrigin: DescriptionOrigin = DescriptionOrigin.NEUTRAL_FACTS,
    val images: List<AuthorizedImage> = emptyList(),
    /** The [DataSource.id] the facts came from. */
    val sourceId: String,
    /** The source's own page for this business, when it has one. */
    val sourceRecordUrl: String = "",
    /** The source's record id, kept to update the entry and to honour removals on re-import. */
    val sourceRecordId: String = "",
    /** Licence or permission reference, e.g. "CC0-1.0" or a contract number. */
    val licenceRef: String,
    val reuse: ReusePermission = ReusePermission.NOT_CONFIRMED,
    val quality: DataQuality = DataQuality.NOT_REVIEWED,
    /** ЕИК of a company, only when taken from a lawful source such as the Commercial Register. */
    val registrationId: String = "",
    /** The day the facts were taken from the source. */
    val importedOnDay: Long,
    val lastVerifiedOnDay: Long? = null,
    val verification: VerificationLevel = VerificationLevel.UNVERIFIED,
    val publication: PublicationStatus = PublicationStatus.PENDING_REVIEW,
    val claim: ClaimStatus = ClaimStatus.UNCLAIMED,
    /** The signed-in user who manages a claimed entry. */
    val ownerUserId: String = "",
    /** The day a moderator confirmed that [ownerUserId] runs the business. */
    val ownerVerifiedOnDay: Long? = null,
    /** The latest entry in the audit log; also used to notice changes made by someone else. */
    val lastAuditId: String = "",
    /** The day the record appeared in the directory. Set by the server. */
    val addedOnDay: Long? = null,
    /** The day the stored record last changed. */
    val updatedOnDay: Long? = null,
    /** Set when the business was erased on request: see [suppressionKeys]. */
    val suppressedAs: Set<String> = emptySet(),
    /** Hidden Firebase sorting priority (higher appears first). Never modified by the client app. */
    val rating: Double = 0.0
) {
    val origin: ListingOrigin
        get() = if (claim == ClaimStatus.CLAIMED) ListingOrigin.DIRECTORY_CLAIMED else ListingOrigin.DIRECTORY_IMPORTED

    val isVisible: Boolean get() = publication == PublicationStatus.APPROVED_TO_PUBLISH

    /** The claim was checked: the owner completed the verification process. Not a promise of quality. */
    val isOwnerVerified: Boolean
        get() = claim == ClaimStatus.CLAIMED && ownerUserId.isNotBlank() &&
            verification == VerificationLevel.OWNER_VERIFIED && ownerVerifiedOnDay != null
}

/** What a listing page shows about where its facts came from and how fresh they are. */
data class ListingProvenance(
    val origin: ListingOrigin,
    val verification: VerificationLevel,
    val sourceName: String = "",
    val sourceUrl: String = "",
    val attribution: String = "",
    val lastVerifiedOnDay: Long? = null
) {
    val title: String
        get() = when (origin) {
            ListingOrigin.MARKETPLACE_USER -> "Обява от потребител на УслугиБГ"
            ListingOrigin.DIRECTORY_IMPORTED -> "Фирма от каталога"
            ListingOrigin.DIRECTORY_CLAIMED -> "Фирмен профил, управляван от собственика"
        }

    val explanation: String
        get() = when (origin) {
            ListingOrigin.MARKETPLACE_USER ->
                "Публикувана е от регистриран потребител. УслугиБГ не проверява самоличността, " +
                    "квалификацията и цените на изпълнителите. Прочетете отзивите и уточнете " +
                    "подробностите, преди да възложите работа."
            ListingOrigin.DIRECTORY_IMPORTED ->
                "Данните са взети от посочения източник. Фирмата не е регистрирана в УслугиБГ и " +
                    "не е потвърдила информацията. Няма отзиви и поръчки, защото не е потребител."
            ListingOrigin.DIRECTORY_CLAIMED ->
                "Собственикът доказа, че управлява фирмата, и поддържа тези данни. Отзиви и " +
                    "поръчки има само ако фирмата работи и чрез обяви в УслугиБГ."
        }
}

/** Every marketplace listing: published by a user and not verified, because no verification exists yet. */
fun marketplaceProvenance(): ListingProvenance =
    ListingProvenance(ListingOrigin.MARKETPLACE_USER, VerificationLevel.UNVERIFIED)

/** The provenance shown on a directory entry's page. */
fun DirectoryEntry.provenance(registry: SourceRegistry = SourceRegistry): ListingProvenance {
    val source = registry.byId(sourceId)
    return ListingProvenance(
        origin = origin,
        verification = verification,
        sourceName = source?.name.orEmpty(),
        sourceUrl = sourceRecordUrl.ifBlank { source?.url.orEmpty() },
        attribution = source?.attribution.orEmpty(),
        lastVerifiedOnDay = lastVerifiedOnDay
    )
}
