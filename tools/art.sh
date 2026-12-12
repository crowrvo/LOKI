#!/usr/bin/env bash
# Rebuilds every GUI sprite from the generated art in art/raw. Run from the project root.
# Grid periods: the pixel size each image is sampled at (smaller = more detail, bigger sprite).
set -euo pipefail

px() { java tools/Pixelate.java "art/raw/$1.png" "art/px/$2.png" ${3:-}; }
slice() { java tools/Slice.java "art/px/$1.png" art/pieces "$2"; }

mkdir -p art/px art/pieces
rm -f art/pieces/*.png

px panel panel;                    slice panel panel        # window frame, native grid
px sheet1 sheet1;                  slice sheet1 s1          # fields, insets, frames
px sheet1 sheet1_half 8.44;        slice sheet1_half h1     # buttons at half size (3px caps)
px logo logo_16 16                                          # emblem + wordmark, 25px tall
px hud hud_small 10.14;            slice hud_small hud      # bars, 21px medallions, socket
px hotbar hotbar_small 17;         slice hotbar_small hotbar # 23x22 slots
px vitality vitality_small 38.4;   slice vitality_small vitality

java tools/ArtSprites.java

java tools/Icons.java                                       # hand-drawn menu icons, currency glyphs, dock
java tools/HeartSprites.java                                # HotM/HotF node sheets (heart_*.png) -> heart/*
java tools/InventorySprites.java                            # inventory slots, armor markers, Codex icons (inventory.png) -> inv_*, codex_*

# SkyBlock Menu (Hall) and Profiles: GPT originals in art/raw/hall_*_src.png, pixelated next to them
hall() { java tools/Pixelate.java "art/raw/hall_$1_src.png" "art/raw/hall_$2.png" "$3"; }
hall bg bg 4.775                                            # the longhouse scene, 350x196 (texture, hit map in hall_bg.json)
hall rift_bg rift_bg 4.775                                  # the Rift chamber, same layout (hall_rift_bg.json)
hall ui ui_small 7.035                                      # plates, hover card, banner, tabs, medallion
hall profiles profiles 4.7                                  # profile cards, crests, pedestal, buttons
hall icons icons 8; hall icons icons_small 16               # 6x3 icon grid, ~28px and ~14px
hall pets pets 5.8                                          # resting pets at the scene wolf's scale
java tools/HallSprites.java                                 # -> sprites/hall/*, textures/gui/hall/hall_bg.png
java tools/MirrorSprites.java                               # hall_mirror.png -> sprites/hall/mirror (24x44, glass hollow) + icon_small_mirror (17x17)

java tools/ShopPortraits.java                               # art/raw/shop_<npc>.png -> sprites/shop/npc_<npc>.png (84x126 shopkeeper portraits)
