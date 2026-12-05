#!/usr/bin/env python3
"""Draws the blood that people and weapons carry: two overlays in the layout of a player's skin (the hands; then the
arms, the body and the face) and one for each hand weapon, laid over its icon while there is blood on it.

Needs Pillow and numpy; run from the repository root, after gen_items.py (it reads the weapon icons).
"""
import os

import numpy as np
from PIL import Image

ASSETS = "src/main/resources/assets/golfgti"
WEAPONS = ("machete", "fire_axe", "sledgehammer")

FRESH = (150, 12, 16)
DARK = (88, 6, 10)


def noise(x, y, seed):
    """A number from 0 to 1 for each pixel, the same on every machine."""
    h = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def put(img, x, y, strength, seed):
    """One pixel of blood: darker where there is more of it."""
    if strength <= 0:
        return
    n = noise(x, y, seed + 99)
    t = min(1.0, strength) * (0.75 + 0.25 * n)
    colour = tuple(int(FRESH[i] + (DARK[i] - FRESH[i]) * min(1.0, strength * 0.8 + n * 0.3)) for i in range(3))
    img[y, x] = (*colour, int(70 + 170 * t))


def smear(img, box, seed, density, fade=None):
    """Spatter over a face of the skin. fade(x, y, w, h) scales how much there is at each place, 0 to 1."""
    x0, y0, w, h = box
    for y in range(h):
        for x in range(w):
            share = density * (fade(x, y, w, h) if fade else 1.0)
            n = noise(x0 + x, y0 + y, seed)
            if n < share:
                put(img, x0 + x, y0 + y, 0.35 + 0.65 * (1 - n / max(share, 1e-6)), seed)


# The faces of a limb four wide: outer, front, inner, back, at this corner of its block of the skin
def limb_faces(u, v):
    return [(u, v + 4, 4, 12), (u + 4, v + 4, 4, 12), (u + 8, v + 4, 4, 12), (u + 12, v + 4, 4, 12)]


RIGHT_ARM, RIGHT_SLEEVE = (40, 16), (40, 32)
LEFT_ARM, LEFT_SLEEVE = (32, 48), (48, 48)
RIGHT_LEG, RIGHT_TROUSER = (0, 16), (0, 32)
LEFT_LEG, LEFT_TROUSER = (16, 48), (0, 48)


def hands():
    """The hands and wrists: all but covered at the fingers, thinning out towards the elbow."""
    img = np.zeros((64, 64, 4), dtype=np.uint8)
    for seed, (u, v) in enumerate((RIGHT_ARM, LEFT_ARM, RIGHT_SLEEVE, LEFT_SLEEVE)):
        for face in limb_faces(u, v):
            smear(img, face, 11 + seed % 2, 1.0, lambda x, y, w, h: max(0.0, (y - 5) / 6.0) ** 1.4)
        # the underside of the fist
        smear(img, (u + 8, v, 4, 4), 13 + seed % 2, 0.9)
    return img


def body():
    """What comes with more of it: up the arms, down the front of the body and the legs, across the face."""
    img = np.zeros((64, 64, 4), dtype=np.uint8)
    for seed, (u, v) in enumerate((RIGHT_ARM, LEFT_ARM, RIGHT_SLEEVE, LEFT_SLEEVE)):
        for i, face in enumerate(limb_faces(u, v)):
            smear(img, face, 21 + seed % 2 + i, 0.5, lambda x, y, w, h: 0.35 + 0.65 * y / h)
        smear(img, (u + 4, v, 4, 4), 25 + seed % 2, 0.25)
    for u, v in ((16, 16), (16, 32)):
        # front of the body, most of it across the chest; a little on the sides and nothing on the back
        smear(img, (u + 4, v + 4, 8, 12), 31, 0.62, lambda x, y, w, h: 1.0 - 0.55 * y / h)
        smear(img, (u, v + 4, 4, 12), 32, 0.2)
        smear(img, (u + 12, v + 4, 4, 12), 33, 0.2)
    for u, v in ((0, 0), (32, 0)):
        # the face: spatter, with a run of it down one cheek
        smear(img, (u + 8, v + 8, 8, 8), 41, 0.42, lambda x, y, w, h: 1.0 if x in (1, 2) and y > 2 else 0.6)
        smear(img, (u, v + 8, 8, 8), 42, 0.12)
        smear(img, (u + 16, v + 8, 8, 8), 43, 0.12)
    for seed, (u, v) in enumerate((RIGHT_LEG, LEFT_LEG, RIGHT_TROUSER, LEFT_TROUSER)):
        smear(img, (u + 4, v + 4, 4, 12), 51 + seed % 2, 0.3, lambda x, y, w, h: 1.0 - 0.6 * y / h)
    return img


def on_weapon(name):
    """Blood on the working end of a weapon: the half of its icon that is away from the grip."""
    icon = np.array(Image.open("%s/textures/item/%s.png" % (ASSETS, name)).convert("RGBA"))
    size = icon.shape[0]
    img = np.zeros_like(icon)
    seed = 61 + WEAPONS.index(name)
    for y in range(size):
        for x in range(size):
            if icon[y, x, 3] < 200:
                continue
            # Along the weapon from the grip (0, bottom left) to its end (1, top right)
            along = (x + (size - 1 - y)) / (2.0 * (size - 1))
            share = (along - 0.5) * 2.4
            n = noise(x, y, seed)
            if share > 0 and n < share:
                put(img, x, y, 0.4 + 0.6 * (1 - n / share), seed)
    return img


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(img, "RGBA").save(path)


if __name__ == "__main__":
    save(hands(), "%s/textures/entity/blood_hands.png" % ASSETS)
    save(body(), "%s/textures/entity/blood_body.png" % ASSETS)
    for weapon in WEAPONS:
        save(on_weapon(weapon), "%s/textures/item/%s_blood.png" % (ASSETS, weapon))
    print("gore textures written")
