# Minecraft 26.4 port

План портирования Identity Lite на Minecraft 26.4 «Deep Freeze».
Составлен 2026-12-06. Ветка `26.2` хранит legacy-реализацию, ветка `26.3` —
текущий рабочий порт (артефакт `1.0.3+mc26.3`). Новый порт выполняется
в ветке `26.4`.

## Контекст

Minecraft 26.4 на момент составления плана ещё не вышла — релиз назначен
на 8 декабря 2026 (доступны snapshot-ы и pre-release). Toolchain уже готов:

| Компонент | Текущая версия (26.3) | Цель для 26.4 |
|---|---|---|
| Minecraft | 26.3 | **26.4** (ждём релиз 08.12) |
| Fabric API | 0.161.0+26.3 | **0.169.1+26.4** (актуальная в maven.fabricmc.net) |
| Fabric Loader | 0.19.5 | **0.20.1** (последняя) |
| Loom | 1.17.17 | проверить github.com/FabricMC/fabric-loom/releases — обновить, если есть версия с поддержкой 26.4 |
| Gradle | 9.6.1 | оставить, если Loom не требует нового |
| Java | 25 | 25 (Temurin) |

### Блокер

Наследуемый баг из порта 26.3: изолированный `runClient` падал с native-кодом
`0xC0000005` на Windows, полный старт клиента не проверен (см. PORTING-26.3.md).
Расследовать до или параллельно с портом — иначе баг унаследуется вслепую.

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

Чеклист из PORTING-26.3.md плюс специфика 26.4:

- [ ] Меню морфа по клавише `~`, выбор взрослых/детёнышей мобов, сброс;
      проверка без прав GameMaster (overlay-сообщение);
- [ ] Рендер от 3-го лица, в инвентаре, иконка морфа; анимации замаха
      (SwingState-хак) и высота глаз;
- [ ] `/morph` и `/unmorph` с селекторами и автодополнением, сообщения
      об успехе/ошибке;
- [ ] Синхронизация между двумя клиентами; персистентность после
      reconnect/reload мира;
- [ ] Новое в 26.4: работа под Vulkan-рендерером, F3-экран не конфликтует,
      туман/рендер-дистанция не ломают morph-отрисовку;
- [ ] Dedicated server: старт, `/morph` на сервере, клиент-серверная
      синхронизация;
- [ ] Краш-тест: морф в сущность, удалённую из реестра / неизвестный id
      (защита от parse errors уже есть — проверить).

## 7. Релиз (0.5 дня)

1. Заполнить этот документ: изменения API, результаты валидации с датой,
   нерешённые проблемы (по образцу PORTING-26.3.md).
2. Обновить README (версии, зависимости).
3. Бамп версии, тег, сборка jar + sources jar, публикация
   (CurseForge/Modrinth), иконка.
4. Зафиксировать ветки: `26.2` (legacy), `26.3` (стабильный),
   `26.4`/`main` (актуальный).

## Сводка по рискам

| Риск | Вероятность | Влияние | Митигация |
|---|---|---|---|
| Сломанные сигнатуры в клиентских миксинах | Высокая | Высокий | Компайл-итерации, `require = 1` временно |
| Унаследованный краш `0xC0000005` + Vulkan | Средняя | Блокирующий | Шаг 5, сравнение с ванильным 26.4 |
| Переименования в Fabric API (payload/permissions/SDL) | Средняя | Средний | Changelog Fabric API 0.162→0.169 |
| 26.4 ещё в RC — правки после релиза 08.12 | Средняя | Низкий | Ветвить от релизного манифеста, не от snapshot |
| Тихий пропуск инъекций (`require = 0`) | Низкая | Высокий (тихо) | Временное повышение require, смоук-тест морфа |

## Оценка сроков

**3–5 рабочих дней**, главный неизвестный — шаг 5 (нативный краш).

## Reference

- Minecraft 26.4 «Deep Freeze» — релиз 2026-12-08:
  https://minecraft.wiki/w/Java_Edition_26.4
- Fabric API 0.169.1+26.4:
  https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml
- Fabric Loader 0.20.1:
  https://maven.fabricmc.net/net/fabricmc/fabric-loader/maven-metadata.xml
- Loom releases: https://github.com/FabricMC/fabric-loom/releases
- Предыдущий порт: PORTING-26.3.md
