"""The car dealer, the garage mechanic and the two villager outfits, painted with skin_art."""
import numpy as np
from PIL import Image

from pixelart import tone
from skin_art import ARM, BODY, HEAD, LEG, Skin, face, hair


def car_dealer():
    s = Skin()
    skin, hr, suit, shirt, tie = (228, 180, 142), (52, 38, 30), (34, 46, 88), (244, 244, 246), (196, 34, 44)
    trouser = tuple(int(c * 0.9) for c in suit)
    face(s, skin, hr, (70, 108, 160), brow=tone(hr, 0.0), mouth=(170, 90, 84))
    hair(s, hr, front_rows=1, back_rows=6)
    s.on(HEAD, "front", 0, 1, 0, 2, hr, 0.0, "cloth"); s.on(HEAD, "front", 7, 1, 7, 2, hr, 0.0, "cloth")   # sideburns
    s.on(HEAD, "front", 2, 1, 5, 1, hr, 0.15, "cloth")                                                       # swept fringe
    s.on(HEAD, "front", 3, 6, 4, 6, hr, 0.0)                                                                  # moustache
    s.px(HEAD, "front", 2, 6, tone(hr, 0.1)); s.px(HEAD, "front", 5, 6, tone(hr, 0.1))
    s.px(HEAD, "front", 3, 7, (170, 88, 84)); s.px(HEAD, "front", 4, 7, (170, 88, 84))
    # body: pinstriped suit, shirt and tie front, belt with a brass buckle
    s.box(*BODY, suit)
    for x in range(8):
        if x % 3 == 1:
            s.on(BODY, "front", x, 0, x, 10, suit, 0.1); s.on(BODY, "back", x, 0, x, 10, suit, 0.1)
    s.on(BODY, "front", 2, 0, 5, 8, shirt, 0.0, "cloth")
    s.on(BODY, "front", 2, 0, 2, 8, shirt, -0.08); s.on(BODY, "front", 5, 0, 5, 8, shirt, -0.2)
    for y in (3, 6):
        s.px(BODY, "front", 4, y, (196, 198, 206))
    s.on(BODY, "front", 0, 10, 7, 10, (22, 22, 28), 0.0)
    s.px(BODY, "front", 3, 10, (222, 184, 70)); s.px(BODY, "front", 4, 10, (222, 184, 70))
    s.px(BODY, "front", 3, 10, (250, 224, 130))
    s.band(BODY, 11, 11, trouser, -0.1)
    s.on(BODY, "back", 0, 10, 7, 10, (22, 22, 28), 0.0)
    s.box(*ARM, suit)
    for x in range(4):
        if x % 3 == 1:
            s.band(ARM, 0, 8, suit, 0.1, "cloth", ("front", "back"))
    s.band(ARM, 8, 8, shirt, 0.0)                                                                             # cuff
    s.band(ARM, 9, 11, skin, 0.0, "skin")
    s.on(ARM, "bottom", 0, 0, 3, 3, skin, -0.05)
    s.px(ARM, "front", 1, 9, (214, 218, 226)); s.px(ARM, "front", 2, 9, (170, 176, 188))                      # watch strap
    s.px(ARM, "front", 2, 9, (222, 184, 70))
    s.box(*LEG, trouser)
    s.on(LEG, "front", 1, 0, 1, 8, trouser, 0.12)                                                             # crease
    s.on(LEG, "back", 1, 0, 1, 8, trouser, 0.08)
    s.band(LEG, 10, 11, (24, 24, 30), 0.0)
    s.on(LEG, "front", 0, 10, 3, 10, (24, 24, 30), 0.3)
    s.on(LEG, "bottom", 0, 0, 3, 3, (16, 16, 20), 0.0)
    # jacket (0,32): open in a V over the shirt, lapels, pocket square, buttons
    J = (0, 32, 8, 12, 4)
    s.box(*J, suit)
    for x in range(8):
        if x % 3 == 1:
            s.on(J, "front", x, 0, x, 11, suit, 0.1); s.on(J, "back", x, 0, x, 11, suit, 0.1)
    for y in range(12):
        half = 2 if y < 3 else (1 if y < 8 else 0)
        if half:
            s.on(J, "front", 4 - half, y, 3 + half, y, None, 0.0)
    for y in range(8):
        half = 2 if y < 3 else 1
        s.px(J, "front", 3 - half, y, tone(suit, 0.32)); s.px(J, "front", 4 + half, y, tone(suit, 0.2))
    s.px(J, "front", 6, 2, (244, 244, 248)); s.px(J, "front", 6, 3, (214, 214, 222))
    s.px(J, "front", 4, 9, (222, 184, 70))
    s.on(J, "top", 2, 0, 5, 3, None, 0.0)
    s.band(J, 11, 11, suit, -0.2)
    # tie (26,32) and clipboard (34,32)
    T = (26, 32, 2, 7, 1)
    s.box(*T, tie, "cloth")
    s.on(T, "front", 0, 0, 1, 0, tone(tie, -0.4), 0.0)
    s.on(T, "front", 0, 1, 0, 6, tone(tie, 0.2), 0.0); s.on(T, "front", 1, 1, 1, 6, tone(tie, -0.15), 0.0)
    s.px(T, "front", 0, 3, tone(tie, 0.5)); s.px(T, "front", 1, 5, tone(tie, 0.4))
    C = (34, 32, 4, 5, 1)
    s.box(*C, (150, 108, 68), "cloth")
    s.on(C, "front", 0, 1, 3, 4, (246, 246, 238), 0.0)
    s.on(C, "front", 1, 0, 2, 0, (186, 190, 200), 0.0)
    s.px(C, "front", 1, 0, (226, 230, 238))
    for (x0, x1, y) in ((0, 3, 1), (0, 2, 2), (0, 3, 3)):
        s.on(C, "front", x0, y, x1, y, (150, 154, 170), 0.0)
    s.px(C, "front", 3, 4, (200, 36, 44))
    return s.image()


