"""Tools, weapons and armour of the alloys: Mekanism's shapes (MIT, tools/mekanism) in the looks the alloys' ingots have.

Usage: python3 tools/gen_gear.py [libs folder]"""
import json, math, pathlib
from gen_alloy_assets import ASSETS, DATA, LOOK, MODS, light, picture, ramp, save
from PIL import Image

HERE = pathlib.Path(__file__).parent / "mekanism"
SPEARS = pathlib.Path(__file__).parent / "spears"  # drawn by tools/spears/make.py
UMBRELLAS = pathlib.Path(__file__).parent / "umbrellas"  # drawn by tools/umbrellas/make.py
TOOLS = {"sword": ("Sword", ["a", "a", "s"]), "pickaxe": ("Pickaxe", ["aaa", " s ", " s "]), "axe": ("Axe", ["aa", "as", " s"]), "shovel": ("Shovel", ["a", "s", "s"]), "spear": ("Spear", ["  a", " s ", "s  "])}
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


def up(turn):
    """Where the top of a model points after a display turn."""
    x, y, z = (math.radians(v) for v in turn)
    a, b, c = -math.sin(z), math.cos(z), 0
    a, c = a * math.cos(y) + c * math.sin(y), c * math.cos(y) - a * math.sin(y)
    return a, b * math.cos(x) - c * math.sin(x), b * math.sin(x) + c * math.cos(x)


def held(turn, place, size, grip, flip):
    """Both hands' display of a standing model as vanilla holds its flat spears, the hand at height `grip`. Flipped, its foot points ahead."""
    turn = [turn[0], turn[1], turn[2] + 180 * flip]
    slide = [d * size * (8 - grip) for d in up(turn)]
    right = {"rotation": turn, "translation": [round(p + d, 3) for p, d in zip(place, slide)], "scale": [size] * 3}
    return right, right | {"rotation": [turn[0], -turn[1], -turn[2]], "translation": [round(place[0] - slide[0], 3), *right["translation"][1:]]}


def spear(name, art, size=0.8, grip=8, flip=False):
    """An icon, and a 3D model standing point up for the hand."""
    icon = Image.open(art.with_name(art.name + "_icon.png"))
    picture(ASSETS / f"textures/item/gear/{name}.png", icon.transpose(Image.Transpose.ROTATE_180) if flip else icon)
    texture = f"bloodforge:item/gear/{name}_in_hand"
    picture(ASSETS / f"textures/item/gear/{name}_in_hand.png", Image.open(art.with_name(art.name + ".png")))
    third, left_third = held([5, 270, 5], [0, 2, 2], size, grip, flip)
    first, left_first = held([-20, 90, 10], [3.13, 2, 0.13], round(size * 0.8 if grip == 8 else size * 0.72, 2), grip, flip)
    save(ASSETS / f"models/item/{name}_in_hand.json", json.loads(art.with_name(art.name + ".json").read_text()) | {"gui_light": "front", "textures": {"t": texture, "particle": texture},
         "display": {"thirdperson_righthand": third, "thirdperson_lefthand": left_third, "firstperson_righthand": first, "firstperson_lefthand": left_first}})
    save(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"bloodforge:item/gear/{name}"}})
    model = {"type": "minecraft:model", "model": f"bloodforge:item/{name}_in_hand"}
    # thrown spears are drawn from a picture whose point is in the upper left corner: lean and size the standing model to match
    c, z = 0.3323, 0.94
    save(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:select", "property": "minecraft:display_context", "fallback": model, "cases": [
        {"when": ["gui", "ground", "fixed", "on_shelf"], "model": {"type": "minecraft:model", "model": f"bloodforge:item/{name}"}},
        {"when": "none", "model": model | {"transformation": [c, -c, 0, 0.5, c, c, 0, 0.5 - c, 0, 0, z, 0.5 - z / 2, 0, 0, 0, 1]}}]}, "swap_animation_scale": 1.95})
    # Better Combat takes an item it doesn't know for a fist
    save(DATA / f"bloodforge/weapon_attributes/{name}.json", {"parent": "minecraft:iron_spear"})


