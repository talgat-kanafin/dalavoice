# DalaVoice — Полная инструкция запуска с Windows

## Что нужно установить (один раз)

1. **Node.js** — https://nodejs.org → скачай LTS версию → установи
2. **VS Code** — https://code.visualstudio.com → установи
3. **Git** — https://git-scm.com → установи
4. **EAS CLI** — после установки Node.js открой PowerShell и выполни:
   ```
   npm install -g eas-cli
   npm install -g expo-cli
   ```

---

## Шаг 1 — Открой проект

Распакуй архив `DalaVoice_ReactNative.zip` в любую папку, например `C:\Projects\DalaVoice`.
Открой VS Code → File → Open Folder → выбери эту папку.

---

## Шаг 2 — Установи зависимости

В VS Code открой Terminal → New Terminal, выполни:
```
npm install
```
Подожди ~2 минуты. Установятся все библиотеки.

---

## Шаг 3 — ОБЯЗАТЕЛЬНО: Замени API ключи

### Файл: `src/services/api.ts`
### Строка 8 — ElevenLabs ключ:

НАЙДИ эту строку:
```
const EL_KEY = 'REPLACE_WITH_NEW_ELEVENLABS_KEY';
```
ЗАМЕНИ на свой новый ключ (после ротации):
```
const EL_KEY = 'sk_твой_новый_ключ_сюда';
```

### Строка 10 — DeepL ключ:

НАЙДИ:
```
const DEEPL_KEY = 'REPLACE_WITH_NEW_DEEPL_KEY';
```
ЗАМЕНИ:
```
const DEEPL_KEY = 'твой_новый_deepl_ключ:fx';
```

---

## Шаг 4 — Настрой EAS Build (сборка в облаке)

В терминале:
```
eas login
```
Войди с аккаунтом Expo (создай на https://expo.dev если нет — бесплатно).

```
eas build:configure
```
Ответь на вопросы:
- Platform: iOS
- Нажми Enter на остальных вопросах (оставь дефолт)

---

## Шаг 5 — Заполни eas.json

### Файл: `eas.json`
### Строки 20–23:

НАЙДИ:
```json
"appleId": "REPLACE_WITH_YOUR_APPLE_ID_EMAIL",
"ascAppId": "REPLACE_WITH_APP_STORE_CONNECT_APP_ID",
"appleTeamId": "REPLACE_WITH_YOUR_TEAM_ID"
```

ЗАМЕНИ:
- `appleId` — твой Apple ID (email аккаунта Apple Developer)
- `ascAppId` — ID приложения в App Store Connect (appstoreconnect.apple.com → Apps → твоё приложение → General → Apple ID)
- `appleTeamId` — developer.apple.com → Account → Membership → Team ID

---

## Шаг 6 — Добавь иконку приложения

Скопируй файлы в папку `assets/`:
- `ic_launcher_foreground.png` → переименуй в `icon.png` (1024×1024 px)
- Создай `splash.png` (2048×2048 px, фон #0F0F0F с логотипом по центру)
- Создай `adaptive-icon.png` (1024×1024 px, то же что icon.png)

---

## Шаг 7 — Тестирование на iPhone (без сборки)

Установи **Expo Go** на iPhone (App Store → "Expo Go", бесплатно).

В терминале:
```
npx expo start
```
Откроется QR-код в терминале. Сканируй его камерой iPhone → откроется в Expo Go.

> ⚠️ Ограничение Expo Go: Share Extension не работает в Expo Go.
> Для тестирования используй кнопку "Import from Photos".

---

## Шаг 8 — Сборка .ipa файла (реальное iOS-приложение)

```
eas build --platform ios --profile preview
```

EAS Build:
1. Загружает твой код на серверы Expo
2. Собирает приложение на Mac в облаке
3. Возвращает ссылку на `.ipa` файл

Первая сборка занимает ~15–30 минут.
Бесплатный план: 30 сборок в месяц.

После сборки EAS выдаст QR-код — сканируй с iPhone для установки.

---

## Шаг 9 — Публикация в App Store

```
eas build --platform ios --profile production
eas submit --platform ios
```

Перед этим нужно:
1. Создать приложение на appstoreconnect.apple.com
2. Bundle ID должен совпадать: `com.dalavoice.app`
3. Заполнить метаданные в App Store Connect

---

## Итоговый порядок действий (кратко)

```
npm install
→ заменить ключи в src/services/api.ts (строки 8 и 10)
→ заменить данные в eas.json (строки 20-23)
→ добавить иконку в assets/icon.png
→ eas login
→ npx expo start          ← тест на телефоне
→ eas build --platform ios --profile preview  ← сборка .ipa
```

---

## Структура проекта

```
DalaVoice/
├── app/
│   ├── _layout.tsx              ← Root, управляет онбордингом
│   ├── onboarding.tsx           ← 5 экранов онбординга
│   └── (tabs)/
│       ├── _layout.tsx          ← Tab bar
│       ├── index.tsx            ← Home
│       ├── capture.tsx          ← Capture (главный экран)
│       ├── library.tsx          ← Library
│       ├── account.tsx          ← Account / Settings
│       └── shorts.tsx           ← Shorts (coming soon)
├── src/
│   ├── services/
│   │   ├── api.ts               ← ⚠️ СЮДА ВВОДИ КЛЮЧИ (строки 8, 10)
│   │   └── usePipeline.ts       ← Весь pipeline: detect→OCR→translate→speak
│   ├── store/
│   │   └── useAppStore.ts       ← Глобальный стейт (Zustand + MMKV)
│   ├── components/
│   │   └── ui.tsx               ← Переиспользуемые компоненты
│   └── theme/
│       └── index.ts             ← Цвета, отступы, типографика
├── assets/                      ← ⚠️ СЮДА ПОЛОЖИ ИКОНКУ (icon.png)
├── app.json                     ← Конфиг Expo
├── eas.json                     ← ⚠️ СЮДА ВВОДИ APPLE ID ДАННЫЕ (строки 20-23)
└── package.json
```

---

## Важные ограничения

**Share Extension** — в React Native/Expo доступна через `react-native-share-extension`
(требует Expo Dev Client, не работает в Expo Go).
Текущая версия: пользователь импортирует скриншот через Photos.

**OCR** — в текущей версии зависит от Railway backend (`/detect-bubbles`).
Если Railway вернёт только координаты (без текста) — нужно добавить `/ocr` эндпоинт на сервер.
Apple Vision framework доступен только в нативном Swift — в RN его нет.

**RevenueCat** — кнопка Upgrade подключена, но логика покупки требует:
```
npm install react-native-purchases
```
И добавить Public SDK Key из RevenueCat Dashboard.