def garage_mechanic():
    s = Skin()
    skin, hr, denim, shirt, cap = (208, 160, 122), (92, 62, 38), (44, 90, 168), (210, 210, 206), (244, 140, 32)
    grease = (38, 34, 34)
    face(s, skin, hr, (84, 60, 36), brow=tone(hr, -0.15), mouth=(160, 88, 78))
    # stubble and a smear of grease on the cheek
    for x in range(1, 7):
        s.px(HEAD, "front", x, 7, tone(skin, -0.22))
    s.px(HEAD, "front", 6, 6, grease)
    for x in (1, 2, 5):
        s.px(HEAD, "front", x, 6, tone(skin, -0.12))
    # peaked cap with a badge
    s.on(HEAD, "top", 0, 0, 7, 7, cap, 0.1, "cloth")
    for sd in ("front", "back", "left", "right"):
        s.on(HEAD, sd, 0, 0, 7, 1, cap, 0.0, "cloth")
    s.on(HEAD, "front", 0, 2, 7, 2, tone(cap, -0.45), 0.0)
    s.on(HEAD, "back", 0, 2, 7, 2, tone(cap, -0.45), 0.0)
    s.on(HEAD, "left", 0, 2, 7, 2, tone(cap, -0.45), 0.0); s.on(HEAD, "right", 0, 2, 7, 2, tone(cap, -0.45), 0.0)
    s.on(HEAD, "front", 3, 0, 4, 1, (246, 246, 242), 0.0)
    s.px(HEAD, "front", 3, 0, (255, 255, 255)); s.px(HEAD, "front", 4, 1, (200, 36, 44))
    s.on(HEAD, "top", 3, 3, 4, 4, tone(cap, -0.3), 0.0)                                                         # button
    s.on(HEAD, "back", 0, 3, 7, 4, hr, 0.0, "cloth")                                                            # hair under the cap
    for sd in ("left", "right"):
        s.on(HEAD, sd, 2, 3, 7, 4, hr, 0.0, "cloth")
    # body: shirt with the bib overalls over it
    s.box(*BODY, shirt)
    s.band(BODY, 6, 11, denim, 0.0, "cloth")
    s.on(BODY, "front", 2, 2, 5, 5, denim, 0.0, "cloth")
    for x in (1, 6):
        s.on(BODY, "front", x, 0, x, 5, denim, 0.0, "cloth"); s.on(BODY, "back", x, 0, x, 5, denim, 0.0, "cloth")
    s.px(BODY, "front", 2, 2, (222, 184, 70)); s.px(BODY, "front", 5, 2, (222, 184, 70))
    s.px(BODY, "front", 2, 2, (250, 224, 130))
    s.on(BODY, "front", 3, 3, 4, 4, denim, -0.28)                                                               # bib pocket
    for x in range(3, 5):
        s.px(BODY, "front", x, 3, tone(denim, -0.45)); s.px(BODY, "front", x, 4, tone(denim, -0.05))
    s.px(BODY, "front", 3, 3, (232, 150, 50)); s.px(BODY, "front", 4, 3, (232, 150, 50))
    s.on(BODY, "front", 2, 6, 5, 6, tone(denim, -0.4), 0.0)                                                     # waist seam
    # worn stitching and grease
    for x in (0, 7):
        s.px(BODY, "front", x, 8, (232, 150, 50)); s.px(BODY, "front", x, 10, (232, 150, 50))
    for (x, y, c) in ((5, 8, grease), (6, 9, grease), (1, 7, grease), (5, 9, tone(grease, 0.15)), (2, 10, grease)):
        s.px(BODY, "front", x, y, c)
    s.px(BODY, "back", 3, 8, grease); s.px(BODY, "back", 4, 9, grease)
    s.box(*ARM, shirt)
    s.band(ARM, 4, 4, tone(shirt, -0.3), 0.0)                                                                   # rolled cuff
    s.band(ARM, 5, 8, skin, 0.0, "skin")
    s.band(ARM, 9, 11, (84, 68, 54), 0.0, "cloth")                                                              # work gloves
    s.on(ARM, "bottom", 0, 0, 3, 3, (70, 56, 44), 0.0)
    s.px(ARM, "front", 1, 7, grease); s.px(ARM, "front", 2, 6, tone(grease, 0.2))
    s.px(ARM, "front", 1, 10, tone((84, 68, 54), 0.3))
    s.box(*LEG, denim)
    s.on(LEG, "front", 1, 3, 2, 4, denim, -0.25)                                                                # knee patch
    s.px(LEG, "front", 1, 3, (232, 150, 50)); s.px(LEG, "front", 2, 4, (232, 150, 50))
    s.px(LEG, "front", 2, 7, grease); s.px(LEG, "front", 1, 8, tone(grease, 0.15))
    s.on(LEG, "front", 3, 0, 3, 8, denim, -0.15)
    s.band(LEG, 9, 11, (84, 56, 34), 0.0, "cloth")
    s.on(LEG, "front", 0, 9, 3, 9, (84, 56, 34), 0.25)
    s.on(LEG, "bottom", 0, 0, 3, 3, (44, 30, 20), 0.0)
    # cap peak (0,32)
    P = (0, 32, 8, 1, 3)
    s.box(*P, cap, "cloth")
    s.on(P, "top", 0, 0, 7, 2, cap, 0.12, "cloth")
    s.on(P, "front", 0, 0, 7, 0, tone(cap, -0.4), 0.0)
    # tool belt (0,37)
    B = (0, 37, 9, 2, 5)
    s.box(*B, (92, 62, 36), "cloth")
    s.on(B, "front", 4, 0, 4, 1, (222, 184, 70), 0.0)
    s.px(B, "front", 4, 0, (250, 224, 130))
    for x in (1, 2, 6, 7):
        s.px(B, "front", x, 0, tone((92, 62, 36), 0.25))
    # pouch (30,37)
    Q = (30, 37, 2, 3, 1)
    s.box(*Q, (112, 76, 44), "cloth")
    s.on(Q, "front", 0, 0, 1, 0, tone((112, 76, 44), -0.35), 0.0)
    s.px(Q, "front", 1, 1, (222, 184, 70))
    # spanner (0,45) and its jaw (18,45)
    W = (0, 45, 1, 1, 7)
    s.box(*W, (186, 192, 204), "none")
    s.on(W, "top", 0, 0, 0, 6, (232, 236, 244), 0.0)
    s.on(W, "right", 0, 0, 6, 0, (232, 236, 244), 0.0); s.on(W, "left", 0, 0, 6, 0, (120, 126, 140), 0.0)
    J = (18, 45, 3, 2, 2)
    s.box(*J, (200, 206, 216), "none")
    s.on(J, "front", 1, 0, 1, 1, (60, 64, 76), 0.0); s.on(J, "top", 1, 0, 1, 0, (60, 64, 76), 0.0)
    s.px(J, "front", 0, 0, (240, 244, 250))
    return s.image()


