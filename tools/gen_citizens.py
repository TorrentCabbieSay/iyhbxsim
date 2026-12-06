"""The people of the villages: a skin for every look of CitizenModel, the same person with nothing on, and what each trade wears.

Needs Pillow and numpy; run it with  python tools/gen_citizens.py  (or through tools/regen_all.py).
Writes into src/main/resources/assets/golfgti/textures/entity/citizen/.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pixelart import tone
from skin_art import ARM, BODY, HEAD, LEG, Skin, face, hair

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "golfgti", "textures", "entity", "citizen")

# The boxes CitizenModel adds to the biped, where they lie on the sheet
SHAFT, SAC = (44, 32, 2, 4, 2), (44, 40, 3, 2, 2)
BUST, SKIRT, BUN, LONG, CANE = (0, 32, 6, 3, 2), (0, 38, 8, 7, 4), (24, 32, 4, 4, 2), (24, 40, 8, 5, 1), (56, 16, 1, 13, 1)

PALE, FAIR, TAN, OLIVE, BROWN, DARK = (240, 204, 176), (228, 184, 148), (206, 156, 112), (186, 140, 100), (150, 100, 68), (104, 68, 48)
BLACK, CHESTNUT, BLOND, GINGER, GREY, WHITE, SAND = (34, 30, 30), (92, 56, 34), (212, 176, 96), (176, 88, 40), (150, 150, 152), (226, 226, 222), (160, 124, 78)


def look(skin, hair_c, eye, top, bottom, shoes, style="plain", accent=None, short=False, beard=False, bald=False,
         freckles=False, stocking=None):
    return dict(skin=skin, hair=hair_c, eye=eye, top=top, bottom=bottom, shoes=shoes, style=style, accent=accent or tone(top, 0.3),
                short=short, beard=beard, bald=bald, freckles=freckles, stocking=stocking)


# name: (female, age, has a skirt, the look). CitizenModel.LOOKS lists the same names and which boxes each shows.
PEOPLE = {
    "man_0": (False, "adult", False, look(FAIR, CHESTNUT, (70, 104, 150), (176, 62, 52), (58, 66, 96), (60, 44, 34), "shirt")),
    "man_1": (False, "adult", False, look(TAN, BLACK, (74, 52, 36), (84, 120, 76), (92, 76, 58), (44, 40, 40), "vest", (60, 52, 46), beard=True)),
    "man_2": (False, "adult", False, look(DARK, BLACK, (60, 40, 30), (232, 226, 210), (52, 60, 70), (70, 50, 36), "shirt", short=True)),
    "man_3": (False, "adult", False, look(PALE, BLOND, (80, 140, 120), (62, 96, 150), (112, 100, 84), (50, 40, 34), "stripes", (232, 232, 226))),
    "woman_0": (True, "adult", True, look(FAIR, BLOND, (80, 120, 170), (196, 72, 96), (196, 72, 96), (70, 44, 40), "dress", (244, 236, 220), short=True)),
    "woman_1": (True, "adult", False, look(OLIVE, BLACK, (70, 50, 36), (238, 232, 216), (70, 84, 120), (52, 42, 40), "shirt")),
    "woman_2": (True, "adult", True, look(BROWN, BLACK, (60, 42, 30), (232, 180, 60), (120, 60, 110), (60, 40, 34), "vest", (120, 60, 110), short=True)),
    "woman_3": (True, "adult", False, look(PALE, GINGER, (84, 140, 90), (70, 130, 120), (64, 60, 70), (60, 44, 36), "stripes", (230, 230, 220), freckles=True)),
    "elder_man_0": (False, "elder", False, look(FAIR, GREY, (90, 110, 130), (120, 100, 76), (74, 70, 66), (48, 40, 36), "vest", (84, 60, 44), bald=True, beard=True)),
    "elder_man_1": (False, "elder", False, look(BROWN, WHITE, (64, 44, 32), (78, 94, 120), (90, 84, 76), (44, 38, 36), "shirt", beard=True)),
    "elder_woman_0": (True, "elder", True, look(PALE, WHITE, (96, 120, 140), (110, 86, 130), (88, 76, 100), (56, 44, 40), "dress", (226, 220, 232), stocking=(170, 160, 150))),
    "elder_woman_1": (True, "elder", True, look(TAN, GREY, (70, 54, 40), (96, 124, 100), (70, 80, 72), (50, 42, 38), "vest", (200, 190, 160), stocking=(120, 110, 104))),
    "boy_0": (False, "child", False, look(FAIR, SAND, (74, 110, 150), (220, 150, 48), (70, 96, 140), (120, 60, 40), "stripes", (240, 236, 220), short=True, freckles=True)),
    "boy_1": (False, "child", False, look(BROWN, BLACK, (60, 42, 30), (70, 150, 110), (100, 86, 70), (60, 60, 64), "plain", short=True)),
    "girl_0": (True, "child", True, look(PALE, GINGER, (80, 140, 100), (110, 160, 210), (110, 160, 210), (150, 50, 60), "dress", (244, 244, 240), short=True, freckles=True, stocking=(240, 240, 236))),
    "girl_1": (True, "child", False, look(TAN, CHESTNUT, (74, 52, 36), (224, 110, 130), (86, 80, 120), (70, 50, 44), "plain", short=True)),
}


def head(s, p, female, age):
    skin, hr = p["skin"], p["hair"]
    face(s, skin, hr, p["eye"], mouth=(184, 76, 84) if female and age != "child" else (150, 80, 72))
    if p["bald"]:
        hair(s, hr, front_rows=0, back_rows=4)
        s.on(HEAD, "top", 1, 1, 6, 6, skin, 0.1)
        s.on(HEAD, "front", 0, 0, 7, 0, skin, 0.08)
    elif female:
        hair(s, hr, front_rows=2, back_rows=8)
        # down past the ears, clear of the face
        for side, x0, x1 in (("right", 0, 5), ("left", 2, 7)):
            s.on(HEAD, side, 0, 0, 7, 2, hr, 0.0, "cloth")
            s.on(HEAD, side, x0, 3, x1, 6, hr, -0.06, "cloth")
        s.on(HEAD, "front", 0, 2, 0, 5, hr, -0.05); s.on(HEAD, "front", 7, 2, 7, 5, hr, -0.12)
    else:
        hair(s, hr, front_rows=2 if age == "child" else 1, back_rows=5)
    if p["beard"]:
        s.on(HEAD, "front", 1, 6, 6, 7, hr, -0.04, "cloth")
        s.px(HEAD, "front", 0, 6, tone(hr, -0.1)); s.px(HEAD, "front", 7, 6, tone(hr, -0.2))
        s.on(HEAD, "front", 3, 6, 4, 6, (140, 76, 70), 0.0)
        for side in ("left", "right"):
            s.on(HEAD, side, 0, 6, 7, 7, hr, -0.08, "cloth")
    if age == "elder":
        # lines across the brow and under the eyes
        for x in (2, 3, 4, 5):
            s.px(HEAD, "front", x, 2, tone(skin, -0.1))
        s.px(HEAD, "front", 1, 5, tone(skin, -0.14)); s.px(HEAD, "front", 6, 5, tone(skin, -0.16))
    if p["freckles"]:
        s.px(HEAD, "front", 2, 5, tone(skin, -0.14)); s.px(HEAD, "front", 5, 5, tone(skin, -0.14))
    s.box(*BUN, hr)
    s.box(*LONG, hr)
    s.band(LONG, 4, 4, hr, -0.18)


def clothed(s, p, female, skirt):
    skin, top, bottom, shoes, accent = p["skin"], p["top"], p["bottom"], p["shoes"], p["accent"]
    s.box(*BODY, top)
    s.on(BODY, "front", 3, 0, 4, 0, skin, -0.06)
    style = p["style"]
    if style == "shirt":
        s.px(BODY, "front", 2, 0, tone(top, 0.25)); s.px(BODY, "front", 5, 0, tone(top, 0.12))
        for y in (2, 4, 6, 8):
            s.px(BODY, "front", 4, y, tone(top, -0.3))
        s.on(BODY, "front", 1, 3, 2, 4, top, -0.12)
    elif style == "vest":
        for face_name in ("front", "back"):
            s.on(BODY, face_name, 0, 0, 1, 9, accent, 0.0, "cloth"); s.on(BODY, face_name, 6, 0, 7, 9, accent, -0.06, "cloth")
        s.on(BODY, "back", 2, 0, 5, 9, accent, -0.04, "cloth")
        s.band(BODY, 0, 9, accent, -0.05, "cloth", ("left", "right"))
        s.px(BODY, "front", 1, 4, (222, 184, 70)); s.px(BODY, "front", 1, 7, (222, 184, 70))
    elif style == "stripes":
        for y in range(1, 10, 2):
            s.band(BODY, y, y, accent, 0.0)
    elif style == "dress":
        s.on(BODY, "front", 2, 0, 5, 0, skin, -0.04)
        s.on(BODY, "front", 2, 1, 5, 1, accent, 0.0); s.px(BODY, "front", 3, 1, skin); s.px(BODY, "front", 4, 1, tone(skin, -0.06))
        s.band(BODY, 8, 8, accent, -0.05)
    if not skirt:
        s.band(BODY, 10, 11, bottom, -0.04)
        s.on(BODY, "front", 0, 9, 7, 9, (40, 32, 28), 0.0); s.on(BODY, "back", 0, 9, 7, 9, (40, 32, 28), -0.05)
        s.px(BODY, "front", 3, 9, (214, 180, 80)); s.px(BODY, "front", 4, 9, (190, 150, 60))
    s.box(*ARM, top)
    if style == "stripes":
        for y in range(1, 9, 2):
            s.band(ARM, y, y, accent, 0.0)
    s.band(ARM, 5 if p["short"] else 10, 11, skin, 0.0, "skin")
    s.on(ARM, "bottom", 0, 0, 3, 3, skin, -0.05)
    if skirt:
        s.box(*LEG, p["stocking"] or skin, "skin")
    else:
        s.box(*LEG, bottom)
        s.on(LEG, "front", 1, 0, 1, 8, bottom, 0.1)
    s.band(LEG, 10, 11, shoes, 0.0)
    s.on(LEG, "front", 0, 10, 3, 10, shoes, 0.25)
    s.on(LEG, "bottom", 0, 0, 3, 3, shoes, -0.3)
    s.box(*SKIRT, bottom)
    s.band(SKIRT, 6, 6, accent if style == "dress" else bottom, -0.15)
    for x in (1, 4, 6):
        s.on(SKIRT, "front", x, 1, x, 5, bottom, -0.12); s.on(SKIRT, "back", x, 1, x, 5, bottom, -0.14)
    s.box(*BUST, top)
    if style == "dress":
        s.on(BUST, "front", 1, 0, 4, 0, accent, 0.0)
    s.on(BUST, "bottom", 0, 0, 5, 1, top, -0.25)


def bare(s, p, female, age):
    """The same person with nothing on. A woman as the dancers are, with a patch of hair; a man with his sex under his, modelled small."""
    skin, hr = p["skin"], p["hair"]
    for box in (BODY, ARM, LEG):
        s.box(*box, skin, "skin")
    s.on(ARM, "bottom", 0, 0, 3, 3, skin, -0.05)
    s.on(LEG, "bottom", 0, 0, 3, 3, skin, -0.2)
    s.on(LEG, "front", 1, 5, 2, 5, skin, -0.08)                       # knee
    s.on(BODY, "front", 2, 0, 5, 0, skin, -0.07)                      # collar bones
    s.px(BODY, "front", 3, 7, tone(skin, -0.18)); s.px(BODY, "front", 4, 7, tone(skin, -0.1))
    s.px(BODY, "front", 0, 9, tone(skin, -0.1)); s.px(BODY, "front", 7, 9, tone(skin, -0.16))     # the creases of the hips
    s.px(BODY, "front", 1, 10, tone(skin, -0.1)); s.px(BODY, "front", 6, 10, tone(skin, -0.16))
    s.on(BODY, "back", 3, 1, 4, 8, skin, -0.07)                       # spine
    s.on(BODY, "back", 3, 10, 4, 11, skin, -0.16)
    s.on(BODY, "back", 0, 11, 7, 11, skin, -0.1)
    s.box(*BUST, skin, "skin")
    s.on(BUST, "bottom", 0, 0, 5, 1, skin, -0.2)
    if female:
        areola = (min(255, skin[0] - 24), int(skin[1] * 0.62), int(skin[2] * 0.62))
        s.px(BUST, "front", 1, 1, areola); s.px(BUST, "front", 4, 1, areola)
        s.on(BUST, "front", 0, 2, 5, 2, skin, -0.1)
        s.on(BODY, "front", 1, 5, 6, 5, skin, -0.06)
        s.on(BODY, "front", 3, 11, 4, 11, hr, -0.05)
    else:
        # hair above; what hangs under it is two small boxes of CitizenModel, on a sheet twice as fine as the body's
        flesh = (max(0, skin[0] - 12), int(skin[1] * 0.82), int(skin[2] * 0.82))
        tip = (min(255, flesh[0] + 6), int(flesh[1] * 0.8), int(flesh[2] * 0.86))
        s.on(BODY, "front", 3, 10, 4, 10, hr, -0.05)
        s.px(BODY, "front", 2, 10, tone(hr, 0.1)); s.px(BODY, "front", 5, 10, tone(hr, -0.1))
        s.on(BODY, "front", 3, 11, 4, 11, hr, -0.12)
        s.box(*SHAFT, flesh, "skin")
        for side in ("front", "back", "left", "right"):
            s.on(SHAFT, side, 0, 0, 1, 0, flesh, -0.12)               # in the shadow of the hair
            s.on(SHAFT, side, 0, 2, 1, 2, flesh, -0.16)               # the fold of the foreskin
            s.on(SHAFT, side, 0, 3, 1, 3, tip, 0.0)
        s.px(SHAFT, "front", 0, 1, tone(flesh, 0.12)); s.px(SHAFT, "front", 0, 3, tone(tip, 0.14))
        s.px(SHAFT, "left", 1, 1, tone(flesh, -0.2))                  # a vein
        s.on(SHAFT, "bottom", 0, 0, 1, 1, tip, -0.08)
        s.px(SHAFT, "bottom", 0, 0, tone(tip, -0.3))
        sac = tone(flesh, -0.1)
        s.box(*SAC, sac, "skin")
        for side in ("front", "back"):
            s.px(SAC, side, 1, 0, tone(sac, -0.16)); s.px(SAC, side, 1, 1, tone(sac, -0.22))   # the seam between the two
            s.px(SAC, side, 0, 0, tone(sac, 0.1))
        s.on(SAC, "bottom", 0, 0, 2, 1, sac, -0.22)
        s.px(SAC, "front", 2, 1, tone(hr, 0.25))
        s.on(BODY, "front", 1, 3, 6, 3, skin, -0.1)
        s.px(BODY, "front", 3, 3, tone(skin, -0.02)); s.px(BODY, "front", 4, 3, tone(skin, -0.02))
        s.px(BODY, "front", 1, 2, tone(skin, -0.2)); s.px(BODY, "front", 6, 2, tone(skin, -0.24))
        if age == "elder":
            s.on(BODY, "front", 2, 8, 5, 8, skin, -0.1)               # a belly
        elif p["beard"]:
            for x, y in ((3, 1), (4, 2), (3, 4), (4, 5)):
                s.px(BODY, "front", x, y, tone(skin, -0.22))


def person(name, stripped=False):
    female, age, skirt, p = PEOPLE[name]
    s = Skin()
    head(s, p, female, age)
    if stripped:
        bare(s, p, female, age)
    else:
        clothed(s, p, female, skirt)
    s.box(*CANE, (116, 80, 46), "skin")
    s.on(CANE, "front", 0, 0, 0, 1, (70, 48, 30), 0.0)
    return s.image()


# trade: (hat, apron, sash). CitizenRenderer.JOBS lists the same names.
JOBS = {
    "armorer": (None, (58, 58, 66), None),
    "butcher": ((240, 240, 240), (232, 228, 220), None),
    "cartographer": (None, None, (212, 170, 60)),
    "cleric": ((122, 58, 150), None, (150, 84, 176)),
    "farmer": ((222, 190, 96), (120, 84, 48), None),
    "fisherman": ((60, 120, 130), None, (150, 110, 70)),
    "fletcher": ((74, 120, 56), None, (120, 84, 48)),
    "leatherworker": (None, (134, 88, 50), None),
    "librarian": ((150, 40, 40), None, None),
    "mason": (None, (96, 98, 104), None),
    "shepherd": ((134, 98, 62), None, (230, 222, 200)),
    "toolsmith": (None, (40, 40, 44), None),
    "weaponsmith": (None, (70, 52, 44), None),
    "dealer": (None, None, None),
    "mechanic": ((240, 140, 30), (36, 84, 160), None),
}


def job(name):
    hat, apron, sash = JOBS[name]
    s = Skin()
    if hat:
        s.on(HEAD, "top", 0, 0, 7, 7, hat, 0.05, "cloth")
        for side in ("front", "back", "left", "right"):
            s.on(HEAD, side, 0, 0, 7, 0, hat, -0.06, "cloth")
        s.on(HEAD, "front", 0, 1, 7, 1, hat, -0.28)
    if apron:
        s.on(BODY, "front", 1, 2, 6, 10, apron, 0.0, "cloth")
        s.on(BODY, "front", 2, 0, 2, 1, apron, -0.15); s.on(BODY, "front", 5, 0, 5, 1, apron, -0.2)
        s.on(BODY, "front", 3, 7, 4, 8, apron, -0.22)
        s.on(BODY, "back", 0, 5, 7, 5, apron, -0.15)
        s.band(BODY, 5, 5, apron, -0.15, None, ("left", "right"))
    if sash:
        for i in range(8):
            for face_name in ("front", "back"):
                s.px(BODY, face_name, i, 1 + i, sash); s.px(BODY, face_name, i, 2 + i, tone(sash, -0.2))
    if name == "butcher":
        s.px(BODY, "front", 2, 5, (170, 40, 40)); s.px(BODY, "front", 5, 8, (150, 34, 36)); s.px(BODY, "front", 4, 4, (186, 60, 56))
    elif name == "librarian":
        for x in (1, 2, 5, 6):
            s.px(HEAD, "front", x, 5, (60, 50, 44))
        s.px(HEAD, "front", 3, 4, (60, 50, 44)); s.px(HEAD, "front", 4, 4, (60, 50, 44))
    elif name == "weaponsmith":
        s.on(HEAD, "front", 0, 3, 7, 3, (30, 28, 28), 0.0); s.on(HEAD, "front", 5, 4, 6, 4, (30, 28, 28), 0.0)
        for side in ("back", "left", "right"):
            s.on(HEAD, side, 0, 3, 7, 3, (30, 28, 28), -0.05)
    elif name == "fletcher":
        s.px(HEAD, "right", 6, 0, (230, 60, 50)); s.px(HEAD, "top", 0, 5, (230, 60, 50))
    elif name == "dealer":
        s.on(BODY, "front", 3, 0, 4, 6, (240, 240, 240), 0.0)
        s.on(BODY, "front", 3, 1, 4, 5, (180, 30, 40), 0.0, "cloth"); s.px(BODY, "front", 3, 6, (140, 22, 32)); s.px(BODY, "front", 4, 6, (240, 240, 240))
        s.on(BODY, "front", 0, 0, 2, 9, (30, 40, 78), 0.0, "cloth"); s.on(BODY, "front", 5, 0, 7, 9, (30, 40, 78), -0.05, "cloth")
        s.on(BODY, "back", 0, 0, 7, 9, (30, 40, 78), -0.04, "cloth")
        s.band(BODY, 0, 9, (30, 40, 78), -0.05, "cloth", ("left", "right"))
    return s.image()


def main():
    os.makedirs(os.path.join(OUT, "job"), exist_ok=True)
    for name, (female, age, skirt, p) in PEOPLE.items():
        person(name).save(os.path.join(OUT, name + ".png"))
        if age != "child":
            person(name, stripped=True).save(os.path.join(OUT, name + "_bare.png"))
    for name in JOBS:
        job(name).save(os.path.join(OUT, "job", name + ".png"))
    print("wrote %d citizens and %d trades" % (len(PEOPLE), len(JOBS)))


if __name__ == "__main__":
    main()
