# Textures needed from the user

PNG with transparency, no partly see-through edges except where noted. Placeholders with the same names are used until these arrive, so a file can simply be
replaced. Paths are below `mod/src/main/resources/assets/equilibrium/textures/`.

## Delivered by the user on 2026-12-22 (plan 3)
| File | Size | What |
|---|---|---|
| `gui/sprites/hud/thirst_empty.png`, `thirst_full.png`, `thirst_half.png`, `thirst_full_ill.png`, `thirst_half_ill.png` | 9x9 | the bar, also the drop in tooltips; the half ones are filled in their lower half |
| `item/waterskin.png`, `big_waterskin.png`, `water_bag.png`, each also `_filled` | 16x16 | containers, empty and with water inside |
| `mob_effect/water_sickness.png` | 18x18 | illness |

## Plan 4: machines
Blocks: nothing to draw, both models use vanilla textures (`docs/design/`).

Screens: a 256x256 PNG with the 176x166 panel in the top left corner, the rest transparent. Coloured, in vanilla's style (panel `#C6C6C6`) or your own. No text: the game
writes the title (from 8, 6) and "Inventory" (from 8, 72). A slot is 18x18 with the item in its inner 16x16; positions below are the inner corner.
The player's inventory is always at 8, 84 (3 rows of 9) and 8, 142 (hotbar).

| File | Slots and moving parts |
|---|---|
| `gui/container/water_boiler.png` | container 80, 17; fuel 80, 53; empty flame at 81, 36 |
| `gui/sprites/container/water_boiler/lit.png` | 14x14 flame, drawn from the bottom up as the fuel burns down |
| `gui/sprites/container/water_boiler/bubbles.png` | 12x29 at 60, 14; appears from the bottom up while boiling |
| `gui/container/water_filterer.png` | sand 53, 17; coal block 80, 17; fabric 107, 17; container 80, 53 |
| `gui/sprites/container/water_filterer/drip.png` | 8x16 at 84, 35; appears from the top down while filtering |

## Plan 5: food and armour
| File | Size | What |
|---|---|---|
| `item/wool_cloth.png` | 16x16 | folded wool cloth, coloured (placeholder in use) |

## Plan 6: display (placeholders in use)
| File | Size | What |
|---|---|---|
| `misc/frost_edge.png`, `misc/droplets.png` | 512x288, stretched to the screen | coloured, transparent, soft edges allowed, empty centre |
| `misc/heat_edge.png` | 512x288 | the same, but **white**: the game colours it from orange to red |
| `gui/sprites/status/body_cold.png`, `body_fine.png`, `body_hot.png` | 9x9 | coloured icon in the inventory; `body_fine` is also on the settings button |