def bartender():
    """The barman of the Vanilla Unicorn: slicked hair, a black waistcoat over a white shirt, a pink bow tie."""
    s = Skin()
    skin, hr, vest, shirt, bow = (214, 168, 130), (28, 24, 26), (26, 26, 32), (240, 240, 244), (232, 76, 154)
    face(s, skin, hr, (60, 90, 70), brow=tone(hr, 0.1), mouth=(164, 90, 84))
    hair(s, hr, front_rows=1, back_rows=5)
    s.on(HEAD, "front", 1, 1, 6, 1, hr, 0.2, "cloth")                                                         # slicked back
    s.box(*BODY, shirt)
    for sd in ("front", "back"):
        s.on(BODY, sd, 0, 2, 7, 9, vest, 0.0, "cloth")
    for sd in ("left", "right"):
        s.on(BODY, sd, 0, 2, 3, 9, vest, -0.1, "cloth")
    s.on(BODY, "front", 3, 0, 4, 4, shirt, 0.0, "cloth")                                                      # shirt front in the V
    s.on(BODY, "front", 2, 0, 5, 1, shirt, 0.0, "cloth")
    s.px(BODY, "front", 2, 0, bow); s.px(BODY, "front", 5, 0, bow); s.px(BODY, "front", 3, 0, tone(bow, -0.3)); s.px(BODY, "front", 4, 0, tone(bow, -0.3))
    for y in (5, 7, 9):
        s.px(BODY, "front", 4, y, (214, 180, 80))                                                             # buttons
    s.band(BODY, 10, 11, (20, 20, 26), 0.0)
    s.box(*ARM, shirt)
    s.band(ARM, 3, 3, (20, 20, 26), 0.0)                                                                      # sleeve garter
    s.band(ARM, 9, 11, skin, 0.0, "skin")
    s.on(ARM, "bottom", 0, 0, 3, 3, skin, -0.05)
    s.box(*LEG, (22, 22, 28))
    s.band(LEG, 10, 11, (12, 12, 14), 0.0)
    s.on(LEG, "bottom", 0, 0, 3, 3, (10, 10, 12), 0.0)
    # the bottle in his hand (ShopNpcModel.bartender): green glass with a label, a dark neck with a gold cap
    glass, label = (36, 110, 62), (236, 226, 190)
    for x in range(14):
        for y in range(32, 39):
            s.put(x, y, tone(glass, 0.12 if (x + y) % 5 == 0 else (-0.12 if x % 7 == 6 else 0.0)))
    for x in range(5, 12):
        for y in range(35, 38):
            s.put(x, y, label)
    for x in range(14, 20):
        for y in range(32, 35):
            s.put(x, y, (214, 180, 80) if y == 32 else tone(glass, -0.3))
    return s.image()


