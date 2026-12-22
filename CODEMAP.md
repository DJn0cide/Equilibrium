# Equilibrium code map

Lookup index: grep this file for a path or symbol, then open the source at the listed line. Never read it whole.
Refresh after changing code: `python tools/codemap.py`. It keeps the summaries, updates line numbers and adds `TODO` stubs for new files.

## Quick index

| Looking for | Go to |
|---|---|
| Any formula or constant (air, depth heat, body, wetness) | `core/` |
| Where the climate comes from | `mod/climate/` |
| Player state, once-per-second update, effects | `mod/player/` |

## `/`

### `build.gradle`
Root build: Java 21 toolchain and version for both modules.

### `settings.gradle`
Modules `core` and `mod`.

### `gradle.properties`
Pinned Minecraft, loader, Fabric API and Loom versions (same as Geoforge).

## `core/`

### `core/build.gradle`
Pure Java module with JUnit 5.

## `mod/`

### `mod/build.gradle`
Fabric module: Geoforge jar at compile time, `-PwithGeoforge` runs with the whole pack, `runGameTest`.

## `mod/src/client/java/com/equilibrium/mod/client/`

### `mod/src/client/java/com/equilibrium/mod/client/EquilibriumClient.java`
Client entry point.
<!-- auto -->
- L6 class `EquilibriumClient` — Client entry point.
- L7 `onInitializeClient()`
<!-- /auto -->

## `mod/src/gametest/java/com/equilibrium/mod/test/`

### `mod/src/gametest/java/com/equilibrium/mod/test/StartGameTest.java`
Game test: loads on a server without Geoforge.
<!-- auto -->
- L10 class `StartGameTest` — The mod loads on a server without Geoforge or any other mod of the pack.
- L12 `startsWithoutGeoforge(h)`
<!-- /auto -->

## `mod/src/gametest/resources/`

### `mod/src/gametest/resources/fabric.mod.json`
Metadata of the test mod: lists the game test classes.

## `mod/src/main/java/com/equilibrium/mod/`

### `mod/src/main/java/com/equilibrium/mod/Equilibrium.java`
Entry point: `id()`, `LOG`, registrations.
<!-- auto -->
- L9 class `Equilibrium` — Entry point: registers everything the server side needs.
- L13 `id(path)`
- L15 `onInitialize()`
<!-- /auto -->

## `mod/src/main/resources/`

### `mod/src/main/resources/fabric.mod.json`
Mod metadata and entry points.
