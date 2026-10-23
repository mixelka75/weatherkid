<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.png">
    <img src="docs/logo-light.png" alt="WeatherKid" width="420">
  </picture>
</p>

<p align="center"><b>Умный помощник по выбору детской одежды</b><br>
Каждое утро отвечает на вопрос «что надеть на ребёнка?» комплектом из его собственных вещей — и объясняет, почему выбрана каждая.</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="Тесты" src="https://img.shields.io/badge/unit--тесты-23%20passed-1E9E68">
</p>

<p align="center"><img src="docs/banner.jpg" alt="Экраны WeatherKid"></p>

<p align="center"><a href="https://mixelka75.github.io/weatherkid-landing/"><b>Сайт проекта</b></a> — интерактивный подбор комплекта по погоде и APK для скачивания (<a href="https://github.com/mixelka75/weatherkid-landing">исходники</a>)</p>

Курсовая работа: проектирование нативного Android-приложения на Kotlin, Jetpack Compose и Material 3. Стек: MVVM + UDF, Hilt, Room, DataStore, WorkManager, Glance, Retrofit + kotlinx.serialization, Coil.

## Экраны

<table>
  <tr>
    <td align="center" width="25%"><img src="docs/screens/01-onboarding.png"><br><sub>Онбординг</sub></td>
    <td align="center" width="25%"><img src="docs/screens/02-child.png"><br><sub>Профиль ребёнка</sub></td>
    <td align="center" width="25%"><img src="docs/screens/03-city.png"><br><sub>Город</sub></td>
    <td align="center" width="25%"><img src="docs/screens/04-today.png"><br><sub>«Сегодня»: погода и комплект</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/05-route.png"><br><sub>Погода на маршруте</sub></td>
    <td align="center"><img src="docs/screens/06-outfit.png"><br><sub>Комплект и причины замен</sub></td>
    <td align="center"><img src="docs/screens/07-checklist.png"><br><sub>Чек-лист сборов</sub></td>
    <td align="center"><img src="docs/screens/08-replace.png"><br><sub>Замена вещи</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/09-wardrobe.png"><br><sub>Гардероб</sub></td>
    <td align="center"><img src="docs/screens/10-item.png"><br><sub>Карточка вещи</sub></td>
    <td align="center"><img src="docs/screens/11-tomorrow.png"><br><sub>«Завтра»: вечерняя подготовка</sub></td>
    <td align="center"><img src="docs/screens/12-feedback.png"><br><sub>«Как было?»</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/13-hourly.png"><br><sub>Почасовой прогноз</sub></td>
    <td align="center"><img src="docs/screens/14-profile.png"><br><sub>Профиль и настройки</sub></td>
    <td align="center"><img src="docs/screens/15-dark.png"><br><sub>Тёмная тема</sub></td>
    <td align="center"><img src="docs/screens/16-widget.png"><br><sub>Виджет 4×2</sub></td>
  </tr>
</table>

## Запуск

1. Открыть папку проекта в Android Studio (2026.2 или новее) и дождаться синхронизации Gradle.
2. Запустить конфигурацию `app` на эмуляторе или телефоне с Android 8.0+ (API 26).

Из терминала:

```bash
./gradlew :app:assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest      # unit-тесты алгоритма
```

Для защиты курсовой удобно включить **Профиль → Для демонстрации → Сценарий погоды**: мороз, холод с ветром, дождь, свежо, жара. Прогноз подменяется синтетическим, в шапке появляется пометка «демо». Там же есть кнопка «Заполнить гардероб примером» (18 вещей с историей ношения).

## Что реализовано из курсовой