HAT = (32, 0, 8, 8, 8)
SLIM_ARM = (40, 16, 3, 12, 4)
# name, skin, hair, eyes, outfit, hairstyle: the four dancers of DancerEntity.look(), in its order
DANCERS = (
    ("blonde", (238, 194, 160), (238, 206, 122), (70, 130, 180), (232, 76, 154), "long"),
    ("brunette", (216, 164, 124), (96, 58, 36), (92, 140, 70), (208, 44, 62), "ponytail"),
    ("raven", (246, 210, 186), (40, 32, 48), (120, 96, 170), (146, 84, 214), "bob"),
    ("red", (242, 198, 166), (196, 74, 38), (60, 150, 110), (38, 178, 168), "tails"),
)


def dancer(look=0):
    """A dancer of the Vanilla Unicorn: her own hair, eyes and colours, a sequinned top and shorts, gloves, high boots."""
    _, skin, hr, eye, cloth, style = DANCERS[look]
    s = Skin()
    boot, sequin = (40, 24, 46), tone(cloth, 0.75)
    face(s, skin, hr, eye, brow=tone(hr, -0.3), mouth=(206, 52, 84), nose_shade=-0.06)
    # a finer face than the shopkeepers': thin brows, eyes two rows high under dark lashes, a blush, lit lips
    s.on(HEAD, "front", 1, 3, 6, 4, skin, 0.02)
    lash = (52, 34, 60)
    for x in (1, 2, 5, 6):
        s.px(HEAD, "front", x, 2, tone(hr, -0.4))
    for outer, inner in ((1, 2), (6, 5)):
        s.px(HEAD, "front", outer, 3, lash); s.px(HEAD, "front", inner, 3, tone(eye, -0.45))
        s.px(HEAD, "front", outer, 4, (246, 248, 250)); s.px(HEAD, "front", inner, 4, tone(eye, 0.15))
    for x in (1, 6):
        s.px(HEAD, "front", x, 5, (min(255, skin[0] + 10), skin[1] - 22, skin[2] - 8))
    s.px(HEAD, "front", 3, 6, (206, 52, 84)); s.px(HEAD, "front", 4, 6, (232, 96, 120))
    s.px(HEAD, "front", 2, 6, skin); s.px(HEAD, "front", 5, 6, skin)
    hair(s, hr, front_rows=1, back_rows=8)
    # the hair proper is the outer head layer, so it stands off the face
    s.box(*HAT, hr, "cloth", faces=("top", "back"))
    for x in range(8):
        for y in range(8):
            if (x * 3 + y * 5) % 7 == 0:
                s.px(HAT, "top", x, y, tone(hr, 0.25))
            if x % 3 == 1:
                s.px(HAT, "back", x, y, tone(hr, -0.18))
    side_rows = {"long": 7, "bob": 7, "ponytail": 3, "tails": 4}[style]
    for sd in ("left", "right"):
        s.on(HAT, sd, 0, 0, 7, side_rows, hr, 0.0, "cloth")
        s.on(HAT, sd, 0, side_rows, 7, side_rows, hr, -0.2)
    if style == "ponytail":
        s.on(HAT, "back", 0, 6, 7, 7, None)
        s.on(HAT, "back", 3, 1, 4, 2, cloth, 0.1)                                                             # the tie
    fringe = {
        "long": ["XXXXXXXX", "XXXXX..X", "XX.....X", "X......X", "X......X", "X......X"],                      # swept to one side
        "bob": ["XXXXXXXX", "XXXXXXXX", "XXXXXXXX", "X......X", "X......X", "X......X", "X......X"],           # a full fringe
        "ponytail": ["XXXXXXXX", "X......X", "X......X", "X......."],                                          # drawn back, a loose strand
        "tails": ["XXXXXXXX", "XXX..XXX", "X......X", "X......X", "X......X"],                                 # parted in the middle
    }[style]
    for y, row in enumerate(fringe):
        for x, c in enumerate(row):
            if c == "X":
                s.px(HAT, "front", x, y, tone(hr, 0.12 if (x + y) % 3 == 0 else (-0.12 if y == len(fringe) - 1 or row[max(0, x - 1)] == "." else 0.0)))
    # the hair of DancerModel's own boxes (falls, tails, locks): strands down the whole lower sheet
    for x in range(64):
        for y in range(40, 64):
            s.put(x, y, tone(hr, (0.14, -0.04, -0.16)[x % 3] - 0.006 * (y - 40) + (0.1 if (x * 5 + y * 3) % 11 == 0 else 0.0)))
    s.box(*BODY, skin, "skin")
    s.band(BODY, 1, 4, cloth, 0.0, "cloth")                                                                   # top
    s.on(BODY, "front", 3, 0, 4, 0, cloth, -0.2)                                                              # halter strap
    s.on(BODY, "front", 3, 6, 4, 7, skin, 0.06); s.px(BODY, "front", 3, 7, tone(skin, -0.2))                  # waist, navel
    s.on(BODY, "front", 0, 5, 0, 8, skin, -0.16); s.on(BODY, "front", 7, 5, 7, 8, skin, -0.2)
    s.band(BODY, 9, 11, cloth, -0.1, "cloth")                                                                 # shorts
    s.on(BODY, "front", 0, 9, 7, 9, (250, 214, 100), 0.0)                                                     # gold belt
    for (x, y) in ((1, 2), (4, 1), (6, 3), (2, 4), (5, 10), (2, 11)):
        s.px(BODY, "front", x, y, sequin)
    s.box(*SLIM_ARM, skin, "skin")
    s.band(SLIM_ARM, 6, 11, cloth, -0.15, "cloth")                                                            # gloves
    s.band(SLIM_ARM, 6, 6, cloth, 0.15)
    s.on(SLIM_ARM, "bottom", 0, 0, 2, 3, cloth, -0.2)
    s.box(*LEG, skin, "skin")
    s.band(LEG, 0, 1, cloth, -0.1, "cloth")
    s.band(LEG, 5, 11, boot, 0.0, "cloth")                                                                    # boots to the knee
    s.band(LEG, 5, 5, cloth, 0.0)
    s.on(LEG, "front", 1, 6, 1, 10, boot, 0.3)                                                                # a shine down the boot
    s.on(LEG, "bottom", 0, 0, 3, 3, (20, 12, 24), 0.0)
    # The bust: two 4x4x3 boxes of DancerModel at (0,32) and (16,32), the right one first; the top is cut low
    for u, inner in ((0, 3), (16, 0)):
        for x in range(14):
            for y in range(7):
                top_face = y < 3 and 3 <= x < 7
                under = y < 3 and 7 <= x < 11
                front = y >= 3 and 3 <= x < 7
                shade = -0.3 if under else (0.1 if top_face else (0.0 if front else -0.12))
                c = tone(cloth, shade + (0.1 if (x * 3 + y * 5) % 7 == 0 else 0.0))
                if top_face and (y == 0 or x - 3 == inner):
                    c = tone(skin, 0.05)                                                                      # bare above the neckline
                if front and y == 3 and x - 3 == inner:
                    c = tone(skin, -0.15)                                                                     # cleavage
                if front and y == 6:
                    c = tone(cloth, -0.2)
                s.put(u + x, 32 + y, c)
        for (x, y) in ((4, 4), (6, 5)):
            s.put(u + x, 32 + y, sequin)
    return s.image()


