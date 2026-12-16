package com.example.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfessionShortcutsTest {

    @Test
    fun `every shortcut uses only subcategories that exist in its category`() {
        ProfessionShortcuts.all.forEach { shortcut ->
            val known = ServiceCatalog.subcategoriesFor(shortcut.category)
            val missing = shortcut.subcategories.filterNot { it in known }
            assertTrue("${shortcut.label}: $missing", missing.isEmpty())
            assertTrue(shortcut.subcategories.isNotEmpty())
        }
    }

    @Test
    fun `shortcut ids and labels are unique`() {
        val all = ProfessionShortcuts.all
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.label }.toSet().size)
    }

    @Test
    fun `the active shortcut is recognised from the current selection`() {
        val heating = ProfessionShortcuts.all.first { it.id == "heating" }
        assertEquals(heating, ProfessionShortcuts.matching(heating.category, heating.subcategories))
        assertNull(ProfessionShortcuts.matching(heating.category, emptySet()))
    }
}
