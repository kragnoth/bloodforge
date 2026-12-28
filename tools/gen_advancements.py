"""Writes the advancements, one or more for each feature, and their text.

Usage: python3 tools/gen_advancements.py [--mc 1.21.1] [libs folder]"""
import json, shutil
from gen_alloy_assets import ASSETS, DATA, OLD, save

ALLOYS = ["blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged", "primordial"]
ROUNDS = [f"bloodforge:{a}_{c}_round" for a in ALLOYS[:4] for c in ("pistol", "magnum", "rifle", "heavy")]


def deed(name):
    return {"done": {"trigger": "bloodforge:deed", "conditions": {"deed": name}}}


def have(*predicates):
    return {f"has_{i}": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [p if isinstance(p, dict) else {"items": p}]}} for i, p in enumerate(predicates)}


def plant(name):
    return {"done": {"trigger": "cultivar:learned_plant", "conditions": {"plant": f"bloodforge:{name}"}}}


def used(item, block):
    return {"done": {"trigger": "minecraft:item_used_on_block", "conditions": {"location": [
        {"condition": "minecraft:location_check", "predicate": {"block": {"blocks": block}}},
        {"condition": "minecraft:match_tool", "predicate": {"items": item}}]}}}


# id: parent, icon, frame, title, description, criteria, features, mods beyond those the features need
ROWS = {
    "root": (None, "minecraft:redstone", "task", "Bloodforge", "Blood, brass and a little brilliance", have("#bloodforge:beginnings"), [], []),
    "metal/melted_mob": ("root", "hephaestus:smeltery_controller", "task", "Someone Else's Blood", "Melt a mob into Essentia Vitae in a smeltery", deed("melted_mob"), ["mob_melting"], []),
    "metal/blood_steel": ("root", "bloodforge:blood_steel_ingot", "task", "Blood Steel", "Alloy steel with blood and molten blaze", have("bloodforge:blood_steel_ingot"), ["alloys"], ["neovitae"]),
    "metal/sanguine_thaumium": ("metal/blood_steel", "bloodforge:sanguine_thaumium_ingot", "task", "It Knows Your Name", "Alloy thaumium with blood and molten amethyst", have("bloodforge:sanguine_thaumium_ingot"), ["alloys"], ["neovitae", "thaumaturge"]),
    "metal/voidforged": ("metal/sanguine_thaumium", "bloodforge:voidforged_ingot", "goal", "Forged in Nothing", "Alloy void metal and hellforged in blood and molten ender", have("bloodforge:voidforged_ingot"), ["alloys"], ["neovitae", "thaumaturge"]),
    "metal/primordial": ("metal/voidforged", "bloodforge:primordial_ingot", "challenge", "Where It All Began", "Make a Primordial Ingot", have("bloodforge:primordial_ingot"), ["alloys"], ["neovitae", "thaumaturge"]),
    "metal/auric_thaumium": ("root", "bloodforge:auric_thaumium_ingot", "task", "Clean Gold", "Alloy thaumium and gold in purifying fluid", have("bloodforge:auric_thaumium_ingot"), ["alloys"], ["thaumaturge"]),
    "metal/alloy_round": ("root", "bloodforge:blood_steel_pistol_round", "task", "Say It With Silverware", "Press an alloy tip onto a round", have(ROUNDS), ["alloy_rounds", "alloys"], []),
    "metal/plated_suit": ("root", "bloodforge:blood_steel_plate", "task", "Dressed to Kill", "Plate a piece of a suit with an alloy at a smithing table",
                          have(*({"components": {"bloodforge:suit_plating": a}} for a in ALLOYS)), ["suit_plating", "alloys"], []),
    "metal/spout_cast": ("root", "create:spout", "task", "Hands Off", "Let a spout pour molten metal into a mould", deed("spout_cast"), ["spout_casting"], []),
    "metal/quenched": ("root", "neovitae:essentia_vitae_bucket", "task", "Cold-Blooded", "Cool a cast at once with blood from a spout", deed("quenched"), ["blood_quenching"], []),
    "metal/seared_tabula": ("root", "bloodforge:seared_tabula", "task", "Mass Production", "Cast a Seared Tabula, the start of the slate line", have("bloodforge:seared_tabula"), ["slate_line"], []),
    "golems/acolyte": ("root", "bloodforge:seal_acolyte", "task", "Altar Boy", "Make an Acolyte seal, so golems can serve a blood altar", have("bloodforge:seal_acolyte"), ["acolyte_seal"], []),
    "golems/gardener": ("root", "bloodforge:seal_gardener", "task", "Clay Thumb", "Make a Gardener seal, so golems can plant and weed", have("bloodforge:seal_gardener"), ["gardener_seal"], []),
    "golems/breeder": ("root", "bloodforge:seal_breeder", "goal", "Playing Matchmaker", "Make a Breeder seal, so golems can hunt for new crosses", have("bloodforge:seal_breeder"), ["breeder_seal"], []),
    "farm/sanguine_lily": ("root", "neovitae:raw_spiritus_crystal", "task", "It Blooms Red", "Learn the Sanguine Lily, a cross of Madder Root and Bonecap", plant("sanguine_lily"), ["blood_crops"], []),
    "farm/aura_bloom": ("root", "bloodforge:aura_petal", "task", "Petal to the Metal", "Learn the Aura Bloom, a cross of Glowcap and Lazuli Bell", plant("aura_bloom"), ["aura_crops"], []),
    "farm/tainted_loam": ("root", "bloodforge:tainted_loam", "task", "Bad Ground", "Turn Blightworks loam with Tainted Goo", used("thaumaturge:tainted_goo", "bloodforge:tainted_loam"), ["tainted_loam"], []),
    "farm/demon_loam": ("root", "bloodforge:demon_loam", "task", "Worse Ground", "Turn Blightworks loam with a raw Spiritus crystal", used("neovitae:raw_crystal_shard", "bloodforge:demon_loam"), ["demon_loam"], []),
    "farm/blood_arbor": ("root", "bloodforge:blood_arbor", "task", "Red Harvest", "Make a Blood Arbor for a Grinder Head", have("bloodforge:blood_arbor"), ["blood_arbor"], []),
    "rites/soothed_infusion": ("root", "thaumaturge:infusion_matrix", "task", "Paid in Advance", "Let a blood altar stop an infusion's mishap", deed("soothed_infusion"), ["sanguine_infusion"], []),
    "rites/rang_on_beat": ("root", "create:peculiar_bell", "task", "For Whom It Tolls", "Ring a Create bell on a ritual's beat", deed("rang_on_beat"), ["tolling_hour"], []),
    "rites/geared_ritual": ("root", "neovitae:master_ritual_stone", "goal", "Wheels Within Wheels", "Run a ritual inside four glyph rings", deed("geared_ritual"), ["ritual_gears"], []),
    "rites/beat_shadow": ("root", "neovitae:spiritus_gem_petty", "goal", "Get Over Yourself", "Beat your own shadow at an empty chalk circle", deed("beat_shadow"), ["confession_circle"], []),
    "rites/beat_suit": ("root", "minecraft:armor_stand", "goal", "Nobody Home", "Beat an empty suit and seat Spiritus in the real one", deed("beat_suit"), ["empty_suit"], []),
    "rites/eased_warp": ("root", "thaumaturge:purifying_bucket", "task", "A Good Long Shower", "Let purifying fluid from an open pipe wash away some warp", deed("eased_warp"), ["purifying_pipe"], []),
    "rites/opened_wing": ("root", "bloodforge:eldritch_key", "goal", "Wrong Door", "Open a dungeon door with an Eldritch Key", deed("opened_wing"), ["eldritch_wing"], []),
    "machines/ichor": ("root", "bloodforge:ichor_bucket", "task", "Alternative Fuel", "Distill blood into Ichor", have("bloodforge:ichor_bucket"), ["ichor"], []),
    "lantern/last_lantern": ("root", "bloodforge:last_lantern", "challenge", "The Last Lantern", "Finish the lantern that takes six mods to build", have("bloodforge:last_lantern"), ["last_lantern", "alloys"], []),
    "lantern/lit": ("lantern/last_lantern", "minecraft:blaze_powder", "task", "Keep the Light On", "Light the lantern with blood, vis or fuel", deed("lit_lantern"), ["last_lantern", "alloys"], []),
    "lantern/saved": ("lantern/lit", "minecraft:totem_of_undying", "goal", "Not Today", "Let the lantern take a fatal blow for you", deed("saved_by_lantern"), ["last_lantern", "alloys"], []),
}

