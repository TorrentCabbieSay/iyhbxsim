#!/usr/bin/env python3
"""Draws what the crime content needs: the rope, the ransom note, the protection ledger and the warning placard (item
textures and models), the interrogation chair and the buried cache (block textures, models, blockstates, the chair's loot
table), their recipes, and the scar overlay that survivors carry.

Needs Pillow and numpy; run from the repository root.
"""
import json
import os

import numpy as np
from PIL import Image

ASSETS = "src/main/resources/assets/golfgti"
DATA = "src/main/resources/data/golfgti"
SIDES = ("north", "south", "east", "west", "up", "down")


def noise(x, y, seed):
    """A number from 0 to 1 for each pixel, the same on every machine."""
    h = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def clamp(v):
    return int(max(0, min(255, round(v))))


def canvas(size=16):
    return np.zeros((size, size, 4), dtype=np.uint8)


def put(img, x, y, rgb, shade=0.0, alpha=255):
    if 0 <= x < img.shape[1] and 0 <= y < img.shape[0]:
        img[y, x] = [clamp(rgb[0] + shade), clamp(rgb[1] + shade), clamp(rgb[2] + shade), alpha]


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(img, "RGBA").save(path)


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as out:
        json.dump(data, out, indent=2)
        out.write("\n")


# ---------------------------------------------------------------- item textures

