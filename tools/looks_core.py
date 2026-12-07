"""Shared by gen_looks.py: a texture sheet packed from named material patches, a box-model builder that cuts each face's UV from
the patch of its material, the materials of the car (chrome, black rubber, webbing, vinyl, cable, cassette plastic ...), helpers for
rings and cylinders made of boxes (the game turns an element by 0, 22.5 or 45 degrees only), and a small software renderer that
shows a model the way the item or block would stand, for checking by eye.

Models are drawn in the cell 0..16 and faces the viewer on +z (south), like a sprite; thin things are extruded along z.
"""
import json
import math
import os

import numpy as np
from PIL import Image

K = 2  # sheet pixels to one model unit
SIDES = ("north", "south", "east", "west", "up", "down")
ASSETS = "src/main/resources/assets/golfgti"


def noise(x, y, seed):
    """A number from 0 to 1 for each pixel, the same on every machine."""
    h = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def clamp(v):
    return int(max(0, min(255, round(v))))


def lerp(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def lit(c, d):
    return tuple(clamp(v + d) for v in c)


# ---------------------------------------------------------------- materials: each paints a (h, w, 4) array

def put(a, x, y, c, d=0.0, alpha=255):
    if 0 <= x < a.shape[1] and 0 <= y < a.shape[0]:
        a[y, x] = [clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d), alpha]


