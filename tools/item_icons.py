"""32x32 item icons for the workshop and garage items, drawn with the shared pixel-art toolkit."""
import math

import numpy as np

from pixelart import (erode as erode_, INK, Sprite, WHITE, cyl, ellipse_mask, hexc, line_mask, lin, mix, poly_mask, ramp, rect_mask,
                      shift, sphere, tone)

S = 32

STEEL = ramp((150, 156, 168), 5)
DARKSTEEL = ramp((84, 90, 104), 5)
RUBBER = ramp((60, 66, 80), 5)
RED = ramp((196, 40, 36), 5)
BLACKP = ramp((44, 48, 60), 5)
BRASS = ramp((200, 160, 60), 5)


def car_key():
    sp = Sprite()
    X, Y = sp.X, sp.Y
    blade = poly_mask(S, S, [(15, 19), (19, 15), (30, 26), (30, 30), (26, 30)])
    sp.fill(blade, STEEL, 0.78 - np.clip((X - Y + 4) / 8.0, 0, 1) * 0.3 + (Y - X < 0) * 0.12)
    sp.paint(line_mask(S, S, [(20, 17), (29, 26)], 1) & blade, STEEL[1])
    sp.paint(line_mask(S, S, [(20, 16), (29, 25)], 1) & blade, STEEL[4])
    cuts = np.zeros_like(blade)
    for (x0, x1, d) in ((18, 19, 2), (21, 22, 3), (24, 25, 2)):
        for x in range(x0, x1 + 1):
            for y in range(x + 4 - d + 1, x + 6):
                if 0 <= y < S:
                    cuts[y, x] = True
    sp.a[blade & cuts] = 0
    collar = poly_mask(S, S, [(12, 15), (17, 11), (21, 16), (16, 21)])
    sp.fill(collar, BRASS, lin(sp, 13, 12, 21, 19) * 0.9 + 0.05)
    sp.paint(collar & (X + Y > 33), BRASS[1])
    plastic = ramp((70, 78, 102), 6)
    fob = rect_mask(S, S, (1, 1, 19, 19), 8)
    sp.fill(fob, plastic, 0.42 + 0.0 * X)
    bevel = fob & ~erode_(fob)
    sp.paint(bevel & (X + Y < 21), plastic[4])
    sp.paint(bevel & (X + Y >= 21), plastic[0])
    face = erode_(fob)
    sp.paint(face & ~erode_(face) & (X + Y > 21), plastic[1])
    sp.paint(face & ~erode_(face) & (X + Y <= 21), plastic[3])
    sp.fill(erode_(face), plastic, 0.46 - 0.18 * np.clip((X + Y - 14) / 20.0, 0, 1))
    # chrome trim ring
    sp.paint(ellipse_mask(S, S, (3, 3, 6, 6)), (20, 22, 28))
    sp.paint(ellipse_mask(S, S, (3, 3, 6, 6)) & (X + Y < 9), (46, 50, 64))
    sp.paint(ellipse_mask(S, S, (4, 4, 5, 5)), (10, 11, 14))
    btn = ellipse_mask(S, S, (6, 7, 15, 16))
    sp.fill(btn, STEEL, sphere(sp, 10.5, 11.5, 5.2) * 0.9 + 0.1)
    inner = ellipse_mask(S, S, (8, 9, 13, 14))
    sp.fill(inner, plastic, 0.2 + 0.25 * (X + Y < 21))
    sp.rect(9, 12, 12, 13, STEEL[3])
    sp.px(10, 11, STEEL[3]); sp.px(11, 11, STEEL[3])
    sp.rect(13, 3, 15, 4, (214, 54, 48)); sp.px(13, 3, (255, 160, 130))
    sp.rect(15, 5, 17, 6, (56, 124, 224)); sp.px(15, 5, (160, 208, 255))
    for (x, y, c) in ((3, 9, 5), (3, 10, 5), (3, 11, 4), (3, 12, 4), (4, 13, 3), (5, 14, 3)):
        sp.px(x, y, plastic[c])
    sp.outline()
    return sp


