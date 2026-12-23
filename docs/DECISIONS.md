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
| 2026-12-22 | Water: raw 25%, boiled or from a clean source 5%, then filtered 0%, rolled per gulp; three leather containers; boiler and filterer are the only machines | user |
| 2026-12-22 | Six plans instead of five: the machines get their own (4), food and armour move to 5, display and balance to 6; a simple thirst bar comes with thirst (3) | thirst can kill, so it must be visible from the start |
| 2026-12-22 | Built in one session without subagents, step by step | user |
| 2026-12-22 | Machines: models in `docs/design/` from vanilla textures; the boiler's fire burns only while there is water to boil; hoppers take only finished containers; empty slots say what they want, as the pack has no recipe viewer | models and plan approved by the user |
| 2026-12-23 | Food, clothing and lining values: one file per kind, all our own | balance in a few small files; Let's Do Compat's list is GPL |
| 2026-12-23 | An achievement tab teaches the mod; every description says what to do | user; the pack has no recipe viewer |
| 2026-12-23 | Quenching food and drink goes down on a full stomach while the bar has room | otherwise tea is refused when not hungry |
| 2026-12-23 | A lining is stored as an item id on the piece | armour survives if the mod of the lining is removed |
| 2026-12-23 | Sun warms by 4 + 6 x (1 - humidity)^2 instead of a flat 4 (user) | in the old deserts only thirst mattered; damp climates keep about +4 to +5 |
| 2026-12-23 | Server settings are game rules, not a file | per world, on the game's own screen, no config library in the pack |
| 2026-12-23 | Screen effects from a mixin into `Gui`, not `HudRenderCallback` | the Fabric event comes after the hotbar and would cover it |
| 2026-12-23 | A line of text names the danger and its cause | effects and sounds alone don't say what to do, and can be turned off |

## Early checks (plan 1, task 7, 2026-12-22)
| Question | Finding | Consequence |
|---|---|---|
| Overlays | A full-screen texture and a second bar row from `HudRenderCallback` draw correctly under Sodium and under Halcyon's raster mode (1280x720 test client, without the pack) | plans 3 and 6 use `HudRenderCallback` |
| Overlays with Halcyon's ray tracing on | The traced picture is copied over the finished frame: the vanilla hotbar disappears too | nothing to do here; Halcyon needs its HUD split first (its `docs/profiler/overlay.md`) |
| Loom | `UseBlockCallback` with wool in hand catches the loom; an empty hand still opens the normal screen | plan 5: wool cloth this way |
| Boiling | A campfire/furnace recipe with a `fabric:components` ingredient takes only water bottles, and its result keeps extra components | not used: only the water boiler boils (user) |
| Pack stoves | All carry `#c:allows_cooking`; Candlelight's extend Farm & Charm's `StoveBlock` | not used: only the water boiler boils (user) |
| Timber well | Turns an empty bucket into a plain `minecraft:water_bucket`; ignores bottles | plan 3: fill bottles and waterskins from it; buckets can't be drunk from. It holds a limited level (`TimberWellBlock.hasWater`, `drink`). Read from the jar, not tried |
| Pack recipes | `farm_and_charm:water_bottles` holds only water buckets; HerbalBrews' `small_water_fill` takes any potion | fine as it is: prepared drinks are always safe |
