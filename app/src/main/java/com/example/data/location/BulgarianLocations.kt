package com.example.data.location

import com.example.data.remote.ServiceCatalog
import java.text.Collator
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** What a stored place string stands for. */
enum class PlaceKind {
    /** "Всички населени места", "Цяла България" or "Дистанционно". */
    AREA,

    /** A regional centre (областен град). */
    CITY,

    /** An official district of Sofia, Plovdiv or Varna, stored as "Град — Район". */
    DISTRICT,

    /** A neighbourhood stored as "Град — Квартал": kept from older versions or typed by a user. */
    NEIGHBORHOOD,

    /** Any other town in the catalogue. */
    TOWN,

    /** A place the catalogue does not know, typed by a user. */
    CUSTOM
}

/** One of Bulgaria's 28 provinces (области). The coordinates are those of its centre. */
data class Province(
    val name: String,
    val center: String,
    val lat: Double,
    val lon: Double,
    val towns: List<String>
)

/**
 * A place string together with its position in the hierarchy. [label] is exactly what profiles
 * and listings store; [city] is the city or town it belongs to and is empty for areas and for
 * places the catalogue does not know.
 */
data class Place(
    val label: String,
    val kind: PlaceKind,
    val city: String = "",
    val province: String = "",
    val district: String = ""
)

/** A titled group of place labels for the place picker. */
data class PlaceSection(val title: String, val labels: List<String>)

/**
 * Bulgarian places for profiles, listings and search filters.
 *
 * Place strings are stored exactly as before ("Варна", "Варна — Приморски", "Цяла България"),
 * so existing profiles and listings keep working and no database change is needed. This catalogue
 * adds the hierarchy the app was missing: which districts belong to which city, which towns
 * belong to which province, and how far apart the province centres are. Quick suggestions, the
 * place picker, the city filter and the "nearest first" sort all read it, so someone in Varna is
 * never offered Sofia's districts as if they were Varna's.
 *
 * The 28 provinces and the districts of Sofia (24), Plovdiv (6) and Varna (5) follow the
 * administrative division of Bulgaria; only these three cities are divided into districts. The
 * town list is a curated subset of about 200 towns. The full official register of settlements is
 * NSI's ЕКАТТЕ classifier, which is not bundled yet: until it is, a person can type a missing
 * village in the picker. Coordinates are approximate and only order "nearby" suggestions.
 */
object BulgarianLocations {

    const val SEPARATOR = " — "

    /** Filter value older versions of the app used for "all places". */
    const val LEGACY_ALL_CITIES = "Всички градове"

    /** Used by [proximity] when a listing's place is unknown; sorts after every known place. */
    const val UNKNOWN_DISTANCE = 99.0

    private const val SOFIA = "София"
    private const val SOFIA_CITY_PROVINCE = "София-град"

    val areaLabels: List<String> = listOf(
        ServiceCatalog.ALL_LOCATIONS,
        ServiceCatalog.NATIONWIDE,
        ServiceCatalog.REMOTE
    )

