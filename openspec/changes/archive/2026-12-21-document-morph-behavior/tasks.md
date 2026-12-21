## 1. Write baseline specs

- [x] 1.1 Write `morph-commands` delta spec from current `/morph`/`/unmorph` behavior
- [x] 1.2 Write `morph-menu` delta spec from current keybind/GUI behavior
- [x] 1.3 Write `morph-sync` delta spec from current network/persistence behavior

## 2. Verify

- [x] 2.1 Cross-check each requirement against the implementation on branch `26.4` (no invented behavior)
- [x] 2.2 `openspec validate document-morph-behavior` passes

## Workflow follow-up

- Archive the change after review so the deltas land in `openspec/specs/`
  (`openspec archive document-morph-behavior`).
