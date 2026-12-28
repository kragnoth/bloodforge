"""Builds the Eldritch Wing: two dungeon rooms of Outer Lands stone, their loot, and a key of NeoVitae's with Thaumaturge's eldritch eye in it.

Usage: python3 tools/gen_wing.py [--mc 1.21.1] [libs folder]"""
import gzip, struct
from gen_alloy_assets import ASSETS, DATA, N, OLD, T, art, light, picture, ramp, save
from PIL import Image

DATA_VERSION = 3955 if OLD else 4790
W, H = 17, 13
FLOOR, TOP, MID = 2, 12, 8
ON = [{"type": "bloodforge:feature", "feature": "eldritch_wing"}]


def tag(value):
    """(type id, payload) of a value: int, float, str, bytes-free lists and dicts are all a structure needs."""
    if isinstance(value, bool):
        return 1, struct.pack(">b", value)
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, float):
        return 6, struct.pack(">d", value)
    if isinstance(value, str):
        raw = value.encode()
        return 8, struct.pack(">H", len(raw)) + raw
    if isinstance(value, list):
        items = [tag(v) for v in value]
        return 9, struct.pack(">bi", items[0][0] if items else 0, len(items)) + b"".join(p for _, p in items)
    out = b""
    for key, v in value.items():
        kind, payload = tag(v)
        out += struct.pack(">bH", kind, len(key)) + key.encode() + payload
    return 10, out + b"\0"


def write(name, blocks, entities):
    palette, listed = [], []
    for pos, (state, props, extra) in sorted(blocks.items()):
        entry = {"Name": state, **({"Properties": props} if props else {})}
        if entry not in palette:
            palette.append(entry)
        listed.append({"state": palette.index(entry), "pos": list(pos), **({"nbt": extra} if extra else {})})
    data = {"DataVersion": DATA_VERSION, "size": [W, H, W], "palette": palette, "blocks": listed, "entities": [
        {"pos": [x + 0.5, float(y), z + 0.5], "blockPos": [x, y, z], "nbt": {"id": kind, "PersistenceRequired": True}} for kind, (x, y, z) in entities]}
    path = DATA / f"bloodforge/structure/eldritch_wing/{name}.nbt"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(b"\x0a\0\0" + tag(data)[1], mtime=0))


