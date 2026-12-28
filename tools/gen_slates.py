"""Writes the slate line's recipes, item art and text.

Usage: python3 tools/gen_slates.py [--mc 1.21.1] [libs folder]"""
from gen_alloy_assets import ASSETS, DATA, N, art, json, light, picture, ramp, save
from PIL import Image

stone = art(N, "item/tabula_rasa")
SEARED = ["1b1a1d", "2c2a2e", "403d42", "57535a", "757079"]
GLOW = ["5a1118", "a01d28", "e0454a"]


def is_glyph(p):
    return p[3] and max(p[:3]) - min(p[:3]) > 60


def slab(glyph):
    out = Image.new("RGBA", stone.size)
    for y in range(16):
        for x in range(16):
            p = stone.getpixel((x, y))
            if p[3]:
                drawn = glyph and is_glyph(p) and (x + y) % 3
                out.putpixel((x, y), (*(ramp(GLOW, light(p)) if drawn else ramp(SEARED, light(p) * (0.5 if is_glyph(p) else 1.1))), 255))
    return out


for item, glyph in (("seared_tabula", False), ("unfinished_tabula", True)):
    picture(ASSETS / f"textures/item/{item}.png", slab(glyph))
    save(ASSETS / f"models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"bloodforge:item/{item}"}})
    save(ASSETS / f"items/{item}.json", {"model": {"type": "minecraft:model", "model": f"bloodforge:item/{item}"}})

ON = [{"type": "bloodforge:feature", "feature": "slate_line"}]
GATE = [{"type": "bloodforge:feature", "feature": "hellfire_gate"}]
STONE = "hephaestus:molten_seared_stone"
PART = "bloodforge:unfinished_tabula"
SLATES = DATA / "bloodforge/recipe/slates"
for tag in ("cobblestones", "stones"):
    save(SLATES / f"melting/{tag}.json", {
        "neoforge:conditions": ON, "type": "hephaestus:melting", "ingredient": f"#c:{tag}", "fuel": {"id": "minecraft:lava", "amount": 50},
        "result": {"id": STONE, "amount": 250}, "temperature": 800, "time": 100})
save(SLATES / "seared_tabula.json", {
    "neoforge:conditions": ON, "type": "hephaestus:casting_table", "cast": "hephaestus:plate_cast", "cast_consumed": False,
    "fluid": {"id": STONE, "amount": 250}, "cooling_time": 120, "result": {"id": "bloodforge:seared_tabula", "count": 1}})


def line(result, start, loops, blood, spiritus=0):
    """A quarter less blood than the altar asks for."""
    def step(kind, extra=None, **more):
        return {"type": kind, "ingredients": [PART] + ([extra] if extra else []), "results": [{"id": PART}], **more}
    sequence = [step("create:filling", {"ingredient": "neovitae:essentia_vitae_source", "amount": blood}), step("create:pressing")]
    if spiritus:
        sequence.append(step("bloodforge:hellfire_gate", price={"neovitae:raw": spiritus}))
    save(SLATES / f"{result}.json", {
        "neoforge:conditions": ON + (GATE if spiritus else []), "type": "create:sequenced_assembly", "ingredient": start, "loops": loops,
        "transitional_item": {"id": PART}, "results": [{"id": f"neovitae:{result}"}], "sequence": sequence})


line("tabula_rasa", "bloodforge:seared_tabula", 2, 375)
line("tabula_robur", "neovitae:tabula_rasa", 3, 500, 1)
line("tabula_animata", "neovitae:tabula_robur", 5, 750, 4)
save(DATA / "bloodforge/tags/fluid/quenching_blood.json", {"values": [{"id": "neovitae:essentia_vitae_source", "required": False}]})

path = ASSETS / "lang/en_us.json"
path.write_text(json.dumps(json.loads(path.read_text()) | {
    "item.bloodforge.seared_tabula": "Seared Tabula",
    "item.bloodforge.unfinished_tabula": "Unfinished Tabula",
    "bloodforge.configuration.spout_casting": "Spout casting",
    "bloodforge.configuration.blood_quenching": "Blood quenching",
    "bloodforge.configuration.slate_line": "Slate line",
    "tooltip.bloodforge.quenched": "Blood-Quenched",
    "tooltip.bloodforge.quenched.tool": "Blood-Quenched parts: %s",
}, indent=2, ensure_ascii=False) + "\n")
