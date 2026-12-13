package com.example.data.remote

object ServiceCatalog {
    const val ALL_LOCATIONS = "Всички населени места"
    const val NATIONWIDE = "Цяла България"
    const val REMOTE = "Дистанционно"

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

val BULGARIAN_CITIES = listOf(
    ServiceCatalog.ALL_LOCATIONS,
    ServiceCatalog.NATIONWIDE,
    ServiceCatalog.REMOTE,
    "София",
    "София — Център",
    "София — Лозенец",
    "София — Младост",
    "София — Люлин",
    "София — Надежда",
    "София — Дружба",
    "София — Овча купел",
    "София — Студентски град",
    "София — Красно село",
    "София — Витоша",
    "Пловдив",
    "Варна",
    "Бургас",
    "Русе",
    "Стара Загора",
    "Плевен",
    "Сливен",
    "Добрич",
    "Шумен",
    "Перник",
    "Хасково",
    "Ямбол",
    "Пазарджик",
    "Благоевград",
    "Велико Търново",
    "Враца",
    "Габрово",
    "Асеновград",
    "Видин",
    "Казанлък",
    "Кюстендил",
    "Кърджали",
    "Монтана",
    "Димитровград",
    "Търговище",
    "Ловеч",
    "Силистра",
    "Дупница",
    "Свищов",
    "Смолян",
    "Петрич",
    "Сандански",
    "Самоков",
    "Севлиево",
    "Лом",
    "Карлово",
    "Велинград",
    "Троян",
    "Нова Загора",
    "Харманли",
    "Ботевград",
    "Гоце Делчев",
    "Пещера",
    "Разград",
    "Горна Оряховица",
    "Несебър",
    "Поморие",
    "Созопол",
    "Банско",
    "Разлог",
    "Балчик",
    "Каварна",
    "Панагюрище",
    "Козлодуй",
    "Чирпан",
    "Попово",
    "Раковски",
    "Свиленград",
    "Карнобат",
    "Айтос",
    "Провадия",
    "Червен бряг",
    "Костинброд",
    "Банкя"
)
