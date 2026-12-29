"""Tools, weapons and armour of the alloys: Mekanism's shapes (MIT, tools/mekanism) in the looks the alloys' ingots have.

Usage: python3 tools/gen_gear.py [libs folder]"""
import json, pathlib
from gen_alloy_assets import ASSETS, DATA, LOOK, MODS, light, picture, ramp, save
from PIL import Image

HERE = pathlib.Path(__file__).parent / "mekanism"
TOOLS = {"sword": ("Sword", ["a", "a", "s"]), "pickaxe": ("Pickaxe", ["aaa", " s ", " s "]), "axe": ("Axe", ["aa", "as", " s"]), "shovel": ("Shovel", ["a", "s", "s"])}
ARMOR = {"helmet": ("Helmet", ["aaa", "a a"]), "chestplate": ("Chestplate", ["a a", "aaa", "aaa"]), "leggings": ("Leggings", ["aaa", "a a", "a a"]), "boots": ("Boots", ["a a", "a a"])}
NAMES = {"blood_steel": "Blood Steel", "sanguine_thaumium": "Sanguine Thaumium", "auric_thaumium": "Auric Thaumium", "voidforged": "Voidforged", "primordial": "Primordial"}


def shape(name):
    return Image.open(HERE / f"{name}.png").convert("RGBA")


def metal(p):
    return p[3] and max(p[:3]) - min(p[:3]) <= 10


def paint(image, alloy, armor):
    """The shape's own shading in the alloy's colours. Wood stays wood."""
    choose = LOOK[alloy][1]
    mine = (lambda p: p[3]) if armor else metal
    lit = sorted(light(p) for p in image.get_flattened_data() if mine(p))
    low, high = lit[len(lit) // 50], lit[-1 - len(lit) // 50]
    # tools lie across the picture, so Primordial's three lights run from grip to tip
    at = (lambda x, y: ((x - y + 16) * 0.62, 0)) if alloy == "primordial" and not armor else (lambda x, y: (x % 16, y % 16))
    out = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            p = image.getpixel((x, y))
            if mine(p):
                t = max(0, min(1, (light(p) - low) / (high - low)))
                out.putpixel((x, y), (*ramp(choose(*at(x, y), t), t), p[3]))
    return out


def worn(layer):
    """Mekanism's steel helmet and boots on its bronze chest, as on the icons, with the two brought to one brightness."""
    if layer == "humanoid_leggings":
        return shape("humanoid_leggings_bronze")
    steel, sheet = shape(f"{layer}_steel"), shape(f"{layer}_bronze")
    for x in range(sheet.width):
        for y in range(sheet.height):
            p = steel.getpixel((x, y))
            if p[3] and (y < 16 or layer == "humanoid" and x < 16):
                sheet.putpixel((x, y), (*(min(255, round(c * 1.35)) for c in p[:3]), p[3]))
    return sheet


lang_path = ASSETS / "lang/en_us.json"
lang = json.loads(lang_path.read_text())
tags = {}
for alloy, title in NAMES.items():
    conditions = [{"type": "bloodforge:feature", "feature": f} for f in ("alloy_gear", "alloys")] + [{"type": "neoforge:mod_loaded", "modid": m} for m in ["hephaestus", *MODS[alloy]]]
    for piece, (word, pattern) in (TOOLS | ARMOR).items():
        name, armor = f"{alloy}_{piece}", piece in ARMOR
        picture(ASSETS / f"textures/item/gear/{name}.png", paint(shape(piece), alloy, armor))
        save(ASSETS / f"models/item/{name}.json", {"parent": f"minecraft:item/{'generated' if armor else 'handheld'}", "textures": {"layer0": f"bloodforge:item/gear/{name}"}})
        save(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:item/{name}"}})
        lang[f"item.bloodforge.{name}"] = f"{title} {word}"
        save(DATA / f"bloodforge/recipe/gear/{name}.json", {"neoforge:conditions": conditions, "type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
             "key": {"a": f"#c:ingots/{alloy}"} | ({} if armor else {"s": "#c:rods/wooden"}), "result": {"id": f"bloodforge:{name}"}})
        for tag in ([f"minecraft/tags/item/{ {'helmet': 'head_armor', 'chestplate': 'chest_armor', 'leggings': 'leg_armor', 'boots': 'foot_armor'}[piece]}"] if armor else [f"minecraft/tags/item/{piece}s"]):
            tags.setdefault(tag, []).append({"id": f"bloodforge:{name}", "required": False})
    for layer in ("humanoid", "humanoid_leggings", "humanoid_baby"):
        picture(ASSETS / f"textures/entity/equipment/{layer}/{alloy}.png", paint(worn(layer), alloy, True))
    save(ASSETS / f"equipment/{alloy}.json", {"layers": {layer: [{"texture": f"bloodforge:{alloy}"}] for layer in ("humanoid", "humanoid_leggings", "humanoid_baby")}})
    hammers = [f"{alloy}_{size}hammer" for size in ("", "impact_", "reinforced_", "reinforced_impact_", "destructor_")]
    save(DATA / f"bloodforge/tags/item/gear/{alloy}.json", {"values": [{"id": f"bloodforge:{n}", "required": False} for n in [f"{alloy}_{t}" for t in TOOLS] + hammers]})
for tag, values in tags.items():
    path = DATA / f"{tag}.json"
    old = json.loads(path.read_text())["values"] if path.exists() else []
    save(path, {"values": [v for v in old if v not in values] + values})
lang |= {"bloodforge.configuration.alloy_gear": "Alloy gear",
         "tooltip.bloodforge.gear.primordial": "Hits release vis into the aura around you"}
lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
print(len(NAMES) * len(TOOLS | ARMOR), "pieces")
