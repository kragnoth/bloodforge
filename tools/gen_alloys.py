"""Writes the alloy recipes, materials and tags.

Usage: python3 tools/gen_alloys.py [--mc 1.21.1] [<folder with the hephaestusforge, hephaestustools and hephaestusarmory checkouts>]
With the folder it also compares part amounts, alloys, traits and temperatures with Hephaestus."""
import argparse, json, pathlib, shutil, sys
import port

cli = argparse.ArgumentParser()
cli.add_argument("upstream", nargs="?", type=pathlib.Path)
cli.add_argument("--mc", choices=("26.1.2", "1.21.1"), default="26.1.2")
args = cli.parse_args()
OLD = args.mc == "1.21.1"

INGOT, NUGGET, BLOCK = 90, 10, 810
LAVA, BLAZE = 1000, 2000
EV, XP = "neovitae:essentia_vitae_source", "neovitae:liquified_experience_source"
HEPH, TOOLS, ARMORY = "hephaestus", "hephaestus_tools", "hephaestus_armory"


def molten(name):
    return f"hephaestus:molten_{name}"


def own(name):
    return f"bloodforge:molten_{name}"


# harder to make than netherite, so as strong; the others sit between diamond and netherite. Same split as Alloy.strong() in the mod.
STRONG = {"voidforged", "primordial"}

