"""Links to Blightworks, Tarbound, Lineshaft, Hallmarked and Cog & Cultivar: loams, crops, inlays, vat metals and their art.

Usage: python3 tools/gen_links.py [--mc 1.21.1] [libs folder]"""
import glob, io, json, zipfile
from gen_alloy_assets import ASSETS, BLOOD, DATA, FROST, LIBS, MODS, OLD, VIOLET, data_map, light, picture, ramp, save
from PIL import Image
from port import ingredient

LANG = ASSETS / "lang/en_us.json"
lang = json.loads(LANG.read_text())


def on(feature, *mods):
    return [{"type": "bloodforge:feature", "feature": feature}, *({"type": "neoforge:mod_loaded", "modid": m} for m in mods)]


def art(jar, path):
    with zipfile.ZipFile(glob.glob(str(LIBS / f"{jar}*.jar"))[0]) as z:
        return Image.open(io.BytesIO(z.read(path))).convert("RGBA").crop((0, 0, 16, 16))


def recolor(image, colors, where=lambda p: True, low=0.0, high=1.0):
    picked = [(x, y) for x in range(16) for y in range(16) if image.getpixel((x, y))[3] and where(image.getpixel((x, y)))]
    tones = [light(image.getpixel(at)) for at in picked]
    least, most = min(tones), max(tones)
    out = image.copy()
    for at in picked:
        out.putpixel(at, (*ramp(colors, low + (high - low) * (light(image.getpixel(at)) - least) / max(most - least, 1)), 255))
    return out


def item(name, image, title):
    picture(ASSETS / f"textures/item/{name}.png", image)
    save(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"bloodforge:item/{name}"}})
    save(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:item/{name}"}})
    lang[f"item.bloodforge.{name}"] = title


green = lambda p: p[1] >= p[0] and p[1] > p[2] + 8
soil = art("blightworks", "assets/blightworks/textures/block/grave_loam.png")
glow = lambda p: p[0] > p[2] + 40
crust = art("thaumaturge", "assets/thaumaturge/textures/block/taint_fibre.png")
tainted = recolor(recolor(soil, ["120a18", "24142e", "382046"], lambda p: not glow(p)), ["8a2ab0", "c050e0", "f0a0ff"], glow)
for x in range(16):
    for y in range(16):
        if crust.getpixel((x, y))[3] and (x * 7 + y * 3) % 5 < 2: tainted.putpixel((x, y), crust.getpixel((x, y)))
spark = art("neovitae", "assets/neovitae/textures/block/raw_demonite_block.png")
demon = recolor(recolor(soil, ["140608", "2a0c10", "441418"], lambda p: not glow(p)), ["1c7f86", "3fc7c4", "b0f6ee"], glow)
for name, image, title, mod in (("tainted_loam", tainted, "Tainted Loam", "thaumaturge"), ("demon_loam", demon, "Demon Loam", "neovitae")):
    picture(ASSETS / f"textures/block/{name}.png", image)
    save(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"bloodforge:block/{name}"}})
    save(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"bloodforge:block/{name}"}}})
    save(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:block/{name}"}})
    lang[f"block.bloodforge.{name}"] = title
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    save(DATA / f"bloodforge/loot_table/blocks/{name}.json", {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": m} for m in ("blightworks", mod)],
         "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
             {"type": "minecraft:item", "name": f"bloodforge:{name}", "conditions": [silk]},
             {"type": "minecraft:item", "name": "minecraft:dirt", "conditions": [{"condition": "minecraft:survives_explosion"}]}]}]}]})
LOAMS = {"values": [{"id": f"bloodforge:{n}", "required": False} for n in ("tainted_loam", "demon_loam")]}
save(DATA / "blightworks/tags/block/loam.json", LOAMS)
save(DATA / "minecraft/tags/block/mineable/shovel.json", LOAMS)

if not OLD:
    item("blood_arbor", recolor(art("blightworks", "assets/blightworks/textures/item/wide_arbor.png"), BLOOD, lambda p: p[0] <= p[2] + 12, 0.15), "Blood Arbor")
    save(DATA / "bloodforge/recipe/links/blood_arbor.json", {"neoforge:conditions": on("blood_arbor", "blightworks", "neovitae"), "type": "minecraft:crafting_shaped", "category": "misc",
         "pattern": ["B B", "SCS", "B B"], "key": {"B": "neovitae:tabula_robur", "S": "create:shaft", "C": "create:brass_casing"}, "result": {"id": "bloodforge:blood_arbor"}})

