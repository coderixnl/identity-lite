## 1. MorphScreen changes

- [x] 1.1 Split option collection: keep full living-type list, derive
  babyable subset (`Mob` instances where `setBaby(true)` sticks)
- [x] 1.2 Add Adult/Baby toggle widget at the top of the screen, next to
  the reset button; Adult is the default mode
- [x] 1.3 Filter `availableMorphs` by active mode; re-render grid on
  toggle; reset `scrollOffset` when the mode changes
- [x] 1.4 Remove the baby corner badge from icon rendering
- [x] 1.5 Keep scroll clamping correct for both modes (baby list is
  shorter)

## 2. Verify

- [x] 2.1 `./gradlew build` passes
- [x] 2.2 Manual: toggle Adult/Baby, select a baby mob (e.g. cow),
  confirm baby rendering and persistence across menu reopen
- [x] 2.3 `openspec validate morph-menu-baby-toggle` passes

## 3. Debt note (do not fix in this change)

- [x] 3.1 Leave the raw-string sync payload as-is; canonicalization of
  morph ids (PORTING-26.4.md item 5, `IdentityLite.java` receiver) gets
  its own change + `morph-sync` requirement later

## Workflow follow-up

- Archive the change (`openspec archive morph-menu-baby-toggle`) so the
  delta lands in `openspec/specs/morph-menu/`.