lang_path = ASSETS / "lang/en_us.json"
lang = json.loads(lang_path.read_text())
tags = {}
for alloy, title in NAMES.items():
    conditions = [{"type": "bloodforge:feature", "feature": f} for f in ("alloy_gear", "alloys")] + [{"type": "neoforge:mod_loaded", "modid": m} for m in ["hephaestus", *MODS[alloy]]]
    for piece, (word, pattern) in (TOOLS | ARMOR).items():
        name, armor = f"{alloy}_{piece}", piece in ARMOR
        if piece == "spear":
            spear(name, SPEARS / alloy)
        else:
            picture(ASSETS / f"textures/item/gear/{name}.png", paint(shape(piece), alloy, armor))
        save(ASSETS / f"models/item/{name}.json", {"parent": f"minecraft:item/{'generated' if armor else 'handheld'}", "textures": {"layer0": f"bloodforge:item/gear/{name}"}})
        if piece != "spear":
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
    save(DATA / f"bloodforge/tags/item/gear/{alloy}.json", {"values": [{"id": f"bloodforge:{n}", "required": False} for n in [f"{alloy}_{t}" for t in [*TOOLS, "umbrella"]] + hammers]})

WOOL = {"type": "minecraft:crafting_transmute", "category": "equipment", "material": "#minecraft:wool", "material_count": 3}  # keeps the spear's enchantments
UMBRELLA = {"type": "bloodforge:feature", "feature": "umbrellas"}


def umbrella(name, title, recipe, conditions, **pose):
    spear(name, UMBRELLAS / pose.pop("art", name.removesuffix("_umbrella")), 0.7, **({"grip": -2} | pose))
    lang[f"item.bloodforge.{name}"] = title
    if recipe:
        save(DATA / f"bloodforge/recipe/gear/{name}.json", {"neoforge:conditions": conditions} | recipe | {"result": {"id": f"bloodforge:{name}"}})


for tier, title in {"wooden": "Wooden", "copper": "Copper", "iron": "Iron", "golden": "Golden", "diamond": "Diamond", "netherite": "Netherite"}.items():
    umbrella(f"{tier}_umbrella", f"{title} Umbrella Spear", WOOL | {"input": f"minecraft:{tier}_spear"}, [UMBRELLA])
save(DATA / "bloodforge/recipe/gear/netherite_umbrella_smithing.json", {"neoforge:conditions": [UMBRELLA], "type": "minecraft:smithing_transform", "addition": "#minecraft:netherite_tool_materials",
     "base": "bloodforge:diamond_umbrella", "template": "minecraft:netherite_upgrade_smithing_template", "result": {"id": "bloodforge:netherite_umbrella"}})
for alloy, title in NAMES.items():
    umbrella(f"{alloy}_umbrella", f"{title} Umbrella Spear", WOOL | {"input": f"bloodforge:{alloy}_spear"}, [UMBRELLA] + [{"type": "bloodforge:feature", "feature": f} for f in ("alloy_gear", "alloys")]
             + [{"type": "neoforge:mod_loaded", "modid": m} for m in ["hephaestus", *MODS[alloy]]])
umbrella("wrenchbrella", "Wrenchbrella", {"type": "minecraft:crafting_transmute", "category": "equipment", "input": "bloodforge:iron_umbrella", "material": "create:wrench"},
         [{"type": "bloodforge:feature", "feature": "wrenchbrella"}, {"type": "neoforge:mod_loaded", "modid": "create"}])
umbrella("wrenchbrella_hook", "Wrenchbrella (Hook Out)", None, None, art="wrenchbrella", grip=10, flip=True)
umbrellas = [f"{t}_umbrella" for t in ("wooden", "copper", "iron", "golden", "diamond", "netherite", *NAMES)] + ["wrenchbrella"]
tags["minecraft/tags/item/spears"] += [{"id": f"bloodforge:{n}", "required": False} for n in umbrellas]
hook = {"id": "bloodforge:wrenchbrella_hook", "required": False}
save(DATA / "bloodforge/tags/item/wrenchbrellas.json", {"values": [{"id": "bloodforge:wrenchbrella", "required": False}, hook]})
for tag in ("c/tags/item/tools/wrench", "minecraft/tags/item/enchantable/durability", "minecraft/tags/item/enchantable/vanishing"):
    tags[tag] = [hook]
# sneaking and using it turns it around, so it isn't thrown
save(DATA / "creative_arsenal/tags/item/throwable_spears.json", {"values": [], "remove": [{"id": "bloodforge:wrenchbrella", "required": False}]})
for tag, values in tags.items():
    path = DATA / f"{tag}.json"
    old = json.loads(path.read_text())["values"] if path.exists() else []
    save(path, {"values": [v for v in old if v not in values] + values})
lang |= {"bloodforge.configuration.alloy_gear": "Alloy gear", "bloodforge.configuration.umbrellas": "Umbrella spears", "bloodforge.configuration.wrenchbrella": "Wrenchbrella",
         "tooltip.bloodforge.wrenchbrella": "Sneak and use in the air to turn it around",
         "tooltip.bloodforge.gear.primordial": "Hits release vis into the aura around you"}
lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
print(len(NAMES) * len(TOOLS | ARMOR), "pieces")