def _bar(sp, p0, p1, w, rmp, caps=True):
    m = line_mask(S, S, [p0, p1], w)
    sp.fill(m, rmp, cyl(sp, p0, p1, w))
    return m


def jack():
    sp = Sprite()
    # base plate
    base = rect_mask(S, S, (3, 26, 28, 29), 1)
    sp.fill(base, DARKSTEEL, np.clip((29 - sp.Y) / 4.0, 0, 1) * 0.6 + 0.3 - (sp.X > 22) * 0.1)
    sp.hline(4, 27, 26, DARKSTEEL[4])
    for x in (6, 25):
        sp.px(x, 28, DARKSTEEL[0])
    # saddle on top with grooves
    saddle = rect_mask(S, S, (9, 3, 22, 6), 1)
    sp.fill(saddle, STEEL, np.clip((7 - sp.Y) / 4.0, 0, 1) * 0.35 + 0.55)
    for x in range(10, 22, 2):
        sp.px(x, 3, STEEL[1])
    sp.hline(10, 21, 6, STEEL[1])
    # lower and upper arm pairs (back pair darker)
    L, R, T, B = (5, 16), (26, 16), (15, 7), (15, 25)
    for (a, b) in ((T, L), (T, R)):
        pass
    pivot_t, pivot_b = (15, 7), (15, 25)
    back = RED
    for p0, p1 in ((pivot_t, (26, 16)), (pivot_b, (5, 16))):
        m = line_mask(S, S, [p0, p1], 4)
        sp.fill(m, [tone((150, 28, 30), f) for f in (-0.8, -0.4, 0, 0.3, 0.6)], cyl(sp, p0, p1, 4))
    for p0, p1 in ((pivot_t, (5, 16)), (pivot_b, (26, 16))):
        m = line_mask(S, S, [p0, p1], 4)
        sp.fill(m, RED, cyl(sp, p0, p1, 4))
        edge = m & ~line_mask(S, S, [(p0[0] + 1, p0[1]), (p1[0] + 1, p1[1])], 4)
    # lattice holes in arms
    for (x, y) in ((10, 11), (20, 21), (10, 21), (20, 11)):
        pass
    # screw through the hinge points, with a crank handle on the right
    for x in range(6, 27):
        c = STEEL[3] if x % 2 == 0 else STEEL[1]
        sp.px(x, 16, c)
        sp.px(x, 17, STEEL[0] if x % 2 == 0 else STEEL[2])
    sp.rect(26, 15, 29, 18, STEEL[2])
    sp.hline(26, 29, 15, STEEL[4])
    # crank: handle bar down the right side, with a rubber grip
    sp.vline(29, 18, 23, STEEL[3]); sp.vline(30, 18, 23, STEEL[1])
    sp.rect(28, 22, 31, 25, BLACKP[2]); sp.rect(28, 22, 29, 25, BLACKP[3])
    # pivot bolts
    for (x, y) in (pivot_t, pivot_b, (5, 16), (26, 16)):
        m = ellipse_mask(S, S, (x - 1, y - 1, x + 1, y + 1))
        sp.fill(m, STEEL, sphere(sp, x, y, 2.0) * 0.9 + 0.1)
    sp.outline()
    return sp


