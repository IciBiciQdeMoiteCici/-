package com.example.data.directory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The numbers below are format examples only. They are not taken from any business, listing or
 * person, and the tests never dial or publish them.
 */
class BulgarianPhoneTest {

    private fun valid(raw: String): PhoneCheck.Valid {
        val check = BulgarianPhone.check(raw)
        assertTrue("$raw should be valid, got $check", check is PhoneCheck.Valid)
        return check as PhoneCheck.Valid
    }

    private fun assertInvalid(raw: String) {
        assertTrue("$raw should be invalid", BulgarianPhone.check(raw) is PhoneCheck.Invalid)
    }

    @Test
    fun `common written forms normalise to one international number`() {
        listOf("02 987 6012", "+359 2 987 6012", "00359 2 987 6012", "+359 (0)2 987 6012", "(02) 987-60-12").forEach {
            assertEquals("+35929876012", valid(it).e164)
        }
        assertEquals("02 987 6012", valid("+35929876012").display)
    }

    @Test
    fun `number kinds come from the national destination code`() {
        assertEquals(PhoneKind.MOBILE, valid("0888 512 734").kind)
        assertEquals(PhoneKind.MOBILE, valid("0988 512 734").kind)
        assertEquals(PhoneKind.MOBILE, valid("359878512734").kind)
        assertEquals(PhoneKind.GEOGRAPHIC, valid("052 612 734").kind)
        assertEquals(PhoneKind.GEOGRAPHIC, valid("0431 52 734").kind)
        assertEquals(PhoneKind.FREEPHONE, valid("0800 18 345").kind)
        assertEquals(PhoneKind.NATIONAL_RATE, valid("0700 18 345").kind)
        assertEquals(PhoneKind.PREMIUM, valid("090 312 345").kind)
        assertEquals("0888 512 734", valid("+359888512734").display)
        assertEquals("0800 18 345", valid("0800 18 345").display)
    }

    @Test
    fun `anything that is not exactly one Bulgarian number is rejected`() {
        assertInvalid("")
        assertInvalid("12345")
        assertInvalid("+44 20 7946 0000")
        assertInvalid("0888 51 27")
        assertInvalid("0888 512 7345")
        assertInvalid("02 987 6012 вътр. 5")
        assertInvalid("0888 512 734, 02 987 6012")
        assertInvalid("0000 000 000")
        assertInvalid("0999 512 734")
    }

    @Test
    fun `filler numbers are flagged`() {
        assertTrue(valid("0888 000 000").placeholderLike)
        assertTrue(valid("02 123 4567").placeholderLike)
        assertFalse(valid("0888 512 734").placeholderLike)
    }
}
