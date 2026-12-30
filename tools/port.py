"""Spells 26.1.2 recipes and item models the way 1.21.1 wants them.

gen_gear.py and gen_hammers.py write for 26.1.2 alone: run this after them, and it respells what they wrote.
"""
import json
import math
import pathlib
import shutil


def ingredient(value):
    """1.21.1 has no plain strings for ingredients."""
    if isinstance(value, str):
        return {"tag": value[1:]} if value.startswith("#") else {"item": value}
    if "neoforge:ingredient_type" in value:
        return {"type" if key == "neoforge:ingredient_type" else key: part for key, part in value.items()}
    if "ingredient" in value:
        return {"type": "neoforge:single", "amount": value["amount"], "fluid": value["ingredient"]}
    return value


def recipe(value):
    kind = value.get("type", "")
    value = dict(value)
    if kind == "hephaestus:alloy":
        value["type"] = "hephaestus:alloying"
    elif kind == "hephaestus:casting_table":
        result = value["result"]
        value |= {"cast": ingredient(value["cast"]), "count": result.get("count", 1), "result": result["id"]}
    elif kind == "hephaestus:casting_basin":
        value |= {"input": value.pop("fluid"), "time": value.pop("cooling_time"), "result": value["result"]["id"]}
    elif kind == "minecraft:crafting_shaped":
        value["key"] = {key: ingredient(part) for key, part in value["key"].items()}
    elif kind == "neovitae:hellfire_forge":
        value["inputs"] = [ingredient(part) for part in value["inputs"]]
    elif kind == "bloodforge:suit_plating":
        value |= {part: ingredient(value[part]) for part in ("template", "base", "addition")}
    else:
        if "ingredient" in value:
            value["ingredient"] = ingredient(value["ingredient"])
        if "ingredients" in value:
            value["ingredients"] = [ingredient(part) for part in value["ingredients"]]
        if "sequence" in value:
            value["sequence"] = [recipe(step) for step in value["sequence"]]
    return value


def item_model(item, model):
    """What models/item/<item>.json has to say, or None if the model of that name will do."""
    kind = model["type"]
    if kind == "minecraft:model":
        return None if model["model"] == f"bloodforge:item/{item}" else {"parent": model["model"]}
    if kind == "neoforge:fluid_container":
        return {"parent": "neoforge:item/bucket", "apply_fluid_luminosity": model["apply_fluid_luminosity"], "fluid": model["fluid"], "loader": kind}
    if kind == "minecraft:select":
        cases = model["cases"]
        return {"parent": model["fallback"]["model"], "overrides": [
            {"predicate": {model["component"]: (i + 1) / len(cases)}, "model": case["model"]["model"]} for i, case in enumerate(cases)]}
    raise ValueError(f"{item}: no 1.21.1 form for {kind}")


# --- what gen_gear.py and gen_hammers.py write, all at once ---

CORNERS = {  # x, y and z of each corner, 0 for `from` and 1 for `to`, in the order the texture's corners go
    "down": ("001", "000", "100", "101"), "up": ("010", "011", "111", "110"), "north": ("110", "100", "000", "010"),
    "south": ("011", "001", "101", "111"), "west": ("010", "000", "001", "011"), "east": ("111", "101", "100", "110")}


def turned(point, turn):
    """A corner after its box is turned: about x, then y, then z, at any angle."""
    angles = {axis: math.radians(turn.get(axis, 0)) for axis in "xyz"}
    if "axis" in turn:
        angles[turn["axis"]] = math.radians(turn["angle"])
    x, y, z = (p - o for p, o in zip(point, turn["origin"]))
    c, s = math.cos(angles["x"]), math.sin(angles["x"])
    y, z = y * c - z * s, y * s + z * c
    c, s = math.cos(angles["y"]), math.sin(angles["y"])
    x, z = x * c + z * s, z * c - x * s
    c, s = math.cos(angles["z"]), math.sin(angles["z"])
    x, y = x * c - y * s, x * s + y * c
    return [p + o for p, o in zip((x, y, z), turn["origin"])]


def shape(elements):
    """Boxes as an OBJ: 1.21.1 only turns a box about one axis, by 22.5 degrees at a time."""
    points, places, normals, faces = [], [], [], []
    for box in elements:
        for side, face in box["faces"].items():
            corners = [[box["to" if far == "1" else "from"][i] for i, far in enumerate(corner)] for corner in CORNERS[side]]
            if "rotation" in box:
                corners = [turned(corner, box["rotation"]) for corner in corners]
            a, b, c = corners[:3]
            u, v = [q - p for p, q in zip(a, b)], [q - p for p, q in zip(a, c)]
            normal = [u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]]
            length = math.hypot(*normal)
            if not length:
                continue
            left, top, right, bottom = face["uv"]
            start = len(points) + 1
            points += corners
            places += [(left, top), (left, bottom), (right, bottom), (right, top)]
            normals.append([n / length for n in normal])
            faces.append(" ".join(f"{start + i}/{start + i}/{len(normals)}" for i in range(4)))
    line = lambda kind, values: kind + " " + " ".join(f"{value + 0:.6f}" for value in values)
    return "\n".join(["mtllib held.mtl", *(line("v", (p / 16 for p in point)) for point in points), *(line("vt", (p / 16 for p in place)) for place in places),
                      *(line("vn", normal) for normal in normals), "usemtl held", *("f " + face for face in faces)]) + "\n"


