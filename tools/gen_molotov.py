#!/usr/bin/env python3
"""Builds the Molotov cocktail: a model of a glass bottle of amber fuel with a rag stuffed in its neck, its sheet, and
two more models with the rag alight, the flame turned two ways so that it flickers; golfgti:lit and golfgti:flicker
choose between them.

The bottle stands along y: two slabs crossed for the body, a box for the shoulder, a thin neck, and the rag with a tail
hanging out. Fuel sits inside the glass, so the glass is drawn after it.

Needs Pillow and numpy; run from the repository root.
"""
import json
import os

import numpy as np
from PIL import Image

ASSETS = "src/main/resources/assets/golfgti"
SHEET = 32

GLASS = (96, 156, 126)
GLASS_HI = (190, 228, 208)
EDGE = (44, 82, 66)
FUEL = (206, 126, 32)
FUEL_DK = (150, 84, 22)
RAG = (226, 218, 192)
RAG_DK = (168, 158, 132)
FLAME_OUT = (232, 90, 20)
FLAME_MID = (255, 170, 40)
FLAME_IN = (255, 238, 160)


def noise(x, y, seed):
    """A number from 0 to 1 for each pixel, the same on every machine."""
    h = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def clamp(v):
    return int(max(0, min(255, round(v))))


def sheet():
    img = np.zeros((SHEET, SHEET, 4), dtype=np.uint8)

    def put(x, y, rgb, a=255, shade=0.0):
        img[y, x] = [clamp(rgb[0] + shade), clamp(rgb[1] + shade), clamp(rgb[2] + shade), a]

    # Glass (0,0): a pane with a dark rim and a bright streak down one side
    for y in range(8):
        for x in range(8):
            edge = x in (0, 7) or y in (0, 7)
            if edge:
                put(x, y, EDGE, 215)
            elif x == 2 and 1 < y < 6:
                put(x, y, GLASS_HI, 190)
            else:
                put(x, y, GLASS, 175, (noise(x, y, 1) - 0.5) * 10)
    # Neck glass (8,0), thinner and darker, the same for the shoulder
    for y in range(8):
        for x in range(8, 16):
            put(x, y, GLASS, 215, -14 + (noise(x, y, 2) - 0.5) * 8)
    # Fuel (16,0): amber, darker towards the bottom
    for y in range(8):
        for x in range(16, 24):
            put(x, y, FUEL, 255, -10 * y / 7 - 28 * (y == 7) + (noise(x, y, 3) - 0.5) * 12)
    # Rag (24,0): a coarse weave
    for y in range(8):
        for x in range(24, 32):
            weave = (x + y) % 2
            put(x, y, RAG if weave else RAG_DK, 255, (noise(x, y, 4) - 0.5) * 16)
    # Flames, two frames at (0,16) and (8,16); the second leans and is shorter at the tip
    frames = [
        {(3, 0): FLAME_OUT, (4, 0): None, (3, 1): FLAME_MID, (4, 1): FLAME_OUT, (3, 2): FLAME_MID, (4, 2): FLAME_MID, (2, 3): FLAME_OUT,
         (3, 3): FLAME_IN, (4, 3): FLAME_MID, (5, 3): FLAME_OUT, (2, 4): FLAME_MID, (3, 4): FLAME_IN, (4, 4): FLAME_IN, (5, 4): FLAME_MID,
         (1, 5): FLAME_OUT, (2, 5): FLAME_MID, (3, 5): FLAME_IN, (4, 5): FLAME_IN, (5, 5): FLAME_MID, (6, 5): FLAME_OUT,
         (2, 6): FLAME_OUT, (3, 6): FLAME_MID, (4, 6): FLAME_MID, (5, 6): FLAME_OUT, (3, 7): FLAME_OUT, (4, 7): FLAME_OUT},
        {(4, 0): FLAME_OUT, (4, 1): FLAME_MID, (5, 1): FLAME_OUT, (3, 2): FLAME_OUT, (4, 2): FLAME_MID, (3, 3): FLAME_MID, (4, 3): FLAME_IN,
         (5, 3): FLAME_MID, (2, 4): FLAME_OUT, (3, 4): FLAME_MID, (4, 4): FLAME_IN, (5, 4): FLAME_MID, (6, 4): FLAME_OUT,
         (2, 5): FLAME_MID, (3, 5): FLAME_IN, (4, 5): FLAME_IN, (5, 5): FLAME_MID, (1, 6): FLAME_OUT, (2, 6): FLAME_MID, (3, 6): FLAME_MID,
         (4, 6): FLAME_MID, (5, 6): FLAME_OUT, (6, 6): FLAME_OUT, (2, 7): FLAME_OUT, (3, 7): FLAME_OUT, (4, 7): FLAME_OUT, (5, 7): FLAME_OUT},
    ]
    for n, frame in enumerate(frames):
        for (x, y), c in frame.items():
            if c is not None:
                put(8 * n + x, 16 + y, c)
    return img


