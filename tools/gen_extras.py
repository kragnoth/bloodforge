"""Writes what the alloys and fluids do in the other mods: burner and engine fuel, suit plating, aspects and Thaumonomicon pages.

Usage: python3 tools/gen_extras.py [libs folder]"""
import glob, io, json, sys, zipfile
sys.argv = sys.argv[:2]
from gen_alloy_assets import ASSETS, DATA, LIBS, light, picture, ramp, save
from PIL import Image


def on(feature, *mods):
    return [{"type": "bloodforge:feature", "feature": feature}, *({"type": "neoforge:mod_loaded", "modid": m} for m in mods)]


MODS = {"blood_steel": ["neovitae"], "sanguine_thaumium": ["neovitae", "thaumaturge"], "auric_thaumium": ["thaumaturge"],
        "voidforged": ["neovitae", "thaumaturge"], "primordial": ["neovitae", "thaumaturge"]}

save(DATA / "create/data_maps/fluid/blaze_burner_fuel.json", {"neoforge:conditions": on("burner_blaze"),
     "values": {"hephaestus:molten_blaze": {"burn_time": 2000, "superheat_time": 6400}}})

save(DATA / "creativeengineering/data_maps/fluid/engine_fuel.json", {"neoforge:conditions": on("ichor"),
     "values": {"bloodforge:ichor": {"stress": 21504, "burn": 1.5}}})
save(DATA / "bloodforge/recipe/ichor/distilling.json", {"neoforge:conditions": on("ichor"), "type": "creativeengineering:distilling",
     "input": {"fluid": "neovitae:essentia_vitae_source", "amount": 250},
     "fractions": [{"id": "minecraft:water", "amount": 170}, {"id": "bloodforge:ichor", "amount": 80}], "heat": 2, "time": 100})