def held_item(name, model, models):
    """A flat picture in menus and on the ground, and a shape in the hand."""
    flat = models / f"{name}_flat.json"
    if not flat.exists():
        flat.write_text((models / f"{name}.json").read_text())
    value = {"loader": "neoforge:separate_transforms", "gui_light": "front", "textures": {"particle": f"bloodforge:item/gear/{name}"},
             "base": {"parent": f"bloodforge:item/{name}_in_hand"},
             "perspectives": {place: {"parent": f"bloodforge:item/{name}_flat"} for place in ("gui", "ground", "fixed")}}
    if model["fallback"]["type"] == "minecraft:condition":
        value["overrides"] = [{"predicate": {"bloodforge:umbrella_raised": raised}, "model": f"bloodforge:item/{name}_{state}"} for raised, state in ((0.5, "half"), (1, "open"))]
    return value


def main():
    save = lambda path, value: path.write_text(json.dumps(value, indent=2) + "\n")
    resources = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources"
    assets, data = resources / "assets/bloodforge", resources / "data"
    models = assets / "models/item"
    atlas = resources / "assets/minecraft/atlases/items.json"
    if atlas.exists():  # one atlas for everything, and a fixed "_" before a colour's name
        value = json.loads(atlas.read_text())
        for source in value["sources"]:
            separator = source.pop("separator", "_")
            source["permutations"] = {separator[1:] + key: palette for key, palette in source["permutations"].items()}
        save(atlas.with_name("blocks.json"), value)
        atlas.unlink()
    for path in sorted((assets / "items").glob("*.json")):
        model = json.loads(path.read_text())["model"]
        value = held_item(path.stem, model, models) if model.get("property") == "minecraft:display_context" else item_model(path.stem, model)
        if value and "overrides" in value and "parent" in value:  # one that has a model of its own already keeps it
            value = json.loads((models / f"{path.stem}.json").read_text()) | {"overrides": value["overrides"]}
        if value:
            save(models / f"{path.stem}.json", value)
    shutil.rmtree(assets / "items", ignore_errors=True)
    for path in sorted(models.glob("*.json")):
        value = json.loads(path.read_text())
        if "elements" not in value or not path.stem.endswith(("_in_hand", "_half", "_open")):
            continue
        obj = assets / f"models/item/held/{path.stem}.obj"
        obj.parent.mkdir(exist_ok=True)
        obj.write_text(shape(value["elements"]))
        save(path, {"loader": "neoforge:obj", "model": f"bloodforge:models/item/held/{path.stem}.obj", "automatic_culling": False, "shade_quads": True,
                    **{key: value[key] for key in ("gui_light", "textures", "display")}})
    (assets / "models/item/held/held.mtl").write_text("newmtl held\nmap_Kd #t\n")
    for path in [*(data / "bloodforge/recipe/gear").glob("*.json"), *(data / "bloodforge/recipe/hammers").glob("*.json"), *(data / "thaumaturge/recipe/crucible").glob("*.json")]:
        value = json.loads(path.read_text())
        if value["type"] == "minecraft:crafting_transmute":
            value = {"neoforge:conditions": value["neoforge:conditions"], "type": "bloodforge:remake", "category": value["category"],
                     "ingredients": [value["input"]] + [value["material"]] * value.get("material_count", 1), "result": value["result"]}
        if path.stem.endswith("_spear"):
            value["neoforge:conditions"].append({"type": "neoforge:mod_loaded", "modid": "vanillabackport"})
        value = recipe(value)
        for part in ("template", "base", "addition"):
            if part in value:
                value[part] = ingredient(value[part])
        if "catalyst" in value:
            value["catalyst"] = ingredient(value["catalyst"])
        text = json.dumps(value, indent=2).replace("minecraft:copper_tool_materials", "c:ingots/copper")
        path.write_text(text + "\n")
    # worn armour has its pictures elsewhere, and no small one for babies
    worn, equipment = assets / "textures/models/armor", assets / "textures/entity/equipment"
    for folder, layer in ("humanoid", 1), ("humanoid_leggings", 2):
        for path in sorted((equipment / folder).glob("*.png")):
            worn.mkdir(parents=True, exist_ok=True)
            path.replace(worn / f"{path.stem}_layer_{layer}.png")
    shutil.rmtree(equipment, ignore_errors=True)
    shutil.rmtree(assets / "equipment", ignore_errors=True)


if __name__ == "__main__":
    main()
