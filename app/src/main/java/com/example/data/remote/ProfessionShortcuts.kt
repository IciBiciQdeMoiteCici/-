package com.example.data.remote

/**
 * Shortcuts for professions that sit inside the existing categories, for example electricians
 * inside "Електрически инсталации и водопровод". Each one selects an existing category and a set
 * of its existing subcategories, so listings and Firestore data need no change.
 */
data class ProfessionShortcut(
    val id: String,
    val label: String,
    val category: ServiceCategory,
    val subcategories: Set<String>
)

object ProfessionShortcuts {

    val all: List<ProfessionShortcut> = listOf(
        ProfessionShortcut(
            id = "electrician",
            label = "Електротехник",
            category = ServiceCategory.PLUMBING_ELECTRIC,
            subcategories = setOf(
                "Авариен електротехник",
                "Изграждане на нова електрическа инсталация",
                "Подмяна на стара електрическа инсталация",
                "Монтаж и подмяна на електрически табла",
                "Монтаж на ключове и контакти",
                "Монтаж на полилеи и осветителни тела",
                "Монтаж на светодиодно скрито осветление",
                "Монтаж на дефектнотокови защити",
                "Смяна на автоматични предпазители",
                "Измерване на съпротивление и електрическа безопасност",
                "Окабеляване на офиси и магазини",
                "Смяна на главни захранващи кабели",
                "Ремонт на стълбищно осветление"
            )
        ),
        ProfessionShortcut(
            id = "plumber",
            label = "Водопроводчик",
            category = ServiceCategory.PLUMBING_ELECTRIC,
            subcategories = setOf(
                "Авариен водопроводчик",
                "Откриване на скрити течове с термокамера",
                "Подмяна на водопроводни щрангове",
                "Подмяна на канализационни тръби",
                "Отпушване на канали и сифони",
                "Машинно отпушване на канализация",
                "Монтаж на смесители и батерии",
                "Монтаж на мивки и шкафове за баня",
                "Монтаж на тоалетни чинии и моноблокове",
                "Монтаж на душ кабини и паравани",
                "Монтаж на бойлери",
                "Изграждане на нова водопроводна инсталация",
                "Водопроводни ремонти в мазета и дворове"
            )
        ),
        ProfessionShortcut(
            id = "heating",
            label = "Отопление",
            category = ServiceCategory.PLUMBING_ELECTRIC,
            subcategories = setOf(
                "Изграждане на парно отопление",
                "Монтаж и подмяна на радиатори",
                "Монтаж на термопомпи",
                "Монтаж на газови котли",
                "Монтаж на пелетни котли и камини",
                "Подово водно отопление",
                "Подово електрическо отопление",
                "Балансиране и обезвъздушаване на отопление"
            )
        ),
        ProfessionShortcut(
            id = "air_conditioning",
            label = "Климатици",
            category = ServiceCategory.REPAIRS_APPLIANCES,
            subcategories = setOf(
                "Монтаж на климатици",
                "Демонтаж и преместване на климатици",
                "Профилактика и почистване на климатици",
                "Зареждане на климатици с фреон",
                "Ремонт на домашни климатици",
                "Ремонт на мултисплит системи",
                "Ремонт на вентилационни системи"
            )
        ),
        ProfessionShortcut(
            id = "handyman",
            label = "Домашен майстор",
            category = ServiceCategory.REPAIRS_APPLIANCES,
            subcategories = setOf(
                "Услуги тип домашен майстор на час",
                "Монтаж на рафтове, огледала и картини",
                "Дребни дърводелски ремонти",
                "Монтаж на телевизор на стена",
                "Монтаж на корнизи и щори",
                "Регулиране и ремонт на дограма",
                "Изработка и монтаж на комарници"
            )
        ),
        ProfessionShortcut(
            id = "furniture_assembly",
            label = "Сглобяване на мебели",
            category = ServiceCategory.REPAIRS_APPLIANCES,
            subcategories = setOf(
                "Сглобяване на мебели",
                "Разглобяване и преместване на мебели",
                "Монтаж на кухненски шкафове и плотове",
                "Регулиране на кухненски вратички и панти"
            )
        ),
        ProfessionShortcut(
            id = "moving",
            label = "Преместване и хамали",
            category = ServiceCategory.AUTO_MOVING,
            subcategories = setOf(
                "Преместване на домове и апартаменти",
                "Преместване на офиси и фирми",
                "Превоз на мебели и едри товари",
                "Хамалски услуги и товаро-разтоварна дейност",
                "Професионално опаковане на багаж при преместване",
                "Транспорт с микробус в града",
                "Транспорт с микробус в цялата страна",
                "Транспорт с бордови камион и падащ борд",
                "Отдаване под наем на товарни бусове с шофьор"
            )
        ),
        ProfessionShortcut(
            id = "car_services",
            label = "Автоуслуги",
            category = ServiceCategory.AUTO_MOVING,
            subcategories = setOf(
                "Пътна помощ и репатриране на автомобили",
                "Смяна на гума на място при авария",
                "Мобилен автосервиз и компютърна диагностика",
                "Подмяна на масло и филтри на автомобил",
                "Смяна на спирачни накладки и дискове",
                "Автоелектрически ремонти и диагностика",
                "Ремонт на окачване и ходова част",
                "Пълнене и ремонт на автоклиматици",
                "Проверка на автомобил преди покупка",
                "Детайлно вътрешно пране на автосалон",
                "Машинно пастиране и полиране на автомобил"
            )
        ),
        ProfessionShortcut(
            id = "photo_video",
            label = "Фотография и видео",
            category = ServiceCategory.EVENTS_CATERING,
            subcategories = setOf(
                "Сватбена фотография",
                "Фотография на кръщене и семейни празници",
                "Фотография на фирмени събития и конференции",
                "Детски и семейни фотосесии",
                "Портретни и бизнес фотосесии",
                "Продуктова фотография за онлайн магазини",
                "Заснемане на недвижими имоти и хотели",
                "Видеозаснемане на сватби и тържества",
                "Въздушно видео и снимки с дрон"
            )
        ),
        ProfessionShortcut(
            id = "pets",
            label = "Домашни любимци",
            category = ServiceCategory.PETS,
            subcategories = setOf(
                "Разхождане на кучета",
                "Гледане на домашни любимци в дома на стопанина",
                "Подстригване и груминг на кучета",
                "Къпане и хигиена на домашни любимци"
            )
        ),
        ProfessionShortcut(
            id = "delivery_transport",
            label = "Доставка и транспорт",
            category = ServiceCategory.DELIVERY_TRANSPORT,
            subcategories = setOf(
                "Превоз и доставка на вещи в града",
                "Доставка на мебели и едри покупки от магазин",
                "Транспорт на мебели и домакинска техника",
                "Преместване на домове и апартаменти"
            )
        )
    )

    /** The shortcut whose exact selection is active, if any. */
    fun matching(category: ServiceCategory?, subcategories: Set<String>): ProfessionShortcut? =
        all.firstOrNull { it.category == category && it.subcategories == subcategories }
}
