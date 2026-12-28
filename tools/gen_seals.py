"""Writes the seals' recipes, research, models and icons. Usage: python3 tools/gen_seals.py [--mc 1.21.1] <Thaumaturge jar> (needs Pillow)"""
import argparse, io, json, pathlib, zipfile
from PIL import Image

cli = argparse.ArgumentParser()
cli.add_argument("jar")
cli.add_argument("--mc", choices=("26.1.2", "1.21.1"), default="26.1.2")
args = cli.parse_args()
OLD = args.mc == "1.21.1"

RES = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"
BLANK = Image.open(io.BytesIO(zipfile.ZipFile(args.jar).read("assets/thaumaturge/textures/item/seal_blank.png")))
SEALS = {
    "gardener": {
        "column": -5,
        "aspects": {"herba": 15, "sensus": 10, "humanus": 10},
        "components": ["cultivar:pruning_shears", "minecraft:iron_hoe", "cultivar:seed_meal", "cultivar:timber_trellis",
                       "minecraft:bone_meal", "minecraft:clay_ball"],
        "notes": {"herba": 4, "instrumentum": 3, "humanus": 2},
        "mark": ["....ab....", "...abb.11.", "..1.b.12..", "..11b122..", "...2132...", "....22....", "...3223...",
                 "..33..33..", ".3.3..3.3.", "..3....3.."],
    },
    "breeder": {
        "column": -4,
        "aspects": {"herba": 20, "cognitio": 20, "permutatio": 15, "machina": 10},
        "components": ["cultivar:botanical_ledger", "cultivar:seed_satchel", "create:precision_mechanism",
                       "cultivar:iron_trellis", "cultivar:seed_meal", "minecraft:amethyst_shard"],
        "notes": {"herba": 4, "cognitio": 4, "permutatio": 3},
        "mark": [".ab....ab.", "abb....abb", ".b1....1b.", "..11..11..", "...1221...", "....22....", "...2332...",
                 "...3443...", "....33....", ".........."],
    },
    "acolyte": {
        "column": -3,
        "from": "seal_use",
        "aspects": {"victus": 20, "humanus": 10, "sensus": 10},
        "components": ["neovitae:tabula_robur", "neovitae:rune_blank", "neovitae:tabula_rasa", "minecraft:red_candle",
                       "minecraft:red_wool", "minecraft:glass_bottle"],
        "notes": {"victus": 4, "humanus": 3, "instrumentum": 2},
        "mark": ["....de....", "...deef...", "...eeff...", "....ff....", ".1......2.", ".11222233.", "..122233..",
                 "....23....", "...2334...", "..223344.."],
    },
}


def write(path, value):
    path = RES / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


def ingredient(id):
    """1.21.1 has no plain strings for ingredients."""
    return {"item": id} if OLD else id


GOLD = {"1": (255, 240, 110), "2": (240, 196, 62), "3": (205, 140, 38), "4": (138, 86, 26)}
LEAF = {"a": (124, 214, 92), "b": (66, 160, 64), "c": (36, 104, 48)}
BLOOD = {"d": (232, 84, 76), "e": (184, 28, 36), "f": (112, 10, 24)}


def icon(blank, mark):
    """Thaumaturge's blank seal, stamped in its gold with Cog & Cultivar's green or NeoVitae's red."""
    image = blank.convert("RGBA")
    colours = GOLD | LEAF | BLOOD
    for y, row in enumerate(mark):
        for x, cell in enumerate(row):
            if cell in colours:
                image.putpixel((x + 3, y + 3), colours[cell] + (255,))
    return image


for name, seal in SEALS.items():
    item = f"bloodforge:seal_{name}"
    conditions = [{"type": "bloodforge:feature", "feature": f"{name}_seal"}]
    parent = f"thaumaturge:{seal.get('from', 'seal_harvest')}"
    text = f"research.bloodforge.seal_{name}"
    if not OLD:
        write(f"assets/bloodforge/items/seal_{name}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:item/seal_{name}"}})
    write(f"assets/bloodforge/models/item/seal_{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"bloodforge:item/seal_{name}"}})
    texture = RES / f"assets/bloodforge/textures/item/seal_{name}.png"
    texture.parent.mkdir(parents=True, exist_ok=True)
    icon(BLANK, seal["mark"]).save(texture)
    write(f"data/bloodforge/recipe/infusion/seal_{name}.json", {
        "neoforge:conditions": conditions,
        "type": "thaumaturge:infusion",
        "aspects": [{"aspect": f"thaumaturge:{a}", "amount": n} for a, n in seal["aspects"].items()],
        "catalyst": ingredient(parent),
        "components": [ingredient(id) for id in seal["components"]],
        "instability": 1,
        "research": {"entry": item},
        "result": {"id": item},
    })
    write(f"data/bloodforge/thaumaturge/research_entry/seal_{name}.json", {
        "neoforge:conditions": conditions,
        "category": "thaumaturge:golemancy",
        "name": f"{text}.title",
        "parents": [parent],
        "column": seal["column"],
        "row": 8,
        "icons": [item],
        "stages": [
            {"text": f"{text}.stage_0", "required_knowledge": [{"type": "theory", "category": "thaumaturge:golemancy", "amount": 1}]},
            {"text": f"{text}.stage_1", "recipes": [f"bloodforge:infusion/seal_{name}"]},
        ],
        "note_aspects": [{"aspect": f"thaumaturge:{a}", "amount": n} for a, n in seal["notes"].items()],
        "complexity": 1,
    })
