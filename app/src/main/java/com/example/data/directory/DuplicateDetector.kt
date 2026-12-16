package com.example.data.directory

import com.example.data.location.BulgarianLocations
import java.net.URI

enum class MatchStrength {
    /** A shared strong identifier: registration number, phone, website or source record. */
    SAME_IDENTIFIER,

    /** Only a similar name in the same city. Never merged; a person decides. */
    POSSIBLE
}

data class DuplicateMatch(val otherId: String, val strength: MatchStrength, val reasons: List<String>)

/**
 * Finds directory entries that may describe the same business. It never merges anything:
 * matches go to a review queue. Two different registration numbers always mean two different
 * businesses, and a similar name alone is at most a "possible" match within one city.
 */
object DuplicateDetector {

    private val legalForms = setOf(
        "еоод", "оод", "еад", "ад", "ет", "кд", "кда", "сд", "ск", "кооперация",
        "eood", "ood", "ead", "ad", "et", "ltd", "llc"
    )

    /** Sites where the host names the platform, not the business. */
    private val sharedHosts = setOf(
        "facebook.com", "m.facebook.com", "instagram.com", "linkedin.com", "tiktok.com", "youtube.com",
        "google.com", "sites.google.com", "business.site", "olx.bg", "alo.bg", "bazar.bg", "goldenpages.bg"
    )

    private val nameNoise = Regex("[\"'„“”«».,()!?&+/\\\\-]")
    private val spaces = Regex("\\s+")

    fun normalizeName(name: String): String =
        name.lowercase().replace(nameNoise, " ").split(spaces)
            .filter { it.isNotEmpty() && it !in legalForms }
            .joinToString(" ")

    /** Host of a website without "www.", plus the first path part on shared platforms. */
    fun websiteKey(url: String): String? {
        val text = url.trim().lowercase()
        if (text.isEmpty()) return null
        val withScheme = if (text.startsWith("http://") || text.startsWith("https://")) text else "https://$text"
        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val host = uri.host?.removePrefix("www.")?.takeIf { it.contains('.') } ?: return null
        if (host in sharedHosts) {
            val first = uri.path.orEmpty().trim('/').substringBefore('/')
            return if (first.isEmpty()) null else "$host/$first"
        }
        return host
    }

    /** Share of name words in common (Jaccard), after dropping legal forms and punctuation. */
    fun nameSimilarity(a: String, b: String): Double {
        val wordsA = normalizeName(a).split(' ').filter { it.isNotEmpty() }.toSet()
        val wordsB = normalizeName(b).split(' ').filter { it.isNotEmpty() }.toSet()
        if (wordsA.isEmpty() || wordsB.isEmpty()) return 0.0
        return wordsA.intersect(wordsB).size.toDouble() / wordsA.union(wordsB).size
    }

    private fun cityKey(label: String): String {
        val place = BulgarianLocations.resolve(label)
        return place.city.ifBlank { place.label }.lowercase()
    }

    fun compare(a: DirectoryEntry, b: DirectoryEntry): DuplicateMatch? {
        val regA = a.registrationId.trim()
        val regB = b.registrationId.trim()
        if (regA.isNotEmpty() && regB.isNotEmpty() && regA != regB) return null

        val reasons = mutableListOf<String>()
        if (regA.isNotEmpty() && regA == regB) reasons += "същият ЕИК"
        if (a.sourceRecordId.isNotBlank() && a.sourceId == b.sourceId && a.sourceRecordId == b.sourceRecordId) {
            reasons += "същият запис в източника"
        }
        val phoneA = a.phone?.e164
        if (phoneA != null && phoneA == b.phone?.e164) reasons += "същият телефон"
        val webA = websiteKey(a.website)
        if (webA != null && webA == websiteKey(b.website)) reasons += "същият сайт"
        if (reasons.isNotEmpty()) return DuplicateMatch(b.id, MatchStrength.SAME_IDENTIFIER, reasons)

        if (cityKey(a.city) != cityKey(b.city)) return null
        val nameA = normalizeName(a.name)
        val nameB = normalizeName(b.name)
        if (nameA.isEmpty() || nameB.isEmpty()) return null
        val similar = nameA == nameB ||
            nameSimilarity(a.name, b.name) >= 0.6 ||
            (minOf(nameA.length, nameB.length) >= 5 && (nameA.contains(nameB) || nameB.contains(nameA)))
        return if (similar) DuplicateMatch(b.id, MatchStrength.POSSIBLE, listOf("сходно име в същия град")) else null
    }

    /** All matches of [entry] among [others], strongest first. */
    fun findMatches(entry: DirectoryEntry, others: List<DirectoryEntry>): List<DuplicateMatch> =
        others.asSequence()
            .filter { it.id != entry.id }
            .mapNotNull { compare(entry, it) }
            .sortedBy { it.strength.ordinal }
            .toList()
}
