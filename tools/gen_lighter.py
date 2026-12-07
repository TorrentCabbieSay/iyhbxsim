#!/usr/bin/env python3
"""Builds the lighter: a flip lighter of brushed steel, as a model of a case, its lid thrown back, a brass collar and
the wick, and the sheet that paints them.

Needs Pillow and numpy; run from the repository root.
"""
import json
import os

import numpy as np
from PIL import Image

ASSETS = "src/main/resources/assets/golfgti"
SHEET = 16

STEEL = (176, 182, 190)
STEEL_DK = (112, 118, 128)
BRASS = (196, 158, 70)
WICK = (236, 226, 200)


def noise(x, y, seed):
    """A number from 0 to 1 for each pixel, the same on every machine."""
    h = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def clamp(v):
    return int(max(0, min(255, round(v))))


def sheet():
    img = np.zeros((SHEET, SHEET, 4), dtype=np.uint8)

    def put(x, y, rgb, shade=0.0):
        img[y, x] = [clamp(rgb[0] + shade), clamp(rgb[1] + shade), clamp(rgb[2] + shade), 255]

    # Case steel (0,0): fine vertical brushing, a lighter streak on the left
    for y in range(8):
        for x in range(8):
            put(x, y, STEEL, (noise(x, 0, 1) - 0.5) * 18 + (14 if x == 1 else 0) - (20 if x == 7 else 0))
    # Lid steel (8,0), a shade darker
    for y in range(8):
        for x in range(8, 16):
            put(x, y, STEEL_DK, (noise(x, 0, 2) - 0.5) * 14)
    # Brass (0,8)
    for y in range(8, 16):
        for x in range(8):
            put(x, y, BRASS, (noise(x, y, 3) - 0.5) * 16 - (18 if y % 2 else 0))
    # Wick (8,8)
    for y in range(8, 16):
        for x in range(8, 16):
            put(x, y, WICK, (noise(x, y, 4) - 0.5) * 14 - (14 if (x + y) % 2 else 0))
    return img


CASE = [0, 0, 8, 8]
LID = [8, 0, 16, 8]
BRASS_UV = [0, 8, 8, 16]
WICK_UV = [8, 8, 16, 16]
SIDES = ("north", "south", "east", "west", "up", "down")


def box(a, b, region, **extra):
    el = {"from": a, "to": b, "faces": {side: {"uv": region, "texture": "#0"} for side in SIDES}}
    el.update(extra)
    return el


def lighter():
    return [
        box([6, 1, 6.5], [10, 9, 9.5], CASE),
        box([6.2, 9, 7], [9.8, 10, 9], BRASS_UV),
        box([7.4, 10, 7.4], [8.6, 11.4, 8.6], WICK_UV),
        # The lid, thrown back on its hinge at the back of the case
        box([6, 9, 9.5], [10, 13, 10.3], LID, rotation={"origin": [8, 9, 9.9], "axis": "x", "angle": 22.5}),
    ]


DISPLAY = {
    "firstperson_righthand": {"rotation": [0, 0, -8], "translation": [0, 3, 1], "scale": [0.8, 0.8, 0.8]},
    "firstperson_lefthand": {"rotation": [0, 0, 8], "translation": [0, 3, 1], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 1.5, 0.8], "scale": [0.7, 0.7, 0.7]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 1.5, 0.8], "scale": [0.7, 0.7, 0.7]},
    "gui": {"rotation": [20, 30, 0], "translation": [0, -1, 0], "scale": [1.3, 1.3, 1.3]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, -1, 0], "scale": [1.3, 1.3, 1.3]},
}


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


def main():
    Image.fromarray(sheet(), "RGBA").save(os.path.join(ASSETS, "textures", "item", "lighter.png"))
    write_json(os.path.join(ASSETS, "models", "item", "lighter.json"),
               {"credit": "tools/gen_lighter.py", "texture_size": [SHEET, SHEET],
                "textures": {"0": "golfgti:item/lighter", "particle": "golfgti:item/lighter"}, "display": DISPLAY, "elements": lighter()})


if __name__ == "__main__":
    main()