| Раздел курсовой | Где в коде |
|---|---|
| 2.2, функция 1. Умное обновление комплекта | [OutfitDiffCalculator.kt](app/src/main/java/com/weatherkid/app/domain/engine/OutfitDiffCalculator.kt), фоновая проверка каждые 3 часа в [Workers.kt](app/src/main/java/com/weatherkid/app/work/Workers.kt) |
| Функция 2. Обучение на обратной связи | [ComfortProfileCalculator.kt](app/src/main/java/com/weatherkid/app/domain/engine/ComfortProfileCalculator.kt): затухание оценок, похожесть погоды, уточнения «мёрзли руки» |
| Функция 3. Умный выбор из гардероба, ротация | `score` / `pick` в [RecommendationEngine.kt](app/src/main/java/com/weatherkid/app/domain/engine/RecommendationEngine.kt) |
| Функция 4. Одежда с учётом маршрута | [WeatherAssessor.kt](app/src/main/java/com/weatherkid/app/domain/engine/WeatherAssessor.kt): утро / день / вечер, худшая точка |
| Функция 5. Подготовка к завтрашнему дню и чек-лист | [TomorrowScreen.kt](app/src/main/java/com/weatherkid/app/ui/tomorrow/TomorrowScreen.kt), чек-лист в [OutfitScreen.kt](app/src/main/java/com/weatherkid/app/ui/outfit/OutfitScreen.kt) |
| Функция 6. Подбор только из доступных вещей | статусы «на месте / в стирке / в саду / убрана», пакетная смена статуса в гардеробе |
| Функция 7. Объяснение рекомендаций | каждое правило оставляет `Reason`; раскрывается по нажатию на вещь |
| 3.3. Экраны 1–10 | `ui/` — онбординг, «Сегодня», комплект, гардероб, вещь, «Завтра», «Как было?», профиль, почасовой прогноз |
| 3.5. Уведомления и виджет | три канала в [Notifications.kt](app/src/main/java/com/weatherkid/app/work/Notifications.kt), виджет 4×2 в [WeatherKidWidget.kt](app/src/main/java/com/weatherkid/app/widget/WeatherKidWidget.kt) |
| 4.4. Приватность | всё хранится локально (Room + внутренняя память для фото); удаление профиля удаляет гардероб, фото и оценки |
| 5. Монетизация | экран Premium с таблицей «бесплатно / Premium»; лимиты 1 ребёнок и 30 вещей |

## Архитектура

```
app/src/main/java/com/weatherkid/app/
├── domain/              чистый Kotlin, без Android
│   ├── model/           ClothingItem, ChildProfile, WeatherSnapshot, Recommendation…
│   ├── engine/          алгоритм рекомендаций (покрыт unit-тестами)
│   ├── repository/      интерфейсы репозиториев
│   └── usecase/         OutfitPlanner — связывает алгоритм с данными
├── data/
│   ├── local/           Room: дети, вещи, история ношения, комплекты, оценки, кэш прогноза
│   ├── remote/          Open-Meteo: прогноз и поиск города
│   ├── repository/      реализации репозиториев, DataStore-настройки, демо-погода
│   └── device/          геолокация, импорт фото
├── ui/                  Compose-экраны + ViewModel (StateFlow), дизайн-система
├── work/                WorkManager-задачи и уведомления
├── widget/              виджет на Glance
└── di/                  модули Hilt
```

Поток данных однонаправленный: репозитории отдают `Flow`, `OutfitPlanner` собирает из них рекомендацию, ViewModel превращает её в `UiState`, экран только рисует состояние и отправляет события.

## Алгоритм рекомендаций

1. **Погода на маршруте.** Берём почасовой прогноз в моменты выхода, обеда и возвращения. «Ощущаемая» температура считается с поправкой на ветер на высоте роста ребёнка и сырость. Комплект рассчитывается по худшей точке.
2. **Персонализация.** К ней прибавляется сдвиг: термопрофиль (±2 °C), возраст, как ребёнок гуляет (коляска, спокойно, активно) и выученная по оценкам поправка ΔT.
3. **Слои.** По итоговой температуре правила выбирают нужные слои и категории, ветер требует ветрозащиты, осадки — непромокаемости.
4. **Конкретные вещи.** Для каждого слоя выбирается доступная вещь с наименьшим штрафом несоответствия. Среди почти равных берётся та, что дольше не надевали (ротация).
5. **Полнота.** Если подходящей вещи нет, появляется честное предупреждение «Нет непромокаемой обуви» и предложение вернуть вещь из стирки.
6. **Объяснения и вердикт.** Сработавшие правила превращаются в текст, например «К вечеру морозно и ветрено: комбинезон + кофта».
7. **Обновление.** Свежий расчёт сверяется с уже показанным комплектом. Если ощущаемая температура ушла на 3 °C и больше или появились осадки, заменяются только вещи, которые перестали подходить, и у каждой указана причина.

## Отличия от текста курсовой

- **Погодный API — Open-Meteo**, а не OpenWeatherMap или Яндекс: он бесплатный и работает без ключа, а данные те же (почасовой прогноз, ветер, осадки, «ощущается как»). В таблице 4 стоит поправить строку «Сеть».
- **Камера** — системное приложение через `TakePicture` вместо CameraX, галерея — через Photo Picker. Для учебного проекта этого достаточно.
- **Premium** в учебной сборке включается переключателем, без Google Play Billing: для настоящих платежей нужна публикация в магазине.
- **Дизайн** не повторяет исходные макеты. Логика экранов та же, а визуальный язык свой: шапка «Сегодня» меняет цвет вместе с погодой, вещи нарисованы в своих цветах, погода по маршруту показана графиком, экран «Завтра» сделан в «ночной» гамме. Шрифты Unbounded и Onest распространяются по лицензии SIL OFL 1.1 — тексты лицензий лежат в [licenses](licenses).
