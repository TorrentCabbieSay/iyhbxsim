"""The things of 1.73.0: the restraints, blindfold, gag, clamps and wax candle, the camera and its tape, the St Andrew's cross
and the stocks.

Writes, for each item, its 32x32 icon and model; for the two blocks, textures, models (boxes turned only by 45 degrees, which is
all the game allows besides 22.5), blockstates, block item models and loot tables; and the recipes of everything that is crafted.
The tape is only ever made by filming, so it has no recipe. The names are in the language files, written by hand at their end.

Needs Pillow and numpy:  python3 tools/gen_kink.py
"""
import numpy as np

import gen_village_blocks as gv
from item_icons import BLACKP, DARKSTEEL, RED, STEEL, S
from pixelart import Sprite, ellipse_mask, line_mask, lin, poly_mask, ramp, rect_mask

LEATHER = ramp((52, 34, 40), 5)
CLOTH = ramp((34, 30, 44), 5)
WAX = ramp((176, 28, 52), 5)
CREAM = ramp((236, 222, 196), 5)
FLAME = ramp((252, 168, 40), 5)


def ring(sp, box, thick, rmp, t):
    x0, y0, x1, y1 = box
    outer = ellipse_mask(S, S, box)
    inner = ellipse_mask(S, S, (x0 + thick, y0 + thick, x1 - thick, y1 - thick))
    sp.fill(outer & ~inner, rmp, t)
    return outer & ~inner


def restraints():
    """Two steel cuffs with a short chain between them, each with a leather lining."""
    sp = Sprite()
    for box in ((3, 4, 15, 16), (16, 15, 28, 27)):
        ring(sp, box, 3, STEEL, np.clip(0.85 - lin(sp, box[0], box[1], box[2], box[3]) * 0.45, 0.05, 1))
        ring(sp, (box[0] + 3, box[1] + 3, box[2] - 3, box[3] - 3), 1, LEATHER, 0.5)
    sp.fill(line_mask(S, S, [(13, 14), (17, 18)], 2), DARKSTEEL, 0.6)
    for x, y in ((14, 15), (15, 16), (16, 17)):
        sp.px(x, y, STEEL[4])
    sp.outline()
    return sp


def blindfold():
    """A band of dark cloth, the middle of it wide for the eyes, the ends going off to a knot."""
    sp = Sprite()
    band = poly_mask(S, S, [(2, 12), (10, 10), (22, 10), (30, 12), (30, 19), (22, 21), (10, 21), (2, 19)])
    sp.fill(band, CLOTH, np.clip(0.8 - (sp.Y - 10) * 0.045, 0.2, 1), dither=0.3)
    sp.paint(line_mask(S, S, [(6, 14), (26, 14)], 1) & band, CLOTH[3])
    sp.paint(line_mask(S, S, [(6, 18), (26, 18)], 1) & band, CLOTH[0])
    sp.fill(ellipse_mask(S, S, (13, 12, 19, 19)), CLOTH, 0.28)
    sp.outline()
    return sp


def gag():
    """A red ball on a leather strap that buckles behind."""
    sp = Sprite()
    strap = line_mask(S, S, [(3, 14), (9, 16), (16, 16), (23, 16), (29, 14)], 3)
    sp.fill(strap, LEATHER, np.clip(0.8 - (sp.Y - 14) * 0.08, 0.1, 1))
    ball = ellipse_mask(S, S, (9, 8, 23, 22))
    r = np.hypot((sp.X - 14.5) / 7.0, (sp.Y - 13.5) / 7.0)
    sp.fill(ball, RED, np.clip(0.85 - r * 0.55 + (sp.X < 14) * 0.08, 0.05, 1))
    sp.px(13, 11, RED[4])
    sp.px(14, 11, RED[4])
    sp.rect(26, 13, 28, 17, STEEL[2])
    sp.outline()
    return sp


def clamps():
    """Two small steel clips, their jaws tipped red, on a fine chain."""
    sp = Sprite()
    for ox in (0, 13):
        jaw = poly_mask(S, S, [(4 + ox, 6), (11 + ox, 6), (12 + ox, 18), (9 + ox, 21), (6 + ox, 21), (3 + ox, 18)])
        sp.fill(jaw, STEEL, np.clip(0.9 - lin(sp, 3 + ox, 6, 12 + ox, 21) * 0.55, 0.05, 1))
        sp.rect(6 + ox, 18, 9 + ox, 21, RED[2])
        sp.vline(7 + ox, 7, 16, DARKSTEEL[1])
        sp.vline(8 + ox, 7, 16, DARKSTEEL[1])
    sp.paint(line_mask(S, S, [(10, 6), (14, 3), (20, 3), (24, 6)], 1), STEEL[3])
    sp.outline()
    return sp


def wax_candle():
    """A tall red candle, a flame at the wick, and wax run down one side into a pool."""
    sp = Sprite()
    body = rect_mask(S, S, (11, 10, 20, 28), 1)
    sp.fill(body, WAX, np.clip(0.85 - (sp.X - 11) * 0.06, 0.1, 1))
    sp.fill(poly_mask(S, S, [(10, 9), (21, 9), (20, 12), (17, 14), (16, 12), (14, 15), (11, 12)]), CREAM, 0.7)
    sp.fill(rect_mask(S, S, (9, 27, 22, 30), 1), WAX, 0.5)
    flame = ellipse_mask(S, S, (14, 2, 18, 9))
    sp.fill(flame, FLAME, np.clip(0.95 - (sp.Y - 2) * 0.1, 0.2, 1))
    sp.px(16, 9, BLACKP[1])
    sp.outline()
    return sp


