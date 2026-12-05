#!/usr/bin/env python3
"""Builds the revolver: a stainless double-action .357 with a four-inch barrel and walnut grips. There is a model for
each state the eye can tell apart: at rest, the cylinder half way to the next chamber, the hammer back, the cylinder
swung out, and the instant of the shot; with them the sheet they are cut from, and the round.

The gun lies along z with the muzzle at the north end. It is built at twice the size it is shown at, a unit being
about 1.5 cm, so that the sights, the flutes and the hammer spur are more than a pixel.

Needs Pillow and numpy; run from the repository root.
"""
import json
import math
import os

import numpy as np
from PIL import Image

ASSETS = "src/main/resources/assets/golfgti"
SHEET = 128

# Materials on the sheet: x, y, w, h in pixels. The first two are laid out by where things are on the gun, so they
# also carry the z of their left edge, the height of their top row and the pixels to a unit.
STEEL = (0, 0, 64, 36, -9.6, 11.6, 4.0)
WOOD = (64, 0, 16, 30, 2.6, 8.5, 5.0)
DARK = (80, 0, 8, 8)
GROOVE = (92, 0, 4, 4)
RED = (88, 0, 4, 4)
CHAMBERS = (80, 8, 32, 32)
FLAME = (0, 64, 32, 16)
STAR = (32, 64, 24, 24)

# The cylinder: its axis, and how far out its wall is
CYL_Y = 9.35
CYL_R = 1.3
BORE_Y = 10.2


def noise(x, y, seed):
    """A number from 0 to 1 for each pixel, the same on every machine."""
    h = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def clamp(v):
    return int(max(0, min(255, round(v))))


