package com.example.data.directory

import com.example.data.remote.ProfessionShortcut
import com.example.data.remote.ServiceCategory

/**
 * A profession the directory lists businesses under. Each one belongs to an existing
 * [ServiceCategory], so the directory adds no category values of its own.
 */
data class DirectoryProfession(
    /** Stored in the database. Never rename an id that is in use. */
    val id: String,
    val label: String,
    val category: ServiceCategory,
    /** Other words people type when they look for this profession. */
    val aliases: List<String>
)

object DirectoryProfessions {

    val all: List<DirectoryProfession> = listOf(
        DirectoryProfession("general_contractor", "Строителни фирми", ServiceCategory.CONSTRUCTION, listOf("строител", "строителство", "строеж")),
        DirectoryProfession("renovation", "Ремонти на жилища", ServiceCategory.CONSTRUCTION, listOf("ремонт на апартамент", "ремонт на баня")),
        DirectoryProfession("drywall", "Гипсокартон", ServiceCategory.CONSTRUCTION, listOf("гипсокартон", "сухо строителство")),
        DirectoryProfession("painter", "Бояджийски услуги", ServiceCategory.CONSTRUCTION, listOf("бояджия", "боядисване", "шпакловка")),
        DirectoryProfession("tiler", "Плочки и фаянс", ServiceCategory.CONSTRUCTION, listOf("плочкаджия", "теракот", "фаянс")),
        DirectoryProfession("roofer", "Покриви", ServiceCategory.CONSTRUCTION, listOf("покрив", "улуци", "тенекеджия")),
        DirectoryProfession("insulation", "Изолации и саниране", ServiceCategory.CONSTRUCTION, listOf("изолация", "хидроизолация", "топлоизолация", "саниране")),
        DirectoryProfession("flooring", "Подови настилки", ServiceCategory.CONSTRUCTION, listOf("паркет", "ламинат", "под")),
        DirectoryProfession("window_installation", "Дограма", ServiceCategory.CONSTRUCTION, listOf("прозорци", "врати", "пвц", "алуминиева дограма")),
        DirectoryProfession("carpenter", "Дърводелци", ServiceCategory.REPAIRS_APPLIANCES, listOf("дърводелец", "мебели по поръчка", "кухни")),
        DirectoryProfession("electrician", "Електротехници", ServiceCategory.PLUMBING_ELECTRIC, listOf("електротехник", "ел инсталация", "ток")),
        DirectoryProfession("plumber", "ВиК услуги", ServiceCategory.PLUMBING_ELECTRIC, listOf("водопроводчик", "водопровод", "канализация")),
        DirectoryProfession("heating", "Отопление", ServiceCategory.PLUMBING_ELECTRIC, listOf("парно", "котел", "радиатор", "термопомпа")),
        DirectoryProfession("air_conditioning", "Климатици", ServiceCategory.REPAIRS_APPLIANCES, listOf("климатик", "климатизация", "вентилация")),
        DirectoryProfession("solar", "Соларни и фотоволтаични системи", ServiceCategory.PLUMBING_ELECTRIC, listOf("фотоволтаици", "соларни панели")),
        DirectoryProfession("handyman", "Домашен майстор", ServiceCategory.REPAIRS_APPLIANCES, listOf("майстор", "дребни ремонти")),
        DirectoryProfession("furniture_assembly", "Сглобяване на мебели", ServiceCategory.REPAIRS_APPLIANCES, listOf("монтаж на мебели")),
        DirectoryProfession("locksmith", "Ключари", ServiceCategory.REPAIRS_APPLIANCES, listOf("ключар", "брави", "отключване")),
        DirectoryProfession("appliance_repair", "Ремонт на уреди", ServiceCategory.REPAIRS_APPLIANCES, listOf("ремонт на пералня", "ремонт на хладилник", "сервиз за битова техника")),
        DirectoryProfession("cleaning", "Почистване", ServiceCategory.HOME_CLEANING, listOf("чистач", "почистване на офиси", "пране на мебели")),
        DirectoryProfession("pest_control", "Дезинсекция и дератизация", ServiceCategory.HOME_CLEANING, listOf("дезинфекция", "хлебарки", "гризачи")),
        DirectoryProfession("moving", "Хамали и преместване", ServiceCategory.AUTO_MOVING, listOf("хамал", "пренасяне", "преместване")),
        DirectoryProfession("gardening", "Градинарство и озеленяване", ServiceCategory.GARDEN_LANDSCAPING, listOf("градинар", "косене", "поливни системи")),
        DirectoryProfession("mechanic", "Автосервизи и ГТП", ServiceCategory.AUTO_MOVING, listOf("автосервиз", "автомонтьор", "механик", "технически преглед", "ремонт на автомобили", "сервиз за коли")),
        DirectoryProfession("auto_electrician", "Автоелектрици", ServiceCategory.AUTO_MOVING, listOf("автоелектротехник", "акумулатор")),
        DirectoryProfession("tires", "Гуми и вулканизация", ServiceCategory.AUTO_MOVING, listOf("гума", "джанти", "вулканизатор")),
        DirectoryProfession("detailing", "Автодетайлинг", ServiceCategory.AUTO_MOVING, listOf("автомивка", "пастиране", "полиране")),
        DirectoryProfession("roadside_assistance", "Пътна помощ", ServiceCategory.AUTO_MOVING, listOf("репатрак", "репатриране", "пътна помощ")),
        DirectoryProfession("private_tutor", "Частни уроци", ServiceCategory.TUTORING, listOf("учител", "математика", "уроци")),
        DirectoryProfession("language_teacher", "Езикови школи и учители", ServiceCategory.TUTORING, listOf("английски", "немски", "езиков център")),
        DirectoryProfession("music_teacher", "Музикални школи и учители", ServiceCategory.TUTORING, listOf("пиано", "китара", "уроци по музика")),
        DirectoryProfession("training_centre", "Учебни центрове", ServiceCategory.TUTORING, listOf("курсове", "обучение", "квалификация")),
        DirectoryProfession("driving_school", "Автошколи", ServiceCategory.TUTORING, listOf("автошкола", "шофьорски курсове", "шофьорска книжка")),
        DirectoryProfession("programmer", "Софтуерна разработка", ServiceCategory.PROGRAMMING, listOf("програмист", "софтуер", "мобилни приложения")),
        DirectoryProfession("web_developer", "Уеб разработка", ServiceCategory.PROGRAMMING, listOf("уебсайт", "изработка на сайт", "онлайн магазин")),
        DirectoryProfession("it_support", "IT поддръжка", ServiceCategory.PROGRAMMING, listOf("компютърна поддръжка", "мрежи", "ит")),
        DirectoryProfession("computer_repair", "Ремонт на компютри", ServiceCategory.REPAIRS_APPLIANCES, listOf("компютърен сервиз", "ремонт на лаптоп", "ремонт на телефон")),
        DirectoryProfession("digital_marketing", "Дигитален маркетинг", ServiceCategory.MARKETING, listOf("реклама", "рекламна агенция", "seo")),
        DirectoryProfession("photographer", "Фотографи", ServiceCategory.EVENTS_CATERING, listOf("фотограф", "фотосесия", "снимки")),
        DirectoryProfession("videographer", "Видеозаснемане", ServiceCategory.EVENTS_CATERING, listOf("видеограф", "видео", "дрон")),
        DirectoryProfession("designer", "Графичен и интериорен дизайн", ServiceCategory.DESIGN, listOf("дизайнер", "интериор", "лого")),
        DirectoryProfession("translator", "Преводи", ServiceCategory.COPYWRITING, listOf("преводач", "превод", "легализация")),
        DirectoryProfession("hairdresser", "Фризьори", ServiceCategory.BEAUTY_WELLNESS, listOf("фризьор", "подстригване", "прическа")),
        DirectoryProfession("barber", "Бръснари", ServiceCategory.BEAUTY_WELLNESS, listOf("бръснар", "барбер")),
        DirectoryProfession("nail_technician", "Маникюр и педикюр", ServiceCategory.BEAUTY_WELLNESS, listOf("маникюрист", "нокти")),
        DirectoryProfession("beautician", "Козметични услуги", ServiceCategory.BEAUTY_WELLNESS, listOf("козметик", "козметика", "естетика")),
        DirectoryProfession("makeup_artist", "Грим", ServiceCategory.BEAUTY_WELLNESS, listOf("гримьор")),
        DirectoryProfession("massage_therapist", "Масажи", ServiceCategory.BEAUTY_WELLNESS, listOf("масажист", "масаж")),
        DirectoryProfession("events", "Организиране на събития", ServiceCategory.EVENTS_CATERING, listOf("агенция за събития", "сватба", "парти")),
        DirectoryProfession("catering", "Кетъринг", ServiceCategory.EVENTS_CATERING, listOf("храна за събития")),
        DirectoryProfession("transport", "Товарен транспорт", ServiceCategory.DELIVERY_TRANSPORT, listOf("спедиция", "карго", "логистика", "превоз", "доставка на вещи")),
        DirectoryProfession("pet_care", "Грижа за домашни любимци", ServiceCategory.PETS, listOf("груминг", "разхождане на кучета", "гледане на куче", "любимци"))
    )

