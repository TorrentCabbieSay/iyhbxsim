"""The furniture and the people of the village car shop and garage.

Writes, for the nine blocks (dealership sign, price board, key cabinet, showroom tile, tyre stack, tool chest,
oil drum, traffic cone, roller shutter): textures, block and item models, blockstates, loot tables and recipes;
for the two shopkeepers (car dealer, garage mechanic): their skins and spawn egg models; and the names of all
of them in both language files.

Models are drawn facing north; faces without a "uv" take the part of the texture they lie over, so each
texture is painted where its box stands. The boxes that can be walked into are repeated in Village.java.

Needs Pillow:  python3 tools/gen_village_blocks.py
"""
import json
import os
import random

from PIL import Image, ImageDraw

import block_art
import block_art2
import block_art3
import block_art4
import dancer_art
import item_icons
import skin_chars

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "golfgti")
DATA = os.path.join(ROOT, "data", "golfgti")
SIDES = ("north", "south", "east", "west")


def write_json(obj, *path):
    p = os.path.join(*path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def save(img, *path):
    p = os.path.join(ASSETS, "textures", *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def shade(colour, by):
    return tuple(max(0, min(255, c + by)) for c in colour[:3]) + (255,)


def canvas(base, spread, seed, size=16):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    for x in range(size):
        for y in range(size):
            img.putpixel((x, y), shade(base, rnd.randint(-spread, spread)))
    return img


def rect(img, x0, y0, x1, y1, colour, spread=0, seed=1):
    """Fills x0..x1, y0..y1 inclusive."""
    rnd = random.Random(seed)
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            img.putpixel((x, y), shade(colour, rnd.randint(-spread, spread) if spread else 0))


# ---------------------------------------------------------------- models

def element(box, faces, shade_faces=True):
    """box = (x0, y0, z0, x1, y1, z1); faces = {side: texture or (texture, uv)}."""
    out = {"from": list(box[:3]), "to": list(box[3:]), "faces": {}}
    if not shade_faces:
        out["shade"] = False
    for side, tex in faces.items():
        if isinstance(tex, tuple):
            out["faces"][side] = {"uv": list(tex[1]), "texture": "#" + tex[0]}
        else:
            out["faces"][side] = {"texture": "#" + tex}
    return out


def faces(side="side", up="top", down=None, **over):
    f = {s: side for s in SIDES}
    f["up"] = up
    f["down"] = down or up
    f.update(over)
    return {k: v for k, v in f.items() if v}


def model(name, textures, elements, particle=None):
    tex = {k: "golfgti:block/" + v for k, v in textures.items()}
    tex["particle"] = "golfgti:block/" + (particle or next(iter(textures.values())))
    write_json({"parent": "minecraft:block/block", "textures": tex, "elements": elements}, ASSETS, "models", "block", name + ".json")


def facing_state(name):
    write_json({"variants": {"facing=" + side: dict({"model": "golfgti:block/" + name}, **({"y": y} if y else {}))
                             for side, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}},
               ASSETS, "blockstates", name + ".json")


def block_item(name):
    write_json({"parent": "golfgti:block/" + name}, ASSETS, "models", "item", name + ".json")


def loot(name, entry=None):
    entry = entry or {"type": "minecraft:item", "name": "golfgti:" + name}
    write_json({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry],
                                                     "conditions": [{"condition": "minecraft:survives_explosion"}]}]},
               DATA, "loot_table", "blocks", name + ".json")


def recipe(name, pattern, key, count=1):
    write_json({"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                "key": {k: {"item": "minecraft:" + v} for k, v in key.items()},
                "result": {"id": "golfgti:" + name, "count": count}}, DATA, "recipe", name + ".json")


# ---------------------------------------------------------------- the car shop

def save_all(textures):
    for name, sprite in textures.items():
        save(sprite.image(), "block", name + ".png")


