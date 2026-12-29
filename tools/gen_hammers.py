"""Gives Just Hammers' iron hammers our metals' colours and writes their models, recipes, tags and names.

The art stays in Just Hammers' jar: the game itself swaps the seven greys of its iron for a palette made here, so
shapes, handles and fittings are exactly the original's in every size. On top lies a layer of our own pixels, DETAIL,
painted once per metal and cut to the metal each size shows.

Usage: python3 tools/gen_hammers.py [libs folder]"""
import json
from gen_alloy_assets import ASSETS, DATA, art, picture, save
from PIL import Image

# the greys of Just Hammers' iron, darkest to lightest
IRON = ["353535", "5e5e5e", "727272", "a8a8a8", "c9c9c9", "d8d8d8", "ffffff"]
# the same seven steps in each metal
METALS = {
    "copper": ("Copper", ["6d3421", "8a4129", "9c4e31", "c15a36", "e77c56", "fc9982", "ffc9b0"]),
    "blister_steel": ("Blister Steel", ["1b2028", "363f4b", "4a5764", "6b7a87", "8c9ca6", "b4c2ca", "eef5f6"]),
    "thaumium": ("Thaumium", ["1e1636", "382a63", "463577", "6552a5", "806cbd", "a995dc", "e2d8fb"]),
    "void": ("Void Metal", ["07040d", "130b22", "1c1030", "2c1a49", "3f2869", "55378a", "8a66c8"]),
    "sentient": ("Sentient", ["0f2a30", "1d4e57", "286670", "3f8a93", "5cb0b5", "93dcdb", "defaf7"]),
    "sentient_active": (None, ["0c3b3e", "146a66", "1a857d", "24a598", "38c9b8", "6fe8d8", "c8fff4"]),
}
# Painted over the head, rows 0 to 9 of the picture. Digits are steps of the metal's own seven, letters come from ACCENTS.
DETAIL = {
    "copper": """
................
.........5......
..........4.a...
........4...ba..
.........5..ab..
.......a..3...a.
..........ab....
..........bca.b.
............ca..
............c...""",
    "blister_steel": """
................
................
.........6......
........6.1.....
.........1......
............6...
...........6.1..
............1...
................
................""",
    "thaumium": """
................
........g.......
........l.......
.........l1.....
..........l1....
...........l1...
............l...
............g...
................
................""",
    "void": """
................
........m.......
........nm......
..........m.0...
........0..nm...
...........m....
.........0.mn...
.............m..
............m...
................""",
    "sentient": """
................
........v.......
........v.......
.......v.v......
..........w.....
..........vv....
.........v..v...
............v...
............v...
................""",
}
DETAIL["sentient_active"] = DETAIL["sentient"]
ACCENTS = {"copper": {"a": "4fab90", "b": "7fd6b4", "c": "2f7a68"}, "blister_steel": {}, "thaumium": {"l": "e9dcff", "g": "f2cf6b"},
           "void": {"m": "a63fd6", "n": "eab0ff"}, "sentient": {"v": "17505a", "w": "35b9c4"}, "sentient_active": {"v": "d4fff7", "w": "ffffff"}}
SIZES = {"": "", "impact_": "Impact ", "reinforced_": "Reinforced ", "reinforced_impact_": "Reinforced Impact ", "destructor_": "Destructor "}


def palette(name, colors):
    image = Image.new("RGBA", (len(colors), 1))
    for x, c in enumerate(colors):
        image.putpixel((x, 0), (*bytes.fromhex(c), 255))
    picture(ASSETS / f"textures/palette/hammer/{name}.png", image)


def detail(metal, size):
    """Only where the original shows metal, so bands, caps and cores stay on top."""
    head, out = art("just-hammers", f"item/iron_{size}hammer"), Image.new("RGBA", (16, 16))
    colors = {str(i): c for i, c in enumerate(METALS[metal][1])} | ACCENTS[metal]
    for y, row in enumerate(DETAIL[metal].strip("\n").split("\n")):
        for x, c in enumerate(row):
            if c != "." and "%02x%02x%02x" % head.getpixel((x, y))[:3] in IRON and head.getpixel((x, y))[3]:
                out.putpixel((x, y), (*bytes.fromhex(colors[c]), 255))
    return out


palette("iron", IRON)
for metal, (_, colors) in METALS.items():
    palette(metal, colors)
