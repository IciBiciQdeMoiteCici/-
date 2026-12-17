package com.example.ui

import com.example.data.directory.AuditAction
import com.example.data.directory.AuthorizedPhone
import com.example.data.directory.ClaimStatus
import com.example.data.directory.ContactBasis
import com.example.data.directory.CorrectableField
import com.example.data.directory.DescriptionOrigin
import com.example.data.directory.DirectoryBadge
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryFilter
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.DirectoryQuality
import com.example.data.directory.DirectoryUnavailableException
import com.example.data.directory.FakeDirectory
import com.example.data.directory.PhoneKind
import com.example.data.directory.PublicationStatus
import com.example.data.directory.RequestReason
import com.example.data.directory.RequestStatus
import com.example.data.directory.RequestType
import com.example.data.directory.ReusePermission
import com.example.data.directory.ServiceArea
import com.example.data.directory.SourceRegistry
import com.example.data.directory.VerificationLevel
import com.example.data.directory.VerificationMethod
import com.example.data.remote.ProfileReview
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Date

/** What the directory screens show and do, with [FakeDirectory] instead of the database. */
@OptIn(ExperimentalCoroutinesApi::class)
class DirectoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val today = 20_802L
    private val reviews = MutableStateFlow(emptyList<ProfileReview>())

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun entry(id: String, city: String = "Варна", owner: String = "") = DirectoryEntry(
        id = id, name = "Фирма $id", category = DirectoryProfessions.byId("electrician")!!.category.name, professions = listOf("electrician"),
        city = city, province = DirectoryQuality.provinceOf(city), website = "https://example.com",
        phone = AuthorizedPhone("+35952000000", ContactBasis.LICENSED_PROVIDER, PhoneKind.GEOGRAPHIC),
        sourceId = SourceRegistry.OVERTURE_PLACES, sourceRecordId = id, licenceRef = "CDLA-Permissive-2.0",
        reuse = ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION, importedOnDay = today, lastVerifiedOnDay = today,
        publication = PublicationStatus.APPROVED_TO_PUBLISH, verification = VerificationLevel.SOURCE_CHECKED
    ).let {
        if (owner.isBlank()) it else it.copy(
            claim = ClaimStatus.CLAIMED, ownerUserId = owner, ownerVerifiedOnDay = today - 100, verification = VerificationLevel.OWNER_VERIFIED,
            description = "Изграждаме и ремонтираме електрически инсталации.", descriptionOrigin = DescriptionOrigin.SUPPLIED_BY_BUSINESS
        )
    }

    private fun reviewsFor(owner: String, vararg ratings: Int) = ratings.mapIndexed { i, rating ->
        ProfileReview(
            id = "$owner-$i", targetUserId = owner, authorId = "client-$owner-$i", rating = rating,
            createdAt = Timestamp(Date((today - 5) * 86_400_000L))
        )
    }

    private fun model(directory: FakeDirectory, user: String = "visitor") = DirectoryViewModel(directory, user, reviews) { today }

    /** Keeps a flow running the way a visible screen does. */
    private fun TestScope.watch(flow: Flow<*>) = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }

    private fun <T> data(state: DirectoryState<T>): T = (state as DirectoryState.Ready).data

    private val electricians = DirectoryFilter(profession = "electrician", place = "Варна")

    @Test
    fun `nothing is read before somebody opens the directory`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1")))
        val model = model(directory)
        watch(model.listing)
        advanceUntilIdle()
        assertTrue(directory.asked.isEmpty())
        assertEquals(DirectoryState.Loading, model.listing.value)
    }

    @Test
    fun `without reviews nobody is featured`() = runTest(dispatcher) {
        val model = model(FakeDirectory(listOf(entry("1", owner = "a"), entry("2"))))
        watch(model.listing)
        model.search(electricians)
        advanceUntilIdle()
        val found = data(model.listing.value)
        assertTrue(found.featured.isEmpty())
        assertTrue("there is a ranking, but nobody is in it yet", found.hasRanking)
        assertEquals(listOf(listOf(DirectoryBadge.VERIFIED), emptyList<DirectoryBadge>()), found.items.map { it.badges })
    }

    @Test
    fun `the best three are featured once each, and a new review changes the order without a new read`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf("a", "b", "c", "d").map { entry(it, owner = it) } + entry("public"))
        reviews.value = reviewsFor("a", 5, 5, 5, 5) + reviewsFor("b", 5, 5, 5) + reviewsFor("c", 4, 4, 5) + reviewsFor("d", 4, 4, 4)
        val model = model(directory)
        watch(model.listing)
        model.search(electricians)
        advanceUntilIdle()
        val first = data(model.listing.value)
        assertEquals(listOf("a", "b", "c"), first.featured.map { it.entry.id })
        assertEquals(listOf(1, 2, 3), first.featured.map { it.rank?.place })
        assertEquals("Електротехници", first.featured.first().rank?.group)
        assertTrue(first.items.all { it.rank == null })
        assertEquals(listOf("d", "public"), first.items.map { it.entry.id })

        val reads = directory.asked.size
        reviews.value += (10..16).flatMap { i -> reviewsFor("d", 5).map { it.copy(id = "d$i", authorId = "client-$i") } }
        advanceUntilIdle()
        assertEquals("d", data(model.listing.value).featured.first().entry.id)
        assertEquals(reads, directory.asked.size)
    }

    @Test
    fun `a refused directory, a lost connection and a retry are three different things`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1")))
        val model = model(directory)
        watch(model.listing)
        watch(model.home)
        directory.failure = DirectoryUnavailableException()
        model.search(electricians)
        model.loadHome("Варна", emptySet())
        advanceUntilIdle()
        assertEquals(DirectoryState.Unavailable, model.listing.value)
        assertNull("the home screen stays silent", model.home.value)

        directory.failure = java.io.IOException("offline")
        model.retry()
        advanceUntilIdle()
        assertTrue(model.listing.value is DirectoryState.Failed)

        directory.failure = null
        model.retry()
        advanceUntilIdle()
        assertEquals(1, data(model.listing.value).count)
    }

    @Test
    fun `home shows the person's town, then its province, and says which`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1", city = "Варна"), entry("2", city = "Провадия")))
        val model = model(directory)
        watch(model.home)
        model.loadHome("Варна", emptySet())
        advanceUntilIdle()
        assertTrue(model.home.value!!.inPlace)
        assertEquals("1", model.home.value!!.items.first().entry.id)

        model.loadHome("Девня", emptySet())
        advanceUntilIdle()
        assertFalse(model.home.value!!.inPlace)
        assertEquals(setOf("1", "2"), model.home.value!!.items.map { it.entry.id }.toSet())
    }

    @Test
    fun `the front page shows only the chosen settlement, and follows the choice`() = runTest(dispatcher) {
        val cities = listOf("Варна", "София", "Пловдив")
        val directory = FakeDirectory(cities.flatMap { city -> (1..7).map { entry("$city$it", city = city) } } + entry("near", city = "Провадия"))
        val model = model(directory)
        watch(model.overview)
        cities.forEach { city ->
            model.loadOverview(city)
            advanceUntilIdle()
            val found = data(model.overview.value)
            assertEquals(city, found.place)
            assertEquals(7, found.total)
            assertTrue(found.isComplete)
            assertEquals(mapOf("electrician" to 7), found.byProfession)
            val shown = found.recommended + found.newest + found.topRated
            assertTrue(shown.isNotEmpty() && shown.all { it.entry.city == city })
            assertTrue("seven are enough", found.nearby.isEmpty())
            assertTrue("no reviews, no places", found.topRated.isEmpty() && shown.all { it.rank == null })
        }
        val reads = directory.asked.size
        model.loadOverview("Пловдив")
        advanceUntilIdle()
        assertEquals("opening it again reads nothing", reads, directory.asked.size)
    }

    @Test
    fun `the front page gives places only for real reviews and lists only recent additions as new`() = runTest(dispatcher) {
        val old = entry("old").copy(importedOnDay = today - 200, addedOnDay = today - 200)
        val fresh = entry("fresh").copy(importedOnDay = today - 200, addedOnDay = today - 1)
        val directory = FakeDirectory(listOf(old, fresh, entry("a", owner = "a"), entry("b", owner = "b")))
        reviews.value = reviewsFor("a", 4, 4, 5) + reviewsFor("b", 5, 5, 5)
        val model = model(directory)
        watch(model.overview)
        model.loadOverview("Варна")
        advanceUntilIdle()
        val found = data(model.overview.value)
        assertEquals(listOf("b" to 1, "a" to 2), found.topRated.map { it.entry.id to it.rank?.place })
        assertEquals(listOf("b", "a"), found.recommended.take(2).map { it.entry.id })
        assertTrue("fresh" in found.newest.map { it.entry.id })
        assertFalse("old" in found.newest.map { it.entry.id })

        reviews.value = emptyList()
        advanceUntilIdle()
        assertTrue("without its reviews a place is gone", data(model.overview.value).topRated.isEmpty())
    }

    @Test
    fun `a lost connection on the front page can be retried`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1")))
        val model = model(directory)
        watch(model.overview)
        directory.failure = java.io.IOException("offline")
        model.loadOverview("Варна")
        advanceUntilIdle()
        assertTrue(model.overview.value is DirectoryState.Failed)
        directory.failure = null
        model.loadOverview("Варна", again = true)
        advanceUntilIdle()
        assertEquals(1, data(model.overview.value).total)
    }

    @Test
    fun `browsing keeps its own list beside the search, in the chosen order`() = runTest(dispatcher) {
        val directory = FakeDirectory(
            listOf(
                entry("a").copy(addedOnDay = today - 30, phone = null), entry("b").copy(addedOnDay = today - 1),
                entry("c", owner = "c").copy(addedOnDay = today - 60), entry("d", city = "София")
            )
        )
        reviews.value = reviewsFor("c", 5)
        val model = model(directory)
        watch(model.listing)
        watch(model.browsed)
        model.search(DirectoryFilter(place = "София"))
        suspend fun browse(sort: DirectorySort): List<String> {
            model.browse(DirectoryFilter(profession = "electrician", place = "Варна"), sort)
            advanceUntilIdle()
            return data(model.browsed.value).items.map { it.entry.id }
        }
        assertEquals(listOf("a", "b", "c"), browse(DirectorySort.NAME))
        assertEquals(listOf("b", "a", "c"), browse(DirectorySort.NEWEST))
        assertEquals(listOf("c", "a", "b"), browse(DirectorySort.RATING))
        assertEquals(listOf("c", "b", "a"), browse(DirectorySort.DETAILS))
        assertEquals(listOf("d"), data(model.listing.value).items.map { it.entry.id })
    }

    @Test
    fun `saved records are marked as saved`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1"))).apply { fromCache = true }
        val model = model(directory)
        watch(model.listing)
        watch(model.overview)
        model.search(electricians)
        model.loadOverview("Варна")
        advanceUntilIdle()
        assertTrue(data(model.listing.value).fromCache)
        assertTrue(data(model.overview.value).fromCache)
    }

    @Test
    fun `a claim changes nothing until a moderator who is not the claimant approves it`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1")), moderators = setOf("boss"))
        var answer: String? = "none"
        model(directory, "owner").submitClaim(directory.entry("1"), VerificationMethod.WEBSITE_TOKEN, "UBG-ABCD2345", "Управител", "") { answer = it }
        advanceUntilIdle()
        assertNull(answer)
        assertEquals(ClaimStatus.UNCLAIMED, directory.entry("1").claim)

        val self = model(directory, "owner")
        self.approveClaim(directory.claims.value.single())
        advanceUntilIdle()
        assertEquals(ClaimStatus.UNCLAIMED, directory.entry("1").claim)
        assertTrue(self.message.value!!.contains("собствената си заявка"))

        val boss = model(directory, "boss")
        boss.approveClaim(directory.claims.value.single())
        advanceUntilIdle()
        assertTrue(directory.entry("1").isOwnerVerified)
        assertEquals("owner", directory.entry("1").ownerUserId)
        assertEquals(RequestStatus.APPROVED, directory.claims.value.single().status)
        assertEquals(listOf(AuditAction.CLAIM_APPROVED), directory.audit.map { it.action })
        assertEquals("boss", directory.audit.single().actorId)
    }

    @Test
    fun `losing a profile ends the approved claim and hides the record`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1")), moderators = setOf("boss"))
        model(directory, "owner").submitClaim(directory.entry("1"), VerificationMethod.WEBSITE_TOKEN, "UBG-ABCD2345", "Управител", "") {}
        advanceUntilIdle()
        val boss = model(directory, "boss")
        boss.approveClaim(directory.claims.value.single())
        advanceUntilIdle()
        boss.revokeOwner("1")
        advanceUntilIdle()
        assertEquals(PublicationStatus.RESTRICTED, directory.entry("1").publication)
        assertEquals("", directory.entry("1").ownerUserId)
        assertEquals(RequestStatus.REJECTED, directory.claims.value.single().status)
    }

    @Test
    fun `a moderator decides nothing about their own business`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1", owner = "boss")), moderators = setOf("boss"))
        model(directory, "person").submitRequest(directory.entry("1"), RequestType.REPORT, null, "", RequestReason.MISLEADING, "Адресът не е верен") {}
        advanceUntilIdle()
        val boss = model(directory, "boss")
        listOf<() -> Unit>(
            { boss.hide("1") }, { boss.erase("1") }, { boss.revokeOwner("1") },
            { boss.closeRequest(directory.requests.value.single()) }, { boss.rejectRequest(directory.requests.value.single(), "Не е вярно") }
        ).forEach { decide ->
            decide()
            advanceUntilIdle()
            assertTrue(boss.message.value!!.contains("Друг модератор"))
            boss.clearMessage()
        }
        assertTrue(directory.entry("1").isVisible)
        assertEquals(RequestStatus.PENDING, directory.requests.value.single().status)
        assertTrue(directory.audit.isEmpty())
    }

    @Test
    fun `only the verified owner edits a profile`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1", owner = "owner")))
        val text = "Нови инсталации, ремонти и протоколи от измерване."
        var problem: String? = null
        model(directory, "stranger").saveOwnDetails(directory.entry("1"), "", "", text, ServiceArea.LOCAL) { problem = it }
        advanceUntilIdle()
        assertTrue(problem!!.contains("Само собственикът"))
        assertTrue(directory.audit.isEmpty())

        model(directory, "owner").saveOwnDetails(directory.entry("1"), "", "", text, ServiceArea.NATIONWIDE) { problem = it }
        advanceUntilIdle()
        assertNull(problem)
        assertEquals(text, directory.entry("1").description)
        assertEquals(ServiceArea.NATIONWIDE, directory.entry("1").serviceArea)
        assertNull(directory.entry("1").phone)
        assertEquals(AuditAction.OWNER_EDITED, directory.audit.single().action)
    }

    @Test
    fun `erasing on request empties the record, closes the request and leaves a trace without the name`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1")), moderators = setOf("boss"))
        model(directory, "person").submitRequest(directory.entry("1"), RequestType.REMOVAL, null, "", RequestReason.OWNER_REQUEST, "") {}
        advanceUntilIdle()
        assertTrue("a request alone hides nothing", directory.entry("1").isVisible)

        model(directory, "boss").erase("1", directory.requests.value.single())
        advanceUntilIdle()
        val erased = directory.entry("1")
        assertEquals("", erased.name + erased.city + erased.website)
        assertEquals(PublicationStatus.REJECTED, erased.publication)
        assertEquals(RequestStatus.APPROVED, directory.requests.value.single().status)
        assertEquals(AuditAction.REMOVED, directory.audit.single().action)
        assertFalse(directory.audit.single().toString().contains("Фирма"))
    }

    @Test
    fun `a request that somebody else has decided is not decided twice`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1")), moderators = setOf("boss", "other"))
        model(directory, "person").submitRequest(directory.entry("1"), RequestType.CORRECTION, CorrectableField.NAME, "Фирма едно", null, "") {}
        advanceUntilIdle()
        val open = directory.requests.value.single()
        model(directory, "other").rejectRequest(open, "Името е вярно")
        advanceUntilIdle()
        val boss = model(directory, "boss")
        boss.applyCorrection(open)
        advanceUntilIdle()
        assertEquals("Фирма 1", directory.entry("1").name)
        assertTrue(boss.message.value!!.contains("променен междувременно"))
    }

    @Test
    fun `the moderator role is asked once, and again after a lost connection`() = runTest(dispatcher) {
        val directory = FakeDirectory(moderators = setOf("boss"))
        val visitor = model(directory, "visitor")
        visitor.checkRole()
        advanceUntilIdle()
        assertFalse(visitor.isModerator.value)

        val boss = model(directory, "boss")
        directory.failure = java.io.IOException("offline")
        boss.checkRole()
        advanceUntilIdle()
        assertFalse(boss.isModerator.value)
        directory.failure = null
        boss.checkRole()
        advanceUntilIdle()
        assertTrue(boss.isModerator.value)
    }

    @Test
    fun `a hidden or erased business has no page, and a verified one shows every badge it earned`() = runTest(dispatcher) {
        val directory = FakeDirectory(listOf(entry("1", owner = "a"), entry("2").copy(name = "")))
        reviews.value = reviewsFor("a", 5, 5, 5, 5, 5, 5, 5, 5, 4, 5)
        val model = model(directory)
        assertEquals(DirectoryState.Unavailable, model.observeBusiness("2").first())
        assertEquals(DirectoryState.Unavailable, model.observeBusiness("missing").first())
        val page = data(model.observeBusiness("1").first())
        assertEquals(
            listOf(DirectoryBadge.TRUSTED, DirectoryBadge.VERIFIED, DirectoryBadge.APPROVED), page.badges
        )
        assertEquals(1, page.rank?.place)
        assertEquals(10, page.reviews.count)
        assertEquals(3, page.latestReviews.size)
    }

    @Test
    fun `firebase rating sorts business to top and grants APPROVED only to top three in category and city`() = runTest(dispatcher) {
        val entries = listOf(
            entry("r1").copy(rating = 9.0),
            entry("r2").copy(rating = 7.0),
            entry("r3").copy(rating = 5.0),
            entry("r4").copy(rating = 2.0),
            entry("unrated")
        )
        val model = model(FakeDirectory(entries))
        watch(model.listing)
        watch(model.home)
        model.search(electricians, DirectorySort.RATING)
        model.loadHome("Варна", emptySet())
        advanceUntilIdle()

        val found = data(model.listing.value)
        assertEquals(listOf("r1", "r2", "r3", "r4", "unrated"), found.items.map { it.entry.id })
        val approvedIds = found.items.filter { DirectoryBadge.APPROVED in it.badges }.map { it.entry.id }
        assertEquals(listOf("r1", "r2", "r3"), approvedIds)
        assertEquals("r1", model.home.value!!.items.first().entry.id)

        val pageTop = data(model.observeBusiness("r1").first())
        val pageFourth = data(model.observeBusiness("r4").first())
        assertTrue(DirectoryBadge.APPROVED in pageTop.badges)
        assertFalse(DirectoryBadge.APPROVED in pageFourth.badges)
    }
}
