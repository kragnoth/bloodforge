"""Writes the mob melting recipes. Usage: python3 tools/gen_melting.py <NeoVitae's entity_sacrifice_value.json>"""
import json, pathlib, shutil, sys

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
    write(OUT / ns / f"{name}.json", {
        "neoforge:conditions": [FEATURE] + loaded("hephaestus", "neovitae", *mods),
        "type": "hephaestus:entity_melting",
        "entity": entity,
        "result_id": "neovitae:essentia_vitae_source",
        "result_amount": ev * DAMAGE,
        "damage": DAMAGE,
    })


shutil.rmtree(OUT, ignore_errors=True)
for entity, value in json.load(open(sys.argv[1]))["values"].items():
    if entity not in SKIP:
        melt(entity, value["ev_per_damage"])
for name, ev in THAUMATURGE.items():
    melt("thaumaturge:" + name, ev, "thaumaturge")
write(DATA / "neovitae/data_maps/entity_type/entity_sacrifice_value.json", {
    "neoforge:conditions": [FEATURE] + loaded("neovitae", "thaumaturge"),
    "values": {"thaumaturge:" + n: {"ev_per_damage": ev} for n, ev in THAUMATURGE.items()},
})
