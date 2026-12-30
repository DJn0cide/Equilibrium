# Per-file docs

What each major file does. **Update the matching entry whenever you change the code.** Files over ~200 lines, or with behaviour that isn't
obvious, get their own doc here; the rest get one line. `CODEMAP.md` is the generated outline with line numbers.

| File | Job |
|---|---|
| `core/Climate` | the climate at one position (record) |
| `core/Air` | air and rock temperature: day offset, rain, depth heat (spec 3) |
| `core/Clothing` | insulation, breathability, ice linings; an empty slot is fully breathable |
| `core/Body` | felt temperature, comfort range, target, step, stages (spec 5, 9). Blue ice slows only overheating |
| `core/Signs`, `core/Cause` | how strong each warning sign is; the main reason a body drifts from 37 (spec 10) |
| `core/Wetness` | soaking and drying (spec 6) |
| `climate/Climates` | the climate anywhere: Geoforge, then dimension file, then biome; day cycle; hot floor |
| `climate/GeoforgeClimate` | the only class that touches Geoforge, loaded only when it is present |
| `climate/DimensionClimate` | `data/<ns>/equilibrium/dimension/<path>.json`, named after the dimension: `temperature`, `humidity`, `hot_floor`, `day_cycle` |
| `climate/FallbackClimate` | biome temperature x 25 - 5, colder with height; no Geoforge |
| `core/Thirst`, `core/WaterQuality` | loss per minute, stages, bar position; salty, dirty, boiled, clean: worst first (spec 7) |
| `player/PlayerState` | body, wetness, thirst, warmth from food: saved attachment, invalid values repaired, not kept on death. On the client: the own player's, as last sent |
| `player/Sickness` | the illness effect |
| `water/Water` | **the only place** that reads or changes the water in an item; bottles count as containers of one gulp, no mark = dirty |
| `water/Drinking` | every gulp: points, illness, full bar, drinking by hand (server checks) |
| `water/WaterSources` | open water a player looks at, salty by biome tag `salt_water` |
| `water/CauldronWater` | quality per cauldron, saved with the chunk; unknown water counts as the open water there |
| `water/Taps`, `water/TimberWell` | filling at cauldrons and the pack's well; `TimberWell` alone touches Farm & Charm |
| `water/WaterskinItem`, `water/ModItems`, `water/WaterTooltip` | the three containers and what tooltips say; the drop is a glyph of `font/icons.json` |
| `item/ItemKinds` | values for kinds of items from data files: id, then item tag, then armour material; `table()` is everything worked out, on clients what the server sent (`net/KindsPayload`) |
| `item/FoodKinds`, `ClothingKinds`, `Linings` | the three folders `data/<ns>/equilibrium/food|clothing|lining/`; clothing files hold full sets, code uses one piece |
| `item/Eating` | what food does to the body: from the hand (`ItemStackMixin`), from a block (`ServerPlayerGameModeMixin` + `FoodDataMixin`), from a table set (`TableStorageMixin`); thirsty players may drink on a full stomach (`ItemMixin`) |
| `item/Wearing` | the four armour slots with their linings as one `Clothing` |
| `item/LiningRecipe`, `UnliningRecipe` | crafting grid: add a lining, take it out with shears |
| `item/FoodTooltip`, `ClothingTooltip` | what tooltips say |
| `player/Milestones` | criterion `equilibrium:milestone` for the achievements in `data/equilibrium/advancement/`; `check` runs once per player update |
| `machine/Machine` | the two machines as data: slot positions, what fits in each slot |
| `machine/MachineEntity` | shared: slots, progress, hoppers, saving; looks inside only after a change and once per second; `BoilerEntity` adds fuel, `FiltererEntity` the three materials |
| `machine/MachineBlock` | shared: facing, opening the screen, dropping contents; the property `lit` / `filtering` means "working now" |
| `machine/MachineMenu`, `client/MachineScreen` | one menu and one screen for both; positions as in `docs/TEXTURES.md` |
| `machine/ModBlocks` | registers blocks, items, entities, menus |
| `climate/Outdoors` | weather and time at a position before walls and roofs; `earlier` for catching up |
| `core/Pull`, `core/RoomHeat` | room formulas (spec 4): air at once, walls slowly, solved exactly for any step |
| `room/BlockGroups` | values for groups of blocks from data files: tag, then name pattern, then break sound |
| `room/Materials`, `room/Material` | `data/<ns>/equilibrium/material/` (`u`, `c`, `airtight`) and `airtight/` (doors, windows) |
| `room/HeatSources`, `room/HeatSource` | `data/<ns>/equilibrium/heat_source/`: `k`, `temperature` (none = evaporation, flowing only), `cools`, `fuelled`, `joined`, `max` |
| `room/Traits` | everything a scan asks about a block state, worked out once per state; forgotten when data packs or tags change |
| `room/BlockReader` | reads many blocks near each other: remembers sections and heights while open. One for the server thread; open, read, close in one go |
| `room/RoomScan`, `room/RoomShape` | what a scan found; holds nothing of the level, so it keeps no chunk in memory |
| `room/RoomScanner` | the scan itself: flood fill, what is behind each wall, doors, sources; `outdoors` holds the roof edge rule. Its working memory is used again |
| `room/Doors` | anything with an `open` property |
| `room/Room` | a scan plus its wall heat; `advance` reads doors and fires, catches up at most 72 h. `Behind` adds up the walls per neighbour room until the list of rooms changes |
| `room/RoomStore` | heat of rooms nobody uses, `data/equilibrium_rooms.dat`; recognises rooms by up to 16 cells |
| `room/Rooms` | which room a player is in, all scan limits, changed blocks, putting rooms away after 60 s. A cave is remembered for 60 s too: no new scan while the player stays in it and nothing changes near it |
| `mixin/ServerLevelMixin` | tells `Rooms` and `CauldronWater` about every changed block |
| `mixin/FoodDataMixin`, `ItemStackMixin`, `BottleItemMixin`, `CauldronMixin` | no healing when thirsty; bottles quench; filled bottles get marked; rain is boiled-grade |
| `player/Surroundings` | air, sun, rain, water, fire, cover and room around a player |
| `player/PlayerTicker` | one update per player per second; `update` reads the world, `apply` takes given surroundings (tests) |
| `player/StageEffects` | modifiers, hunger, no sprinting, damage; `severity()` 0 to 3 |
| `ModRules` | the five game rules as factors (spec 11) |
| `ClientSettings`, `client/SettingsScreen` | `config/equilibrium-client.json`: broken values get defaults; the screen saves when it closes |
| `player/Status`, `client/BodyIcon` | what the inventory tells; sent with the state when it changed enough. Lines are built on the client |
| `player/Warnings` | one line above the hotbar per worse stage, again only after a better one |
| `client/ScreenEffects`, `client/mixin/GuiMixin` | frost, heat, droplets at the end of the game's camera overlays, so behind the HUD; restart at nothing with a new player object |
| `client/BodySounds` | chattering teeth, pounding heart; sound events are in `sounds.json` only |
| `net/StatePayload`, `client/ClientState` | the own player's values, written into its `PlayerState` on the client |
| `net/DrinkPayload`, `client/HandDrinking` | asks for a gulp by hand |
| `client/ThirstBar`, `client/ItemLooks` | the bar, in one draw; filled models and all our tooltip lines (called by `client/mixin/ItemStackTooltipMixin`) |
| `command/EquilibriumCommand` | `/equilibrium get|room [player]`, `set body|wetness|thirst|walls <value> [player]` |
| `client/mixin/LocalPlayerMixin` | no sprinting from severity 2 |
| `mod/.../Equilibrium` | entry point, `id()`, `LOG` |
| `mod/.../client/EquilibriumClient` | client entry point |