def wheel_face(sp, cx, cy, R, tyre_rmp=None):
    """A front view of an alloy wheel with its tyre, drawn into sp."""
    tyre_rmp = tyre_rmp or RUBBER
    outer = ellipse_mask(S, S, (cx - R, cy - R, cx + R, cy + R))
    d = np.hypot(sp.X - cx + 0.0, sp.Y - cy + 0.0)
    ang = np.arctan2(sp.Y - cy, sp.X - cx)
    sp.fill(outer, tyre_rmp, np.clip(0.28 + 0.18 * (1 - np.abs(d - R * 0.82) / (R * 0.2)) +
                                     0.22 * np.clip(-(np.cos(ang + 2.4)), 0, 1), 0, 1), dither=0.2)
    tread = outer & (d > R - 1.8)
    seg = (np.floor((ang + np.pi) / (2 * np.pi) * 28) % 2 == 0)
    sp.fill(tread, tyre_rmp, np.where(seg, 0.1, 0.35))
    shoulder = outer & (d > R - 3.4) & (d <= R - 1.8)
    sp.fill(shoulder, tyre_rmp, 0.55 - 0.35 * np.clip(np.cos(ang + 2.4) * -1 + 0.2, 0, 1) * 0 + 0.0 + 0.2 * np.clip(-np.cos(ang + 2.4), 0, 1))
    # sidewall lettering ticks
    for k in range(10):
        a = math.radians(210 + k * 7)
        x = int(round(cx + math.cos(a) * (R * 0.80)))
        y = int(round(cy + math.sin(a) * (R * 0.80)))
        sp.px(x, y, tyre_rmp[3])
    rim_r = R * 0.64
    rim = ellipse_mask(S, S, (cx - rim_r, cy - rim_r, cx + rim_r, cy + rim_r))
    sp.fill(rim, ramp((30, 34, 44), 5), 0.15 + 0.2 * np.clip(d / rim_r, 0, 1))
    # brake disc glimpse
    disc = rim & (d > rim_r * 0.42) & (d < rim_r * 0.82)
    sp.fill(disc, DARKSTEEL, 0.25 + 0.25 * np.clip(-np.cos(ang + 2.4), 0, 1))
    # rim lip
    lip = rim & (d > rim_r - 1.6)
    sp.fill(lip, STEEL, 0.45 + 0.5 * np.clip(-np.cos(ang + 2.4), 0, 1) ** 0.8, dither=0.0)
    sp.paint(rim & (d > rim_r - 2.7) & (d <= rim_r - 1.6), DARKSTEEL[1])
    # five twin spokes
    for k in range(5):
        a = math.radians(-90 + k * 72)
        for off in (-0.16, 0.16):
            aa = a + off
            p0 = (cx + math.cos(aa) * 2.0, cy + math.sin(aa) * 2.0)
            p1 = (cx + math.cos(a + off * 1.6) * (rim_r - 1.2), cy + math.sin(a + off * 1.6) * (rim_r - 1.2))
            m = line_mask(S, S, [p0, p1], 2) & rim
            sp.fill(m, STEEL, cyl(sp, p0, p1, 2.4) * 0.8 + 0.12)
    hub = ellipse_mask(S, S, (cx - 3, cy - 3, cx + 3, cy + 3))
    sp.fill(hub, STEEL, sphere(sp, cx, cy, 3.6) * 0.9 + 0.1)
    sp.paint(ellipse_mask(S, S, (cx - 1, cy - 1, cx + 1, cy + 1)), (34, 80, 170))
    sp.px(cx - 1, cy - 1, (120, 170, 240))
    for k in range(5):
        a = math.radians(-54 + k * 72)
        sp.px(int(round(cx + math.cos(a) * 2.6 - 0.2)), int(round(cy + math.sin(a) * 2.6 - 0.2)), DARKSTEEL[0])
    return outer


def spare_wheel():
    sp = Sprite()
    wheel_face(sp, 15.5, 15.5, 14.0)
    sp.outline()
    return sp