    /** The 28 provinces, larger centres first. Sofia is the centre of two provinces. */
    val provinces: List<Province> = listOf(
        Province(SOFIA_CITY_PROVINCE, SOFIA, 42.6977, 23.3219, emptyList()),
        Province(
            "Пловдив", "Пловдив", 42.1354, 24.7453,
            listOf(
                "Асеновград", "Карлово", "Раковски", "Първомай", "Стамболийски", "Съединение", "Сопот",
                "Хисаря", "Кричим", "Перущица", "Калофер", "Садово", "Куклен", "Брезово"
            )
        ),
        Province(
            "Варна", "Варна", 43.2141, 27.9147,
            listOf("Провадия", "Девня", "Аксаково", "Белослав", "Суворово", "Дългопол", "Вълчи дол")
        ),
        Province(
            "Бургас", "Бургас", 42.5048, 27.4626,
            listOf(
                "Несебър", "Поморие", "Айтос", "Карнобат", "Созопол", "Царево", "Средец", "Приморско",
                "Камено", "Сунгурларе", "Малко Търново", "Обзор", "Свети Влас", "Черноморец"
            )
        ),
        Province("Русе", "Русе", 43.8356, 25.9657, listOf("Две могили", "Ветово", "Мартен", "Сливо поле")),
        Province(
            "Стара Загора", "Стара Загора", 42.4258, 25.6345,
            listOf("Казанлък", "Чирпан", "Раднево", "Гълъбово", "Павел баня", "Мъглиж", "Николаево", "Гурково", "Шипка")
        ),
        Province(
            "Плевен", "Плевен", 43.4170, 24.6067,
            listOf(
                "Червен бряг", "Левски", "Кнежа", "Белене", "Никопол", "Гулянци", "Долна Митрополия",
                "Долни Дъбник", "Пордим", "Славяново", "Тръстеник"
            )
        ),
        Province("Сливен", "Сливен", 42.6818, 26.3229, listOf("Нова Загора", "Котел", "Твърдица", "Кермен", "Шивачево")),
        Province("Добрич", "Добрич", 43.5726, 27.8273, listOf("Балчик", "Каварна", "Генерал Тошево", "Тервел", "Шабла")),
        Province(
            "Шумен", "Шумен", 43.2712, 26.9361,
            listOf("Нови пазар", "Велики Преслав", "Каспичан", "Плиска", "Смядово", "Каолиново", "Върбица")
        ),
        Province("Перник", "Перник", 42.6052, 23.0378, listOf("Радомир", "Брезник", "Трън", "Земен")),
        Province(
            "Хасково", "Хасково", 41.9344, 25.5554,
            listOf(
                "Димитровград", "Харманли", "Свиленград", "Любимец", "Симеоновград", "Тополовград",
                "Ивайловград", "Маджарово"
            )
        ),
        Province("Ямбол", "Ямбол", 42.4842, 26.5035, listOf("Елхово", "Стралджа", "Болярово")),
        Province(
            "Пазарджик", "Пазарджик", 42.1928, 24.3336,
            listOf("Велинград", "Пещера", "Панагюрище", "Септември", "Ракитово", "Брацигово", "Батак", "Белово", "Стрелча")
        ),
        Province(
            "Благоевград", "Благоевград", 42.0209, 23.0943,
            listOf("Петрич", "Сандански", "Гоце Делчев", "Разлог", "Банско", "Симитли", "Якоруда", "Кресна", "Мелник")
        ),
        Province(
            "Велико Търново", "Велико Търново", 43.0757, 25.6172,
            listOf(
                "Горна Оряховица", "Свищов", "Павликени", "Лясковец", "Полски Тръмбеш", "Елена", "Стражица",
                "Дебелец", "Златарица"
            )
        ),
        Province(
            "Враца", "Враца", 43.2102, 23.5529,
            listOf("Козлодуй", "Мездра", "Бяла Слатина", "Оряхово", "Роман", "Криводол")
        ),
        Province("Габрово", "Габрово", 42.8742, 25.3187, listOf("Севлиево", "Трявна", "Дряново")),
        Province("Видин", "Видин", 43.9962, 22.8679, listOf("Белоградчик", "Кула", "Брегово", "Дунавци")),
        Province(
            "Монтана", "Монтана", 43.4125, 23.2250,
            listOf("Лом", "Берковица", "Вършец", "Вълчедръм", "Бойчиновци", "Чипровци")
        ),
        Province(
            "Кюстендил", "Кюстендил", 42.2839, 22.6911,
            listOf("Дупница", "Бобов дол", "Сапарева баня", "Кочериново", "Рила")
        ),
        Province("Кърджали", "Кърджали", 41.6338, 25.3777, listOf("Момчилград", "Крумовград", "Ардино", "Джебел")),
        Province("Търговище", "Търговище", 43.2512, 26.5723, listOf("Попово", "Омуртаг", "Опака", "Антоново")),
        Province(
            "Ловеч", "Ловеч", 43.1370, 24.7142,
            listOf("Троян", "Тетевен", "Луковит", "Ябланица", "Угърчин", "Летница", "Априлци")
        ),
        Province("Силистра", "Силистра", 44.1171, 27.2606, listOf("Тутракан", "Дулово", "Главиница", "Алфатар")),
        Province("Разград", "Разград", 43.5333, 26.5167, listOf("Исперих", "Кубрат", "Завет", "Цар Калоян", "Лозница")),
        Province(
            "Смолян", "Смолян", 41.5774, 24.7011,
            listOf("Девин", "Златоград", "Мадан", "Чепеларе", "Рудозем", "Неделино", "Доспат")
        ),
        Province(
            "Софийска област", SOFIA, 42.6977, 23.3219,
            listOf(
                "Самоков", "Ботевград", "Костинброд", "Ихтиман", "Елин Пелин", "Своге", "Сливница", "Божурище",
                "Етрополе", "Правец", "Пирдоп", "Златица", "Костенец", "Долна баня", "Годеч", "Драгоман",
                "Копривщица"
            )
        )
    )