if OLD:
    del ROWS["farm/blood_arbor"], ROWS["rites/geared_ritual"]

out = DATA / "bloodforge/advancement"
shutil.rmtree(out, ignore_errors=True)
lang_path = ASSETS / "lang/en_us.json"
lang = {k: v for k, v in json.loads(lang_path.read_text()).items() if not k.startswith("advancement.bloodforge.")}
for name, (parent, icon, frame, title, text, criteria, features, mods) in ROWS.items():
    key = "advancement.bloodforge." + name.replace("/", ".")
    lang |= {key: title, key + ".desc": text}
    display = {"icon": {"id": icon}, "title": {"translate": key}, "description": {"translate": key + ".desc"}, "frame": frame}
    if parent is None:
        display |= {"background": "minecraft:textures/block/red_nether_bricks.png" if OLD else "minecraft:block/red_nether_bricks", "show_toast": False, "announce_to_chat": False}
    value = {"display": display, "criteria": criteria, "requirements": [list(criteria)]}
    conditions = [{"type": "bloodforge:feature", "feature": f} for f in features] + [{"type": "neoforge:mod_loaded", "modid": m} for m in mods]
    save(out / f"{name}.json", ({"neoforge:conditions": conditions} if conditions else {}) | ({"parent": f"bloodforge:{parent}"} if parent else {}) | value)
save(DATA / "bloodforge/tags/item/beginnings.json", {"values": [{"id": i, "required": False} for i in
     ("hephaestus:smeltery_controller", "neovitae:ara_vitae", "thaumaturge:thaumonomicon", "create:andesite_alloy", "cultivar:timber_trellis")]})
lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
print(len(ROWS), "advancements")