def dealership_sign():
    """A lit board three blocks wide, hung by its middle block: CARS in neon on blue between two little cars."""
    save(block_art4.sign_sheet().image(), "block", "dealership_sign.png")
    casing = ("all", [0, 3, 12, 3.75])
    end = ("all", [0, 3, 0.75, 4.25])
    model("dealership_sign", {"all": "dealership_sign"}, [element(
        (-16, 3, 13, 32, 13, 16),
        {"north": ("all", [0, 0, 12, 2.5]), "south": ("all", [0, 3, 12, 4.25]), "east": end, "west": end, "up": casing, "down": casing},
        shade_faces=False)])
    facing_state("dealership_sign")
    save(item_icons.dealership_sign_icon().image(), "item", "dealership_sign.png")
    write_json({"parent": "minecraft:item/generated", "textures": {"layer0": "golfgti:item/dealership_sign"}}, ASSETS, "models", "item", "dealership_sign.json")
    loot("dealership_sign")
    recipe("dealership_sign", ["GGG", "BRW", "III"], {"G": "glass_pane", "B": "blue_dye", "R": "glowstone_dust", "W": "white_dye", "I": "iron_nugget"})


def price_board():
    """A price card on a stand beside a car on show."""
    save_all(block_art4.price_board_textures())
    write_json(block_art4.price_board_model(), ASSETS, "models", "block", "price_board.json")
    facing_state("price_board")
    block_item("price_board")
    loot("price_board")
    recipe("price_board", ["PPP", "PKP", " S "], {"P": "paper", "K": "black_dye", "S": "stick"})


def key_cabinet():
    """The steel cabinet on the wall behind the desk, its door open on rows of keys."""
    save_all(block_art4.key_cabinet_textures())
    write_json(block_art4.key_cabinet_model(), ASSETS, "models", "block", "key_cabinet.json")
    facing_state("key_cabinet")
    block_item("key_cabinet")
    loot("key_cabinet")
    recipe("key_cabinet", ["III", "IHI", "III"], {"I": "iron_nugget", "H": "tripwire_hook"})


def showroom_tile():
    """Polished chequered floor."""
    save(block_art.showroom_tile().image(), "block", "showroom_tile.png")
    write_json({"parent": "minecraft:block/cube_all", "textures": {"all": "golfgti:block/showroom_tile"}}, ASSETS, "models", "block", "showroom_tile.json")
    write_json({"variants": {"": {"model": "golfgti:block/showroom_tile"}}}, ASSETS, "blockstates", "showroom_tile.json")
    block_item("showroom_tile")
    loot("showroom_tile")
    recipe("showroom_tile", ["WG", "GW"], {"W": "white_concrete", "G": "gray_concrete"}, 4)


# ---------------------------------------------------------------- the garage

def tyre_stack():
    """One to three tyres lying flat."""
    save_all(block_art.tyre_stack_textures())
    variants = {}
    for n, mdl in block_art.tyre_stack_models().items():
        write_json(mdl, ASSETS, "models", "block", "tyre_stack_%d.json" % n)
        variants["tyres=%d" % n] = {"model": "golfgti:block/tyre_stack_%d" % n}
    write_json({"variants": variants}, ASSETS, "blockstates", "tyre_stack.json")
    write_json({"parent": "golfgti:block/tyre_stack_2"}, ASSETS, "models", "item", "tyre_stack.json")
    counts = [{"function": "minecraft:set_count", "count": n, "add": False,
               "conditions": [{"condition": "minecraft:block_state_property", "block": "golfgti:tyre_stack", "properties": {"tyres": str(n)}}]}
              for n in (2, 3)]
    loot("tyre_stack", {"type": "minecraft:item", "name": "golfgti:tyre_stack", "functions": counts})
    recipe("tyre_stack", [" K ", "K K", " K "], {"K": "dried_kelp"}, 2)


def tool_chest():
    """A red roller cabinet: four drawers, a worktop with a spanner left on it, castors."""
    save_all(block_art3.chest_textures())
    write_json(block_art3.chest_model(), ASSETS, "models", "block", "tool_chest.json")
    facing_state("tool_chest")
    block_item("tool_chest")
    loot("tool_chest")
    recipe("tool_chest", ["RRR", "ICI", "I I"], {"R": "red_dye", "I": "iron_ingot", "C": "chest"})


def oil_drum():
    """A blue steel drum with rolled hoops and a yellow label."""
    save_all(block_art2.oil_drum_textures())
    write_json(block_art2.oil_drum_model(), ASSETS, "models", "block", "oil_drum.json")
    facing_state("oil_drum")
    block_item("oil_drum")
    loot("oil_drum")
    recipe("oil_drum", ["IBI", "I I", "III"], {"I": "iron_ingot", "B": "blue_dye"}, 2)


