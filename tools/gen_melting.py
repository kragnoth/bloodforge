"""Writes the mob melting recipes. Usage: python3 tools/gen_melting.py [--mc 1.21.1] <NeoVitae's entity_sacrifice_value.json>"""
import argparse, json, pathlib, shutil

cli = argparse.ArgumentParser()
cli.add_argument("values")
cli.add_argument("--mc", choices=("26.1.2", "1.21.1"), default="26.1.2")
args = cli.parse_args()

DAMAGE = 2
SKIP = {"minecraft:blaze", "minecraft:magma_cube", "minecraft:ender_dragon", "minecraft:wither", "minecraft:warden"}
THAUMATURGE = {
    "brainy_zombie": 60, "brainy_husk": 60, "brainy_drowned": 60, "giant_brainy_zombie": 150, "inhabited_zombie": 75,
    "cultist_knight": 100, "cultist_cleric": 100, "cultist_ranger": 100, "cultist_ranger_captain": 150,
    "eldritch_guardian": 150, "eldritch_crab": 40, "mind_spider": 40, "firebat": 40, "pech": 75, "thaumic_slime": 20,
    "taintacle": 75, "taintacle_small": 40, "taint_swarm": 25,
}
DATA = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data"
FEATURE = {"type": "bloodforge:feature", "feature": "mob_melting"}
OUT = DATA / "bloodforge/recipe/entity_melting"


def loaded(*mods):
    return [{"type": "neoforge:mod_loaded", "modid": m} for m in mods]


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


def melt(entity, ev, *mods):
    ns, name = entity.split(":")
    id, amount = "neovitae:essentia_vitae_source", ev * DAMAGE
    result = {"result": {"id": id, "amount": amount}} if args.mc == "1.21.1" else {"result_id": id, "result_amount": amount}
    write(OUT / ns / f"{name}.json", {
        "neoforge:conditions": [FEATURE] + loaded("hephaestus", "neovitae", *mods),
        "type": "hephaestus:entity_melting",
        "entity": entity,
        **result,
        "damage": DAMAGE,
    })


shutil.rmtree(OUT, ignore_errors=True)
for entity, value in json.load(open(args.values))["values"].items():
    if entity not in SKIP:
        melt(entity, value["ev_per_damage"])
for name, ev in THAUMATURGE.items():
    melt("thaumaturge:" + name, ev, "thaumaturge")
write(DATA / "neovitae/data_maps/entity_type/entity_sacrifice_value.json", {
    "values": {"thaumaturge:" + n: {"neoforge:conditions": [FEATURE] + loaded("neovitae", "thaumaturge"), "value": {"ev_per_damage": ev}} for n, ev in THAUMATURGE.items()},
})
