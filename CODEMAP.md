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

### `mod/src/client/java/com/equilibrium/mod/client/ClientState.java`
Client copy of the own player's values.
<!-- auto -->
- L9 class `ClientState` — The own player's values as last sent by the server.
- L10 `ClientState()`
- L14 `register()`
- L19 `body()`
- L21 `wetness()`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/EquilibriumClient.java`
Client entry point.
<!-- auto -->
- L6 class `EquilibriumClient` — Client entry point.
- L7 `onInitializeClient()`
<!-- /auto -->

## `mod/src/client/java/com/equilibrium/mod/client/mixin/`

### `mod/src/client/java/com/equilibrium/mod/client/mixin/LocalPlayerMixin.java`
No sprinting while freezing or with heat stroke.
<!-- auto -->
- L14 class `LocalPlayerMixin` — No sprinting while freezing or with heat stroke.
- L16 `equilibrium$tooWeakToSprint(cir)`
<!-- /auto -->

## `mod/src/client/resources/`

### `mod/src/client/resources/equilibrium.client.mixins.json`
Client mixin list.

## `mod/src/gametest/java/com/equilibrium/mod/test/`

### `mod/src/gametest/java/com/equilibrium/mod/test/ClimateGameTest.java`
Game tests: Nether, End and biome fallback.
<!-- auto -->
- L13 class `ClimateGameTest` — Climate without Geoforge: dimension files, then the biome.
- L15 `netherIsSixtyAndDry(h)`
- L27 `endIsCold(h)`
- L37 `vanillaOverworldFollowsTheBiome(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/PlayerGameTest.java`
Game tests: stages, damage, respawn, relog, repair, time skip, creative, peaceful, fire, cover.
<!-- auto -->
- L30 class `PlayerGameTest` — Spec section 5 on real players, and the plan's review focus.
- L32 `air(t, hotFloor)` — Surroundings with a given air temperature, nothing else going on.
- L36 `slowed(p)`
- L38 `weakened(p)`
- L41 `coldPlayerFreezes(h)`
- L59 `damageIsHalfAHeartEveryTwoSeconds(h)`
- L71 `protectionDoesNotHelp(h)` — Otherwise natural healing outruns the damage, and a full set could live in the Nether.
- L88 `returningFromTheEndKeepsState(h)` — Coming back from the End makes a new player entity, but nobody died.
- L98 `commandSetsValues(h)`
- L109 `respawnStartsNormal(h)`
- L125 `relogKeepsState(h)`
- L138 `badSaveIsRepaired(h)`
- L151 `timeSkipDoesNotMoveBody(h)`
- L168 `creativeAndSpectatorAreFrozen(h)`
- L182 `peacefulHasNoDamage(h)`
- L199 `modifiersGoAway(h)`
- L215 `litCampfireWarmsAndCoverCounts(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/Scenes.java`
Unattended scene run on a real server: climates, depth, fire, rain, Nether time, cost of an update.
<!-- auto -->
- L34 class `Scenes` — The fixed scenes of docs/testing.md on a real server: ./gradlew :mod:runScenes -PwithGeoforge.
- L38 `onInitialize()`
- L46 `runAndStop(server)`
- L56 `run(server)`
- L80 `packFires(p, level, at)` — Every fire of the pack must warm a player next to it when it burns, and only then.
- L101 `warmth(p, level, at, s)`
- L108 `rainWaterFire(p, level, at)`
- L126 `nether(p, server)`
- L143 `visit(p, name, wanted)` — Goes to the nearest land with that climate and logs the warmest and the coldest hour.
- L155 `find(level, wanted)`
- L168 `go(p, level, at)`
- L175 `cost(p, where)`
- L192 `pinToFourThreads()`
- L201 `round(v)`
- L203 `log(s)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/StartGameTest.java`
Game test: loads on a server without Geoforge.
<!-- auto -->
- L10 class `StartGameTest` — The mod loads on a server without Geoforge or any other mod of the pack.
- L12 `startsWithoutGeoforge(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/TestPlayers.java`
Survival server players on a fake connection, for tests.
<!-- auto -->
- L20 class `TestPlayers` — Real server players on a fake connection (the game's own mock player is always in creative).
- L21 `TestPlayers()`
- L23 `join(h, mode)`
- L25 `join(level, pos, mode)`
- L38 `leave(p)`
- L41 class `DeafConnection` — Swallows everything: mods of the pack disconnect clients that don't answer (Cardinal Components).
- L42 `DeafConnection()`
- L44 `send(packet, listener, flush)`
- L46 `disconnect(details)`
- L48 `handleDisconnection()`
<!-- /auto -->

## `mod/src/gametest/resources/`

### `mod/src/gametest/resources/fabric.mod.json`
Metadata of the test mod: lists the game test classes.

## `mod/src/main/java/com/equilibrium/mod/`

### `mod/src/main/java/com/equilibrium/mod/Equilibrium.java`
Entry point: `id()`, `LOG`, registrations.
<!-- auto -->
- L14 class `Equilibrium` — Entry point: registers everything the server side needs.
- L18 `id(path)`
- L20 `onInitialize()`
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

## `mod/src/main/java/com/equilibrium/mod/command/`

### `mod/src/main/java/com/equilibrium/mod/command/EquilibriumCommand.java`
Debug command: get, set.
<!-- auto -->
- L23 class `EquilibriumCommand` — Debug command: /equilibrium get [player] and /equilibrium set body|wetness <value> [player].
- L24 `EquilibriumCommand()`
- L26 `register()`
- L35 `value(name, min, max, BiConsumer<PlayerStat...)`
- L42 `set(source, p, BiConsumer<PlayerState, se...)`
- L48 `get(source, p)`
- L53 `describe(p)`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/net/`

### `mod/src/main/java/com/equilibrium/mod/net/StatePayload.java`
Packet: the player's own body and wetness.
<!-- auto -->
- L11 record `StatePayload` — Server to client: the receiving player's own values.
- L16 `register()`
- L18 `type()`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/player/`

### `mod/src/main/java/com/equilibrium/mod/player/PlayerState.java`
Body and wetness of a player: saved attachment, repaired on load, gone on death.
<!-- auto -->
- L12 class `PlayerState` — A player's body temperature and wetness: saved with the player, gone when they die.
- L30 `PlayerState(body, wetness)`
- L35 `of(player)`
- L38 `register()` — Loads the class, which registers the attachment.
- L40 `body()`
- L42 `wetness()`
- L44 `setBody(v)`
- L46 `setWetness(v)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/PlayerTicker.java`
Updates each player once per second, sends changes to their client.
<!-- auto -->
- L16 class `PlayerTicker` — Updates every player once per second, spread over the ticks of that second.
- L17 `PlayerTicker()`
- L22 `register()`
- L29 `tick(server)`
- L35 `update(p, seconds)` — One update covering that many seconds.
- L41 `apply(p, s, seconds)` — The same with given surroundings.
- L51 `felt(p, s)`
- L56 `target(p, s)` — The body temperature the player is heading for.
- L61 `clothing(p)` — Plan 4 reads the armour.
- L64 `active(p)` — Creative and spectator players keep their values and have no effects.
- L67 `send(p, state)` — Sends the state to the player's own client if it changed enough to show.
- L76 `resend(p)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/StageEffects.java`
Attribute modifiers, hunger, no sprinting and damage per body stage.
<!-- auto -->
- L18 class `StageEffects` — What each body stage does to the player: weaker, then slower, then damage.
- L19 `StageEffects()`
- L28 `severity(s)` — 0 fine, 1 cold or hot, 2 freezing or heat stroke, 3 critical.
- L30 `apply(p, state, seconds)`
- L44 `clear(p)`
- L46 `modifiers(p, severity)`
- L52 `set(p, attribute, amount)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/Surroundings.java`
Air, sun, rain, water, nearby fire and cover around a player. Plan 2 puts rooms in here.
<!-- auto -->
- L26 record `Surroundings` — Everything around a player that matters to the body.
- L33 `of(player)`
- L45 `hour(level)` — 0..24, 6 = sunrise.
- L48 `cover(level, pos)` — Solid blocks between a position and the sky, at most 10.
- L55 `fireWarmth(level, at)`
- L67 `burns(s)` — Looked up by name: some pack stoves have their own "lit" property, and Brewery's oven has "heat" (off, weak...
<!-- /auto -->

## `mod/src/main/resources/`

### `mod/src/main/resources/fabric.mod.json`
Mod metadata and entry points.

## `mod/src/main/resources/data/equilibrium/damage_type/`

### `mod/src/main/resources/data/equilibrium/damage_type/cold.json`
Damage type.

### `mod/src/main/resources/data/equilibrium/damage_type/heat.json`
Damage type.

## `mod/src/main/resources/data/equilibrium/tags/block/`

### `mod/src/main/resources/data/equilibrium/tags/block/warms_nearby.json`
Blocks that warm a player next to them (only when lit, if they can be).

## `mod/src/main/resources/data/minecraft/equilibrium/dimension/`

### `mod/src/main/resources/data/minecraft/equilibrium/dimension/the_end.json`
End: -5 degC.

### `mod/src/main/resources/data/minecraft/equilibrium/dimension/the_nether.json`
Nether: 60 degC, dry, hot floor 41.5.

## `mod/src/main/resources/data/minecraft/tags/damage_type/`

### `mod/src/main/resources/data/minecraft/tags/damage_type/bypasses_armor.json`
Our damage ignores armour.

### `mod/src/main/resources/data/minecraft/tags/damage_type/bypasses_enchantments.json`
Protection does not reduce our damage.

### `mod/src/main/resources/data/minecraft/tags/damage_type/no_knockback.json`
Our damage does not push.
