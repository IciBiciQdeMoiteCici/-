package com.example.data.safety

/**
 * The public web pages of УслугиБГ, in one place.
 *
 * Empty until the pages are online: then the app shows no link to them and asks nobody to accept terms
 * that cannot be read yet. Do not release the app in Google Play before all three are filled in.
 */
data class LegalLinks(
    val privacy: String = "",
    val terms: String = "",
    val accountDeletion: String = "",
    /**
     * The version of the terms that people accept. Change it together with the text, and everybody is
     * asked once more. Small letters, digits and hyphens only.
     */
    val termsVersion: String = "2026-12"
) {
    val hasTerms: Boolean get() = terms.isNotBlank()
    val isEmpty: Boolean get() = privacy.isBlank() && terms.isBlank()

    companion object {
        val CURRENT = LegalLinks()
    }
}
