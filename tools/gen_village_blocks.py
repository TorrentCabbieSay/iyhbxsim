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
                  car_dealer, garage_mechanic):
        build()
    for egg in ("car_dealer_spawn_egg", "garage_mechanic_spawn_egg"):
        write_json({"parent": "minecraft:item/template_spawn_egg"}, ASSETS, "models", "item", egg + ".json")
    names()
    print("village blocks and shopkeepers written")


if __name__ == "__main__":
    main()
