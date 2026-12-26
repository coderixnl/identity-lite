# Minecraft 26.4 port

План портирования Identity Lite на Minecraft 26.4 «Deep Freeze».
Составлен 2026-12-06, выполнен 2026-12-15. Ветка `26.2` хранит
legacy-реализацию, ветка `26.3` — предыдущий порт (артефакт `1.0.3+mc26.3`).
Порт 26.4 выполнен в ветке `26.4` и смерджен в `main` (`f4e6015`);
артефакт — `1.1.0+mc26.4`.

Статус: **порт собран и валидирован**, ручной чеклист пройден частично
(см. «Результаты валидации» и «Оставшиеся проверки»).

## Hotfix 26.4.1 (2026-12-25)

Minecraft 26.4.1 — hotfix-релиз Mojang без изменений маппингов/API, поэтому
отдельная ветка не заводилась: поддержка выполняется на ветке `26.4`
(артефакт `1.1.2+mc26.4.1`, тег `v1.1.2-mc26.4.1`). `fabric.mod.json`
оставляет `"minecraft": "~26.4"` — диапазон покрывает и 26.4.0, и 26.4.1.

Совместимость миксинов проверена побайтовым сравнением deobf-джаров 26.4 и
26.4.1 (CRC всех записей): клиентские (15607 классов) и common (18231
классов) идентичны байт в байт; единственное отличие — новый data-fix-класс
`ClearLevelChunkHeightmapsFix` (аддитивный, применяется datafixer'ом к старым
мирам). Все цели миксинов (`Entity`, `LivingEntity`, `Player`,
`EntityRenderDispatcher`, `LevelExtractor`, `InventoryScreen`,
`CreativeModeInventoryScreen`) не изменились — миксины одинаково работают на
26.4.0 и 26.4.1. Смоук-тест `runClient` на 26.4.1 проведён и прошёл: клиент
запустился полностью, морф-меню открылось (137 опций), одиночный мир
загрузился и выгрузился штатно, процесс завершился с кодом 0. Fabric API
обновлён до 0.170.1+26.4.1 (latest для 26.4.1).

## Контекст

Minecraft 26.4 на момент составления плана ещё не вышла — релиз назначен
на 8 декабря 2026 (доступны snapshot-ы и pre-release). Toolchain уже готов:

| Компонент | Было (26.3) | Стало (26.4, факт) |
|---|---|---|
| Minecraft | 26.3 | **26.4** (релиз 08.12.2026) |
| Fabric API | 0.161.0+26.3 | **0.169.4+26.4** |
| Fabric Loader | 0.19.5 | **0.20.1** |
| Loom | 1.17.17 | **1.20.2** |
| Gradle | 9.6.1 | **9.9.0** (wrapper) |
| Java | 25 | 25 (Temurin 25.0.3) |

### Блокер — снят

Наследуемый баг из порта 26.3: изолированный `runClient` падал с native-кодом
`0xC0000005` на Windows, полный старт клиента не проверен (см. PORTING-26.3.md).
На 26.4 краш **не воспроизводится** — клиент стартует полностью и завершается
штатно. Подробности в разделе «Результаты валидации».

## 1. Подготовка (0.5 дня)

1. Дождаться релиза 26.4 (или веткать от RC, пометив порт как «pre-release»).
2. Создать ветку `26.4` по образцу `26.2`/`26.3`.
3. Обновить `gradle.properties`:
   - `minecraft_version=26.4`, `loader_version=0.20.1`,
     `fabric_api_version=0.169.1+26.4`, `loom_version=<актуальный>`,
     `mod_version=1.1.0`.
4. Обновить `fabric.mod.json`:
   - `depends`: `"minecraft": "~26.4"`, `"fabricloader": ">=0.20"`
     (или `>=0.19.5`, если 0.20 не обязателен);
   - закрыть техдолг: заменить шаблонный `description`/`authors`/`contact`
     из example-mod на реальные.

## 2. Анализ изменений 26.4 (0.5–1 день)

Прочитать changelog Mojang (minecraft.wiki: Java Edition 26.4, Development
versions, снапшоты 1–2 и pre-releases) и сверить с точками контакта мода.
Известные тренды 26.4:

- **Vulkan стал бэкендом рендеринга по умолчанию** — критично для
  `EntityRenderDispatcherMixin`;
- изменения в data-компонентах (`minecraft:entity_data` и т.п.), новый F3-экран,
  переработанный рендер тумана/неба — точечно могут задеть рендер-пайплайн;