def rope():
    img = canvas()
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            for r in (3.2, 5.2):
                if abs(d - r) < 1.1:
                    twist = 14 if (x + y) % 3 == 0 else -10
                    put(img, x, y, (190, 160, 100), twist + (noise(x, y, 1) - 0.5) * 14)
    for i in range(5):
        put(img, 12 + i // 2, 11 + i, (170, 140, 86), (i % 2) * 12 - 6)
    return img


def note():
    img = canvas()
    for y in range(2, 14):
        for x in range(3, 13):
            put(img, x, y, (232, 222, 196), (noise(x, y, 2) - 0.5) * 14 - (18 if x in (3, 12) or y in (2, 13) else 0))
    for y in (5, 7, 9, 11):
        for x in range(5, 11):
            if noise(x, y, 3) > 0.25:
                put(img, x, y, (150, 14, 18), (noise(x, y, 4) - 0.5) * 20)
    return img


def ledger():
    img = canvas()
    for y in range(1, 15):
        for x in range(3, 13):
            put(img, x, y, (112, 30, 34), (noise(x, y, 5) - 0.5) * 16 - (22 if x in (3, 12) or y in (1, 14) else 0))
    for y in range(1, 15):
        put(img, 4, y, (60, 14, 16))
    for x, y in ((11, 1), (12, 1), (12, 2), (11, 14), (12, 14), (12, 13)):
        put(img, x, y, (196, 158, 70))
    for x, y in ((8, 6), (7, 7), (8, 7), (9, 7), (8, 8), (8, 9)):
        put(img, x, y, (60, 190, 110))
    return img


def placard():
    img = canvas()
    for y in range(3, 13):
        for x in range(2, 14):
            grain = 12 if (y % 3 == 0) else -4
            put(img, x, y, (132, 96, 58), grain + (noise(x, y, 6) - 0.5) * 16 - (26 if x in (2, 13) or y in (3, 12) else 0))
    for i in range(6):
        put(img, 5 + i, 5 + i, (140, 12, 16))
        put(img, 10 - i, 5 + i, (140, 12, 16))
    for x in (7, 8):
        put(img, x, 1, (190, 160, 100))
        put(img, x, 2, (190, 160, 100))
    return img


# ---------------------------------------------------------------- block textures

def chair_wood():
    img = canvas()
    for y in range(16):
        for x in range(16):
            band = y in (3, 4, 11, 12)
            base = (74, 74, 82) if band else (96, 64, 40)
            grain = (8 if y % 4 == 1 else -6) if not band else (noise(x, y, 7) - 0.5) * 10
            put(img, x, y, base, grain + (noise(x, y, 8) - 0.5) * 14)
    return img


def stash():
    img = canvas()
    for y in range(16):
        for x in range(16):
            put(img, x, y, (112, 82, 56), (noise(x, y, 9) - 0.5) * 36)
    for y in range(5, 11):
        for x in range(4, 12):
            edge = x in (4, 11) or y in (5, 10)
            put(img, x, y, (84, 80, 78) if edge else (118, 114, 108), (noise(x, y, 10) - 0.5) * 12)
    put(img, 8, 7, (196, 158, 70))
    put(img, 8, 8, (196, 158, 70))
    return img


def scar():
    """Pale thin lines and dots laid over the skin of whatever creature carries them; the same all over."""
    img = np.zeros((64, 64, 4), dtype=np.uint8)
    for cy in range(0, 64, 5):
        for cx in range(0, 64, 5):
            if noise(cx, cy, 91) > 0.55:
                continue
            x, y = cx + int(noise(cx, cy, 92) * 3), cy + int(noise(cx, cy, 93) * 3)
            run = 3 + int(noise(cx, cy, 94) * 4)
            for i in range(run):
                put(img, x + i, y + i // 2, (206, 150, 140), 0, 150 - i * 12)
    return img


# ---------------------------------------------------------------- models

def chair_model():
    boxes = [[3, 8, 3, 13, 10, 13], [3, 10, 11, 13, 16, 13], [3, 0, 3, 5, 8, 5], [11, 0, 3, 13, 8, 5], [3, 0, 11, 5, 8, 13], [11, 0, 11, 13, 8, 13]]
    return {
        "parent": "minecraft:block/block",
        "textures": {"wood": "golfgti:block/interrogation_chair", "particle": "golfgti:block/interrogation_chair"},
        "elements": [{"from": [b[0], b[1], b[2]], "to": [b[3], b[4], b[5]], "faces": {side: {"texture": "#wood"} for side in SIDES}} for b in boxes],
    }


def shaped(pattern, key, result, count=1):
    return {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": {"id": result, "count": count}}


def shapeless(ingredients, result, count=1):
    return {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ingredients, "result": {"id": result, "count": count}}


def main():
    for name, img in (("rope", rope()), ("ransom_note", note()), ("protection_ledger", ledger()), ("warning_placard", placard())):
        save(img, "%s/textures/item/%s.png" % (ASSETS, name))
        write_json("%s/models/item/%s.json" % (ASSETS, name), {"parent": "minecraft:item/generated", "textures": {"layer0": "golfgti:item/" + name}})
    save(chair_wood(), "%s/textures/block/interrogation_chair.png" % ASSETS)
    save(stash(), "%s/textures/block/stash.png" % ASSETS)
    save(scar(), "%s/textures/entity/wound_scar.png" % ASSETS)
    write_json("%s/models/block/interrogation_chair.json" % ASSETS, chair_model())
    write_json("%s/models/item/interrogation_chair.json" % ASSETS, {"parent": "golfgti:block/interrogation_chair"})
    write_json("%s/blockstates/interrogation_chair.json" % ASSETS, {"variants": {
        "facing=north": {"model": "golfgti:block/interrogation_chair"},
        "facing=east": {"model": "golfgti:block/interrogation_chair", "y": 90},
        "facing=south": {"model": "golfgti:block/interrogation_chair", "y": 180},
        "facing=west": {"model": "golfgti:block/interrogation_chair", "y": 270}}})
    write_json("%s/models/block/stash.json" % ASSETS, {"parent": "minecraft:block/cube_all", "textures": {"all": "golfgti:block/stash"}})
    write_json("%s/blockstates/stash.json" % ASSETS, {"variants": {"": {"model": "golfgti:block/stash"}}})
    write_json("%s/loot_table/blocks/interrogation_chair.json" % DATA, {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": "golfgti:interrogation_chair"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    r = "%s/recipe" % DATA
    write_json(r + "/rope.json", shaped(["S", "S", "S"], {"S": {"item": "minecraft:string"}}, "golfgti:rope", 2))
    write_json(r + "/ransom_note.json", shapeless([{"item": "minecraft:paper"}, {"item": "minecraft:ink_sac"}], "golfgti:ransom_note"))
    write_json(r + "/protection_ledger.json", shapeless([{"item": "minecraft:book"}, {"item": "minecraft:ink_sac"}, {"item": "minecraft:emerald"}], "golfgti:protection_ledger"))
    write_json(r + "/warning_placard.json", shapeless([{"item": "minecraft:paper"}, {"item": "minecraft:stick"}, {"item": "minecraft:ink_sac"}], "golfgti:warning_placard", 2))
    write_json(r + "/interrogation_chair.json", shaped(["B  ", "BBB", "I I"], {"B": {"tag": "minecraft:planks"}, "I": {"item": "minecraft:iron_ingot"}}, "golfgti:interrogation_chair"))
    print("crime assets written")


if __name__ == "__main__":
    main()
