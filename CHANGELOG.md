# Changelog

All notable changes to Identity Lite, per Minecraft target version.
Artifact versions follow `1.x.y+mc<version>`.

## [1.1.2] - mc26.4.1

Released 2026-12-25 (branch `26.4`).
Toolchain: Fabric API 0.170.1+26.4.1, Fabric Loader 0.20.1, Loom 1.20.2,
Gradle 9.9.0 (wrapper), Java 25 (Temurin).

- Minecraft 26.4.1 support (Mojang hotfix, no mapping/API changes). No code
  changes: a byte-level comparison of the 26.4 and 26.4.1 deobf jars (CRC of
  every entry) shows the client (15607 classes) and common (18231 classes)
  are identical except one added data-fix class
  (`ClearLevelChunkHeightmapsFix`, applied by the datafixer to old worlds).
  All seven mixin targets are unchanged, so mixins apply identically on
  26.4.0 and 26.4.1; `fabric.mod.json` keeps `"minecraft": "~26.4"`, which
  covers both patch versions.
- Fabric API bumped to 0.170.1+26.4.1 (latest for 26.4.1).

## [1.1.1] - mc26.4

Released 2026-12-22 (branch `26.4`).
Toolchain: Fabric API 0.169.4+26.4, Fabric Loader 0.20.1, Loom 1.20.2,
Gradle 9.9.0 (wrapper), Java 25 (Temurin).

- Localization: all user-visible strings moved into lang files (`ru_ru`,
  `en_us`) via `Component.translatable` — screen title, buttons, toggle
  labels, permission overlay and all `/morph` feedback messages
  (2026-12-22, `434b0df`).
- Morph menu: adult/baby variant toggle (checkbox next to the reset button)
  instead of one mixed list with baby corner badges; Adult is the default
  mode, Baby filters to babyable types. Grid starts below the button row
  (2026-12-21, `c03611b`..`d5d70d4`).
- Morph rendering: limbs now animate while walking. The morph entity never
  ticks, so its `WalkAnimationState` stayed at zero; the render-dispatcher
  mixin now points the morph at the player's `WalkAnimationState` for the
  extract frame (borrow, not per-frame `update()` — per-frame updates spin
  the legs several times faster than vanilla, which drives it once per
  tick). Swing state borrowing is unchanged (2026-12-21, `d96fa30`,
  `66b7fc0`).

## [Unreleased]

## [1.1.0] - mc26.4

Released 2026-12-15 (branch `26.4`, merged into `main` as `f4e6015`).
Toolchain: Fabric API 0.169.4+26.4, Fabric Loader 0.20.1, Loom 1.20.2,
Gradle 9.9.0 (wrapper), Java 25 (Temurin).

- Port to Minecraft 26.4 "Deep Freeze".
- Command API: `requires()` takes a `PermissionProviderCheck` (MC 26.4 rejects
  raw lambdas via `CommandBox.convertNodePermissionCheck`); `/morph` entity
  suggestions use `ServerOnlyCustomSuggestion`; the `baby` flag uses the
  vanilla `BooleanArgument` instead of a raw `BoolArgumentType`.
- Screen render API: `MorphScreen.extractRenderState` receives
  `GuiGraphicsExtractor`, mouse handlers take `MouseButtonEvent`.
- Morph menu: entity creation goes through `EntitySpawnRequest` with
  `ignoreChecks`, because `EntityType.create(level, reason)` returns `null`
  when `canSpawn()` fails (feature flags, peaceful-only mobs) -- this fixed an
  empty morph list. Icons are fitted into 40x40 cells with per-entity scaling
  and scissoring.
- Inventory paper-doll: rendering moved to
  `EntityPortraitWidget.extractEntityInInventoryFollowsMouse`, so the mixin is
  retargeted from `InventoryScreen#extractEntityInInventoryFollowsMouse` to the
  call site in `extractBackground`; `CreativeInventoryScreenMixin` covers
  creative mode.
- Rendering verified under the new default Vulkan backend (`renderpearl`).
  The inherited `0xC0000005` client crash from the 26.3 port does not
  reproduce (see PORTING-26.4.md).
- Security: the network morph handler validates that the requested entity type
  is a `LivingEntity` before applying it, and logged ids are sanitized against
  log injection.
- `fabric.mod.json`: real description, authors and contact links (was
  example-mod template text).

Known unverified checklist items: two-client synchronization, dedicated
server, morph into an unknown/registry-removed id, eye height and swing
animations under Vulkan, F3 screen.

## [1.0.3] - mc26.3

- Port to Minecraft 26.3 (Fabric Loader 0.19.5+, Fabric API 0.161.0+26.3,
  Java 25, Loom 1.17.17, Gradle 9.6.1).
- SDL replaces GLFW for key constants (`InputConstants.Type.KEYBOARD`,
  `KEY_GRAVE`).
- Swing data moved into `LivingEntity.SwingState`; the client accessor borrows
  the player's swing state during morph render-state extraction.
- Known issue: isolated `runClient` exited with native status 0xC0000005 on
  Windows; full client startup unverified (see PORTING-26.3.md). The crash did
  not reproduce on the 26.4 port on the same hardware and driver, so the 26.3
  branch is kept as-is rather than hotfixed.

## [1.0.x] - mc26.2 and earlier

- Legacy implementation preserved on branch `26.2` (tag `26.2`).
