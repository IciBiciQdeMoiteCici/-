package com.example.data.directory

/** What a source's terms allow, as read in the desk review. Not legal advice. */
enum class LicenceVerdict(val label: String) {
    SUITABLE("Подходящ"),
    SUITABLE_WITH_CONDITIONS("Подходящ при условия"),
    UNCLEAR_NEEDS_PERMISSION("Неясно — нужно разрешение"),
    NOT_SUITABLE("Неподходящ")
}

/** One data source and the review of its terms. */
data class DataSource(
    val id: String,
    val name: String,
    val url: String,
    val dataTypes: String,
    val licence: String,
    val permittedUse: String,
    /** The credit line shown next to data from this source. The licence notes say when it is required. */
    val attribution: String,
    val restrictions: String,
    val personalData: String,
    val verdict: LicenceVerdict,
    /** ISO date of the review. */
    val reviewedOn: String,
    val documents: List<String>,
    /**
     * True only after the app's owner has approved the source for import. The importer refuses
     * every other source, whatever its licence says.
     */
    val importApproved: Boolean = false
)

/**
 * The registry of data sources the directory may use, with the outcome of the terms review of
 * 14 December 2026. On 15 December 2026 the owner approved one outside source, Overture Maps, and
 * only for clear companies: name, service, city, website and landline. Adding a source means
 * adding an entry here and an adapter that turns its records into [DirectoryImportRecord]s;
 * nothing else in the app changes.
 */
object SourceRegistry {

    const val OWNER_SUBMITTED = "owner-submitted"
    const val WIKIDATA = "wikidata"
    const val COMMERCIAL_REGISTER = "bg-commercial-register"
    const val NSI_EKATTE = "nsi-ekatte"
    const val OPENSTREETMAP = "openstreetmap"
    const val OVERTURE_PLACES = "overture-places"
    const val FSQ_OS_PLACES = "foursquare-os-places"
    const val BUSINESS_WEBSITES = "business-websites"
    const val GOOGLE_PLACES = "google-places"
    const val OLX_BG = "olx-bg"
    const val ALO_BG = "alo-bg"
    const val BAZAR_BG = "bazar-bg"
    const val GOLDEN_PAGES_BG = "goldenpages-bg"

    private const val REVIEWED = "2026-12-14"