    /** The 27 regional centres, larger first. */
    val regionalCenters: List<String> = provinces.map { it.center }.distinct()

    /** Cities offered as chips before a person has chosen a place. */
    val popularCities: List<String> =
        listOf(SOFIA, "Пловдив", "Варна", "Бургас", "Русе", "Стара Загора", "Плевен", "Велико Търново")

    /**
     * Official districts by city, in the order the chips show them. Only Sofia, Plovdiv and Varna
     * are divided into districts.
     */
    val districtsByCity: Map<String, List<String>> = linkedMapOf(
        SOFIA to listOf(
            "Младост", "Люлин", "Лозенец", "Красно село", "Надежда", "Витоша", "Студентски", "Овча купел",
            "Триадица", "Средец", "Оборище", "Възраждане", "Изгрев", "Слатина", "Подуяне", "Сердика",
            "Красна поляна", "Илинден", "Искър", "Връбница", "Нови Искър", "Кремиковци", "Панчарево", "Банкя"
        ),
        "Пловдив" to listOf("Централен", "Тракия", "Южен", "Северен", "Западен", "Източен"),
        "Варна" to listOf("Одесос", "Приморски", "Младост", "Владислав Варненчик", "Аспарухово")
    )

    /** Neighbourhood labels older versions offered, with their district where it is unambiguous. */
    private val legacyNeighborhoods: List<Place> = listOf(
        Place("София — Център", PlaceKind.NEIGHBORHOOD, SOFIA, SOFIA_CITY_PROVINCE),
        Place("София — Дружба", PlaceKind.NEIGHBORHOOD, SOFIA, SOFIA_CITY_PROVINCE, district = "Искър"),
        Place("София — Студентски град", PlaceKind.NEIGHBORHOOD, SOFIA, SOFIA_CITY_PROVINCE, district = "Студентски")
    )

    /** Older stored strings that name the same place as a catalogue entry. */
    private val aliases: Map<String, String> = mapOf(
        "Банкя" to "София — Банкя",
        LEGACY_ALL_CITIES to ServiceCatalog.ALL_LOCATIONS
    )

    private val collator: Collator by lazy {
        Collator.getInstance(Locale.forLanguageTag("bg-BG")).apply { strength = Collator.SECONDARY }
    }

    /** Every place the catalogue knows, in default order: areas, centres, districts, towns. */
    val catalog: List<Place> by lazy {
        buildList {
            areaLabels.forEach { add(Place(it, PlaceKind.AREA)) }
            regionalCenters.forEach { add(Place(it, PlaceKind.CITY, city = it, province = provinceOfCenter(it))) }
            districtsByCity.forEach { (city, districts) ->
                districts.forEach { district ->
                    add(Place(city + SEPARATOR + district, PlaceKind.DISTRICT, city, provinceOfCenter(city), district))
                }
            }
            addAll(legacyNeighborhoods)
            provinces.forEach { province ->
                province.towns.forEach { town -> add(Place(town, PlaceKind.TOWN, town, province.name)) }
            }
        }
    }

    private val index: Map<String, Place> by lazy { catalog.associateBy { it.label.lowercase() } }

    private val aliasIndex: Map<String, Place> by lazy {
        aliases.entries.associate { (from, to) -> from.lowercase() to index.getValue(to.lowercase()) }
    }