def tyre_set():
    sp = Sprite()
    X, Y = sp.X, sp.Y
    tyre = ramp((74, 80, 98), 6)
    cx, rx, ey = 15.5, 13, 4
    centers = [6, 11, 16, 21]
    for k in range(3, -1, -1):
        yc = centers[k]
        bot = yc + 5
        lowedge = ellipse_mask(S, S, (cx - rx, bot - ey, cx + rx - 1, bot + ey))
        body = rect_mask(S, S, (cx - rx, yc, cx + rx - 1, bot)) | lowedge | ellipse_mask(S, S, (cx - rx, yc - ey, cx + rx - 1, yc + ey))
        u = (X - (cx - rx)) / (2 * rx)
        t = np.clip(0.66 - np.abs(u - 0.2) * 1.1 - (u > 0.65) * 0.12, 0.05, 1)
        sp.fill(body, tyre, t)
        phi = np.arcsin(np.clip((X - cx + 0.5) / rx, -1, 1))
        stripe = (np.floor((phi / np.pi + 0.5) * 12 + (k % 2) * 0.5) % 2 == 0)
        sp.fill(body & stripe & (Y > yc + 1) & ((Y <= bot) | lowedge), tyre, np.clip(t - 0.28, 0, 1))
        sp.fill(body & (Y == yc + 1), tyre, np.clip(t + 0.22, 0, 1))
        arc = lowedge & ~ellipse_mask(S, S, (cx - rx + 1, bot - ey, cx + rx - 2, bot + ey - 1)) & (Y >= bot)
        sp.paint(arc, tyre[0])
    yc = centers[0]
    top_e = ellipse_mask(S, S, (cx - rx, yc - ey, cx + rx - 1, yc + ey))
    sp.fill(top_e, tyre, np.clip(0.52 - ((X - cx) ** 2 / rx ** 2 + (Y - yc) ** 2 / ey ** 2) * 0.1 + 0.2 * (X < cx), 0.06, 1))
    ring_o = ellipse_mask(S, S, (cx - rx + 1, yc - ey + 1, cx + rx - 2, yc + ey - 1))
    sp.paint(top_e & ~ring_o & (Y < yc), tyre[3])
    sp.paint(top_e & ~ring_o & (Y < yc) & (X > cx + 3), tyre[2])
    hole = ellipse_mask(S, S, (cx - 6, yc - 2, cx + 5, yc + 2))
    sp.paint(hole, (12, 13, 18))
    sp.paint(hole & (Y <= yc) & (X > cx - 5) & (X < cx + 4), (28, 31, 42))
    bead = ellipse_mask(S, S, (cx - 8, yc - 3, cx + 7, yc + 3)) & ~ellipse_mask(S, S, (cx - 7, yc - 2, cx + 6, yc + 2))
    sp.paint(bead & (Y <= yc + 1), (122, 130, 152))
    sp.paint(bead & (Y <= yc) & (X < cx), (170, 178, 198))
    for x in range(6, 12, 2):
        sp.px(x, yc - 2, (140, 148, 170))
    sp.outline()
    return sp


def brake_pads():
    sp = Sprite()

    def pad(ox, oy, front):
        w, h = 20, 13
        plate = poly_mask(S, S, [(ox + 1, oy + 3), (ox + 4, oy + 1), (ox + 16, oy + 1), (ox + 19, oy + 3), (ox + 19, oy + h), (ox + 1, oy + h)])
        sp.fill(plate, STEEL, np.clip(0.75 - (sp.Y - oy) * 0.035, 0, 1) - (sp.X > ox + 15) * 0.08)
        # ears with slotted holes
        for ex in (ox - 1, ox + 19):
            ear = rect_mask(S, S, (ex, oy + 4, ex + 1, oy + 8))
            sp.fill(ear, STEEL, 0.55)
        sp.px(ox, oy + 6, DARKSTEEL[0]); sp.px(ox + 20, oy + 6, DARKSTEEL[0])
        # friction material
        fr = poly_mask(S, S, [(ox + 3, oy + 5), (ox + 5, oy + 3), (ox + 15, oy + 3), (ox + 17, oy + 5), (ox + 17, oy + h - 2), (ox + 3, oy + h - 2)])
        sp.fill(fr, ramp((84, 78, 82), 5), 0.4 - 0.28 * (sp.Y - oy - 3) / 8.0 + 0.1 * (sp.X < ox + 10), dither=0.0)
        rnd = np.random.RandomState(ox * 31 + oy)
        for _ in range(7):
            x = ox + rnd.randint(4, 17)
            y = oy + rnd.randint(4, h - 2)
            if fr[y, x]:
                sp.px(x, y, (150, 144, 150))
        # centre groove and chamfer highlight
        sp.vline(ox + 10, oy + 3, oy + h - 2, (38, 30, 28))
        sp.hline(ox + 5, ox + 15, oy + 3, (160, 156, 164))
        sp.hline(ox + 3, ox + 17, oy + h - 2, (44, 36, 34))
        # steel edge below the friction
        sp.hline(ox + 1, ox + 19, oy + h, DARKSTEEL[2])
        return plate

    pad(9, 2, False)
    pad(2, 15, True)
    sp.outline()
    return sp


