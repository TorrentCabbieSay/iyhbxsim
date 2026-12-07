#!/usr/bin/env python3
"""The items and blocks of 1.69 to 1.75 redrawn as models, in the look of the car: seat-belt webbing and chrome latch plates for
the restraints, a gear knob on a belt strap for the gag, jump-lead clamps, a hub cap for the candle, a dashcam, a car cassette, a
tow strap for the leash, a warning triangle for the placard, and furniture of exhaust pipe, tyre, bumper and car seat.

Each item gets one 64x64 sheet of material patches and a model of boxes (see looks_core.py); the worn parts and the animation
frames are drawn in the same colours. Needs Pillow and numpy; run from the repository root:  python3 tools/gen_looks.py
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import looks_core as lc
from looks_core import (Model, Sheet, chrome, dark_steel, display, flat, lit, noise, paint, paper, plastic, put, rubber, save_model, steel, tread, vinyl, web,
                        wax, cable, lerp)

RED = (176, 32, 40)
AMBER = (232, 150, 40)
WEB = (44, 46, 54)
WEB_STRIPE = (178, 34, 38)


# ---------------------------------------------------------------- small patches

def paint_slot(a, face=(176, 182, 192)):
    """A latch plate seen face on: chrome with the slot the tongue goes in and a red release button."""
    chrome(a, 21)
    h, w = a.shape[:2]
    for y in range(h // 2 - 1, h // 2 + 1):
        for x in range(2, w - 2):
            put(a, x, y, (24, 24, 28))
    for y in range(h - 3, h - 1):
        for x in range(w // 2 - 2, w // 2 + 2):
            put(a, x, y, RED, 10 if y == h - 3 else -10)


def knob_top(a):
    """The top of a gear knob: black leather and the shift pattern in white."""
    vinyl(a, (150, 26, 38), 31)
    h, w = a.shape[:2]
    for x in (3, w - 4):
        for y in range(3, h - 3):
            put(a, x, y, (226, 226, 220))
    for x in range(3, w - 3):
        put(a, x, h // 2, (226, 226, 220))


def paint_teeth(a):
    """The serrated steel jaw of a crocodile clamp, end on."""
    steel(a, (160, 166, 176), 41)
    h, w = a.shape[:2]
    for x in range(0, w, 2):
        for y in range(h):
            put(a, x, y, (92, 98, 108))


def belt_teeth(a):
    """A timing belt: black rubber with the cogs of its teeth across it."""
    rubber(a, 51, (32, 32, 36))
    h, w = a.shape[:2]
    for x in range(w):
        if x % 3 == 0:
            for y in range(h):
                put(a, x, y, (14, 14, 16))
        elif x % 3 == 1:
            for y in range(h):
                put(a, x, y, (54, 54, 60), -4 * (y / max(1, h)))


def screw(a):
    """A hose-clamp worm screw: steel with a slotted head and the thread running round it."""
    steel(a, (170, 176, 186), 52, vertical=True)
    h, w = a.shape[:2]
    for y in range(h):
        if y % 2 == 0:
            for x in range(w):
                put(a, x, y, (96, 102, 112))


def rope_fibre(a, seed=61, base=(188, 156, 104), tracer=(184, 36, 40)):
    """Three-strand rope: twisted strands slanting across it, a red tracer yarn in one."""
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            ph = (x + y * 2) % 6
            d = (10 if ph < 2 else (-18 if ph == 5 else 0)) + (noise(x, y, seed) - 0.5) * 12
            put(a, x, y, base, d)
            if (x + y * 2) % 18 in (0, 1, 2):
                put(a, x, y, tracer, d * 0.6)


def hubcap(a):
    """A hub cap from above: a chrome disc, five spokes cut out dark, a red centre badge."""
    chrome(a, 71)
    h, w = a.shape[:2]
    cx, cy = (w - 1) / 2, (h - 1) / 2
    for y in range(h):
        for x in range(w):
            r = math.hypot(x - cx, y - cy)
            ang = math.atan2(y - cy, x - cx)
            if 0.34 * w < r < 0.46 * w and int((ang + math.pi) / (2 * math.pi) * 10) % 2 == 0:
                put(a, x, y, (34, 36, 42))
            if r < 0.12 * w:
                put(a, x, y, RED, 12 if y < cy else -12)
            if r > 0.46 * w:
                put(a, x, y, (92, 98, 110))


# ---------------------------------------------------------------- patches for the camera, tape, ledger, placard and note

def scrawl(a, x0, x1, y, ink, seed, amp=2):
    """A line of handwriting: short strokes of different heights, with gaps for the spaces between words."""
    x = x0
    while x < x1:
        n = noise(x, y, seed)
        if n < 0.12:
            x += 2
            continue
        top = y - int(n * amp) - 1
        for yy in range(top, y + 1):
            put(a, x, yy, ink)
        if n > 0.55:
            put(a, x + 1, top, ink)
            put(a, x + 1, y, ink)
        x += 2


def cassette_front(a):
    """The label side of a compact cassette: smoked shell, a pale label written on by hand, the window with its two reels, the screws."""
    h, w = a.shape[:2]
    plastic(a, (46, 44, 50), 81)
    for y in range(2, 9):
        for x in range(3, w - 3):
            put(a, x, y, (236, 226, 198), (noise(x, y, 82) - 0.5) * 8)
    for x in range(3, w - 3):
        put(a, x, 2, (190, 36, 42))
        put(a, x, 3, (190, 36, 42))
    scrawl(a, 5, w - 12, 5, (30, 44, 120), 83)
    scrawl(a, 5, w - 8, 7, (30, 44, 120), 84)
    put(a, w - 8, 5, (30, 44, 120))
    put(a, w - 7, 5, (30, 44, 120))
    for y in range(10, 15):
        for x in range(w // 2 - 7, w // 2 + 7):
            put(a, x, y, (20, 20, 24))
    for cx in (w // 2 - 4, w // 2 + 3):
        for y in range(10, 15):
            for x in range(cx - 2, cx + 3):
                r = math.hypot(x - cx, y - 12)
                if r < 2.6:
                    put(a, x, y, (226, 224, 214) if r > 1.0 else (30, 30, 34))
    for x in range(w // 2 - 2, w // 2 + 2):
        put(a, x, 12, (96, 62, 40))
    for y in range(h - 3, h):
        for x in range(w // 2 - 8, w // 2 + 8):
            put(a, x, y, (30, 30, 34))
    for sx, sy in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
        put(a, sx, sy, (170, 172, 178))


def cassette_back(a):
    h, w = a.shape[:2]
    plastic(a, (40, 38, 44), 85)
    for y in range(2, 9):
        for x in range(3, w - 3):
            put(a, x, y, (36, 34, 40))
    for y in range(h - 3, h):
        for x in range(w // 2 - 8, w // 2 + 8):
            put(a, x, y, (24, 24, 28))
    for sx, sy in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
        put(a, sx, sy, (150, 152, 158))


def lens(a):
    """A dashcam lens: a ring of chrome round a deep blue-black glass with two reflections."""
    h, w = a.shape[:2]
    cx, cy = (w - 1) / 2, (h - 1) / 2
    for y in range(h):
        for x in range(w):
            r = math.hypot(x - cx, y - cy) / (w / 2)
            if r > 0.86:
                put(a, x, y, (170, 176, 190), -30 * (r - 0.86) * 8 + (14 if x < cx else -10))
            elif r > 0.7:
                put(a, x, y, (24, 26, 34))
            else:
                put(a, x, y, (12, 20, 50), 40 * (1 - r))
    put(a, int(cx - 2), int(cy - 2), (170, 200, 255))
    put(a, int(cx - 1), int(cy - 2), (120, 160, 230))
    put(a, int(cx + 2), int(cy + 2), (60, 100, 190))


def screen(a):
    h, w = a.shape[:2]
    plastic(a, (20, 22, 26), 86, False)
    for y in range(2, h - 2):
        for x in range(2, w - 2):
            put(a, x, y, (24, 52, 44), (noise(x, y, 87) - 0.5) * 6)
    for y in (4, 7, 10):
        for x in range(4, w - 6):
            if noise(x, y, 88) > 0.3:
                put(a, x, y, (120, 230, 170))


def led(a, on):
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            put(a, x, y, (255, 70, 60) if on else (90, 20, 24), (noise(x, y, 89) - 0.5) * 6)
    if on:
        put(a, 0, 0, (255, 220, 200))


def suction(a):
    """A suction cup from above: black rubber in rings round the stem, the rim a shade lighter."""
    h, w = a.shape[:2]
    cx, cy = (w - 1) / 2, (h - 1) / 2
    for y in range(h):
        for x in range(w):
            r = math.hypot(x - cx, y - cy) / (w / 2)
            n = (noise(x, y, 90) - 0.5) * 6
            put(a, x, y, (30, 30, 34), n + (12 if 0.8 < r < 0.94 else 0) - (10 if 0.45 < r < 0.55 else 0) + (24 if r < 0.2 else 0))


def hardback(a):
    """The cover of a service log: racing-green leather with a gold spanner and the lettering band."""
    h, w = a.shape[:2]
    vinyl(a, (30, 70, 52), 91)
    gold = (212, 176, 80)
    for x in range(3, w - 3):
        put(a, x, 3, gold)
        put(a, x, h - 4, gold)
    for y in range(3, h - 3):
        put(a, 3, y, gold)
        put(a, w - 4, y, gold)
    for y in range(6, 10):
        for x in range(6, w - 6):
            put(a, x, y, (222, 210, 170))
    for x in range(8, w - 8, 2):
        put(a, x, 8, (60, 60, 56))
    cx = w // 2
    for k in range(-5, 6):
        put(a, cx + k // 1, 16 + k // 2 + 3, gold)
        put(a, cx - k, 16 + k // 2 + 3, gold)
    for yy in range(14, 24):
        put(a, cx, yy, gold)
        put(a, cx + 1, yy, gold)
    for xx in range(cx - 3, cx + 5):
        put(a, xx, 14, gold)
    put(a, cx - 3, 15, gold)
    put(a, cx + 4, 15, gold)
    put(a, cx - 2, 23, gold)
    put(a, cx + 3, 23, gold)


def pages_edge(a):
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            put(a, x, y, (236, 230, 208), (-10 if y % 2 else 4) + (noise(x, y, 92) - 0.5) * 6)


def ledger_page(a, left):
    """A page of the log: ruled columns for the names, what they pay and the day, a tick in the last."""
    h, w = a.shape[:2]
    paper(a, (234, 226, 198), 93)
    ink = (40, 44, 110)
    for y in range(3, h - 2, 3):
        for x in range(2, w - 2):
            put(a, x, y, (170, 190, 200))
    for x in (w * 5 // 10, w * 8 // 10):
        for y in range(2, h - 2):
            put(a, x, y, (200, 120, 120))
    for y in range(2, h - 3, 3):
        scrawl(a, 3, w * 5 // 10 - 2, y + 2, ink, 94 + y + (7 if left else 0))
        scrawl(a, w * 5 // 10 + 2, w * 8 // 10 - 2, y + 2, ink, 100 + y + (3 if left else 0), 1)
        if noise(y, 3, 95) > 0.4:
            put(a, w * 8 // 10 + 3, y + 1, (30, 120, 60))
            put(a, w * 8 // 10 + 4, y + 2, (30, 120, 60))
            put(a, w * 8 // 10 + 5, y, (30, 120, 60))


def triangle(a):
    """A warning triangle plate: a red reflective band round a hollow centre, the glints of the reflector across it; clear outside."""
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            ty = y / (h - 1)
            half = ty * (w / 2 - 0.5)
            dx = abs(x - (w - 1) / 2)
            inside = dx <= half + 0.01
            if not inside:
                continue
            edge = min(half - dx, (h - 1 - y)) 
            band = 5.0
            if edge < band * (0.45 + 0.55 * ty):
                d = 30 if (x + y) % 6 < 2 else 0
                put(a, x, y, (200, 30, 36), d + (noise(x, y, 96) - 0.5) * 12 - (18 if edge < 1 else 0))
                if edge >= 1 and (x + y) % 9 == 0:
                    put(a, x, y, (255, 214, 214))
            elif edge > band * (0.45 + 0.55 * ty) + 2.2:
                continue
            else:
                put(a, x, y, (240, 232, 226))


def note(a):
    """A ransom note: a sheet with letters cut from a magazine, each pasted on a tile of its own colour and a little crooked, an oil ring in a corner."""
    h, w = a.shape[:2]
    paper(a, (236, 228, 204), 97)
    glyphs = {"P": ("111", "101", "111", "100", "100"), "A": ("010", "101", "111", "101", "101"), "Y": ("101", "101", "010", "010", "010"),
              "N": ("101", "111", "111", "101", "101"), "O": ("010", "101", "101", "101", "010"), "W": ("101", "101", "111", "111", "101"),
              "5": ("111", "100", "111", "001", "111"), "0": ("111", "101", "101", "101", "111")}
    tiles = [((222, 60, 52), (250, 240, 230)), ((30, 30, 36), (240, 220, 120)), ((240, 214, 96), (40, 30, 60)), ((60, 110, 170), (250, 250, 250)), ((236, 236, 230), (170, 30, 40))]
    rows = ["PAY", "NOW", "5000"]
    for r, word in enumerate(rows):
        for i, ch in enumerate(word):
            bg, fg = tiles[(r * 3 + i * 2 + 1) % len(tiles)]
            x0 = 3 + i * 5 + (r % 2) * 2
            y0 = 3 + r * 8 + int(noise(i, r, 98) * 2)
            for yy in range(7):
                for xx in range(5):
                    put(a, x0 + xx, y0 + yy, bg)
            for gy, rowg in enumerate(glyphs[ch]):
                for gx, bit in enumerate(rowg):
                    if bit == "1":
                        put(a, x0 + 1 + gx, y0 + 1 + gy, fg)
    cx, cy = w - 4, h - 4
    for y in range(h):
        for x in range(w):
            r = math.hypot(x - cx, y - cy)
            if 3.0 < r < 4.2:
                put(a, x, y, (92, 70, 40), 0, 150)


# ---------------------------------------------------------------- the play gear

def restraints():
    """Seat-belt cuffs: two loops of webbing with a chrome latch plate each, a strap between them with a ratchet buckle."""
    sh = Sheet()
    sh.add("web", 32, 8, web, WEB, False, WEB_STRIPE)
    sh.add("webv", 8, 16, web, WEB, True, WEB_STRIPE)
    sh.add("chrome", 16, 16, chrome)
    sh.add("slot", 16, 12, paint_slot)
    sh.add("grip", 12, 8, rubber)
    m = Model(sh)
    for cx in (4.4, 11.6):
        m.ring(cx, 10.6, 3.1, 0.9, "web", depth=3.2)
        m.box((cx - 1.5, 13.2, 6.4), (cx + 1.5, 14.8, 9.6), "chrome", {"south": "=slot", "north": "=slot"})
        m.box((cx - 0.9, 6.0, 6.8), (cx + 0.9, 7.2, 9.2), "chrome")
    m.bar((4.4, 6.0, 6.9), (8.0, 2.4, 6.9), 1.6, "web", depth=2.2)
    m.bar((11.6, 6.0, 6.9), (8.0, 2.4, 6.9), 1.6, "web", depth=2.2)
    m.box((6.6, 1.0, 6.2), (9.4, 3.6, 9.8), "chrome")
    m.box((7.0, 0.2, 6.6), (9.0, 1.2, 9.4), "grip")
    return sh, m, display(gui=(15, -35, 0))


def gag():
    """A gear-knob ball on a belt strap: black leather with the shift pattern on top, a chrome buckle behind."""
    sh = Sheet()
    sh.add("web", 32, 8, web, WEB, False, WEB_STRIPE)
    sh.add("leather", 16, 16, vinyl, (150, 26, 38), 33, (230, 190, 190))
    sh.add("top", 16, 16, knob_top)
    sh.add("chrome", 16, 16, chrome)
    sh.add("slot", 16, 12, paint_slot)
    m = Model(sh)
    m.box((3.0, 6.9, 7.2), (13.0, 9.3, 8.4), "web")
    m.box((0.6, 5.9, 7.2), (3.6, 8.3, 8.4), "web", rot=("z", 22.5, (3.4, 8.1, 7.8)))
    m.box((12.4, 5.9, 7.2), (15.4, 8.3, 8.4), "web", rot=("z", -22.5, (12.6, 8.1, 7.8)))
    m.box((13.4, 3.4, 6.7), (15.8, 6.6, 8.9), "chrome", {"south": "=slot", "north": "=slot"})
    octagon(m, 8, 8, 2.2, 4.9, 6.2, "leather")
    octagon(m, 8, 8, 3.5, 6.2, 10.0, "leather")
    octagon(m, 8, 8, 2.5, 10.0, 11.0, "leather")
    m.box((6.8, 11.0, 6.8), (9.2, 11.2, 9.2), "leather", {"up": "=top"})
    return sh, m, display(gui=(15, -35, 0))


def clamps():
    """Jump-lead crocodile clamps, one red and one black, on a coil of their twin cable."""
    sh = Sheet()
    sh.add("red", 16, 8, cable, (186, 30, 36))
    sh.add("black", 16, 8, cable, (36, 36, 42))
    sh.add("teeth", 16, 8, paint_teeth)
    sh.add("steel", 16, 16, steel)
    sh.add("chrome", 16, 16, chrome)
    m = Model(sh)
    m.ring(8, 8, 3.3, 1.0, "red", depth=1.6)
    m.ring(8, 8, 1.9, 0.9, "black", depth=1.6)
    for d, body, yc, xr in ((1, "red", 12.2, 7.4), (-1, "black", 3.8, 8.6)):
        def X(u0, u1):
            return sorted((xr + d * u0, xr + d * u1))

        def Y(v0, v1):
            return sorted((yc + d * v0, yc + d * v1))

        pivot = (xr + d * 4.8, yc, 8)
        x0, x1 = X(4.8, 8.2)
        y0, y1 = Y(-1.9, -0.2)
        m.box((x0, y0, 6.6), (x1, y1, 9.4), "steel")
        y0, y1 = Y(-0.2, 0.0)
        m.box((x0, y0, 6.9), (x1, y1, 9.1), "teeth")
        y0, y1 = Y(0.0, 1.7)
        m.box((x0, y0, 6.6), (x1, y1, 9.4), "steel")
        x0, x1 = X(0, 4.8)
        y0, y1 = Y(-2.4, -0.3)
        m.box((x0, y0, 6.2), (x1, y1, 9.8), body, rot=("z", 22.5, pivot))
        y0, y1 = Y(0.3, 2.4)
        m.box((x0, y0, 6.2), (x1, y1, 9.8), body, rot=("z", -22.5, pivot))
        x0, x1 = X(4.4, 5.4)
        y0, y1 = Y(-1.9, 1.6)
        m.box((x0, y0, 6.2), (x1, y1, 9.8), "chrome")
    return sh, m, display(gui=(10, -30, 0))


def blindfold():
    """A strip of seat vinyl with red piping and a padded middle, tails of belt webbing and a chrome slide to adjust it."""
    sh = Sheet()
    sh.add("web", 32, 8, web, WEB, False, WEB_STRIPE)
    sh.add("vinyl", 16, 12, vinyl, (46, 42, 56), 34, (190, 56, 64))
    sh.add("pipe", 16, 4, flat, (176, 30, 40), 0)
    sh.add("chrome", 16, 16, chrome)
    m = Model(sh)
    m.box((4.0, 5.4, 6.2), (12.0, 10.6, 9.8), "vinyl")
    m.box((4.4, 5.0, 6.4), (11.6, 5.5, 9.6), "pipe")
    m.box((4.4, 10.5, 6.4), (11.6, 11.0, 9.6), "pipe")
    m.box((6.0, 5.4, 5.8), (10.0, 8.2, 6.4), "vinyl")
    m.box((0.8, 6.6, 7.1), (4.2, 9.2, 8.5), "web", rot=("z", 22.5, (4.2, 7.9, 7.8)))
    m.box((11.8, 6.6, 7.1), (15.2, 9.2, 8.5), "web", rot=("z", -22.5, (11.8, 7.9, 7.8)))
    m.box((2.2, 6.0, 6.8), (3.4, 9.8, 8.8), "chrome")
    m.box((12.2, 6.0, 6.8), (13.4, 9.8, 8.8), "chrome")
    return sh, m, display(gui=(15, -30, 0))


def collar():
    """A timing belt closed with a hose clamp, a tow-eye ring hanging from the front."""
    sh = Sheet()
    sh.add("belt", 24, 8, belt_teeth)
    sh.add("chrome", 16, 16, chrome)
    sh.add("screw", 8, 16, screw)
    sh.add("steel", 16, 16, steel)
    m = Model(sh)
    m.ring(8, 9.6, 4.6, 1.1, "belt", depth=3.4)
    m.box((6.0, 13.0, 6.0), (10.0, 15.6, 10.0), "chrome")
    m.box((6.6, 15.6, 7.0), (9.4, 16.6, 9.0), "screw")
    m.box((10.0, 13.6, 7.2), (11.2, 14.8, 8.8), "steel")
    m.ring(8, 3.0, 1.7, 0.7, "chrome", depth=0.9)
    m.box((7.3, 4.2, 7.4), (8.7, 5.4, 8.6), "chrome")
    return sh, m, display(gui=(15, -30, 0))


def leash():
    """A recovery strap: a coil of orange webbing, a stitched loop at one end and a steel hook with a safety latch at the other."""
    sh = Sheet()
    sh.add("web", 32, 8, web, (204, 92, 28), False, (30, 30, 34), 62, (230, 220, 190))
    sh.add("chrome", 16, 16, chrome)
    sh.add("steel", 16, 16, steel)
    sh.add("latch", 8, 8, flat, RED, 0)
    m = Model(sh)
    m.ring(6.4, 9.4, 4.0, 0.9, "web", depth=2.6)
    m.bar((8.4, 6.2, 6.7), (12.2, 2.4, 6.7), 2.2, "web", depth=2.6)
    m.box((11.2, 0.4, 6.6), (13.2, 2.4, 9.4), "steel")
    m.box((12.2, 0.2, 6.6), (15.2, 1.4, 9.4), "chrome")
    m.box((14.4, 0.2, 6.6), (15.4, 3.6, 9.4), "chrome")
    m.box((12.6, 2.2, 7.0), (14.6, 3.0, 9.0), "latch")
    return sh, m, display(gui=(15, -30, 0))


def rope():
    """Three-strand rope with a red tracer, coiled twice, the end whipped and shackled."""
    sh = Sheet()
    sh.add("rope", 32, 8, rope_fibre)
    sh.add("chrome", 16, 16, chrome)
    sh.add("steel", 16, 16, steel)
    m = Model(sh)
    m.ring(7.0, 8.6, 5.0, 1.6, "rope", depth=2.6)
    m.ring(7.0, 8.6, 2.6, 1.4, "rope", depth=2.6)
    m.bar((10.4, 5.2, 6.7), (13.4, 2.2, 6.7), 1.8, "rope", depth=2.6)
    m.box((12.4, 0.2, 6.6), (14.8, 2.4, 9.4), "chrome")
    m.box((13.2, 0.8, 6.0), (14.0, 1.6, 10.0), "steel")
    return sh, m, display(gui=(15, -30, 0))


# ---------------------------------------------------------------- candle, camera, tape, ledger, placard, note

def octagon(m, cx, cz, r, y0, y1, mat, faces=None):
    """A flat octagonal plate, r from the middle to a flat side: two crossed bars and the same two turned 45 degrees."""
    e = r * math.tan(math.pi / 8)
    m.box((cx - r, y0, cz - e), (cx + r, y1, cz + e), mat, faces)
    m.box((cx - e, y0, cz - r), (cx + e, y1, cz + r), mat, faces)
    m.box((cx - r, y0, cz - e), (cx + r, y1, cz + e), mat, faces, rot=("y", 45, (cx, y0, cz)))
    m.box((cx - e, y0, cz - r), (cx + e, y1, cz + r), mat, faces, rot=("y", 45, (cx, y0, cz)))


def wax_candle(flame=0):
    """A roadside candle: red wax with runs down it, standing in a hub cap, the flame a few pixels that lean one way or the other."""
    sh = Sheet()
    sh.add("hub", 20, 20, hubcap)
    sh.add("chrome", 16, 16, chrome)
    sh.add("wax", 16, 16, wax)
    sh.add("run", 8, 16, wax, (226, 150, 160), 12)
    sh.add("top", 8, 8, flat, (236, 214, 196), 0)
    sh.add("wick", 4, 4, flat, (30, 26, 24), 0)
    sh.add("flame", 8, 8, flat, (255, 196, 60), 0)
    sh.add("core", 4, 4, flat, (255, 244, 190), 0)
    sh.add("rim", 8, 8, dark_steel)
    m = Model(sh)
    octagon(m, 8, 8, 5.4, 0.0, 1.1, "rim", {"up": "chrome"})
    m.box((4.8, 1.1, 4.8), (11.2, 1.9, 11.2), "chrome", {"up": "=hub"})
    m.box((6.5, 1.9, 6.5), (9.5, 10.8, 9.5), "wax", {"up": "=top"})
    for (x, z, top, w) in ((6.3, 7.0, 9.0, 0.6), (9.2, 8.2, 6.4, 0.6), (7.3, 9.3, 7.8, 0.5)):
        m.box((x, top, z), (x + w, 10.9, z + 0.5), "run")
    m.box((6.1, 1.9, 6.1), (9.9, 3.0, 9.9), "wax")
    m.box((7.85, 10.8, 7.85), (8.15, 11.9, 8.15), "wick")
    lean = (0.0, 0.5, -0.5)[flame]
    ang = 22.5 * (-lean * 2)
    m.box((7.3 + lean, 11.4, 7.3), (8.7 + lean, 14.2, 8.7), "flame", rot=("z", ang, (8, 11.4, 8)) if lean else None)
    m.box((7.6 + lean, 11.6, 7.6), (8.4 + lean, 13.2, 8.4), "core", rot=("z", ang, (8, 11.6, 8)) if lean else None)
    return sh, m, display(gui=(25, -35, 0))


def camera(on=True):
    """A dashcam: black body with a chrome-ringed lens, a red record light, a screen at the back, the windscreen suction mount folded
    underneath as the grip, and the cable to a 12 volt plug."""
    sh = Sheet()
    sh.add("body", 16, 16, plastic, (34, 36, 42), 83)
    sh.add("lens", 16, 16, lens)
    sh.add("screen", 24, 14, screen)
    sh.add("led", 4, 4, led, on)
    sh.add("cup", 16, 16, suction)
    sh.add("cup_side", 16, 4, rubber)
    sh.add("chrome", 16, 16, chrome)
    sh.add("cable", 16, 4, cable, (30, 30, 34))
    sh.add("plug", 12, 8, rubber, 4, (46, 46, 52))
    sh.add("label", 16, 8, flat, (176, 176, 182), 0)
    m = Model(sh)
    m.box((2.6, 5.4, 5.6), (13.4, 11.4, 10.0), "body")
    m.box((3.2, 11.4, 6.4), (12.6, 12.0, 9.2), "body")
    m.box((5.8, 6.0, 10.0), (10.2, 10.4, 10.5), "chrome")
    m.box((6.0, 6.2, 10.4), (10.0, 10.2, 11.0), "chrome", {"south": "=lens"})
    m.box((3.4, 9.6, 10.0), (4.9, 10.8, 10.4), "led")
    m.box((11.0, 9.4, 10.0), (12.6, 10.4, 10.3), "label")
    m.box((3.0, 5.8, 5.2), (13.0, 10.9, 5.62), "body", {"north": "=screen"})
    m.box((6.9, 3.4, 7.2), (9.1, 5.4, 8.8), "chrome")
    m.box((7.2, 2.4, 7.4), (8.8, 3.6, 8.6), "chrome")
    octagon(m, 8, 8, 3.1, 0.0, 1.6, "cup_side", {"up": "=cup", "down": "=cup"})
    m.box((7.2, 1.6, 7.2), (8.8, 2.6, 8.8), "cup_side")
    m.bar((13.4, 8.0, 7.2), (15.4, 6.0, 7.2), 0.9, "cable", depth=1.0)
    m.box((14.0, 2.2, 7.0), (16.0, 5.8, 9.0), "plug")
    return sh, m, display(gui=(15, -35, 0))


def tape():
    """A car-stereo cassette in its case: a smoked shell with a hand-written label, the reels in their window, a clear case round it."""
    sh = Sheet()
    sh.add("front", 28, 18, cassette_front)
    sh.add("back", 28, 18, cassette_back)
    sh.add("shell", 16, 8, plastic, (44, 42, 48), 86)
    sh.add("case", 16, 8, plastic, (70, 76, 86), 87)
    sh.add("casefront", 16, 8, plastic, (110, 120, 132), 88)
    m = Model(sh)
    m.box((1.0, 3.6, 6.9), (15.0, 12.4, 8.5), "shell", {"south": "=front", "north": "=back"})
    m.box((0.2, 2.4, 6.0), (15.8, 13.6, 6.6), "case")
    m.box((0.2, 2.4, 6.6), (1.0, 13.6, 9.2), "casefront")
    m.box((15.0, 2.4, 6.6), (15.8, 13.6, 9.2), "casefront")
    m.box((1.0, 2.4, 6.6), (15.0, 3.2, 9.2), "casefront")
    m.box((1.0, 12.8, 6.6), (15.0, 13.6, 9.2), "casefront")
    return sh, m, display(gui=(15, -30, 0))


def protection_ledger(open_=False):
    """The racket's service log: a hardback in racing green with brass corners and an elastic band; open, ruled pages in columns."""
    sh = Sheet()
    sh.add("cover", 24, 32, hardback)
    sh.add("spine", 8, 32, vinyl, (24, 58, 44), 99, (212, 176, 80))
    sh.add("edge", 16, 16, pages_edge)
    sh.add("brass", 8, 8, steel, (206, 170, 82), 100)
    sh.add("band", 4, 32, web, (20, 20, 24), True)
    sh.add("left", 14, 24, ledger_page, True)
    sh.add("right", 14, 24, ledger_page, False)
    sh.add("rib", 4, 16, flat, (176, 30, 40), 0)
    m = Model(sh)
    if not open_:
        m.box((3.2, 1.6, 6.0), (13.0, 14.4, 6.8), "cover", {"north": "=cover"})
        m.box((3.8, 2.0, 6.8), (12.6, 14.0, 9.4), "edge")
        m.box((3.2, 1.6, 9.4), (13.0, 14.4, 10.2), "cover", {"south": "=cover"})
        m.box((2.4, 1.6, 6.0), (3.4, 14.4, 10.2), "spine", {"west": "=spine"})
        for x, y in ((3.0, 1.2), (11.8, 1.2), (3.0, 13.2), (11.8, 13.2)):
            m.box((x, y, 9.3), (x + 1.4, y + 1.4, 10.4), "brass")
        m.box((10.2, 1.5, 9.3), (11.0, 14.5, 10.3), "band")
        m.box((9.4, 6.4, 10.2), (11.8, 8.4, 10.6), "brass")
    else:
        m.box((0.4, 2.4, 6.2), (15.6, 13.6, 7.0), "spine")
        m.box((1.0, 2.8, 7.0), (7.8, 13.2, 8.4), "edge", {"south": "=left"})
        m.box((8.2, 2.8, 7.0), (15.0, 13.2, 8.4), "edge", {"south": "=right"})
        m.box((7.8, 2.8, 7.0), (8.2, 13.2, 8.0), "spine")
        m.box((11.0, 2.6, 8.4), (11.6, 14.6, 8.6), "rib")
    return sh, m, display(gui=(15, -30, 0))