# inputs flagged as metal count towards the balance check
ALLOYS = {
    "blood_steel": {
        "mods": ["neovitae"], "temp": 1000, "out": 180,
        "metal": {molten("steel"): 180}, "other": {EV: 1000, molten("blaze"): 90},
        "color": 0x8E1B26, "head": (1200, 8.0, 4.0, 14), "handle": (0.1, 0.02, 0.12), "armor": (30, 14),
        "traits": {"head": ["heavy", "bloodforge:frenzy"]}, "armor_traits": ["spiked"],
    },
    "sanguine_thaumium": {
        "mods": ["neovitae", "thaumaturge"], "temp": 1000, "out": 180,
        "metal": {molten("thaumium"): 180}, "other": {EV: 1000, molten("amethyst"): 90},
        "color": 0x9A2E6B, "head": (1200, 8.5, 3.5, 22), "handle": (0.1, 0.03, 0.08), "armor": (30, 22),
        "traits": {"head": ["siphoning"], "binding": ["siphoning"]}, "armor_traits": ["bloodforge:communion"],
    },
    "auric_thaumium": {
        "mods": ["thaumaturge"], "temp": 1000, "out": 180,
        "metal": {molten("thaumium"): 90, molten("gold"): 90}, "other": {"thaumaturge:purifying": 250},
        "color": 0xE0B557, "head": (1000, 9.5, 3.5, 25), "handle": (0.08, 0.05, 0.08), "armor": (28, 25),
        "traits": {"head": ["smite", "bloodforge:cleansing"]}, "armor_traits": ["hallowed", "bloodforge:serenity"],
    },
    "voidforged": {
        "mods": ["neovitae", "thaumaturge"], "temp": 1600, "out": 180,
        "metal": {molten("void_metal"): 90, molten("hellforged"): 90}, "other": {EV: 2000, molten("ender"): 90},
        "color": 0x2E1B4E, "head": (1700, 10.0, 4.5, 13), "handle": (0.15, 0.06, 0.12), "armor": (36, 13),
        "traits": {"head": ["pierce", "bloodforge:reaping"]}, "armor_traits": ["deflecting"],
    },
    "primordial": {
        "mods": ["neovitae", "thaumaturge"], "temp": 2000, "out": 90,
        "metal": {own("voidforged"): 90, own("sanguine_thaumium"): 90, molten("netherite"): 90}, "other": {XP: 500},
        "color": 0xB8455F, "head": (2000, 10.0, 5.0, 18), "handle": (0.18, 0.06, 0.14), "armor": (40, 18),
        "traits": {"head": ["siphoning", "pierce", "bloodforge:wellspring"], "binding": ["siphoning"]}, "armor_traits": ["fireproof", "bulwark"],
    },
}
PARTS = {
    TOOLS: {
        "pick_head": 180, "hammer_head": 720, "small_axe_head": 180, "broad_axe_head": 720, "adze_head": 180,
        "large_plate": 360, "small_blade": 180, "large_blade": 720, "tool_handle": 90, "tough_handle": 270,
        "tool_binding": 90, "tough_binding": 270, "mace_head": 720, "spear_head": 180, "bow_limb": 270,
        "bowstring": 90, "staff_focus": 270,
    },
    ARMORY: {"helmet_plating": 225, "chestplate_plating": 360, "leggings_plating": 315, "boots_plating": 180},
}
TIME = {90: 100, 180: 120, 225: 130, 270: 140, 315: 150, 360: 160, 720: 240}
# form: (mB, melting time, cooling time)
FORMS = {"ingot": (INGOT, 100, 100), "nugget": (NUGGET, 33, 33), "plate": (INGOT, 100, 100), "block": (BLOCK, 200, 200)}
TAGS = {"ingot": "ingots", "nugget": "nuggets", "plate": "plates", "block": "storage_blocks"}
ARMOR = {"helmet": (11, 3.0), "chestplate": (16, 8.0), "leggings": (15, 6.5), "boots": (13, 2.5)}
TRAITS = {
    "frenzy": ([], [{"type": "hephaestus_tools:bonus_damage", "amount": 4.0, "scale": {"type": "bloodforge:missing_health"}}]),
    "cleansing": (["thaumaturge"], [{"type": "hephaestus_tools:bonus_damage", "amount": 3.0, "condition": {
        "type": "hephaestus_tools:target_in_tag", "tag": f"thaumaturge:{tag}"}} for tag in ("tainted", "eldritch")]),
    "reaping": (["neovitae", "thaumaturge"], [{"type": "bloodforge:reap_spiritus", "per_health": 0.15}, {"type": "bloodforge:warping_kills", "chance": 0.1}]),
    "wellspring": (["thaumaturge"], [{"type": "bloodforge:release_vis", "per_damage": 0.05}]),
    "communion": (["neovitae", "thaumaturge"], [{"type": "bloodforge:attribute", "attribute": "neovitae:sigil_cost_reduction", "amount": 5.0},
                                                {"type": "bloodforge:attribute", "attribute": "thaumaturge:vis_discount", "amount": 0.03}]),
    "serenity": (["thaumaturge"], [{"type": "bloodforge:ease_warp", "ticks": 1200}]),
}
MAX_LEVEL = {}
# a basin holds 1000 mB, so only the first three can be mixed
MIXING = {"blood_steel": ["#c:ingots/steel"] * 2, "sanguine_thaumium": ["#c:ingots/thaumium"] * 2,
          "auric_thaumium": ["#c:ingots/thaumium", "#c:ingots/gold"]}
WEAR_TRAITS = {"unbreakable", "dense", "solid", "maintained", "stonebound", "jagged", "cultivated", "anima_bound",
               "blood_pact", "enduring"}
DATA = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data"
FEATURE = {"type": "bloodforge:feature", "feature": "alloys"}
OUT = DATA / "bloodforge/recipe/alloys"
written = {}

if OLD:
    for part in ("mace_head", "spear_head", "bow_limb", "bowstring", "staff_focus"):
        del PARTS[TOOLS][part]
    for alloy in ALLOYS.values():
        alloy["traits"] = {slot: ["bloodforge:tithing" if id == "siphoning" else id for id in ids]
                           for slot, ids in alloy["traits"].items()}
    TRAITS["tithing"] = (["neovitae", "thaumaturge"], [{"type": "bloodforge:tithe", "per_damage": [4.0, 6.0, 8.0]}])
    MAX_LEVEL["tithing"] = 3


