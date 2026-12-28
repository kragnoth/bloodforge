"""Draws the alloys from the metals they're made of, and writes their models, loot, crafting recipes and tags.

Usage: python3 tools/gen_alloy_assets.py [--mc 1.21.1] [libs folder]
The art always comes from the 26.1.2 jars."""
import argparse, glob, io, json, pathlib, zipfile
from PIL import Image
import port

cli = argparse.ArgumentParser()
cli.add_argument("libs", nargs="?", type=pathlib.Path)
cli.add_argument("--mc", choices=("26.1.2", "1.21.1"), default="26.1.2")
args = cli.parse_args()
OLD = args.mc == "1.21.1"

ROOT = pathlib.Path(__file__).resolve().parent.parent
LIBS = args.libs or ROOT / "libs"
RES = ROOT / "src/main/resources"
ASSETS, DATA = RES / "assets/bloodforge", RES / "data"
ARSENAL = "creativeengineering" if OLD else "creative_arsenal"


def art(jar, path):
    with zipfile.ZipFile(glob.glob(str(LIBS / f"{jar}*.jar"))[0]) as z:
        name = next(n for n in z.namelist() if n.startswith("assets/") and n.endswith(f"textures/{path}.png"))
        return Image.open(io.BytesIO(z.read(name))).convert("RGBA").crop((0, 0, 16, 16))


H, N, T, C, E = "hephaestus-", "neovitae", "thaumaturge", "create-reforged", "creativeengineering"
SHAPES = {
    "steel": [art(E, "item/steel_ingot"), art(E, "item/steel_nugget"), art(E, "item/steel_sheet"), art(H, "block/ores/steel_block")],
    "thaumium": [art(T, "item/ingot_thaumium"), art(T, "item/nugget_thaumium"), art(T, "item/plate_thaumium"), art(T, "block/metal_thaumium")],
    "void": [art(T, "item/ingot_void"), art(T, "item/nugget_void"), art(T, "item/plate_void"), art(T, "block/metal_void")],
    "hellforged": [art(N, "item/ingot_hellforged"), art(H, "item/steel_nugget"), art(C, "item/sturdy_sheet"), art(N, "block/hellforged_block")],
}
BLOOD = ["1c0508", "3f0a12", "6d101b", "a31a26", "d83a3c", "ff8a74"]
STEEL = ["1b2028", "363f4b", "56636f", "80909b", "b4c2ca", "eef5f6"]
VIOLET = ["1e1636", "382a63", "55428f", "7a65b8", "a995dc", "e2d8fb"]
ROSE = ["260b22", "551640", "8c2560", "c24480", "ec83ac", "ffd6e2"]
GOLD = ["4a2a0c", "8a5516", "c68a27", "edbd45", "ffe382", "fffbd6"]
VOID = ["07040d", "130b22", "22133b", "36205a", "55378a", "8a66c8"]
FROST = ["0d2c35", "1c5a64", "38949a", "6fcac9", "b0f0ea", "f2ffff"]
EDGE = ["0d2c35", "1a3f55", "2a5f78", "3f8f9c", "67bfc0", "a8ebe4"]
DUSK = ["120b12", "2a1c28", "43303d", "5c4350"]


def ramp(colors, t):
    t = max(0, min(1, t)) * (len(colors) - 1)
    i = min(int(t), len(colors) - 2)
    a, b = (tuple(int(c[k:k + 2], 16) for k in (0, 2, 4)) for c in colors[i:i + 2])
    return tuple(round(p + (q - p) * (t - i)) for p, q in zip(a, b))


def light(p):
    return (0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]) / 255


def paint(shape, choose):
    """Redraws a shape in new metal: its own shading, the ramp `choose` gives for each pixel."""
    lit = [light(p) for p in shape.get_flattened_data() if p[3]]
    low, high = min(lit), max(lit)
    out = Image.new("RGBA", shape.size)
    for y in range(shape.height):
        for x in range(shape.width):
            p = shape.getpixel((x, y))
            if not p[3]:
                continue
            t = (light(p) - low) / max(high - low, 0.01)
            out.putpixel((x, y), (*ramp(choose(x, y, t), t), p[3]))
    return out


def vein(x, y, seed=0, step=7):
    """A crooked diagonal seam."""
    return (x + y + (1 if (x * 3 + seed) % 5 < 2 else 0) + seed) % step == 0


LOOK = {
    # steel with blood standing in its seams
    "blood_steel": ("steel", lambda x, y, t: BLOOD if vein(x, y, 2, 6) or t < 0.45 else STEEL if t > 0.86 else [
        "1c0a0e", "45131b", "6e2a31", "94525a", "c08a8d", "f0d6d2"]),
    # thaumium flushing red from below
    "sanguine_thaumium": ("thaumium", lambda x, y, t: ROSE if vein(x, y, 3, 6) or y + (x % 3) > 8 else VIOLET),
    # thaumium turning to gold from one side
    "auric_thaumium": ("thaumium", lambda x, y, t: VIOLET if x + (y % 3) < 5 or vein(x, y, 1, 9) else GOLD),
    # void metal with a hellforged edge
    "voidforged": ("void", lambda x, y, t: EDGE if t > 0.6 or vein(x, y, 4, 9) and t > 0.2 else VOID),
    # dark as netherite, its light running from blood through gold to hellfire
    "primordial": ("hellforged", lambda x, y, t: DUSK + (ROSE if x + y / 2 < 8 else GOLD if x + y / 2 < 15 else FROST)[3:5]),
}
MODS = {"blood_steel": ["neovitae"], "sanguine_thaumium": ["neovitae", "thaumaturge"], "auric_thaumium": ["thaumaturge"],
        "voidforged": ["neovitae", "thaumaturge"], "primordial": ["neovitae", "thaumaturge"]}


