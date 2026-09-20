# Minecraft 26.3 port

Branch `26.2` preserves the previous implementation and CurseForge icon.
Branch `26.3` targets Minecraft 26.3 with Fabric Loader 0.19.5 or newer,
Fabric API 0.161.0+26.3, Java 25, Loom 1.17.17 and Gradle 9.6.1.
The artifact version is `1.0.2+mc26.3`.

## API changes

- SDL replaces GLFW: use `InputConstants.Type.KEYBOARD` and `KEY_GRAVE`.
- LivingEntity now keeps swing data in `SwingState`, replacing the old public
  `attackAnim` and `swinging` fields. A client-only accessor temporarily borrows
  the player's swing state during morph render-state extraction, restoring the
  morph's original state in a finally block. This includes hand, animation type
  and interpolated progress without ticking or mutating the player's animation.
- The existing entity render extraction and inventory preview signatures remain
  available in the downloaded 26.3 classes. Server code compiles unchanged.
- The sources archive must run after data generation when both are requested.

Reference: https://fabricmc.net/2026/09/15/263.html
Dependency versions: https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml

## Validation (2026-09-20)

- `gradlew.bat clean runDatagen build`: passed on Temurin 25.0.3.
- Both common and client code compiled, and the binary and sources jars built.
- The data-generation entry point loaded successfully; it currently has no providers.
- No automated tests exist (`test NO-SOURCE`).
- Checked the packaged version, Minecraft constraint and client mixin registration.
- An isolated `runClient` loaded Identity Lite and began resource loading, then
  exited with native Windows status 0xC0000005. No mixin failure was reported in
  the captured output. The cause is unresolved; full client startup is unverified.
  Windows performance-counter warnings also occur during successful data generation.

## Remaining gameplay checks

- Open the morph menu with the grave key; select adult and baby mobs and reset.
- Verify third-person and inventory rendering, attack swings and eye height.
- Exercise `/morph` and `/unmorph` with player selectors and command completion.
- Check persistence after reconnect/reload and synchronization with another player.
- Check dedicated-server startup and operation.
