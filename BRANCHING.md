# Branching & multi-version strategy

Identity Lite targets several Minecraft versions from one repository.
We use **one long-lived branch per Minecraft version** plus a strict
backport discipline. When 3+ versions are in active support, revisit a
Gradle multi-project setup (common + per-version modules).

## Branch model

| Branch | Role |
|---|---|
| `main` | Version-agnostic files only: README, LICENSE, CI config, docs tooling, openspec |
| `26.2` | Legacy, frozen (bugfixes only if critically needed) |
| `26.3` | Current stable release |
| `26.4` | Next target; becomes stable after release |

Each version branch is buildable and releasable on its own.
The mod version is encoded in `gradle.properties` (`mod_version`) and the
artifact carries the MC version via build metadata (`1.1.0+mc26.4`).

## OpenSpec placement

OpenSpec artifacts (`openspec/specs/`, `openspec/changes/`, `openspec/config.yaml`)
describe behavior that is version-agnostic: requirements and scenarios are
written against mod concepts (menu, sync, commands), not MC APIs. Therefore:

- **OpenSpec lives on `main` only.** Version branches never carry it; do not
  cherry-pick specs into `26.x`, and do not expect them there.
- Baseline specs in `openspec/specs/` document the behavior as implemented on
  the version branches; deltas in changes describe intended behavior changes.
- After a change is archived on `main`, implement it on the version branch
  where it lands (normal backport rule applies to the code).
- `scripts/check-drift.py` flags openspec files as `ONLY-CURRENT` on `main` —
  that is expected, not a missed backport. Treat those lines as noise unless a
  version branch gained openspec files.

## Backport rule (the one rule that matters)

> **Fixes go from the current (newest) branch to older stable branches
> via cherry-pick. Never commit a fix directly into an older branch.**

1. Implement the fix in the newest active branch (e.g. `26.4`).
2. `git cherry-pick -x <sha>` into each older branch that needs it.
3. Record it in `CHANGELOG.md` on every branch where it lands.

Rationale: version-specific code (mixins, render extraction, NBT) diverges
by nature; a single direction of travel keeps cherry-pick conflicts
predictable and makes "where is this fixed?" answerable.

## Drift control

Run after any merge/backport cycle:

```
python scripts/check-drift.py 26.3 26.4
```

The script diffs both branches against their merge base and flags files
changed on only one side. `PORTING-*` and `CHANGELOG.md` are exempt
(intentionally version-specific).

## Releases

1. Version branch must pass: `gradlew.bat clean runDatagen build`
   and the manual checklist in its `PORTING-X.Y.md`.
2. Bump `mod_version` in `gradle.properties`, add a `CHANGELOG.md` entry.
3. Tag: `v<mod_version>-mc<mc_version>` (e.g. `v1.1.0-mc26.4`).
4. Publish the jar + sources jar from the tag.

## Porting procedure

Every new MC version gets:
1. A new branch cut from the newest active one.
2. `gradle.properties` + `fabric.mod.json` version bump.
3. A `PORTING-X.Y.md` listing internals contact points, validation results
   (dated) and open issues. Use the previous port doc as the template.
4. Keep `IMorphedPlayer` as the single interface into player-morph state;
   do not spread MC internal types beyond the mixin layer.

## What stays in sync via cherry-pick vs what is rewritten per port

| Stays in sync (cherry-pick) | Rewritten per port |
|---|---|
| CI config, docs, scripts | Mixins (`*.mixins.json` + classes) |
| Command/GUI logic (when APIs allow) | Render-state extraction, swing handling |
| Payload codecs (when APIs allow) | NBT layer, key/permission APIs |
