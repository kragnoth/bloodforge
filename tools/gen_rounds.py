"""Casts alloy tips onto Creative Arsenal's cartridges and writes their assembly recipes.

Usage: python3 tools/gen_rounds.py [libs folder]"""
import glob, json, sys, zipfile
sys.argv = sys.argv[:2]
from gen_alloy_assets import ASSETS, BLOOD, DATA, EDGE, GOLD, LIBS, ROSE, VOID, art, light, picture, ramp, save
from PIL import Image

TIPS = {"blood_steel": (BLOOD, ["neovitae"]), "sanguine_thaumium": (ROSE, ["neovitae", "thaumaturge"]),
        "auric_thaumium": (GOLD, ["thaumaturge"]), "voidforged": (VOID, ["neovitae", "thaumaturge"])}
NAMES = {"pistol_round": "Pistol Round", "magnum_round": "Magnum Round", "rifle_round": "Rifle Round", "heavy_round": "Heavy Round"}
lang_path = ASSETS / "lang/en_us.json"
lang = json.loads(lang_path.read_text())
with zipfile.ZipFile(glob.glob(str(LIBS / "creativearsenal*.jar"))[0]) as jar:
    recipes = {c: json.loads(jar.read(f"data/creative_arsenal/recipe/sequenced_assembly/{c}.json")) for c in NAMES}

for caliber, title in NAMES.items():
    plain = art("creativearsenal", f"item/ammo/{caliber}")
    casing = (lambda p: p[2] > p[0] + 10) if caliber == "magnum_round" else (lambda p: p[0] - p[2] > 45)
    tip = [(x, y) for x in range(16) for y in range(16) if plain.getpixel((x, y))[3] and x > y and not casing(plain.getpixel((x, y)))]
    tones = [light(plain.getpixel(at)) for at in tip]
    low, high = min(tones), max(tones)
    for alloy, (colors, mods) in TIPS.items():
        name = f"{alloy}_{caliber}"
        round_ = plain.copy()
        for at in tip:
            shade = (light(plain.getpixel(at)) - low) / (high - low)
            round_.putpixel(at, (*ramp(colors, (0.2 if alloy == "voidforged" else 0.1) + 0.8 * shade), 255))
        picture(ASSETS / f"textures/item/{name}.png", round_)
        save(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"bloodforge:item/{name}"}})
        save(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:item/{name}"}})
        lang[f"item.bloodforge.{name}"] = f"{alloy.replace('_', ' ').title()} {title}"
        recipe = json.loads(json.dumps(recipes[caliber]))
        first = recipe["sequence"][0]
        assert first["type"] == "create:deploying" and first["ingredients"][1].startswith("#c:nuggets/")
        first["ingredients"][1] = f"#c:nuggets/{alloy}"
        recipe["results"][0]["id"] = f"bloodforge:{name}"
        save(DATA / f"bloodforge/recipe/alloy_rounds/{name}.json", {"neoforge:conditions": [{"type": "bloodforge:feature", "feature": "alloy_rounds"},
             {"type": "bloodforge:feature", "feature": "alloys"}, *({"type": "neoforge:mod_loaded", "modid": m} for m in ["create", *mods])], **recipe})
    save(DATA / f"creative_arsenal/tags/item/ammo/{caliber}.json", {"values": [{"id": f"bloodforge:{alloy}_{caliber}", "required": False} for alloy in TIPS]})
lang |= {"bloodforge.configuration.alloy_rounds": "Alloy rounds",
         "tooltip.bloodforge.round.blood_steel": "Hits harder the more you're hurt",
         "tooltip.bloodforge.round.sanguine_thaumium": "Pays blood into your Anima",
         "tooltip.bloodforge.round.auric_thaumium": "Hurts tainted and eldritch things more",
         "tooltip.bloodforge.round.voidforged": "Kills leave Spiritus behind"}
lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