item("blood_meal", recolor(art("cultivar", "assets/cultivar/textures/item/seed_meal.png"), BLOOD, low=0.1, high=0.8), "Blood Meal")
garden = on("blood_crops", "cultivar", "neovitae")
save(DATA / "bloodforge/recipe/links/blood_meal.json", {"neoforge:conditions": garden + on("blood_crops", "create"), "type": "create:mixing",
     "ingredients": ["minecraft:bone_meal", "minecraft:bone_meal", {"ingredient": "neovitae:essentia_vitae_source", "amount": 100}], "results": [{"id": "bloodforge:blood_meal", "count": 2}]})
save(DATA / "bloodforge/cultivar/fertilizer/blood_meal.json", {"neoforge:conditions": garden, "items": "bloodforge:blood_meal", "potency": 2})
flower = art("thaumaturge", "assets/thaumaturge/textures/block/shimmerleaf.png")
petal = Image.new("RGBA", (16, 16))
for x in range(16):
    for y in range(16):
        p = flower.getpixel((x, y))
        if p[3] and p[2] > 120: petal.putpixel((x, y), p)
box = petal.getbbox()
head = petal.crop(box)
for y in range(head.height):
    for x in range(head.width):
        if head.getpixel((x, y))[3]: head.putpixel((x, y), (*ramp(VIOLET[2:4] + FROST[3:], 1 - (y + (x == 0) * 0.8) / head.height), 255))
aura = Image.new("RGBA", (16, 16))
for dx, dy in ((1, 6), (6, 2), (10, 7)): aura.alpha_composite(head, (dx, dy))
item("aura_petal", aura, "Aura Petal")


def plant(name, title, base, colors, conditions, product, chance, parents, needs):
    stages = [art("cultivar", f"assets/cultivar/textures/block/{base}_stage{i}.png") for i in range(4)]
    for i, stage in enumerate(stages):
        bloom = [p for p in stage.get_flattened_data() if p[3] and not green(p)]
        picture(ASSETS / f"textures/block/{name}_stage{i}.png", recolor(stage, colors, lambda p: not green(p), 0.1 + 0.05 * i, 0.55 + 0.15 * i) if bloom else stage)
    save(DATA / f"bloodforge/cultivar/plant/{name}.json", {"neoforge:conditions": conditions, "stages": 4, "growth_chance": 0.3, "growth_bonus": 0.02, "spread_chance": 0.05,
         "products": [{"item": product, "min": 1, "max": 1, "chance": chance}], "requirements": needs,
         "render": {"textures": [f"bloodforge:block/{name}_stage{i}" for i in range(4)], "shape": "cross"}, "seed_color": "#" + colors[3]})
    save(DATA / f"bloodforge/cultivar/mutation/{name}.json", {"neoforge:conditions": conditions, "parent_a": f"cultivar:{parents[0]}", "parent_b": f"cultivar:{parents[1]}",
         "child": f"bloodforge:{name}", "chance": 0.12})
    lang[f"plant.bloodforge.{name}"] = title


rich = {"type": "cultivar:nutrients", "value": "medium", "comparison": "at_least", "tolerance": 0.1}
plant("sanguine_lily", "Sanguine Lily", "lazuli_bell", BLOOD, garden, "neovitae:raw_spiritus", 0.15, ("madder_root", "bonecap"),
      [{"type": "cultivar:light", "min": 0, "max": 10, "tolerance": 0.5}, rich])
plant("aura_bloom", "Aura Bloom", "shardbloom", VIOLET[:3] + FROST[3:], on("aura_crops", "cultivar", "thaumaturge"), "bloodforge:aura_petal", 0.35, ("glowcap", "lazuli_bell"),
      [{"type": "cultivar:light", "min": 10, "max": 15, "tolerance": 0.5}, rich])

INLAYS = {
    "blood_steel": ("Blood Steel Edge", "edge", "tool", "attack_damage", "multiply_total", 0.08),
    "sanguine_thaumium": ("Sanguine Heart", "vitality", "armor", "max_health", "addition", 1),
    "auric_thaumium": ("Auric Filigree", "gilt", "bauble", "luck", "addition", 0.5),
    "voidforged": ("Voidforged Seam", "stride", "armor", "movement_efficiency", "addition", 0.1),
    "primordial": ("Primordial Core", "primordial", "tool", "attack_speed", "multiply_base", 0.06),
}
VAT = {"blood_steel": ("#a31a26", "heated"), "sanguine_thaumium": ("#c24480", "heated"), "auric_thaumium": ("#edbd45", "heated"),
       "voidforged": ("#55378a", "superheated"), "primordial": ("#a8ebe4", "superheated")}
