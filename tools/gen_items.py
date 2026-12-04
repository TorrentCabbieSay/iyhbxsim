"""Item and block textures and data files for the workshop items. Run from the repository root (needs pillow)."""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import block_art
import item_icons

ASSETS = "src/main/resources/assets/golfgti"
DATA = "src/main/resources/data/golfgti"


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def item(name, sprite, model=True):
    """Writes a 32x32 icon and, unless another script owns it, its generated-item model."""
    save(sprite.image(), "%s/textures/item/%s.png" % (ASSETS, name))
    if model:
        write("%s/models/item/%s.json" % (ASSETS, name), {"parent": "minecraft:item/generated", "textures": {"layer0": "golfgti:item/" + name}})


for name, make in (("car_key", item_icons.car_key), ("jack", item_icons.jack), ("spare_wheel", item_icons.spare_wheel),
                   ("tyre_set", item_icons.tyre_set), ("brake_pads", item_icons.brake_pads), ("coolant", item_icons.coolant)):
    item(name, make())
# weapons are held like tools
for name, make in (("longsword", item_icons.longsword), ("battle_axe", item_icons.battle_axe), ("flanged_mace", item_icons.flanged_mace)):
    item(name, make(), model=False)
    write("%s/models/item/%s.json" % (ASSETS, name), {"parent": "minecraft:item/handheld", "textures": {"layer0": "golfgti:item/" + name}})
# icons whose models are written elsewhere (or committed by hand)
item("fuel_canister", item_icons.fuel_canister(), model=False)
item("owners_manual", item_icons.owners_manual(), model=False)

# ---- fuel pump block: a period pump with a plinth, display head, roof lamp plate and a nozzle holster on each side
for tex_name, sprite in block_art.pump_textures().items():
    save(sprite.image(), "%s/textures/block/%s.png" % (ASSETS, tex_name))
write("%s/models/block/fuel_pump.json" % ASSETS, block_art.pump_model())
write("%s/models/item/fuel_pump.json" % ASSETS, {"parent": "golfgti:block/fuel_pump"})
write("%s/blockstates/fuel_pump.json" % ASSETS, {"variants": {
    "facing=north": {"model": "golfgti:block/fuel_pump"}, "facing=east": {"model": "golfgti:block/fuel_pump", "y": 90},
    "facing=south": {"model": "golfgti:block/fuel_pump", "y": 180}, "facing=west": {"model": "golfgti:block/fuel_pump", "y": 270}}})
write("%s/loot_table/blocks/fuel_pump.json" % DATA, {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "golfgti:fuel_pump"}],
                                                                                         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
# Every pickaxe-mineable block of the mod, including those of the other generators and of Village.java.
PICKAXE = ["fuel_pump", "customs_workbench", "customs_floor", "customs_sign", "timing_line", "timing_sector", "stage_start", "stage_finish",
           "dealership_sign", "price_board", "key_cabinet", "showroom_tile", "tyre_stack", "tool_chest", "oil_drum",
           "traffic_cone", "roller_shutter"]
write("src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json",
      {"replace": False, "values": ["golfgti:" + b for b in PICKAXE]})
write("src/main/resources/data/minecraft/tags/block/mineable/axe.json", {"replace": False, "values": ["golfgti:dealer_desk"]})


def shaped(name, pattern, keys, count=1):
    write("%s/recipe/%s.json" % (DATA, name), {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                                              "key": {k: ({"tag": v[1:]} if v.startswith("#") else {"item": v}) for k, v in keys.items()},
                                              "result": {"id": "golfgti:" + name, "count": count}})


shaped("car_key", ["N ", " I"], {"N": "minecraft:iron_nugget", "I": "minecraft:iron_ingot"})
shaped("jack", [" I ", "IRI", "III"], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone"})
shaped("spare_wheel", ["LLL", "LIL", "LLL"], {"L": "minecraft:leather", "I": "minecraft:iron_ingot"})
shaped("tyre_set", ["LL", "LL"], {"L": "minecraft:leather"})
shaped("brake_pads", ["CC", "II"], {"C": "#minecraft:coals", "I": "minecraft:iron_nugget"}, 2)
shaped("coolant", ["L", "B"], {"L": "minecraft:lapis_lazuli", "B": "minecraft:water_bucket"})
shaped("fuel_pump", ["IGI", "IBI", "IRI"], {"I": "minecraft:iron_ingot", "G": "minecraft:glass", "B": "minecraft:bucket", "R": "minecraft:redstone_block"})
# Not the vanilla sword and axe: the blade is laid slantwise, the axe has a full row of iron
shaped("longsword", ["  I", " I ", "S  "], {"I": "minecraft:iron_ingot", "S": "minecraft:stick"})
shaped("battle_axe", ["III", "IS ", " S "], {"I": "minecraft:iron_ingot", "S": "minecraft:stick"})
shaped("flanged_mace", [" B ", " I ", " S "], {"B": "minecraft:iron_block", "I": "minecraft:iron_ingot", "S": "minecraft:stick"})
print("ok")
