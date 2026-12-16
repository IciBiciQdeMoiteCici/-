package com.example.ui

import com.example.data.remote.ProfessionShortcuts
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Explore filters and orders. All listings and ratings here are invented for the test. */
class ServiceSearchTest {

    private fun listing(
        id: String,
        places: List<String>,
        addedAt: Long? = 1_000L,
        category: ServiceCategory = ServiceCategory.CONSTRUCTION,
        subcategories: List<String> = emptyList()
    ) = ServiceListing(
        id = id,
        ownerId = "owner_$id",
        title = "Обява $id",
        ownerCity = places.firstOrNull().orEmpty(),
        ownerCities = places,
        category = category.name,
        subcategories = subcategories,
        createdAt = addedAt?.let { Timestamp(it, 0) }
    )

    private val sofia = listing("a", listOf("София"), addedAt = 100)
    private val varnaDistrict = listing("b", listOf("Варна — Приморски"), addedAt = 200)
    private val varna = listing("c", listOf("Варна"), addedAt = null)
    private val devnya = listing("d", listOf("Девня"), addedAt = 50)
    private val nationwide = listing("e", listOf(ServiceCatalog.NATIONWIDE), addedAt = 300)
    private val all = listOf(sofia, varnaDistrict, varna, devnya, nationwide)

    private val ratings = mapOf(
        "owner_a" to UserRatingSummary(averageRating = 5.0, reviewCount = 30),
        "owner_b" to UserRatingSummary(averageRating = 4.0, reviewCount = 2),
        "owner_d" to UserRatingSummary(averageRating = 4.8, reviewCount = 10),
        "owner_e" to UserRatingSummary(averageRating = 4.5, reviewCount = 5)
    )

    private fun ids(list: List<ServiceListing>) = list.map { it.id }

    @Test
    fun `the default order is recommended`() {
        assertEquals(SortOption.RECOMMENDED, SortOption.DEFAULT)
        assertEquals(SortOption.RECOMMENDED, SearchCriteria().sort)
    }

    @Test
    fun `a Varna filter keeps Varna, its districts and nationwide listings`() {
        val result = ServiceSearch.filterAndSort(all, SearchCriteria(city = "Варна", sort = SortOption.NEWEST), ratings)
        assertEquals(setOf("b", "c", "e"), ids(result).toSet())
    }

    @Test
    fun `a district filter keeps whole-city listings but not other districts`() {
        val other = listing("f", listOf("Варна — Аспарухово"))
        val result = ServiceSearch.filterAndSort(all + other, SearchCriteria(city = "Варна — Приморски"), ratings)
        assertEquals(setOf("b", "c", "e"), ids(result).toSet())
    }

    @Test
    fun `remote mode shows remote work from anywhere and in-person mode hides remote-only work`() {
        val remote = listing("g", listOf(ServiceCatalog.REMOTE))
        val both = listing("h", listOf("Варна", ServiceCatalog.REMOTE))
        val data = all + remote + both
        val remoteOnly = ServiceSearch.filterAndSort(data, SearchCriteria(city = "Варна", mode = ServiceModeFilter.REMOTE), ratings)
        assertEquals(setOf("g", "h"), ids(remoteOnly).toSet())
        val inPerson = ServiceSearch.filterAndSort(data, SearchCriteria(mode = ServiceModeFilter.IN_PERSON), ratings)
        assertTrue("g" !in ids(inPerson))
        assertTrue("h" in ids(inPerson))
    }

    @Test
    fun `a profession shortcut filters by its existing subcategories`() {
        val electrician = ProfessionShortcuts.all.first { it.id == "electrician" }
        val sockets = listing("p", listOf("Варна"), category = ServiceCategory.PLUMBING_ELECTRIC, subcategories = listOf("Монтаж на ключове и контакти"))
        val plumbing = listing("q", listOf("Варна"), category = ServiceCategory.PLUMBING_ELECTRIC, subcategories = listOf("Авариен водопроводчик"))
        val result = ServiceSearch.filterAndSort(
            listOf(sockets, plumbing),
            SearchCriteria(category = electrician.category, subcategories = electrician.subcategories),
            emptyMap()
        )
        assertEquals(listOf("p"), ids(result))
    }

    @Test
    fun `recommended puts the person's own city first, then the province and the country, then the rest`() {
        val result = ServiceSearch.sort(all, SearchCriteria(sort = SortOption.RECOMMENDED, homeCity = "Варна"), ratings)
        assertEquals(listOf("b", "c", "d", "e", "a"), ids(result))
    }

    @Test
    fun `recommended without a place ranks by reviews and never invents a location`() {
        val result = ServiceSearch.sort(all, SearchCriteria(sort = SortOption.RECOMMENDED), ratings)
        assertEquals("c", ids(result).last())
        assertEquals("a", ids(result).first())
    }

    @Test
    fun `nearest orders by distance to the chosen place`() {
        val result = ServiceSearch.sort(all, SearchCriteria(sort = SortOption.NEAREST, homeCity = "Варна"), ratings)
        assertEquals(listOf("c", "b", "d", "e", "a"), ids(result))
    }

    @Test
    fun `top rated, most reviewed and newest use only real data`() {
        assertEquals(listOf("a", "d", "e", "b", "c"), ids(ServiceSearch.sort(all, SearchCriteria(sort = SortOption.TOP_RATED), ratings)))
        assertEquals(listOf("a", "d", "e", "b", "c"), ids(ServiceSearch.sort(all, SearchCriteria(sort = SortOption.MOST_REVIEWED), ratings)))
        assertEquals(listOf("c", "e", "b", "a", "d"), ids(ServiceSearch.sort(all, SearchCriteria(sort = SortOption.NEWEST), ratings)))
    }

    @Test
    fun `the order note explains the order in plain words`() {
        val note = ServiceSearch.explain(SearchCriteria(sort = SortOption.RECOMMENDED, homeCity = "Варна"))
        assertTrue(note!!.contains("Варна"))
        assertTrue(ServiceSearch.explain(SearchCriteria(sort = SortOption.NEAREST))!!.contains("Изберете"))
        assertNull(ServiceSearch.explain(SearchCriteria(sort = SortOption.TOP_RATED)))
    }

    @Test
    fun `an area is never used as the anchor place`() {
        assertNull(ServiceSearch.anchorOf(SearchCriteria(city = ServiceCatalog.ALL_LOCATIONS, homeCity = ServiceCatalog.NATIONWIDE)))
        assertEquals("Варна", ServiceSearch.anchorOf(SearchCriteria(homeCity = "Варна")))
        assertEquals("Русе", ServiceSearch.anchorOf(SearchCriteria(city = "Русе", homeCity = "Варна")))
    }
}