def coolant():
    sp = Sprite()
    liquid = ramp((30, 168, 214), 5)
    plastic = ramp((214, 226, 238), 5)
    # handle
    h = rect_mask(S, S, (22, 8, 29, 20), 3)
    hh = rect_mask(S, S, (24, 11, 27, 17), 1)
    sp.fill(h & ~hh, plastic, 0.35 + 0.3 * (sp.X < 25))
    # body
    body = poly_mask(S, S, [(5, 12), (10, 9), (13, 7), (19, 7), (22, 9), (26, 12), (26, 29), (5, 29)]) & ~rect_mask(S, S, (5, 29, 5, 29))
    body = rect_mask(S, S, (5, 10, 24, 29), 3) | poly_mask(S, S, [(7, 9), (11, 6), (18, 6), (22, 9), (22, 12), (7, 12)])
    u = (sp.X - 5) / 19.0
    level = 13
    fill = np.where(sp.Y >= level, 0.0, 1.0)
    cyl_t = np.clip(0.62 - np.abs(u - 0.22) * 1.0 - (u > 0.7) * 0.18, 0.05, 1)
    sp.fill(body & (sp.Y < level), plastic, cyl_t * 0.9 + 0.1)
    sp.fill(body & (sp.Y >= level), liquid, cyl_t * 0.95 + 0.05, dither=0.25)
    sp.hline(6, 23, level, liquid[4])
    sp.hline(6, 23, level - 1, plastic[4])
    # shoulder ridge
    sp.hline(8, 21, 11, plastic[1])
    # cap
    cap = rect_mask(S, S, (11, 1, 18, 6), 1)
    sp.fill(cap, ramp((200, 40, 40), 5), 0.3 + 0.5 * (sp.X < 14) - 0.1 * (sp.X > 16))
    for x in (12, 14, 16):
        sp.vline(x, 2, 5, tone((200, 40, 40), -0.5))
    sp.hline(10, 19, 6, STEEL[1])
    # label
    sp.rect(7, 17, 22, 27, (238, 240, 244))
    sp.hline(7, 22, 27, (170, 180, 196))
    sp.vline(22, 17, 27, (190, 198, 212))
    sp.rect(7, 17, 22, 19, (24, 96, 176))
    sp.hline(7, 22, 17, (60, 140, 220))
    for x in range(9, 21, 2):
        sp.px(x, 18, (210, 232, 250))
    # snowflake / thermometer glyph
    c = (22, 120, 190)
    for (x, y) in ((11, 22), (11, 23), (11, 24), (10, 23), (12, 23), (10, 22), (12, 24), (12, 22), (10, 24), (11, 21), (11, 25)):
        sp.px(x, y, c)
    sp.px(11, 23, (150, 214, 240))
    for x0, x1, y in ((14, 20, 21), (14, 19, 23), (14, 18, 25)):
        sp.hline(x0, x1, y, (88, 100, 120))
    # highlights on the glass of the plastic
    sp.vline(7, 14, 15, liquid[4]) if False else None
    sp.vline(6, 21, 27, liquid[3])
    sp.outline()
    return sp