def traffic_cone():
    """An orange cone with a white band on a black foot."""
    save_all(block_art3.cone_textures())
    write_json(block_art3.cone_model(), ASSETS, "models", "block", "traffic_cone.json")
    facing_state("traffic_cone")
    block_item("traffic_cone")
    loot("traffic_cone")
    recipe("traffic_cone", [" O ", "OWO"], {"O": "orange_wool", "W": "white_wool"}, 4)


def roller_shutter():
    """Slats of a garage door: a sheet of rolled slats between two guide rails."""
    save_all(block_art4.roller_shutter_textures())
    write_json(block_art4.roller_shutter_model(), ASSETS, "models", "block", "roller_shutter.json")
    facing_state("roller_shutter")
    block_item("roller_shutter")
    loot("roller_shutter")
    recipe("roller_shutter", ["NNN", "III", "NNN"], {"N": "iron_nugget", "I": "iron_ingot"}, 8)


# ---------------------------------------------------------------- the shopkeepers

def car_dealer():
    save(skin_chars.car_dealer(), "entity", "npc", "car_dealer.png")


def garage_mechanic():
    save(skin_chars.garage_mechanic(), "entity", "npc", "garage_mechanic.png")


# ---------------------------------------------------------------- the Vanilla Unicorn

GLYPHS = {
    "V": ["10001", "10001", "10001", "10001", "01010", "01010", "00100"],
    "A": ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    "N": ["10001", "11001", "10101", "10101", "10011", "10001", "10001"],
    "I": ["01110", "00100", "00100", "00100", "00100", "00100", "01110"],
    "L": ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    "U": ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    "C": ["01110", "10001", "10000", "10000", "10000", "10001", "01110"],
    "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    "R": ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
}


def unicorn_sign():
    """A lit board three blocks wide and one high, hung by its middle block: VANILLA UNICORN in pink neon beside a unicorn's head.

    256x256 sheet at 4 px a model unit: the board in the top left 192x64, its back below it, the casing strip at y 132..144.
    """
    from PIL import ImageFilter
    night, pink, white = (22, 10, 34, 255), (255, 84, 170, 255), (255, 226, 240, 255)
    sheet = Image.new("RGBA", (256, 256), night)
    tubes = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(tubes)
    for row, word in enumerate(("VANILLA", "UNICORN")):
        for i, ch in enumerate(word):
            for r, bits in enumerate(GLYPHS[ch]):
                for c, b in enumerate(bits):
                    if b == "1":
                        x, y = 60 + i * 18 + c * 3, 8 + row * 27 + r * 3
                        d.rectangle((x, y, x + 2, y + 2), fill=pink)
    # the unicorn's head in outline, looking right, its horn in gold
    d.line(((14, 56), (14, 34), (22, 22), (36, 20), (46, 30), (50, 42), (44, 46), (34, 40), (30, 56)), fill=white, width=2)
    d.line(((22, 22), (20, 12), (28, 20)), fill=white, width=2)                                               # ear
    d.line(((34, 20), (46, 4)), fill=(255, 214, 100, 255), width=3)                                           # horn
    d.rectangle((36, 28, 38, 30), fill=pink)                                                                  # eye
    d.line(((14, 34), (8, 44), (10, 56)), fill=pink, width=2)                                                 # mane
    glow = tubes.filter(ImageFilter.GaussianBlur(3))
    sheet.alpha_composite(glow)
    sheet.alpha_composite(tubes)
    core = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    dc = ImageDraw.Draw(core)
    for row, word in enumerate(("VANILLA", "UNICORN")):
        for i, ch in enumerate(word):
            for r, bits in enumerate(GLYPHS[ch]):
                for c, b in enumerate(bits):
                    if b == "1":
                        dc.point((60 + i * 18 + c * 3 + 1, 8 + row * 27 + r * 3 + 1), fill=white)
    sheet.alpha_composite(core)
    ImageDraw.Draw(sheet).rectangle((0, 0, 191, 63), outline=(120, 40, 110, 255))
    # outside the board: the back and the casing, plain dark steel
    paint = ImageDraw.Draw(sheet)
    paint.rectangle((0, 64, 255, 255), fill=(34, 30, 44, 255))
    paint.rectangle((192, 0, 255, 63), fill=(34, 30, 44, 255))
    paint.rectangle((0, 64, 191, 127), outline=(58, 52, 72, 255))
    save(sheet, "block", "unicorn_sign.png")
    casing = ("all", [0, 8.25, 12, 9])
    end = ("all", [0, 8.25, 0.75, 12.25])
    model("unicorn_sign", {"all": "unicorn_sign"}, [element(
        (-16, 0, 13, 32, 16, 16),
        {"north": ("all", [0, 0, 12, 4]), "south": ("all", [0, 4, 12, 8]), "east": end, "west": end, "up": casing, "down": casing},
        shade_faces=False)])
    facing_state("unicorn_sign")
    icon = sheet.crop((0, 0, 192, 64)).resize((32, 11), Image.LANCZOS)
    item = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    item.paste(icon, (0, 10))
    save(item, "item", "unicorn_sign.png")
    write_json({"parent": "minecraft:item/generated", "textures": {"layer0": "golfgti:item/unicorn_sign"}}, ASSETS, "models", "item", "unicorn_sign.json")
    loot("unicorn_sign")
    recipe("unicorn_sign", ["GGG", "PRM", "III"], {"G": "glass_pane", "P": "pink_dye", "R": "glowstone_dust", "M": "magenta_dye", "I": "iron_nugget"})