def chrome(a, seed=1, ground=(142, 118, 96)):
    """Plated metal as the car's bumpers and mirrors show it: pale sky above a dark horizon, warm ground below, a hard highlight."""
    h, w = a.shape[:2]
    for y in range(h):
        t = y / max(1, h - 1)
        if t < 0.46:
            c = lerp((214, 224, 238), (118, 146, 184), t / 0.46)
        elif t < 0.56:
            c = lerp((40, 46, 58), (70, 76, 88), (t - 0.46) / 0.1)
        else:
            c = lerp(ground, (206, 192, 176), (t - 0.56) / 0.44)
        for x in range(w):
            d = (noise(x, y, seed) - 0.5) * 7 + (26 if x == max(1, w // 4) and t < 0.5 else 0) - (22 if x >= w - 1 else 0)
            put(a, x, y, c, d)


def steel(a, base=(150, 156, 166), seed=2, vertical=False):
    """Plain steel with fine brushing."""
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            n = noise(x if vertical else 0, y if not vertical else 0, seed)
            put(a, x, y, base, (n - 0.5) * 22 + (noise(x, y, seed + 9) - 0.5) * 6 + (12 if (y if vertical else x) == 1 else 0) - (14 if (y if vertical else x) >= (h if not vertical else w) - 1 else 0))


def dark_steel(a, seed=3):
    steel(a, (84, 90, 100), seed)


def rubber(a, seed=4, base=(30, 30, 34)):
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            n = noise(x, y, seed)
            put(a, x, y, base, (n - 0.5) * 9 + (8 if n > 0.93 else 0))


def tread(a, seed=5):
    """Tyre rubber: a sidewall seen edge on, with the blocks of the tread cut across it."""
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            groove = (x % 5 in (0, 1)) != ((y // 4) % 2 == 1)
            n = noise(x, y, seed)
            put(a, x, y, (26, 26, 30) if groove else (44, 44, 50), (n - 0.5) * 8 - (10 if y == h - 1 else 0))


def web(a, base=(46, 48, 56), vertical=False, stripe=None, seed=6, stitch=(168, 168, 160)):
    """Seat-belt webbing: a fine twill, darker edges, a line of stitching down each side, optionally a coloured stripe."""
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            u, v = (y, x) if vertical else (x, y)  # u along the strap, v across it
            width = w if vertical else h
            tw = 9 if (u + v) % 4 == 0 else (-5 if (u + v) % 4 == 2 else 0)
            c = base
            if stripe and abs(v - width / 2 + 0.5) < max(1.0, width * 0.14):
                c = stripe
            d = tw + (noise(x, y, seed) - 0.5) * 8
            if v in (0, width - 1):
                d -= 16
            put(a, x, y, c, d)
            if width >= 6 and v in (2, width - 3) and u % 3 != 2:
                put(a, x, y, stitch, -20 + (noise(x, y, seed + 1) - 0.5) * 10)


def vinyl(a, base=(38, 36, 42), seed=7, stitch=None, grain=True):
    """Upholstery vinyl: a grain of tiny pits, a soft sheen across the top, an optional line of contrast stitching."""
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            n = noise(x, y, seed)
            d = (n - 0.5) * 9 - (9 if grain and n < 0.14 else 0) + (10 if y <= 1 else 0) - (12 if y >= h - 1 else 0)
            put(a, x, y, base, d)
    if stitch:
        for x in range(w):
            if x % 3 != 2:
                put(a, x, 2, stitch)
                put(a, x, h - 3, stitch)


def paint(a, base, seed=8):
    """Gloss paint: a lit upper edge, a darker belly, one hard white streak."""
    h, w = a.shape[:2]
    for y in range(h):
        t = y / max(1, h - 1)
        for x in range(w):
            d = 24 * (1 - t * 1.6) + (noise(x, y, seed) - 0.5) * 5 + (34 if y == 1 else 0) - (20 if y >= h - 1 else 0)
            put(a, x, y, base, d)


def plastic(a, base, seed=9, gloss=True):
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            d = (noise(x, y, seed) - 0.5) * 5 + (14 if gloss and (y == 1 or x == 1) else 0) - (14 if y >= h - 1 or x >= w - 1 else 0)
            put(a, x, y, base, d)


def cable(a, base, vertical=False, seed=10):
    """Insulated cable: round, so a lit stripe along its length and shade to both sides, and the ribs of the sleeve."""
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            u, v = (y, x) if vertical else (x, y)
            width = w if vertical else h
            t = (v + 0.5) / width
            d = 34 * math.exp(-((t - 0.3) / 0.16) ** 2) - 30 * max(0.0, t - 0.7) - 18 * max(0.0, 0.18 - t)
            d += (-8 if u % 4 == 0 else 0) + (noise(x, y, seed) - 0.5) * 4
            put(a, x, y, base, d)


def wax(a, base=(176, 28, 52), seed=11):
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            put(a, x, y, base, 22 * math.exp(-((x / max(1, w - 1) - 0.3) / 0.2) ** 2) - 14 * (x / max(1, w - 1)) + (noise(x, y, seed) - 0.5) * 4)


def flat(a, c, d=0.0, seed=12):
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            put(a, x, y, c, d + (noise(x, y, seed) - 0.5) * 3)


def paper(a, base=(232, 220, 190), seed=13, lines=None):
    h, w = a.shape[:2]
    for y in range(h):
        for x in range(w):
            put(a, x, y, base, (noise(x, y, seed) - 0.5) * 8 - (16 if x == w - 1 or y == h - 1 else 0))
    if lines:
        for y in range(3, h - 2, 3):
            for x in range(2, w - 2):
                put(a, x, y, lines, 0)


# ---------------------------------------------------------------- the sheet

class Sheet:
    """A texture packed row by row from patches; each patch is named, painted by a function, and kept as a (x, y, w, h)."""

    def __init__(self, size=64):
        self.size = size
        self.img = np.zeros((size, size, 4), dtype=np.uint8)
        self.slots = {}
        self.x = self.y = self.row = 0

    def add(self, name, w, h, fn, *args, **kw):
        if self.x + w > self.size:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        assert self.y + h <= self.size, "sheet full at " + name
        sub = np.zeros((h, w, 4), dtype=np.uint8)
        fn(sub, *args, **kw)
        self.img[self.y:self.y + h, self.x:self.x + w] = sub
        self.slots[name] = (self.x, self.y, w, h)
        self.x += w
        self.row = max(self.row, h)

    def patch(self, name):
        return self.slots[name]


class Model:
    """Boxes of a model with the UV of each face cut from the sheet patch named for it, at K pixels to the unit."""

    def __init__(self, sheet):
        self.sheet = sheet
        self.elements = []

    def uv(self, name, fw, fh):
        if name.startswith("="):
            px, py, pw, ph = self.sheet.patch(name[1:])
            return [px, py, px + pw, py + ph]
        px, py, pw, ph = self.sheet.patch(name)
        cw = max(1, min(pw, round(fw * K)))
        ch = max(1, min(ph, round(fh * K)))
        return [px, py, px + cw, py + ch]

    def box(self, a, b, mat, faces=None, rot=None, skip=()):
        """A box from a to b. mat names the patch for every face, faces = {side: patch} overrides some; rot = (axis, angle, origin)."""
        a, b = [float(v) for v in a], [float(v) for v in b]
        d = [b[i] - a[i] for i in range(3)]
        sizes = {"north": (d[0], d[1]), "south": (d[0], d[1]), "east": (d[2], d[1]), "west": (d[2], d[1]), "up": (d[0], d[2]), "down": (d[0], d[2])}
        out = {}
        for side in SIDES:
            if side in skip:
                continue
            name = (faces or {}).get(side, mat)
            if name is None:
                continue
            out[side] = {"uv": self.uv(name, *sizes[side]), "texture": "#0"}
        el = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": out}
        if rot:
            assert abs(rot[1]) in (0, 22.5, 45), rot
            el["rotation"] = {"origin": [round(v, 3) for v in rot[2]], "axis": rot[0], "angle": rot[1]}
        self.elements.append(el)
        return el

    def bar(self, p, q, thick, mat, faces=None, depth=None):
        """A bar between points p and q in the plane of the view (x, y), turned by 0 or 45 degrees to follow them, z from p[2]."""
        (x0, y0), (x1, y1) = p[:2], q[:2]
        z0 = p[2] if len(p) > 2 else 8 - thick / 2
        z1 = z0 + (depth if depth is not None else thick)
        dx, dy = x1 - x0, y1 - y0
        length = math.hypot(dx, dy)
        cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
        if abs(dy) < 1e-6 or abs(dx) < 1e-6:
            self.box((min(x0, x1) - (thick / 2 if abs(dx) < 1e-6 else 0), min(y0, y1) - (thick / 2 if abs(dy) < 1e-6 else 0), z0),
                     (max(x0, x1) + (thick / 2 if abs(dx) < 1e-6 else 0), max(y0, y1) + (thick / 2 if abs(dy) < 1e-6 else 0), z1), mat, faces)
        else:
            assert abs(abs(dx) - abs(dy)) < 1e-6, "bars lean at 45 degrees only"
            ang = 45 if dx * dy > 0 else -45
            self.box((cx - length / 2, cy - thick / 2, z0), (cx + length / 2, cy + thick / 2, z1), mat, faces, rot=("z", ang, (cx, cy, (z0 + z1) / 2)))

    def ring(self, cx, cy, r, thick, mat, z0=None, depth=None, faces=None, plane="z"):
        """An octagon ring of bars. plane z: in the plane of the view, thick wide, depth deep; plane y: lying flat, depth tall."""
        depth = depth if depth is not None else thick
        edge = 2 * r * math.tan(math.pi / 8) + thick * 0.35
        for k in range(8):
            th = k * math.pi / 4
            px, py = cx + r * math.cos(th), cy + r * math.sin(th)
            quarter = k % 2 == 0
            if plane == "z":
                zz = z0 if z0 is not None else 8 - depth / 2
                if quarter:
                    horiz = k in (2, 6)
                    ex, ey = (edge, thick) if horiz else (thick, edge)
                    self.box((px - ex / 2, py - ey / 2, zz), (px + ex / 2, py + ey / 2, zz + depth), mat, faces)
                else:
                    ang = 45 if k in (1, 5) else -45
                    ang = -ang
                    self.box((px - edge / 2, py - thick / 2, zz), (px + edge / 2, py + thick / 2, zz + depth), mat, faces, rot=("z", ang, (px, py, zz + depth / 2)))
            else:
                yy = z0 if z0 is not None else cy
                pz = cy + r * math.sin(th)
                if quarter:
                    horiz = k in (2, 6)
                    ex, ez = (edge, thick) if horiz else (thick, edge)
                    self.box((px - ex / 2, yy, pz - ez / 2), (px + ex / 2, yy + depth, pz + ez / 2), mat, faces)
                else:
                    ang = 45 if k in (1, 5) else -45
                    self.box((px - edge / 2, yy, pz - thick / 2), (px + edge / 2, yy + depth, pz + thick / 2), mat, faces, rot=("y", ang, (px, yy, pz)))

    def ball(self, cx, cy, cz, r, mat, faces=None):
        """A rounded lump from a cube and two more turned 45 degrees about different axes."""
        s = r / math.sqrt(2) * 1.18
        for axis in ("y", "x", "z"):
            ang = 0 if axis == "z" else 45
            self.box((cx - s, cy - s, cz - s), (cx + s, cy + s, cz + s), mat, faces, rot=(axis, ang, (cx, cy, cz)) if ang else None)


def display(kind="item", scale=1.0, gui=(15, -35, 0), hold=(0, 0, 0), lift=0.0):
    """Display transforms like the game's generated items, a little turned in the GUI so the depth shows."""
    s = lambda v: [v * scale] * 3
    return {
        "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 2.5 + lift, 1], "scale": s(0.65)},
        "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 2.5 + lift, 1], "scale": s(0.65)},
        "firstperson_righthand": {"rotation": [hold[0], -90 + hold[1], 25 + hold[2]], "translation": [1.13, 3.2 + lift, 1.13], "scale": s(0.68)},
        "firstperson_lefthand": {"rotation": [hold[0], 90 - hold[1], -25 - hold[2]], "translation": [1.13, 3.2 + lift, 1.13], "scale": s(0.68)},
        "gui": {"rotation": list(gui), "translation": [0, 0, 0], "scale": s(0.95)},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": s(0.5)},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": s(1.0)},
    }


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


def save_model(name, sheet, model, kind="item", disp=None, tex=None, parent=None, overrides=None):
    """Writes the sheet to textures/<kind>/<tex>.png and the model json to models/<kind>/<name>.json."""
    tex = tex or name
    path = os.path.join(ASSETS, "textures", kind, tex + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(sheet.img, "RGBA").save(path)
    ref = "golfgti:%s/%s" % (kind, tex)
    data = {"credit": "tools/gen_looks.py", "texture_size": [sheet.size, sheet.size], "textures": {"0": ref, "particle": ref}}
    if parent:
        data["parent"] = parent
    if disp:
        data["display"] = disp
    data["elements"] = model.elements
    if overrides:
        data["overrides"] = [{"predicate": pred, "model": "golfgti:item/" + target} for pred, target in overrides]
    write_json(os.path.join(ASSETS, "models", kind, name + ".json"), data)


# ---------------------------------------------------------------- a small renderer, for looking at a model

def _rot(p, axis, ang, o):
    x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
    c, s = math.cos(math.radians(ang)), math.sin(math.radians(ang))
    if axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    elif axis == "x":
        y, z = y * c - z * s, y * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + o[0], y + o[1], z + o[2])


def _face_corners(f, t, side):
    """Four corners in the order the game walks the texture: top-left, bottom-left, bottom-right, top-right of the face as seen."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    return {
        "north": [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)],
        "south": [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
        "west": [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
        "east": [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)],
        "up": [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)],
        "down": [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)],
    }[side]


def render(path, size=384, view=(25, 30), model_json=None, sheet_img=None, bg=(60, 64, 72), pitch_first=False):
    """Draws the model with a painter's z-buffer, textured, lit by face direction; view = (pitch, yaw) in degrees, yaw 0 = from +z."""
    data = model_json
    img = sheet_img
    ts = data["texture_size"][0]
    out = np.zeros((size, size, 3), dtype=np.float32)
    out[:] = bg
    zbuf = np.full((size, size), -1e9, dtype=np.float32)
    pitch, yaw = view
    scale = size / 26.0

    def project(p):
        x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
        c, s = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
        x, z = x * c - z * s, x * s + z * c
        c, s = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
        y, z = y * c - z * s, y * s + z * c
        return (size / 2 + x * scale, size / 2 - y * scale, z)

    shade = {"up": 1.0, "south": 0.86, "north": 0.86, "east": 0.72, "west": 0.72, "down": 0.55}
    for el in data["elements"]:
        for side, face in el["faces"].items():
            corners = _face_corners(el["from"], el["to"], side)
            if "rotation" in el:
                r = el["rotation"]
                corners = [_rot(c, r["axis"], r["angle"], r["origin"]) for c in corners]
            pts = [project(c) for c in corners]
            u0, v0, u1, v1 = face["uv"]
            uvs = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]
            for tri in ((0, 1, 2), (0, 2, 3)):
                (ax, ay, az), (bx, by, bz), (cx, cy, cz) = [pts[i] for i in tri]
                den = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
                if abs(den) < 1e-9:
                    continue
                xs = [ax, bx, cx]
                ys = [ay, by, cy]
                for py in range(max(0, int(min(ys))), min(size, int(max(ys)) + 1)):
                    for px in range(max(0, int(min(xs))), min(size, int(max(xs)) + 1)):
                        w0 = ((by - cy) * (px + .5 - cx) + (cx - bx) * (py + .5 - cy)) / den
                        w1 = ((cy - ay) * (px + .5 - cx) + (ax - cx) * (py + .5 - cy)) / den
                        w2 = 1 - w0 - w1
                        if w0 < -0.001 or w1 < -0.001 or w2 < -0.001:
                            continue
                        z = w0 * az + w1 * bz + w2 * cz
                        if z <= zbuf[py, px] - 1e-4:
                            continue
                        ta, tb, tc = [uvs[i] for i in tri]
                        u = w0 * ta[0] + w1 * tb[0] + w2 * tc[0]
                        v = w0 * ta[1] + w1 * tb[1] + w2 * tc[1]
                        tx = min(ts - 1, max(0, int(u)))
                        ty = min(ts - 1, max(0, int(v)))
                        px4 = img[ty, tx]
                        if px4[3] < 128:
                            continue
                        zbuf[py, px] = z
                        out[py, px] = px4[:3] * shade[side]
    Image.fromarray(np.clip(out, 0, 255).astype(np.uint8)).save(path)


def preview(name, kind="item", views=((0, 0), (20, -35)), outdir="/tmp/looks-previews", scale=1):
    """Renders models/<kind>/<name>.json from two sides, beside its flat sheet, into one png."""
    with open(os.path.join(ASSETS, "models", kind, name + ".json"), encoding="utf-8") as f:
        data = json.load(f)
    sheet = np.array(Image.open(os.path.join(ASSETS, "textures", kind, data["textures"]["0"].split("/")[-1] + ".png")).convert("RGBA"))
    os.makedirs(outdir, exist_ok=True)
    tiles = []
    for i, v in enumerate(views):
        p = os.path.join(outdir, "_tmp%d.png" % i)
        render(p, view=v, model_json=data, sheet_img=sheet)
        tiles.append(Image.open(p))
    sheet_big = Image.fromarray(sheet, "RGBA").resize((384, 384), Image.NEAREST).convert("RGB")
    canvas = Image.new("RGB", (384 * (len(tiles) + 1), 384))
    for i, t in enumerate(tiles + [sheet_big]):
        canvas.paste(t, (384 * i, 0))
    canvas.save(os.path.join(outdir, name + ".png"))
    for i in range(len(views)):
        os.remove(os.path.join(outdir, "_tmp%d.png" % i))