    val sources: List<DataSource> = listOf(
        DataSource(
            id = OWNER_SUBMITTED,
            name = "Данни, подадени от самата фирма",
            url = "",
            dataTypes = "Име, услуги, място, телефон, сайт, описание, снимки",
            licence = "Съгласие на фирмата при подаване или при заявяване на профила",
            permittedUse = "Показване в УслугиБГ, докато фирмата не поиска промяна или премахване",
            attribution = "Данните са подадени от фирмата",
            restrictions = "Само от потвърден собственик, след като модератор е проверил, че управлява фирмата",
            personalData = "Може да съдържа лични данни на едноличен търговец; основание: съгласие или договор",
            verdict = LicenceVerdict.SUITABLE,
            reviewedOn = REVIEWED,
            documents = emptyList(),
            importApproved = true
        ),
        DataSource(
            id = WIKIDATA,
            name = "Wikidata",
            url = "https://www.wikidata.org",
            dataTypes = "Структурирани данни за организации и места",
            licence = "CC0 1.0 (структурираните данни); снимките в Commons имат собствен лиценз",
            permittedUse = "Свободно, включително търговско",
            attribution = "Източник: Wikidata (CC0)",
            restrictions = "Лимити на услугата за заявки; за големи обеми — дъмпове; снимки само според лиценза на файла",
            personalData = "Правила за живи лица; данни на физически лица изискват отделна оценка по GDPR",
            verdict = LicenceVerdict.SUITABLE,
            reviewedOn = REVIEWED,
            documents = listOf(
                "https://www.wikidata.org/wiki/Wikidata:Licensing",
                "https://www.wikidata.org/wiki/Wikidata:Data_access",
                "https://www.wikidata.org/wiki/Wikidata:Living_people"
            )
        ),
        DataSource(
            id = COMMERCIAL_REGISTER,
            name = "Търговски регистър (Агенция по вписванията) — data.egov.bg",
            url = "https://data.egov.bg/organisation/dataset/2df0c2af-e769-4397-be33-fcbe269806f3",
            dataTypes = "Име, ЕИК, правна форма, седалище, предмет на дейност (без телефони)",
            licence = "CC0 за този набор от данни (лицензът е за всеки набор поотделно)",
            permittedUse = "Проверка на самоличността и седалището на фирма",
            attribution = "Източник: Агенция по вписванията, data.egov.bg (CC0)",
            restrictions = "Няма данни за контакт; ЕГН/ЛНЧ са заменени с хеш",
            personalData = "Имената на едноличните търговци и управителите са лични данни",
            verdict = LicenceVerdict.SUITABLE_WITH_CONDITIONS,
            reviewedOn = REVIEWED,
            documents = listOf(
                "https://data.egov.bg/usloviya-za-polzvane?section=3&item=3",
                "https://data.egov.bg/usloviya-za-polzvane?section=3&item=19"
            )
        ),
        DataSource(
            id = NSI_EKATTE,
            name = "НСИ — ЕКАТТЕ (класификатор на населените места)",
            url = "https://www.nsi.bg/nrnm/index.php/ekatte/index",
            dataTypes = "Области, общини, кметства и населени места с кодове",
            licence = "Лиценз на НСИ за ползване на статистическа информация, версия 2.0",
            permittedUse = "Използване, включително търговско, с посочване на източника",
            attribution = "Източник: НСИ, ЕКАТТЕ",
            restrictions = "Клаузата за „производни или сборни произведения“ трябва да се изясни писмено с НСИ",
            personalData = "Няма",
            verdict = LicenceVerdict.SUITABLE_WITH_CONDITIONS,
            reviewedOn = REVIEWED,
            documents = listOf(
                "https://www.nsi.bg/en/pages/license-to-use-statistical-information-produced-and-disseminated-by-the-national-statistical-institute-485"
            )
        ),
        DataSource(
            id = OPENSTREETMAP,
            name = "OpenStreetMap",
            url = "https://www.openstreetmap.org/copyright",
            dataTypes = "Обекти с име, адрес и понякога телефон и сайт, въведени от доброволци",
            licence = "ODbL 1.0",
            permittedUse = "Разрешено и търговско, но извлечената база с фирми става производна база под ODbL",
            attribution = "© OpenStreetMap contributors, ODbL",
            restrictions = "Share-alike може да обхване и собствените обяви, ако се смесват; публичните Overpass сървъри не са за приложения",
            personalData = "Лицензът не дава права по защита на данните; телефоните на еднолични търговци са лични данни",
            verdict = LicenceVerdict.SUITABLE_WITH_CONDITIONS,
            reviewedOn = REVIEWED,
            documents = listOf(
                "https://opendatacommons.org/licenses/odbl/1-0/",
                "https://osmfoundation.org/wiki/Licence/Attribution_Guidelines",
                "https://wiki.openstreetmap.org/wiki/Overpass_API"
            )
        ),
        DataSource(
            id = OVERTURE_PLACES,
            name = "Overture Maps — Places",
            url = "https://docs.overturemaps.org/guides/places/",
            dataTypes = "Име, категория, адрес, телефон, сайт, оценка на увереност (без снимки)",
            licence = "CDLA-Permissive-2.0 и Apache-2.0 (според източника на записа)",
            permittedUse = "Използване, промяна и споделяне, включително търговско",
            attribution = "Данни от Overture Maps Foundation и източниците ѝ (CDLA-Permissive-2.0, Apache-2.0)",
            restrictions = "Само ясни фирми (ООД, ЕООД, АД, ЕАД), чиято услуга личи от сайта или името им; да не се смесва с OSM",
            personalData = "Без физически лица и еднолични търговци, мобилни телефони, имейли, адреси и снимки",
            verdict = LicenceVerdict.SUITABLE_WITH_CONDITIONS,
            reviewedOn = "2026-12-15",
            documents = listOf("https://docs.overturemaps.org/attribution/", "https://cdla.dev/permissive-2-0/"),
            importApproved = true
        ),
        DataSource(
            id = FSQ_OS_PLACES,
            name = "Foursquare Open Source Places",
            url = "https://opensource.foursquare.com/os-places/",
            dataTypes = "Име, категория, адрес, телефон, сайт (без снимки)",
            licence = "Apache-2.0",
            permittedUse = "Търговско използване с лиценза и NOTICE файла",
            attribution = "Данни от Foursquare Open Source Places, © Foursquare Labs, Inc., Apache-2.0",
            restrictions = "Достъп само през портал с акаунт, Snowflake или Hugging Face със съгласие — условията не са прегледани",
            personalData = "Няма изявление; нужна е собствена проверка",
            verdict = LicenceVerdict.SUITABLE_WITH_CONDITIONS,
            reviewedOn = REVIEWED,
            documents = listOf("https://docs.foursquare.com/data-products/docs/", "https://www.apache.org/licenses/LICENSE-2.0")
        ),
        DataSource(
            id = BUSINESS_WEBSITES,
            name = "Официални сайтове на фирми",
            url = "",
            dataTypes = "Данни за контакт и услуги, публикувани от самата фирма",
            licence = "Различни за всеки сайт",
            permittedUse = "Само след проверка на условията на сайта и за предпочитане с потвърждение от фирмата",
            attribution = "Източник: сайтът на фирмата",
            restrictions = "Текстове и снимки не се копират без разрешение",
            personalData = "Мобилен номер на едноличен търговец може да е личен — не се публикува без основание",
            verdict = LicenceVerdict.UNCLEAR_NEEDS_PERMISSION,
            reviewedOn = REVIEWED,
            documents = emptyList()
        ),
        DataSource(
            id = GOOGLE_PLACES,
            name = "Google Maps Platform — Places",
            url = "https://cloud.google.com/terms/maps-platform/eea",
            dataTypes = "Данни за места, показвани на живо",
            licence = "Условия на Google Maps Platform за ЕИП",
            permittedUse = "Само показване на живо (Places UI Kit); съхранява се само place_id",
            attribution = "Google Maps",
            restrictions = "Забранено е събирането на имена, адреси и отзиви в собствена база",
            personalData = "—",
            verdict = LicenceVerdict.NOT_SUITABLE,
            reviewedOn = REVIEWED,
            documents = listOf(
                "https://cloud.google.com/terms/maps-platform/eea/maps-service-terms",
                "https://cloud.google.com/terms/maps-platform/eea-places-api-permitted-uses"
            )
        ),
        DataSource(
            id = OLX_BG,
            name = "OLX.bg",
            url = "https://help.olx.bg/olxbghelp/s/article/kA009000001vDdgCAE",
            dataTypes = "Обяви на потребители",
            licence = "Общи условия на OLX.bg",
            permittedUse = "Няма: събирането на данни за споделяне другаде е забранено",
            attribution = "—",
            restrictions = "Партньорското API управлява само собствени обяви и не чете чужди",
            personalData = "Обявите съдържат лични данни",
            verdict = LicenceVerdict.NOT_SUITABLE,
            reviewedOn = REVIEWED,
            documents = listOf("https://developer.olx.bg/docs/faq")
        ),
        DataSource(
            id = ALO_BG,
            name = "ALO.bg",
            url = "https://www.alo.bg/agreement.html",
            dataTypes = "Обяви на потребители",
            licence = "Условия за използване на ALO.bg",
            permittedUse = "Само връзки към обявите, без възпроизвеждане",
            attribution = "—",
            restrictions = "Автоматизираното извличане е забранено; права на производител на база данни",
            personalData = "Обявите съдържат лични данни",
            verdict = LicenceVerdict.NOT_SUITABLE,
            reviewedOn = REVIEWED,
            documents = listOf("https://www.alo.bg/agreement.html")
        ),
        DataSource(
            id = BAZAR_BG,
            name = "Bazar.bg",
            url = "https://bazar.bg/help/",
            dataTypes = "Обяви на потребители",
            licence = "Общи условия на Bazar.bg",
            permittedUse = "Не е предвидено; съдържанието е обявено за собственост на дружеството",
            attribution = "—",
            restrictions = "Копирането на снимки и текстове от чужди обяви е забранено; няма API за четене",
            personalData = "Обявите съдържат лични данни",
            verdict = LicenceVerdict.UNCLEAR_NEEDS_PERMISSION,
            reviewedOn = REVIEWED,
            documents = emptyList()
        ),
        DataSource(
            id = GOLDEN_PAGES_BG,
            name = "Златни страници (goldenpages.bg)",
            url = "https://www.goldenpages.bg/bg/page/-197",
            dataTypes = "Фирмен указател",
            licence = "Общи условия на goldenpages.bg",
            permittedUse = "Няма: изрично е забранено създаването на бази данни и указатели с търговска цел",
            attribution = "—",
            restrictions = "Забранено копиране, ръчно или автоматично",
            personalData = "—",
            verdict = LicenceVerdict.NOT_SUITABLE,
            reviewedOn = REVIEWED,
            documents = listOf("https://www.goldenpages.bg/bg/page/-196")
        )
    )

    fun byId(id: String): DataSource? = sources.firstOrNull { it.id == id }

    /** True when records from [id] may enter the directory. Everything else is refused. */
    fun canImport(id: String): Boolean {
        val source = byId(id) ?: return false
        return source.importApproved &&
            (source.verdict == LicenceVerdict.SUITABLE || source.verdict == LicenceVerdict.SUITABLE_WITH_CONDITIONS)
    }
}