def dance_pole():
    """A polished brass pole, a block high; one is stood on another from the stage to the ceiling."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x, c in ((7, (255, 232, 150)), (8, (214, 168, 70))):
            img.putpixel((x, y), shade(c, -14 if y in (0, 15) else 0))
    for x in range(16):
        for y in range(16):
            if img.getpixel((x, y))[3] == 0:
                img.putpixel((x, y), shade((190, 146, 58), ((x * 7 + y * 3) % 5) * 4 - 8))
    save(img, "block", "dance_pole.png")
    model("dance_pole", {"all": "dance_pole"}, [element((7, 0, 7, 9, 16, 9), {s: ("all", [7, 0, 9, 16]) for s in SIDES} | {"up": ("all", [7, 7, 9, 9]), "down": ("all", [7, 7, 9, 9])})])
    facing_state("dance_pole")
    block_item("dance_pole")
    loot("dance_pole")
    recipe("dance_pole", ["G", "G", "G"], {"G": "gold_ingot"}, 3)


def velvet_rope():
    """A red rope between two brass posts, across the way to the VIP room."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(2):
            img.putpixel((x, y), shade((255, 232, 150) if x == 0 else (214, 168, 70), 18 if y < 2 else (-14 if y == 15 else 0)))
    for x in range(2, 14):
        for y in range(3):
            img.putpixel((x, y), shade((176, 26, 44), (10, 0, -22)[y] + (8 if x % 3 == 0 else 0)))
    for x in range(2, 16):
        for y in range(3, 16):
            img.putpixel((x, y), shade((190, 146, 58), ((x * 7 + y * 3) % 5) * 4 - 8))
    save(img, "block", "velvet_rope.png")
    brass = {s: ("all", [0, 0, 2, 14]) for s in SIDES} | {"up": ("all", [0, 0, 2, 2]), "down": ("all", [0, 14, 2, 16])}
    cloth = {s: ("all", [2, 0, 14, 3]) for s in SIDES} | {"up": ("all", [2, 0, 14, 1]), "down": ("all", [2, 2, 14, 3])}
    model("velvet_rope", {"all": "velvet_rope"}, [
        element((0, 0, 7, 2, 14, 9), brass), element((14, 0, 7, 16, 14, 9), brass), element((2, 9, 7.5, 14, 12, 8.5), cloth)])
    facing_state("velvet_rope")
    block_item("velvet_rope")
    loot("velvet_rope")
    recipe("velvet_rope", ["GWG", "G G"], {"G": "gold_nugget", "W": "red_wool"}, 2)


STAGE_LIGHT_COLOURS = ((255, 79, 176), (79, 216, 255), (160, 96, 255), (255, 176, 64))  # StageLightBlock.COLOURS


