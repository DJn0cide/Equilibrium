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
| `mod/.../Equilibrium` | entry point, `id()`, `LOG` |
| `mod/.../client/EquilibriumClient` | client entry point |

**Build:** `mod/build.gradle` compiles against `../ModCreation/mod/build/libs/geoforge-0.1.0.jar` (build Geoforge first) and with
`-PwithGeoforge` runs with the whole pack from `../ModCreation/mod/libs`.
