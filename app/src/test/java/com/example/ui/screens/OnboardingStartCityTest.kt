package com.example.ui.screens

import com.example.data.remote.ServiceCatalog
import com.example.data.remote.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test

/** The place shown when onboarding opens: never the placeholder a new account is created with. */
class OnboardingStartCityTest {

    @Test
    fun `a new account starts with no place even though the server stored a placeholder`() {
        assertEquals("", onboardingStartCity(UserProfile(city = "София", onboardingCompleted = false)))
    }

    @Test
    fun `a finished profile keeps the place the person chose`() {
        assertEquals("Варна", onboardingStartCity(UserProfile(city = "Варна", onboardingCompleted = true)))
        assertEquals("Варна — Приморски", onboardingStartCity(UserProfile(city = "Варна - Приморски", onboardingCompleted = true)))
    }

    @Test
    fun `the all-places filter value is never taken as a home place`() {
        assertEquals("", onboardingStartCity(UserProfile(city = ServiceCatalog.ALL_LOCATIONS, onboardingCompleted = true)))
        assertEquals("", onboardingStartCity(UserProfile(city = "Всички градове", onboardingCompleted = true)))
    }

    @Test
    fun `new models no longer default to Sofia`() {
        assertEquals("", UserProfile().city)
        assertEquals("", com.example.data.remote.ServiceListing().ownerCity)
    }
}