def stage_light():
    """A spotlight hung from the ceiling: a stem, a dark can and a lens of the beam's colour, one model a colour."""
    variants = {}
    for i, colour in enumerate(STAGE_LIGHT_COLOURS):
        name = "stage_light_%d" % i
        img = canvas((38, 36, 46), 5, 61 + i)
        # the can's sides: a rim above and below, cooling slots between
        rect(img, 0, 0, 15, 0, (70, 66, 82))
        rect(img, 0, 6, 15, 6, (22, 20, 28))
        for x in range(1, 16, 3):
            rect(img, x, 2, x, 4, (16, 14, 20))
        # the lens, bright in the middle
        rect(img, 8, 8, 15, 15, shade(colour, -70))
        rect(img, 9, 9, 14, 14, shade(colour, -10))
        rect(img, 10, 10, 13, 13, shade(colour, 60))
        rect(img, 11, 11, 12, 12, (255, 255, 255))
        save(img, "block", name + ".png")
        can = {s: ("all", [0, 0, 6, 7]) for s in SIDES} | {"up": ("all", [0, 8, 6, 14]), "down": ("all", [0, 8, 6, 14])}
        stem = {s: ("all", [6, 8, 8, 10]) for s in SIDES}
        model(name, {"all": name}, [
            element((7, 14, 7, 9, 16, 9), stem),
            element((5, 7, 5, 11, 14, 11), can),
            element((6, 6, 6, 10, 7, 10), {s: ("all", [8, 8, 12, 9]) for s in SIDES} | {"down": ("all", [8, 8, 16, 16])}, shade_faces=False)])
        for side in SIDES:
            variants["colour=%d,facing=%s" % (i, side)] = {"model": "golfgti:block/" + name}
    write_json({"variants": variants}, ASSETS, "blockstates", "stage_light.json")
    write_json({"parent": "golfgti:block/stage_light_0"}, ASSETS, "models", "item", "stage_light.json")
    loot("stage_light")
    recipe("stage_light", ["III", "IGI", " P "], {"I": "iron_nugget", "G": "glowstone_dust", "P": "glass_pane"}, 2)


def club_speaker():
    """A loudspeaker cabinet: black vinyl, a bass cone and a tweeter behind cloth, a lamp that is lit while it plays."""
    side = canvas((30, 28, 34), 4, 71)
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        side.putpixel((x, y), (92, 88, 100, 255))
    rect(side, 5, 7, 10, 8, (14, 12, 16))                                       # a carrying grip
    save(side, "block", "club_speaker_side.png")
    states = {}
    for on in (True, False):
        name = "club_speaker" if on else "club_speaker_off"
        front = canvas((24, 22, 28), 3, 72)
        rect(front, 0, 0, 15, 0, (60, 56, 68)); rect(front, 0, 15, 15, 15, (60, 56, 68))
        rect(front, 0, 0, 0, 15, (60, 56, 68)); rect(front, 15, 0, 15, 15, (60, 56, 68))
        for cx, cy, radius in ((7.5, 9.5, 4.6), (7.5, 3.0, 1.6)):
            for x in range(16):
                for y in range(16):
                    d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                    if d <= radius:
                        ring = d / radius
                        front.putpixel((x, y), shade((70, 68, 78), int(-46 * (1 - ring)) + (18 if ring > 0.8 else 0)))
        front.putpixel((13, 2), (255, 79, 176, 255) if on else (70, 30, 54, 255))
        save(front, "block", name + "_front.png")
        write_json({"parent": "minecraft:block/orientable", "textures": {
            "top": "golfgti:block/club_speaker_side", "side": "golfgti:block/club_speaker_side", "front": "golfgti:block/%s_front" % name}},
            ASSETS, "models", "block", name + ".json")
        for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            states["facing=%s,on=%s" % (facing, "true" if on else "false")] = dict({"model": "golfgti:block/" + name}, **({"y": y} if y else {}))
    write_json({"variants": states}, ASSETS, "blockstates", "club_speaker.json")
    block_item("club_speaker")
    loot("club_speaker")
    recipe("club_speaker", ["WWW", "WNW", "WWW"], {"W": "black_wool", "N": "note_block"})


