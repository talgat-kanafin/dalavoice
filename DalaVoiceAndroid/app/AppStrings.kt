package com.Dalavoice.app

object AppStrings {

    var isEnglish = true

    // ── Общие ──
    val appName get() = if (isEnglish) "DalaVoice" else "DalaVoice"
    val comingSoon get() = if (isEnglish) "Coming Soon" else "Скоро"

    // ── Главная ──
    val homeTitle get() = if (isEnglish) "DalaVoice" else "DalaVoice"
    val homeSubtitle get() = if (isEnglish)
        "Real-time manga & book voiceover with translation"
    else
        "Озвучка манги и книг с переводом в реальном времени"
    val howToUse get() = if (isEnglish) "How to use:" else "Как пользоваться:"
    val step1 get() = if (isEnglish) "1. Go to Capture tab" else "1. Перейди на вкладку Захват"
    val step2 get() = if (isEnglish) "2. Allow screen capture" else "2. Разреши захват экрана"
    val step3 get() = if (isEnglish) "3. Launch floating buttons" else "3. Запусти плавающие кнопки"
    val step4 get() = if (isEnglish) "4. Open manga and tap 📷" else "4. Открой мангу и нажми 📷"
    val step5 get() = if (isEnglish) "5. Select text area" else "5. Выдели область с текстом"
    val step6 get() = if (isEnglish) "6. Tap ▶ — enjoy!" else "6. Нажми ▶ — наслаждайся!"

    // ── Шортсы ──
    val shortsTitle get() = if (isEnglish) "Shorts" else "Шортсы"
    val shortsSubtitle get() = if (isEnglish)
        "Shorts coming in the next update"
    else
        "Шортсы появятся в ближайшем обновлении"

    // ── Захват ──
    val captureTitle get() = if (isEnglish) "Screen Capture" else "Захват экрана"
    val captureSubtitle get() = if (isEnglish)
        "Follow the steps in order"
    else
        "Следуй шагам по порядку"
    val step1Title get() = if (isEnglish) "Allow screen capture" else "Разреши захват экрана"
    val step1Btn get() = if (isEnglish) "Start screen capture" else "Начать захват экрана"
    val step1Done get() = if (isEnglish) "✓ Permission granted" else "✓ Разрешение получено"
    val step2Title get() = if (isEnglish) "Launch floating buttons" else "Запусти плавающие кнопки"
    val step2Btn get() = if (isEnglish) "Show control buttons" else "Показать кнопки управления"
    val step2Done get() = if (isEnglish) "✓ Buttons launched" else "✓ Кнопки запущены"
    val step3Title get() = if (isEnglish)
        "Open manga and use buttons"
    else
        "Открой мангу и используй кнопки"
    val selectArea get() = if (isEnglish) "Select capture area" else "Выбрать область захвата"
    val startVoice get() = if (isEnglish) "Start voiceover with translation" else "Запустить озвучку с переводом"
    val stopVoice get() = if (isEnglish) "Stop voiceover" else "Остановить озвучку"
    val stopAll get() = if (isEnglish) "Stop Everything" else "Остановить всё"
    val showGuide get() = if (isEnglish) "Show guide" else "Показать инструкцию"

    // ── Онбординг ──
    val onboardingNext get() = if (isEnglish) "Next →" else "Далее →"
    val onboardingStart get() = if (isEnglish) "Get Started!" else "Начать!"
    val onboardingBack get() = if (isEnglish) "← Back" else "← Назад"
    val onboardingSkip get() = if (isEnglish) "Skip" else "Пропустить"

    val onboardingPages get() = if (isEnglish) listOf(
        Triple("Welcome to DalaVoice! 🎉",
            "The app voices Manga and comics with real-time translation directly from your phone screen.",
            "📖"),
        Triple(
            if (isEnglish) "Screen Capture" else "Захват экрана",
            if (isEnglish)
                "The app needs screen access to read Manga text.\n\n⚠️ On Android 14+: choose 'A single app' → select your browser or Manga app → it will switch to that app automatically. Then return here and tap 'Show control buttons'."
            else
                "Приложению нужен доступ к экрану.\n\n⚠️ На Android 14+: выбери 'Одно приложение' → выбери браузер или приложение с мангой → оно автоматически переключится. Затем вернись сюда и нажми 'Показать кнопки'.",
            "📱"
        ),
        Triple("Floating Buttons",
            "Three buttons will float over all apps:\n📷 — select area\n▶ — start voiceover\n■ — stop",
            "🎮"),
        Triple("Area Selection",
            "Tap 📷 and draw a frame around the Manga text. The app will only translate and voice that area.",
            "✏️"),
        Triple("Ready!",
            "Go to the Account tab to choose Manga language, translation language and voice.",
            "🚀"),
    ) else listOf(
        Triple("Добро пожаловать в DalaVoice! 🎉",
            "Приложение озвучивает мангу и комиксы с переводом в реальном времени прямо с экрана твоего телефона.",
            "📖"),
        Triple("Захват экрана",
            "Приложению нужен доступ к экрану чтобы читать текст из манги. Мы не записываем и не передаём твои данные третьим лицам.",
            "📱"),
        Triple("Плавающие кнопки",
            "Три кнопки будут висеть поверх всех приложений:\n📷 — выбрать область\n▶ — начать озвучку\n■ — остановить",
            "🎮"),
        Triple("Выбор области",
            "Нажми 📷 и нарисуй пальцем рамку вокруг текста манги. Приложение будет переводить и озвучивать только эту область.",
            "✏️"),
        Triple("Готово!",
            "Перейди на вкладку Аккаунт чтобы выбрать язык манги, язык перевода и голос озвучки.",
            "🚀"),
    )