**Build:** `mod/build.gradle` compiles against `../ModCreation/mod/build/libs/geoforge-0.1.0.jar` (build Geoforge first) and with
`-PwithGeoforge` runs with the whole pack from `../ModCreation/mod/libs`.

## Gotchas
- **Changing the room scan:** `RoomScanner` is the fast version of `ReferenceScan` (tests). Change both; `SameResultsGameTest` (random houses) and `runScenes` (caves, a village, every block of
  the pack) fail if they disagree.
- `BlockReader` and `RoomScanner` are single objects for the server thread. Never keep a reader open across a tick or a block change.
- With ImmediatelyFast, `GuiGraphics.blit` drops everything below 10% opacity: soft edges end in a hard line. `ScreenEffects` draws its own quad instead.
- Change a balance value, then run `DaysTest`: it holds whole days per climate and says who dies now. The body lags hours behind the target, so a noon target is not a day's peak.
- Game rules count for the whole test server: a test that changes one is alone in its batch and puts it back.
- A new food or armour in the pack needs a line in one of the `food/` or `clothing/` files; `runScenes` names what is missing and what no longer exists.
- Fabric shuffles the mods on every start of a development run, so two mods' mixins on one method can swap order between runs: a check that passed once proves little.
  Farm & Charm's early return hid our lines on stews in one run of two; `ItemStackTooltipMixin` wraps the whole method instead.
