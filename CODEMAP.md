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
- L16 enum `Stage` — From coldest to hottest.
- L19 `felt(air, inSun, fireWarmth, wetness, humi...)` — @param fireWarmth degC from a fire next to the player
- L23 `comfortLow(c)`
- L26 `comfortHigh(c, humidity, hydrated)` — Sweating raises the limit: more in dry air and breathable clothes, not at all without water.
- L37 `target(felt, c, humidity, hydrated, air, hot...)` — The body temperature these conditions lead to.
- L45 `step(body, target, minutes, c, inWater)` — Body temperature after that many real minutes.
- L51 `stage(body)`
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

### `core/src/main/java/com/equilibrium/core/Pull.java`
A linear pull toward a temperature; pulls add up.
<!-- auto -->
- L7 record `Pull` — Something that pulls a temperature toward its own: strength k, and k times that temperature.
- L10 `to(k, temperature)`
- L12 `plus(o)`
- L15 `temperature()` — NaN for #NONE.
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/RoomHeat.java`
Room formulas: air, wall step, settled walls, sun on walls, evaporation.
<!-- auto -->
- L6 class `RoomHeat` — Air and wall temperature of a room (spec section 4).
- L7 `RoomHeat()`
- L23 record `Conditions` — What acts on a room.
- L25 `air(faces, walls, c)`
- L31 `walls(faces, heat, walls, c, hours)` — Wall temperature after some game hours with these conditions, solved exactly, so any step length is stable.
- L41 `settled(faces, c, ifSealed)` — Where the walls end without fires and coolers, or ifSealed if nothing acts on the room.
- L47 `sun(hour, clear)` — What the sun adds behind outer walls (degC).
- L52 `water(yearlyMean, humidity)` — What running water cools toward: evaporation works in dry air only.
- L54 `mix(faces, walls, p)`
- L60 `active(faces, walls, c)` — Openings plus the sources that work: a fire hotter than the air, a cooler colder than it.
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
- L57 `hotFloorNeedsHotAir()` — The Nether kills whatever you wear, but not in a cooled room.
- L64 `iceSlowsWarmingOnly()`
- L68 `assertEquals(Body.step(34, 37, 1, IRON, false)`
- L71 `stepSizeDoesNotMatter()`
- L77 `waterWorksFaster()`
- L82 `stageBorders()`
<!-- /auto -->

### `core/src/test/java/com/equilibrium/core/RoomHeatTest.java`
The spec's room tables and the stability of the wall step.
<!-- auto -->
- L13 class `RoomHeatTest` — The tables of spec section 4: a 7 x 7 x 3 room with 133 outer faces and 49 on the ground.
- L14 record `Mat`
- L21 `at(m, t, mean, amplitude, fires, coolers...)`
- L27 `day(m, mean, amplitude, fires, coolers, g...)` — Air of the last of 14 days, by hour.
- L38 `peak(day)`
- L44 `settledAir(outer, m, outside, coolers, openings)`
- L51 `summerPeak()`
- L56 `winterNight()`
- L62 `desertPeak()`
- L70 `netherShelter()`
- L76 `iceNeverWarms()`
- L80 `fireNeverCools()`
- L86 `hourStepsEqualMinuteSteps()`
- L95 `sealedRoomKeepsItsHeat()`
- L102 `settledIsWhereTheWallsEnd()`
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

### `mod/src/gametest/java/com/equilibrium/mod/test/Built.java`
Test helper: builds rooms in the air or dug out of stone.
<!-- auto -->
- L14 class `Built` — Rooms for tests, in the air above the test arena (whose barrier walls would count as walls).
- L22 `Built(level, in, width, height)`
- L30 `room(h, walls, width, height)` — A closed box of one block, floating in cleared air.
- L32 `room(level, in, walls, width, height)`
- L40 `clear()` — Leaves nothing but air.
- L43 `cave(level, in, width, height)` — The same dug out of solid stone.
- L51 `fill(block)` — Fills the inside.
- L54 `shell(out, block)` — Fills the layer of blocks that many blocks outside the first wall.
- L61 `put(p, s)`
- L64 `put(x, y, z, s)` — Relative to the first air cell.
- L66 `put(x, y, z, b)`
- L68 `at(x, y, z)`
- L70 `middle()`
- L73 `door(x, open)` — An oak door in the north wall.
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/ClimateGameTest.java`
Game tests: Nether, End and biome fallback.
<!-- auto -->
- L13 class `ClimateGameTest` — Climate without Geoforge: dimension files, then the biome.
- L15 `netherIsSixtyAndDry(h)`
- L27 `endIsCold(h)`
- L37 `vanillaOverworldFollowsTheBiome(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/MaterialGameTest.java`
Materials, airtight blocks and heat sources from the data files; bad files are skipped.
<!-- auto -->
- L16 class `MaterialGameTest` — Which blocks insulate, store, heat and cool (spec section 4).
- L17 `is(h, b, u, c)`
- L23 `materials(h)`
- L25 `is(h, Blocks.OAK_FENCE, 0.35, 1)`
- L31 `is(h, Blocks.RED_TERRACOTTA, 0.7, 14)`
- L32 `is(h, Blocks.BRICK_STAIRS, 0.7, 14)`
- L35 `is(h, Blocks.DIRT, 0.8, 6)`
- L40 `airtight(h)`
- L47 `heatSources(h)`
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

### `mod/src/gametest/java/com/equilibrium/mod/test/RoomHeatGameTest.java`
Wall heat, absence, doors, neighbours, saving, splitting and joining.
<!-- auto -->
- L18 class `RoomHeatGameTest` — Stored heat, absence and saving (spec section 4).
- L21 `scan(b)`
- L23 `room(b, walls)`
- L25 `near(h, got, want, by, what)`
- L27 `after(b, walls, ticks)`
- L34 `fireWarmsAirAtOnceWallsSlowly(h)`
- L49 `absence(h)`
- L66 `furnaceDoesNotBurnAlone(h)`
- L82 `doorsAndNeighbours(h)`
- L105 `openDoorLetsTheColdIn(h)`
- L118 — saving
- L120 `saved(s, h)`
- L122 `loaded(t, h)`
- L125 `saveAndLoad(h)`
- L139 `badSavesAreSkipped(h)`
- L152 `split(b, wall)`
- L155 `splitAndJoin(h)`
- L173 `oldestRoomGoesFirst(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/RoomPlayerGameTest.java`
What a room does to the player in it; the room commands.
<!-- auto -->
- L21 class `RoomPlayerGameTest` — What a room does to the player in it (spec sections 4, 5 and 9).
- L22 `waitForRoom(p)`
- L25 `roomAirReachesTheBody(h)`
- L38 `fireBehindWall(h)`
- L57 `nether(b, air)` — The Nether's climate in a room of the given air.
- L62 `iceRoomHealsInTheNether(h)`
- L74 `commands(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/RoomScanGameTest.java`
Finding rooms: openings, roof edges, stairs, lining, ground, sources, unloaded chunks.
<!-- auto -->
- L21 class `RoomScanGameTest` — Finding rooms (spec section 4).
- L24 `scan(b)`
- L26 `near(h, got, want, what)`
- L28 `room(h, b, cells, openings)`
- L37 `plainRoom(h)`
- L50 `doorAndWindow(h)`
- L66 `holeUnderRoofEdge(h)`
- L80 `chimney(h)`
- L91 `pillarInside(h)`
- L103 `stairRoof(h)`
- L121 `leavesAreNoRoof(h)`
- L129 `linedWall(h)`
- L139 `groundFloor(h)`
- L150 `sources(h)`
- L172 `startInsideABlock(h)`
- L182 `unloaded(h)` — A tunnel that runs out of the loaded chunks.
- L197 `tooBigIsOpenSpace(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/RoomScenes.java`
Houses in each climate against the formulas, a village, and the cost with 8 players.
<!-- auto -->
- L34 class `RoomScenes` — The room scenes of plan 2: houses in each climate against the bare formulas, and what rooms cost with 8 pla...
- L35 `RoomScenes()`
- L41 `finish()`
- L43 — houses
- L45 `houses(level, where, land)`
- L55 `desertHouses(level, land)`
- L66 `house(level, name, land, wall, lining, fire...)` — 7 x 7 x 3 on solid ground.
- L95 `cool(b, cooler, n)`
- L104 `run(level, s)` — Five days in the room: air at 15:00 and 3:00, then outside at the same times.
- L117 — below ground and in the Nether
- L119 `underground(level, land)`
- L129 `nether(nether)`
- L143 `report(level, name, b)`
- L151 — a house the world built
- L153 `village(level, from)`
- L180 — cost
- L183 `cost(level, land, cave)` — Six players in three houses, one of them changing a wall every second, and two running through a cave.
- L238 `round(v)`
- L240 `log(s)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/RoomsGameTest.java`
Which room a player is in, rescans and their limits, putting away, the save file.
<!-- auto -->
- L26 class `RoomsGameTest` — Which room a player is in, and when it is looked at again.
- L28 class `Home` — A 5 x 5 x 3 room with a player in it whose room has been found.
- L35 `Home(h, walls)`
- L42 `found()`
- L49 `split(wall)`
- L51 `doorInside(open)`
- L57 `move(x, y, z)`
- L62 `done(s)`
- L65 `eachTick(s, ticks, what)`
- L74 `twoPlayersAdvanceOnce(h)`
- L88 `outdoorsHasNoRoom(h)`
- L97 `brokenWallIsSeen(h)`
- L110 `doorsAndLightsDoNotRescan(h)`
- L126 `neighbourIsFoundThroughDoor(h)`
- L142 `headInDoorwayKeepsRoom(h)`
- L155 `restart(h)`
- L169 `saveFile(h)` — Through the real save file, with the room still in use.
- L184 `unusedRoomIsPutAwayAsItWas(h)` — Its chunks may be unloaded by then, with the fire in it.
- L196 `manyChangesFewScans(h)`
- L206 `cavesAreRarelyScanned(h)`
- L211 `eachTick(h.startSequence()`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/Scenes.java`
Unattended scene run on a real server: climates, depth, fire, rain, Nether time, cost of an update.
<!-- auto -->
- L44 class `Scenes` — The fixed scenes of docs/testing.md on a real server: ./gradlew :mod:runScenes -PwithGeoforge.
- L48 `onInitialize()`
- L56 `runAndStop(server)`
- L66 `run(server)`
- L98 `packFires(p, level, at)` — Every fire of the pack must warm a player next to it when it burns, and only then.
- L121 `packMaterials()` — Which group the pack's wall blocks land in, and what lands in none.
- L141 `warmth(p, level, at, s)`
- L148 `rainWaterFire(p, level, at)`
- L166 `nether(p, server)`
- L183 `visit(p, name, wanted)` — Goes to the nearest land with that climate and logs the warmest and the coldest hour.
- L195 `find(level, wanted)`
- L208 `go(p, level, at)`
- L215 `cost(p, where)`
- L232 `scanCost(level, at)`
- L251 `scanCost(level, what, at, kind)`
- L265 `noise()` — The same number of runs of plain arithmetic: its outliers are the machine's, not ours.
- L278 `pinToFourThreads()`
- L287 `round(v)`
- L289 `log(s)`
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
- L16 class `Equilibrium` — Entry point: registers everything the server side needs.
- L20 `id(path)`
- L22 `onInitialize()`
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

### `mod/src/main/java/com/equilibrium/mod/climate/Outdoors.java`
Weather and time at a position, before walls and roofs.
<!-- auto -->
- L16 record `Outdoors` — Weather and time around a position, before walls and roofs.
- L20 `at(level, pos)`
- L27 `earlier(hours, days)` — The same place some hours earlier, in dry weather.
- L32 `air(cover)` — Air under that many solid blocks.
- L35 `rock()` — Temperature of the ground.
- L37 `humidity()`
- L40 `dryHumidity()` — The same without rain.
- L42 `sunUp()`
- L45 `sunOnWalls()` — What the sun adds to outer walls.
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/command/`

### `mod/src/main/java/com/equilibrium/mod/command/EquilibriumCommand.java`
Debug command: get, set.
<!-- auto -->
- L31 class `EquilibriumCommand` — Debug command: /equilibrium get|room [player] and /equilibrium set body|wetness|walls <value> [player].
- L32 `EquilibriumCommand()`
- L34 `register()`
- L49 `value(name, min, max, BiConsumer<PlayerStat...)`
- L56 `set(source, p, BiConsumer<PlayerState, se...)`
- L62 `get(source, p)`
- L67 `room(source, p)`
- L72 `setWalls(source, p, v)`
- L79 `describeRoom(p)`
- L98 `describe(p)`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/mixin/`

### `mod/src/main/java/com/equilibrium/mod/mixin/ServerLevelMixin.java`
Tells Rooms about every changed block.
<!-- auto -->
- L14 class `ServerLevelMixin` — Fabric has no event for changed blocks.
- L16 `equilibrium$blockChanged(pos, old, now, ci)`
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
- L25 record `Surroundings` — Everything around a player that matters to the body.
- L29 `of(player)`
- L41 `cover(level, pos)` — Solid blocks between a position and the sky, at most 10.
- L48 `fireWarmth(level, at, rooms, room)`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/room/`

### `mod/src/main/java/com/equilibrium/mod/room/BlockGroups.java`
Values for groups of blocks from data files: tag, name pattern, break sound.
<!-- auto -->
- L35 class `BlockGroups` — Values for groups of blocks: data/<ns>/equilibrium/<folder>/<name>.json.
- L36 record `Group`
- L38 record `Match`
- L50 `BlockGroups(name, Function<ResourceLocation, codec)` — @param codec for the file's values, given the group's id
- L61 `of(block)` — Null if no group has the block.
- L67 `find(block)`
- L75 `first(p)`
- L77 `load(name, manager)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Doors.java`
Anything with an "open" property.
<!-- auto -->
- L7 class `Doors` — Anything with an "open" property, looked up by name: pack mods bring their own.
- L8 `Doors()`
- L10 `canOpen(s)`
- L12 `isOpen(s)`
- L17 `property(s)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/HeatSource.java`
One kind of fire, ice or running water.
<!-- auto -->
- L16 record `HeatSource` — A kind of block that heats or cools the room it touches.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/HeatSources.java`
Which block is which source, and whether it burns.
<!-- auto -->
- L12 class `HeatSources` — Fires, ice and running water: data/<ns>/equilibrium/heat_source/.
- L13 `HeatSources()`
- L17 `register()`
- L19 `codec(id)`
- L31 `of(s)` — The kind of source, burning or not, or null.
- L39 `burning(s)` — Looked up by name: some pack stoves have their own "lit" property, and Brewery's oven has "heat" (off, weak...
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Material.java`
u, c and airtight of a wall block.
<!-- auto -->
- L10 record `Material` — What a wall block does.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Materials.java`
Which material a block is; doors and windows.
<!-- auto -->
- L10 class `Materials` — Wall materials: data/<ns>/equilibrium/material/.
- L11 `Materials()`
- L25 `register()`
- L27 `of(s)`
- L33 `airtight(s)` — Stops air whatever its shape.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Room.java`
A scanned room and the heat in its walls; catches up after absence.
<!-- auto -->
- L17 class `Room` — A room and the heat in its walls.
- L25 `Room(scan, walls, time)` — @param time game time the wall temperature belongs to
- L31 `scan()`
- L33 `walls()`
- L35 `setWalls(v)`
- L38 `air()` — Air at the last #advance.
- L41 `outside()` — Air outdoors at the last #advance.
- L43 `time()`
- L51 `advance(level, now, known)` — Brings the room to a game time.
- L69 `settled(level, scan)` — Wall temperature of a room nobody heats, at the climate's mean.
- L80 record `Around` — What surrounds the room right now, before temperatures: pulls toward known rooms, and strengths toward spac...
- L81 `openings(out, rock)`
- L83 `losses(out, sunny, rock, shape)`
- L88 `around(level, known)`
- L114 `sheltered(cover)` — A loft keeps some heat; a cave or the Nether does not.
- L116 `conditions(a, o, someoneHere)`
- L127 `openDoors(level)`
- L133 `burns(level, s)`
- L141 `loaded(level, pos)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/RoomScan.java`
Flood fill from a position, then a look behind every wall.
<!-- auto -->
- L26 class `RoomScan` — Spreads through the air from a position until walls stop it, then looks behind the walls (spec section 4).
- L27 enum `Kind`
- L39 record `Link` — A wall with a covered space behind it.
- L42 record `Door` — One door, trapdoor, gate or shutter block, open or closed.
- L45 record `Source` — One source; a stove of several blocks burns if any of them does.
- L69 `RoomScan(level, start)`
- L74 `of(level, start)`
- L85 `kind()`
- L87 `start()`
- L90 `cells()` — The room's air, or for an open space the part that was looked at.
- L93 `shape()` — Null unless a room.
- L95 `links()`
- L97 `doors()`
- L99 `sources()`
- L102 `hasSource(p)` — Whether a source at that position heats or cools this room.
- L104 `spread()`
- L140 `stops(s, p, side)`
- L142 `lookBehindWalls()`
- L183 `isDoor(s)`
- L185 `source(p, s)`
- L191 `countSources()` — Joins the blocks of one stove and leaves out what is over the limit.
- L210 `outdoors(x, y, z)` — Open to the sky, or under a roof edge: the next cell in a straight line is open and so is the one after it ...
- L223 `passes(x, y, z, d)`
- L233 `openToSky(level, p)` — Nothing solid above; leaves don't count.
- L236 `sky(x, y, z)` — False where nothing is loaded.
- L241 `known(p)`
- L246 `state(p)`
- L253 `chunk(x, z)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/RoomShape.java`
A room in numbers.
<!-- auto -->
- L13 record `RoomShape` — A room in numbers, for com.equilibrium.core.RoomHeat.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/RoomStore.java`
Saved heat of rooms nobody uses.
<!-- auto -->
- L27 class `RoomStore` — The wall temperatures of rooms nobody is in, saved with the level.
- L32 class `Entry`
- L39 `Entry(samples, cells, walls, time)`
- L52 `RoomStore()`
- L54 `of(level)`
- L56 `of(files)`
- L60 `setLive(rooms)`
- L63 `isDirty()` — The heat of rooms in use changes all the time.
- L65 `size()`
- L68 `save(r)` — Puts a room away.
- L79 `restore(scan, settled, now)` — The room for a scan: the heat of the rooms it overlaps, by the cells they share, which is then gone from th...
- L105 `entry(r)`
- L114 `add(e)`
- L125 `remove(e)`
- L130 `save(tag, registries)`
- L139 `write(e)`
- L148 `load(tag, registries)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Rooms.java`
Rooms in use per level: lookup, scan limits, changed blocks, putting away.
<!-- auto -->
- L29 class `Rooms` — The rooms in use in a level: finds the one a player is in, watches it for changed blocks and puts it into t...
- L38 class `Live`
- L45 `Live(room, sections, now)`
- L52 class `Seen`
- L67 `Rooms(level)`
- L73 `register()`
- L84 `of(level)`
- L87 `scans()` — All scans since the game started.
- L89 `inUse()`
- L96 `at(pos)` — The known room at a position, or null.
- L98 `at(pos)`
- L104 `at(p)` — The room a player's head is in, up to date to the second; null outdoors, in caves and until its turn to be ...
- L117 `find(eye, seen, now)`
- L135 `beside(eye, last)` — The last room if it is right next to this position: heads pass through doors, beds and water.
- L142 `scan(pos)` — Null if another scan was made in this tick.
- L154 `neighbours(l, now)` — Keeps the rooms next door going and has the unknown ones behind doors looked at.
- L166 `keep(other, from, now)`
- L172 `advance(l, now)`
- L175 `tick()` — Once per game tick.
- L194 `add(s, now)` — Takes the heat of the rooms it replaces.
- L210 `drop(l)` — Puts a room into the store as it was last seen: its chunks may be gone by now, and it catches up when it is...
- L221 `forget()` — Puts all rooms into the store.
- L223 `sections(s)`
- L234 — changed blocks
- L237 `changed(level, pos, old, now)` — Called for every block that changes on the server, so the usual answer has to be quick.
- L252 `same(level, pos, a, b)` — Whether a scan would see no difference.
<!-- /auto -->

## `mod/src/main/resources/`

### `mod/src/main/resources/equilibrium.mixins.json`
TODO: summary.

### `mod/src/main/resources/fabric.mod.json`
Mod metadata and entry points.

## Stale entries

### `mod/src/gametest/resources/data/eqtest/equilibrium/heat_source/joined.json`
TODO: summary.

### `mod/src/gametest/resources/data/eqtest/equilibrium/material/a_missing.json`
TODO: summary.

### `mod/src/gametest/resources/data/eqtest/equilibrium/material/a_pattern.json`
TODO: summary.

### `mod/src/gametest/resources/data/eqtest/equilibrium/material/a_zero.json`
TODO: summary.

### `mod/src/gametest/resources/data/eqtest/tags/block/heat_source/joined.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/damage_type/cold.json`
Damage type.

### `mod/src/main/resources/data/equilibrium/damage_type/heat.json`
Damage type.

### `mod/src/main/resources/data/equilibrium/equilibrium/airtight/doors_and_windows.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/blue_ice.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/campfire.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/fireplace.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/furnace.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/lava.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/magma.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/packed_ice.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/running_water.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/heat_source/stove.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/material/clay.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/material/glass.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/material/metal.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/material/soft.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/material/stone.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/equilibrium/material/wood.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/airtight/doors_and_windows.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/blue_ice.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/campfire.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/fireplace.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/furnace.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/lava.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/magma.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/packed_ice.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/running_water.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/heat_source/stove.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/material/clay.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/material/glass.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/material/metal.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/material/soft.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/material/stone.json`
TODO: summary.

### `mod/src/main/resources/data/equilibrium/tags/block/material/wood.json`
TODO: summary.

### `mod/src/main/resources/data/minecraft/equilibrium/dimension/the_end.json`
End: -5 degC.

### `mod/src/main/resources/data/minecraft/equilibrium/dimension/the_nether.json`
Nether: 60 degC, dry, hot floor 41.5.

### `mod/src/main/resources/data/minecraft/tags/damage_type/bypasses_armor.json`
Our damage ignores armour.

### `mod/src/main/resources/data/minecraft/tags/damage_type/bypasses_enchantments.json`
Protection does not reduce our damage.

### `mod/src/main/resources/data/minecraft/tags/damage_type/no_knockback.json`
Our damage does not push.

### `mod/src/main/resources/data/equilibrium/tags/block/warms_nearby.json`
Blocks that warm a player next to them (only when lit, if they can be).
