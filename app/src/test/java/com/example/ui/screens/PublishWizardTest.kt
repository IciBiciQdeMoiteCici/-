package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.remote.ListingStatus
import com.example.data.remote.ListingType
import com.example.data.remote.PricingType
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.ui.theme.UslugiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Drives the publish wizard step by step and checks what it hands to onSave, which MainActivity
 * passes to the repository unchanged.
 *
 * Runs on SDK 34: Robolectric's SDK 36 sandbox needs Java 21.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class PublishWizardTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private data class Tier(val title: String, val desc: String, val price: Int, val days: Int)

    private data class Saved(
        val existingId: String?,
        val cities: List<String>,
        val phone: String,
        val title: String,
        val type: ListingType,
        val category: ServiceCategory,
        val subcategories: List<String>,
        val customCategory: String,
        val pricingType: PricingType,
        val description: String,
        val tags: List<String>,
        val images: List<String>,
        val tiers: List<Tier>,
        val status: ListingStatus,
        val companyName: String = "",
        val companyAddress: String = "",
        val companyWebsite: String = "",
        val workingHours: String = ""
    )

    private val saved = mutableListOf<Saved>()
    private val firstSubcategory = ServiceCatalog.subcategoriesFor(ServiceCategory.CONSTRUCTION).first()

    private fun showWizard(
        editing: ServiceListing? = null,
        defaultPhone: String = "0888 123 456",
        onBack: (() -> Unit)? = null
    ) {
        compose.setContent {
            UslugiTheme {
                CreateServiceScreen(
                    editingService = editing,
                    defaultCity = "Пловдив",
                    defaultPhone = defaultPhone,
                    isSaving = false,
                    onSave = { existingId, cities, phone, title, type, category, subcategories, customCategory,
                               pricingType, description, tags, images,
                               basicTitle, basicDesc, basicPrice, basicDays,
                               standardTitle, standardDesc, standardPrice, standardDays,
                               premiumTitle, premiumDesc, premiumPrice, premiumDays,
                               status, companyName, companyAddress, companyWebsite, workingHours, _ ->
                        saved += Saved(
                            existingId, cities, phone, title, type, category, subcategories, customCategory,
                            pricingType, description, tags, images,
                            listOf(
                                Tier(basicTitle, basicDesc, basicPrice, basicDays),
                                Tier(standardTitle, standardDesc, standardPrice, standardDays),
                                Tier(premiumTitle, premiumDesc, premiumPrice, premiumDays)
                            ),
                            status,
                            companyName,
                            companyAddress,
                            companyWebsite,
                            workingHours
                        )
                    },
                    onBack = onBack,
                    ownerName = "Тест"
                )
            }
        }
    }

    private fun next() {
        compose.onNodeWithTag("wizard_next_btn").performClick()
    }

    private fun enter(tag: String, text: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTextInput(text)
    }

    private fun clear(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performTextClearance()
    }

    private fun assertMessage(text: String) {
        compose.onNodeWithText(text).assertExists()
    }

    private fun assertFieldError(tag: String, shown: Boolean) {
        val matcher = if (shown) {
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)
        } else {
            SemanticsMatcher.keyNotDefined(SemanticsProperties.Error)
        }
        compose.onNodeWithTag(tag).assert(matcher)
    }

    private fun publish() {
        compose.onNodeWithTag("publish_service_btn").performClick()
        compose.waitForIdle()
    }

    private fun pressBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** From the first step to the pricing step, with the least a listing needs. */
    private fun fillUpToPricing() {
        next() // type
        next() // category
        compose.onNodeWithText(firstSubcategory).performScrollTo().performClick()
        next() // subcategory
        enter("create_title_input", "Ремонт на баня")
        enter("create_desc_input", "Цялостен ремонт с материали.")
        next() // details
        next() // photos
        next() // location
    }

    private fun paintingListing() = ServiceListing(
        id = "listing-1",
        ownerName = "Мария",
        ownerCities = listOf("Варна"),
        ownerPhone = "0899 111 222",
        title = "Боядисване на стаи",
        listingType = ListingType.OFFER.name,
        category = ServiceCategory.CONSTRUCTION.name,
        subcategories = listOf(firstSubcategory),
        description = "Боядисване с латекс, шпакловка и защита на мебелите.",
        basicTitle = "Една стая", basicDesc = "До 20 кв.м", basicPriceBgn = 200, basicDays = 1,
        standardTitle = "Две стаи", standardDesc = "До 40 кв.м", standardPriceBgn = 350, standardDays = 2,
        premiumTitle = "Цял апартамент", premiumDesc = "До 80 кв.м", premiumPriceBgn = 600, premiumDays = 4,
        listingStatus = ListingStatus.PAUSED.name
    )

    @Test
    fun `each step stops on its own validation message`() {
        showWizard()
        next() // type
        next() // category
        next()
        assertMessage("Изберете поне една подкатегория за вашата обява.")
        compose.onNodeWithText(firstSubcategory).performScrollTo().performClick()
        next() // subcategory
        next()
        assertMessage("Заглавието трябва да е поне 5 символа.")
        assertFieldError("create_title_input", shown = true)
        enter("create_title_input", "Ремонт на баня")
        assertFieldError("create_title_input", shown = false)
        next()
        assertMessage("Описанието трябва да е поне 10 символа.")
        assertFieldError("create_desc_input", shown = true)
        assertFieldError("create_title_input", shown = false)
        enter("create_desc_input", "Цялостен ремонт с материали.")
        next() // details
        next() // photos
        clear("create_phone_input")
        next()
        assertMessage("Въведете валиден телефонен номер за връзка (поне 9 цифри).")
        assertFieldError("create_phone_input", shown = true)
        enter("create_phone_input", "0888 123 456")
        next() // location
        clear("basic_price_input")
        next()
        assertMessage("Цената трябва да е между 1 и 100 000 евро.")
        assertFieldError("basic_price_input", shown = true)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `an offer is saved with one price, as the single form saved it`() {
        showWizard()
        fillUpToPricing()
        next() // pricing
        enter("create_tags_input", "баня, плочки")
        next() // extras
        publish()

        val result = saved.single()
        assertNull(result.existingId)
        assertEquals(listOf("Пловдив"), result.cities)
        assertEquals("0888 123 456", result.phone)
        assertEquals("Ремонт на баня", result.title)
        assertEquals(ListingType.OFFER, result.type)
        assertEquals(ServiceCategory.CONSTRUCTION, result.category)
        assertEquals(listOf(firstSubcategory), result.subcategories)
        assertEquals("", result.customCategory)
        assertEquals(PricingType.TOTAL, result.pricingType)
        assertEquals("Цялостен ремонт с материали.", result.description)
        assertEquals(listOf("баня", "плочки"), result.tags)
        assertEquals(emptyList<String>(), result.images)
        val single = Tier("Обща цена", "Цена и срок за изпълнение", 50, 0)
        assertEquals(listOf(single, single, single), result.tiers)
        assertEquals(ListingStatus.ACTIVE, result.status)
    }

    @Test
    fun `a request asks for a budget and has no packages`() {
        showWizard()
        compose.onNodeWithTag("create_type_request").performClick()
        fillUpToPricing()
        compose.onNodeWithTag("create_packages_toggle").assertDoesNotExist()
        clear("basic_price_input")
        next()
        assertMessage("Бюджетът трябва да е между 1 и 100 000 евро.")
        enter("basic_price_input", "120")
        next() // pricing
        next() // extras
        publish()

        val result = saved.single()
        assertEquals(ListingType.REQUEST, result.type)
        val budget = Tier("Ориентировъчен бюджет", "Бюджет и желан срок по заявката", 120, 0)
        assertEquals(listOf(budget, budget, budget), result.tiers)
    }

    @Test
    fun `packages left identical are saved as one price`() {
        showWizard()
        fillUpToPricing()
        compose.onNodeWithTag("create_packages_toggle").performScrollTo().performClick()
        next() // pricing
        next() // extras
        publish()

        val single = Tier("Обща цена", "Цена и срок за изпълнение", 50, 0)
        assertEquals(listOf(single, single, single), saved.single().tiers)
    }

    @Test
    fun `different packages are saved as three tiers`() {
        showWizard()
        fillUpToPricing()
        compose.onNodeWithTag("create_packages_toggle").performScrollTo().performClick()
        enter("standard_title_input", "С материали")
        clear("premium_price_input")
        enter("premium_price_input", "90")
        next() // pricing
        next() // extras
        publish()

        assertEquals(
            listOf(Tier("", "", 50, 0), Tier("С материали", "", 50, 0), Tier("", "", 90, 0)),
            saved.single().tiers
        )
    }

    @Test
    fun `an edit opens on the summary and keeps its id, status and packages`() {
        showWizard(editing = paintingListing(), defaultPhone = "")
        compose.onNodeWithText("Запази промените").assertExists()
        publish()

        val result = saved.single()
        assertEquals("listing-1", result.existingId)
        assertEquals(listOf("Варна"), result.cities)
        assertEquals("0899 111 222", result.phone)
        assertEquals("Боядисване на стаи", result.title)
        assertEquals(ListingStatus.PAUSED, result.status)
        assertEquals(
            listOf(
                Tier("Една стая", "До 20 кв.м", 200, 1),
                Tier("Две стаи", "До 40 кв.м", 350, 2),
                Tier("Цял апартамент", "До 80 кв.м", 600, 4)
            ),
            result.tiers
        )
    }

    @Test
    fun `saving an edit with no phone goes back to the location step`() {
        showWizard(editing = paintingListing().copy(ownerPhone = ""), defaultPhone = "")
        publish()

        assertTrue(saved.isEmpty())
        assertMessage("Въведете валиден телефонен номер за връзка (поне 9 цифри).")
        assertFieldError("create_phone_input", shown = true)
    }

    @Test
    fun `system back steps back inside the wizard before leaving it`() {
        var left = 0
        showWizard(onBack = { left++ })
        next()
        compose.onNodeWithTag("create_cat_CONSTRUCTION").assertExists()

        pressBack()
        compose.onNodeWithTag("create_type_offer").assertExists()
        assertEquals(0, left)

        pressBack()
        assertEquals(1, left)
    }

    @Test
    fun `a company listing collects company name, address, website, hours and supports negotiable pricing`() {
        showWizard()
        compose.onNodeWithTag("create_type_company").performClick()
        next() // type
        next() // category
        compose.onNodeWithText(firstSubcategory).performScrollTo().performClick()
        next() // subcategory
        enter("create_company_name_input", "Строй Ремонт БГ ЕООД")
        enter("create_title_input", "Цялостни ремонти до ключ")
        enter("create_desc_input", "Професионални строителни и довършителни дейности с гаранция.")
        next() // details
        next() // photos
        enter("create_company_address_input", "ул. Витоша 45, София")
        enter("create_company_website_input", "stroybg.bg")
        enter("create_company_hours_input", "Пон – Пет, 08:30 – 18:00")
        next() // location
        compose.onNodeWithTag("create_price_negotiable_switch").performScrollTo().performClick()
        next() // pricing
        next() // extras
        publish()

        val result = saved.single()
        assertEquals(ListingType.COMPANY, result.type)
        assertEquals("Строй Ремонт БГ ЕООД", result.companyName)
        assertEquals("ул. Витоша 45, София", result.companyAddress)
        assertEquals("https://stroybg.bg", result.companyWebsite)
        assertEquals("Пон – Пет, 08:30 – 18:00", result.workingHours)
        val negotiable = Tier("По договаряне", "Цена и срок по индивидуална оферта", 0, 0)
        assertEquals(listOf(negotiable, negotiable, negotiable), result.tiers)
    }
}