- Dishes eaten bite by bite off the block (Farmer's Delight's pies) need the block's own item in a `food/` file as well as the slice.
  The pumpkin pie block's item is `farmersdelight:debug_pumpkin_pie`. Items with their own `use` skip `ItemMixin`'s full-stomach rule (`DrinkMixin` does it for Farmer's Delight).
- World generation reports the blocks it places (`onBlockStateChange`) from worker threads, so the mixin returns off the server thread. From a hook, never `getChunk`
  (it can deadlock the server, as a generated cauldron did on 2026-12-30): use `getChunkNow`.
- Bakery's cakes: an empty hand picks them up, sneaking eats them, a knife cuts slices. Meadow's cheese wheels only give slices, so only the slices have values.
- `ArmorItem` includes horse and wolf armour: ask `ClothingKinds.isArmour`. Meadow's and Beach Party's armour materials are not registered, so those pieces are listed by id.
- Meadow's linen is in `#minecraft:wool`; the loom leaves it alone because it is a lining itself.
- The test mod lists and tags a few vanilla items (`stick`, `feather`, `apple`) as food, and logs one "listed twice" error on purpose.
- Machines: an item in slot 0 that the machine no longer accepts is finished; hoppers rely on that. Any `setItem` on slot 0 with another stack resets the progress.
- The machine models look south (the blockstates turn them), so the item models need their own `gui` rotation.
- `cullface` in a block model only on sides whose tagged faces close the whole side: More Culling stops drawing the ground behind any other (`culledSidesAreClosed`).
- There is one scan per tick on the whole server, and players and caves remember the game time: a test needs a tick per house, and one that sets time back a fresh player and `Rooms.forget()`.
- The client never knows a cauldron's quality, so `Taps` must not decide on it there: if the sides disagree, the server also starts drinking.
- Fabric's `UseBlockCallback` sends the click to the server only if the client returns `SUCCESS`.
- Peaceful refills the bar like hunger, so tests with thirst need another difficulty.
- Test players look straight ahead: `WaterGameTest.player` turns them down to the water at their feet.
- Cover is counted from the sky down, so it is cheap in deep caves; leaves and water don't count.
- Players can't be hurt for 60 ticks after joining; the test arena has a barrier roof unless `skyAccess = true`.
- `Climates` is the only way to read the climate; `GeoforgeClimate` must not be referenced anywhere else, or the mod breaks without Geoforge.
- A simulated player needs a connection that ignores disconnects (Cardinal Components kicks clients without its channels), and
  `hasChangedDimension()` after a portal trip, or it stays invulnerable. See `TestPlayers` and `Scenes`.
- Pack fires: `heat_source` tags. Whether one burns is read from a property *named* `lit` or `heat`: Meadow's `lit` is not
  `BlockStateProperties.LIT`, and Minecraft compares properties by identity. `Scenes` fails if a tagged pack block has neither.
- Rooms: doors opening and fires going out need no new scan. Heads inside a block keep the last room only right next to it.
- A room is put away without a last update: its chunks may be unloaded, and its fire would look out.
- Many tests leave their players standing, and those cause scans: a test that counts scans starts with `TestPlayers.leaveAll`, alone in its batch.
- The closed test arena is a room: use `skyAccess = true` for outdoors, and `Built` for rooms (they float, so part of the floor counts as outdoors).
- `Scenes` uses its own world `mod/run/scenes`; clean up what you build, or the next run measures it.
- Our damage bypasses armour **and enchantments**: with Protection IV, natural healing outran it and the Nether was livable for good.
