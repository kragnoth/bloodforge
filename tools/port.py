"""Spells 26.1.2 recipes and item models the way 1.21.1 wants them."""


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