def outfit(name, jacket, shirt, accent, legs=None):
    """The villager jacket layer (the 0.5-inflated body box at u=0, v=38): suit and tie, or denim overalls."""
    s = Skin()
    box = (0, 38, 8, 12, 6)
    s.box(*box, jacket, "cloth")
    if shirt:
        for x in range(8):
            if x % 3 == 1:
                s.on(box, "front", x, 0, x, 11, jacket, 0.08, "cloth")
        s.on(box, "front", 3, 0, 4, 6, shirt, 0.0, "cloth")
        s.on(box, "front", 3, 0, 3, 6, shirt, 0.05); s.on(box, "front", 4, 0, 4, 6, shirt, -0.12)
        s.px(box, "front", 3, 0, tone(accent, 0.2)); s.px(box, "front", 4, 0, tone(accent, -0.2))
        s.on(box, "front", 3, 1, 4, 5, accent, 0.0, "cloth")
        s.px(box, "front", 3, 5, tone(accent, -0.35)); s.px(box, "front", 4, 5, tone(accent, -0.35))
        for y in (8, 10):
            s.px(box, "front", 3, y, (222, 184, 70))
        s.on(box, "front", 0, 11, 7, 11, jacket, -0.25)
        s.on(box, "front", 0, 0, 0, 5, jacket, 0.18); s.on(box, "front", 7, 0, 7, 5, jacket, -0.1)
    if legs:
        s.on(box, "front", 0, 9, 7, 9, accent, 0.0, "cloth")
        s.px(box, "front", 3, 9, (222, 184, 70)); s.px(box, "front", 4, 9, (222, 184, 70))
        s.on(box, "front", 2, 3, 5, 8, legs, -0.12, "cloth")
        s.on(box, "front", 3, 5, 4, 6, legs, -0.3)
        s.px(box, "front", 2, 3, (222, 184, 70)); s.px(box, "front", 5, 3, (222, 184, 70))
        s.on(box, "front", 1, 0, 1, 3, legs, 0.0, "cloth"); s.on(box, "front", 6, 0, 6, 3, legs, 0.0, "cloth")
        s.on(box, "front", 3, 5, 4, 5, accent, 0.0)
    return s.image()
