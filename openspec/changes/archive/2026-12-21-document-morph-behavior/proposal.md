# Proposal: document-morph-behavior

## Why

Morph behavior is currently documented only in README, CHANGELOG and
PORTING docs. As the mod grows (deferred security findings in
PORTING-26.4.md, potential new features), a written baseline of expected
player-facing behavior gives changes something to be validated against and
makes "is this a bug or the spec?" answerable.

## What Changes

- No code changes. This change captures EXISTING behavior as specs
  (documentation-only change).
- Three new capabilities spec'd from the current implementation on branch
  `26.4` (behavior is identical across supported versions).

## Capabilities

### New Capabilities

- `morph-commands`: `/morph` and `/unmorph` — permissions, arguments,
  validation (living-entity-only), feedback, autocomplete.
- `morph-menu`: the `~`-key GUI — adult/baby grid, scroll, reset button,
  permission overlay, paper-doll icon.
- `morph-sync`: network synchronization and persistence — clientbound sync
  to trackers and late joiners, serverbound request validation, NBT
  persistence across reconnect and world reload.

### Modified Capabilities

(none — no existing specs)

## Impact

- No runtime code, APIs or dependencies affected.
- Specs live on `main` (version-agnostic); version-specific details stay in
  PORTING docs per `openspec/config.yaml` context.
- Deferred security findings (PORTING-26.4.md item 5) will be spec'd as
  requirements when fixed, not here — this baseline documents current
  behavior as-is.