def loaded(*mods):
    return [{"type": "neoforge:mod_loaded", "modid": m} for m in dict.fromkeys(mods)]


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(port.recipe(value) if OLD else value, indent=2) + "\n")
    written[path] = value


def fluid(id, amount):
    return {"amount": amount, "id": id}


def recipe(path, mods, type, **body):
    write(OUT / f"{path}.json", {"neoforge:conditions": [FEATURE] + loaded(HEPH, *mods), "type": f"hephaestus:{type}", **body})


def melting(path, mods, name, ingredient, amount, time):
    temp = ALLOYS[name]["temp"]
    fuel = "minecraft:lava" if temp <= LAVA else molten("blaze")
    recipe(path, mods, "melting", fuel=fluid(fuel, 50), ingredient=ingredient,
           result=fluid(own(name), amount), temperature=temp, time=time)


def item(name, form):
    return f"bloodforge:{name}_{form}"


def recipes(name, alloy):
    mods = alloy["mods"]
    recipe(f"alloying/{name}", mods, "alloy",
           inputs=[fluid(id, amount) for id, amount in {**alloy["metal"], **alloy["other"]}.items()],
           output=fluid(own(name), alloy["out"]), temperature=alloy["temp"])
    for form, (amount, melt, cool) in FORMS.items():
        melting(f"melting/{name}/{form}", mods, name, f"#c:{TAGS[form]}/{name}", amount, melt)
        cast = {} if form == "block" else {"cast": f"hephaestus:{form}_cast"}
        recipe(f"casting/{name}/{form}", mods, "casting_basin" if form == "block" else "casting_table", **cast,
               cooling_time=cool, fluid=fluid(own(name), amount), result={"id": item(name, form)})
    for mod, parts in PARTS.items():
        for part, amount in parts.items():
            needs = [mod, *mods] + (["neovitae"] if part == "staff_focus" else [])
            recipe(f"casting/{name}/part/{part}", needs, "casting_table", cast=f"{mod}:{part}_cast", cast_consumed=False,
                   cooling_time=TIME[amount], fluid=fluid(own(name), amount), result={"count": 1, "id": f"{mod}:{part}"})
            melting(f"melting/{name}/part/{part}", needs, name, {
                "neoforge:ingredient_type": "neoforge:components",
                "components": {"hephaestus_tools:part_material": f"hephaestus_tools:{name}"},
                "items": f"{mod}:{part}",
                "strict": False,
            }, amount, TIME[amount])


def traits(mod, ids):
    return {"traits": [{"id": id if ":" in id else f"{mod}:{id}"} for id in ids]} if ids else {}


