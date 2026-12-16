package com.example.data.remote

object ServiceCatalog {
    const val ALL_LOCATIONS = "Всички населени места"
    const val NATIONWIDE = "Цяла България"
    const val REMOTE = "Дистанционно"

    /** The Firestore rules accept at most this many places on one listing (ownerCities). */
    const val MAX_LISTING_PLACES = 20
    const val TOO_MANY_PLACES_MESSAGE =
        "Изберете до $MAX_LISTING_PLACES места. Ако работите в целия град, изберете града вместо отделните райони."

    val subcategoriesByCategory: Map<ServiceCategory, List<String>> by lazy {
        val raw = ServiceCatalogPartA.subcategoriesByCategory + ServiceCatalogPartB.subcategoriesByCategory
        ServiceCategory.entries.associateWith { category ->
            raw[category.name].orEmpty()
        }
    }

    fun subcategoriesFor(category: ServiceCategory): List<String> =
        subcategoriesByCategory[category].orEmpty()

    fun searchSubcategories(
        query: String,
        category: ServiceCategory? = null
    ): List<Pair<ServiceCategory, String>> {
        val clean = query.trim().lowercase()
        val targetCategories = if (category != null) listOf(category) else ServiceCategory.entries
        return targetCategories.flatMap { cat ->
            subcategoriesFor(cat)
                .filter { sub ->
                    clean.isBlank() ||
                        sub.lowercase().contains(clean) ||
                        cat.displayName.lowercase().contains(clean)
                }
                .map { sub -> cat to sub }
        }
    }

    fun allSubcategoriesCount(): Int =
        subcategoriesByCategory.values.sumOf { it.size }
}

/**
 * Every place label the pickers offer, in default order. Kept for older call sites; the
 * hierarchy (districts, provinces, nearby places) lives in [com.example.data.location.BulgarianLocations].
 */
val BULGARIAN_CITIES: List<String>
    get() = com.example.data.location.BulgarianLocations.areaLabels +
        com.example.data.location.BulgarianLocations.browseSections(null).flatMap { it.labels }