def sheet():
    img = np.zeros((SHEET, SHEET, 4), dtype=np.uint8)

    def put(x, y, rgb, alpha=255):
        img[y, x] = (clamp(rgb[0]), clamp(rgb[1]), clamp(rgb[2]), alpha)

    # Stainless steel, brushed along the gun: bright on top, greyer underneath, with the odd scratch
    sx, sy, sw, sh, z0, top, per = STEEL
    for v in range(sh):
        for u in range(sw):
            lit = 1.0 - v / sh
            b = 128 + 58 * lit ** 1.3 + 16 * noise(u // 5, v, 11) + 6 * noise(u, v, 12) - 10
            if noise(u // 9, v, 13) > 0.93:
                b += 18
            put(sx + u, sy + v, (b * 0.97, b * 0.99, b * 1.03))

    def steel_px(z, y):
        return sx + int((z - z0) * per), sy + int((top - y) * per)

    # The side-plate screws, and the seam of the side plate round them
    for z, y in ((0.6, 8.5), (2.9, 9.6), (3.5, 8.6)):
        px, py = steel_px(z, y)
        put(px, py, (86, 88, 94))
        put(px + 1, py, (206, 208, 214))
        put(px, py + 1, (64, 66, 72))
        put(px + 1, py + 1, (120, 122, 128))
    # The maker's line rolled into the barrel
    for i in range(12):
        if noise(i, 0, 14) > 0.3:
            px, py = steel_px(-7.6 + i * 0.5, 10.0)
            put(px, py, (104, 106, 112))

    # Walnut grips, the grain running down them, chequered where the palm lies and bordered
    wx, wy, ww, wh = WOOD[:4]
    for v in range(wh):
        for u in range(ww):
            wave = u * 1.3 + 2.2 * math.sin(v / 7.0 + u / 11.0) + 1.5 * noise(u // 2, v // 6, 21)
            streak = 0.5 + 0.5 * math.sin(wave)
            t = 0.55 * streak + 0.3 * noise(u, v // 3, 22) + 0.15 * noise(u, v, 23)
            rgb = [70 + 64 * t, 38 + 40 * t, 19 + 24 * t]
            inside = 2 <= u < ww - 2 and 9 <= v < wh - 4
            if inside and ((u + v) % 3 == 0 or (u - v) % 3 == 0):
                rgb = [c * 0.66 for c in rgb]
            if inside and (u in (2, ww - 3) or v in (9, wh - 5)):
                rgb = [c * 0.55 for c in rgb]
            put(wx + u, wy + v, rgb)
    # The medallion at the top of the grip
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
        put(wx + 7 + dx, wy + 4 + dy, (214 - 40 * dy, 216 - 40 * dy, 222 - 40 * dy))

    dx0, dy0, dw, dh = DARK
    for v in range(dh):
        for u in range(dw):
            b = 14 + 10 * noise(u, v, 31)
            put(dx0 + u, dy0 + v, (b, b, b * 1.08))
    # The flutes of the cylinder, in shadow
    for v in range(GROOVE[3]):
        for u in range(GROOVE[2]):
            b = 84 + 10 * noise(u, v, 32)
            put(GROOVE[0] + u, GROOVE[1] + v, (b, b, b * 1.05))
    # The insert in the front sight
    rx, ry, rw, rh = RED
    for v in range(rh):
        for u in range(rw):
            put(rx + u, ry + v, (226 - 30 * v, 44, 30))

    # The cylinder seen from either end: six chambers round the ratchet
    cx, cy, cw, ch = CHAMBERS
    for v in range(ch):
        for u in range(cw):
            ox, oy = u + 0.5 - cw / 2, v + 0.5 - ch / 2
            far = math.hypot(ox, oy)
            b = 150 + 30 * (1 - v / ch) + 10 * noise(u, v, 41)
            rgb = (b * 0.97, b * 0.99, b * 1.03)
            if far < 2.6:
                rgb = (96, 98, 104) if far > 1.4 else (176, 178, 184)
            for k in range(6):
                angle = math.radians(60 * k)
                hx, hy = math.sin(angle) * 10.4, -math.cos(angle) * 10.4
                hole = math.hypot(ox - hx, oy - hy)
                if hole < 3.3:
                    rgb = (12, 12, 15) if hole < 2.6 else (92, 94, 100)
            put(cx + u, cy + v, rgb)

    def fire(heat, x, y):
        """Powder still burning past the muzzle: white where it is hottest, orange and ragged where it ends."""
        heat += 0.3 * noise(x, y, 71) - 0.15
        if heat <= 0.18:
            return
        t = min(1.0, heat)
        img[y, x] = (255, clamp(150 + 105 * t), clamp(40 + 190 * t * t), clamp(120 + 200 * t))

    fx, fy, fw, fh = FLAME
    for v in range(fh):
        for u in range(fw):
            k = u / (fw - 1)
            half = (fh / 2) * (0.3 + 1.7 * k) * (1 - k) ** 0.6 * 1.9
            off = abs(v + 0.5 - fh / 2)
            if half > 0.3:
                fire((1 - off / half) * (1.25 - 0.8 * k), fx + u, fy + v)
    # A revolver flashes sideways as well, out of the gap in front of the cylinder: the star is wide
    gx, gy, gw, gh = STAR
    for v in range(gh):
        for u in range(gw):
            ox, oy = u + 0.5 - gw / 2, v + 0.5 - gh / 2
            far = math.hypot(ox, oy) / (gw / 2)
            rays = 0.6 + 0.4 * math.cos(5 * math.atan2(oy, ox) + 0.9)
            fire(1.3 * (1 - far / rays), gx + u, gy + v)
    return img


def uv(px0, py0, px1, py1):
    return [round(px0 / 8.0, 4), round(py0 / 8.0, 4), round(px1 / 8.0, 4), round(py1 / 8.0, 4)]


SIDES = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}


def box(x0, y0, z0, x1, y1, z1, material, faces="nsewud", move=(0.0, 0.0, 0.0)):
    """A block of the gun. move shifts it without shifting what is painted on it."""
    tx, ty, tw, th = material[:4]
    placed = len(material) > 4

    def along(z):
        return min(tx + tw, max(tx, tx + (z - material[4]) * material[6]))

    def high(y):
        return min(ty + th, max(ty, ty + (material[5] - y) * material[6]))

    out = {}
    for face in faces:
        if not placed:
            out[SIDES[face]] = {"uv": uv(tx, ty, tx + tw, ty + th), "texture": "#0"}
        elif face == "e":
            out[SIDES[face]] = {"uv": uv(along(z1), high(y1), along(z0), high(y0)), "texture": "#0"}
        elif face == "w":
            out[SIDES[face]] = {"uv": uv(along(z0), high(y1), along(z1), high(y0)), "texture": "#0"}
        elif face in "ud":
            # Seen from above or below: the top row of the sheet, or its bottom one, for as long as the block is
            row = ty if face == "u" else ty + th - 4
            out[SIDES[face]] = {"uv": uv(along(z0), row, along(z1), row + 4), "texture": "#0", "rotation": 90}
        else:
            mid = tx + tw / 2
            out[SIDES[face]] = {"uv": uv(mid + (x0 - 8.0) * material[6], high(y1), mid + (x1 - 8.0) * material[6], high(y0)), "texture": "#0"}
    r = lambda v: round(v, 4)
    return {"from": [r(x0 + move[0]), r(y0 + move[1]), r(z0 + move[2])], "to": [r(x1 + move[0]), r(y1 + move[1]), r(z1 + move[2])], "faces": out}


def cylinder(turned, move):
    """Six chambers in a drum: three blocks stepped to a round, its ends showing the chambers, and its flutes."""
    e = []
    cx, cy, cw, ch = CHAMBERS
    for a in (22.5, 45.0, 67.5):
        hx, hy = CYL_R * math.cos(math.radians(a)), CYL_R * math.sin(math.radians(a))
        made = box(8 - hx, CYL_Y - hy, -0.4, 8 + hx, CYL_Y + hy, 2.4, STEEL, move=move)
        # Each end shows the part of the round face that this block is
        for side, flip in (("north", True), ("south", False)):
            u0 = cx + (CYL_R - hx) / (2 * CYL_R) * cw
            u1 = cx + (CYL_R + hx) / (2 * CYL_R) * cw
            v0 = cy + (CYL_R - hy) / (2 * CYL_R) * ch
            v1 = cy + (CYL_R + hy) / (2 * CYL_R) * ch
            made["faces"][side] = {"uv": uv(u1, v0, u0, v1) if flip else uv(u0, v0, u1, v1), "texture": "#0"}
        e.append(made)
    # The flutes lie between the chambers: half a chamber round when the cylinder is caught on its way
    for k in range(6):
        angle = math.radians(60 * k + (0 if turned else 30))
        fx, fy = 8 + math.sin(angle) * (CYL_R - 0.15), CYL_Y + math.cos(angle) * (CYL_R - 0.15)
        e.append(box(fx - 0.17, fy - 0.17, -0.42, fx + 0.17, fy + 0.17, 1.3, GROOVE, move=move))
    # The ejector rod, which lies in the lug under the barrel until the cylinder is out
    e.append(box(7.85, CYL_Y - 0.15, -3.4, 8.15, CYL_Y + 0.15, -0.4, STEEL, move=move))
    e.append(box(7.78, CYL_Y - 0.22, -3.7, 8.22, CYL_Y + 0.22, -3.4, STEEL, move=move))
    return e


def gun(cocked=False, turned=False, opened=False):
    e = []
    # Barrel, the rib along the top of it and the full lug under it
    e.append(box(7.4, 9.6, -9.5, 8.6, 10.8, -1, STEEL))
    e.append(box(7.25, 9.8, -9.5, 8.75, 10.6, -1, STEEL))
    e.append(box(7.75, 10.8, -9.5, 8.25, 10.95, -1, STEEL))
    e.append(box(7.55, 8.6, -9.5, 8.45, 9.6, -1, STEEL))
    e.append(box(7.72, BORE_Y - 0.28, -9.53, 8.28, BORE_Y + 0.28, -9.5, DARK, faces="n"))
    # The front sight on its ramp, with the red insert facing the eye
    e.append(box(7.88, 10.95, -9.3, 8.12, 11.2, -7.6, STEEL))
    e.append(box(7.9, 11.2, -8.9, 8.1, 11.55, -8.2, STEEL))
    e.append(box(7.9, 11.22, -8.2, 8.1, 11.55, -8.17, RED, faces="s"))

    # The frame round the cylinder: in front of it, over it, under it, and the shield behind it
    e.append(box(7.5, 7.75, -1, 8.5, 11.0, -0.4, STEEL))
    e.append(box(7.5, 10.68, -0.4, 8.5, 11.0, 2.4, STEEL))
    e.append(box(7.55, 7.75, -0.4, 8.45, 8.03, 2.4, STEEL))
    e.append(box(7.3, 7.75, 2.4, 8.7, 11.0, 3.4, STEEL))
    e.append(box(7.5, 8.3, 3.4, 8.5, 10.0, 4.0, STEEL))
    # The rear sight: a blade with a notch in it
    e.append(box(7.55, 11.0, 2.5, 7.86, 11.4, 3.3, DARK))
    e.append(box(8.14, 11.0, 2.5, 8.45, 11.4, 3.3, DARK))
    e.append(box(7.86, 11.0, 2.5, 8.14, 11.12, 3.3, DARK))
    # The thumb latch on the left
    e.append(box(7.18, 9.3, 2.5, 7.3, 9.9, 3.2, DARK))

    # The cylinder, in the frame or swung out of it to the left on its crane
    out = (-2.0, -0.75, 0.0) if opened else (0.0, 0.0, 0.0)
    e += cylinder(turned, out)
    if opened:
        e.append(box(6.1, 8.2, -0.95, 7.5, 8.5, -0.45, STEEL))

    # The hammer, down or back, and its spur
    if cocked:
        e.append(box(7.8, 9.9, 3.75, 8.2, 10.75, 4.3, STEEL))
        e.append(box(7.75, 10.1, 4.3, 8.25, 10.4, 4.85, DARK))
    else:
        e.append(box(7.8, 10.1, 3.4, 8.2, 11.25, 3.9, STEEL))
        e.append(box(7.75, 10.9, 3.9, 8.25, 11.2, 4.4, DARK))

    # Trigger guard, and the trigger, which stands further back once the hammer is cocked
    e.append(box(7.75, 6.0, 0.2, 8.25, 7.75, 0.5, STEEL))
    e.append(box(7.75, 6.0, 0.5, 8.25, 6.25, 3.0, STEEL))
    back = 0.45 if cocked else 0.0
    e.append(box(7.88, 6.6, 1.85 + back, 8.12, 7.75, 2.1 + back, STEEL))

    # The grips, falling away back and down to the butt
    e.append(box(7.3, 6.6, 2.8, 8.7, 8.3, 4.6, WOOD))
    e.append(box(7.25, 5.0, 3.2, 8.75, 6.6, 5.0, WOOD))
    e.append(box(7.25, 3.4, 3.6, 8.75, 5.0, 5.4, WOOD))
    e.append(box(7.3, 2.9, 3.7, 8.7, 3.4, 5.6, WOOD))
    return e


def flash():
    """What stands at the muzzle for the instant of the shot, and out of the gap in front of the cylinder."""
    def plane(x0, y0, z0, x1, y1, z1, material, faces, turn=False):
        made = box(x0, y0, z0, x1, y1, z1, material, faces=faces)
        made["shade"] = False
        tx, ty, tw, th = material
        for side, face in made["faces"].items():
            # The tongues are painted muzzle end first
            face["uv"] = uv(tx + tw, ty, tx, ty + th) if side in ("west", "down") and turn else uv(tx, ty, tx + tw, ty + th)
            if side in ("up", "down") and turn:
                face["rotation"] = 90 if side == "up" else 270
        return made
    return [plane(8, BORE_Y - 2.4, -15.8, 8, BORE_Y + 2.4, -9.5, FLAME, "ew", True),
            plane(5.6, BORE_Y, -15.8, 10.4, BORE_Y, -9.5, FLAME, "ud", True),
            plane(4.6, BORE_Y - 3.4, -11.6, 11.4, BORE_Y + 3.4, -11.6, STAR, "ns"),
            plane(6.3, BORE_Y - 1.7, -0.7, 9.7, BORE_Y + 1.7, -0.7, STAR, "ns")]


DISPLAY = {
    "firstperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3.5, 1.5], "scale": [0.5, 0.5, 0.5]},
    "firstperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 3.5, 1.5], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3.2, 0.6], "scale": [0.42, 0.42, 0.42]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 3.2, 0.6], "scale": [0.42, 0.42, 0.42]},
    "gui": {"rotation": [0, 90, 0], "translation": [-2.0, 0.8, 0], "scale": [0.98, 0.98, 0.98]},
    "ground": {"rotation": [0, 0, 90], "translation": [0, 1, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 90, 0], "translation": [-2.0, 0.8, 0], "scale": [0.9, 0.9, 0.9]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 6, 0], "scale": [0.5, 0.5, 0.5]},
}


def write_json(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


def round_icon():
    """A .357 round standing on its head: a brass case and a copper-jacketed bullet with a flat nose."""
    img = np.zeros((16, 16, 4), dtype=np.uint8)
    brass = ((236, 204, 112), (204, 166, 74), (150, 116, 44))
    copper = ((224, 140, 96), (184, 100, 62), (128, 66, 40))
    for y in range(2, 15):
        wide = 6 if y in (13, 14) else 4
        if y == 2:
            wide = 2
        x0 = 8 - wide // 2
        for x in range(x0, x0 + wide):
            k = (x - x0) / max(1, wide - 1)
            shade = 0 if k < 0.3 else 1 if k < 0.75 else 2
            rgb = (copper if y < 6 else brass)[shade]
            if y in (6, 12):
                rgb = tuple(int(c * 0.8) for c in rgb)
            img[y, x] = (*rgb, 255)
    return img


def main():
    os.makedirs(os.path.join(ASSETS, "textures", "item"), exist_ok=True)
    Image.fromarray(sheet(), "RGBA").save(os.path.join(ASSETS, "textures", "item", "revolver.png"))
    Image.fromarray(round_icon(), "RGBA").save(os.path.join(ASSETS, "textures", "item", "magnum_round.png"))
    models = os.path.join(ASSETS, "models", "item")
    base = {"credit": "tools/gen_revolver.py", "texture_size": [SHEET, SHEET],
            "textures": {"0": "golfgti:item/revolver", "particle": "golfgti:item/revolver"}, "display": DISPLAY}
    # The last of these that fits is the one that is shown
    overrides = [{"predicate": {"golfgti:turn": 1}, "model": "golfgti:item/revolver_turn"},
                 {"predicate": {"golfgti:cocked": 1}, "model": "golfgti:item/revolver_cocked"},
                 {"predicate": {"golfgti:open": 1}, "model": "golfgti:item/revolver_open"},
                 {"predicate": {"golfgti:flash": 1}, "model": "golfgti:item/revolver_flash"}]
    write_json(os.path.join(models, "revolver.json"), dict(base, elements=gun(), overrides=overrides))
    write_json(os.path.join(models, "revolver_turn.json"), dict(base, elements=gun(turned=True)))
    write_json(os.path.join(models, "revolver_cocked.json"), dict(base, elements=gun(cocked=True)))
    write_json(os.path.join(models, "revolver_open.json"), dict(base, elements=gun(opened=True)))
    write_json(os.path.join(models, "revolver_flash.json"), dict(base, elements=gun() + flash()))
    write_json(os.path.join(models, "magnum_round.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "golfgti:item/magnum_round"}})


if __name__ == "__main__":
    main()