def save(path, value):
    if OLD and path.parent == ASSETS / "items":
        path, value = ASSETS / f"models/item/{path.name}", port.item_model(path.stem, value["model"])
        if not value:
            return
    elif OLD and path.is_relative_to(DATA / "bloodforge/recipe"):
        value = port.recipe(value)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


def data_map(path, conditions, values):
    """NeoForge reads a data map's conditions on each entry, not on the file."""
    save(DATA / path, {"values": {key: {"neoforge:conditions": conditions + value["neoforge:conditions"], "value": value["value"]}
                                  if isinstance(value, dict) and "neoforge:conditions" in value else
                                  {"neoforge:conditions": conditions, "value": value} for key, value in values.items()}})


def picture(path, image):
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


lang = {}
for name, (shape, choose) in LOOK.items():
    title = name.replace("_", " ").title()
    alone = [{"type": "neoforge:mod_loaded", "modid": m} for m in ["hephaestus", *MODS[name]]]
    on = [{"type": "bloodforge:feature", "feature": "alloys"}, *alone]
    for form, source in zip(("ingot", "nugget", "plate"), SHAPES[shape]):
        item = f"{name}_{form}"
        picture(ASSETS / f"textures/item/{item}.png", paint(source, choose))
        save(ASSETS / f"models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"bloodforge:item/{item}"}})
        save(ASSETS / f"items/{item}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:item/{item}"}})
        lang[f"item.bloodforge.{item}"] = f"{title} {form.title()}"
    block = f"{name}_block"
    picture(ASSETS / f"textures/block/{block}.png", paint(SHAPES[shape][3], choose))
    save(ASSETS / f"models/block/{block}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"bloodforge:block/{block}"}})
    save(ASSETS / f"blockstates/{block}.json", {"variants": {"": {"model": f"bloodforge:block/{block}"}}})
    save(ASSETS / f"items/{block}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:block/{block}"}})
    fluid = f"molten_{name}"
    save(ASSETS / f"models/block/{fluid}_block.json", {"textures": {"particle": "hephaestus:fluid/liquid/molten_metal"}})
    save(ASSETS / f"blockstates/{fluid}_block.json", {"variants": {"": {"model": f"bloodforge:block/{fluid}_block"}}})
    save(ASSETS / f"items/{fluid}_bucket.json", {"model": {
        "type": "neoforge:fluid_container", "apply_fluid_luminosity": False, "fluid": f"bloodforge:{fluid}",
        "textures": {"base": "minecraft:item/bucket", "fluid": "neoforge:item/mask/bucket_fluid", "particle": "minecraft:item/bucket"}}})
    lang |= {f"block.bloodforge.{block}": f"Block of {title}", f"block.bloodforge.{fluid}_block": f"Molten {title}",
             f"fluid_type.bloodforge.{fluid}": f"Molten {title}", f"item.bloodforge.{fluid}_bucket": f"Molten {title} Bucket",
             f"material.hephaestus_tools.{name}": title}
    save(DATA / f"bloodforge/loot_table/blocks/{block}.json", {"neoforge:conditions": alone, "type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"bloodforge:{block}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for small, big in (("nugget", "ingot"), ("ingot", "block")):
        save(DATA / f"bloodforge/recipe/alloys/crafting/{name}_{big}_from_{small}s.json", {
            "neoforge:conditions": on, "type": "minecraft:crafting_shaped", "category": "misc", "key": {"#": f"#c:{small}s/{name}"},
            "pattern": ["###"] * 3, "result": {"id": f"bloodforge:{name}_{big}"}})
        save(DATA / f"bloodforge/recipe/alloys/crafting/{name}_{small}s_from_{big}.json", {
            "neoforge:conditions": on, "type": "minecraft:crafting_shapeless", "category": "misc",
            "ingredients": [f"bloodforge:{name}_{big}"], "result": {"id": f"bloodforge:{name}_{small}", "count": 9}})
    save(DATA / f"bloodforge/recipe/alloys/pressing/{name}_plate.json", {
        "neoforge:conditions": [*on, {"type": "neoforge:mod_loaded", "modid": "create"}], "type": "create:pressing",
        "ingredients": [f"#c:ingots/{name}"], "results": [{"id": f"bloodforge:{name}_plate"}]})
    save(DATA / f"c/tags/fluid/{fluid}.json", {"values": [{"id": f"bloodforge:{fluid}", "required": False}]})

for tag in ("mineable/pickaxe", "needs_diamond_tool"):
    save(DATA / f"minecraft/tags/block/{tag}.json", {"values": [{"id": f"bloodforge:{name}_block", "required": False} for name in LOOK]})
path = ASSETS / "lang/en_us.json"
save(path, json.loads(path.read_text()) | lang)
path.write_text(json.dumps(json.loads(path.read_text()), indent=2, ensure_ascii=False) + "\n")