def warning_placard():
    """A car warning triangle on its folded feet: a red reflective frame round a hollow centre."""
    sh = Sheet()
    sh.add("tri", 28, 24, triangle)
    sh.add("red", 16, 8, plastic, (186, 28, 34), 101)
    sh.add("foot", 16, 8, rubber)
    sh.add("steel", 16, 16, steel)
    m = Model(sh)
    m.box((1.0, 3.2, 7.5), (15.0, 15.2, 8.3), None, {"south": "=tri", "north": "=tri"})
    m.box((1.0, 2.2, 5.6), (15.0, 3.4, 8.3), "foot")
    m.box((3.0, 0.8, 5.4), (4.6, 2.6, 6.6), "steel")
    m.box((11.4, 0.8, 5.4), (13.0, 2.6, 6.6), "steel")
    return sh, m, display(gui=(15, -30, 0))


def ransom_note():
    """A ransom note: letters cut out of a magazine pasted on a sheet, a corner folded over, an oil ring from a rag."""
    sh = Sheet()
    sh.add("note", 24, 28, note)
    sh.add("back", 8, 8, paper)
    sh.add("fold", 8, 8, paper, (214, 204, 176))
    m = Model(sh)
    m.box((2.6, 1.4, 7.6), (13.8, 15.0, 8.2), "back", {"south": "=note"})
    m.box((10.4, 12.0, 8.2), (13.8, 15.0, 8.6), "fold", rot=("z", -45, (13.8, 15.0, 8.4)))
    return sh, m, display(gui=(10, -25, 0))