    private val separatorRegex = Regex("\\s*[\\-\\u2010-\\u2015]\\s*")
    private val spaceRegex = Regex("\\s+")
    private val punctuationRegex = Regex("[\"'„“”.,()]")
    private val cyrillicPlaceRegex = Regex("^[\\u0400-\\u04FF][\\u0400-\\u04FF .\\-\\u2014]*$")

    /** Trims, collapses spaces and writes every "Град - Район" separator as " — ". */
    fun cleanLabel(raw: String): String =
        raw.trim().replace(spaceRegex, " ").replace(separatorRegex, SEPARATOR).trim()

    /** The catalogue entry for a stored place string; unknown strings come back as [PlaceKind.CUSTOM]. */
    fun resolve(raw: String): Place {
        val clean = cleanLabel(raw)
        if (clean.isEmpty()) return Place("", PlaceKind.CUSTOM)
        val key = clean.lowercase()
        aliasIndex[key]?.let { return it }
        index[key]?.let { return it }
        val parts = clean.split(SEPARATOR, limit = 2)
        if (parts.size == 2 && parts[1].isNotBlank()) {
            val parent = index[parts[0].lowercase()]
            if (parent != null && (parent.kind == PlaceKind.CITY || parent.kind == PlaceKind.TOWN)) {
                return Place(clean, PlaceKind.NEIGHBORHOOD, parent.city, parent.province)
            }
        }
        return Place(clean, PlaceKind.CUSTOM)
    }

    fun isArea(label: String): Boolean = resolve(label).kind == PlaceKind.AREA

    /** The city or town a stored place belongs to, or "" when it is an area or unknown. */
    fun cityOf(label: String): String = resolve(label).city

    /** Districts and known neighbourhoods of the city of [place], as stored labels ("Варна — Приморски"). */
    fun subAreasOf(place: String): List<String> {
        val city = cityOf(place)
        if (city.isEmpty()) return emptyList()
        val districts = districtsByCity[city].orEmpty().map { city + SEPARATOR + it }
        val neighborhoods = legacyNeighborhoods.filter { it.city == city }.map { it.label }
        return districts + neighborhoods
    }

    /** The part after "Град — " for district chips, or the whole label. */
    fun shortName(label: String): String = cleanLabel(label).substringAfter(SEPARATOR)

    /** A short description for picker rows: "област Варна", "район на Варна" and so on. */
    fun describe(label: String): String? {
        val place = resolve(label)
        return when (place.kind) {
            PlaceKind.CITY -> "областен град"
            PlaceKind.TOWN -> if (place.province.startsWith("Софийска")) place.province else "област ${place.province}"
            PlaceKind.DISTRICT -> "район на ${place.city}"
            PlaceKind.NEIGHBORHOOD -> "квартал на ${place.city}"
            PlaceKind.AREA, PlaceKind.CUSTOM -> null
        }
    }

    /** "в София", "във Варна": the city name with the right form of the preposition. */
    fun inPlace(name: String): String =
        if (name.firstOrNull()?.lowercaseChar() in setOf('в', 'ф')) "във $name" else "в $name"

    /**
     * City-level quick picks centred on [anchor]: its city or town, the province centre, a few
     * towns of the same province and the nearest regional centres. Never another city's districts.
     * With no usable anchor, the largest cities.
     */
    fun quickCities(anchor: String?, limit: Int = 8): List<String> {
        val place = anchor?.takeIf { it.isNotBlank() }?.let(::resolve)
        if (place == null || place.city.isEmpty()) {
            val typed = place?.takeIf { it.kind == PlaceKind.CUSTOM }?.label
            return (listOfNotNull(typed) + popularCities).distinct().take(limit)
        }
        val related = relatedProvinces(place)
        val picks = LinkedHashSet<String>()
        picks += place.city
        related.forEach { if (it.center != place.city) picks += it.center }
        related.flatMap { it.towns }.filter { it != place.city }.take(3).forEach { picks += it }
        nearestCenters(place, limit).forEach { picks += it }
        return picks.take(limit)
    }

