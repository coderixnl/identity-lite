# Proposal: morph-menu-baby-toggle

## Why

The morph menu currently mixes adult and baby entries into one long grid
(every babyable mob appears twice, baby ones marked with a small corner
badge). With ~100+ mob types the list doubles and most players never pick
baby variants, so the menu feels noisy and scrolling is tedious.

## What Changes

- The morph menu gets a mode switcher ("Adult" / "Baby") at the top.
- The grid shows only the selected variant: adult entries by default, baby
  entries (only babyable types) when Baby mode is active.
- The corner baby badge becomes redundant and is removed; the reset button
  stays.
- No protocol, command or persistence changes — the server still receives
  the same `morph_request` payload with the baby flag.

## Capabilities

### New Capabilities

(none — this modifies existing behavior)

### Modified Capabilities

- `morph-menu`: the icon-grid requirement changes from "scrollable grid
  with separate baby entries and corner badge" to "variant toggle
  (Adult/Baby) filters the grid; baby mode lists only babyable types; the
  badge is removed".

### Related debt (not spec'd here)

Deferred security finding from PORTING-26.4.md item 5: the sync payload
sends the raw client string instead of a canonicalized
`EntityType.getKey(type).toString()` (`IdentityLite.java`, morph request
receiver). Fixing it will add a `morph-sync` requirement for canonical
morph ids; this change deliberately does NOT touch that code path, so
the debt stays tracked separately.

## Impact

- `src/client/java/nl/coderix/client/MorphScreen.java`: option collection
  (filter by mode), toggle widget, grid layout.
- No server code, network payloads or NBT changes.
- No lang files (menu strings are currently hardcoded client-side, same as
  today).