def fuel_canister():
    sp = Sprite()
    red = ramp((192, 36, 32), 6)
    body = poly_mask(S, S, [(4, 11), (6, 9), (26, 9), (28, 11), (28, 29), (4, 29)])
    u = (sp.X - 4) / 24.0
    v = (sp.Y - 9) / 20.0
    sp.fill(body, red, np.clip(0.62 - u * 0.28 - v * 0.2, 0.04, 1), dither=0.0)
    # pressed top and bottom frames
    sp.hline(5, 27, 11, red[4])
    sp.hline(5, 27, 12, red[1])
    sp.hline(5, 27, 27, red[1])
    sp.hline(5, 27, 28, red[0])
    sp.vline(5, 12, 27, red[4]); sp.vline(6, 12, 27, red[3])
    sp.vline(27, 12, 28, red[0]); sp.vline(26, 12, 27, red[1])
    # the embossed X, a shadow line with a highlight beside it
    for k in range(0, 14):
        x1, y1 = 8 + k, 13 + k
        x2, y2 = 24 - k, 13 + k
        if 8 <= x1 <= 24 and y1 <= 26:
            sp.px(x1, y1, red[0]); sp.px(x1, y1 - 1, red[5])
            sp.px(x2, y2, red[0]); sp.px(x2, y2 - 1, red[5])
    # carrying handle with an opening
    handle = rect_mask(S, S, (6, 2, 17, 9), 1)
    open_ = rect_mask(S, S, (9, 4, 14, 8))
    sp.fill(handle & ~open_, red, np.clip(0.6 - v * 0 - (sp.Y - 2) * 0.04, 0, 1))
    sp.hline(7, 16, 2, red[5])
    sp.vline(6, 3, 8, red[4])
    sp.vline(17, 3, 9, red[1])
    # spout and cap
    spout = rect_mask(S, S, (20, 5, 26, 9))
    sp.fill(spout, ramp((60, 62, 70), 5), np.clip(0.7 - (sp.X - 20) * 0.1, 0.1, 1))
    cap = rect_mask(S, S, (20, 3, 26, 5), 1)
    sp.fill(cap, ramp((236, 190, 40), 5), np.clip(0.9 - (sp.X - 20) * 0.1, 0.1, 1))
    sp.hline(21, 25, 3, (255, 232, 140))
    # fuel drop label
    sp.rect(11, 17, 20, 23, (240, 232, 200))
    sp.hline(11, 20, 23, (196, 186, 150))
    sp.vline(20, 17, 23, (214, 204, 170))
    sp.px(15, 18, red[1]); sp.px(16, 18, red[1])
    sp.rect(15, 19, 16, 20, red[2])
    sp.px(14, 21, red[2]); sp.px(17, 21, red[2]); sp.rect(15, 21, 16, 22, red[1])
    sp.outline()
    return sp


def tow_rope():
    sp = Sprite()
    rope = ramp((200, 158, 88), 6)
    X, Y = sp.X, sp.Y
    cx, cy = 11.5, 11.5
    d = np.hypot(X - cx, Y - cy)
    ang = np.arctan2(Y - cy, X - cx)
    light = np.clip(-np.cos(ang + 2.3), -1, 1)
    rings = [(7.9, 11.4), (4.6, 7.9), (2.4, 4.6)]
    for ri, (r0, r1) in enumerate(rings):
        m = (d >= r0) & (d < r1)
        mid = (r0 + r1) / 2
        across = np.clip((d - mid) / ((r1 - r0) / 2), -1, 1)
        twist = ((ang * mid + (d - mid) * 1.1) / 3.4 + ri * 0.3) % 1.0
        t = 0.66 - 0.16 * across ** 2 + 0.08 * light * (1 - np.abs(across))
        t = np.where(twist < 0.5, t + 0.22, t - 0.2)
        sp.fill(m, rope, np.clip(t, 0.04, 1))
        sp.fill(m & (d >= r1 - 1.0), rope, 0.06)
        if ri == 2:
            sp.fill(m & (d < r0 + 0.9), rope, 0.1)
    sp.a[d < 2.4] = 0
    tail = line_mask(S, S, [(17, 17), (21, 21)], 3)
    sp.fill(tail & (d > 10.0), rope, 0.6 + 0.2 * (((X + Y) % 4) < 2) - 0.2 * (X > 20))
    sp.fill(tail & (d > 10.0) & (Y - X > 1.5), rope, 0.18)
    eye = ellipse_mask(S, S, (19, 19, 25, 25))
    sp.fill(eye, STEEL, sphere(sp, 22, 22, 3.6) * 0.9 + 0.1)
    sp.a[ellipse_mask(S, S, (21, 21, 23, 23))] = 0
    shank = rect_mask(S, S, (21, 24, 23, 28))
    sp.fill(shank, STEEL, 0.85 - 0.4 * (X - 21) / 2.0)
    hook = line_mask(S, S, [(22, 27), (24, 29), (27, 29), (29, 27), (29, 24)], 3)
    sp.fill(hook, STEEL, 0.9 - 0.25 * (Y - 24) / 5.0 - 0.3 * (X > 27) - 0.1 * (X < 25) * 0)
    sp.px(29, 24, STEEL[4]); sp.px(28, 24, STEEL[3])
    sp.rect(20, 18, 21, 19, BRASS[2]); sp.px(20, 18, BRASS[4])
    sp.outline()
    return sp


