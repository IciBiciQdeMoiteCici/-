package com.example.ui.components

import com.example.data.remote.ListingType
import com.example.data.remote.ServiceListing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiFormatTest {

    private val nbsp = ' '

    @Test
    fun `euro amounts group thousands with no-break spaces`() {
        assertEquals("50$nbsp€", formatEuro(50))
        assertEquals("1${nbsp}250$nbsp€", formatEuro(1250))
        assertEquals("100${nbsp}000$nbsp€", formatEuro(100000))
    }

    @Test
    fun `a single price stored three times is not a package comparison`() {
        val single = ServiceListing(
            basicPriceBgn = 80, basicDays = 2, basicDesc = "Цена и срок за изпълнение",
            standardPriceBgn = 80, standardDays = 2, standardDesc = "Цена и срок за изпълнение",
            premiumPriceBgn = 80, premiumDays = 2, premiumDesc = "Цена и срок за изпълнение"
        )
        assertFalse(single.hasDistinctPackages())
    }

    @Test
    fun `different tiers are packages for offers only`() {
        val tiers = ServiceListing(basicPriceBgn = 80, standardPriceBgn = 140, premiumPriceBgn = 220)
        assertTrue(tiers.hasDistinctPackages())
        assertFalse(tiers.copy(listingType = ListingType.REQUEST.name).hasDistinctPackages())
    }

    @Test
    fun `a missing tier price never counts as packages`() {
        assertFalse(ServiceListing(basicPriceBgn = 80, standardPriceBgn = 0, premiumPriceBgn = 220).hasDistinctPackages())
    }

    @Test
    fun `listings expose their three tiers in order`() {
        val listing = ServiceListing(basicPriceBgn = 80, standardPriceBgn = 140, premiumPriceBgn = 220)
        assertEquals(listOf("Базов", "Стандартен", "Премиум"), listing.packages().map { it.tierName })
        assertEquals(listOf(80, 140, 220), listing.packages().map { it.priceEur })
    }

    @Test
    fun `thread preview cleans confirmed order messages without emoji or duplicated prefix`() {
        assertEquals(
            "Потвърдихте изпълнението на услугата",
            formatThreadPreview("✅ Иван потвърди изпълнението на услугата", lastIsMine = true, peerName = "Георги")
        )
        assertEquals(
            "Георги потвърди изпълнението на услугата",
            formatThreadPreview("✅ Георги потвърди\nизпълнението на услугата", lastIsMine = false, peerName = "Георги")
        )
        assertEquals(
            "Отбелязахте услугата като изпълнена",
            formatThreadPreview("✅ Иван отбеляза: Свърших услугата", lastIsMine = true, peerName = "Георги")
        )
        assertEquals(
            "Георги отбеляза услугата като изпълнена",
            formatThreadPreview("✅ Георги отбеляза: Свърших услугата", lastIsMine = false, peerName = "Георги")
        )
        assertEquals(
            "Вие: Здравейте, кога сте свободни?",
            formatThreadPreview("Здравейте,\nкога сте свободни?", lastIsMine = true, peerName = "Георги")
        )
    }
}
