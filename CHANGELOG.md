# Changelog

All notable changes to Identity Lite, per Minecraft target version.
Artifact versions follow `1.x.y+mc<version>`.

## [1.1.0] - mc26.4 (planned)

- Port to Minecraft 26.4 "Deep Freeze" (Fabric API 0.169.1+26.4,
  Fabric Loader >=0.20, Java 25).
- Verify rendering under the new default Vulkan backend.
- Real mod description and metadata in `fabric.mod.json` (was template text).

## [1.0.3] - mc26.3

- Port to Minecraft 26.3 (Fabric Loader 0.19.5+, Fabric API 0.161.0+26.3,
  Java 25, Loom 1.17.17, Gradle 9.6.1).
- SDL replaces GLFW for key constants (`InputConstants.Type.KEYBOARD`,
  `KEY_GRAVE`).
- Swing data moved into `LivingEntity.SwingState`; the client accessor borrows
  the player's swing state during morph render-state extraction.
- Known issue: isolated `runClient` exited with native status 0xC0000005 on
  Windows; full client startup unverified (see PORTING-26.3.md).

## [1.0.x] - mc26.2 and earlier

- Legacy implementation preserved on branch `26.2`.