def owners_manual():
    sp = Sprite()
    cover = ramp((40, 66, 128), 6)
    # page block shows to the right and below
    pages = poly_mask(S, S, [(24, 4), (28, 4), (28, 29), (7, 29), (7, 27), (24, 27)])
    sp.fill(pages, ramp((238, 232, 214), 5), 0.75)
    for y in range(5, 28, 2):
        sp.hline(25, 27, y, (206, 198, 178))
    for x in range(8, 24, 2):
        sp.px(x, 28, (206, 198, 178))
    sp.hline(25, 28, 4, (250, 246, 232))
    # cover
    body = rect_mask(S, S, (3, 1, 24, 27), 1)
    u = (sp.X - 3) / 21.0
    sp.fill(body, cover, np.clip(0.62 - u * 0.32, 0.06, 1) + 0.0)
    # spine
    sp.rect(3, 1, 6, 27, cover[1]); sp.vline(7, 2, 26, cover[4]); sp.vline(3, 2, 26, cover[2])
    sp.vline(6, 1, 27, cover[0])
    # stitching marks on the spine
    for y in (4, 8, 12, 16, 20, 24):
        sp.px(5, y, cover[3]); sp.px(5, y + 1, cover[3])
    # silver stripe and top badge
    sp.hline(9, 22, 4, mix((200, 204, 212), (120, 124, 140), 0.0)); sp.hline(9, 22, 5, (150, 156, 170))
    # car on the cover (hatchback profile)
    sil = ramp((200, 206, 216), 5)
    body_car = poly_mask(S, S, [(9, 15), (10, 13), (12, 11), (16, 10), (19, 11), (21, 14), (22, 15), (22, 17), (9, 17)])
    sp.fill(body_car, sil, np.clip(0.9 - (sp.Y - 10) * 0.1, 0.2, 1))
    sp.paint(poly_mask(S, S, [(13, 12), (16, 11), (18, 12), (19, 14), (13, 14)]), (96, 150, 200))
    sp.vline(16, 11, 14, sil[2])
    sp.px(14, 12, (170, 210, 240)) 
    for wx in (12, 19):
        sp.paint(ellipse_mask(S, S, (wx - 1, 16, wx + 1, 18)), (22, 24, 32))
        sp.px(wx, 17, (140, 144, 156))
    sp.hline(9, 22, 18, cover[0])
    # title lines
    sp.hline(10, 21, 21, (232, 234, 240)); sp.hline(12, 19, 23, (150, 164, 200))
    sp.hline(9, 22, 25, cover[1])
    # ribbon bookmark
    sp.vline(20, 27, 29, (200, 40, 40)); sp.vline(21, 27, 30, (150, 24, 30)); sp.px(20, 30, (200, 40, 40))
    sp.outline()
    return sp