    /**
     * Picker sections around [anchor]: the anchor's city and its districts, the rest of its
     * province, the nearest centres, then every other centre, district and town. Each label
     * appears once.
     */
    fun browseSections(anchor: String?): List<PlaceSection> {
        val place = anchor?.takeIf { it.isNotBlank() }?.let(::resolve)
        val shown = HashSet<String>()
        val sections = mutableListOf<PlaceSection>()
        fun section(title: String, labels: List<String>) {
            val fresh = labels.filter { shown.add(it) }
            if (fresh.isNotEmpty()) sections += PlaceSection(title, fresh)
        }
        if (place != null && place.city.isNotEmpty()) {
            val subAreas = subAreasOf(place.city)
            if (subAreas.isNotEmpty()) section("${place.city} и районите", listOf(place.city) + subAreas)
            val related = relatedProvinces(place)
            val title = when {
                place.city == SOFIA -> "Около София"
                place.province.startsWith("Софийска") -> place.province
                else -> "Област ${place.province}"
            }
            section(title, listOf(place.city) + related.map { it.center } + related.flatMap { it.towns })
            section("Наблизо", nearestCenters(place, 6))
        }
        section("Областни градове", regionalCenters)
        section("Райони и квартали", districtsByCity.keys.flatMap { subAreasOf(it) })
        section("Други градове", provinces.flatMap { it.towns }.sortedWith(collator))
        return sections
    }

    /** Catalogue places matching [query], typed in Cyrillic or Latin letters, best matches first. */
    fun search(query: String, anchor: String? = null, includeAreas: Boolean = true): List<String> {
        val q = searchKey(query)
        if (q.isEmpty()) return emptyList()
        val candidates = (if (includeAreas) areaLabels else emptyList()) +
            browseSections(anchor).flatMap { it.labels }
        return candidates
            .mapIndexedNotNull { order, label -> matchScore(label, q)?.let { Triple(label, it, order) } }
            .sortedWith(compareBy({ it.second }, { it.third }))
            .map { it.first }
    }

    /**
     * A place name someone typed, cleaned for saving, or null when it can't be one: Cyrillic
     * letters, spaces, dots and dashes only, 2–60 characters.
     */
    fun customPlaceOrNull(raw: String): String? {
        val clean = cleanLabel(raw)
        if (clean.length !in 2..60 || !cyrillicPlaceRegex.matches(clean)) return null
        val known = resolve(clean)
        if (known.kind != PlaceKind.CUSTOM && known.kind != PlaceKind.NEIGHBORHOOD) return known.label
        return clean.replaceFirstChar { it.uppercaseChar() }
    }

    /**
     * True when a listing that serves [listingPlaces] should appear for the search filter [filter].
     * A city covers its districts and neighbourhoods; a district also matches listings that
     * serve the whole city; "Цяла България" listings match every filter.
     */
    fun matchesFilter(filter: String, listingPlaces: List<String>): Boolean {
        val wanted = resolve(filter)
        if (wanted.label.isEmpty() ||
            wanted.label == ServiceCatalog.ALL_LOCATIONS ||
            wanted.label == ServiceCatalog.NATIONWIDE
        ) return true
        val places = listingPlaces.map(::resolve)
        if (places.any { it.label == ServiceCatalog.NATIONWIDE }) return true
        return places.any { covers(it, wanted) }
    }

    private fun covers(listing: Place, filter: Place): Boolean {
        if (listing.label.equals(filter.label, ignoreCase = true)) return true
        if (listing.city.isEmpty() || listing.city != filter.city) return false
        return when (filter.kind) {
            PlaceKind.CITY, PlaceKind.TOWN -> true
            PlaceKind.DISTRICT, PlaceKind.NEIGHBORHOOD -> when (listing.kind) {
                PlaceKind.CITY, PlaceKind.TOWN -> true
                else -> filter.district.isNotEmpty() && listing.district == filter.district
            }
            PlaceKind.AREA, PlaceKind.CUSTOM -> false
        }
    }

    /**
     * How close a listing is to [anchor]; lower is closer. 0 same place or district, 1 same city,
     * 2 same province, 3 serves the whole country, 4 remote only, 10 + distance for other
     * provinces (nearer first), [UNKNOWN_DISTANCE] for unknown places. Without a usable anchor
     * every listing scores 0.
     */
    fun proximity(anchor: String?, listingPlaces: List<String>): Double {
        val origin = anchor?.takeIf { it.isNotBlank() }?.let(::resolve)
        if (origin == null || origin.city.isEmpty()) return 0.0
        if (listingPlaces.isEmpty()) return UNKNOWN_DISTANCE
        return listingPlaces.minOf { placeProximity(origin, resolve(it)) }
    }

