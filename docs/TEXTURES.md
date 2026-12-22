# Textures needed from the user

PNG with transparency, no partly see-through edges except where noted. Placeholders with the same names are used until these arrive, so a file can simply be
replaced. Paths are below `mod/src/main/resources/assets/equilibrium/textures/`.

**Coloured or white?** Coloured, except the water layers of the containers: those are tinted by the game, so one drawing shows every water quality.

## Plan 3: thirst and containers
| File | Size | What |
|---|---|---|
| `gui/sprites/hud/thirst_empty.png` | 9x9 | outline or dark background of one drop; always drawn first, the others go on top |
| `gui/sprites/hud/thirst_full.png` | 9x9 | full drop, coloured (blue) |
| `gui/sprites/hud/thirst_half.png` | 9x9 | only the **right** half filled: the bar empties from the left, like hunger |
| `gui/sprites/hud/thirst_full_ill.png`, `thirst_half_ill.png` | 9x9 | the same in a sick colour (murky green) |
| `item/waterskin.png`, `big_waterskin.png`, `water_bag.png` | 16x16 | the container itself, coloured; this is also how it looks empty |
| `item/waterskin_water.png`, `big_waterskin_water.png`, `water_bag_water.png` | 16x16 | **white and greys**: only the pixels where water shows (a window, a wet patch, drops at the spout), same position as on the container. Tinted by quality: raw murky green, salt grey-blue, clean blue, filtered bright cyan |
| `mob_effect/water_sickness.png` | 18x18 | illness icon, coloured |

The thirst icons sit right above the hunger icons, so the same outline weight as vanilla's `food_empty` looks best. 1 pixel of space is not needed: icons are drawn
8 pixels apart and overlap by one column, as in vanilla.

## Plan 4: machines
Blocks (16x16 per face, coloured). The shape is still open, so wait with these until the blocks are designed.

| File | What |
|---|---|
| `block/water_boiler_front.png`, `_front_on.png`, `_side.png`, `_top.png` | a normal cube like the furnace; `_front_on` while burning |
| `block/water_filterer*.png` | a barrel standing on a cauldron: best as a Blockbench model, with the texture that comes with it |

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

## Later
| File | Size | What |
|---|---|---|
| wool cloth (plan 5) | 16x16 | item, coloured |
| frost edge, heat edge, droplets (plan 6) | 512x288, stretched to the screen | transparent, soft edges allowed, empty centre. Frost and droplets coloured; the heat edge **white**, so its colour can follow the stage |
