package com.example.data.directory

import com.example.data.location.BulgarianLocations
import com.example.data.location.PlaceKind
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import java.net.URI

enum class IssueSeverity { ERROR, WARNING }

/**
 * Problems the quality checks can find. Record errors stop a record from entering the
 * directory; field errors drop only that field. Nothing is ever filled in by guessing.
 */
enum class IssueCode(val message: String, val severity: IssueSeverity, val blocksRecord: Boolean) {
    SOURCE_UNKNOWN("Източникът не е в регистъра на източниците", IssueSeverity.ERROR, true),
    SOURCE_NOT_APPROVED("Източникът не е одобрен за внос", IssueSeverity.ERROR, true),
    MISSING_LICENCE("Липсва препратка към лиценз или разрешение", IssueSeverity.ERROR, true),
    MISSING_ATTRIBUTION("Източникът няма текст за посочване", IssueSeverity.ERROR, true),
    SUPPRESSED("Фирмата е поискала премахване — записът не се внася отново", IssueSeverity.ERROR, true),
    MISSING_NAME("Липсва име", IssueSeverity.ERROR, true),
    INVALID_NAME("Името е невалидно", IssueSeverity.ERROR, true),
    NAME_NEEDS_REVIEW("Името изглежда необичайно", IssueSeverity.WARNING, false),
    MISSING_LOCATION("Липсва разпознаваемо населено място", IssueSeverity.ERROR, true),
    UNKNOWN_LOCATION("Населеното място не е в каталога", IssueSeverity.WARNING, false),
    DISTRICT_MISMATCH("Районът е известен като район на друг град", IssueSeverity.WARNING, false),
    UNKNOWN_DISTRICT("Районът не е в каталога", IssueSeverity.WARNING, false),
    INVALID_CATEGORY("Категорията не съществува", IssueSeverity.ERROR, true),
    UNKNOWN_SUBCATEGORY("Подкатегорията не е от тази категория", IssueSeverity.WARNING, false),
    UNKNOWN_PROFESSION("Услугата не е от списъка на каталога", IssueSeverity.ERROR, true),
    INVALID_PHONE("Невалиден телефонен номер", IssueSeverity.ERROR, false),
    PLACEHOLDER_PHONE("Телефонът прилича на примерен номер", IssueSeverity.ERROR, false),
    PREMIUM_PHONE("Номер с добавена стойност не се показва", IssueSeverity.ERROR, false),
    PHONE_WITHOUT_BASIS("Няма основание за публикуване на телефона", IssueSeverity.ERROR, false),
    MOBILE_NEEDS_CONSENT("Мобилен номер се показва само след потвърждение от фирмата", IssueSeverity.WARNING, false),
    INVALID_WEBSITE("Невалиден адрес на сайт", IssueSeverity.ERROR, false),
    INVALID_IMAGE("Невалидна връзка към снимка", IssueSeverity.ERROR, false),
    IMAGE_WITHOUT_LICENCE("Снимка без лиценз или авторство", IssueSeverity.ERROR, false),
    DESCRIPTION_NOT_REUSABLE("Описанието от източника не може да се използва; заменено е с неутрално", IssueSeverity.WARNING, false),
    OUTDATED("Данните не са проверявани повече от година", IssueSeverity.WARNING, false),
    DUPLICATE("Вече има запис със същия идентификатор", IssueSeverity.ERROR, true),
    POSSIBLE_DUPLICATE("Възможно е да е същата фирма", IssueSeverity.WARNING, false)
}

data class QualityIssue(val code: IssueCode, val field: String, val detail: String = "") {
    val severity: IssueSeverity get() = code.severity
}

/** A cleaned value plus the problems found while cleaning it. */
data class Checked<T>(val value: T, val issues: List<QualityIssue> = emptyList())

data class CheckedPlace(val city: String, val district: String)

object DirectoryQuality {

    const val STALE_AFTER_DAYS = 365L

    private val placeholderNames = setOf("тест", "test", "фирма", "без име", "n/a", "неизвестно", "unknown")
    private val urlInText = Regex("""(https?://|www\.)""", RegexOption.IGNORE_CASE)
    private val phoneInText = Regex("""\d{7,}""")
    private val hostPattern = Regex("""^[\p{L}\d]([\p{L}\d-]*[\p{L}\d])?(\.[\p{L}\d]([\p{L}\d-]*[\p{L}\d])?)*\.[\p{L}]{2,}$""")

