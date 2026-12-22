# Per-file docs

What each major file does. **Update the matching entry whenever you change the code.** Files over ~200 lines, or with behaviour that isn't
obvious, get their own doc here; the rest get one line. `CODEMAP.md` is the generated outline with line numbers.

| File | Job |
|---|---|
| `mod/.../Equilibrium` | entry point, `id()`, `LOG` |
| `mod/.../client/EquilibriumClient` | client entry point |

**Build:** `mod/build.gradle` compiles against `../ModCreation/mod/build/libs/geoforge-0.1.0.jar` (build Geoforge first) and with
`-PwithGeoforge` runs with the whole pack from `../ModCreation/mod/libs`.