    /** Shown first when no category is chosen. */
    private val popularIds = listOf(
        "electrician", "plumber", "air_conditioning", "mechanic", "general_contractor", "renovation",
        "cleaning", "heating", "locksmith", "transport"
    )

    private val index = all.associateBy { it.id }

    private val shortcutIds = mapOf(
        "car_services" to "mechanic",
        "photo_video" to "photographer",
        "pets" to "pet_care",
        "delivery_transport" to "transport"
    )

    val popular: List<DirectoryProfession> = popularIds.map { index.getValue(it) }

    fun byId(id: String): DirectoryProfession? = index[id]

    fun inCategory(category: ServiceCategory): List<DirectoryProfession> =
        all.filter { it.category == category }.sortedBy { it.label }

    /** The directory profession behind one of the marketplace's profession shortcuts. */
    fun forShortcut(shortcut: ProfessionShortcut): DirectoryProfession? =
        index[shortcutIds[shortcut.id] ?: shortcut.id]

    /**
     * Professions that [word] (already folded, see [DirectorySearch.fold]) names or starts to name.
     * Short words are ignored: "ав" could mean too many things.
     */
    fun matching(word: String): List<DirectoryProfession> {
        if (word.length < 3) return emptyList()
        return all.filter { profession -> searchWords.getValue(profession.id).any { it.startsWith(word) || word.isInflectionOf(it) } }
    }

    private val searchWords: Map<String, List<String>> by lazy {
        all.associate { p -> p.id to (listOf(p.label) + p.aliases).flatMap(DirectorySearch::words).filter { it.length >= 3 }.distinct() }
    }

    /** "климатиците" still finds "климатици": the same beginning, at most three letters longer. */
    private fun String.isInflectionOf(known: String): Boolean =
        known.length >= 5 && startsWith(known) && length - known.length <= 3
}