    fun checkName(raw: String): Checked<String> {
        val name = raw.trim().replace(Regex("\\s+"), " ")
        val issues = mutableListOf<QualityIssue>()
        when {
            name.isEmpty() -> issues += QualityIssue(IssueCode.MISSING_NAME, "name")
            name.length < 2 || name.length > 120 || name.none(Char::isLetter) ||
                name.lowercase() in placeholderNames ->
                issues += QualityIssue(IssueCode.INVALID_NAME, "name", name)
            urlInText.containsMatchIn(name) || phoneInText.containsMatchIn(name.replace(" ", "")) ->
                issues += QualityIssue(IssueCode.NAME_NEEDS_REVIEW, "name", "съдържа адрес или телефон")
        }
        return Checked(name, issues)
    }

    /**
     * Places a record without guessing: the city must be a known place (or an unknown but
     * well-formed Bulgarian place name, flagged for review), and a district is checked against
     * that city's own districts so another city's district is never attached to it.
     */
    fun checkPlace(rawCity: String, rawDistrict: String): Checked<CheckedPlace?> {
        val issues = mutableListOf<QualityIssue>()
        val cityText = rawCity.trim()
        if (cityText.isEmpty()) return Checked(null, listOf(QualityIssue(IssueCode.MISSING_LOCATION, "city")))

        var place = BulgarianLocations.resolve(cityText)
        if (place.kind == PlaceKind.CUSTOM) {
            // Latin spelling of a known place, e.g. "Varna": accept only an exact transliteration.
            val match = BulgarianLocations.search(cityText, includeAreas = false).firstOrNull { label ->
                val short = BulgarianLocations.cleanLabel(label)
                BulgarianLocations.transliterate(short).equals(cityText, ignoreCase = true) ||
                    BulgarianLocations.transliterate(short, softSign = 'u').equals(cityText, ignoreCase = true)
            }
            if (match != null) place = BulgarianLocations.resolve(match)
        }
        val city: String
        var district = ""
        when (place.kind) {
            PlaceKind.AREA -> return Checked(null, listOf(QualityIssue(IssueCode.MISSING_LOCATION, "city", cityText)))
            PlaceKind.CITY, PlaceKind.TOWN -> city = place.label
            PlaceKind.DISTRICT, PlaceKind.NEIGHBORHOOD -> {
                city = place.city
                district = place.label
            }
            PlaceKind.CUSTOM -> {
                val named = BulgarianLocations.customPlaceOrNull(cityText)
                    ?: return Checked(null, listOf(QualityIssue(IssueCode.MISSING_LOCATION, "city", cityText)))
                issues += QualityIssue(IssueCode.UNKNOWN_LOCATION, "city", named)
                city = named
            }
        }

        val districtText = rawDistrict.trim()
        if (districtText.isNotEmpty()) {
            val cleaned = BulgarianLocations.cleanLabel(districtText)
            val label = if (cleaned.contains(BulgarianLocations.SEPARATOR)) cleaned else city + BulgarianLocations.SEPARATOR + cleaned
            val ownAreas = BulgarianLocations.subAreasOf(city)
            val shortName = BulgarianLocations.shortName(label)
            when {
                BulgarianLocations.cityOf(label).isNotEmpty() && BulgarianLocations.cityOf(label) != city ->
                    issues += QualityIssue(IssueCode.DISTRICT_MISMATCH, "district", label)
                label in ownAreas -> district = label
                BulgarianLocations.districtsByCity.any { (other, names) -> other != city && shortName in names } ->
                    issues += QualityIssue(IssueCode.DISTRICT_MISMATCH, "district", "$shortName не е район на $city")
                else -> issues += QualityIssue(IssueCode.UNKNOWN_DISTRICT, "district", label)
            }
        }
        return Checked(CheckedPlace(city, district), issues)
    }

    /** The province of a known city or town, or "" for a place the catalogue does not know. */
    fun provinceOf(city: String): String = BulgarianLocations.resolve(city).province

    fun checkCategory(rawCategory: String, rawSubcategories: List<String>): Checked<Pair<ServiceCategory, List<String>>?> {
        val category = ServiceCategory.entries.firstOrNull { it.name == rawCategory.trim() }
            ?: return Checked(null, listOf(QualityIssue(IssueCode.INVALID_CATEGORY, "category", rawCategory)))
        val known = ServiceCatalog.subcategoriesFor(category)
        val issues = mutableListOf<QualityIssue>()
        val kept = rawSubcategories.map { it.trim() }.filter { it.isNotEmpty() }.distinct().filter { sub ->
            val match = known.any { it.equals(sub, ignoreCase = true) }
            if (!match) issues += QualityIssue(IssueCode.UNKNOWN_SUBCATEGORY, "subcategories", sub)
            match
        }.map { sub -> known.first { it.equals(sub, ignoreCase = true) } }
        return Checked(category to kept, issues)
    }

