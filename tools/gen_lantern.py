"""Draws the Last Lantern after NeoVitae's blood lantern, with Creative Engineering's steel and Create's blaze flame, and writes its data.

Usage: python3 tools/gen_lantern.py [libs folder]"""
import json, sys
sys.argv = sys.argv[:2]
from gen_alloy_assets import ASSETS, DATA, C, E, EDGE, GOLD, VOID, art, light, picture, ramp, save
from PIL import Image

rod, fire = art(E, "item/steel_rod"), art(C, "block/blaze_burner_flame")
steel = sorted({p[:3] for p in rod.get_flattened_data() if p[3]}, key=light)
flame_light = [[light(fire.getpixel((x, y))) if fire.getpixel((x, y))[3] else 0 for x in range(16)] for y in range(16)]
FLAMES = {
    "blood": ["3a060b", "7d101b", "c8242c", "f4604f", "ffd0b8"],
    "vis": ["24123f", "53298f", "8b51d6", "c493ff", "f5e6ff"],
    "fuel": ["5a2205", "b3520b", "f0901c", "ffc84a", "fff6c8"],
    "none": ["0c0a12", "14111c", "1c1826", "262033", "322a42"],
}
FLAMES["out"] = FLAMES["none"]


SHAPE = """
.......vv.......
......v..v......
......v..V......
.......vV.......
......vVLv......
.....vVLLVv.....
....vVVLLVVv....
...geEeEEeEeg...
...sffffffffS...
...sffffffffS...
...sffffffffS...
...sffffffffS...
...sffffffffS...
...sffffffffS...
...gVLVVVVLVg...
....vvvvvvvv....
""".split()
METAL = {"v": ramp(VOID, 0.42), "V": ramp(VOID, 0.68), "L": ramp(VOID, 0.92), "e": ramp(EDGE, 0.5), "E": ramp(EDGE, 0.85),
         "s": steel[-2], "S": steel[len(steel) // 2], "g": ramp(GOLD, 0.7)}


def lantern(colors, glass=True, posts=True):
    out = Image.new("RGBA", (16, 16))
    for y, row in enumerate(SHAPE):
        for x, key in enumerate(row):
            if key == "." or key == "f" and not glass:
                continue
            if key == "f":
                near = 1 - (abs(x - 7.5) / 5 + abs(y - 11.5) / 6)
                pixel = ramp(colors, near + (flame_light[(y - 6) % 16][x] - 0.5) * 0.25)
            else:
                pixel = METAL["V" if key in "sSg" and not posts else key]
            out.putpixel((x, y), (*pixel, 255))
    return out


for name, colors in FLAMES.items():
    picture(ASSETS / f"textures/item/last_lantern_{name}.png", lantern(colors))
    save(ASSETS / f"models/item/last_lantern_{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"bloodforge:item/last_lantern_{name}"}})
picture(ASSETS / "textures/item/lantern_frame.png", lantern(FLAMES["none"], glass=False, posts=False))
picture(ASSETS / "textures/item/unfinished_last_lantern.png", lantern(FLAMES["none"], glass=False))
for item in ("lantern_frame", "unfinished_last_lantern"):
    save(ASSETS / f"models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"bloodforge:item/{item}"}})
    save(ASSETS / f"items/{item}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:item/{item}"}})


def model(name):
    return {"type": "minecraft:model", "model": f"bloodforge:item/last_lantern_{name}"}


save(ASSETS / "items/last_lantern.json", {"model": {
    "type": "minecraft:select", "property": "minecraft:component", "component": "bloodforge:lantern_flame",
    "cases": [{"when": name, "model": model(name)} for name in FLAMES if name != "none"], "fallback": model("none")}})
save(ASSETS / "blockstates/lantern_glow.json", {"variants": {"": {"model": "minecraft:block/air"}}})

ON = [{"type": "bloodforge:feature", "feature": "last_lantern"}]
save(DATA / "bloodforge/recipe/last_lantern/frame.json", {
    "neoforge:conditions": [*ON, {"type": "bloodforge:feature", "feature": "alloys"}], "type": "hephaestus:casting_basin",
    "cooling_time": 200, "fluid": {"id": "bloodforge:molten_voidforged", "amount": 270}, "result": {"id": "bloodforge:lantern_frame"}})
part = "bloodforge:unfinished_last_lantern"


def step(kind, extra=None, **more):
    return {"type": kind, "ingredients": [part] + ([extra] if extra else []), "results": [{"id": part}], **more}


save(DATA / "bloodforge/recipe/last_lantern/assembly.json", {
    "neoforge:conditions": [*ON, *({"type": "bloodforge:feature", "feature": f} for f in ("alloys", "chalk_circles", "hellfire_gate", "pedestal_station"))],
    "type": "create:sequenced_assembly", "ingredient": "bloodforge:lantern_frame", "loops": 4, "transitional_item": {"id": part},
    "results": [{"id": "bloodforge:last_lantern"}],
    "sequence": [
        step("create:deploying", "creativeengineering:steel_rod"),
        step("create:deploying", "creative_arsenal:rivet"),
        step("create:deploying", "#c:glass_panes"),
        step("bloodforge:chalk_circle", price={"neovitae:blood": 2500}),
        step("bloodforge:hellfire_gate", price={"neovitae:raw": 50}),
        step("bloodforge:pedestal", price={"thaumaturge:lux": 8, "thaumaturge:tenebrae": 8}),
    ]})
save(DATA / "bloodforge/tags/fluid/lantern_blood.json", {"values": [{"id": "neovitae:essentia_vitae_source", "required": False}]})
save(DATA / "bloodforge/tags/fluid/lantern_fuel.json", {"values": [
    {"id": f"#creativeengineering:engine_fuels/{fuel}", "required": False} for fuel in ("diesel", "biodiesel", "kerosene", "gasoline")]})
save(DATA / "curios/tags/item/belt.json", {"values": [{"id": "bloodforge:last_lantern", "required": False}]})
path = ASSETS / "lang/en_us.json"
path.write_text(json.dumps(json.loads(path.read_text()) | {
    "item.bloodforge.last_lantern": "The Last Lantern",
    "item.bloodforge.lantern_frame": "Lantern Frame",
    "item.bloodforge.unfinished_last_lantern": "Unfinished Last Lantern",
    "bloodforge.configuration.last_lantern": "The Last Lantern",
    "tooltip.bloodforge.lantern.empty": "Fill it with blood or refined fuel, or use it to draw vis from the aura",
    "tooltip.bloodforge.lantern.blood": "Burning blood: about %s min",
    "tooltip.bloodforge.lantern.vis": "Burning vis: about %s min",
    "tooltip.bloodforge.lantern.fuel": "Burning fuel: about %s min",
    "tooltip.bloodforge.lantern.blood.does": "Outlines nearby creatures, even through walls, and drives demons off",
    "tooltip.bloodforge.lantern.vis.does": "Reveals the aura and holds back taint",
    "tooltip.bloodforge.lantern.fuel.does": "Shines brightest; no monsters spawn nearby",
    "tooltip.bloodforge.lantern.saves": "Stops one fatal blow, and goes out",
    "tooltip.bloodforge.lantern.out.blood": "Gone out. Light it again at a blood altar holding 1,000 blood",
    "tooltip.bloodforge.lantern.out.vis": "Gone out. Light it again at an arcane pedestal, with 8 Lux in jars nearby",
    "tooltip.bloodforge.lantern.out.fuel": "Gone out. Light it again at a lit Blaze Burner",
    "message.bloodforge.lantern.saved": "The lantern dies in your place",
    "message.bloodforge.lantern.relit": "The lantern will burn again",
    "message.bloodforge.lantern.needs.blood": "The altar needs 1,000 blood",
    "message.bloodforge.lantern.needs.vis": "Jars nearby need 8 Lux",
}, indent=2, ensure_ascii=False) + "\n")