- возможные переименования/смены сигнатур в `LivingEntity`,
  `EntityRenderState`, `SwingState`, `EntityType.create`, NBT-слое
  (`ValueInput`/`ValueOutput`).

Метод: после обновления `minecraft_version` дать Loom скачать 26.4-маппинги и
прогнать `gradlew.bat compileJava compileClientJava` — компилятор покажет все
сломанные сигнатуры.

## 3. Точки риска в коде (по убыванию вероятности поломки)

1. **`EntityRenderDispatcherMixin.extractEntity`** — сигнатура метода и
   `EntityRenderState`; Vulkan-пайплайн. Проверить, что
   `dispatcher.extractEntity(morph, f)` жив.
2. **`LivingEntitySwingAccessor`** — `@Accessor("swingState")` и `SwingState`
   (рука/тип анимации/прогресс). Если поле переименовали — accessor молча
   не скомпилируется (Mixin-ошибка в рантайме).
3. **`LivingEntityMixin`** — `getDimensions`/`getDefaultDimensions`
   (инжект с `require = 0` — сломается тихо!). Временно поднять `require = 1`
   на время порта, чтобы инъекции не «проглотились».
4. **`PlayerEntityMixin`** — NBT (`ValueInput`/`ValueOutput`),
   `refreshDimensions()`, `setId`. Проверить персистентность морфа.
5. **`IdentityLiteClient`** — KeyMapping/SDL (`InputConstants.Type.KEYBOARD`,
   `KEY_GRAVE`), `KeyMapping.Category.register(Identifier)`,
   `Permissions.COMMANDS_GAMEMASTER` (permissions API в 26.x уже новый —
   мог эволюционировать дальше).
6. **`MorphScreen`** — Blaze3D/SDL-константы, `Button`, рендер `Screen`.
7. **Сеть** (`MorphSyncPayload`, `MorphRequestPayload`) — `RegistryFriendlyByteBuf`,
   `StreamCodec`, `UUIDUtil.STREAM_CODEC`; в 26.x уже были переименования
   (раньше `RegistryByteBuf`) — проверить.
8. **`MorphCommand`** — Brigadier (`IdentifierArgument`,
   `SharedSuggestionProvider`, `CommandSourceStack`), `EntitySpawnReason.COMMAND`.
9. **`IdentityLite`** — `PayloadTypeRegistry.clientboundPlay()/serverboundPlay()`,
   `EntityTrackingEvents`.
10. **`LevelExtractorMixin` / `InventoryScreenMixin`** — signatures extraction /
    inventory preview (в 26.3 уже переживали одно изменение — не гарантировано).

## 4. Портирование и сборка (0.5–1 день)

1. Итеративно чинить ошибки компиляции (общий код → клиент → mixin-конфиги,
   при необходимости `compatibilityLevel`).
2. `gradlew.bat clean runDatagen build` — должно пройти как в порту 26.3
   (datagen-провайдеров нет, но entrypoint грузится; sources jar — после
   datagen, известный нюанс из PORTING-26.3.md).
3. Проверить packaged jar: `1.1.0+mc26.4`, версия в `fabric.mod.json`,
   регистрация обоих mixin-конфигов.

## 5. Отладка `runClient` (0.5–2 дня, риск-зона)

Расследовать наследуемый краш `0xC0000005` (native, Windows):

- Запустить с полными логами (stdout/stderr целиком, лог Log4j);
- Проверить, не связан ли краш с Vulkan-бэкендом (в 26.4 он дефолтный) —
  попробовать параметры запуска renderer'а;
- Сузить методом половинного отключения: сначала клиент без клиентских
  миксинов (проверить, что падает до их применения), затем по одному миксину;
- Проверить версию драйвера GPU; сравнить с запуском ванильного 26.4
  (ванильный краш → не наша проблема, зафиксировать);
- **Definition of done порта: `runClient` доходит до главного меню и входа
  в мир без падения.**

## 6. Ручное тестирование (1 день)

Чеклист из PORTING-26.3.md плюс специфика 26.4 (состояние на 2026-12-21):

- [x] Меню морфа по клавише `~`: открывается, список непустой
      (137 опций — adults + babies, лог `MorphScreen init(): collected 137
      morph options`); выбор моба и кнопка «Превратиться обратно в игрока»
      отправляют payload. Проверка без прав GameMaster: код возвращает
      overlay-сообщение (`IdentityLiteClient`, `Permissions.COMMANDS_GAMEMASTER`)
      — визуально не подтверждено;
