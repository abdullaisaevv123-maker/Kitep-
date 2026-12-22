package com.example.data

/**
 * Refreshed, modern Book Library academy modules strictly localized per language.
 * Keeps Russian and Uzbek free of Kyrgyz text leaks when the user switches languages.
 */
object BookLibraryThemes {
    fun chaptersForLanguage(
        language: AppLanguage,
        rawKyChapters: List<BookChapter>
    ): List<BookChapter> = when (language) {
        AppLanguage.KY -> rawKyChapters.map { ch ->
            when (ch.id) {
                "intro" -> ch.copy(title = "Башталыш", subtitle = "Система, максат жана негизги багыт")
                "ch1" -> ch.copy(title = "01 • Энергия", subtitle = "Гормоналдык баланс жана сергектик")
                "ch2" -> ch.copy(title = "02 • Ритм", subtitle = "Өзүн-өзү башкаруу жана туруктуулук")
                "ch3" -> ch.copy(title = "03 • Тынчтык", subtitle = "Стресс, дем алуу жана психология")
                "ch4" -> ch.copy(title = "04 • Рацион", subtitle = "Тамактануу, витаминдер жана уйку")
                "ch5" -> ch.copy(title = "05 • Практика", subtitle = "Күнүмдүк кадамдар жана режим")
                "ch6" -> ch.copy(title = "06 • Ден соолук", subtitle = "Алдын алуу жана коопсуздук эрежелери")
                "ch7" -> ch.copy(title = "07 • Ишеним", subtitle = "Мамилелер жана коммуникация")
                "ch8" -> ch.copy(title = "08 • Жыйынтык", subtitle = "Узак мөөнөттүү план жана көзөмөл")
                else -> ch
            }
        }

        AppLanguage.RU -> listOf(
            BookChapter(
                id = "ru_mod_1",
                order = 1,
                title = "01 • Фундамент",
                subtitle = "Режим, восстановление и энергия",
                pageRange = "Модуль 1",
                readMinutes = 4,
                blocks = listOf(
                    BookBlock.Heading("Основа системного прогресса"),
                    BookBlock.Paragraph("Любая оздоровительная программа строится на трёх опорах: регулярность, достаточный сон (7–9 часов) и спокойное постепенное увеличение нагрузки. Спешка и чрезмерное усилие мешают восстановлению."),
                    BookBlock.Paragraph("Начните с базового графика 3 раза в неделю и обязательно оставляйте дни отдыха. Фиксируйте самочувствие, а не только цифры.")
                )
            ),
            BookChapter(
                id = "ru_mod_2",
                order = 2,
                title = "02 • Дыхание и фокус",
                subtitle = "Техника 4-7-8 и снятие напряжения",
                pageRange = "Модуль 2",
                readMinutes = 3,
                blocks = listOf(
                    BookBlock.Heading("Как дыхание влияет на тонус"),
                    BookBlock.Paragraph("Спокойный ритм дыхания снижает уровень стресса и улучшает концентрацию. Практика 4-7-8 занимает всего 2–3 минуты: 4 секунды вдох через нос, 7 секунд мягкая задержка и 8 секунд плавный выдох."),
                    BookBlock.Paragraph("Выполняйте её вечером перед сном или перед началом тренировочной сессии.")
                )
            ),
            BookChapter(
                id = "ru_mod_3",
                order = 3,
                title = "03 • Питание и вода",
                subtitle = "Рацион для выносливости и восстановления",
                pageRange = "Модуль 3",
                readMinutes = 4,
                blocks = listOf(
                    BookBlock.Heading("Ежедневные привычки питания"),
                    BookBlock.Paragraph("Старайтесь сокращать лишний сахар, фастфуд и сладкие напитки. Основу рациона должны составлять белок, овощи, орехи, полезные жиры и достаточное количество чистой воды."),
                    BookBlock.Paragraph("Регулярность важнее жёстких ограничений: устойчивые привычки дают долгосрочный результат.")
                )
            ),
            BookChapter(
                id = "ru_mod_4",
                order = 4,
                title = "04 • Безопасность",
                subtitle = "Когда нужно сделать паузу",
                pageRange = "Модуль 4",
                readMinutes = 3,
                blocks = listOf(
                    BookBlock.Heading("Главные правила безопасности"),
                    BookBlock.Paragraph("Никогда не работайте через боль, онемение или дискомфорт. При любых необычных симптомах остановите практику и обратитесь к врачу."),
                    BookBlock.Paragraph("Для дополнительных иллюстрированных материалов откройте раздел «Онлайн PDF-книги» — туда главный аккаунт добавляет полные издания строго на русском языке.")
                )
            )
        )

        AppLanguage.UZ -> listOf(
            BookChapter(
                id = "uz_mod_1",
                order = 1,
                title = "01 • Poydevor",
                subtitle = "Rejim, tiklanish va quvvat",
                pageRange = "1-modul",
                readMinutes = 4,
                blocks = listOf(
                    BookBlock.Heading("Tizimli natijaning asosi"),
                    BookBlock.Paragraph("Har qanday sog'lomlashtirish dasturi uch tayanchga asoslanadi: muntazamlik, yetarli uyqu (7–9 soat) va yuklamani asta-sekin oshirish. Shoshilish tiklanishga xalaqit beradi."),
                    BookBlock.Paragraph("Haftasiga 3 kunlik oddiy jadvaldan boshlang va dam olish kunlarini albatta saqlang.")
                )
            ),
            BookChapter(
                id = "uz_mod_2",
                order = 2,
                title = "02 • Nafas va diqqat",
                subtitle = "4-7-8 texnikasi va stressni kamaytirish",
                pageRange = "2-modul",
                readMinutes = 3,
                blocks = listOf(
                    BookBlock.Heading("Tinch nafasning ahamiyati"),
                    BookBlock.Paragraph("Tinch nafas ritmi zo'riqishni kamaytiradi va diqqatni jamlaydi. 4-7-8 mashqi: 4 soniya burundan nafas oling, 7 soniya ushlab turing va 8 soniya og'izdan asta chiqaring."),
                    BookBlock.Paragraph("Bu mashqni kechqurun uyqudan oldin yoki mashg'ulot boshida bajarish qulay.")
                )
            ),
            BookChapter(
                id = "uz_mod_3",
                order = 3,
                title = "03 • Ovqatlanish va suv",
                subtitle = "Chidamlilik va tiklanish uchun ratsion",
                pageRange = "3-modul",
                readMinutes = 4,
                blocks = listOf(
                    BookBlock.Heading("Kundalik sog'lom odatlar"),
                    BookBlock.Paragraph("Ortiqcha shakar, tez tayyor ovqatlar va gazli ichimliklarni kamaytiring. Ratsion asosida oqsil, sabzavotlar, yong'oqlar, foydali yog'lar va toza suv bo'lsin."),
                    BookBlock.Paragraph("Qattiq cheklovdan ko'ra barqaror odatlar uzoq muddatli foyda beradi.")
                )
            ),
            BookChapter(
                id = "uz_mod_4",
                order = 4,
                title = "04 • Xavfsizlik",
                subtitle = "Qachon tanaffus qilish kerak",
                pageRange = "4-modul",
                readMinutes = 3,
                blocks = listOf(
                    BookBlock.Heading("Asosiy xavfsizlik qoidalari"),
                    BookBlock.Paragraph("Hech qachon og'riq, uvishish yoki noqulaylik bilan davom etmang. G'ayritabiiy belgi sezilsa darhol to'xtang va shifokorga murojaat qiling."),
                    BookBlock.Paragraph("To'liq rasmli kitoblarni «Onlayn PDF kitoblar» bo'limida o'qing — u yerga bosh akkaunt faqat o'zbek tilidagi nashrlarni yuklaydi.")
                )
            )
        )
    }
}
