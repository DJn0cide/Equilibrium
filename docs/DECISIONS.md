# Decisions

One line each. Don't reopen one without new facts. Design choices and their alternatives are in the spec, section 12.

| Date | Choice | Reason |
|---|---|---|
| 2026-12-22 | Own temperature system, not Thermoo | room heat and the thirst loop are the core |
| 2026-12-22 | Room heat is stored per room, in V1 | climate must decide building materials (user) |
| 2026-12-22 | Ice: regular nothing, running water a little, packed more, blue most | user |
| 2026-12-22 | No clothing makes the Nether livable for good; blue ice linings buy time | user |
| 2026-12-22 | Ice and water only cool, fires only warm; 2 running water per room; rooms up to 4,000 cells; roof edge of 2 blocks is outdoors | plan 2, approved by the user |
| 2026-12-22 | Data files find blocks by name pattern too | pack mods generate hundreds of blocks no tag can list |
| 2026-12-22 | No warmth through the walls of a known room, in or out | consistent with rooms; an open door does not help |
| 2026-12-22 | Built in one session without subagents, step by step | user |

## Early checks (plan 1, task 7, 2026-12-22)
| Question | Finding | Consequence |
|---|---|---|
| Overlays | A full-screen texture and a second bar row from `HudRenderCallback` draw correctly under Sodium and under Halcyon's raster mode (1280x720 test client, without the pack) | plan 5 uses `HudRenderCallback` |
| Overlays with Halcyon's ray tracing on | The traced picture is copied over the finished frame: the vanilla hotbar disappears too | nothing to do here; Halcyon needs its HUD split first (its `docs/profiler/overlay.md`) |
| Loom | `UseBlockCallback` with wool in hand catches the loom; an empty hand still opens the normal screen | plan 4: wool cloth this way |
| Boiling | A campfire/furnace recipe with a `fabric:components` ingredient takes only water bottles, and its result keeps extra components | plan 3: boiling is plain recipe data, no mixin |
| Pack stoves | All carry `#c:allows_cooking`; Candlelight's extend Farm & Charm's `StoveBlock` | plan 3: one `UseBlockCallback` on that tag. Read from the jars, not tried |
| Timber well | Turns an empty bucket into a plain `minecraft:water_bucket`; ignores bottles | plan 3: mark the bucket clean after use, and add bottles and waterskins. Read from the jar, not tried |
| Pack recipes | `farm_and_charm:water_bottles` holds only water buckets; HerbalBrews' `small_water_fill` takes any potion | plan 3: check that raw or salt water in these recipes does what the spec wants |
