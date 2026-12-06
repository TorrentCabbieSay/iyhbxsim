#!/usr/bin/env python3
"""Builds the Molotov cocktail's icons: a glass bottle of amber fuel with a rag in its neck, unlit and lit with the flame
in two frames (so that it flickers), and the models that choose between them by golfgti:lit and golfgti:flicker.

Needs Pillow; run from the repository root.
"""
import json
import os

from PIL import Image

ASSETS = "src/main/resources/assets/golfgti"

GLASS = (92, 150, 120, 235)
GLASS_HI = (170, 214, 190, 235)
EDGE = (40, 70, 58, 255)
FUEL = (196, 120, 30, 235)
FUEL_DK = (150, 84, 22, 235)
RAG = (222, 214, 190, 255)
RAG_DK = (170, 160, 134, 255)
FLAME_OUT = (232, 90, 20, 255)
FLAME_MID = (255, 170, 40, 255)
FLAME_IN = (255, 236, 150, 255)


def bottle():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    # Neck, shoulders and body
    rows = {5: (7, 8), 6: (7, 8), 7: (7, 8), 8: (6, 9), 9: (5, 10), 10: (4, 11), 11: (4, 11), 12: (4, 11), 13: (4, 11), 14: (4, 11), 15: (5, 10)}
    for y, (a, b) in rows.items():
        for x in range(a, b + 1):
            px[x, y] = EDGE if x in (a, b) or y == 15 else GLASS
    for y in range(10, 15):
        for x in range(5, 11):
            px[x, y] = FUEL if y > 10 else FUEL_DK
    px[5, 11] = GLASS_HI
    px[5, 12] = GLASS_HI
    # The rag stuffed into the neck, a tail hanging out
    for y in range(3, 6):
        px[7, y] = RAG
        px[8, y] = RAG_DK
    px[9, 4] = RAG_DK
    px[9, 5] = RAG
    return img


def flame(img, frame):
    px = img.load()
    shapes = [
        [(7, 2, FLAME_MID), (8, 2, FLAME_OUT), (7, 1, FLAME_IN), (8, 1, FLAME_MID), (7, 0, FLAME_OUT)],
        [(7, 2, FLAME_OUT), (8, 2, FLAME_MID), (8, 1, FLAME_IN), (7, 1, FLAME_MID), (8, 0, FLAME_OUT), (6, 2, FLAME_OUT)],
    ]
    for x, y, c in shapes[frame]:
        px[x, y] = c
    return img


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


def main():
    tex = os.path.join(ASSETS, "textures", "item")
    models = os.path.join(ASSETS, "models", "item")
    bottle().save(os.path.join(tex, "molotov.png"))
    for frame, letter in enumerate("ab"):
        flame(bottle(), frame).save(os.path.join(tex, "molotov_lit_%s.png" % letter))
        write_json(os.path.join(models, "molotov_lit_%s.json" % letter),
                   {"credit": "tools/gen_molotov.py", "parent": "minecraft:item/generated", "textures": {"layer0": "golfgti:item/molotov_lit_" + letter}})
    # golfgti:lit is 1 for a bottle whose rag is lit, in the hand or thrown
    write_json(os.path.join(models, "molotov.json"),
               {"credit": "tools/gen_molotov.py", "parent": "minecraft:item/generated", "textures": {"layer0": "golfgti:item/molotov"},
                "overrides": [{"predicate": {"golfgti:lit": 1}, "model": "golfgti:item/molotov_lit_a"},
                              {"predicate": {"golfgti:lit": 1, "golfgti:flicker": 1}, "model": "golfgti:item/molotov_lit_b"}]})


if __name__ == "__main__":
    main()
