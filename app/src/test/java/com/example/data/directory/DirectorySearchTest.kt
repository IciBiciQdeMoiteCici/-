package com.example.data.directory

import com.example.data.remote.ProfessionShortcuts
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Searching by service, place and name, and the keys that answer those searches. All businesses are invented. */
class DirectorySearchTest {

    private fun entry(
        name: String = "Автосервиз „Примеров“ ЕООД",
        professions: List<String> = listOf("mechanic"),
        city: String = "Пловдив",
        verified: Boolean = false
    ) = DirectoryEntry(
        id = "e1",
        name = name,
        category = DirectoryProfessions.byId(professions.first())!!.category.name,
        professions = professions,
        city = city,
        province = DirectoryQuality.provinceOf(city),
        sourceId = SourceRegistry.OVERTURE_PLACES,
        licenceRef = "CDLA-Permissive-2.0",
        importedOnDay = 20_000,
        publication = PublicationStatus.APPROVED_TO_PUBLISH,
        verification = if (verified) VerificationLevel.OWNER_VERIFIED else VerificationLevel.SOURCE_CHECKED,
        claim = if (verified) ClaimStatus.CLAIMED else ClaimStatus.UNCLAIMED,
        ownerUserId = if (verified) "user-1" else "",
        ownerVerifiedOnDay = if (verified) 20_001 else null
    )

    private fun finds(entry: DirectoryEntry, filter: DirectoryFilter): Boolean {
        val keys = DirectorySearch.keysOf(entry)
        val plan = DirectorySearch.plan(filter)
        return plan.mainKeys.any { it in keys } ||
            (plan.nameKey in keys && DirectorySearch.nameMatches(entry, plan.nameWords))
    }

    @Test
    fun `the catalogue has 52 professions in the app's own categories`() {
        assertEquals(52, DirectoryProfessions.all.size)
        assertEquals(52, DirectoryProfessions.all.map { it.id }.toSet().size)
        assertEquals(52, DirectoryProfessions.all.map { it.label }.toSet().size)
        assertTrue(DirectoryProfessions.all.all { Regex("[a-z_]{3,30}").matches(it.id) })
        ProfessionShortcuts.all.forEach { shortcut ->
            val profession = DirectoryProfessions.forShortcut(shortcut)
            assertNotNull(shortcut.id, profession)
            assertEquals(shortcut.category, profession!!.category)
        }
    }

    @Test
    fun `a business is found by profession, category, city and province`() {
        val garage = entry()
        assertTrue(finds(garage, DirectoryFilter()))
        assertTrue(finds(garage, DirectoryFilter(profession = "mechanic", place = "Пловдив")))
        assertTrue(finds(garage, DirectoryFilter(category = ServiceCategory.AUTO_MOVING)))
        assertTrue(finds(garage, DirectoryFilter(place = "Пловдив")))
        assertTrue(finds(garage, DirectoryFilter(place = ServiceCatalog.ALL_LOCATIONS)))
        assertFalse(finds(garage, DirectoryFilter(profession = "mechanic", place = "Варна")))
        assertFalse(finds(garage, DirectoryFilter(profession = "plumber")))
        assertFalse(finds(garage, DirectoryFilter(category = ServiceCategory.HOME_CLEANING, place = "Пловдив")))
    }

    @Test
    fun `nearby towns come from the same province only`() {
        val near = DirectorySearch.plan(DirectoryFilter(profession = "mechanic", place = "Пловдив")).nearbyKeys
        assertTrue(near.any { it in DirectorySearch.keysOf(entry(city = "Асеновград")) })
        assertFalse(near.any { it in DirectorySearch.keysOf(entry(city = "Варна")) })
        assertTrue(DirectorySearch.plan(DirectoryFilter(profession = "mechanic")).nearbyKeys.isEmpty())
        assertEquals(2, DirectorySearch.plan(DirectoryFilter(profession = "mechanic", place = "София")).nearbyKeys.size)
    }

    @Test
    fun `a district searches its city and is remembered for the order`() {
        val plan = DirectorySearch.plan(DirectoryFilter(profession = "mechanic", place = "София — Младост"))
        assertEquals("София", plan.city)
        assertEquals("София — Младост", plan.district)
        assertEquals(listOf("p:mechanic@c:София"), plan.mainKeys)
    }

    @Test
    fun `typed words find a profession, its place and names in both alphabets`() {
        assertEquals(listOf("air_conditioning"), DirectorySearch.plan(DirectoryFilter(text = "климатик")).professions.map { it.id })
        assertEquals(listOf("air_conditioning"), DirectorySearch.plan(DirectoryFilter(text = "климатиците")).professions.map { it.id })
        assertEquals(listOf("appliance_repair"), DirectorySearch.plan(DirectoryFilter(text = "ремонт на пералня")).professions.map { it.id })
        val typed = DirectorySearch.plan(DirectoryFilter(text = "водопроводчик стара загора"))
        assertEquals("Стара Загора", typed.city)
        assertEquals(listOf("p:plumber@c:Стара Загора"), typed.mainKeys)

        listOf("примеров", "Приме", "primerov", "АВТОСЕРВИЗ примеров").forEach { assertTrue(it, finds(entry(), DirectoryFilter(text = it))) }
        listOf("примерова", "друг", "примеров варненски").forEach { assertFalse(it, finds(entry(), DirectoryFilter(text = it))) }
    }

    @Test
    fun `a chosen place is never replaced by a typed one and general words are ignored`() {
        assertEquals("Варна", DirectorySearch.plan(DirectoryFilter(text = "климатик пловдив", place = "Варна")).city)
        val general = DirectorySearch.plan(DirectoryFilter(text = "фирми", category = ServiceCategory.DESIGN))
        assertEquals(listOf("k:DESIGN@*"), general.mainKeys)
        assertNull(general.nameKey)
    }

    @Test
    fun `the top three come from one service in one settlement and only from verified owners`() {
        val plan = DirectorySearch.plan(DirectoryFilter(profession = "mechanic", place = "Пловдив"))
        assertEquals(listOf("+p:mechanic@c:Пловдив"), plan.featuredKeys)
        assertTrue(plan.featuredKeys.single() in DirectorySearch.keysOf(entry(verified = true)))
        assertFalse(plan.featuredKeys.single() in DirectorySearch.keysOf(entry()))
        assertTrue(DirectorySearch.plan(DirectoryFilter(profession = "mechanic")).featuredKeys.isEmpty())
        assertTrue(DirectorySearch.plan(DirectoryFilter(place = "Пловдив")).featuredKeys.isEmpty())
    }

    @Test
    fun `a hidden business cannot be found at all`() {
        listOf(PublicationStatus.PENDING_REVIEW, PublicationStatus.RESTRICTED, PublicationStatus.REJECTED).forEach {
            assertTrue(DirectorySearch.keysOf(entry().copy(publication = it)).isEmpty())
        }
    }

    @Test
    fun `long names stay within the limits of the security rules`() {
        val long = entry(name = (1..20).joinToString(" ") { "Дългодумие$it" }.take(120), professions = listOf("mechanic", "tires", "detailing", "transport", "moving"), verified = true)
        val keys = DirectorySearch.keysOf(long)
        assertTrue("${keys.size}", keys.size <= 60)
        assertEquals(keys.size, keys.toSet().size)
        assertEquals("примеров", DirectorySearch.sortName("„Примеров“ ООД"))
    }
}