    private fun placeProximity(origin: Place, place: Place): Double = when {
        place.label == ServiceCatalog.NATIONWIDE -> 3.0
        place.label == ServiceCatalog.REMOTE -> 4.0
        place.city.isEmpty() -> UNKNOWN_DISTANCE
        place.label.equals(origin.label, ignoreCase = true) -> 0.0
        place.city == origin.city && origin.district.isNotEmpty() && place.district == origin.district -> 0.0
        place.city == origin.city -> 1.0
        relatedProvinces(place).any { it in relatedProvinces(origin) } -> 2.0
        else -> {
            val from = coordinatesOf(origin)
            val to = coordinatesOf(place)
            if (from == null || to == null) UNKNOWN_DISTANCE else 10.0 + distanceKm(from, to) / 1000.0
        }
    }

    /** Great-circle distance in kilometres between two (latitude, longitude) points. */
    fun distanceKm(from: Pair<Double, Double>, to: Pair<Double, Double>): Double {
        val dLat = Math.toRadians(to.first - from.first)
        val dLon = Math.toRadians(to.second - from.second)
        val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(from.first)) * cos(Math.toRadians(to.first)) * sin(dLon / 2).pow(2)
        return 2 * 6371.0 * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    /** Regional centres nearest to [place], excluding its own province's centre. */
    fun nearestCenters(place: Place, count: Int): List<String> {
        val origin = coordinatesOf(place) ?: return emptyList()
        val own = relatedProvinces(place).map { it.name }.toSet()
        return provinces
            .filter { it.name !in own && it.center != place.city }
            .map { it.center to distanceKm(origin, it.lat to it.lon) }
            .distinctBy { it.first }
            .sortedBy { it.second }
            .map { it.first }
            .take(count)
    }

    /** The place's own province, plus both Sofia provinces for the city of Sofia. */
    private fun relatedProvinces(place: Place): List<Province> =
        provinces.filter { it.name == place.province || (place.city.isNotEmpty() && it.center == place.city) }

    private fun provinceOfCenter(center: String): String =
        provinces.first { it.center == center }.name

    private fun coordinatesOf(place: Place): Pair<Double, Double>? =
        provinces.firstOrNull { it.name == place.province }?.let { it.lat to it.lon }

    private fun searchKey(raw: String): String =
        cleanLabel(raw).lowercase()
            .replace(SEPARATOR, " ")
            .replace(punctuationRegex, "")
            .replace(spaceRegex, " ")
            .trim()

    private fun matchScore(label: String, query: String): Int? {
        val cyrillic = searchKey(label)
        val forms = listOf(cyrillic, transliterate(cyrillic), transliterate(cyrillic, softSign = 'u'))
        return when {
            forms.any { it == query } -> 0
            forms.any { it.startsWith(query) } -> 1
            forms.any { form -> form.split(' ').any { it.startsWith(query) } } -> 2
            forms.any { it.contains(query) } -> 3
            else -> null
        }
    }

    private val latinLetters = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ж' to "zh", 'з' to "z",
        'и' to "i", 'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p",
        'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "ts", 'ч' to "ch",
        'ш' to "sh", 'щ' to "sht", 'ь' to "y", 'ю' to "yu", 'я' to "ya"
    )

    /**
     * Latin spelling following the Bulgarian transliteration rules, including "ия" → "ia" at
     * the end of a word (София → sofia). [softSign] is the letter used for "ъ" ("a" officially,
     * "u" in the common older spelling, as in "Turnovo").
     */
    fun transliterate(text: String, softSign: Char = 'a'): String =
        text.lowercase().split(' ').joinToString(" ") { word ->
            val body = if (word.endsWith("ия")) word.dropLast(2) else word
            val end = if (word.endsWith("ия")) "ia" else ""
            body.map { ch -> if (ch == 'ъ') softSign.toString() else latinLetters[ch] ?: ch.toString() }
                .joinToString("") + end
        }
}