def uv(x0, y0, x1, y1):
    """Pixels of the sheet to the 0..16 a model counts in."""
    k = 16.0 / SHEET
    return [round(x0 * k, 4), round(y0 * k, 4), round(x1 * k, 4), round(y1 * k, 4)]


GLASS_UV = uv(0, 0, 8, 8)
NECK_UV = uv(8, 0, 16, 8)
FUEL_UV = uv(16, 0, 24, 8)
RAG_UV = uv(24, 0, 32, 8)
SIDES = ("north", "south", "east", "west", "up", "down")


def box(a, b, region, **extra):
    el = {"from": a, "to": b, "faces": {side: {"uv": region, "texture": "#0"} for side in SIDES}}
    el.update(extra)
    return el


def bottle():
    e = [box([5.7, 1.4, 5.7], [10.3, 7.4, 10.3], FUEL_UV, shade=False)]
    e.append(box([4.5, 1, 5.5], [11.5, 9, 10.5], GLASS_UV))
    e.append(box([5.5, 1, 4.5], [10.5, 9, 11.5], GLASS_UV))
    e.append(box([6, 9, 6], [10, 11, 10], NECK_UV))
    e.append(box([7, 11, 7], [9, 14, 9], NECK_UV))
    e.append(box([6.6, 13.4, 6.6], [9.4, 14.2, 9.4], NECK_UV))
    # The rag, a tuft out of the neck and a tail down its side
    e.append(box([6.9, 14.0, 6.9], [9.1, 15.8, 9.1], RAG_UV))
    e.append(box([9.4, 10.6, 7.4], [10.0, 14.6, 8.6], RAG_UV, rotation={"origin": [9.4, 14.6, 8], "axis": "z", "angle": -22.5}))
    return e


def flame(frame):
    k = uv(8 * frame, 16, 8 * frame + 8, 24)
    face = {"uv": k, "texture": "#0"}
    return [
        {"from": [5.6, 14.6, 8], "to": [10.4, 20.2, 8], "shade": False, "faces": {"north": face, "south": face}},
        {"from": [8, 14.6, 5.6], "to": [8, 20.2, 10.4], "shade": False, "faces": {"east": face, "west": face}},
    ]


DISPLAY = {
    "firstperson_righthand": {"rotation": [0, 0, -8], "translation": [0, 2.4, 0.5], "scale": [0.7, 0.7, 0.7]},
    "firstperson_lefthand": {"rotation": [0, 0, 8], "translation": [0, 2.4, 0.5], "scale": [0.7, 0.7, 0.7]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 1.2, 0.8], "scale": [0.6, 0.6, 0.6]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 1.2, 0.8], "scale": [0.6, 0.6, 0.6]},
    "gui": {"rotation": [20, 30, 0], "translation": [0, -1.2, 0], "scale": [0.85, 0.85, 0.85]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, -1.5, 0], "scale": [0.8, 0.8, 0.8]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, -1.2, 0], "scale": [0.8, 0.8, 0.8]},
}


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


def main():
    Image.fromarray(sheet(), "RGBA").save(os.path.join(ASSETS, "textures", "item", "molotov.png"))
    models = os.path.join(ASSETS, "models", "item")
    base = {"credit": "tools/gen_molotov.py", "texture_size": [SHEET, SHEET],
            "textures": {"0": "golfgti:item/molotov", "particle": "golfgti:item/molotov"}, "display": DISPLAY}
    for frame, letter in enumerate("ab"):
        write_json(os.path.join(models, "molotov_lit_%s.json" % letter), dict(base, elements=bottle() + flame(frame)))
    # golfgti:lit is 1 for a bottle whose rag is lit, in the hand or thrown
    write_json(os.path.join(models, "molotov.json"),
               dict(base, elements=bottle(),
                    overrides=[{"predicate": {"golfgti:lit": 1}, "model": "golfgti:item/molotov_lit_a"},
                               {"predicate": {"golfgti:lit": 1, "golfgti:flicker": 1}, "model": "golfgti:item/molotov_lit_b"}]))


if __name__ == "__main__":
    main()