for alloy, mods in MODS.items():
    title, group, section, attribute, operation, value = INLAYS[alloy]
    save(DATA / f"bloodforge/inlays/{alloy}.json", {"requires_mods": ["hephaestus", *mods], "name": f"bloodforge.inlay.{alloy}", "group": group, "material": ingredient(f"#c:plates/{alloy}") if OLD else f"#c:plates/{alloy}",
         section: {"modifiers": [{"name": f"{alloy}_{attribute}", "attribute": f"minecraft:{'generic.' if OLD else ''}{attribute}", "operation": operation, "value": value}]}})
    lang[f"bloodforge.inlay.{alloy}"] = title
    if OLD:
        continue
    works = on("alloy_forging", "lineshaft") + on("alloys", "hephaestus", *mods)
    color, heat = VAT[alloy]
    save(DATA / f"bloodforge/casting_vat/metal/{alloy}.json", {"neoforge:conditions": works, "metal": alloy, "colour": color, "heat": heat})
    save(DATA / f"bloodforge/recipe/links/hammering/{alloy}_plates.json", {"neoforge:conditions": works, "type": "lineshaft:trip_hammering", "ingredients": [f"#c:storage_blocks/{alloy}"],
         "results": [{"id": f"bloodforge:{alloy}_plate", "count": 9}], "processing_time": 9})

SEEP = {"create:limestone": 3, "create:scoria": 3, "create:scorchia": 3, "create:wheat_flour": 4, "create:cinder_flour": 4, "hephaestus:seared_cobble": 5, "cultivar:seed_meal": 6}
data_map("tarbound/data_maps/item/seep_yields.json", on("seep_filler", "tarbound"), {
    name: {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": name.split(":")[0]}], "value": cost} for name, cost in SEEP.items()})
save(DATA / "bloodforge/tags/block/votive.json", {"values": [{"id": f"tarbound:{n}", "required": False} for n in ("votive_skull", "votive_wall_skull", "votive_rack")]})

ours = [f"{a}_{form}" for a in MODS for form in ("ingot", "nugget", "plate", "block")] + [f"molten_{a}_bucket" for a in MODS] + ["last_lantern", "ichor_bucket"] + \
       [f"{a}_{c}_round" for a in list(MODS)[:4] for c in ("pistol", "magnum", "rifle", "heavy")]
save(DATA / ("thaumaturge_solver" if OLD else "demiurges_cradle") / "tags/item/archetype_blacklist.json", {"values": [{"id": f"bloodforge:{name}", "required": False} for name in ours]})

aspects = json.loads((DATA / "thaumaturge/data_maps/item/base_aspects.json").read_text())
aspects["values"]["bloodforge:aura_petal"] = {"neoforge:conditions": on("aura_crops", "cultivar"), "value": [{"aspect": f"thaumaturge:{a}", "amount": n} for a, n in (("praecantatio", 3), ("auram", 3), ("herba", 1))]}
save(DATA / "thaumaturge/data_maps/item/base_aspects.json", aspects)

for key, title in {"tainted_loam": "Tainted Loam", "demon_loam": "Demon Loam", "blood_arbor": "Blood Arbor", "ritual_gears": "Ritual geartrain", "alloy_forging": "Alloys in Lineshaft's machines",
                   "alloy_inlays": "Alloy inlays", "blood_crops": "Blood crops", "aura_crops": "Aura crops", "warp_bugs": "Warp bugs", "seep_filler": "Weeping Seep materials", "votive_infusion": "Votive infusions"}.items():
    lang[f"bloodforge.configuration.{key}"] = title
lang |= {
    "jei.bloodforge.tainted_loam": "Use Tainted Goo on Blightworks loam to turn a patch of it. In the dark it raises tainted creatures. Witherbile turns it back.",
    "jei.bloodforge.demon_loam": "Use a raw Spiritus crystal on Blightworks loam to turn a patch of it. In the dark it raises Daemonia. Witherbile turns it back.",
    "jei.bloodforge.blood_arbor": "Fits a Grinder Head in the module's place. Kills pay a quarter of their sacrifice into a blood altar within 8 blocks, and leave no loot. With no altar to fill, the loot stays.",
    "jei.bloodforge.aura_petal": "Grows on the Aura Bloom, a plant bred from Glowcap and Lazuli Bell.",
    "jei.bloodforge.ritual_gears": "Set four glyph rings around a master ritual stone, north, east, south and west, all equally far out. Turn north and south one way, east and west the other way at twice or half the speed. The ritual then costs a fifth less blood.",
    "jei.bloodforge.votive_infusion": "Votive Skulls and racks steady an infusion, in matching pairs across the matrix.",
}
if OLD:
    lang.pop("item.bloodforge.blood_arbor", None)
    for left_out in ("blood_arbor", "ritual_gears", "alloy_forging"):
        for key in (f"bloodforge.configuration.{left_out}", f"jei.bloodforge.{left_out}"):
            lang.pop(key, None)
LANG.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