def stage_curtain():
    """A drop of red velvet in folds, a few pixels thick, hung against the wall behind a stage."""
    img = Image.new("RGBA", (16, 16))
    folds = (-34, -12, 10, 22, 6, -18, -40, -16, 8, 24, 10, -14, -36, -10, 12, 0)
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), shade((150, 20, 44), folds[x] + (-10 if y == 15 else 0) + ((x * 5 + y * 3) % 4) * 2))
    save(img, "block", "stage_curtain.png")
    edge = ("all", [0, 0, 2, 16])
    model("stage_curtain", {"all": "stage_curtain"}, [element(
        (0, 0, 14, 16, 16, 16), {"north": "all", "south": "all", "east": edge, "west": edge, "up": ("all", [0, 0, 16, 2]), "down": ("all", [0, 14, 16, 16])})])
    facing_state("stage_curtain")
    block_item("stage_curtain")
    loot("stage_curtain")
    recipe("stage_curtain", ["WWW", "WWW"], {"W": "red_wool"}, 6)


def flat_item(name, rows, colours):
    """An item drawn from rows of letters, each a colour; a dot is clear."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), tuple(colours[c]) + (255,))
    save(img, "item", name + ".png")
    write_json({"parent": "minecraft:item/generated", "textures": {"layer0": "golfgti:item/" + name}}, ASSETS, "models", "item", name + ".json")


def vip_room():
    """What the VIP room adds for the hand: the pass that opens the rope, and the champagne poured there."""
    flat_item("vip_pass", [
        "................",
        "................",
        ".dddddddddddddd.",
        ".dGGGGGGGGGGGGd.",
        ".dGggggggggggGd.",
        ".dGkgkgkkkgkkGd.",
        ".dGkgkgkgkgkgGd.",
        ".dGkgkgkgkgkkGd.",
        ".dGkkkgkgkgkgGd.",
        ".dGgkggkkkgkgGd.",
        ".dGggggggggggGd.",
        ".dGpppppppppgGd.",
        ".dGGGGGGGGGGGGd.",
        ".dddddddddddddd.",
        "................",
        "................",
    ], {"d": (96, 66, 20), "G": (255, 226, 120), "g": (228, 180, 62), "k": (40, 24, 46), "p": (232, 76, 154)})
    flat_item("champagne", [
        "................",
        ".......yy.......",
        "......yYYy......",
        "......yYYy......",
        "......yyyy......",
        "......dGGd......",
        "......dGgd......",
        ".....dGGggd.....",
        "....dGLGgggd....",
        "....dGLGgggd....",
        "....dwwwwwwd....",
        "....dwppppwd....",
        "....dwwwwwwd....",
        "....dGLGgggd....",
        "....dGGggggd....",
        ".....dddddd.....",
    ], {"y": (214, 168, 70), "Y": (255, 232, 150), "d": (14, 44, 26), "G": (36, 110, 62), "g": (24, 78, 46), "L": (96, 176, 110),
        "w": (236, 226, 190), "p": (232, 76, 154)})


def bartender():
    save(skin_chars.bartender(), "entity", "npc", "bartender.png")


def dancer():
    for look, (name, *_) in enumerate(dancer_art.LOOKS):
        for c, costume in enumerate(dancer_art.COSTUMES):
            save(dancer_art.skin(look, c), "entity", "npc", "dancer_%s_%s.png" % (name, costume))


# ---------------------------------------------------------------- names

NAMES = {
    "block.golfgti.dealership_sign": ("Car Shop Sign", "Вывеска автосалона"),
    "block.golfgti.price_board": ("Price Board", "Стойка с ценником"),
    "block.golfgti.key_cabinet": ("Key Cabinet", "Шкафчик для ключей"),
    "block.golfgti.showroom_tile": ("Showroom Tile", "Плитка автосалона"),
    "block.golfgti.tyre_stack": ("Stack of Tyres", "Стопка покрышек"),
    "block.golfgti.tool_chest": ("Tool Chest", "Инструментальная тележка"),
    "block.golfgti.oil_drum": ("Oil Drum", "Бочка с маслом"),
    "block.golfgti.traffic_cone": ("Traffic Cone", "Дорожный конус"),
    "block.golfgti.roller_shutter": ("Roller Shutter", "Рольставни"),
    "entity.golfgti.car_dealer": ("Car Dealer", "Продавец автосалона"),
    "entity.golfgti.garage_mechanic": ("Garage Mechanic", "Автомеханик"),
    "item.golfgti.car_dealer_spawn_egg": ("Car Dealer Spawn Egg", "Яйцо призыва продавца автосалона"),
    "item.golfgti.garage_mechanic_spawn_egg": ("Garage Mechanic Spawn Egg", "Яйцо призыва автомеханика"),
    "block.golfgti.unicorn_sign": ("Vanilla Unicorn Sign", "Вывеска «Vanilla Unicorn»"),
    "block.golfgti.dance_pole": ("Dance Pole", "Шест для танцев"),
    "entity.golfgti.bartender": ("Bartender", "Бармен"),
    "entity.golfgti.dancer": ("Dancer", "Танцовщица"),
    "item.golfgti.bartender_spawn_egg": ("Bartender Spawn Egg", "Яйцо призыва бармена"),
    "item.golfgti.dancer_spawn_egg": ("Dancer Spawn Egg", "Яйцо призыва танцовщицы"),
    "entity.golfgti.streetwalker": ("Streetwalker", "Ночная бабочка"),
    "item.golfgti.streetwalker_spawn_egg": ("Streetwalker Spawn Egg", "Яйцо призыва ночной бабочки"),
    "golfgti.streetwalker.offer": ("%s: %s emeralds", "%s: %s изумрудов"),
    "golfgti.streetwalker.service.company": ("A kiss and a cuddle", "Поцелуй и объятия"),
    "golfgti.streetwalker.service.quick": ("A quick one", "По-быстрому"),
    "golfgti.streetwalker.service.night": ("The whole night", "На всю ночь"),
    "golfgti.streetwalker.leave": ("Not tonight", "Не сегодня"),
    "message.golfgti.streetwalker_short": ("%s wants %s emeralds for that", "%s хочет за это %s изумрудов"),
    "message.golfgti.streetwalker_coming": ("%s takes your emeralds and comes over", "%s берёт изумруды и подходит"),
    "message.golfgti.streetwalker_refund": ("%s gives your emeralds back", "%s возвращает изумруды"),
    "message.golfgti.streetwalker_done": ("%s leaves you feeling wonderful", "После %s вы чувствуете себя прекрасно"),
    "block.golfgti.velvet_rope": ("Velvet Rope", "Бархатный канат"),
    "item.golfgti.vip_pass": ("Vanilla Unicorn VIP Pass", "VIP-пропуск «Vanilla Unicorn»"),
    "item.golfgti.champagne": ("Champagne", "Шампанское"),
    "entity.golfgti.vip_host": ("VIP Host", "Хозяин VIP-зала"),
    "message.golfgti.vip_only": ("VIP only: the bartender sells passes", "Только для VIP: пропуск продаёт бармен"),
    "message.golfgti.vip_welcome": ("Welcome to the VIP room", "Добро пожаловать в VIP-зал"),
    "message.golfgti.private_dance": ("A private dance: you feel wonderful", "Приватный танец: вы чувствуете себя прекрасно"),
    "message.golfgti.dancer_coming": ("%s is coming over to you", "%s идёт к вам"),
    "gamerule.vanillaUnicornAdult": ("Vanilla Unicorn: adult VIP room", "Vanilla Unicorn: VIP-зал для взрослых"),
    "gamerule.vanillaUnicornAdult.description": ("The VIP room's dancer wears lingerie or goes topless, strips for tips, and a private dance includes a lap dance; streetwalkers come out in the villages at night",
                                                 "Танцовщица VIP-зала в белье или топлес, раздевается за чаевые, а приватный танец включает танец на коленях; по ночам в деревнях выходят ночные бабочки"),
    "block.golfgti.stage_light": ("Stage Light", "Сценический прожектор"),
    "block.golfgti.club_speaker": ("Club Speaker", "Клубная колонка"),
    "block.golfgti.stage_curtain": ("Stage Curtain", "Сценический занавес"),
    "message.golfgti.dancer_busy": ("%s is busy just now", "%s сейчас занята"),
    "message.golfgti.dancer_chosen": ("%s takes the podium", "%s выходит на подиум"),
    "golfgti.dancer.title": ("Choose your dancer", "Выберите танцовщицу"),
    "golfgti.dancer.costume": ("Costume", "Костюм"),
    "golfgti.dancer.costume.sequins": ("Sequins", "Пайетки"),
    "golfgti.dancer.costume.bodysuit": ("Bodysuit", "Боди"),
    "golfgti.dancer.costume.bikini": ("Bikini", "Бикини"),
    "golfgti.dancer.costume.lingerie": ("Lingerie", "Бельё"),
    "golfgti.dancer.costume.topless": ("Topless", "Топлес"),
    "message.golfgti.dancer_tips": ("Tips: %s of %s emeralds", "Чаевые: %s из %s изумрудов"),
    "message.golfgti.dancer_top": ("%s takes her bra off", "%s снимает лифчик"),
    "message.golfgti.dancer_strips": ("%s takes everything off", "%s раздевается догола"),
    "golfgti.dancer.choose": ("Ask for %s", "Позвать: %s"),
    "golfgti.dancer.touch": ("Touch her breast: %s emeralds", "Потрогать её грудь: %s изумрудов"),
    "message.golfgti.dancer_touch": ("%s lets you touch her breast", "%s даёт вам потрогать свою грудь"),
    "subtitles.golfgti.club_music": ("Club music plays", "Играет клубная музыка"),
    "subtitles.golfgti.club_tip": ("Tip taken", "Чаевые приняты"),
    "subtitles.golfgti.melee_swing_light": ("Weapon swings", "Взмах оружия"),
    "subtitles.golfgti.melee_swing_heavy": ("Heavy weapon swings", "Взмах тяжёлого оружия"),
    "subtitles.golfgti.melee_cut": ("Blade cuts flesh", "Клинок рассекает плоть"),
    "subtitles.golfgti.melee_stab": ("Blade stabs flesh", "Клинок вонзается в тело"),
    "subtitles.golfgti.melee_blunt": ("Heavy blow lands", "Тяжёлый удар"),
    "subtitles.golfgti.melee_clang": ("Steel rings", "Звон стали"),
    "subtitles.golfgti.melee_armor_thud": ("Armour dents", "Удар по броне"),
    "subtitles.golfgti.melee_parry": ("Blow parried", "Удар отражён"),
    "subtitles.golfgti.bone_snap": ("Bone snaps", "Хруст кости"),
    "subtitles.golfgti.bandage_wrap": ("Bandage wraps", "Наложена повязка"),
    "subtitles.golfgti.tourniquet_tighten": ("Tourniquet tightens", "Затянут жгут"),
    "subtitles.golfgti.match_strike": ("Fuse lit", "Подожжён фитиль"),
    "subtitles.golfgti.dynamite_throw": ("Dynamite thrown", "Бросок динамита"),
    "subtitles.golfgti.champagne_pop": ("Cork pops", "Хлопок пробки"),
    "subtitles.golfgti.stage_switch": ("Stage switch clunks", "Щёлкает рубильник"),
    "subtitles.golfgti.speaker_on": ("Speaker powers up", "Колонка включается"),
    "subtitles.golfgti.speaker_off": ("Speaker powers down", "Колонка выключается"),
    "entity.golfgti.hit_part": ("Vehicle", "Машина"),
    "entity.golfgti.car_trailer": ("Car Trailer", "Автомобильный прицеп"),
}


def names():
    for i, locale in enumerate(("en_us", "ru_ru")):
        p = os.path.join(ASSETS, "lang", locale + ".json")
        with open(p, encoding="utf-8") as f:
            lang = json.load(f)
        for key, value in NAMES.items():
            lang[key] = value[i]
        with open(p, "w", encoding="utf-8") as f:
            json.dump(lang, f, ensure_ascii=False, indent=2)
            f.write("\n")


def main():
    for build in (dealership_sign, price_board, key_cabinet, showroom_tile, tyre_stack, tool_chest, oil_drum, traffic_cone, roller_shutter,
                  unicorn_sign, dance_pole, velvet_rope, vip_room, stage_light, club_speaker, stage_curtain,
                  car_dealer, garage_mechanic, bartender, dancer):
        build()
    for egg in ("car_dealer_spawn_egg", "garage_mechanic_spawn_egg", "bartender_spawn_egg", "dancer_spawn_egg", "streetwalker_spawn_egg"):
        write_json({"parent": "minecraft:item/template_spawn_egg"}, ASSETS, "models", "item", egg + ".json")
    names()
    print("village blocks and shopkeepers written")


if __name__ == "__main__":
    main()
