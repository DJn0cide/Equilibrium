# Testing

| When | Run |
|---|---|
| Every step | `./gradlew build -q` (includes `:core:test`), about a minute |
| Gameplay code | also `./gradlew :mod:runGameTest` (server tests, no client) |
| Data files, pack changes | also the pack test (from plan 5): every food, drink and armour has values, no file names a missing item |
| End of a plan | one run in the full suite in a Geoforge world: fixed scenes and cost, at most 10 minutes |

- Test first for every formula. A bug gets a failing test before its fix.
- Numbers before screenshots; screenshots only for visual changes.
- **Fixed scenes:** temperate, desert, jungle, polar, cellar, magma depth, Nether with and without an ice room. Write down seed, position, time and
  weather in `debug/<undertaking>/profile.md`.
- `./gradlew :mod:runScenes -PwithGeoforge` runs them on a dedicated server with a simulated player and measures the cost on affinity `0xF` (grep `SCENE`).
- `./gradlew :mod:runViews -PwithGeoforge` opens a client, takes screenshots of all we draw and closes itself. Needs `mod/run/saves/views`, a copy of `mod/run/scenes`.
- Reports name the tests run, the ones skipped and why. Never wait for far terrain after a teleport. One client at a time, close only your own: see `CLAUDE.md`.