def materials(name, alloy):
    durability, speed, damage, enchant = alloy["head"]
    d, s, a = alloy["handle"]
    slot = alloy["traits"]
    write(DATA / f"bloodforge/hephaestus_tools/materials/{name}.json", {
        "neoforge:conditions": [FEATURE] + loaded(HEPH, TOOLS, *alloy["mods"]),
        "id": f"hephaestus_tools:{name}",
        "ingredient": {"tag": f"c:ingots/{name}"},
        "color": alloy["color"],
        "head_stats": {"durability": durability, "mining_speed": speed, "attack_damage": damage, "attack_speed": 1.0,
                       "tier": 5 if name in STRONG else 3, "enchantability": enchant, **traits(TOOLS, slot.get("head"))},
        "handle_stats": {"durability_mult": d, "speed_mult": s, "damage_mult": a, "attack_speed_mult": 0.0,
                         **traits(TOOLS, slot.get("handle"))},
        "binding_stats": {"durability": durability // 5, **traits(TOOLS, slot.get("binding"))},
    })
    factor, enchant = alloy["armor"]
    write(DATA / f"bloodforge/hephaestus_armory/armor_materials/{name}.json", {
        "neoforge:conditions": [FEATURE] + loaded(HEPH, TOOLS, ARMORY, *alloy["mods"]),
        "material": f"hephaestus_tools:{name}",
        **{piece: {"durability": base * factor, "armor": armor, "toughness": 3.0 if name in STRONG else 2.0, **({"knockback_resistance": 0.1} if name in STRONG else {}),
                   "enchantability": enchant, **traits(ARMORY, alloy["armor_traits"])}
           for piece, (base, armor) in ARMOR.items()},
    })


def extras():
    for name, (mods, effects) in TRAITS.items():
        level = {"max_level": MAX_LEVEL[name]} if name in MAX_LEVEL else {}
        write(DATA / f"bloodforge/hephaestus_tools/traits/{name}.json", {
            "neoforge:conditions": loaded(TOOLS, *mods), **level, "effects": effects})
    for name, metal in MIXING.items():
        alloy = ALLOYS[name]
        fluids = [{"ingredient": id, "amount": amount} for id, amount in alloy["other"].items()]
        write(DATA / f"bloodforge/recipe/alloys/mixing/{name}.json", {
            "neoforge:conditions": [FEATURE] + loaded(HEPH, "create", *alloy["mods"]), "type": "create:mixing", "heat_requirement": "superheated",
            "ingredients": metal + fluids, "results": [{"id": item(name, "ingot"), "count": 2}]})


def optional(id):
    return {"id": id, "required": False}


# tag files take no conditions, so every entry is optional instead
def tags():
    for form, folder in TAGS.items():
        for kind in ("item", "block") if form == "block" else ("item",):
            root = DATA / f"c/tags/{kind}"
            for name in ALLOYS:
                write(root / folder / f"{name}.json", {"values": [optional(item(name, form))]})
            write(root / f"{folder}.json", {"values": [optional(f"#c:{folder}/{name}") for name in ALLOYS]})


def check(ok, message):
    if not ok:
        sys.exit(f"gen_alloys: {message}")


def check_metal():
    made, melted, alloys = {}, {}, []
    for path, value in written.items():
        kind = value.get("type", "")
        if kind.startswith("hephaestus:casting"):
            source, target = value["fluid"], value["result"]["id"]
            made[source["id"], target] = source["amount"] / value["result"].get("count", 1)
        elif kind == "hephaestus:melting":
            source, target = value["ingredient"], value["result"]
            if isinstance(source, str):
                folder, name = source.removeprefix("#c:").split("/")
                source = item(name, next(f for f, t in TAGS.items() if t == folder))
            else:
                check(source["components"]["hephaestus_tools:part_material"].split(":")[1] == target["id"].split("molten_")[1],
                      f"{path} melts into another metal")
                source = source["items"]
            melted[target["id"], source] = target["amount"]
        elif kind == "hephaestus:alloy":
            alloys.append(value)
    check(made.keys() == melted.keys(), f"cast and melted items differ: {made.keys() ^ melted.keys()}")
    for key, amount in melted.items():
        check(amount <= made[key], f"{key[1]} costs {made[key]} mB of {key[0]} and melts into {amount}")
    check(9 * NUGGET == INGOT and 9 * INGOT == BLOCK, "nine of one form is not one of the next")
    check(len(alloys) == len(ALLOYS), "an alloy recipe is missing")
    for value in alloys:
        metals = ALLOYS[value["output"]["id"].split("molten_")[1]]["metal"]
        metal = sum(i["amount"] for i in value["inputs"] if i["id"] in metals)
        check(value["output"]["amount"] <= metal, f"{value['output']['id']} gives {value['output']['amount']} mB from {metal}")
    return len(melted), len(alloys)


def check_heat():
    for path, value in written.items():
        if value.get("type") == "hephaestus:melting":
            limit = LAVA if value["fuel"]["id"] == "minecraft:lava" else BLAZE
            check(value["temperature"] <= limit, f"{path} would make its fuel hotter")
        elif value.get("type") == "hephaestus:alloy":
            check(value["temperature"] <= BLAZE, f"{path} is hotter than any fuel")


def check_clash(others=()):
    sets = {name: {*a["metal"], *a["other"]} for name, a in ALLOYS.items()}
    sets.update(others)
    for a in ALLOYS:
        for b in sets:
            check(a == b or not (sets[a] <= sets[b] or sets[b] <= sets[a]), f"{a} and {b} need the same fluids")


def check_traits():
    for name, alloy in ALLOYS.items():
        used = {t for ids in alloy["traits"].values() for t in ids} | set(alloy["armor_traits"])
        check(not used & WEAR_TRAITS, f"{name} has a durability trait: {used & WEAR_TRAITS}")


def check_upstream(root):
    def load(pattern):
        found = {p: json.load(open(p)) for p in root.glob(pattern)}
        check(found, f"nothing at {root / pattern}")
        return found

    generated = "src/generated/resources/data" if OLD else "src/generated/server/data"
    alloying = "hephaestus:alloying" if OLD else "hephaestus:alloy"
    for mod, repo in ((TOOLS, "hephaestustools"), (ARMORY, "hephaestusarmory")):
        base = f"{repo}/{generated}/{mod}/recipe"
        for kind in ("casting", "melting"):
            theirs = {p.stem: v for p, v in load(f"{base}/{kind}/compat/steel/*.json").items()}
            check(theirs.keys() == PARTS[mod].keys(), f"{mod} parts differ: {theirs.keys() ^ PARTS[mod].keys()}")
            for part, value in theirs.items():
                for name in ALLOYS:
                    ours = written[OUT / f"{kind}/{name}/part/{part}.json"]
                    ours = port.recipe(ours) if OLD else ours
                    if kind == "casting":
                        same = {**value, "neoforge:conditions": 0, "fluid": value["fluid"]["amount"]} == \
                               {**ours, "neoforge:conditions": 0, "fluid": ours["fluid"]["amount"]}
                    else:
                        same = (value["result"]["amount"], value["time"], value["ingredient"]["items"]) == \
                               (ours["result"]["amount"], ours["time"], ours["ingredient"]["items"])
                    check(same, f"{kind} {part} of {name} differs from steel")
        known = {p.stem for p in load(f"{repo}/src/*/**/data/{mod}/hephaestus_tools/traits/*.json")}
        for name, alloy in ALLOYS.items():
            used = set(alloy["armor_traits"]) if mod == ARMORY else {t for ids in alloy["traits"].values() for t in ids}
            used -= {t for t in used if t.split(":")[-1] in TRAITS}
            check(used <= known, f"{name} uses unknown traits {used - known}")
    smeltery = load(f"hephaestusforge/{generated}/hephaestus/recipe/smeltery/**/*.json").values()
    check_clash({v["output"]["id"]: {i["id"] for i in v["inputs"]} for v in smeltery if v["type"] == alloying})
    heat = {}
    for v in smeltery:
        if v["type"] == "hephaestus:melting" and not v.get("neoforge:conditions"):
            heat[v["fuel"]["id"]] = max(heat.get(v["fuel"]["id"], 0), v["temperature"])
    check(heat["minecraft:lava"] == LAVA and heat[molten("blaze")] == BLAZE, f"fuel temperatures changed: {heat}")
    known = {v["result"]["id"] for v in smeltery if v["type"] == "hephaestus:melting"} | \
            {v["output"]["id"] for v in smeltery if v["type"] == alloying}
    for name, alloy in ALLOYS.items():
        for id in {**alloy["metal"], **alloy["other"]}:
            check(not id.startswith("hephaestus:") or id in known, f"{name} uses unknown fluid {id}")


shutil.rmtree(OUT, ignore_errors=True)
for name, alloy in ALLOYS.items():
    recipes(name, alloy)
    materials(name, alloy)
tags()
extras()
items, alloys = check_metal()
check_heat()
check_clash()
check_traits()
if args.upstream:
    check_upstream(args.upstream)
print(f"{len(written)} files; {items} items and {alloys} alloys give back no more metal than they cost")
