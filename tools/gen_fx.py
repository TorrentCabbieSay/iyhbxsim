#!/usr/bin/env python3
"""Draws every particle and effect texture: smoke, dust, spray, mud, fire, sparks, shards, glass, the lamp glow,
the headlamp light pool and the tyre-track decal. Also writes the particle sprite lists (particles/*.json).

Run from the repository root:  python3 tools/gen_fx.py
Particle sprites are mostly grey or white so that the particle can tint them (ground colour, steam, paint);
fire, sparks and glow are drawn in colour and drawn additively by the client.
"""
import json, math, os
import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/golfgti")
PART = os.path.join(ASSETS, "textures/particle")
EFFECT = os.path.join(ASSETS, "textures/effect")
PJSON = os.path.join(ASSETS, "particles")
LIGHT = np.array([-0.5, -0.6, 0.62])
LIGHT = LIGHT / np.linalg.norm(LIGHT)


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0.0, 1.0)
    return t * t * (3 - 2 * t)


def noise(n, cells, seed):
    """Smooth value noise in 0..1 on an n x n grid."""
    rs = np.random.RandomState(seed)
    g = rs.rand(cells + 3, cells + 3).astype(np.float32)
    im = Image.fromarray(g, "F").resize((n + n * 3 // cells, n + n * 3 // cells), Image.BICUBIC)
    a = np.asarray(im)
    o = n // cells
    return np.clip(a[o:o + n, o:o + n], 0, 1)


def fbm(n, seed, base=3, octaves=3):
    total = np.zeros((n, n), np.float32)
    amp, norm = 1.0, 0.0
    for o in range(octaves):
        total += amp * noise(n, base * 2 ** o, seed + o * 17)
        norm += amp
        amp *= 0.5
    return total / norm


def grid(n):
    c = (np.arange(n) + 0.5) / n * 2 - 1
    x, y = np.meshgrid(c, c)
    return x, y


def blur(a, passes=1):
    for _ in range(passes):
        p = np.pad(a, 1, mode="edge")
        a = (p[:-2, 1:-1] + p[2:, 1:-1] + p[1:-1, :-2] + p[1:-1, 2:] + 4 * a) / 8
    return a


def lit(height, strength=6.0):
    """Light from the upper left on a height field: 0 in shadow, 1 facing the light."""
    gy, gx = np.gradient(height)
    nx, ny, nz = -gx * strength, -gy * strength, np.ones_like(height)
    ln = np.sqrt(nx * nx + ny * ny + nz * nz)
    d = (nx * LIGHT[0] + ny * LIGHT[1] + nz * LIGHT[2]) / ln
    return np.clip(d, 0, 1)


def save(arr, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(arr * 255 + 0.5, 0, 255).astype(np.uint8), "RGBA").save(path)


def rgba(rgb, alpha):
    return np.dstack([rgb[..., 0], rgb[..., 1], rgb[..., 2], alpha])


def ramp(t, stops):
    """Colour ramp: stops is a list of (t, (r, g, b)) in 0..255; t is an array."""
    out = np.zeros(t.shape + (3,), np.float32)
    xs = [s[0] for s in stops]
    for ch in range(3):
        out[..., ch] = np.interp(t, xs, [s[1][ch] / 255.0 for s in stops])
    return out


# ---------------------------------------------------------------- puffs

def puff(n, seed, t, grain=0.0, hard=1.0, soft=False):
    """A cauliflower puff of overlapping billows; t in 0..1 is how far it has dispersed. Lit from the upper left."""
    x, y = grid(n)
    rs = np.random.RandomState(seed)
    height = np.zeros((n, n), np.float32)
    count = 9
    for k in range(count):
        ang = rs.rand() * 6.28318
        dist = 0.12 + 0.42 * rs.rand()
        cx, cy = math.cos(ang) * dist * (1 + 0.3 * t), math.sin(ang) * dist * (1 + 0.3 * t)
        rad = (0.26 + 0.2 * rs.rand()) * (1.0 - 0.35 * t) * (1.0 if not soft else 1.25)
        d2 = ((x - cx) ** 2 + (y - cy) ** 2) / (rad * rad)
        bump = np.sqrt(np.clip(1.0 - d2, 0, 1))
        height += bump * (0.5 + 0.5 * rs.rand())
    wob = fbm(n, seed + 300, 5, 3)
    dens = height * (0.75 + 0.5 * wob) - t * 0.55
    if grain:
        dens += (blur(noise(n, n // 2, seed + 7), 1) - 0.5) * grain * 1.6
    edge = 1.0 - smooth(0.7, 1.0, np.sqrt(x * x + y * y))
    a = np.clip(dens * 1.5 * hard, 0, 1) * edge
    if soft:
        a = np.clip(dens * 0.9, 0, 1) * edge
    l = lit(blur(height * 0.9 + dens * 0.4, 1), 7.0)
    rgb = ramp(l, [(0.0, (142, 150, 172)), (0.45, (210, 214, 224)), (1.0, (255, 250, 238))])
    return rgba(rgb, a * (0.94 - 0.12 * t))


def gen_smoke():
    for i in range(8):
        save(puff(64, 11, i / 7.0), os.path.join(PART, "smoke_%d.png" % i))
    for i in range(6):
        save(puff(64, 53, i / 5.0, grain=0.22, hard=1.3), os.path.join(PART, "dust_%d.png" % i))
    for i in range(4):
        save(puff(64, 91, i / 3.0 * 0.8, soft=True), os.path.join(PART, "mist_%d.png" % i))


# ---------------------------------------------------------------- fire

def flame(n, seed, t, stops, width=0.5):
    x, y01 = grid(n)
    y = 1.0 - (y01 + 1) / 2                    # 0 at the bottom, 1 at the tip
    k = 1.0 - 0.45 * t
    sway = (noise(n, 4, seed + int(t * 40)) - 0.5) * 0.9 * y
    sway += math.sin(t * 5.0 + seed) * 0.12 * y
    w = (np.sin(np.clip(y * 3.0 + 0.45, 0, 3.14159)) * 0.55 + (1.0 - y) ** 0.6 * 0.45) * width * k + 0.05
    dist = np.abs(x - sway) / np.maximum(w, 0.02)
    body = np.clip(1.0 - dist, 0, 1) * (1.0 - y ** 2.2)
    lick = fbm(n, seed + 5 + int(t * 9), 4, 3)
    i = np.clip(body * (0.55 + 0.9 * lick) * 1.25, 0, 1) * (1.0 - 0.5 * t)
    i *= 1.0 - smooth(0.82, 1.0, np.sqrt(x * x + (y01) ** 2))
    rgb = ramp(i, stops)
    return rgba(rgb, smooth(0.04, 0.4, i))


FIRE = [(0.0, (120, 18, 8)), (0.25, (222, 70, 12)), (0.5, (255, 140, 30)), (0.75, (255, 208, 84)), (1.0, (255, 246, 214))]
JET = [(0.0, (190, 70, 16)), (0.3, (255, 150, 50)), (0.6, (255, 220, 170)), (0.85, (214, 232, 255)), (1.0, (240, 248, 255))]


def fireball(n, seed, t):
    x, y = grid(n)
    wx = (fbm(n, seed + 100, 2, 2) - 0.5) * 0.3
    wy = (fbm(n, seed + 200, 2, 2) - 0.5) * 0.3
    r = np.sqrt((x + wx) ** 2 + (y + wy) ** 2)
    b = fbm(n, seed, 4, 4)
    d = (1.0 - smooth(0.1, 0.95, r)) * (0.5 + 0.9 * b)
    h = np.clip(d * 1.5, 0, 1)
    heat = np.clip(h * (1.15 - 0.95 * t), 0, 1)
    rgb = ramp(heat, [(0.0, (30, 12, 8)), (0.2, (150, 30, 8)), (0.45, (240, 90, 16)), (0.7, (255, 170, 50)), (1.0, (255, 244, 200))])
    edge = 1.0 - smooth(0.78, 1.0, np.sqrt(x * x + y * y))
    a = np.clip(h * 1.6, 0, 1) * edge * (1.0 - 0.7 * smooth(0.55, 1.0, np.array(t)))
    return rgba(rgb, a)


def gen_fire():
    for i in range(8):
        save(flame(32, 21, i / 7.0, FIRE), os.path.join(PART, "flame_%d.png" % i))
    for i in range(4):
        save(flame(32, 33, i / 3.0, JET, width=0.62), os.path.join(PART, "jet_%d.png" % i))
    for i in range(8):
        save(fireball(64, 41, i / 7.0), os.path.join(PART, "fireball_%d.png" % i))
    # flash: hot core, soft halo and a four-point star
    n = 32
    x, y = grid(n)
    r = np.sqrt(x * x + y * y)
    core = np.exp(-(r / 0.22) ** 2)
    halo = np.exp(-(r / 0.55) ** 2) * 0.55
    star = (np.exp(-(x / 0.05) ** 2) * np.exp(-(y / 0.95) ** 2) + np.exp(-(y / 0.05) ** 2) * np.exp(-(x / 0.95) ** 2)) * 0.6
    i = np.clip(core + halo + star, 0, 1) * (1.0 - smooth(0.85, 1.0, r))
    save(rgba(ramp(i, [(0.0, (255, 150, 60)), (0.5, (255, 214, 140)), (1.0, (255, 250, 236))]), np.clip(i * 1.2, 0, 1)), os.path.join(PART, "flash_0.png"))
    # spark: a comet, head on the right, its tail drawn out to the left
    n = 16
    c = (np.arange(n) + 0.5) / n
    u, v = np.meshgrid(c, c)
    along = u
    across = (v - 0.5) * 2
    width = 0.1 + 0.5 * along ** 1.5
    i = np.exp(-(across / width) ** 2 * 1.6) * along ** 1.4
    head = np.exp((-((u - 0.82) ** 2) * 60) - (across ** 2) * 6)
    i = np.clip(i * 0.8 + head, 0, 1) * (1.0 - smooth(0.9, 1.0, u))
    save(rgba(ramp(i, [(0.0, (255, 110, 30)), (0.4, (255, 190, 90)), (0.8, (255, 240, 190)), (1.0, (255, 252, 244))]), np.clip(i * 1.4, 0, 1)), os.path.join(PART, "spark_0.png"))


# ---------------------------------------------------------------- droplets, mud, shards

def gen_small():
    # droplets: a bead of water with a glint at the upper left and a bright rim at the lower right
    for k in range(2):
        n = 8
        x, y = grid(n)
        sq = 1.0 + 0.25 * k
        r = np.sqrt(x * x + (y / sq) ** 2)
        a = 1.0 - smooth(0.7, 1.0, r)
        glint = np.exp(-(((x + 0.35) ** 2 + (y + 0.4) ** 2) * 14))
        rim = smooth(0.4, 0.85, r) * np.clip(x * 0.6 + y * 0.6 + 0.4, 0, 1)
        v = np.clip(0.62 + glint * 0.5 + rim * 0.3, 0, 1)
        rgb = np.dstack([v * 0.9, v * 0.96, v])
        save(rgba(rgb, a * (0.55 + 0.45 * np.clip(glint + rim, 0, 1))), os.path.join(PART, "droplet_%d.png" % k))
    # clods: lumpy chunks of earth, lit from the upper left, grey so that the ground colour tints them
    for k in range(4):
        n = 16
        x, y = grid(n)
        ang = np.arctan2(y, x)
        rs = np.random.RandomState(70 + k)
        wob = sum(rs.rand() * 0.18 * np.cos(ang * f + rs.rand() * 6.28) for f in (2, 3, 5))
        rad = 0.62 + wob
        r = np.sqrt(x * x + y * y)
        inside = (r < rad).astype(np.float32)
        height = np.clip(1.0 - r / rad, 0, 1) ** 0.6 + (noise(n, 4, 80 + k) - 0.5) * 0.4
        l = lit(blur(height, 1), 5.0)
        grain = (noise(n, 8, 90 + k) - 0.5) * 0.22
        v = np.clip(0.55 + l * 0.5 + grain, 0, 1) * (1.0 - 0.25 * smooth(0.5, 1.0, r / rad))
        rgb = np.dstack([v * 0.95, v, v * 1.04])
        save(rgba(rgb, inside), os.path.join(PART, "clod_%d.png" % k))


def poly_mask(n, pts, ss=4):
    im = Image.new("L", (n * ss, n * ss), 0)
    from PIL import ImageDraw
    ImageDraw.Draw(im).polygon([(px * ss, py * ss) for px, py in pts], fill=255)
    return np.asarray(im.resize((n, n), Image.BOX), np.float32) / 255.0


def gen_shards():
    n = 16
    rs = np.random.RandomState(1987)
    yy, xx = np.mgrid[0:n, 0:n]
    for k in range(4):
        corners = 4 + k % 2
        start = rs.rand() * 6.28
        pts = []
        for c in range(corners):
            a = start + 6.28318 * c / corners + (rs.rand() - 0.5) * 0.7
            r = n * (0.28 + 0.2 * rs.rand())
            pts.append((n / 2 + math.cos(a) * r, n / 2 + math.sin(a) * r * 0.8))
        m = poly_mask(n, pts)
        # a bent chip: bright upper-left facet, darker lower-right, light edge on the lit side
        cx = sum(p[0] for p in pts) / corners
        cy = sum(p[1] for p in pts) / corners
        facet = ((xx - cx) * LIGHT[0] + (yy - cy) * LIGHT[1]) / n * -3.0
        v = np.clip(0.78 + facet * 0.5, 0.45, 1.0) + (noise(n, 4, 120 + k) - 0.5) * 0.1
        edge = np.clip(m - np.minimum.reduce([np.roll(m, 1, 0), np.roll(m, 1, 1)]), 0, 1)
        v = np.clip(v + edge * 0.18, 0, 1)
        save(rgba(np.dstack([v, v, v * 1.03]), (m > 0.4).astype(np.float32)), os.path.join(PART, "shard_%d.png" % k))
    # glass: thin translucent slivers with bright edges and a glint
    for k in range(4):
        pts = [(2 + rs.rand() * 2, 3 + rs.rand() * 3), (13 - rs.rand() * 3, 7 + rs.rand() * 3), (4 + rs.rand() * 5, 13 - rs.rand() * 2)]
        if k % 2:
            pts.append((8 + rs.rand() * 3, 1 + rs.rand() * 2))
        m = poly_mask(n, pts)
        inner = blur(blur(m, 1), 1)
        rim = np.clip(m - inner * 1.15, 0, 1) * 3.0
        glint = np.exp(-(((xx - 5.5 - k) ** 2) + ((yy - 6.0) ** 2)) / 3.0)
        a = np.clip(m * 0.5 + rim * 0.6 + glint * 0.5, 0, 1) * (m > 0.2)
        v = np.clip(0.78 + rim * 0.25 + glint * 0.3, 0, 1)
        save(rgba(np.dstack([v * 0.92, v * 0.98, v]), a), os.path.join(PART, "glass_%d.png" % k))


# ---------------------------------------------------------------- lamp glow, light pool, skid decal

def gen_effects():
    n = 64
    x, y = grid(n)
    r = np.sqrt(x * x + y * y)
    core = np.exp(-(r / 0.14) ** 2)
    halo = np.exp(-(r / 0.42) ** 2) * 0.55 + np.exp(-(r / 0.8) ** 2) * 0.22
    streak = (np.exp(-(y / 0.035) ** 2) * np.exp(-(np.abs(x) / 0.7) ** 2) + np.exp(-(x / 0.035) ** 2) * np.exp(-(np.abs(y) / 0.45) ** 2)) * 0.35
    i = np.clip(core + halo + streak, 0, 1) * (1.0 - smooth(0.35, 1.0, r)) ** 1.5
    save(rgba(np.dstack([i, i, i]), i), os.path.join(EFFECT, "glow.png"))

    # light pool: u across the road, v away from the car; narrow at the lamp, wide and faint far off
    x, y = grid(n)
    v = (y + 1) / 2
    spread = 0.25 + 0.75 * v
    across = np.abs(x) / spread
    i = np.exp(-(across ** 2) * 2.2) * (1.0 - smooth(0.0, 1.0, v)) ** 1.2 * smooth(0.0, 0.1, v)
    i += np.exp(-(across ** 2) * 6.0) * np.exp(-(v / 0.25) ** 2) * 0.4
    i = np.clip(i, 0, 1)
    save(rgba(np.dstack([i, i, i]), i), os.path.join(EFFECT, "light_pool.png"))

    # tyre track: u across the tyre, v along it (repeats); tread blocks and grooves, soft shoulders
    w, h = 32, 64
    c = (np.arange(w) + 0.5) / w * 2 - 1
    lv = (np.arange(h) + 0.5) / h
    u, vv = np.meshgrid(c, lv)
    shoulder = smooth(0.0, 0.2, 1.0 - np.abs(u))
    groove = np.exp(-(((np.abs(u) - 0.42) / 0.05) ** 2)) + np.exp(-((u / 0.05) ** 2))
    chevron = np.abs(((vv * 4.0 + np.abs(u) * 0.9) % 1.0) - 0.5)
    block = smooth(0.06, 0.14, chevron) * (np.abs(u) < 0.92)
    body = 0.78 + 0.22 * block - 0.3 * np.clip(groove, 0, 1)
    grain = noise(64, 16, 141)[:h, :w]
    a = np.clip(body * shoulder * (0.85 + 0.3 * grain), 0, 1)
    tone = 0.07 + 0.05 * grain
    save(rgba(np.dstack([tone, tone, tone * 1.15]), a), os.path.join(EFFECT, "skid.png"))

    # the same tread printed in blood: only the blocks print, unevenly, and the grooves stay clean
    blot = noise(64, 6, 173)[:h, :w]
    wet = smooth(0.25, 0.7, blot + 0.35 * grain)
    a = np.clip((0.25 + 0.75 * block) * (1.0 - np.clip(groove, 0, 1)) * shoulder * (0.35 + 0.65 * wet), 0, 1)
    red = 0.42 + 0.16 * blot
    save(rgba(np.dstack([red, red * 0.06, red * 0.05]), a), os.path.join(EFFECT, "blood_track.png"))

    # the same tread pressed into soft ground: white, to be tinted by what the ground is
    a = np.clip((0.5 + 0.5 * block) * shoulder * (0.7 + 0.3 * grain), 0, 1)
    one = np.ones_like(a)
    save(rgba(np.dstack([one, one, one]), a), os.path.join(EFFECT, "rut.png"))


def blot(n, seed, rad=0.6, wobble=0.16, ragged=0.22):
    """A ragged round stain: its cover (0..1) and how far in from its edge each point is (0 at the edge, 1 at the middle)."""
    x, y = grid(n)
    ang = np.arctan2(y, x)
    rs = np.random.RandomState(seed)
    wob = sum(rs.rand() * wobble * np.cos(ang * f + rs.rand() * 6.28) for f in (2, 3, 5, 7))
    edge = rad + wob + (fbm(n, seed + 1, 4, 3) - 0.5) * ragged
    r = np.sqrt(x * x + y * y)
    return smooth(0.0, 0.07, edge - r), np.clip((edge - r) / np.maximum(edge, 1e-3), 0, 1)


def gen_blood():
    # drops in flight: a dark bead, a little longer than wide, with a wet glint
    for k in range(4):
        n = 8
        x, y = grid(n)
        r = np.sqrt((x * (1.0 + 0.2 * (k % 2))) ** 2 + (y / (1.0 + 0.15 * k)) ** 2)
        a = 1.0 - smooth(0.6, 0.95, r)
        glint = np.exp(-(((x + 0.3) ** 2 + (y + 0.35) ** 2) * 16))
        v = 0.42 + 0.1 * (1.0 - r) + glint * 0.35
        save(rgba(np.dstack([v, v * 0.05 + glint * 0.12, v * 0.04 + glint * 0.1]), a), os.path.join(PART, "blood_%d.png" % k))

    # where a drop lands: four spots on one sheet, each a small stain with a few specks thrown out round it
    cell = 32
    sheet = np.zeros((cell * 2, cell * 2, 4), np.float32)
    for k in range(4):
        cover, depth = blot(cell, 300 + k * 7, 0.34 + 0.05 * (k % 2), 0.1, 0.25)
        x, y = grid(cell)
        rs = np.random.RandomState(340 + k)
        for _ in range(5 + k):
            ang, out, size = rs.rand() * 6.28, 0.5 + rs.rand() * 0.4, 0.04 + rs.rand() * 0.06
            speck = 1.0 - smooth(size * 0.6, size, np.sqrt((x - np.cos(ang) * out) ** 2 + (y - np.sin(ang) * out) ** 2))
            cover = np.maximum(cover, speck)
            depth = np.maximum(depth, speck * 0.5)
        v = 0.40 + 0.16 * depth
        spot = rgba(np.dstack([v, v * 0.05, v * 0.04]), cover * (0.82 + 0.18 * depth))
        sheet[(k // 2) * cell:(k // 2 + 1) * cell, (k % 2) * cell:(k % 2 + 1) * cell] = spot
    save(sheet, os.path.join(EFFECT, "blood_spot.png"))

    # a pool: thick and dark in the middle, a thin edge that has run out unevenly, and the sheen of something wet
    n = 128
    cover, depth = blot(n, 410, 0.72, 0.12, 0.3)
    thick = smooth(0.0, 0.35, depth)
    sheen = lit(blur(fbm(n, 420, 5, 3) * 0.6 + depth * 0.8, 2), 9.0)
    v = 0.52 - 0.2 * thick + 0.22 * smooth(0.72, 0.95, sheen) * thick
    rim = smooth(0.0, 0.08, depth) * (1.0 - smooth(0.08, 0.2, depth))
    v = v * (1.0 - 0.25 * rim)
    alpha = cover * (0.55 + 0.4 * thick)
    save(rgba(np.dstack([v, v * 0.05 + 0.02 * thick, v * 0.04 + 0.02 * thick]), alpha), os.path.join(EFFECT, "blood_pool.png"))


# ---------------------------------------------------------------- sprite lists

def gen_spill():
    """Fuel on the ground: a ragged, thin film with the rainbow sheen of petrol, and the block that lies flat."""
    n = 32
    cover, depth = blot(n, 311, rad=0.98, wobble=0.1, ragged=0.3)
    swirl = fbm(n, 317, 3, 3)
    hue = (swirl * 2.2 + depth * 0.8) % 1.0
    sheen = np.dstack([0.5 + 0.5 * np.cos(6.283 * (hue + k)) for k in (0.0, 0.33, 0.67)])
    base = np.array([0.24, 0.19, 0.08])
    rgb = base * (0.8 + 0.4 * depth[..., None]) + sheen * 0.22 * smooth(0.15, 0.6, depth)[..., None]
    alpha = cover * (0.45 + 0.3 * depth)
    block = os.path.join(ASSETS, "textures/block")
    os.makedirs(block, exist_ok=True)
    save(rgba(np.clip(rgb, 0, 1), alpha), os.path.join(block, "fuel_spill.png"))
    model = {"ambientocclusion": False, "textures": {"particle": "golfgti:block/fuel_spill", "film": "golfgti:block/fuel_spill"},
             "elements": [{"from": [0, 0.25, 0], "to": [16, 0.25, 16], "shade": False,
                           "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#film"}, "down": {"uv": [0, 0, 16, 16], "texture": "#film"}}}]}
    for path, data in ((os.path.join(ASSETS, "models/block/fuel_spill.json"), model),
                       (os.path.join(ASSETS, "blockstates/fuel_spill.json"),
                        {"variants": {"": [{"model": "golfgti:block/fuel_spill", "y": r} for r in (0, 90, 180, 270)]}})):
        with open(path, "w") as f:
            json.dump(data, f, indent=2)
            f.write("\n")


def gen_json():
    os.makedirs(PJSON, exist_ok=True)
    sets = {
        "blood": ["blood_%d" % i for i in range(4)],
        "exhaust": ["smoke_%d" % i for i in range(8)],
        "tire_smoke": ["smoke_%d" % i for i in range(8)],
        "smoke_dark": ["smoke_%d" % i for i in range(8)],
        "steam": ["smoke_%d" % i for i in range(8)],
        "dust": ["dust_%d" % i for i in range(6)],
        "mist": ["mist_%d" % i for i in range(4)],
        "droplet": ["droplet_%d" % i for i in range(2)],
        "mud": ["clod_%d" % i for i in range(4)],
        "flame": ["flame_%d" % i for i in range(8)],
        "backfire": ["jet_%d" % i for i in range(4)],
        "fireball": ["fireball_%d" % i for i in range(8)],
        "flash": ["flash_0"],
        "spark": ["spark_0"],
        "shard": ["shard_%d" % i for i in range(4)],
        "glass": ["glass_%d" % i for i in range(4)],
    }
    for name, frames in sets.items():
        with open(os.path.join(PJSON, name + ".json"), "w") as f:
            json.dump({"textures": ["golfgti:" + s for s in frames]}, f, indent=2)
            f.write("\n")


def main():
    gen_smoke()
    gen_fire()
    gen_small()
    gen_shards()
    gen_effects()
    gen_blood()
    gen_spill()
    gen_json()
    print("wrote particle and effect textures")


if __name__ == "__main__":
    main()