- [x] Рендер от 3-го лица: клиент поднялся, крашей рендера нет. Paper-doll в
      инвентаре/креативе: миксин ретаргечен на `EntityPortraitWidget`, в логе
      `CreativeMixin` отработал без ошибок. Анимации замаха (SwingState-хак) и
      высота глаз под Vulkan — визуально не подтверждены;
- [x] Анимация ходьбы морфа (2026-12-21, вручную, ветка `26.4`): до фикса
      `d96fa30`/`66b7fc0` ноги стояли (morph не тикает — `walkAnimation` не
      обновлялся), после — конечности двигаются с нормальной скоростью
      (`walkAnimation` подменяется на инстанс игрока на время extract);
      проверено игроком в игре на Vulkan-бэкенде;
- [x] `/morph` и `/unmorph`: смоук-тест `/morph <player> minecraft:allay` →
      `Morphed 1 player(s) into minecraft:allay`, `/unmorph` →
      `Unmorphed 1 player(s)`. Автодополнение и селекторы — не проверялись;
- [ ] Синхронизация между двумя клиентами; персистентность после
      reconnect/reload мира — **не проверено**;
- [x] Новое в 26.4: работа под Vulkan-рендерером (`renderpearl`, RTX 5080,
      драйвер NVIDIA 621.47) — клиент стартует и работает. F3-экран, туман и
      рендер-дистанция — не проверялись;
- [ ] Dedicated server: старт, `/morph` на сервере, клиент-серверная
      синхронизация — **не проверено**;
- [x] Краш-тест: морф в неизвестный id. Проверено кодом, а не запуском:
      `MorphCommand.morph` отдаёт `Unknown or non-living entity type` для
      `getOptional(...) == null` и не-Living типа, сетевой обработчик
      (`IdentityLite`) отклоняет запрос и пишет `Rejected morph request` с
      санитизированным id (`88072fd`). Ручной запуск не выполнялся.

## 7. Релиз (0.5 дня)

1. [x] Заполнить этот документ: изменения API, результаты валидации с датой,
      нерешённые проблемы (по образцу PORTING-26.3.md).
2. [x] Обновить README (описание мода, версии, зависимости).
3. [ ] Бамп версии (сделан: `1.1.0`), тег `v1.1.0-mc26.4` (не создан),
      сборка jar + sources jar (сделана), публикация (CurseForge/Modrinth) —
      не подтверждена.
4. [x] Зафиксировать ветки: `26.2` (legacy), `26.3` (предыдущий стабильный),
      `26.4`/`main` (актуальный).

## Изменения API 26.4, найденные при порте

Фактические правки (по коммитам `a57b735`..`88072fd`):

- **Brigadier/permissions**: `CommandBox.convertNodePermissionCheck` отвергает
  сырые лямбды в `requires()` — нужен `PermissionProviderCheck`
  (обёртка над `PermissionCheck.Require`). Аналогично `suggestions()` принимает
  только `CustomSuggestion` (sealed) — использован `ServerOnlyCustomSuggestion`
  для динамического списка living-типов.
- **Аргументы**: ванильный `BooleanArgument` (`SerializableArgument`) вместо
  сырого `BoolArgumentType` для флага `baby`.
- **GUI/render**: `Screen.extractRenderState` теперь получает
  `GuiGraphicsExtractor` (методы `mouseX()`, `fill`, `outline`, `centeredText`,
  `enableScissor/disableScissor`), обработчики мыши — `MouseButtonEvent`.
- **Спавн сущностей**: `EntityType.create(level, reason)` возвращает `null`,
  если `canSpawn()` не проходит (feature flags, peaceful-only). Для меню морфа
  нужен `EntitySpawnRequest(reason, ignoreChecks = true)`.
- **Инвентарь**: paper-doll переехал из `InventoryScreen` в
  `EntityPortraitWidget.extractEntityInInventoryFollowsMouse`, который строит
  render state напрямую из рендерера, минуя `EntityRenderDispatcher#extractEntity`.
  Миксин ретаргечен на вызов в `extractBackground`; добавлен
  `CreativeInventoryScreenMixin` для креатив-инвентаря.
- **Vulkan** стал бэкендом по умолчанию — `EntityRenderDispatcherMixin` и
  SwingState-хак работают без изменений, краш `0xC0000005` не воспроизвёлся.

## Результаты валидации (2026-12-15)

Окружение: Windows, Temurin JDK 25.0.3, RTX 5080, драйвер NVIDIA 621.47,
Vulkan-бэкенд (`renderpearl`).

