package com.example.data.directory

import com.example.data.remote.ServiceCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Searching through [FakeDirectory]. All businesses are invented. */
class DirectoryFinderTest {

    private fun entry(
        id: String,
        city: String = "Пловдив",
        profession: String = "mechanic",
        name: String = "Фирма $id",
        district: String = "",
        area: ServiceArea = ServiceArea.LOCAL,
        status: PublicationStatus = PublicationStatus.APPROVED_TO_PUBLISH
    ) = DirectoryEntry(
        id = id, name = name, category = DirectoryProfessions.byId(profession)!!.category.name, professions = listOf(profession),
        city = city, district = district, province = DirectoryQuality.provinceOf(city), serviceArea = area,
        sourceId = SourceRegistry.OVERTURE_PLACES, licenceRef = "CDLA-Permissive-2.0", importedOnDay = 20_000, publication = status
    )

    private fun ids(entries: List<DirectoryEntry>) = entries.map { it.id }

    @Test
    fun `few results in a town bring in the rest of the province, never another one`() = runTest {
        val finder = DirectoryFinder(FakeDirectory(listOf(entry("1"), entry("2", city = "Асеновград"), entry("3", city = "Варна"))))
        val found = finder.find(DirectoryFilter(profession = "mechanic", place = "Пловдив"))
        assertEquals(listOf("1"), ids(found.entries))
        assertEquals(listOf("2"), ids(found.elsewhere))
    }

    @Test
    fun `enough results in the town need no second search`() = runTest {
        val directory = FakeDirectory((1..8).map { entry("$it") } + entry("x", city = "Асеновград"))
        val found = DirectoryFinder(directory).find(DirectoryFilter(profession = "mechanic", place = "Пловдив"))
        assertEquals(8, found.entries.size)
        assertTrue(found.elsewhere.isEmpty())
        assertTrue(directory.asked.none { keys -> keys.any { it.contains("@o:") } })
    }

    @Test
    fun `a long list comes page by page without repeats`() = runTest {
        val finder = DirectoryFinder(FakeDirectory((10..54).map { entry("$it") }))
        val filter = DirectoryFilter(profession = "mechanic")
        var found = finder.find(filter)
        assertEquals(20, found.entries.size)
        found = finder.findMore(filter, found)
        found = finder.findMore(filter, found)
        assertEquals(45, found.entries.size)
        assertEquals(45, ids(found.entries).toSet().size)
        assertEquals(null, found.next)
        assertEquals(found, finder.findMore(filter, found))
    }

    @Test
    fun `a whole settlement is read in bounded pages and says when something was left out`() = runTest {
        val directory = FakeDirectory((100..259).map { entry("$it") } + entry("x", city = "Варна"))
        val finder = DirectoryFinder(directory)
        val all = finder.findAll(DirectoryFilter(place = "Пловдив"))
        assertEquals(DirectoryFinder.ALL_LIMIT, all.entries.size)
        assertTrue("the rest is not hidden silently", all.next != null)
        assertTrue(all.entries.all { it.city == "Пловдив" })
        assertEquals(all.entries.size, ids(all.entries).toSet().size)

        val reads = directory.asked.size
        finder.findAll(DirectoryFilter(place = "Пловдив"))
        assertEquals("remembered", reads, directory.asked.size)
        assertEquals(null, finder.findAll(DirectoryFilter(place = "Варна")).next)
    }

    @Test
    fun `a typed name comes first, then the service with the same word`() = runTest {
        val finder = DirectoryFinder(
            FakeDirectory(listOf(entry("a", name = "Алфа сервиз", profession = "air_conditioning"), entry("b", name = "Климатик Пример", profession = "air_conditioning")))
        )
        assertEquals(listOf("b", "a"), ids(finder.find(DirectoryFilter(text = "климатик")).entries))
        assertEquals(listOf("a"), ids(finder.find(DirectoryFilter(text = "алфа")).entries))
        assertTrue(finder.find(DirectoryFilter(text = "алфа", category = ServiceCategory.DESIGN)).entries.isEmpty())
    }

    @Test
    fun `the chosen district comes first`() = runTest {
        val finder = DirectoryFinder(
            FakeDirectory(listOf(entry("1", city = "София", name = "Аа"), entry("2", city = "София", name = "Бб", district = "София — Младост")))
        )
        assertEquals(listOf("2", "1"), ids(finder.find(DirectoryFilter(profession = "mechanic", place = "София — Младост")).entries))
    }

    @Test
    fun `businesses that work remotely have their own filter`() = runTest {
        val finder = DirectoryFinder(
            FakeDirectory(listOf(entry("1"), entry("2", profession = "programmer", area = ServiceArea.REMOTE), entry("3", profession = "translator", area = ServiceArea.NATIONWIDE)))
        )
        assertEquals(listOf("2", "3"), ids(finder.find(DirectoryFilter(remoteOnly = true)).entries))
        assertEquals(listOf("3"), ids(finder.find(DirectoryFilter(remoteOnly = true, profession = "translator")).entries))
        assertEquals(listOf("2"), ids(finder.find(DirectoryFilter(remoteOnly = true, text = "програмист")).entries))
    }

    @Test
    fun `records that are not approved are never found`() = runTest {
        val hidden = listOf(PublicationStatus.PENDING_REVIEW, PublicationStatus.RESTRICTED, PublicationStatus.REJECTED)
            .mapIndexed { i, status -> entry("$i", status = status) }
        val found = DirectoryFinder(FakeDirectory(hidden)).find(DirectoryFilter())
        assertTrue(found.entries.isEmpty() && found.elsewhere.isEmpty())
    }

    @Test
    fun `the same search is answered from memory for five minutes`() = runTest {
        var time = 0L
        val directory = FakeDirectory(listOf(entry("1")))
        val finder = DirectoryFinder(directory) { time }
        val filter = DirectoryFilter(profession = "mechanic")
        finder.find(filter)
        val reads = directory.asked.size
        time = 4 * 60_000L
        finder.find(filter)
        assertEquals(reads, directory.asked.size)
        time = 6 * 60_000L
        finder.find(filter)
        assertEquals(reads * 2, directory.asked.size)
        finder.forget()
        finder.find(filter)
        assertEquals(reads * 3, directory.asked.size)
    }
}