def dealership_sign_icon():
    sp = Sprite()
    for x in (7, 24):
        for y in range(1, 8):
            sp.px(x, y, STEEL[3] if y % 2 else STEEL[1])
        sp.px(x + 1, 3, STEEL[1]); sp.px(x + 1, 5, STEEL[1])
    board = rect_mask(S, S, (2, 7, 29, 26), 1)
    u = (sp.Y - 7) / 19.0
    sp.fill(board, ramp((30, 80, 190), 6), np.clip(0.8 - u * 0.4 - (sp.X > 24) * 0.1, 0.05, 1))
    frame = board & ~rect_mask(S, S, (4, 9, 27, 24))
    sp.fill(frame, STEEL, np.clip(0.95 - u * 0.5, 0.1, 1) - (sp.X > 26) * 0.2)
    sp.hline(3, 28, 7, STEEL[4])
    font = {"C": ("111", "100", "100", "100", "111"), "A": ("111", "101", "111", "101", "101"),
            "R": ("110", "101", "110", "101", "101"), "S": ("111", "100", "111", "001", "111")}
    x = 14
    for ch in "CARS":
        for r, bits in enumerate(font[ch]):
            for c, b in enumerate(bits):
                if b == "1":
                    sp.px(x + c, 12 + r, (248, 248, 250))
                    sp.px(x + c + 1, 13 + r, (14, 40, 120)) if False else None
        x += 4
    # car silhouette to the left of the word
    for (x0, x1, y) in ((6, 7, 12), (6, 8, 13), (5, 10, 14), (5, 11, 15), (5, 11, 16)):
        sp.hline(x0, x1, y, (214, 44, 50))
    sp.px(7, 13, (170, 214, 244)); sp.px(8, 14, (170, 214, 244)); sp.px(7, 14, (170, 214, 244))
    sp.px(6, 17, (14, 16, 22)); sp.px(10, 17, (14, 16, 22)); sp.px(7, 17, (14, 16, 22)); sp.px(9, 17, (14, 16, 22))
    sp.hline(5, 26, 20, (232, 232, 238))
    sp.hline(5, 26, 21, (214, 40, 46))
    sp.hline(5, 26, 22, (150, 24, 36))
    sp.outline()
    return sp


WOOD = ramp((122, 84, 48), 5)
LEATHER = ramp((92, 56, 36), 5)


def longsword():
    """Point up and to the right, as a held item is drawn: a long blade with a fuller, a cross and a wheel pommel."""
    sp = Sprite()
    _bar(sp, (10, 21), (28, 3), 3, STEEL)
    for k in range(0, 15):
        sp.px(12 + k, 19 - k, STEEL[1])
    sp.px(28, 3, STEEL[4]); sp.px(29, 2, STEEL[4])
    _bar(sp, (6, 17), (14, 25), 2, BRASS)
    _bar(sp, (4, 27), (9, 22), 3, LEATHER)
    sp.fill(ellipse_mask(S, S, (1, 26, 6, 31)), BRASS, sphere(sp, 3.5, 28.5, 3))
    sp.outline()
    return sp


def battle_axe():
    """A bearded blade on a long haft, with a spike behind it."""
    sp = Sprite()
    _bar(sp, (3, 29), (24, 8), 2, WOOD)
    blade = poly_mask(S, S, [(19, 12), (15, 5), (19, 1), (27, 2), (31, 7), (30, 15), (25, 13), (22, 9)])
    u = (sp.X - sp.Y + 12) / 26.0
    sp.fill(blade, STEEL, np.clip(0.25 + u * 0.7, 0, 1))
    for x, y in ((16, 5), (18, 3), (20, 2), (23, 2), (26, 3), (28, 5), (30, 8), (30, 11), (29, 14)):
        sp.px(x, y, STEEL[4])
    _bar(sp, (20, 12), (16, 16), 2, DARKSTEEL)
    _bar(sp, (4, 28), (8, 24), 3, LEATHER)
    sp.outline()
    return sp


def flanged_mace():
    """A steel haft and a head of flanges round a core."""
    sp = Sprite()
    _bar(sp, (4, 28), (20, 12), 2, DARKSTEEL)
    _bar(sp, (4, 28), (9, 23), 3, LEATHER)
    sp.fill(ellipse_mask(S, S, (1, 27, 5, 31)), DARKSTEEL, sphere(sp, 3, 29, 2))
    head = ellipse_mask(S, S, (17, 4, 28, 15))
    sp.fill(head, STEEL, sphere(sp, 22.5, 9.5, 6))
    for (x0, y0), (x1, y1) in (((22, 9), (16, 3)), ((23, 9), (29, 3)), ((23, 10), (29, 16)), ((22, 10), (17, 15)), ((22, 9), (22, 2)), ((23, 9), (30, 9))):
        _bar(sp, (x0, y0), (x1, y1), 2, STEEL)
    sp.fill(ellipse_mask(S, S, (21, 8, 24, 11)), DARKSTEEL, sphere(sp, 22.5, 9.5, 2))
    sp.outline()
    return sp