# ---------------------------------------------------------------- the furniture

def octagon_z(m, cx, cy, r, z0, z1, mat, faces=None):
    """A flat octagon in the plane of the view, as octagon() but standing up."""
    e = r * math.tan(math.pi / 8)
    o = (cx, cy, (z0 + z1) / 2)
    m.box((cx - r, cy - e, z0), (cx + r, cy + e, z1), mat, faces)
    m.box((cx - e, cy - r, z0), (cx + e, cy + r, z1), mat, faces)
    m.box((cx - r, cy - e, z0), (cx + r, cy + e, z1), mat, faces, rot=("z", 45, o))
    m.box((cx - e, cy - r, z0), (cx + e, cy + r, z1), mat, faces, rot=("z", 45, o))


def pipe_patch(a):
    """Exhaust pipe: chrome with a weld bead and a dull band where the clamp sits."""
    chrome(a, 111)
    h, w = a.shape[:2]
    for x in range(w):
        for y in (h // 4, h // 4 + 1, 3 * h // 4):
            put(a, x, y, (70, 74, 84))
    for y in range(h):
        for x in range(w // 2 - 1, w // 2 + 1):
            put(a, x, y, (90, 92, 98), (noise(x, y, 112) - 0.5) * 8)


def hub_patch(a):
    """A wheel hub seen face on: chrome, five wheel-nut holes round a centre bore."""
    chrome(a, 113)
    h, w = a.shape[:2]
    cx, cy = (w - 1) / 2, (h - 1) / 2
    for k in range(5):
        ang = k * 2 * math.pi / 5 - math.pi / 2
        put(a, int(round(cx + 2.6 * math.cos(ang))), int(round(cy + 2.6 * math.sin(ang))), (30, 32, 38))
    put(a, int(cx), int(cy), (40, 42, 48))
    put(a, int(cx) + 1, int(cy), (40, 42, 48))


def bumper(a):
    """A bumper blade: black textured plastic with a chrome strip along its upper edge and a red reflector at each end."""
    h, w = a.shape[:2]
    rubber(a, 114, (34, 34, 40))
    for x in range(w):
        for y in range(1, 3):
            put(a, x, y, (186, 194, 206), -18 * (y - 1) + (noise(x, y, 115) - 0.5) * 6)
    for x in (1, 2, w - 3, w - 2):
        for y in range(h - 4, h - 1):
            put(a, x, y, (190, 36, 40), (noise(x, y, 116) - 0.5) * 8)


def wheel_rim(a):
    """A steering-wheel rim: black leather wrap with a line of red stitching."""
    vinyl(a, (26, 24, 30), 117, (190, 40, 44), grain=True)


def seat_front(a):
    """The backrest of a bucket seat: black cloth, stitched channels and a red centre panel."""
    h, w = a.shape[:2]
    vinyl(a, (30, 30, 36), 118)
    for y in range(0, h, 7):
        for x in range(w):
            put(a, x, y, (14, 14, 18))
    for y in range(h):
        for x in range(w // 2 - 4, w // 2 + 4):
            put(a, x, y, (150, 30, 38), (noise(x, y, 119) - 0.5) * 8 - (14 if y % 7 == 0 else 0))
    for x in (w // 2 - 4, w // 2 + 3):
        for y in range(h):
            if y % 2 == 0:
                put(a, x, y, (216, 216, 210))


def seat_top(a):
    h, w = a.shape[:2]
    vinyl(a, (30, 30, 36), 120)
    for x in range(w // 2 - 4, w // 2 + 4):
        for y in range(h):
            put(a, x, y, (150, 30, 38), (noise(x, y, 121) - 0.5) * 8)
            if (x + y) % 3 == 0:
                put(a, x, y, (60, 10, 16))
    for y in range(h):
        if y % 2 == 0:
            put(a, w // 2 - 4, y, (216, 216, 210))
            put(a, w // 2 + 3, y, (216, 216, 210))


def dirt(a, seed=131, base=(108, 80, 54)):
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            n = noise(x, y, seed)
            put(a, x, y, base, (n - 0.5) * 26 - (24 if n < 0.07 else 0) + (22 if n > 0.95 else 0))


def disturbed(a):
    """Turned earth: darker, with loose stones, a trodden patch."""
    dirt(a, 132, (96, 70, 48))
    h, w = a.shape[:2]
    for k in range(7):
        x = int(noise(k, 1, 133) * (w - 3)) + 1
        y = int(noise(k, 2, 133) * (h - 3)) + 1
        for dx, dy, d in ((0, 0, 40), (1, 0, 28), (0, 1, 14), (1, 1, -10)):
            put(a, x + dx, y + dy, (132, 128, 120), d)


def jerry(a):
    """A red steel fuel can: pressed ribs, a dent, rust along the lower edge."""
    h, w = a.shape[:2]
    paint(a, (176, 40, 34), 134)
    for x in range(w):
        for y in range(h):
            if y % 6 == 3:
                put(a, x, y, (176, 40, 34), -34)
            if y >= h - 3 and noise(x, y, 135) > 0.35:
                put(a, x, y, (118, 62, 34), (noise(x, y, 136) - 0.5) * 20)


def buried_cache():
    sh = Sheet()
    sh.add("dirt", 16, 16, dirt)
    sh.add("top", 16, 16, disturbed)
    sh.add("tread", 24, 8, tread)
    sh.add("jerry", 16, 16, jerry)
    sh.add("chrome", 16, 16, chrome)
    sh.add("web", 32, 8, web, WEB, False, WEB_STRIPE)
    m = Model(sh)
    m.box((0, 0, 0), (16, 16, 16), "dirt", {"up": "=top"})
    m.ring(11.2, 15.6, 4.6, 2.0, "tread", z0=4.6, depth=4.8)
    m.box((2.0, 15.0, 3.2), (8.6, 20.6, 7.6), "jerry", rot=("z", 22.5, (5.3, 15.0, 5.4)))
    m.box((3.6, 20.0, 4.0), (5.6, 21.2, 6.4), "chrome", rot=("z", 22.5, (5.3, 15.0, 5.4)))
    m.bar((2.0, 15.4, 8.6), (7.0, 20.4, 8.6), 1.0, "web", depth=1.0)
    return sh, m


def st_andrews_cross():
    """Two exhaust pipes crossed in an X, wheel-hub and brake-disc where they cross, seat-belt loops at the four ends, a tyre-tread base."""
    sh = Sheet()
    sh.add("pipe", 16, 16, pipe_patch)
    sh.add("hub", 12, 12, hub_patch)
    sh.add("chrome", 16, 16, chrome)
    sh.add("tread", 24, 8, tread)
    sh.add("web", 32, 8, web, WEB, False, WEB_STRIPE)
    sh.add("slot", 16, 12, paint_slot)
    m = Model(sh)
    m.box((1.0, 0.0, 3.4), (15.0, 3.0, 9.6), "tread", {"up": "tread"})
    m.box((7.0, 3.0, 5.6), (9.0, 11.6, 7.4), "pipe")
    m.bar((1.0, 6.5, 5.4), (15.0, 20.5, 5.4), 2.4, "pipe", depth=2.4)
    m.bar((1.0, 20.5, 5.4), (15.0, 6.5, 5.4), 2.4, "pipe", depth=2.4)
    octagon_z(m, 8, 13.5, 3.6, 7.6, 8.6, "chrome")
    m.box((6.4, 11.9, 8.6), (9.6, 15.1, 9.0), "chrome", {"south": "=hub"})
    for k in range(5):
        ang = k * 2 * math.pi / 5 - math.pi / 2
        nx, ny = 8 + 2.5 * math.cos(ang), 13.5 + 2.5 * math.sin(ang)
        m.box((nx - 0.45, ny - 0.45, 9.0), (nx + 0.45, ny + 0.45, 9.5), "chrome")
    for x, y in ((1.0, 6.5), (15.0, 6.5), (1.0, 20.5), (15.0, 20.5)):
        m.ring(x, y, 2.0, 0.7, "web", z0=5.0, depth=3.0)
        m.box((x - 1.0, y + 1.6, 5.6), (x + 1.0, y + 3.0, 7.8), "chrome", {"south": "=slot", "north": "=slot"})
    return sh, m


def stocks():
    """Two exhaust-pipe posts and two bumper blades between them, a steering-wheel rim round each of the three holes."""
    sh = Sheet()
    sh.add("pipe", 16, 16, pipe_patch)
    sh.add("bumper", 20, 8, bumper)
    sh.add("rim", 16, 8, wheel_rim)
    sh.add("rubber", 16, 8, rubber)
    sh.add("chrome", 16, 16, chrome)
    sh.add("web", 32, 8, web, WEB, False, WEB_STRIPE)
    sh.add("red", 8, 8, flat, (176, 30, 40), 0)
    m = Model(sh)
    for x in (0.0, 13.0):
        m.box((x, 0.0, 5.0), (x + 3.0, 22.0, 9.0), "pipe")
        m.box((x - 0.4, 21.6, 4.6), (x + 3.4, 22.8, 9.4), "rubber")
        m.box((x - 0.4, 0.0, 4.6), (x + 3.4, 1.0, 9.4), "rubber")
    m.box((3.0, 9.6, 5.4), (13.0, 13.0, 8.6), "bumper")
    m.box((3.0, 15.0, 5.4), (13.0, 18.4, 8.6), "bumper")
    for cx, r in ((4.6, 2.0), (8.0, 2.7), (11.4, 2.0)):
        m.ring(cx, 14.0, r, 0.9, "rim", z0=5.0, depth=4.0)
    m.box((12.6, 18.4, 5.6), (14.6, 20.4, 8.0), "chrome")
    m.box((13.2, 19.8, 8.0), (14.8, 20.6, 9.4), "red")
    for y in (4.0, 8.0):
        m.box((0.0, y, 8.9), (3.0, y + 1.0, 9.5), "web")
        m.box((13.0, y, 8.9), (16.0, y + 1.0, 9.5), "web")
    return sh, m


def interrogation_chair():
    """A bucket seat on rails: stitched black cloth with a red centre, a seat belt across the back, buckles, and cuffs of webbing on the arms and legs."""
    sh = Sheet()
    sh.add("back", 20, 24, seat_front)
    sh.add("top", 20, 20, seat_top)
    sh.add("cloth", 16, 16, vinyl, (30, 30, 36), 122, (150, 30, 38))
    sh.add("rail", 16, 16, steel)
    sh.add("chrome", 16, 16, chrome)
    sh.add("slot", 16, 12, paint_slot)
    sh.add("web", 32, 8, web, WEB, False, WEB_STRIPE)
    sh.add("bolt", 8, 8, dark_steel)
    m = Model(sh)
    m.box((3.0, 6.0, 3.0), (13.0, 9.0, 13.0), "cloth", {"up": "=top"})
    m.box((3.0, 9.0, 6.0), (5.0, 10.8, 13.0), "cloth")
    m.box((11.0, 9.0, 6.0), (13.0, 10.8, 13.0), "cloth")
    m.box((3.0, 9.0, 3.0), (13.0, 19.0, 5.4), "cloth", {"south": "=back"})
    m.box((5.4, 19.0, 3.4), (10.6, 22.0, 5.0), "cloth", {"south": "=back"})
    m.box((3.4, 0.0, 3.4), (4.8, 6.0, 4.8), "rail")
    m.box((11.2, 0.0, 3.4), (12.6, 6.0, 4.8), "rail")
    m.box((3.4, 0.0, 11.4), (4.8, 6.0, 12.8), "rail")
    m.box((11.2, 0.0, 11.4), (12.6, 6.0, 12.8), "rail")
    m.box((3.4, 1.4, 4.8), (4.8, 2.4, 11.4), "rail")
    m.box((11.2, 1.4, 4.8), (12.6, 2.4, 11.4), "rail")
    m.bar((4.0, 17.6, 5.4), (10.4, 11.2, 5.4), 1.6, "web", depth=0.6)
    m.box((9.6, 9.6, 5.4), (12.0, 11.8, 6.2), "chrome", {"south": "=slot"})
    m.box((4.0, 9.6, 9.6), (12.0, 10.4, 10.2), "web")
    for x, y, z in ((2.6, 10.6, 10.4), (13.4, 10.6, 10.4), (4.1, 3.6, 10.6), (11.9, 3.6, 10.6)):
        m.ring(x, y, 1.5, 0.6, "web", z0=z, depth=2.4)
    return sh, m


OVERRIDES = {
    "camera": [({"golfgti:blink": 1}, "camera_off")],
    "wax_candle": [({"golfgti:flicker": 0.5}, "wax_candle_b"), ({"golfgti:flicker": 1}, "wax_candle_c")],
    "lighter": [({"golfgti:lit": 1}, "lighter_lit_a"), ({"golfgti:lit": 1, "golfgti:flicker": 1}, "lighter_lit_b")],
    "protection_ledger": [({"golfgti:open": 1}, "protection_ledger_open")],
}

BLOCKS = {"st_andrews_cross": st_andrews_cross, "stocks": stocks, "interrogation_chair": interrogation_chair, "stash": buried_cache}


def block_state(name):
    """The model is drawn facing south; the states turn it half a turn so the front looks north when the block does."""
    turns = {"north": 180, "east": 270, "south": 0, "west": 90}
    lc.write_json(os.path.join(lc.ASSETS, "blockstates", name + ".json"),
                  {"variants": {"facing=" + s: dict({"model": "golfgti:block/" + name}, **({"y": y} if y else {})) for s, y in turns.items()}})


def knurl(a):
    """A flint wheel: steel with the grooves across it."""
    steel(a, (150, 156, 166), 141)
    h, w = a.shape[:2]
    for x in range(0, w, 2):
        for y in range(h):
            put(a, x, y, (80, 86, 96))


def windscreen(a):
    """The chimney of a lighter: bright metal pierced by rows of small holes."""
    chrome(a, 142)
    h, w = a.shape[:2]
    for y in range(2, h - 2, 3):
        for x in range(2, w - 2, 3):
            put(a, x, y, (20, 20, 24))


def flame_patch(a, frame):
    """A flame, pointed at the top and leaning a little one way or the other: orange outside, yellow inside, a blue base."""
    h, w = a.shape[:2]
    for y in range(h):
        t = (y + 0.5) / h
        hw = (w / 2) * (t ** 0.7)
        cx = (w - 1) / 2 + (0.8 if frame else -0.8) * (1 - t)
        for x in range(w):
            d = abs(x - cx)
            if d <= hw:
                put(a, x, y, (255, 238, 150) if d < hw * 0.5 else (255, 150, 30), -14 * t)
            if y >= h - 2 and d <= hw * 0.7:
                put(a, x, y, (90, 120, 255))


def lighter(flame=None):
    """A flip lighter: a brushed steel case, the lid on its hinge thrown back, a perforated chimney, a flint wheel; flame is None or 0/1."""
    sh = Sheet()
    sh.add("case", 16, 24, steel, (176, 182, 190), 143, True)
    sh.add("lid", 16, 16, steel, (140, 146, 156), 144, True)
    sh.add("chrome", 16, 16, chrome)
    sh.add("chimney", 12, 12, windscreen)
    sh.add("wheel", 4, 4, knurl)
    sh.add("wick", 4, 8, paper, (236, 226, 200), 145)
    sh.add("flame", 8, 12, flame_patch, flame or 0)
    sh.add("brass", 8, 8, steel, (196, 158, 70), 146)
    m = Model(sh)
    m.box((5.8, 1.0, 6.4), (10.2, 9.0, 9.6), "case", {"south": "=case"})
    m.box((5.6, 0.6, 6.2), (10.4, 1.4, 9.8), "brass")
    m.box((6.1, 9.0, 6.7), (9.9, 12.4, 9.3), "chimney", {"south": "=chimney", "north": "=chimney"})
    m.box((9.6, 9.8, 7.0), (10.6, 11.2, 9.0), "wheel")
    m.box((7.4, 9.0, 7.4), (8.6, 10.6, 8.6), "wick")
    m.box((5.8, 8.4, 9.2), (10.2, 9.6, 10.2), "chrome")
    m.box((5.8, 9.0, 9.7), (10.2, 13.0, 10.5), "lid", {"north": "=lid"}, rot=("x", 22.5, (8, 9.2, 10.0)))
    if flame is not None:
        m.box((7.0, 12.4, 7.0), (9.0, 15.8, 9.0), "flame", {"north": "=flame", "south": "=flame", "east": "=flame", "west": "=flame", "up": "flame"})
        m.box((7.0, 12.4, 7.0), (9.0, 15.8, 9.0), "flame", {"north": "=flame", "south": "=flame", "east": "=flame", "west": "=flame", "up": "flame"},
              rot=("y", 45, (8, 12.4, 8)))
    return sh, m, display(gui=(15, -30, 0))


ITEMS = {"restraints": restraints, "gag": gag, "clamps": clamps, "blindfold": blindfold, "collar": collar, "leash": leash, "rope": rope,
         "wax_candle": wax_candle, "wax_candle_b": lambda: wax_candle(1), "wax_candle_c": lambda: wax_candle(2), "camera": camera, "camera_off": lambda: camera(False),
         "tape": tape, "protection_ledger": protection_ledger, "protection_ledger_open": lambda: protection_ledger(True), "warning_placard": warning_placard,
         "ransom_note": ransom_note,
         "lighter": lighter, "lighter_lit_a": lambda: lighter(0), "lighter_lit_b": lambda: lighter(1)}


SHAPED = {
    # name: (pattern, key, count)
    "restraints": (["WIW", "W W"], {"W": "minecraft:black_wool", "I": "minecraft:iron_ingot"}, 1),
    "blindfold": (["WLW"], {"W": "minecraft:black_wool", "L": "minecraft:leather"}, 2),
    "gag": ([" R ", "WNW"], {"R": "minecraft:red_wool", "W": "minecraft:black_wool", "N": "minecraft:iron_nugget"}, 1),
    "clamps": (["N N", "RCB"], {"N": "minecraft:iron_nugget", "R": "minecraft:red_dye", "C": "minecraft:copper_ingot", "B": "minecraft:black_dye"}, 2),
    "wax_candle": (["D", "C", "I"], {"D": "minecraft:red_dye", "C": "minecraft:candle", "I": "minecraft:iron_ingot"}, 1),
    "camera": (["IGI", "IRI", " S "], {"I": "minecraft:iron_ingot", "G": "minecraft:glass", "R": "minecraft:redstone", "S": "minecraft:slime_ball"}, 1),
    "collar": (["LLL", "L I"], {"L": "minecraft:leather", "I": "minecraft:iron_ingot"}, 1),
    "leash": (["OO ", "OI ", "  O"], {"O": "minecraft:orange_wool", "I": "minecraft:iron_ingot"}, 1),
    "rope": (["S", "S", "N"], {"S": "minecraft:string", "N": "minecraft:iron_nugget"}, 2),
    "st_andrews_cross": (["I I", " T ", "I I"], {"I": "minecraft:iron_ingot", "T": "golfgti:tyre_set"}, 1),
    "stocks": (["III", "L L"], {"I": "minecraft:iron_ingot", "L": "minecraft:leather"}, 1),
    "interrogation_chair": (["L  ", "LLL", "I I"], {"L": "minecraft:leather", "I": "minecraft:iron_ingot"}, 1),
}
SHAPELESS = {
    "protection_ledger": (["golfgti:owners_manual", "minecraft:ink_sac", "minecraft:emerald"], 1),
    "warning_placard": (["minecraft:red_dye", "minecraft:stick", "minecraft:iron_nugget"], 2),
}


def ingredient(v):
    return {"tag": v[1:]} if v.startswith("#") else {"item": v}


def recipes():
    for name, (pattern, key, count) in SHAPED.items():
        lc.write_json(os.path.join("src/main/resources/data/golfgti/recipe", name + ".json"),
                      {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": {k: ingredient(v) for k, v in key.items()},
                       "result": {"id": "golfgti:" + name, "count": count}})
    for name, (items, count) in SHAPELESS.items():
        lc.write_json(os.path.join("src/main/resources/data/golfgti/recipe", name + ".json"),
                      {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [ingredient(v) for v in items],
                       "result": {"id": "golfgti:" + name, "count": count}})


def furniture_data(name):
    lc.write_json(os.path.join("src/main/resources/data/golfgti/loot_table/blocks", name + ".json"),
                  {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "golfgti:" + name}],
                                                         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    lc.write_json(os.path.join(lc.ASSETS, "models", "item", name + ".json"), {"parent": "golfgti:block/" + name})


def main():
    for name, build in ITEMS.items():
        sh, m, disp = build()
        save_model(name, sh, m, "item", disp, overrides=OVERRIDES.get(name))
    for name, build in BLOCKS.items():
        sh, m = build()
        save_model(name, sh, m, "block", None, parent="minecraft:block/block")
    for name in ("st_andrews_cross", "stocks", "interrogation_chair"):
        block_state(name)
    for name in ("st_andrews_cross", "stocks"):
        furniture_data(name)
    recipes()
    print("looks written")


if __name__ == "__main__":
    main()
