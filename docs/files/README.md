# Per-file docs

What each major file does. **Update the matching entry whenever you change the code.** Files over ~200 lines, or with behaviour that isn't
obvious, get their own doc here; the rest get one line. `CODEMAP.md` is the generated outline with line numbers.

| File | Job |
|---|---|
| `core/Climate` | the climate at one position (record) |
| `core/Air` | air and rock temperature: day offset, rain, depth heat (spec 3) |
| `core/Clothing` | insulation, breathability, ice linings; an empty slot is fully breathable |
| `core/Body` | felt temperature, comfort range, target, step, stages (spec 5, 9). Blue ice slows only overheating |
| `core/Wetness` | soaking and drying (spec 6) |
| `climate/Climates` | the climate anywhere: Geoforge, then dimension file, then biome; day cycle; hot floor |
| `climate/GeoforgeClimate` | the only class that touches Geoforge, loaded only when it is present |
| `climate/DimensionClimate` | `data/<ns>/equilibrium/dimension/<path>.json`, named after the dimension: `temperature`, `humidity`, `hot_floor`, `day_cycle` |
| `climate/FallbackClimate` | biome temperature x 25 - 5, colder with height; no Geoforge |
| `player/PlayerState` | body and wetness: saved attachment, invalid values repaired, not kept on death |
| `player/Surroundings` | air, sun, rain, water, fire and cover around a player. **Plan 2 puts rooms in here** |
| `player/PlayerTicker` | one update per player per second; `update` reads the world, `apply` takes given surroundings (tests) |
| `player/StageEffects` | modifiers, hunger, no sprinting, damage; `severity()` 0 to 3 |
| `net/StatePayload`, `client/ClientState` | the own player's values on the client |
| `command/EquilibriumCommand` | `/equilibrium get [player]`, `set body|wetness <value> [player]` |
| `client/mixin/LocalPlayerMixin` | no sprinting from severity 2 |
| `mod/.../Equilibrium` | entry point, `id()`, `LOG` |
| `mod/.../client/EquilibriumClient` | client entry point |

**Build:** `mod/build.gradle` compiles against `../ModCreation/mod/build/libs/geoforge-0.1.0.jar` (build Geoforge first) and with
`-PwithGeoforge` runs with the whole pack from `../ModCreation/mod/libs`.

## Gotchas
- Cover is counted from the sky down, so it is cheap in deep caves; leaves and water don't count. Until plan 2 a roof counts as cover.
- Players can't be hurt for 60 ticks after joining; the test arena has a barrier roof unless `skyAccess = true`.
- `Climates` is the only way to read the climate; `GeoforgeClimate` must not be referenced anywhere else, or the mod breaks without Geoforge.
- A simulated player needs a connection that ignores disconnects (Cardinal Components kicks clients without its channels), and
  `hasChangedDimension()` after a portal trip, or it stays invulnerable. See `TestPlayers` and `Scenes`.
- Pack fires: tag `equilibrium:warms_nearby`. Whether one burns is read from a property *named* `lit` or `heat`: Meadow's `lit` is not
  `BlockStateProperties.LIT`, and Minecraft compares properties by identity. `Scenes` fails if a tagged pack block has neither.
- Our damage bypasses armour **and enchantments**: with Protection IV, natural healing outran it and the Nether was livable for good.