INSET = {"thaumaturge:eldritch_crust", "thaumaturge:eldritch_crust_glowing", "thaumaturge:eldritch_stone_crystal"}
SIDES = {"down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}


def shell(wall, band, floor, ceiling):
    """A closed room with a 3x3 doorway in the middle of each wall."""
    blocks = {}
    for x in range(W):
        for y in range(H):
            for z in range(W):
                edge = x in (0, W - 1) or z in (0, W - 1)
                door = edge and FLOOR < y <= FLOOR + 3 and (abs(x - MID) <= 1 or abs(z - MID) <= 1)
                name = "minecraft:air"
                if y <= FLOOR:
                    name = floor(x, z) if y == FLOOR else wall
                elif y == TOP:
                    name = ceiling
                elif edge and not door:
                    name = band if y == FLOOR + 5 else wall
                blocks[x, y, z] = (name, {}, None)
    return blocks


def put(blocks, pos, name, props=None, extra=None):
    blocks[pos] = (f"thaumaturge:{name}" if ":" not in name else name, props or {}, extra)


def chest(blocks, pos, facing):
    put(blocks, pos, "minecraft:chest", {"facing": facing, "type": "single", "waterlogged": "false"},
        {"id": "minecraft:chest", "LootTable": "bloodforge:chests/eldritch_wing"})


def join(blocks):
    for (x, y, z), (name, props, extra) in list(blocks.items()):
        if name in INSET:
            near = {side: str(blocks.get((x + dx, y + dy, z + dz), ("",))[0] == name).lower() for side, (dx, dy, dz) in SIDES.items()}
            blocks[x, y, z] = (name, {**props, **near}, extra)


def corners(inset):
    return [(x, z) for x in (inset, W - 1 - inset) for z in (inset, W - 1 - inset)]


def crab_nest():
    path = lambda x, z: "thaumaturge:stone_ancient_tile" if abs(x - MID) <= 1 or abs(z - MID) <= 1 else "thaumaturge:stone_ancient_rock"
    b = shell("thaumaturge:stone_ancient", "thaumaturge:stone_ancient_glyphed", path, "thaumaturge:stone_ancient_rock")
    for x, z in corners(3):
        sx, sz = (1 if x < MID else -1), (1 if z < MID else -1)
        for y in range(FLOOR + 1, TOP):
            put(b, (x, y, z), "stone_ancient")
        put(b, (x, FLOOR + 3, z), "eldritch_crab_spawner", {"facing": "east" if sx > 0 else "west"})
        for dx, dz in ((0, 0), (1, 0), (0, 1), (-1, 0)):
            put(b, (x - 2 * sx + dx * sx, FLOOR, z - 2 * sz + dz * sz), "eldritch_crust")
        put(b, (x - sx, FLOOR + 1, z - 2 * sz), "eldritch_crust")
        put(b, (x + 2 * sx, FLOOR, z + 2 * sz), "eldritch_crust_glowing")
        put(b, (x + sx, TOP - 1, z), "eldritch_crust_glowing")
        put(b, (x, TOP - 1, z + sz), "eldritch_crust")
    for dx, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        put(b, (MID + dx, FLOOR + 1, MID + dz), "stone_ancient_tile")
        put(b, (MID + dx, TOP - 1, MID + dz), "eldritch_crust_glowing")
    chest(b, (MID, FLOOR + 2, MID), "south")
    join(b)
    write("crab_nest", b, [("thaumaturge:eldritch_crab", (MID - 3, FLOOR + 1, MID + 1)), ("thaumaturge:eldritch_crab", (MID + 3, FLOOR + 1, MID - 1))])


def guardian_hall():
    ring = lambda x, z: "thaumaturge:eldritch_stone" if max(abs(x - MID), abs(z - MID)) in (4, 7) else "thaumaturge:stone_eldritch_tile"
    b = shell("thaumaturge:eldritch_stone", "thaumaturge:stone_eldritch_tile", ring, "thaumaturge:eldritch_rock")
    for x, z in corners(4):
        for y in range(FLOOR + 1, TOP):
            put(b, (x, y, z), "stone_eldritch_pillar", {"axis": "y"})
        put(b, (x, FLOOR + 5, z), "eldritch_stone_crystal")
    for x, z in corners(1):
        put(b, (x, FLOOR + 1, z), "eldritch_stone_crystal")
        put(b, (x, FLOOR + 2, z), "eldritch_rock")
    for x in range(MID - 2, MID + 3):
        for z in range(MID - 2, MID + 3):
            if max(abs(x - MID), abs(z - MID)) < 2:
                put(b, (x, FLOOR + 1, z), "eldritch_stone")
            elif abs(x - MID) != abs(z - MID):
                put(b, (x, FLOOR + 1, z), "slab_eldritch", {"type": "bottom", "waterlogged": "false"})
    chest(b, (MID - 1, FLOOR + 2, MID), "west")
    chest(b, (MID + 1, FLOOR + 2, MID), "east")
    put(b, (MID, FLOOR + 1, MID), "eldritch_stone_crystal")
    put(b, (MID, TOP, MID), "eldritch_stone_crystal")
    join(b)
    write("guardian_hall", b, [("thaumaturge:eldritch_guardian", (MID, FLOOR + 1, MID - 4)), ("thaumaturge:eldritch_guardian", (MID, FLOOR + 1, MID + 4))])


crab_nest()
guardian_hall()

VOID, TEETH = ["0d0718", "24133c", "432668", "6b429a", "a57bd6", "e0c8f8"], ["5a3208", "a8691a", "e0a52c", "ffe07a"]
base, eye = art(N, "item/standard_key"), art(T, "item/eldritch_eye")
key = Image.new("RGBA", (16, 16))
tones = [light(p) for p in base.get_flattened_data() if p[3] and not (p[0] > 2 * p[1] and p[0] > 90)]
low, high = min(tones), max(tones)
for y in range(16):
    for x in range(16):
        p = base.getpixel((x, y))
        if not p[3]:
            continue
        shade = (light(p) - low) / (high - low)
        red = p[0] > 2 * p[1] and p[0] > 90
        key.putpixel((x, y), (*(ramp(VOID, 0.3) if red else ramp(TEETH if x >= 9 and y > 9 else VOID, min(max(shade, 0), 1))), 255))
for dy, row in enumerate(("ooooo", "oGgGo", "ogPgo", "oGgGo", ".ooo.")):
    for dx, cell in enumerate(row):
        spot = {"o": (2 + dx * 2, 3 + dy * 2), "G": (6, 5), "g": (5, 7), "P": (8, 7)}.get(cell)
        if spot and key.getpixel((5 + dx, 1 + dy))[3]:
            p = {"o": ramp(TEETH, 0.75 - dy * 0.12), "G": eye.getpixel((5, 8))[:3], "g": eye.getpixel((10, 8))[:3], "P": eye.getpixel((8, 7))[:3]}[cell]
            key.putpixel((5 + dx, 1 + dy), (*p, 255))
picture(ASSETS / "textures/item/eldritch_key.png", key)
save(ASSETS / "models/item/eldritch_key.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "bloodforge:item/eldritch_key"}})
save(ASSETS / "items/eldritch_key.json", {"model": {"type": "minecraft:model", "model": "bloodforge:item/eldritch_key"}})

save(DATA / "bloodforge/recipe/eldritch_wing/eldritch_key.json", {"neoforge:conditions": ON, "type": "neovitae:hellfire_forge", "minDrain": 512.0, "drain": 128.0,
     "inputs": ["neovitae:simple_key", "thaumaturge:eldritch_eye", "neovitae:tabula_animata", "thaumaturge:void_seed"], "output": {"id": "bloodforge:eldritch_key", "count": 4}})
save(DATA / "bloodforge/loot_table/chests/eldritch_wing.json", {"neoforge:conditions": ON, "type": "minecraft:chest", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:loot_table", "value": f"{table}"}]} for table in
    ("neovitae:chests/standard_dungeon/decent_loot", "thaumaturge:chests/treasure_uncommon")] + [
    {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.35}], "entries": [{"type": "minecraft:loot_table", "value": table} for table in
     ("neovitae:chests/standard_dungeon/great_loot", "thaumaturge:chests/treasure_rare")]}]})
