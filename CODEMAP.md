# Equilibrium code map

Lookup index: grep this file for a path or symbol, then open the source at the listed line. Never read it whole.
Refresh after changing code: `python tools/codemap.py`. It keeps the summaries, updates line numbers and adds `TODO` stubs for new files.

## Quick index

| Looking for | Go to |
|---|---|
| Any formula or constant (air, depth heat, body, wetness) | `core/` |
| Where the climate comes from | `mod/climate/` |
| Player state, once-per-second update, effects | `mod/player/` |
| Water boiler and filterer | `mod/machine/` |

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
- L18 enum `Stage` — From coldest to hottest.
- L21 `felt(air, inSun, fireWarmth, wetness, humi...)` — @param fireWarmth degC from a fire next to the player
- L26 `sun(humidity)` — What the open sky adds on a clear day: little haze in dry air, so more.
- L28 `comfortLow(c)`
- L31 `sweatFrom(c)` — The upper limit without sweating.
- L34 `comfortHigh(c, humidity, hydrated)` — Sweating raises the limit: more in dry air and breathable clothes, not at all without water.
- L45 `target(felt, c, humidity, hydrated, air, hot...)` — The body temperature these conditions lead to.
- L53 `step(body, target, minutes, c, inWater)` — Body temperature after that many real minutes.
- L59 `stage(body)`
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/Cause.java`
The main reason a body drifts from 37: the one factor whose removal closes at least a third of the gap, else the air.
<!-- auto -->
- L4 enum `Cause` — The main reason why a body leaves 37 degC: the one thing that would help most if it were gone.
- L11 `of(air, inSun, fireWarmth, wetness, humi...)` — Parameters as in Body#felt and Body#target; foodWarmth is degC from food and drink.
- L33 `present(x, inSun, fireWarmth, wetness, c, hyd...)` — Whether there is anything to take away.
- L46 `gap(air, inSun, fireWarmth, wetness, humi...)` — How far from normal the body would end.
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
- L54 `mix(faces, walls, k, kt)`
- L60 `active(faces, walls, c)` — Openings plus the sources that work: a fire hotter than the air, a cooler colder than it.
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/Signs.java`
Strength of frost, heat glow and droplets, and the pause between body sounds, from the body state.
<!-- auto -->
- L4 class `Signs` — How strongly a player is told about their body: 0 not at all, 1 at the point where damage starts (spec sect...
- L5 `Signs()`
- L11 `frost(body)`
- L13 `heat(body)`
- L15 `droplets(wetness)`
- L18 `secondsBetweenSounds(s)` — 0 = silent.
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/Thirst.java`
Thirst bar formulas: loss per minute, limits, whole points shown, position on screen.
<!-- auto -->
- L4 class `Thirst` — The thirst bar (spec section 7).
- L5 `Thirst()`
- L17 `perMinute(felt, humidity, c, sprinting, ill)` — Points lost per real minute.
- L24 `shown(thirst)` — Whole points on the bar.
- L27 `barTop(screenHeight, mountRows, bubbles)` — Top of the bar on a screen that high: above hunger or the rows of mount hearts, and above the air bubbles.
<!-- /auto -->

### `core/src/main/java/com/equilibrium/core/WaterQuality.java`
Salty, dirty, boiled, clean: illness chance, points per gulp, boiling and filtering.
<!-- auto -->
- L4 enum `WaterQuality` — What kind of water it is, worst first (spec section 7).
- L5 `SALTY(0, -2)`
- L12 `WaterQuality(illness, points)`
- L18 `illness()` — Chance per gulp.
- L21 `points()` — What a gulp does to the thirst bar.
- L23 `boiled()`
- L26 `filtered()` — The filter only helps against what is left after boiling.
- L28 `worst(a, b)`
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
- L29 `sun()`
- L35 `comfortIsExactlyNormal()`
- L39 `fireWarms()`
- L44 `netherMinutes(c)` — Minutes from 37 to damage in the Nether (60 degC, humidity 0, hot floor 41.5).
- L50 `iceBuysTimeInTheNether()`
- L57 `noClothingMakesTheNetherLivable()`
- L63 `hotFloorNeedsHotAir()` — The Nether kills whatever you wear, but not in a cooled room.
- L70 `iceSlowsWarmingOnly()`
- L74 `assertEquals(Body.step(34, 37, 1, IRON, false)`
- L77 `stepSizeDoesNotMatter()`
- L83 `waterWorksFaster()`
- L88 `stageBorders()`
<!-- /auto -->

### `core/src/test/java/com/equilibrium/core/CauseTest.java`
Which cause wins in typical situations.
<!-- auto -->
- L8 class `CauseTest` — What a player is told to change first.
- L11 `cause(air, sun, fire, wet, humidity, c, hyd...)`
- L15 `fine()`
- L17 `wetInCold()`
- L19 `iceInCold()`
- L21 `polarNight()`
- L23 `ironInSun()`
- L25 `byTheFire()`
- L27 `woolInSummer()`
- L29 `noWater()`
- L32 `ironInCold()` — Cold clothes are never the reason to freeze, only a lack of them, which the air stands for.
- L34 `nether()`
<!-- /auto -->

### `core/src/test/java/com/equilibrium/core/DaysTest.java`
Whole days outdoors per climate and outfit: the balance at a glance.
<!-- auto -->
- L9 class `DaysTest` — Whole days outdoors in each climate: the balance of the mod at a glance.
- L15 `day(climate, c)` — Lowest and highest body temperature on the third dry day, always under the open sky.
- L25 `hottest(expected, climate, c)`
- L27 `coldest(expected, climate, c)`
- L29 `springIsFree()`
- L34 `desertsPunishTheWrongClothes()`
- L46 `summerAndJungle()`
- L53 `polarLandNeedsFurs()`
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

### `core/src/test/java/com/equilibrium/core/SignsTest.java`
Start and full strength of each sign.
<!-- auto -->
- L8 class `SignsTest` — How strongly the screen and the ears are told (spec section 10).
- L9 `frost()`
- L16 `heat()`
- L23 `droplets()`
- L29 `sounds()`
<!-- /auto -->

### `core/src/test/java/com/equilibrium/core/ThirstTest.java`
Tests of thirst and water quality against spec section 7.
<!-- auto -->
- L9 class `ThirstTest` — Spec section 7.
- L12 `loss(felt, humidity, c, sprinting, ill)`
- L14 `restIsTwoDays()`
- L21 `heat()`
- L29 `perDay(mean, humidity)` — Points lost at rest in one game day (20 minutes) in the open.
- L38 `pointsPerDay()`
- L44 `boilThenFilter()`
- L53 `chancesAndPoints()`
- L62 `barPosition()` — Above hunger, or above the hearts of a mount; one row higher while the air bubbles show.
- L70 `shownPoints()`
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

### `mod/src/client/java/com/equilibrium/mod/client/BodyIcon.java`
Icon in the inventory picture with the body tooltip.
<!-- auto -->
- L15 class `BodyIcon` — A small icon in the inventory's player picture; pointing at it tells everything about the body.
- L16 `BodyIcon()`
- L25 `icon(name)`
- L27 `register()`
- L33 `render(s, g, mouseX, mouseY)`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/BodySounds.java`
Chattering teeth and pounding heart, client only.
<!-- auto -->
- L15 class `BodySounds` — Chattering teeth in the cold, a pounding heart in the heat: more often the worse it is.
- L16 `BodySounds()`
- L25 `sound(name)`
- L27 `register()`
- L29 `tick(mc)`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/ClientState.java`
Client copy of the own player's values.
<!-- auto -->
- L9 class `ClientState` — Keeps the own player's PlayerState as last sent by the server, so shared code can read it on both sides.
- L10 `ClientState()`
- L12 `register()`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/EquilibriumClient.java`
Client entry point.
<!-- auto -->
- L12 class `EquilibriumClient` — Client entry point.
- L17 `settings()`
- L19 `onInitializeClient()`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/HandDrinking.java`
Asks the server for a gulp of open water while sneaking with an empty hand.
<!-- auto -->
- L12 class `HandDrinking` — Asks the server for a gulp while use is held, sneaking, with an empty hand, at open water.
- L13 `HandDrinking()`
- L18 `register()`
- L20 `tick(mc)`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/ItemLooks.java`
Filled or empty container model; water lines in tooltips.
<!-- auto -->
- L17 class `ItemLooks` — Containers look different with water inside, and tooltips tell what it is.
- L18 `ItemLooks()`
- L20 `register()`
- L25 `withOurs(stack, lines)` — The lines of a tooltip with ours right below the name.
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/MachineScreen.java`
The screen of both machines: flame, bubbles, drip, and what an empty slot wants.
<!-- auto -->
- L13 class `MachineScreen` — The screen of both machines.
- L17 record `Part` — A picture that shows a share of itself.
- L18 `Part(name, x, y, width, height)`
- L21 `shown(part, of)` — @param of 0 while there is nothing to show
- L23 `fromBottom(g, left, top, part, of)`
- L28 `fromTop(g, left, top, part, of)`
- L36 `MachineScreen(menu, inventory, title)`
- L41 `render(g, mouseX, mouseY, delta)`
- L46 `renderBg(g, delta, mouseX, mouseY)`
- L55 `renderTooltip(g, mouseX, mouseY)`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/ScreenEffects.java`
Draws frost, heat and droplets, fading in and out.
<!-- auto -->
- L24 class `ScreenEffects` — Frost, heat and droplets at the edges of the screen, below the rest of the HUD.
- L25 `ScreenEffects()`
- L34 `texture(name)`
- L37 `render(g, delta)` — At the end of the game's own overlays, so not with the HUD hidden.
- L53 `draw(g, texture, colour, alpha)` — Not with GuiGraphics.blit: ImmediatelyFast draws that with a shader that drops everything below 10% opacity...
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/SettingsScreen.java`
The player settings screen and its button in Options.
<!-- auto -->
- L18 class `SettingsScreen` — The player's own settings, behind a button in the top right corner of the game's options.
- L22 `SettingsScreen(last)`
- L25 `register()` — Also called when the window is resized, with the button still there.
- L39 `tooltip(key)`
- L41 `addOptions()`
- L49 `removed()`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/ThirstBar.java`
Draws the thirst bar above hunger.
<!-- auto -->
- L29 class `ThirstBar` — Ten drops above hunger, green while ill.
- L30 `ThirstBar()`
- L36 `icon(name)`
- L38 `register()`
- L40 `render(g, delta)`
- L65 `quad(b, pose, x, y, s)`
- L73 `mountRows(p)` — Rows of hearts that a mount shows in place of hunger.
<!-- /auto -->

## `mod/src/client/java/com/equilibrium/mod/client/mixin/`

### `mod/src/client/java/com/equilibrium/mod/client/mixin/ContainerScreenAccessor.java`
Position of a container panel.
<!-- auto -->
- L9 interface `ContainerScreenAccessor` — Where a container's panel is; it moves with the recipe book.
- L10 `equilibrium$left()`
- L12 `equilibrium$top()`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/mixin/GuiMixin.java`
Draws the screen effects behind the HUD.
<!-- auto -->
- L14 class `GuiMixin` — Fabric's HUD event for 1.21.1 comes after everything else, but these belong below the hotbar.
- L16 `equilibrium$screenEffects(g, delta, ci)`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/mixin/ItemStackTooltipMixin.java`
Adds our lines to every tooltip, whatever other mods do.
<!-- auto -->
- L16 class `ItemStackTooltipMixin` — Our tooltip lines.
- L18 `equilibrium$lines(context, player, flag, original)`
<!-- /auto -->

### `mod/src/client/java/com/equilibrium/mod/client/mixin/LocalPlayerMixin.java`
No sprinting while freezing or with heat stroke.
<!-- auto -->
- L14 class `LocalPlayerMixin` — No sprinting while freezing or with heat stroke.
- L16 `equilibrium$tooWeakToSprint(cir)`
<!-- /auto -->

## `mod/src/client/resources/`

### `mod/src/client/resources/equilibrium.client.mixins.json`
Client mixin list.

## `mod/src/gametest/java/com/equilibrium/mod/room/`

### `mod/src/gametest/java/com/equilibrium/mod/room/Compare.java`
The fast room code against the plain code: scans, cover, fire warmth, block traits. Null = they agree.
<!-- auto -->
- L16 class `Compare` — The fast code against the plain code it replaced.
- L17 `Compare()`
- L20 `scan(level, at)` — The scan from one position.
- L39 `close(a, b)` — Sums may differ in the last digits.
- L44 `sources(all)`
- L47 `cover(level, at)` — Solid blocks above.
- L55 `fireWarmth(p, room)` — The warmth of the nearest fire, as it was first written.
- L72 `traits(level, at, s)` — What is remembered about a block state.
- L84 `same(level, at, a, b)` — Whether swapping two blocks matters to a scan.
- L88 `plainSame(level, pos, a, b)`
- L101 `burning(s)`
- L109 `open(s)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/room/ReferenceScan.java`
The room scan as first written: slow and plain, the reference for `RoomScanner`.
<!-- auto -->
- L28 class `ReferenceScan` — The scan as it was first written: slower, but plain.
- L51 `ReferenceScan(level, start)`
- L56 `of(level, start)`
- L67 `kind()`
- L69 `start()`
- L72 `cells()` — The room's air, or for an open space the part that was looked at.
- L75 `shape()` — Null unless a room.
- L77 `links()`
- L79 `doors()`
- L81 `sources()`
- L84 `hasSource(p)` — Whether a source at that position heats or cools this room.
- L86 `spread()`
- L122 `stops(s, p, side)`
- L124 `lookBehindWalls()`
- L165 `isDoor(s)`
- L167 `source(p, s)`
- L173 `countSources()` — Joins the blocks of one stove and leaves out what is over the limit.
- L192 `outdoors(x, y, z)` — Open to the sky, or under a roof edge: the next cell in a straight line is open and so is the one after it ...
- L205 `passes(x, y, z, d)`
- L214 `cover(level, pos)`
- L222 `openToSky(level, p)` — Nothing solid above; leaves don't count.
- L225 `sky(x, y, z)` — False where nothing is loaded.
- L230 `known(p)`
- L235 `state(p)`
- L242 `chunk(x, z)`
<!-- /auto -->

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

### `mod/src/gametest/java/com/equilibrium/mod/test/ClientSettingsGameTest.java`
Defaults, saving, clamping and broken settings files.
<!-- auto -->
- L12 class `ClientSettingsGameTest` — Reading and writing the player's own settings: a broken file never stops the game.
- L13 `read(text)`
- L23 `same(h, s, effects, sounds, exact, what)`
- L28 `defaults(h)`
- L36 `roundTrip(h)`
- L51 `clamps(h)`
- L58 `broken(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/ClimateGameTest.java`
Game tests: Nether, End and biome fallback.
<!-- auto -->
- L13 class `ClimateGameTest` — Climate without Geoforge: dimension files, then the biome.
- L15 `netherIsSixtyAndDry(h)`
- L27 `endIsCold(h)`
- L37 `vanillaOverworldFollowsTheBiome(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/ClothingGameTest.java`
Tests of armour values and their effect.
<!-- auto -->
- L22 class `ClothingGameTest` — Spec section 9: armour keeps heat in or lets it out.
- L27 `wearing(h, pieces)`
- L33 `open(air, humidity, sun)`
- L39 `near(h, got, want, by, what)`
- L42 `sets(h)`
- L52 `target(h)`
- L64 `changesAtOnce(h)`
- L77 `tooltip(h)`
- L85 `text(s)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/CostScenes.java`
Where the time and memory of an update go, part by part ("SCENE part" lines).
<!-- auto -->
- L20 class `CostScenes` — Where the time of an update goes, part by part, with the memory each part uses up: "SCENE part" lines.
- L21 `CostScenes()`
- L27 `run(level, land, cave)` — @param cave a position in an open space
- L59 `rebuild(level, p, house)` — A wall block that comes and goes: each time the room is scanned and replaced.
- L76 `parts(p, where)`
- L80 `measure(", effects", ()`
- L89 `ticks(level, p, what, run)` — Real ticks for one player, time moved by hand, so scans happen as often as in a game.
- L111 `settle(p)`
- L117 `go(p, at)`
- L119 `measure(what, r)`
- L133 `log(what, ns, bytes)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/EatingGameTest.java`
Tests of eating and drinking.
<!-- auto -->
- L31 class `EatingGameTest` — Spec section 8: food and drink quench, dry, warm and cool.
- L35 `hungry(h, thirst, held)`
- L41 `thirst(p)`
- L43 `warmth(p)`
- L45 `near(h, got, want, what)`
- L47 `bite(p, at)`
- L52 `drinks(h)`
- L68 `lastOfStack(h)` — The stack is empty once the last one is eaten, but it still counts.
- L85 `bottleOnlyOnce(h)`
- L95 `replaces(h)`
- L106 `staysOnTheBar(h)`
- L118 `thirstyButNotHungry(h)` — With a full stomach, something watery still goes down while the bar has room; bread does not.
- L133 `cake(h)`
- L148 `saved(h)`
- L160 `creative(h)`
- L170 `tooltip(h)`
- L182 `text(s)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/ItemScenes.java`
Scenes with the pack: all food, bites, recipes, outfits.
<!-- auto -->
- L37 class `ItemScenes` — Food, armour and linings with the whole pack.
- L38 `ItemScenes()`
- L40 `none(bad, what)`
- L43 `complete()` — Every food, drink and wearable has values, and the files name nothing that is gone.
- L54 `reset(p, at, food)`
- L65 `got(p, v)`
- L71 `eatEverything(p, at)` — Finishes every food and drink of the pack once: quenching ones on a full stomach, the others hungry.
- L96 `bites(p, at)` — A bite of every block that has bites, cuts or servings.
- L126 `tableSet(p, at)` — A hot dish and a dry one, served on Candlelight's table set.
- L151 `recipes(level)` — No recipe of the pack uses a piece of armour and a lining, or lined armour and shears.
- L172 `outfit(level, armour, lining)` — Four pieces, lined; null if the pack lacks them.
- L187 `wear(p, outfit)`
- L192 `outfits(p, where)` — Where the body is heading in each outfit, here and now.
- L207 `dress(p)` — What the cost is measured in: the most there is to add up.
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/KindsGameTest.java`
Tests of food and clothing values and their packet.
<!-- auto -->
- L28 class `KindsGameTest` — Spec sections 8 and 9: values of food and clothing.
- L29 `food(h, s, hydration, warmth)`
- L33 `clothing(h, s, insulation, breathability)`
- L38 `missing(namespace)` — Foods, drinks and wearables of this namespace (null: all) without a listed kind.
- L53 `values(h)`
- L66 `pieces(h)`
- L79 `tagAndOrder(h)` — The test mod tags a stick and an apple as soup, and lists the apple a second time.
- L87 `payload(h)`
- L99 `vanillaComplete(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/LiningGameTest.java`
Tests of linings, shears and the loom.
<!-- auto -->
- L43 class `LiningGameTest` — Spec section 9: linings, and wool cloth from the loom.
- L44 `grid(s)`
- L47 `craft(h, s)` — Empty if there is no such recipe.
- L51 `lined(h, piece, lining)`
- L57 `wearing(h, set, lining)`
- L63 `same(h, got, want, what)`
- L66 `lines(h)`
- L77 `keepsEverything(h)` — Everything else on the piece survives, both ways.
- L91 `whatFits(h)`
- L105 `unlines(h)`
- L119 `ice(h)` — Spec: 24 minutes in the Nether until damage.
- L132 `atLoom(h, held, mode)`
- L141 `cloths(p)`
- L144 `loom(h)`
- L159 `clothFilters(h)`
- L165 `tooltip(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/MachineGameTest.java`
Tests of the boiler, the filterer, hoppers and menus; time is driven by hand.
<!-- auto -->
- L49 class `MachineGameTest` — Spec section 7, machines.
- L53 `place(h, block)`
- L58 `run(e, ticks)`
- L60 `bottle(q)`
- L66 `water(h, e, gulps, q, what)`
- L71 `craft(h, grid)`
- L76 — boiler
- L78 `boilerRecipe(h)` — ---- boiler
- L85 `boilsPerGulp(h)`
- L106 `coalDoesSixteen(h)`
- L122 `boilerRefuses(h)`
- L133 `swapLosesProgress(h)`
- L149 `savedMidway(h)`
- L163 `lavaGivesBucket(h)`
- L174 `breakingDropsAll(h)`
- L187 `boilerHoppers(h)`
- L200 `boilerWarmsRoom(h)`
- L213 — filterer
- L215 `materials(e, count)` — ---- filterer Slots 1 to 3 with that many of each material.
- L221 `left(e)`
- L224 `filtererRecipe(h)`
- L231 `filters(h)`
- L253 `filtererNeedsEverything(h)`
- L274 `filtererAccepts(h)`
- L286 `rainNeedsOnlyFilter(h)`
- L302 `filtererHoppers(h)`
- L314 — screens
- L315 `quickMove(p, s)` — ---- screens
- L321 `open(h, p)` — Opens the machine by clicking the block.
- L328 `menus(h)`
- L356 `boilerMenu(h)`
- L372 `culledSidesAreClosed(h)` — More Culling takes a "cullface" as a promise that the block closes that side, and leaves out what is behind...
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/MachineScenes.java`
Machine part of the scenes: pack recipes and fabrics, the way of the water, heat, cost.
<!-- auto -->
- L28 class `MachineScenes` — The machine part of Scenes: recipes and fabrics of the pack, the way of the water, heat and cost.
- L29 `MachineScenes()`
- L34 `recipes(level)`
- L43 `put(level, at, block)`
- L48 `load(e, boiler)`
- L56 `tick(e)`
- L59 `chain(level, at)` — A bag of river water through both machines.
- L78 `air(level, b, source)`
- L85 `heat(level, at)`
- L96 `cost(level, at)` — 100 working and 100 idle machines.
- L110 `cost(machines, work)`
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

### `mod/src/gametest/java/com/equilibrium/mod/test/MilestoneGameTest.java`
Tests of the achievements.
<!-- auto -->
- L44 class `MilestoneGameTest` — The achievements that teach the mod.
- L45 `has(p, id)`
- L51 `not(h, p, id, why)`
- L53 `reached(h, p, id)`
- L55 `join(h)`
- L59 `tree(h)` — Without the pack: everything but linen, which needs Meadow.
- L79 `items(h)`
- L95 `water(h)`
- L117 `fill(p, at)`
- L122 `click(p, at)`
- L127 `take(h, p, machine, q, how)` — Takes a container with that water out of a machine.
- L138 `machines(h)`
- L153 `at(air, fire, room)`
- L158 `warmth(h)`
- L177 `inside(b, wallsAboveOutside)` — A room whose walls have that temperature, seen from inside.
- L188 `rooms(h)`
- L212 `clothes(h)`
- L230 `heat(h)`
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
- L231 `cover(level, p)`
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
- L27 class `RoomsGameTest` — Which room a player is in, and when it is looked at again.
- L29 class `Home` — A 5 x 5 x 3 room with a player in it whose room has been found.
- L36 `Home(h, walls)`
- L43 `found()`
- L50 `split(wall)`
- L52 `doorInside(open)`
- L58 `move(x, y, z)`
- L63 `done(s)`
- L66 `eachTick(s, ticks, what)`
- L75 `twoPlayersAdvanceOnce(h)`
- L89 `outdoorsHasNoRoom(h)`
- L98 `brokenWallIsSeen(h)`
- L111 `doorsAndLightsDoNotRescan(h)`
- L127 `neighbourIsFoundThroughDoor(h)`
- L143 `headInDoorwayKeepsRoom(h)`
- L156 `restart(h)`
- L170 `saveFile(h)` — Through the real save file, with the room still in use.
- L185 `unusedRoomIsPutAwayAsItWas(h)` — Its chunks may be unloaded by then, with the fire in it.
- L197 `manyChangesFewScans(h)`
- L208 `cavesAreRarelyScanned(h)`
- L214 `eachTick(h.startSequence()`
- L221 `untouchedCaveIsScannedOnce(h)` — Nobody has touched the cave, so what was seen of it still holds.
- L227 `eachTick(h.startSequence()`
- L237 `scansHoldNothingOfTheLevel(h)` — A scan must not keep unloaded chunks in memory.
- L251 `roomAtUnloadedChunksIsRarelyScanned(h)` — At the edge of the loaded land: the room behind the door has lost its far wall, and nobody can tell yet wha...
- L268 `eachTick(h.startSequence()`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/RulesGameTest.java`
Each game rule changes exactly its own speed or chance.
<!-- auto -->
- L21 class `RulesGameTest` — The game rules (spec section 11).
- L24 `set(h, rule, percent)`
- L26 `near(h, got, want, what)`
- L29 `defaults(h)`
- L39 `lost(h, percent)`
- L51 `thirst(h)`
- L62 `body(h, percent, seconds)`
- L74 `body(h)`
- L80 `walls(h, b, percent, ticks)`
- L89 `room(h)`
- L100 `illness(h)`
- L115 `death(h)`
- L130 `hurt(p)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/SameResultsGameTest.java`
Random houses and every block state: fast and plain code must agree.
<!-- auto -->
- L21 class `SameResultsGameTest` — The fast room code against the plain code it replaced, on random houses.
- L26 `same(h, difference)`
- L28 `any(r)`
- L34 `random(h, r)` — A house with random blocks in it and in its walls, sometimes a second wall or a wide roof, sometimes with h...
- L44 `randomHouses(h)`
- L59 `nearestFire(h)` — One house per tick, as there is only one scan per tick: more would all be seen as the first one.
- L83 `everyBlockState(h)`
- L88 `everyBlockState(level, at)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/Scenes.java`
Unattended scene run on a real server: climates, depth, fire, rain, Nether time, cost of an update.
<!-- auto -->
- L52 class `Scenes` — The fixed scenes of docs/testing.md on a real server: ./gradlew :mod:runScenes -PwithGeoforge.
- L56 `onInitialize()`
- L64 `runAndStop(server)`
- L74 `run(server)`
- L124 interface `Scene`
- L129 `check(scene)` — A problem in one scene must not hide what the ones after it have to say; the run fails at the end.
- L139 `packFires(p, level, at)` — Every fire of the pack must warm a player next to it when it burns, and only then.
- L162 `packMaterials()` — Which group the pack's wall blocks land in, and what lands in none.
- L182 `warmth(p, level, at, s)`
- L189 `rainWaterFire(p, level, at)`
- L207 `nether(p, server)`
- L224 `visit(p, name, wanted)` — Goes to the nearest land with that climate and logs the warmest and the coldest hour.
- L239 `wholeDay(p, at)` — Two days under the desert's open sky, second by second: the third peak must be the formula's.
- L266 `find(level, wanted)`
- L279 `go(p, level, at)`
- L286 `cost(p, where)`
- L304 `compare(level, at)` — The fast room code against the plain code it replaced: caves, a village, and every block state of the pack.
- L325 `scanCost(level, at)`
- L345 `scanCost(level, what, at, kind)`
- L359 `noise()` — The same number of runs of plain arithmetic: its outliers are the machine's, not ours.
- L372 `pinToFourThreads()`
- L381 `round(v)`
- L383 `log(s)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/StartGameTest.java`
Game test: loads on a server without Geoforge.
<!-- auto -->
- L10 class `StartGameTest` — The mod loads on a server without Geoforge or any other mod of the pack.
- L12 `startsWithoutGeoforge(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/StatusGameTest.java`
Status payload, inventory lines and warnings.
<!-- auto -->
- L23 class `StatusGameTest` — What players can look up about their body, and what they are told (spec section 10).
- L26 `text(c)`
- L29 `payload(h)`
- L41 `sentOnChange(h)`
- L53 `lines(h)`
- L68 `warning(p, body)`
- L75 `warnsOnce(h)`
- L97 `texts(h)` — Every stage and cause has its text.
- L103 `creative(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/TestPlayers.java`
Survival server players on a fake connection, for tests.
<!-- auto -->
- L20 class `TestPlayers` — Real server players on a fake connection (the game's own mock player is always in creative).
- L21 `TestPlayers()`
- L23 `join(h, mode)`
- L25 `join(level, pos, mode)`
- L39 `leaveAll(level)` — Sends home the players other tests left behind.
- L41 `leave(p)`
- L44 class `DeafConnection` — Swallows everything: mods of the pack disconnect clients that don't answer (Cardinal Components).
- L45 `DeafConnection()`
- L47 `send(packet, listener, flush)`
- L49 `disconnect(details)`
- L51 `handleDisconnection()`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/ThirstGameTest.java`
Losing water, stages, illness, saving, peaceful and creative.
<!-- auto -->
- L21 class `ThirstGameTest` — Spec section 7 on real players: losing water and what that does.
- L22 `air(t)`
- L26 `slowed(p)`
- L29 `barLastsFortyMinutes(h)`
- L40 `illnessDoublesTheLoss(h)`
- L54 `noHealingWhenThirsty(h)`
- L67 `lowThenEmpty(h)`
- L89 `noSweatWithoutWater(h)`
- L100 `savedAndFullAfterDeath(h)`
- L120 `creativeKeepsThirst(h)`
- L131 `peacefulHasNoThirst(h)`
- L148 `commandSetsThirst(h)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/Views.java`
runViews: a client that takes screenshots of everything we draw and closes itself.
<!-- auto -->
- L58 class `Views` — Screenshots of everything the mod draws, in a copy of the scenes world: ./gradlew :mod:runViews -PwithGeofo...
- L64 record `View` — @param setup  runs on the server @param slot   hotbar slot whose item is used all the time, or -1 @param cl...
- L65 `View(name, setup, items)`
- L67 `View(name, setup, items, slot, sneak)`
- L69 `View(name, setup, client)`
- L117 `body("effects-frost-half", 34.75, 0)` — what the body looks like: effects behind the HUD
- L133 `cost("effects-cost-off-a", 0, false)` — frame time without and with the effects, twice each
- L134 `cost("effects-cost-off-b", 0, false)`
- L150 `settings()`
- L152 `body(name, body, wetness)`
- L154 `body(p, body, wetness)`
- L156 `run(p, survival", @s", 10", 6000", clear"...)`
- L160 `cost(name, effects, measure)`
- L170 `frame()`
- L176 `reportFrames(name)`
- L185 `scale(mc, scale)` — Also scales too big for the window; 0 = the usual one.
- L191 `press(mc, key)`
- L197 `inventory(mc, recipes)`
- L206 `stacks(ids)`
- L208 `lined(armour, lining)`
- L215 `tooltips(mc)` — Every item with values must say so, whatever other mods do to its tooltip.
- L229 `achievements(mc)`
- L236 `machines(p, boiler, filterer)` — A clean platform with both machines in front of the player, facing that way.
- L246 `at(p, from)`
- L249 `filter(p)` — The filterer half way through a bag.
- L258 `shiftClick(mc, hotbar)`
- L264 `point(mc, slot)` — Puts the game's idea of the mouse on a slot, without moving the real one.
- L271 `set(mc, field, value)`
- L281 `run(p, commands)`
- L285 `onInitializeClient()`
- L293 `skipFirstLaunchScreen()` — A new run folder would stop at the narrator screen.
- L304 `confirm(screen)` — "Experimental settings": the world is only a copy, so no backup.
- L309 `tick(mc)`
- L343 class `Items` — Items with their tooltips.
- L347 `Items(items)`
- L349 `Items(items, columns, rowHeight)`
- L356 `render(g, mouseX, mouseY, delta)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/WaterGameTest.java`
Containers, drinking, illness chances, recipes, tooltips.
<!-- auto -->
- L30 class `WaterGameTest` — Spec section 7: water in containers, and drinking it.
- L31 `skin(item, gulps, q)`
- L37 `bottle()`
- L40 `player(h, thirst, held)` — A player who looks straight down, with that thirst and item.
- L49 `use(p, ticks)` — Presses use, and holds it that many ticks.
- L55 `check(h, s, gulps, q, what)`
- L60 `waterAtFeet(h)`
- L63 `fiveGulpsFillTheBar(h)`
- L77 `capacitiesAndMixing(h)`
- L93 `illnessChances(h)`
- L104 `saltyWaterCostsWater(h)`
- L113 `nothingLostNothingWon(h)`
- L133 `offHandDrinks(h)`
- L145 `fillFromOpenWater(h)`
- L161 `sneakingPoursOut(h)`
- L171 `bottles(h)`
- L188 `recipes(h)`
- L196 `crafts(h, result, grid)`
- L207 `handDrinkingIsChecked(h)`
- L234 `tooltip(h)` — Drops as on the bar: two per gulp.
- L245 `text(s)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/WaterScenes.java`
Water use per climate, the pack's well and recipe clashes, part of Scenes.
<!-- auto -->
- L33 class `WaterScenes` — The thirst part of Scenes: water use per climate, the pack's well, and recipes.
- L34 `WaterScenes()`
- L40 `day(p, climate)`
- L51 `nether(p)`
- L62 `well(p, at)` — Every part of the well fills a waterskin and loses one level; an empty well gives nothing.
- L88 `levels(s)`
- L92 `water(s)`
- L94 `water(level, parts, n)`
- L98 `click(p, at, held)`
- L107 `recipes(level)` — No pack recipe may take our patterns.
- L112 `recipes(level, Item, grids)`
<!-- /auto -->

### `mod/src/gametest/java/com/equilibrium/mod/test/WaterSourcesGameTest.java`
Sea, rain, buckets, bottles and cauldrons: no way to clean water by accident.
<!-- auto -->
- L28 class `WaterSourcesGameTest` — Spec section 7: what water in the world is like, and that no way through a cauldron cleans it.
- L31 `check(h, level, q, what)`
- L39 `click(h, p, held)` — Right-clicks the cauldron with that item in hand.
- L47 `rain(h, level)` — Rain until the cauldron has that level.
- L56 `bottle(q)`
- L63 `rainIsAsGoodAsBoiled(h)`
- L73 `rainDoesNotCleanDirtyWater(h)`
- L82 `bucketIsDirty(h)`
- L93 `bottlesKeepTheirQuality(h)`
- L109 `emptyCauldronForgets(h)`
- L127 `containersTakeLevels(h)`
- L150 `cauldronIsSaved(h)`
- L161 `seaWaterIsSalty(h)`
- L182 `rainOnSalt(h)`
- L188 `fill(h, a, b, biome)`
- L195 `aBlockPlacedByAnotherThreadWaitsForNothing(h)` — World generation reports the blocks it places from its worker threads, while the server thread may be waiti...
- L213 `askingAboutAFarCauldronLoadsNoChunk(h)`
<!-- /auto -->

## `mod/src/gametest/resources/`

### `mod/src/gametest/resources/fabric.mod.json`
Metadata of the test mod: lists the game test classes.

## `mod/src/main/java/com/equilibrium/mod/`

### `mod/src/main/java/com/equilibrium/mod/ClientSettings.java`
The player settings file, readable without client classes.
<!-- auto -->
- L15 class `ClientSettings` — What one player sees and hears, in config/equilibrium-client.json.
- L22 `ClientSettings(file)`
- L25 `load(file)` — Whatever is missing or broken gets its default; the file stays as it is until #save.
- L40 `value(o, key, fits)`
- L48 `save()`
- L62 `screenEffects()` — Percent, 0 = off.
- L64 `setScreenEffects(percent)`
- L66 `sounds()`
- L68 `setSounds(v)`
- L71 `exactNumbers()` — Numbers in the inventory, or only words.
- L73 `setExactNumbers(v)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/Equilibrium.java`
Entry point: `id()`, `LOG`, registrations.
<!-- auto -->
- L25 class `Equilibrium` — Entry point: registers everything the server side needs.
- L29 `id(path)`
- L31 `onInitialize()`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/ModRules.java`
The five game rules as factors.
<!-- auto -->
- L12 class `ModRules` — The server settings: game rules, so each world has its own.
- L13 `ModRules()`
- L22 `percent(name, min, max)`
- L25 `register()` — Loads the class, which registers the rules.
- L27 `factor(l, rule)`
- L30 `thirst(l)` — How fast thirst grows, 1 = normal.
- L33 `body(l)` — How fast bodies warm up and cool down; 0 keeps them at 37.
- L36 `room(l)` — How fast walls warm up and cool down.
- L38 `illness(l)`
- L41 `death(l)` — Whether cold, heat and thirst can kill.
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
- L35 class `EquilibriumCommand` — Debug command: /equilibrium get|room [player] and /equilibrium set body|wetness|thirst|walls <value> [player].
- L36 `EquilibriumCommand()`
- L38 `register()`
- L54 `value(name, min, max, BiConsumer<PlayerStat...)`
- L61 `set(source, p, BiConsumer<PlayerState, se...)`
- L67 `get(source, p)`
- L72 `room(source, p)`
- L77 `setWalls(source, p, v)`
- L84 `describeRoom(p)`
- L103 `describe(p)`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/item/`

### `mod/src/main/java/com/equilibrium/mod/item/ClothingKinds.java`
Values of armour pieces without lining; what counts as armour.
<!-- auto -->
- L8 class `ClothingKinds` — How warm and airy clothes are: data/<ns>/equilibrium/clothing/*.json.
- L9 `ClothingKinds()`
- L14 `register()` — Loads the class, which starts listening for data packs.
- L17 `isArmour(item)` — Armour for players, not for horses and wolves.
- L20 `of(s)` — Of one piece, without its lining.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/ClothingTooltip.java`
Tooltip lines of clothes, lining materials and wool.
<!-- auto -->
- L12 class `ClothingTooltip` — What the tooltip says about clothes, and about what clothes are lined with.
- L13 `ClothingTooltip()`
- L16 `lines(s)` — Empty for anything that counts like an empty slot and is no lining.
- L27 `cooling()`
- L30 `changes(l)` — Only what the lining changes.
- L38 `line(key, args)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/ClothingValue.java`
Insulation and breathability of one piece.
<!-- auto -->
- L10 record `ClothingValue` — Insulation and breathability of one piece.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/Eating.java`
What food does to the body, from the hand, a block or a table set.
<!-- auto -->
- L17 class `Eating` — What food and drink do to the body, whether from the hand or from a dish on the table.
- L18 `Eating()`
- L21 class `AtBlock` — A player using a block.
- L26 `AtBlock(player, dish)`
- L34 `eaten(p, v)`
- L44 `wants(p, s)` — Whether the player may eat it on a full stomach, because it quenches their thirst.
- L49 `startUsing(p, s)`
- L53 `stopUsing(b)`
- L60 `served(s)` — The block being used gave out this dish.
- L66 `fed(f)` — Food went into this stomach.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/FoodKinds.java`
Values of foods and drinks.
<!-- auto -->
- L7 class `FoodKinds` — What foods and drinks do besides feeding: data/<ns>/equilibrium/food/*.json.
- L8 `FoodKinds()`
- L13 `register()` — Loads the class, which starts listening for data packs.
- L16 `of(s)` — Null if it has no values.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/FoodTooltip.java`
Tooltip lines of food: drops and warmth.
<!-- auto -->
- L17 class `FoodTooltip` — What the tooltip says about food and drink: drops of the thirst bar, and warmth.
- L18 `FoodTooltip()`
- L23 `lines(s)` — Empty if it does neither.
- L37 `signed(v)` — With its sign, and decimals only if there are any.
- L39 `plain(v)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/FoodValue.java`
Hydration and warmth of one helping.
<!-- auto -->
- L15 record `FoodValue` — What one helping does.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/ItemKinds.java`
Values for kinds of items from data files: by id, item tag, then armour material.
<!-- auto -->
- L37 class `ItemKinds` — Values for kinds of items: data/<ns>/equilibrium/<folder>/<kind>.json.
- L38 record `Kind`
- L40 record `Match`
- L53 `ItemKinds(name, Function<ResourceLocation, codec)` — @param codec for the file's values, given the kind's id
- L64 `of(item)` — Null if no kind has the item.
- L66 `table()`
- L73 `receive(Map<Item, t)` — On a client: the server's values.
- L76 `listed()` — Every id the files name, whether it exists or not.
- L78 `build()`
- L94 `tagged(item)`
- L99 `load(name, manager)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/Lining.java`
What a lining changes on one piece.
<!-- auto -->
- L14 record `Lining` — What a lining changes on one piece of armour.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/LiningRecipe.java`
Crafting: armour plus lining material.
<!-- auto -->
- L12 class `LiningRecipe` — A piece of armour and a lining material, anywhere in the grid.
- L13 `LiningRecipe(category)`
- L16 `matches(in, level)` — Asked of every recipe whenever a crafting grid changes.
- L18 `armour(in)`
- L23 `material(in)`
- L28 `assemble(in, registries)`
- L35 `canCraftInDimensions(width, height)`
- L37 `getSerializer()`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/Linings.java`
Lining component, its data, wool cloth on the loom.
<!-- auto -->
- L23 class `Linings` — Linings of armour: data/<ns>/equilibrium/lining/*.json, whose items are what goes into the crafting grid.
- L24 `Linings()`
- L37 `register()`
- L51 `makesCloth(s)` — Linen counts as wool, but lines armour as it is.
- L54 `material(armour)` — The item sewn in, or air.
- L60 `of(armour)` — The lining in a piece, or null.
- L63 `set(armour, material)` — Null takes it out.
- L68 `isLined(s)`
- L71 `fits(s)` — Armour that takes a lining.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/UnliningRecipe.java`
Crafting: lined armour plus shears gives both back.
<!-- auto -->
- L14 class `UnliningRecipe` — Lined armour and shears: the lining stays in the grid, the shears wear a little.
- L15 `UnliningRecipe(category)`
- L18 `matches(in, level)` — Asked of every recipe whenever a crafting grid changes.
- L28 `assemble(in, registries)`
- L37 `getRemainingItems(in)`
- L51 `canCraftInDimensions(width, height)`
- L53 `getSerializer()`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/item/Wearing.java`
The four armour slots as one Clothing.
<!-- auto -->
- L9 class `Wearing` — What the four armour slots do together.
- L10 `Wearing()`
- L14 `of(p)`
- L30 `value(s)` — One piece with its lining.
- L32 `value(s, l)`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/machine/`

### `mod/src/main/java/com/equilibrium/mod/machine/BoilerBlock.java`
Boiler block: `lit`, shape, steam and sounds.
<!-- auto -->
- L22 class `BoilerBlock` — A furnace in copper with a kettle on top.
- L27 `BoilerBlock(p)`
- L29 `codec()`
- L31 `working()`
- L33 `type()`
- L35 `getShape(s, level, pos, c)`
- L37 `animateTick(s, level, pos, random)`
- L46 `spread(random)` — Somewhere over the water in the kettle.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/machine/BoilerEntity.java`
Boils dirty water; fuel burns only while there is water to boil.
<!-- auto -->
- L15 class `BoilerEntity` — Boils dirty water.
- L21 `BoilerEntity(pos, state)`
- L24 `fuel()` — Ticks of fire left.
- L26 `duration()`
- L28 `power()`
- L35 `light()`
- L46 `finish()`
- L48 `value(i)`
- L50 `getSlotsForFace(side)`
- L52 `loadAdditional(tag, registries)`
- L58 `saveAdditional(tag, registries)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/machine/FiltererBlock.java`
Filterer block: `filtering`, shape, drops and sounds.
<!-- auto -->
- L21 class `FiltererBlock` — A tub over a basin.
- L28 `FiltererBlock(p)`
- L30 `codec()`
- L32 `working()`
- L34 `type()`
- L36 `getShape(s, level, pos, c)`
- L38 `animateTick(s, level, pos, random)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/machine/FiltererEntity.java`
Cleans boiled water; materials are used up at the end.
<!-- auto -->
- L10 class `FiltererEntity` — Cleans boiled water with sand, coal and fabric, which are used up only at the end.
- L14 `FiltererEntity(pos, state)`
- L16 `duration()`
- L21 `finish()`
- L26 `getSlotsForFace(side)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/machine/Machine.java`
The two machines as data: slot positions and what fits.
<!-- auto -->
- L14 enum `Machine` — The two machines: where their slots are on the screen and what fits in them.
- L16 `BOILER("water_boiler", 4, {{80, 17}, {80, 53}})` — Slot 1: fuel.
- L17 `accepts(slot, s)`
- L20 `FILTERER("water_filterer", 2, {{80, 53}, {53, ...)` — Slots 1 to 3: sand, block of coal, fabric.
- L21 `accepts(slot, s)`
- L35 `makes()` — The water it turns out.
- L41 `Machine(id, data, slots)`
- L48 `id()` — Its name in the registries and asset files.
- L50 `slots()`
- L52 `x(slot)`
- L54 `y(slot)`
- L57 `data()` — How many numbers the screen needs.
- L60 `accepts(slot, s)` — Whether that may be put there.
- L62 `holds(s, q)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/machine/MachineBlock.java`
Shared block: facing, screen, dropping contents.
<!-- auto -->
- L27 class `MachineBlock` — What both machine blocks share: facing the player, opening the screen, dropping what is inside.
- L30 `MachineBlock(p)`
- L36 `working()` — True while the machine does something.
- L38 `type()`
- L40 `createBlockStateDefinition(StateDefinition.Builder<Block, b)`
- L42 `getStateForPlacement(c)`
- L44 `rotate(s, r)`
- L46 `mirror(s, m)`
- L48 `getRenderShape(s)`
- L50 `isPathfindable(s, type)`
- L52 `newBlockEntity(pos, s)`
- L54 `getTicker(level, s, t)`
- L58 `useWithoutItem(s, level, pos, p, hit)`
- L63 `onRemove(s, level, pos, now, moved)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/machine/MachineEntity.java`
Shared slots, progress, hoppers, saving.
<!-- auto -->
- L22 class `MachineEntity` — What both machines share: slots, progress, hoppers, saving.
- L34 `get(i)`
- L36 `set(i, value)`
- L38 `getCount()`
- L41 `MachineEntity(type, pos, state, machine)`
- L48 `duration()` — Ticks of work for what is inside, 0 if there is nothing to do.
- L51 `power()` — Uses up what a tick of work needs.
- L54 `finish()` — Changes the water in slot 0.
- L56 `work()`
- L65 `setChanged()` — Everything that puts something in or takes it out comes by here.
- L70 `value(i)`
- L72 `progress()`
- L74 `tick(level, pos, state, e)`
- L91 — slots
- L92 `setItem(slot, s)` — ---- slots
- L97 `canPlaceItem(slot, s)`
- L99 `canPlaceItemThroughFace(slot, s, side)`
- L102 `canTakeItemThroughFace(slot, s, side)` — Only what is finished, and empty buckets.
- L104 `getContainerSize()`
- L106 `getItems()`
- L108 `setItems(to)`
- L113 — screen
- L114 `getDefaultName()` — ---- screen
- L116 `createMenu(id, inv)`
- L118 — saving
- L119 `loadAdditional(tag, registries)` — ---- saving
- L127 `saveAdditional(tag, registries)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/machine/MachineMenu.java`
The one menu of both machines.
<!-- auto -->
- L17 class `MachineMenu` — The screen's server side, for both machines.
- L25 `MachineMenu(machine, id, inv)` — On the client: filled by the server.
- L27 `MachineMenu(machine, id, inv, container, data)`
- L38 class `MachineSlot`
- L39 `MachineSlot(i)`
- L41 `mayPlace(s)`
- L44 `onTake(p, s)` — Water that is done teaches the next step.
- L50 `getMaxStackSize()`
- L54 `data(i)` — See Machine for what the numbers are.
- L56 `stillValid(p)`
- L58 `quickMoveStack(p, index)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/machine/ModBlocks.java`
Registers blocks, items, entities and menus.
<!-- auto -->
- L20 class `ModBlocks` — The mod's blocks, with their items, entities and menus.
- L21 `ModBlocks()`
- L34 `block(m, block)`
- L40 `entity(m, of, block)`
- L44 `registerMenu(m)`
- L48 `menu(m)`
- L55 `register()`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/mixin/`

### `mod/src/main/java/com/equilibrium/mod/mixin/BottleItemMixin.java`
Marks bottles filled at open water.
<!-- auto -->
- L16 class `BottleItemMixin` — Marks bottles filled at open water with its quality.
- L18 `equilibrium$filled(bottle, p, filled, cir)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/mixin/CauldronMixin.java`
Rain in a cauldron is as good as boiled.
<!-- auto -->
- L17 class `CauldronMixin` — Rain is as good as boiled water.
- L19 `equilibrium$rain(state, level, pos, precipitation, ori...)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/mixin/DrinkMixin.java`
Farmer's Delight's drinks: a thirsty player may drink on a full stomach.
<!-- auto -->
- L15 class `DrinkMixin` — ItemMixin for Farmer's Delight's drinks, which have their own use.
- L17 `equilibrium$orThirsty(can, true)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/mixin/FoodDataMixin.java`
No natural healing when thirsty.
<!-- auto -->
- L16 class `FoodDataMixin` — A full stomach does not heal a thirsty player.
- L18 `equilibrium$tooThirstyToHeal(heals, player)`
- L21 `equilibrium$fed(nutrition, saturation, ci)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/mixin/ItemMixin.java`
Thirsty players may eat and drink on a full stomach.
<!-- auto -->
- L14 class `ItemMixin` — Thirsty players may drink tea or eat a melon on a full stomach.
- L16 `equilibrium$orThirsty(can, true)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/mixin/ItemStackMixin.java`
Water bottles quench thirst; food will hook in here.
<!-- auto -->
- L19 class `ItemStackMixin` — Food, drinks and water bottles count once finished, while the last one is still in the stack.
- L21 `equilibrium$drunk(level, entity, cir)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/mixin/ServerLevelMixin.java`
Tells Rooms about every changed block.
<!-- auto -->
- L15 class `ServerLevelMixin` — Fabric has no event for changed blocks.
- L17 `equilibrium$blockChanged(pos, old, now, ci)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/mixin/ServerPlayerGameModeMixin.java`
Notices food eaten from a block.
<!-- auto -->
- L17 class `ServerPlayerGameModeMixin` — Notices dishes and cakes eaten where they stand.
- L19 `equilibrium$eatFromBlock(p, level, s, hand, hit, use)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/mixin/TableStorageMixin.java`
Tells which dish left a Let's Do table set.
<!-- auto -->
- L14 class `TableStorageMixin` — Candlelight's table sets hold any dish; this tells which one was just taken off.
- L16 `equilibrium$served(slot, cir)`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/net/`

### `mod/src/main/java/com/equilibrium/mod/net/DrinkPayload.java`
Client to server: wants a gulp by hand.
<!-- auto -->
- L10 record `DrinkPayload` — Client to server: the player wants to drink open water from the hand.
- L14 `register()`
- L16 `type()`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/net/KindsPayload.java`
Sends food, clothing and lining values to clients.
<!-- auto -->
- L23 record `KindsPayload` — Server to client, on joining and after /reload: the values of food, clothing and linings, which only the se...
- L26 `table(FoodValue.STREAM)`
- L28 `table(StreamCodec<RegistryFriendlyByteBuf, ...)`
- L32 `register()`
- L37 `current()`
- L40 `apply()` — On the client.
- L46 `type()`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/net/StatePayload.java`
Packet: the player's own body and wetness.
<!-- auto -->
- L13 record `StatePayload` — Server to client: the receiving player's own values.
- L18 `register()`
- L20 `type()`
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/player/`

### `mod/src/main/java/com/equilibrium/mod/player/Milestones.java`
Events for the achievements that teach the mod.
<!-- auto -->
- L24 class `Milestones` — Events for the achievements in data/equilibrium/advancement, which teach the mod step by step: criterion eq...
- L25 `Milestones()`
- L29 record `Event`
- L34 class `Trigger`
- L35 `codec()`
- L37 `reach(p, event)`
- L43 `register()` — Loads the class, which registers the criterion.
- L46 `reach(p, event)` — Does nothing if the player has it already.
- L49 `check(p, s)` — Steps about where the player is and what they wear.
- L75 `warmed(p)` — Food or drink that warms, while the body is too cold.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/PlayerState.java`
Body and wetness of a player: saved attachment, repaired on load, gone on death.
<!-- auto -->
- L16 class `PlayerState` — A player's body temperature, wetness, thirst and warmth from food: saved with the player, gone when they die.
- L48 `PlayerState(body, wetness, thirst, warmth, warmth...)`
- L56 `of(player)`
- L59 `register()` — Loads the class, which registers the attachment.
- L61 `body()`
- L63 `wetness()`
- L66 `thirst()` — 0 (empty) to 20.
- L69 `warmth()` — degC food and drink add to felt temperature right now; negative if they cool.
- L71 `warmthSeconds()`
- L74 `status()` — As of the last update; null before the first, and on clients of servers without this mod.
- L76 `setStatus(s)`
- L79 `warm(degrees)` — Starts anew, replacing what was left.
- L84 `passWarmth(seconds)`
- L86 `setBody(v)`
- L88 `setWetness(v)`
- L91 `gulpByHand(gameTime)` — Whether a gulp by hand may happen now: one per second.
- L97 `setThirst(v)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/PlayerTicker.java`
Updates each player once per second, sends changes to their client.
<!-- auto -->
- L22 class `PlayerTicker` — Updates every player once per second, spread over the ticks of that second.
- L23 `PlayerTicker()`
- L28 `register()`
- L35 `tick(server)`
- L41 `update(p, seconds)` — One update covering that many seconds.
- L47 `apply(p, s, seconds)` — The same with given surroundings.
- L52 `step(p, s, seconds)`
- L67 `feltWithoutFood(state, s, c)`
- L69 `target(state, s, c, felt)`
- L71 `thirstPerMinute(p, s, c, felt)`
- L75 — the same from outside
- L76 `felt(p, s)` — ---- the same from outside
- L82 `target(p, s)` — The body temperature the player is heading for.
- L84 `thirstPerMinute(p, s)`
- L87 `active(p)` — Creative and spectator players keep their values and have no effects.
- L90 `send(p, state)` — Sends the state to the player's own client if it changed enough to show.
- L102 `resend(p)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/Sickness.java`
The illness effect.
<!-- auto -->
- L16 class `Sickness` — Illness from bad water: weaker hits, and thirst runs down twice as fast.
- L17 `Sickness()`
- L26 `register()` — Loads the class, which registers the effect.
- L28 `of(p)`
- L31 `start(p)` — Falling ill again restarts the time.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/StageEffects.java`
Attribute modifiers, hunger, no sprinting and damage per body stage.
<!-- auto -->
- L20 class `StageEffects` — What each body stage does to the player: weaker, then slower, then damage.
- L21 `StageEffects()`
- L31 `severity(s)` — 0 fine, 1 cold or hot, 2 freezing or heat stroke, 3 critical.
- L33 `apply(p, state, seconds)`
- L49 `thirst(p, state, seconds)` — Damage while the bar is empty.
- L58 `hurt(p, type, amount)` — Leaves half a heart if a game rule says so.
- L63 `clear(p)`
- L65 `modifiers(p, severity, thirsty)`
- L73 `set(p, id, attribute, amount)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/Status.java`
Air, felt, target and cause for the inventory, and its lines.
<!-- auto -->
- L25 record `Status` — What a player can look up about their body besides the state itself.
- L33 `of(p, s)`
- L36 `of(state, s, c, felt, off)` — @param off bodies stay at 37 in this world
- L42 `differs(sent)` — Whether the difference is worth telling the client.
- L47 `key(c, cold)` — Name of a cause; the air is a different one in cold and heat.
- L49 `causeName()`
- L52 `known(p)` — Whether #lines has anything to tell.
- L55 `lines(p, exact)` — For the inventory; empty if there is nothing to know.
- L67 `line(key, values)`
- L69 `degrees(v)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/Surroundings.java`
Air, sun, rain, water, nearby fire and cover around a player. Plan 2 puts rooms in here.
<!-- auto -->
- L27 record `Surroundings` — Everything around a player that matters to the body.
- L33 `of(player)`
- L49 `fireWarmth(read, at, rooms, room)` — Whole sections without anything that warms are left out: nearly always all of them.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/player/Warnings.java`
One line per worse stage, naming the cause.
<!-- auto -->
- L10 class `Warnings` — One line above the hotbar whenever the body gets into a worse stage, with the reason: nobody should die wit...
- L11 `Warnings()`
- L14 `next(p)` — The line to show now, or null.
- L25 `show(p)`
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
- L94 `forget()`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/BlockReader.java`
Reads many blocks near each other through remembered sections and heights; never loads a chunk.
<!-- auto -->
- L16 class `BlockReader` — Reads many blocks near each other without asking the level for the chunk every time.
- L36 `BlockReader()`
- L38 `open(level)`
- L45 `close()`
- L51 `state(x, y, z)` — Null where nothing is loaded.
- L58 `section(x, y, z)` — By section coordinates.
- L60 `slot(x, y, z)`
- L75 `height(x, z)` — The lowest position with nothing solid at or above it.
- L88 `cover(x, y, z)` — Solid blocks between a position and the sky, at most 10.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Doors.java`
Anything with an "open" property.
<!-- auto -->
- L6 class `Doors` — Anything with an "open" property, looked up by name: pack mods bring their own.
- L7 `Doors()`
- L9 `canOpen(s)`
- L11 `isOpen(s)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/HeatSource.java`
One kind of fire, ice or running water.
<!-- auto -->
- L16 record `HeatSource` — A kind of block that heats or cools the room it touches.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/HeatSources.java`
Which block is which source, and whether it burns.
<!-- auto -->
- L10 class `HeatSources` — Fires, ice and running water: data/<ns>/equilibrium/heat_source/.
- L11 `HeatSources()`
- L15 `register()`
- L17 `codec(id)`
- L29 `of(s)` — The kind of source, burning or not, or null.
- L32 `burning(s)` — Looked up by name: some pack stoves have their own "lit" property, and Brewery's oven has "heat" (off, weak...
- L35 `find(s)` — Worked out, for Traits.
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
- L30 `airtight(s)` — Stops air whatever its shape.
- L32 — worked out, for Traits
- L33 `find(s)` — ---- worked out, for Traits
- L38 `listedAirtight(s)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Room.java`
A scanned room and the heat in its walls; catches up after absence.
<!-- auto -->
- L19 class `Room` — A room and the heat in its walls.
- L30 `Room(scan, walls, time)` — @param time game time the wall temperature belongs to
- L36 `scan()`
- L38 `walls()`
- L40 `setWalls(v)`
- L43 `air()` — Air at the last #advance.
- L46 `outside()` — Air outdoors at the last #advance.
- L48 `time()`
- L56 `advance(level, now, known)` — Brings the room to a game time.
- L62 `advance(level, now, known, version)` — @param version changes whenever known may give other answers than before
- L87 `settled(level, scan)` — Wall temperature of a room nobody heats, at the climate's mean.
- L98 record `Around` — What surrounds the room right now, before temperatures: pulls toward known rooms, and strengths toward spac...
- L99 `openings(out, rock)`
- L101 `losses(out, sunny, rock, shape)`
- L107 record `Behind` — What the RoomScan.Links lead to: walls to known rooms added up per room, and the strength toward everything...
- L109 `behind(known)`
- L122 `around(level, known, b)`
- L144 `sheltered(cover)` — A loft keeps some heat; a cave or the Nether does not.
- L146 `conditions(a, o, someoneHere)`
- L157 `openDoors(level)`
- L164 `heats()` — Whether any fire burned in here at the last #advance.
- L167 `cools()` — Whether anything cooled at the last #advance.
- L169 `burns(level, s)`
- L177 `loaded(level, pos)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/RoomScan.java`
Flood fill from a position, then a look behind every wall.
<!-- auto -->
- L13 class `RoomScan` — What RoomScanner found around a position: a room with its walls, or why it is none.
- L14 enum `Kind`
- L26 record `Link` — A wall with a covered space behind it.
- L29 record `Door` — One door, trapdoor, gate or shutter block, open or closed.
- L32 record `Source` — One source; a stove of several blocks burns if any of them does.
- L48 `RoomScan(start, kind, cells, shape, links, doo...)`
- L60 `of(level, start)` — Server thread only.
- L62 `kind()`
- L64 `start()`
- L67 `cells()` — The room's air, or for an open space the part that was looked at.
- L70 `shape()` — Null unless a room.
- L72 `links()`
- L74 `doors()`
- L76 `sources()`
- L79 `hasSource(pos)` — Whether a source at that position heats or cools this room.
- L82 `samples(max)` — At most that many cells from all over the room, by which it is recognised later.
- L93 `openToSky(level, p)` — Nothing solid above; leaves don't count.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/RoomScanner.java`
The room scan: flood fill, behind the walls, sources; reuses its working memory.
<!-- auto -->
- L28 class `RoomScanner` — Spreads through the air from a position until walls stop it, then looks behind the walls (spec section 4).
- L67 `RoomScanner()`
- L69 `scan(level, start)`
- L79 `clear()`
- L91 `scan(start)`
- L104 — places seen
- L107 `slot(x, y, z, place)` — The slot of a place, or the free one it would get.
- L113 `mark(slot, place, mark)`
- L119 `addCell(slot, place, block)`
- L125 — spreading
- L127 `spread(start)`
- L169 `wall(at, side, block)`
- L175 `source(at, block)`
- L181 — behind the walls
- L184 `lookBehindWalls(links, doors)` — Null if a wall reaches into an unloaded chunk.
- L224 `countSources(sources)` — Joins the blocks of one stove and leaves out what is over the limit.
- L245 — indoors or not
- L251 `outdoors(x, y, z)` — Open to the sky, or under a roof edge: the next cell in a straight line is open and so is the one after it ...
- L264 `passes(x, y, z, d)`
- L267 `lets(x, y, z, side)` — Whether air gets through that side of a block.
- L273 `sky(x, y, z)` — False where nothing is loaded.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/RoomShape.java`
A room in numbers.
<!-- auto -->
- L13 record `RoomShape` — A room in numbers, for com.equilibrium.core.RoomHeat.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/RoomStore.java`
Saved heat of rooms nobody uses.
<!-- auto -->
- L22 class `RoomStore` — The wall temperatures of rooms nobody is in, saved with the level.
- L27 class `Entry`
- L34 `Entry(samples, cells, walls, time)`
- L47 `RoomStore()`
- L49 `of(level)`
- L51 `of(files)`
- L55 `setLive(rooms)`
- L58 `isDirty()` — The heat of rooms in use changes all the time.
- L60 `size()`
- L63 `save(r)` — Puts a room away.
- L74 `restore(scan, settled, now)` — The room for a scan: the heat of the rooms it overlaps, by the cells they share, which is then gone from th...
- L101 `entry(r)`
- L103 `add(e)`
- L114 `oldest()`
- L120 `remove(e)`
- L125 `save(tag, registries)`
- L134 `write(e)`
- L143 `load(tag, registries)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Rooms.java`
Rooms in use per level: lookup, scan limits, changed blocks, putting away.
<!-- auto -->
- L27 class `Rooms` — The rooms in use in a level: finds the one a player is in, watches it for changed blocks and puts it into t...
- L36 class `Live`
- L49 `Live(scan, now)`
- L57 class `Seen`
- L66 class `Cave` — An open space somebody was in.
- L72 `Cave(s, now)`
- L85 `near(p)`
- L87 `holds(pos)`
- L106 `Rooms(level)`
- L112 `register()`
- L123 `of(level)`
- L126 `scans()` — All scans since the game started.
- L128 `inUse()`
- L135 `at(pos)` — The known room at a position, or null.
- L137 `at(pos)`
- L143 `at(p)` — The room a player's head is in, up to date to the second; null outdoors, in caves and until its turn to be ...
- L156 `find(eye, seen, now)`
- L182 `beside(eye, last)` — The last room if it is right next to this position: heads pass through doors, beds and water.
- L189 `scan(pos)` — Null if another scan was made in this tick.
- L201 `neighbours(l, now)` — Keeps the rooms next door going and has the unknown ones behind doors looked at.
- L222 `keep(other, from, now)`
- L228 `advance(l, now)`
- L231 `tick()` — Once per game tick.
- L257 `add(s, now)` — Takes the heat of the rooms it replaces.
- L275 `drop(l)` — Puts a room into the store as it was last seen: its chunks may be gone by now, and it catches up when it is...
- L284 `forget()` — Puts all rooms into the store.
- L290 `sections(s)` — The sections in which a change could touch the room.
- L305 — changed blocks
- L308 `changed(level, pos, old, now)` — Called for every block that changes on the server, so the usual answer has to be quick.
- L326 `inKnownCave(pos)`
- L331 `nearCave(pos)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/room/Traits.java`
What a block state means for rooms and fires, worked out once per state.
<!-- auto -->
- L13 class `Traits` — What a block state means for rooms and fires, worked out once per state: one scan asks tens of thousands of...
- L34 `Traits(s)`
- L52 `of(s)`
- L59 `forget()` — After data packs or tags have changed.
- L62 `property(s, names)` — By name, because pack mods bring their own properties, and the game compares those by identity.
- L68 `sturdy(level, x, y, z, side)` — Whether that side is a full face.
- L73 `stops(level, x, y, z, side)` — Whether air cannot get in on that side.
- L76 `warms()` — A source that is on right now.
- L79 `same(level, pos, a, b)` — Whether a scan would see no difference between two blocks at the same place.
<!-- /auto -->

## `mod/src/main/java/com/equilibrium/mod/water/`

### `mod/src/main/java/com/equilibrium/mod/water/CauldronWater.java`
Quality of the water in each cauldron, saved with the chunk.
<!-- auto -->
- L23 class `CauldronWater` — What kind of water each cauldron holds, saved with its chunk.
- L24 `CauldronWater()`
- L38 `register()` — Loads the class, which registers the attachment.
- L40 `get(level, pos)`
- L46 `loaded(level, pos)` — Never loads a chunk: this is reached while the world is being made.
- L48 `set(level, pos, q)`
- L59 `level(s)`
- L62 `changed(level, pos, old, now)` — Called for every changed block.
- L70 `adding(l, pos, q, change)` — Runs something that may add water of a known kind.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/water/Drinking.java`
Every gulp: points, illness, full bar, drinking by hand.
<!-- auto -->
- L23 class `Drinking` — Every gulp of water ends up here.
- L24 `Drinking()`
- L26 `register()`
- L35 `refuses(p)` — A bar that looks full takes nothing.
- L37 `gulp(p, q)`
- L47 `makesIll(q, factor, random)` — @param factor 1 = the normal chance
- L50 `byHand(p)` — A gulp of open water from the hand, if the player really can: the client only asks.
- L60 `handReady(p)` — Sneaking with an empty hand, and thirsty.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/water/ModItems.java`
Registers the containers and the rest of the water package.
<!-- auto -->
- L12 class `ModItems` — The mod's items.
- L13 `ModItems()`
- L22 `waterskin(name, gulps)`
- L24 `register()`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/water/Taps.java`
Filling at cauldrons and wells, pouring bottles into cauldrons.
<!-- auto -->
- L32 class `Taps` — Blocks to fill bottles and our containers from: cauldrons (one gulp per level) and Farm & Charm's well (one...
- L33 `Taps()`
- L37 `register()`
- L39 `use(p, level, hand, hit)`
- L71 `pour(p, level, hand, pos, state, s)`
- L81 `sound(level, pos, sound)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/water/TimberWell.java`
The only class that touches Farm & Charm.
<!-- auto -->
- L9 class `TimberWell` — Farm & Charm's well.
- L10 `TimberWell()`
- L12 `hasWater(s)`
- L14 `take(level, pos, s)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/water/Water.java`
The water in an item: the only place that reads or changes it.
<!-- auto -->
- L20 class `Water` — The water inside an item.
- L21 `Water()`
- L35 `register()` — Loads the class, which registers the components.
- L38 `name(q)` — The name used in saves and translation keys.
- L41 `isContainer(s)` — Our containers, empty or not, and bottles of plain water.
- L43 `isBottle(s)`
- L47 `capacity(s)`
- L49 `gulps(s)`
- L52 `quality(s)` — Null when empty.
- L55 `set(s, gulps, q)` — @param q ignored for 0 gulps.
- L64 `add(s, gulps, q)` — Adds what fits and returns how much that was.
- L72 `take(s)` — Takes one gulp out of one of our containers.
- L78 `hasRoom(s)`
- L81 `spoils(s, q)` — Whether that water would make worse what is already inside.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/water/WaterSources.java`
Open water a player looks at and its quality.
<!-- auto -->
- L18 class `WaterSources` — Open water: where a player looks at it, and what it is like.
- L19 `WaterSources()`
- L23 `at(level, pos)`
- L26 `lookedAt(p)` — The water source block the player looks at within reach, or null.
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/water/WaterTooltip.java`
Tooltip lines about the water, with the drop icon.
<!-- auto -->
- L13 class `WaterTooltip` — What the tooltip says about the water in an item.
- L14 `WaterTooltip()`
- L23 `lines(s)` — Empty if the item is no water container.
- L35 `line(drop, amount, name)`
- L38 `drops(amount)` — A blue drop and an amount.
- L40 `icon(drop, amount)`
<!-- /auto -->

### `mod/src/main/java/com/equilibrium/mod/water/WaterskinItem.java`
Waterskin, big waterskin, water bag.
<!-- auto -->
- L18 class `WaterskinItem` — Waterskin, big waterskin and water bag: they differ only in size.
- L23 `WaterskinItem(capacity)`
- L28 `capacity()`
- L30 `use(level, p, hand)`
- L50 `done(level, p, s, sound)`
- L55 `finishUsingItem(s, level, entity)`
- L60 `getUseDuration(s, entity)`
- L62 `getUseAnimation(s)`
- L64 `isBarVisible(s)`
- L66 `getBarWidth(s)`
- L68 `getBarColor(s)`
<!-- /auto -->

## `mod/src/main/resources/`

### `mod/src/main/resources/equilibrium.mixins.json`
Server mixins: ServerLevelMixin.

### `mod/src/main/resources/fabric.mod.json`
Mod metadata and entry points.

## `mod/src/main/resources/assets/equilibrium/`

### `mod/src/main/resources/assets/equilibrium/sounds.json`
Shiver and heartbeat, made from vanilla sounds.

## `mod/src/main/resources/assets/equilibrium/blockstates/`

### `mod/src/main/resources/assets/equilibrium/blockstates/water_boiler.json`
Which model, turned how.

### `mod/src/main/resources/assets/equilibrium/blockstates/water_filterer.json`
Which model, turned how.
