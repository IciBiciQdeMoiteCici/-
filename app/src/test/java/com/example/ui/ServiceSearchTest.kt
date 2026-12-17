package com.example.ui

import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.PublicationStatus
import com.example.data.directory.ReusePermission
import com.example.data.directory.ReviewSummary
import com.example.data.directory.ServiceArea
import com.example.data.directory.SourceRegistry
import com.example.data.directory.VerificationLevel
import com.example.data.remote.ListingType
import com.example.data.remote.ProfessionShortcuts
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    private fun business(
        id: String,
        city: String = "Варна",
        category: ServiceCategory = ServiceCategory.PLUMBING_ELECTRIC,
        professions: List<String> = listOf("electrician"),
        serviceArea: ServiceArea = ServiceArea.LOCAL,
        rating: Double = 0.0
    ) = BusinessItem(
        entry = DirectoryEntry(
            id = id,
            name = "Фирма $id",
            category = category.name,
            professions = professions,
            city = city,
            serviceArea = serviceArea,
            sourceId = SourceRegistry.OVERTURE_PLACES,
            licenceRef = "CDLA-Permissive-2.0",
            reuse = ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION,
            importedOnDay = 20_800L,
            publication = PublicationStatus.APPROVED_TO_PUBLISH,
            verification = VerificationLevel.SOURCE_CHECKED,
            rating = rating
        ),
        reviews = ReviewSummary(),
        badges = emptyList()
    )

    @Test
    fun `mergeAndSort combines listings and businesses and puts highest rating first`() {
        val topListing = listing("top", listOf("София"), addedAt = 10).copy(rating = 9.8)
        val topBiz = business("b1", city = "София", rating = 10.0)
        val regularBiz = business("b2", city = "София", rating = 0.0)
        val devnyaBiz = business("b3", city = "Девня", rating = 20.0)

        val merged = ServiceSearch.mergeAndSort(
            listings = listOf(sofia, topListing),
            businesses = listOf(regularBiz, topBiz, devnyaBiz),
            criteria = SearchCriteria(city = "София", sort = SortOption.RECOMMENDED),
            ratings = ratings
        )
        assertEquals(listOf("business_b1", "listing_top", "listing_a", "business_b2"), merged.map { it.key })
    }

    @Test
    fun `business filtering respects type, price, category, mode, city and minRating`() {
        val localBiz = business("loc", city = "Варна", professions = listOf("electrician"), rating = 4.6)
        val remoteBiz = business("rem", city = "Пловдив", serviceArea = ServiceArea.REMOTE, rating = 3.2)

        assertFalse(ServiceSearch.matchesBusiness(localBiz, SearchCriteria(listingTypeFilter = ListingTypeFilter.REQUEST)))
        assertFalse(ServiceSearch.matchesBusiness(localBiz, SearchCriteria(priceFilter = PriceRangeFilter.UNDER_100)))
        assertFalse(ServiceSearch.matchesBusiness(localBiz, SearchCriteria(pricingTypeFilter = PricingTypeFilter.HOURLY)))
        assertTrue(ServiceSearch.matchesBusiness(remoteBiz, SearchCriteria(city = "Варна", mode = ServiceModeFilter.REMOTE)))
        assertFalse(ServiceSearch.matchesBusiness(remoteBiz, SearchCriteria(mode = ServiceModeFilter.IN_PERSON)))
        assertTrue(ServiceSearch.matchesBusiness(localBiz, SearchCriteria(category = ServiceCategory.PLUMBING_ELECTRIC), minRating = 4.5f))
        assertFalse(ServiceSearch.matchesBusiness(remoteBiz, SearchCriteria(), minRating = 4.5f))
        assertTrue(
            ServiceSearch.matchesBusiness(
                localBiz,
                SearchCriteria(
                    category = ServiceCategory.PLUMBING_ELECTRIC,
                    subcategories = ProfessionShortcuts.all.first { it.id == "electrician" }.subcategories
                )
            )
        )
    }

    @Test
    fun `company listing filter and search match company fields`() {
        val companyListing = listing("comp", listOf("София")).copy(
            listingType = ListingType.COMPANY.name,
            companyName = "Аква Терм ООД",
            companyAddress = "бул. България 102, София",
            companyWebsite = "https://aquaterm.bg",
            workingHours = "09:00 - 18:00"
        )
        val offerListing = listing("off", listOf("София")).copy(listingType = ListingType.OFFER.name)
        val requestListing = listing("req", listOf("София")).copy(listingType = ListingType.REQUEST.name)
        val allTypes = listOf(companyListing, offerListing, requestListing)

        assertEquals(
            listOf("comp"),
            ids(ServiceSearch.filterAndSort(allTypes, SearchCriteria(listingTypeFilter = ListingTypeFilter.COMPANY), emptyMap()))
        )
        assertEquals(
            listOf("comp"),
            ids(ServiceSearch.filterAndSort(allTypes, SearchCriteria(query = "аква терм"), emptyMap()))
        )
        assertEquals(
            listOf("comp"),
            ids(ServiceSearch.filterAndSort(allTypes, SearchCriteria(query = "българия 102"), emptyMap()))
        )
        assertEquals(
            listOf("comp"),
            ids(ServiceSearch.filterAndSort(allTypes, SearchCriteria(query = "aquaterm.bg"), emptyMap()))
        )
    }
}
