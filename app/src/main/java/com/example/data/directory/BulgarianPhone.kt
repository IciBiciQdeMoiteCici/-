package com.example.data.directory

/** The kind of a Bulgarian number, read from its national destination code. */
enum class PhoneKind(val label: String) {
    MOBILE("Мобилен"),
    GEOGRAPHIC("Стационарен"),
    FREEPHONE("Безплатен (0800)"),
    NATIONAL_RATE("Национален (0700)"),
    PREMIUM("С добавена стойност (090)")
}

sealed interface PhoneCheck {
    /**
     * A well-formed Bulgarian number. [placeholderLike] marks numbers such as 0888 000 000 that
     * are probably filler text and must be looked at by a person before they are shown.
     */
    data class Valid(
        val e164: String,
        val kind: PhoneKind,
        val display: String,
        val placeholderLike: Boolean
    ) : PhoneCheck

    data class Invalid(val reason: String) : PhoneCheck
}

/**
 * Normalises and checks Bulgarian phone numbers (country code 359), following the national
 * numbering plan as summarised by the ITU and public references: national significant numbers
 * have 8 digits and mobile numbers 9 (prefixes 87, 88, 89, 98 and 430, 437–439); 700 and 800
 * are non-geographic and 90 is premium rate. A number that does not fit is rejected, never
 * repaired or guessed. The regulator's plan (CRC) is the authority if ranges change.
 */
object BulgarianPhone {

    private val mobilePrefixes = listOf("87", "88", "89", "98", "430", "437", "438", "439")
    private val allowedText = Regex("""^\+?[\d\s().\-/]+$""")

    /** The digits after +359, or null when [raw] cannot be one Bulgarian number. */
    fun nationalNumber(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty() || !allowedText.matches(text)) return null
        val digits = text.filter(Char::isDigit)
        val international = when {
            text.startsWith("+") -> if (digits.startsWith("359")) digits.substring(3) else return null
            digits.startsWith("00") -> if (digits.startsWith("00359")) digits.substring(5) else return null
            digits.startsWith("359") && digits.length in 11..12 -> digits.substring(3)
            else -> null
        }
        // "+359 (0)2 …" repeats the domestic 0 after the country code; drop it once.
        if (international != null) return international.removePrefix("0")
        return if (digits.startsWith("0")) digits.substring(1) else digits
    }

    fun kindOf(nsn: String): PhoneKind? {
        if (nsn.isEmpty() || !nsn.all(Char::isDigit)) return null
        val mobile = mobilePrefixes.any { nsn.startsWith(it) }
        return when {
            nsn.length == 9 && mobile -> PhoneKind.MOBILE
            nsn.length != 8 || mobile -> null
            nsn.startsWith("800") -> PhoneKind.FREEPHONE
            nsn.startsWith("700") -> PhoneKind.NATIONAL_RATE
            nsn.startsWith("90") -> PhoneKind.PREMIUM
            nsn.startsWith("99") -> null
            nsn[0] in '2'..'9' -> PhoneKind.GEOGRAPHIC
            else -> null
        }
    }

    fun check(raw: String): PhoneCheck {
        val nsn = nationalNumber(raw) ?: return PhoneCheck.Invalid("Не е един български телефонен номер")
        val kind = kindOf(nsn) ?: return PhoneCheck.Invalid("Не отговаря на българския номерационен план")
        return PhoneCheck.Valid(
            e164 = "+359$nsn",
            kind = kind,
            display = display(nsn, kind),
            placeholderLike = looksLikePlaceholder(nsn)
        )
    }

    /** Domestic display form. Grouping is only for reading; dialling uses the +359 form. */
    fun display(nsn: String, kind: PhoneKind): String = when {
        kind == PhoneKind.MOBILE -> "0${nsn.substring(0, 3)} ${nsn.substring(3, 6)} ${nsn.substring(6)}"
        nsn.startsWith("2") -> "02 ${nsn.substring(1, 4)} ${nsn.substring(4)}"
        kind == PhoneKind.FREEPHONE || kind == PhoneKind.NATIONAL_RATE ->
            "0${nsn.substring(0, 3)} ${nsn.substring(3, 5)} ${nsn.substring(5)}"
        else -> "0${nsn.substring(0, 2)} ${nsn.substring(2, 5)} ${nsn.substring(5)}"
    }

    fun displayOf(e164: String): String {
        val nsn = e164.removePrefix("+359")
        val kind = kindOf(nsn) ?: return e164
        return display(nsn, kind)
    }

    private fun looksLikePlaceholder(nsn: String): Boolean {
        val tail = nsn.takeLast(6)
        if (tail.all { it == tail[0] }) return true
        return tail == "123456" || nsn.takeLast(7) == "1234567" || nsn.takeLast(7) == "7654321"
    }
}
