# Testing

| When | Run |
|---|---|
| Every step | `./gradlew build -q` (includes `:core:test`), about a minute |
| Gameplay code | also `./gradlew :mod:runGameTest` (server tests, no client) |
| Data files, pack changes | also `runScenes` with the pack: every food, drink and armour has values, no file names a missing item |
| End of a plan | one run in the full suite in a Geoforge world: fixed scenes and cost, at most 10 minutes |

- Test first for every formula. A bug gets a failing test before its fix.
- Numbers before screenshots; screenshots only for visual changes.
- **Fixed scenes:** temperate, desert, jungle, polar, cellar, magma depth, Nether with and without an ice room. Write down seed, position, time and
  weather in `debug/<undertaking>/profile.md`.
- `./gradlew :mod:runScenes -PwithGeoforge` runs them on a dedicated server with a simulated player and measures the cost on affinity `0xF` (grep `SCENE`). A scene with a problem does not stop the others; the run fails at the end.
- `./gradlew :mod:runViews -PwithGeoforge` opens a client, takes screenshots of all we draw and closes itself. It works on a fresh copy of the scenes world, so run `runScenes` once before. `EQ_VIEWS=<regex>` picks views by name, e.g. `EQ_VIEWS='machines-.*'`; `effects-cost-.*` measures the frame time without and with the screen effects.
- Reports name the tests run, the ones skipped and why. Never wait for far terrain after a teleport. Every launch goes through the test queue: see `CLAUDE.md`.
- A new checkout or worktree needs `mod/run/eula.txt` and `mod/run/server.properties` (`level-type=geoforge\:planet`, `level-seed=20261222`, port 25599, offline): copy
  them from an existing one. Without them the server stops at once, or the scenes run in a plain world and fail below y -64.
- `./gradlew build` starts the in-game test server too, so it needs a turn as well; `./gradlew build -x :mod:runGameTest` and `:core:test` don't. From the checkout, in the background:
  `pwsh -File F:/MinecraftSymbLink/test-queue/queue.ps1 run -Name "Equilibrium: scenes" -Dir . -Command "./gradlew :mod:runScenes -PwithGeoforge"`
