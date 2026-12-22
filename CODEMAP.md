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

## `core/src/main/java/com/equilibrium/core/`

### `core/src/main/java/com/equilibrium/core/Air.java`
Air and rock temperature: day offset, rain, depth heat (spec 3).
<!-- auto -->
- L4 class `Air` — Air and rock temperature from the climate, time of day, rain and depth (spec section 3).
- L5 `Air()`
- L16 `dayOffset(hour, humidity, raining)` — What the time of day adds to the climate (degC).
- L21 `humidity(humidity, raining)`
- L26 `depthHeat(y, magmaY, lavaY)` — Heat from below (degC): even down to the first magma, then the curve by which Geoforge makes magma more com...
- L32 `rock(c, y)` — Temperature of the ground, and of deep caves.
- L37 `at(c, hour, raining, y, blocksBelowSurface)` — Air at a position that many blocks below the surface (0 or less = outdoors).
- L42 `clamp01(v)`
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/Body.java`
Felt temperature, comfort range, target, step and stages (spec 5, 9).
<!-- auto -->
- L4 class `Body` — Felt temperature, comfort range and body temperature (spec sections 5 and 9).
- L5 `Body()`
- L14 enum `Stage` — From coldest to hottest.
- L17 `felt(air, inSun, fireWarmth, wetness, humi...)` — @param fireWarmth degC from a fire next to the player
- L21 `comfortLow(c)`
- L24 `comfortHigh(c, humidity, hydrated)` — Sweating raises the limit: more in dry air and breathable clothes, not at all without water.
- L34 `target(felt, c, humidity, hydrated, hotFloor)` — The body temperature these conditions lead to.
- L42 `step(body, target, minutes, c, inWater)` — Body temperature after that many real minutes.
- L48 `stage(body)`
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/Climate.java`
Record: the climate at one position.
<!-- auto -->
- L12 record `Climate` — The climate at one position.
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/Clothing.java`
Record: insulation, breathability, ice linings.
<!-- auto -->
- L10 record `Clothing` — What a player wears, all pieces added up.
- L15 `breathing()` — 0..1
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/Wetness.java`
Soaking and drying (spec 6).
<!-- auto -->
- L4 class `Wetness` — How wet the player is, 0..1 (spec section 6).
- L5 `Wetness()`
- L11 `step(wetness, seconds, inWater, inRain, ai...)`
<!-- /auto -->

## `core/src/test/java/com/equilibrium/core/`

### `core/src/test/java/com/equilibrium/core/AirTest.java`
Unit tests of the class it is named after, with the numbers from the spec.
<!-- auto -->
- L8 class `AirTest` — Spec section 3.
- L9 `dayOffsetPeaksAtThree()`
- L10 `assertEquals(12.1, Air.dayOffset(15, 0.1, false)`
- L12 `assertEquals(4.9, Air.dayOffset(15, 0.9, false)`
- L15 `rainHalvesTheSwingAndCools()`
- L18 `assertEquals(0.95, Air.humidity(0.95, true)`
- L22 `depthHeatFollowsMagma()`
- L26 `assertEquals(47, Air.depthHeat(-435, -340, -435)`
- L29 `undergroundLosesTheDaySwing()`
- L32 `assertEquals(16.8, Air.at(c, 15, false, 63, 5)`
- L36 `winterCaveUsesTheYearlyMean()`
<!-- /auto -->

### `core/src/test/java/com/equilibrium/core/BodyTest.java`
Unit tests of the class it is named after, with the numbers from the spec.
<!-- auto -->
- L9 class `BodyTest` — Spec section 5 checks and the Nether table in section 9.
- L12 `target(air, sun, wet, hum, c, hydrated)`
- L16 `winterNight()`
- L22 `desertAfternoon()`
- L29 `comfortIsExactlyNormal()`
- L33 `fireWarms()`
- L38 `netherMinutes(c)` — Minutes from 37 to damage in the Nether (60 degC, humidity 0, hot floor 41.5).
- L44 `iceBuysTimeInTheNether()`
- L51 `noClothingMakesTheNetherLivable()`
- L56 `iceSlowsWarmingOnly()`
- L60 `assertEquals(Body.step(34, 37, 1, IRON, false)`
- L63 `stepSizeDoesNotMatter()`
- L69 `waterWorksFaster()`
- L74 `stageBorders()`
<!-- /auto -->

### `core/src/test/java/com/equilibrium/core/WetnessTest.java`
Unit tests of the class it is named after, with the numbers from the spec.
<!-- auto -->
- L8 class `WetnessTest` — Spec section 6.
- L11 `waterSoaksAtOnceAndRainInAMinute()`
- L17 `dryingTakesTwoToTenMinutes()`
<!-- /auto -->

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

### `mod/src/gametest/java/com/equilibrium/mod/test/ClimateGameTest.java`
Game tests: Nether, End and biome fallback.
<!-- auto -->
- L13 class `ClimateGameTest` — Climate without Geoforge: dimension files, then the biome.
- L15 `netherIsSixtyAndDry(h)`
- L27 `endIsCold(h)`
- L37 `vanillaOverworldFollowsTheBiome(h)`
<!-- /auto -->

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
- L10 class `Equilibrium` — Entry point: registers everything the server side needs.
- L14 `id(path)`
- L16 `onInitialize()`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/climate/`

### `mod/src/main/java/com/equilibrium/mod/climate/ClimateSource.java`
Interface: one way to know the climate.
<!-- auto -->
- L8 interface `ClimateSource` — One way to know the climate.
- L9 `at(level, pos)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/climate/Climates.java`
The climate anywhere: Geoforge, then the dimension's file, then the biome. Also day cycle and hot floor.
<!-- auto -->
- L9 class `Climates` — The climate anywhere: Geoforge first, then the dimension's file, then the biome.
- L10 `Climates()`
- L15 `register()`
- L18 `at(level, pos)` — Never null.
- L30 `hasDayCycle(level)` — Whether the time of day changes the air here.
- L36 `hotFloor(level)` — Body temperature nobody stays below for good in this dimension, or NaN.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/climate/DimensionClimate.java`
Fixed climate of a dimension, from data files; reload listener.
<!-- auto -->
- L22 record `DimensionClimate` — Fixed climate of a whole dimension: data/<namespace>/equilibrium/dimension/<path>.json, named after the dim...
- L34 `get(dimension)` — The file for a dimension, or null.
- L36 `register()`
- L43 `load(manager)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/climate/FallbackClimate.java`
Climate from the vanilla biome.
<!-- auto -->
- L10 class `FallbackClimate` — Worlds without Geoforge: a climate from the biome's vanilla temperature and downfall.
- L14 `at(level, pos)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/climate/GeoforgeClimate.java`
The only class that touches Geoforge.
<!-- auto -->
- L9 class `GeoforgeClimate` — Geoforge planets.
- L10 `at(level, pos)`
<!-- /auto -->

## `mod/src/main/resources/`

### `mod/src/main/resources/fabric.mod.json`
Mod metadata and entry points.

## `mod/src/main/resources/data/minecraft/equilibrium/dimension/`

### `mod/src/main/resources/data/minecraft/equilibrium/dimension/the_end.json`
End: -5 degC.

### `mod/src/main/resources/data/minecraft/equilibrium/dimension/the_nether.json`
Nether: 60 degC, dry, hot floor 41.5.
