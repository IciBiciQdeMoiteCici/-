package com.example.data.location

import com.example.data.remote.BULGARIAN_CITIES
import com.example.data.remote.ServiceCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The place catalogue behind onboarding, the profile editor, publishing and the place filter. */
class BulgarianLocationsTest {

    private fun isSofiaDistrict(label: String) = label.startsWith("София" + BulgarianLocations.SEPARATOR)

    @Test
    fun `Varna quick picks start with Varna and never offer Sofia districts`() {
        val picks = BulgarianLocations.quickCities("Варна")
        assertEquals("Варна", picks.first())
        assertTrue(picks.none(::isSofiaDistrict))
        assertTrue("nearby towns of the province come early", picks.take(5).any { it in setOf("Провадия", "Девня", "Аксаково") })
    }

    @Test
    fun `Varna sub-areas are Varna's own districts`() {
        val areas = BulgarianLocations.subAreasOf("Варна")
        assertEquals(5, areas.size)
        assertTrue(areas.all { it.startsWith("Варна" + BulgarianLocations.SEPARATOR) })
        assertTrue("Варна — Приморски" in areas)
    }

    @Test
    fun `picker sections for Varna lead with Varna and its districts`() {
        val sections = BulgarianLocations.browseSections("Варна")
        assertEquals("Варна и районите", sections.first().title)
        assertTrue(sections.first().labels.all { it.startsWith("Варна") })
        assertTrue(sections.take(2).flatMap { it.labels }.none(::isSofiaDistrict))
    }

    @Test
    fun `every picker label is listed once`() {
        assertEquals(BULGARIAN_CITIES.size, BULGARIAN_CITIES.toSet().size)
        val sectionLabels = BulgarianLocations.browseSections("Варна").flatMap { it.labels }
        assertEquals(sectionLabels.size, sectionLabels.toSet().size)
    }

    @Test
    fun `older stored place strings still resolve`() {
        assertEquals(ServiceCatalog.ALL_LOCATIONS, BulgarianLocations.resolve("Всички градове").label)
        assertEquals("София — Банкя", BulgarianLocations.resolve("Банкя").label)
        val druzhba = BulgarianLocations.resolve("София — Дружба")
        assertEquals(PlaceKind.NEIGHBORHOOD, druzhba.kind)
        assertEquals("София", druzhba.city)
        assertEquals("Варна — Приморски", BulgarianLocations.resolve("Варна - Приморски").label)
    }

    @Test
    fun `a city filter covers its districts and a district filter covers whole-city listings`() {
        assertTrue(BulgarianLocations.matchesFilter("София", listOf("София — Лозенец")))
        assertTrue(BulgarianLocations.matchesFilter("София — Лозенец", listOf("София")))
        assertTrue(BulgarianLocations.matchesFilter("Варна", listOf("Варна — Младост")))
        assertFalse(BulgarianLocations.matchesFilter("Варна", listOf("София — Младост")))
        assertFalse(BulgarianLocations.matchesFilter("Варна — Приморски", listOf("Варна — Аспарухово")))
        assertFalse(BulgarianLocations.matchesFilter("Варна", listOf("София")))
    }

    @Test
    fun `nationwide listings and the all-places filter always match`() {
        assertTrue(BulgarianLocations.matchesFilter("Варна", listOf(ServiceCatalog.NATIONWIDE)))
        assertTrue(BulgarianLocations.matchesFilter(ServiceCatalog.ALL_LOCATIONS, listOf("София")))
        assertTrue(BulgarianLocations.matchesFilter("Всички градове", listOf("Русе")))
    }

    @Test
    fun `search understands Latin spelling`() {
        assertEquals("Варна", BulgarianLocations.search("varna").first())
        assertEquals("София", BulgarianLocations.search("sofia").first())
        assertEquals("Пловдив", BulgarianLocations.search("plovdiv").first())
        assertEquals("sofia", BulgarianLocations.transliterate("София"))
    }

    @Test
    fun `typed places are accepted only when they look like a Bulgarian place name`() {
        assertEquals("Галата", BulgarianLocations.customPlaceOrNull("галата"))
        assertEquals("Варна", BulgarianLocations.customPlaceOrNull("Варна"))
        assertNull(BulgarianLocations.customPlaceOrNull("x"))
        assertNull(BulgarianLocations.customPlaceOrNull("Varna123"))
    }

    @Test
    fun `proximity ranks the same city, then the province, then farther places`() {
        assertTrue(BulgarianLocations.proximity("Варна", listOf("Варна — Приморски")) <= 1.0)
        assertEquals(2.0, BulgarianLocations.proximity("Варна", listOf("Девня")), 0.0)
        assertTrue(BulgarianLocations.proximity("Варна", listOf("София")) > 10.0)
        assertEquals(0.0, BulgarianLocations.proximity(null, listOf("София")), 0.0)
    }

    @Test
    fun `preposition follows Bulgarian spelling`() {
        assertEquals("във Варна", BulgarianLocations.inPlace("Варна"))
        assertEquals("в София", BulgarianLocations.inPlace("София"))
    }
}