RED_GOLD = ["3a0a08", "7c1810", "b8321a", "e8702a", "f8ae48", "ffe6a0"]
with zipfile.ZipFile(glob.glob(str(LIBS / "neovitae*.jar"))[0]) as jar:
    for ours, theirs in (("still", "still"), ("flow", "flowing")):
        path = f"assets/neovitae/textures/block/essentia_vitae_{theirs}.png"
        blood = Image.open(io.BytesIO(jar.read(path))).convert("RGBA")
        tones = sorted(light(p) for p in blood.get_flattened_data() if p[3])
        low, high = tones[len(tones) // 50], tones[-len(tones) // 50 - 1]
        ichor = Image.new("RGBA", blood.size)
        ichor.putdata([(*ramp(RED_GOLD, min(max((light(p) - low) / (high - low), 0), 1)), 255) for p in blood.get_flattened_data()])
        picture(ASSETS / f"textures/block/ichor_{ours}.png", ichor)
        (ASSETS / f"textures/block/ichor_{ours}.png.mcmeta").write_bytes(jar.read(path + ".mcmeta"))
save(ASSETS / "blockstates/ichor_block.json", {"variants": {"": {"model": "bloodforge:block/ichor_block"}}})
save(ASSETS / "models/block/ichor_block.json", {"textures": {"particle": "bloodforge:block/ichor_still"}})
save(ASSETS / "items/ichor_bucket.json", {"model": {"type": "neoforge:fluid_container", "apply_fluid_luminosity": False, "fluid": "bloodforge:ichor",
     "textures": {"base": "minecraft:item/bucket", "fluid": "neoforge:item/mask/bucket_fluid", "particle": "minecraft:item/bucket"}}})

SUITS = ["scrapwright_rig", "prospectors_kit", "millwright_harness", "foundry_plate", "refinery_hazard_suit", "salvage_diver", "trench_kit", "fogwalker",
         "penitents_cage", "night_choir"]
save(DATA / "bloodforge/tags/item/platable_suits.json", {"values": [
    {"id": f"creative_arsenal:{suit}_{piece}", "required": False} for suit in SUITS for piece in ("helmet", "chestplate", "leggings", "boots")]})
for name, mods in MODS.items():
    save(DATA / f"bloodforge/recipe/suit_plating/{name}.json", {"neoforge:conditions": on("suit_plating") + on("alloys", "hephaestus", *mods), "type": "bloodforge:suit_plating",
         "template": "hephaestus:plate_cast", "base": "#bloodforge:platable_suits", "addition": f"#c:plates/{name}", "alloy": name})

ASPECTS = {
    "blood_steel": {"metallum": 15, "victus": 10, "aversio": 5},
    "sanguine_thaumium": {"metallum": 10, "praecantatio": 10, "victus": 10},
    "auric_thaumium": {"metallum": 10, "praecantatio": 5, "desiderium": 5, "lux": 5},
    "voidforged": {"metallum": 10, "vacuos": 10, "spiritus": 10, "alienis": 5},
    "primordial": {"metallum": 20, "praecantatio": 15, "victus": 15, "vacuos": 10, "potentia": 10},
}
values = {}
for name, aspects in ASPECTS.items():
    for folder, share in (("ingots", 1), ("plates", 1), ("nuggets", 1 / 9), ("storage_blocks", 6)):
        values[f"#c:{folder}/{name}"] = [{"aspect": f"thaumaturge:{aspect}", "amount": int(amount * share)} for aspect, amount in aspects.items() if int(amount * share)]
save(DATA / "thaumaturge/data_maps/item/base_aspects.json", {"neoforge:conditions": on("alloys", "hephaestus", "thaumaturge"), "values": values})

PAGES = {
    "blood_steel": ("thaumaturge:metallurgy", 0, 5, "Blood Steel",
        "Steel is honest and dull. Drowned in blood in the smeltery, with a little molten blaze to keep the two from parting, it comes out red all the way through and never quite cools.<BR>I should pour an ingot and see what it does in the hand.",
        "Tools of Blood Steel hit harder the closer their owner is to death. I would rather not test the far end of that curve.<BR>Two steel, 1,000 mB of blood and 90 mB of molten blaze make two ingots. A superheated mixer does it too."),
    "sanguine_thaumium": ("thaumaturge:metallurgy", 2, 5, "Sanguine Thaumium",
        "Thaumium drinks vis. It turns out to drink other things as well, given molten amethyst to open it up.<BR>An ingot will show whether the thirst survives casting.",
        "It does. Every blow it lands feeds the owner's blood network, and armour of it makes sigils and vis both cheaper.<BR>Two thaumium, 1,000 mB of blood and 90 mB of molten amethyst make two ingots."),
    "auric_thaumium": ("thaumaturge:metallurgy", 4, 5, "Auric Thaumium",
        "Gold is soft, vain, and hates corruption. Thaumium lends it a spine, and purifying fluid washes both clean before they set.",
        "Tainted and eldritch things burn at its touch, and armour of it slowly quiets a troubled mind.<BR>One thaumium, one gold and 250 mB of purifying fluid make two ingots."),
    "voidforged": ("bloodforge:sanguine_thaumium", 1, 7, "Voidforged",
        "Void metal wants to be elsewhere. Hellforged wants to be fed. With enough blood between them, and molten ender to hold the door, they agree to be one thing.",
        "Whatever dies to it leaves Spiritus behind. It also whispers a little.<BR>One void metal, one hellforged, 2,000 mB of blood and 90 mB of molten ender make two ingots."),
    "primordial": ("bloodforge:voidforged", 3, 7, "Primordial",
        "I have three metals that should not share a crucible, and a bucket of someone's experience. It would be a shame not to try.",
        "Blood, vis and something older, all at once, and none of it fighting. I don't believe there is anything past this.<BR>One Voidforged, one Sanguine Thaumium, one netherite and 500 mB of liquid experience make a single ingot."),
}
lang_path = ASSETS / "lang/en_us.json"
lang = json.loads(lang_path.read_text())
for name, (parent, column, row, title, before, after) in PAGES.items():
    key = f"research.bloodforge.{name}"
    save(DATA / f"bloodforge/thaumaturge/research_entry/{name}.json", {"neoforge:conditions": on("alloys", "hephaestus", *dict.fromkeys(["thaumaturge", *MODS[name]])),
         "category": "thaumaturge:alchemy", "name": f"{key}.title", "parents": [parent], "column": column, "row": row, "icons": [f"bloodforge:{name}_ingot"],
         "stages": [{"text": f"{key}.stage_0", "craft": [{"items": f"#c:ingots/{name}", "amount": 1}]}, {"text": f"{key}.stage_1"}],
         "note_aspects": [{"aspect": f"thaumaturge:{aspect}", "amount": max(1, amount // 4)} for aspect, amount in ASPECTS[name].items()], "complexity": 2})
    lang |= {f"{key}.title": title, f"{key}.stage_0": before, f"{key}.stage_1": after}
lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