    /**
     * A phone survives only when it is valid, not filler, not premium rate and has a basis for
     * publication. A mobile number from a third-party source is held back: it may be a sole
     * trader's private number, so it waits for the business itself to confirm it.
     */
    fun checkPhone(raw: String, basis: ContactBasis): Checked<AuthorizedPhone?> {
        if (raw.isBlank()) return Checked(null)
        val check = BulgarianPhone.check(raw)
        if (check !is PhoneCheck.Valid) {
            return Checked(null, listOf(QualityIssue(IssueCode.INVALID_PHONE, "phone", (check as PhoneCheck.Invalid).reason)))
        }
        val problem = when {
            check.placeholderLike -> IssueCode.PLACEHOLDER_PHONE
            check.kind == PhoneKind.PREMIUM -> IssueCode.PREMIUM_PHONE
            basis == ContactBasis.NONE -> IssueCode.PHONE_WITHOUT_BASIS
            check.kind == PhoneKind.MOBILE && basis != ContactBasis.SUPPLIED_BY_BUSINESS -> IssueCode.MOBILE_NEEDS_CONSENT
            else -> null
        }
        return if (problem != null) {
            Checked(null, listOf(QualityIssue(problem, "phone")))
        } else {
            Checked(AuthorizedPhone(check.e164, basis, check.kind))
        }
    }

    /** "example.bg" and "www.example.bg" become "https://example.bg"; anything else malformed is dropped. */
    fun checkWebsite(raw: String): Checked<String> {
        val text = raw.trim()
        if (text.isEmpty()) return Checked("")
        val lower = text.lowercase()
        val withScheme = when {
            lower.startsWith("https://") || lower.startsWith("http://") -> text
            lower.contains("://") -> return Checked("", listOf(QualityIssue(IssueCode.INVALID_WEBSITE, "website", text)))
            else -> "https://$text"
        }
        val host = runCatching { URI(withScheme).host }.getOrNull()
        if (host == null || text.any(Char::isWhitespace) || !hostPattern.matches(host)) {
            return Checked("", listOf(QualityIssue(IssueCode.INVALID_WEBSITE, "website", text)))
        }
        return Checked(withScheme)
    }

    /** Syntax and licence checks. Reachability needs network access and runs in the import tool. */
    fun checkImages(images: List<AuthorizedImage>): Checked<List<AuthorizedImage>> {
        val issues = mutableListOf<QualityIssue>()
        val kept = images.filter { image ->
            val host = runCatching { URI(image.url.trim()).takeIf { it.scheme == "https" }?.host }.getOrNull()
            when {
                host == null || !hostPattern.matches(host) -> {
                    issues += QualityIssue(IssueCode.INVALID_IMAGE, "images", image.url)
                    false
                }
                image.licence.isBlank() || image.credit.isBlank() -> {
                    issues += QualityIssue(IssueCode.IMAGE_WITHOUT_LICENCE, "images", image.url)
                    false
                }
                else -> true
            }
        }
        return Checked(kept, issues)
    }

    /** A description written from facts only; it makes no claim the source did not make. */
    fun neutralDescription(name: String, category: ServiceCategory, subcategories: List<String>, city: String): String {
        val base = "$name предлага услуги от категория „${category.displayName}“ ${BulgarianLocations.inPlace(city)}."
        return if (subcategories.isEmpty()) base else "$base Посочени услуги: ${subcategories.take(5).joinToString(", ")}."
    }

    /** Periodic review of a stored entry. */
    fun review(entry: DirectoryEntry, today: Long): List<QualityIssue> {
        val issues = mutableListOf<QualityIssue>()
        val checkedOn = entry.lastVerifiedOnDay ?: entry.importedOnDay
        if (today - checkedOn > STALE_AFTER_DAYS) issues += QualityIssue(IssueCode.OUTDATED, "lastVerified")
        if (SourceRegistry.byId(entry.sourceId)?.attribution.isNullOrBlank()) {
            issues += QualityIssue(IssueCode.MISSING_ATTRIBUTION, "source")
        }
        if (entry.licenceRef.isBlank()) issues += QualityIssue(IssueCode.MISSING_LICENCE, "licence")
        entry.phone?.let { phone ->
            if (phone.basis == ContactBasis.NONE) issues += QualityIssue(IssueCode.PHONE_WITHOUT_BASIS, "phone")
            if (BulgarianPhone.check(phone.e164) !is PhoneCheck.Valid) issues += QualityIssue(IssueCode.INVALID_PHONE, "phone")
        }
        issues += checkName(entry.name).issues
        issues += checkImages(entry.images).issues
        return issues
    }
}