def camera():
    """A black camera with a silver lens, a flash on top and a red lamp that says it is recording."""
    sp = Sprite()
    body = rect_mask(S, S, (3, 9, 28, 25), 2)
    sp.fill(body, BLACKP, np.clip(0.75 - (sp.Y - 9) * 0.03, 0.1, 1))
    sp.fill(rect_mask(S, S, (8, 6, 16, 9), 1), DARKSTEEL, 0.55)
    lens = ellipse_mask(S, S, (10, 11, 22, 23))
    sp.fill(lens, STEEL, np.clip(0.9 - np.hypot((sp.X - 16) / 6.0, (sp.Y - 17) / 6.0) * 0.6, 0.05, 1))
    sp.fill(ellipse_mask(S, S, (13, 14, 19, 20)), BLACKP, 0.3)
    sp.px(14, 15, STEEL[4])
    sp.rect(24, 11, 26, 13, RED[3])
    sp.px(25, 12, RED[4])
    sp.outline()
    return sp


def tape():
    """A cassette: a dark shell, a pale label, two reels."""
    sp = Sprite()
    shell = rect_mask(S, S, (3, 7, 28, 25), 2)
    sp.fill(shell, BLACKP, np.clip(0.7 - (sp.Y - 7) * 0.02, 0.1, 1))
    sp.fill(rect_mask(S, S, (6, 9, 25, 16), 1), CREAM, 0.7)
    sp.hline(8, 23, 12, RED[2])
    sp.hline(8, 20, 14, DARKSTEEL[2])
    for cx in (10, 21):
        sp.fill(ellipse_mask(S, S, (cx - 3, 17, cx + 3, 23)), DARKSTEEL, 0.4)
        sp.fill(ellipse_mask(S, S, (cx - 1, 19, cx + 1, 21)), CREAM, 0.8)
    sp.rect(12, 23, 19, 24, STEEL[2])
    sp.outline()
    return sp


def iron_texture(name):
    img = gv.canvas((120, 124, 134), 10, 31)
    gv.rect(img, 0, 7, 15, 8, (84, 88, 100), 6, 32)
    gv.save(img, "block", name + ".png")


def cross():
    """Two beams crossed in an X on a base, a steel cuff at each end of them."""
    gv.save(gv.canvas((88, 46, 38), 14, 33), "block", "st_andrews_cross.png")
    iron_texture("kink_steel")
    both = {s: "wood" for s in ("north", "south", "east", "west", "up", "down")}
    tex = {"wood": "st_andrews_cross", "steel": "kink_steel"}
    steel = {s: "steel" for s in ("north", "south", "east", "west", "up", "down")}
    elements = [gv.element((2, 0, 3, 14, 2, 9), both)]
    for angle in (45, -45):
        beam = gv.element((-5, 11.5, 5.5, 21, 14.5, 7.5), both)
        beam["rotation"] = {"origin": [8, 13, 6.5], "axis": "z", "angle": angle}
        elements.append(beam)
    for x, y in ((-1.5, 3.5), (13.5, 3.5), (-1.5, 21), (13.5, 21)):
        elements.append(gv.element((x, y, 4.5, x + 4, y + 3, 8.5), steel))
    gv.model("st_andrews_cross", tex, elements)
    gv.facing_state("st_andrews_cross")
    gv.block_item("st_andrews_cross")
    gv.loot("st_andrews_cross")
    gv.recipe("st_andrews_cross", ["P P", " N ", "P P"], {"P": "dark_oak_planks", "N": "iron_nugget"})


def stocks():
    """Two posts, and between them two boards, the gap between the boards left for the neck and the wrists."""
    gv.save(gv.canvas((98, 62, 40), 14, 41), "block", "stocks.png")
    iron_texture("kink_steel")
    both = {s: "wood" for s in ("north", "south", "east", "west", "up", "down")}
    steel = {s: "steel" for s in ("north", "south", "east", "west", "up", "down")}
    tex = {"wood": "stocks", "steel": "kink_steel"}
    elements = [gv.element((0, 0, 5, 3, 22, 9), both), gv.element((13, 0, 5, 16, 22, 9), both),
                gv.element((3, 10, 6, 13, 13, 8), both), gv.element((3, 15, 6, 13, 18, 8), both)]
    for x in (3.5, 7, 10.5):
        elements.append(gv.element((x, 13, 6, x + 2, 15, 8), steel))
    gv.model("stocks", tex, elements)
    gv.facing_state("stocks")
    gv.block_item("stocks")
    gv.loot("stocks")
    gv.recipe("stocks", ["PPP", "N N"], {"P": "dark_oak_planks", "N": "iron_nugget"})


def main():
    for name, build in (("restraints", restraints), ("blindfold", blindfold), ("gag", gag), ("clamps", clamps), ("wax_candle", wax_candle), ("camera", camera),
                        ("tape", tape)):
        gv.icon_item(name, build())
    cross()
    stocks()
    gv.recipe("restraints", ["NLN", "N N"], {"N": "iron_nugget", "L": "leather"})
    gv.recipe("blindfold", ["WWW"], {"W": "black_wool"}, 2)
    gv.recipe("gag", ["LRL"], {"L": "leather", "R": "red_wool"})
    gv.recipe("clamps", ["N N", " I "], {"N": "iron_nugget", "I": "iron_ingot"}, 2)
    gv.recipe("wax_candle", ["D", "C"], {"D": "red_dye", "C": "candle"})
    gv.recipe("camera", ["III", "IGR", "III"], {"I": "iron_ingot", "G": "glass", "R": "redstone"})
    print("kink items and furniture written")


if __name__ == "__main__":
    main()