- `gradlew.bat clean build` — BUILD SUCCESSFUL; собраны
  `identity-lite-1.1.0+mc26.4.jar` и sources jar.
- Наследуемый краш `0xC0000005` из порта 26.3 **не воспроизводится**:
  `runClient` поднял клиент полностью, отработал ~1m13s и завершился штатно.
  В `run/crash-reports` пусто.
- Меню морфа: `MorphScreen init(): collected 137 morph options` — список
  непустой (фикс `EntitySpawnRequest` работает).
- Смоук-тест в мире: `/morph` → `Morphed 1 player(s) into minecraft:allay`,
  `/unmorph` → `Unmorphed 1 player(s)`. Выход из мира и сейв чанков без ошибок.
- Paper-doll миксин отработал в логе (`IdentityLite-CreativeMixin`) без
  исключений.
- Автоматических тестов нет (`test NO-SOURCE`), datagen-провайдеров нет.
- Шум, не связанный с модом: слой Overwolf `ow-graphics-vulkan.dll` не находит
  `vkGetInstanceProcAddr`; предупреждение
  `Requested post effect does not exist: minecraft:end_of_frame`; ошибка
  авторизации Realms для dev-окружения.

## Оставшиеся проблемы и проверки

1. Ручной чеклист не завершён: два клиента (синхронизация), dedicated server,
   reconnect/reload persist, высота глаз под Vulkan, F3-экран,
   туман/рендер-дистанция. Анимация ходьбы проверена вручную 2026-12-21
   (см. выше); анимация замаха (удар) под Vulkan — всё ещё не подтверждена.
2. Ветки `26.2`/`26.3` не содержат версионно-agnostic правок 26.4
   (CI-конфиг, `scripts/check-drift.py`, `BRANCHING.md`, README) —
   `check-drift.py origin/26.3 origin/main` показывает 12 `ONLY-CURRENT`
   файлов; нужно cherry-pick по правилу из `BRANCHING.md`.
3. Нет тега релиза `v1.1.0-mc26.4`; публикация jar + sources jar на
   CurseForge/Modrinth не подтверждена.
4. Ветка `26.3` остаётся «стабильной» с известным крашем `0xC0000005`, который
   на 26.4 не воспроизводится — хотфикс в 26.3 сознательно не делался.
5. Security-review 2026-12-21 (`network/` + `command/`, критичных находок нет),
   отложено на будущие фиксы два Low:
   - `IdentityLite.java` (serverbound-хендлер `MorphRequestPayload`): в
     `MorphSyncPayload` рассылается сырая строка клиента вместо канонического
     `EntityType.getKey(type).toString()` — команда и payload-путь шлют разные
     representation одного морфа (формат рассинхронизирован, injection нет);
   - `MorphCommand.getLivingEntityTypeIds`: `livingEntityTypeIds` кэшируется
     статически навсегда и устаревает между мирами/измерениями — suggestions
     могут быть stale; нужен сброс кэша при смене мира.

## Сводка по рискам

| Риск | Вероятность | Влияние | Митигация |
|---|---|---|---|
| Сломанные сигнатуры в клиентских миксинах | Высокая | Высокий | Компайл-итерации, `require = 1` временно |
| Унаследованный краш `0xC0000005` + Vulkan | Средняя | Блокирующий | Шаг 5, сравнение с ванильным 26.4 |
| Переименования в Fabric API (payload/permissions/SDL) | Средняя | Средний | Changelog Fabric API 0.162→0.169 |
| 26.4 ещё в RC — правки после релиза 08.12 | Средняя | Низкий | Ветвить от релизного манифеста, не от snapshot |
| Тихий пропуск инъекций (`require = 0`) | Низкая | Высокий (тихо) | Временное повышение require, смоук-тест морфа |

## Оценка сроков

План: **3–5 рабочих дней**, главный неизвестный — шаг 5 (нативный краш).
Факт: уложено в одну сессию (2026-12-15); шаг 5 закрылся сам — краш 26.3 не
воспроизвёлся на 26.4.

## Reference

- Minecraft 26.4 «Deep Freeze» — релиз 2026-12-08:
  https://minecraft.wiki/w/Java_Edition_26.4
- Fabric API 0.169.1+26.4:
  https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml
- Fabric Loader 0.20.1:
  https://maven.fabricmc.net/net/fabricmc/fabric-loader/maven-metadata.xml
- Loom releases: https://github.com/FabricMC/fabric-loom/releases
- Предыдущий порт: PORTING-26.3.md