save(ASSETS.parent / "minecraft/atlases/items.json", {"sources": [{
    "type": "minecraft:paletted_permutations", "palette_key": "bloodforge:palette/hammer/iron", "separator": "_bloodforge_",
    "textures": [f"justhammers:item/iron_{size}hammer" for size in SIZES],
    "permutations": {metal: f"bloodforge:palette/hammer/{metal}" for metal in METALS}}]})

INGOT = {"copper": "#minecraft:copper_tool_materials", "blister_steel": "#creativeengineering:steel_grade", "thaumium": "#c:ingots/thaumium", "void": "#c:ingots/void_metal"}
BLOCK = {"copper": "#c:storage_blocks/copper", "blister_steel": "#bloodforge:steel_grade_blocks", "thaumium": "#c:storage_blocks/thaumium", "void": "#c:storage_blocks/void_metal"}
CORE = {"impact_": "impact_core", "reinforced_": "reinforced_core", "reinforced_impact_": "reinforced_impact_core", "destructor_": "destructor_core"}
MOD = {"blister_steel": "creativeengineering", "thaumium": "thaumaturge", "void": "thaumaturge", "sentient": "neovitae"}
GEMS = ["petty", "lesser", "common", "greater", "grand"]

lang_path = ASSETS / "lang/en_us.json"
lang = json.loads(lang_path.read_text())
names = []
for metal, (title, *_) in METALS.items():
    for (size, word), gem in zip(SIZES.items(), GEMS):
        name = f"{metal.removesuffix('_active')}_{size}hammer" + ("_active" if title is None else "")
        save(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {
            "layer0": f"justhammers:item/iron_{size}hammer_bloodforge_{metal}", "layer1": f"bloodforge:item/hammer/{name}"}})
        picture(ASSETS / f"textures/item/hammer/{name}.png", detail(metal, size))
        if title is None:
            continue
        names.append(f"bloodforge:{name}")
        lang[f"item.bloodforge.{name}"] = f"{title} {word}Hammer"
        plain = {"type": "minecraft:model", "model": f"bloodforge:item/{name}"}
        save(ASSETS / f"items/{name}.json", {"model": plain if metal != "sentient" else {
            "type": "minecraft:select", "property": "minecraft:component", "component": "neovitae:sigil_activated",
            "cases": [{"when": True, "model": {"type": "minecraft:model", "model": f"bloodforge:item/{name}_active"}}], "fallback": plain}})
        conditions = [{"type": "bloodforge:feature", "feature": "hammers"}] + [{"type": "neoforge:mod_loaded", "modid": MOD[metal]} for _ in range(metal in MOD)]
        if metal == "sentient":
            recipe = {"type": "neovitae:hellfire_forge_transform", "catalysts": [f"neovitae:spiritus_gem_{gem}"], "transformInput": f"justhammers:iron_{size}hammer",
                      "output": {"id": f"bloodforge:{name}"}, "minDrain": 0.0, "drain": 0.0}
        else:
            recipe = {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["aca" if size else "aba", " ba", " b "],
                      "key": {"a": BLOCK[metal] if size else INGOT[metal], "b": "#c:rods/wooden"} | ({"c": f"justhammers:{CORE[size]}"} if size else {}),
                      "result": {"id": f"bloodforge:{name}"}}
        save(DATA / f"bloodforge/recipe/hammers/{name}.json", {"neoforge:conditions": conditions, **recipe})
save(DATA / "bloodforge/tags/item/hammers.json", {"values": [{"id": n, "required": False} for n in names]})
save(DATA / "bloodforge/tags/item/steel_grade_blocks.json", {"values": [{"id": f"#c:storage_blocks/{m}", "required": False} for m in ("blister_steel", "steel")]})
for tag in ("justhammers/tags/item/hammer", "minecraft/tags/item/pickaxes", *(f"minecraft/tags/item/enchantable/{e}" for e in ("mining", "mining_loot", "durability", "vanishing"))):
    path = DATA / f"{tag}.json"
    values = json.loads(path.read_text())["values"] if path.exists() else []
    save(path, {"values": values + (["#bloodforge:hammers"] if "#bloodforge:hammers" not in values else [])})
lang["bloodforge.configuration.hammers"] = "Hammers"
lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
print(len(names), "hammers")