    // ── Библиотека ──
    val libraryTitle get() = if (isEnglish) "Library" else "Библиотека"
    val libraryEmpty get() = if (isEnglish) "Library is empty" else "Библиотека пуста"
    val libraryEmptyHint get() = if (isEnglish)
        "Tap 🔍 to search with AI or + to add manually"
    else
        "Нажми 🔍 для поиска через ИИ или + для добавления вручную"
    val findMangaBtn get() = if (isEnglish) "Find Manga with AI" else "Найти мангу через ИИ"
    val addTitle get() = if (isEnglish) "Add Title" else "Добавить тайтл"
    val MangaName get() = if (isEnglish) "Manga name" else "Название манги"
    val urlOptional get() = if (isEnglish) "URL (optional)" else "Ссылка (необязательно)"
    val add get() = if (isEnglish) "Add" else "Добавить"
    val cancel get() = if (isEnglish) "Cancel" else "Отмена"
    val findMangaTitle get() = if (isEnglish) "🔍 Find Manga with AI" else "🔍 Найти мангу через ИИ"
    val MangaNameAny get() = if (isEnglish)
        "Manga name (any language)"
    else
        "Название манги (любой язык)"
    val searching get() = if (isEnglish) "Searching..." else "Поиск..."
    val notFound get() = if (isEnglish) "Manga not found" else "Манга не найдена"
    val sources get() = if (isEnglish) "Sources:" else "Источники:"
    val free get() = if (isEnglish) "Free" else "Бесплатно"
    val paid get() = if (isEnglish) "Paid" else "Платно"
    val original get() = if (isEnglish) "🌟 Original" else "🌟 Оригинал"
    val international get() = if (isEnglish) "🌐 International" else "🌐 Международный"
    val addedToLibrary get() = if (isEnglish) "Added to library!" else "Добавлено в библиотеку!"
    val search get() = if (isEnglish) "Search" else "Найти"

    // ── Аккаунт ──
    val accountTitle get() = if (isEnglish) "Account" else "Аккаунт"
    val tariff get() = if (isEnglish) "Plan" else "Тариф"
    val pilotPeriod get() = if (isEnglish) "Pilot Period" else "Пилотный период"
    val freeLabel get() = if (isEnglish) "Free" else "Бесплатно"
    val charsPerMonth get() = if (isEnglish)
        "1,000,000 characters per month"
    else
        "1 000 000 символов в месяц"
    val sourceLanguage get() = if (isEnglish) "Source Language" else "Язык оригинала"
    val targetLanguage get() = if (isEnglish) "Translation Language" else "Язык перевода"
    val voiceTitle get() = if (isEnglish) "Voiceover" else "Голос озвучки"
    val deeplKey get() = if (isEnglish) "DeepL API Key" else "API ключ DeepL"
    val deeplHint get() = if (isEnglish)
        "Enter your key for personal limit"
    else
        "Вставь свой ключ для личного лимита"
    val yourDeeplKey get() = if (isEnglish) "Your DeepL key" else "Твой ключ DeepL"
    val saveKey get() = if (isEnglish) "Save Key" else "Сохранить ключ"
    val keySaved get() = if (isEnglish) "Key saved!" else "Ключ сохранён!"
    val interfaceLanguage get() = if (isEnglish) "Interface Language" else "Язык интерфейса"

    // ── Языки ──
    val sourceLanguages get() = if (isEnglish) listOf(
        Pair("en", "English"),
        Pair("ja", "Japanese"),
        Pair("ko", "Korean"),
        Pair("zh", "Chinese"),
        Pair("auto", "Auto"),
    ) else listOf(
        Pair("en", "Английский"),
        Pair("ja", "Японский"),
        Pair("ko", "Корейский"),
        Pair("zh", "Китайский"),
        Pair("auto", "Авто"),
    )

    val targetLanguages get() = if (isEnglish) listOf(
        Pair("RU", "Russian"),
        Pair("EN", "English"),
        Pair("ES", "Spanish"),
        Pair("PT", "Portuguese"),
        Pair("DE", "German"),
        Pair("FR", "French"),
        Pair("ID", "Indonesian"),
        Pair("TH", "Thai"),
    ) else listOf(
        Pair("RU", "Русский"),
        Pair("EN", "Английский"),
        Pair("ES", "Испанский"),
        Pair("PT", "Португальский"),
        Pair("DE", "Немецкий"),
        Pair("FR", "Французский"),
        Pair("ID", "Индонезийский"),
        Pair("TH", "Тайский"),
    )
}