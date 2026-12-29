"""Umbrella spears after Kragnoth's mockup: folded, loosely rolled and tied, a spearhead on top, a cane hook below.
Held as umbrella fighters hold theirs: by the shaft above the hook.
Writes <kind>.json (a model standing point up), .png and _icon.png here. Run this, then tools/gen_gear.py."""
import json, math, pathlib
from PIL import Image
OUT = pathlib.Path(__file__).resolve().parent
BLOOD = ["1c0508", "3f0a12", "6d101b", "a31a26", "d83a3c", "ff8a74"]; STEEL = ["1b2028", "363f4b", "56636f", "80909b", "b4c2ca", "eef5f6"]
VIOLET = ["1e1636", "382a63", "55428f", "7a65b8", "a995dc", "e2d8fb"]; ROSE = ["260b22", "551640", "8c2560", "c24480", "ec83ac", "ffd6e2"]
GOLD = ["4a2a0c", "8a5516", "c68a27", "edbd45", "ffe382", "fffbd6"]; VOID = ["0d0818", "1b1030", "2c1a4c", "432a70", "5f409a", "8a66c8"]
FROST = ["0d2c35", "1c5a64", "38949a", "6fcac9", "b0f0ea", "f2ffff"]; EDGE = ["0d2c35", "1a3f55", "2a5f78", "3f8f9c", "67bfc0", "a8ebe4"]
DUSK = ["171016", "2a1c28", "43303d", "5c4350", "7a5d68", "a08890"]; WOOD = ["1d130b", "33220f", "4a3318", "624520", "7d5a2c", "96713c"]
# cloth, hems and tie (lower hem, tie, upper hem), metal, shaft
LOOK = {"blood_steel": (BLOOD, (STEEL,) * 3, STEEL, WOOD), "sanguine_thaumium": (ROSE, (VIOLET,) * 3, VIOLET, WOOD), "auric_thaumium": (GOLD, (VIOLET,) * 3, GOLD, WOOD),
        "voidforged": (VOID, (EDGE,) * 3, EDGE, DUSK), "primordial": (["1e151c", "382731", "584150", "765a69", "987b89", "bfa3ae"], (ROSE, GOLD, FROST), FROST, DUSK)}
IRON = ["2b2b2b", "4e4e4e", "7a7a7a", "a6a6a6", "d0d0d0", "ffffff"]; COPPER = ["4a1f10", "7a3a20", "a8553a", "cf7352", "ee9a74", "ffcfae"]; PATINA = ["10332b", "1d5547", "2f7d68", "4aa386", "74c9a5", "b4efd0"]
GEM = ["06302f", "0c5b58", "1a908a", "33c9bd", "7bf0e2", "e4fffb"]; LEAF = ["0f2408", "1e4410", "316a1a", "4a9026", "72ba3b", "b5e86a"]; SAPPHIRE = ["0a1236", "13215c", "1c368c", "2a55bd", "4a86e0", "9cc8ff"]
CYAN = ["0a3044", "0f5570", "1582a0", "24b4cf", "62dcec", "c8fbff"]; LINEN = ["3f3220", "6b583a", "988058", "bfa87c", "dccba3", "f7edd2"]; PLANK = ["2f2110", "513a1c", "74552b", "987240", "b8935a", "dcbd84"]
SOOT = ["0e0c10", "1c1a20", "2d2a32", "403c46", "56515e", "807a8a"]; NETHER = ["171114", "2c2226", "453a3f", "605258", "80727a", "ada0a8"]; IVORY = ["5a4a2a", "8c7a52", "bba980", "ddcfaa", "f3ead0", "ffffff"]
BRASS = ["3d2409", "6f4614", "a87424", "d3a141", "f0cd74", "fff3bd"]; LEATHER = ["22100a", "42210f", "663617", "8a4f24", "ad6f39", "d59c61"]
LOOK |= {"wooden": (LINEN, (LEAF,) * 3, PLANK, WOOD), "copper": (PATINA, (COPPER,) * 3, COPPER, WOOD), "iron": (SAPPHIRE, (CYAN,) * 3, IRON, WOOD),
         "golden": (GOLD, (IVORY,) * 3, GOLD, WOOD), "diamond": (LEAF, (GEM,) * 3, GEM, WOOD), "netherite": (SOOT, (GOLD,) * 3, NETHER, DUSK),
         "wrenchbrella": (LEATHER, (BRASS,) * 3, BRASS, WOOD)}


def ramp(colors, t):
    t = max(0, min(1, t)) * (len(colors) - 1); i = min(int(t), len(colors) - 2)
    a, b = (tuple(int(c[k:k + 2], 16) for k in (0, 2, 4)) for c in colors[i:i + 2])
    return tuple(round(p + (q - p) * (t - i)) for p, q in zip(a, b)) + (255,)


class Model:
    def __init__(self):
        self.img, self.parts, self.x, self.y, self.row = Image.new("RGBA", (64, 64)), [], 0, 0, 0

    def patch(self, w, h, color):
        """A piece of texture; returns the uv of any part of it."""
        if self.x + w > 64: self.x, self.y, self.row = 0, self.y + self.row, 0
        X, Y = self.x, self.y; assert Y + h <= 64, "texture full"
        for y in range(h):
            for x in range(w): self.img.putpixel((X + x, Y + y), color(x, y))
        self.x += w; self.row = max(self.row, h)
        return lambda x0=0, y0=0, x1=w, y1=h: [(X + x0) / 4, (Y + y0) / 4, (X + x1) / 4, (Y + y1) / 4]

    def box(self, a, b, faces, turn=None):
        part = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {k: {"uv": v, "texture": "#t"} for k, v in faces.items()}}
        if turn: part["rotation"] = {"origin": [8, turn[0], 8], "x": round(turn[1], 2), "y": round(turn[2], 2), "z": 0}
        self.parts.append(part)

    def block(self, x, y, z, w, h, d, uv):
        """A plain box around a centre line, one patch on all sides."""
        self.box([x - w / 2, y, z - d / 2], [x + w / 2, y + h, z + d / 2], {k: uv() for k in ("north", "south", "east", "west", "up", "down")})


def rolled(m, cloth, hem, tie, brim, ring, cap, band, dark):
    # cloth: eight pleats, every other one deeper and darker, flaring both ways from the tie
    def pleats(at, length, tilt, trim, up):
        n = math.ceil(length)
        for outer in (True, False):
            def color(x, y):
                y = y if up else n - 1 - y                       # row 0 is the free end
                if y == 0 or (y == 1 and x in (0, 3) and outer): return ramp(trim, (.78 if outer else .5) - .07 * x)
                fold = (.72, .6, .5, .34) if outer else (.3, .36, .32, .22)
                return ramp(cloth, fold[x] + (.07 if (x * 3 + y) % 5 == 0 else 0) - .012 * y)
            p = m.patch(4, n, color); mid = n // 2
            for k in range(8):
                if (k % 2 == 0) != outer: continue
                far = length + ((0, .5, -.4, .3, .4, -.3, .2, -.5)[k]); r, thick, lean = (1.9, 1.2, tilt) if outer else (1.5, 1.1, tilt * .9)
                for lo, hi, w, rows in ((0, far * .3, 1.7, (n - 2, n)), (far * .3, far * .62, 2.8, (mid - 1, n - 2)), (far * .62, far, 3.9 if outer else 3.6, (0, mid - 1))):
                    rows = rows if up else (n - rows[1], n - rows[0]); a, b = (at + lo, at + hi) if up else (at - hi, at - lo)
                    x0, x1 = (0, 4) if w > 3 else (1, 3) if w < 2 else (0, 4); f = p(x0, rows[0], x1, rows[1]); edge = p(0, 0, 4, 1) if up else p(0, n - 1, 4, n)
                    m.box([8 - w / 2, a, 8 + r - thick], [8 + w / 2, b, 8 + r], {"south": f, "north": dark(), "east": p(3, rows[0], 4, rows[1]), "west": p(0, rows[0], 1, rows[1]), "up": edge, "down": edge}, (at, lean if up else -lean, k * 45))
    pleats(9.4, 12.2, 13.5, hem, False); pleats(10.6, 9.6, 15, brim, True)
    for turn in (0, 45): m.box([5.85, 9.2, 5.85], [10.15, 10.8, 10.15], {k: band() for k in ("north", "south", "east", "west", "up", "down")}, (10, 0, turn))
    m.block(10.5, 8.9, 8, .9, 2.2, 1.6, band)                                                                       # the button of the tie
    for w, y, h in ((3.2, 5, 5), (4.6, 0, 5), (3.4, 10, 5), (4.8, 15, 4)): m.block(8, y, 8, w, h, w, dark)                                # nothing to see between the pleats
    # top of the roll, rib tips, neck
    top = m.patch(4, 3, lambda x, y: ramp(cloth, (.62, .5, .36)[y] - .05 * x))
    for turn in (0, 45): m.box([5.5, 18.4, 5.5], [10.5, 20.6, 10.5], {k: top() for k in ("north", "south", "east", "west", "up", "down")}, (19, 0, turn))
    for k in range(8): m.box([7.65, 19.6, 9.7], [8.35, 21.5 + (k % 3) * .4, 10.4], {f: cap(k % 2, 0, 1 + k % 2, 3) for f in ("north", "south", "east", "west", "up", "down")}, (20, -3, k * 45))
    m.block(8, 20.6, 8, 3, 1.1, 3, ring)


def canopy(m, cloth, hem, metal, ring, lean):
    """The open umbrella: eight gores in two rings, each leaning further down, with ribs along the seams."""
    top, wedge = 21.4, math.tan(math.radians(22.5)); r, y = 1, top
    rib = m.patch(2, 9, lambda x, y: ramp(metal, .72 - .2 * x))
    for n, (length, turn) in enumerate(zip((9, 8), lean)):
        a = math.radians(turn); far = r + length * math.cos(a); drop = y - length * math.sin(a)
        wide = 2 * wedge * far; w = math.ceil(wide); start = r + 0
        def color(shade, w=w, start=start, far=far, n=n, length=length):
            def c(x, v):
                at = start + (far - start) * (v + 1) / length                    # how far out this row is
                off = abs(x + .5 - w / 2)
                if off > wedge * at + .3: return (0, 0, 0, 0)
                if n == 1 and v == length - 1: return ramp(hem, .72 * shade)
                return ramp(cloth, (.66 - .035 * off - .012 * v - .08 * n + (.05 if (x * 5 + v * 3) % 7 == 0 else 0)) * shade)
            return c
        over, under = m.patch(w, length, color(1)), m.patch(w, length, color(.5))
        # lay the ring flat, so that turning it about the middle of the stick puts it in place
        up, out = (y - 8) * math.cos(a) + r * math.sin(a), r * math.cos(a) - (y - 8) * math.sin(a)
        for k in range(8):
            u, d = over(), under()
            m.box([8 - w / 2, 8 + up, 8 + out], [8 + w / 2, 8 + up + .02, 8 + out + length], {"up": u, "down": [d[0], d[3], d[2], d[1]]}, (8, turn, k * 45))
        # the seams reach further out than the middles of the gores, so their ribs lean a little less
        r1, r2 = r / math.cos(math.radians(22.5)), far / math.cos(math.radians(22.5)); b = math.atan2(y - drop, r2 - r1); size = math.hypot(y - drop, r2 - r1)
        up, out = (y - 8) * math.cos(b) + r1 * math.sin(b), r1 * math.cos(b) - (y - 8) * math.sin(b)
        for k in range(8):
            m.box([7.65, 7.7 + up, 8 + out], [8.35, 8.25 + up, 8 + out + size + .3 * n], {s: rib(0 if s in ("up", "west") else 1, 0, 1 if s in ("up", "west") else 2, 9) for s in ("north", "south", "east", "west", "up", "down")}, (8, math.degrees(b), k * 45 + 22.5))
        r, y = far, drop
    m.block(8, 20.6, 8, 3, 1.6, 3, ring); m.block(8, 12, 8, 2.8, 1.4, 2.8, ring)


def build(alloy, lean=None):
    cloth, (hem, tie, brim), metal, wood = LOOK[alloy]; m = Model()
    grain = lambda x, y: .45 + (.3, .12, -.05, -.2)[x % 4] + (.12 if (x * 7 + y // 3 * 5) % 6 == 0 else 0) - (.12 if (x * 5 + y // 4 * 3) % 7 == 0 else 0)
    shaft = m.patch(4, 20, lambda x, y: ramp(wood, grain(x, y)))
    ring = m.patch(4, 3, lambda x, y: ramp(metal, (.85, .7, .5)[y] - .09 * x))
    cap = m.patch(3, 3, lambda x, y: ramp(metal, .95 - .12 * (x + y)))
    band = m.patch(4, 2, lambda x, y: ramp(tie, (.8, .55)[y] - .06 * x))
    dark = m.patch(4, 4, lambda x, y: ramp(cloth, .12))
    # cane hook
    m.block(8, -14, 8, 2, 37, 2, shaft); wrench = alloy == "wrenchbrella"
    bar = m.patch(4, 9, lambda x, y: ramp(metal, .72 - .1 * x + (.12 if y % 3 == 0 else 0))) if wrench else shaft
    m.box([7, -16, 7], [13, -14, 9], {k: bar(0, 0, 2, 6) for k in ("north", "south", "east", "west", "up", "down")})
    m.block(12, -14, 8, 2, 2.6, 2, lambda: bar(0, 6, 2, 9)); m.block(12, -11.4, 8, 2.3, 1.5, 2.3, cap)
    if wrench:                                                                                                     # the hook is the wrench: a brass jaw with a second lip
        m.block(8, -13.98, 8, 2.5, 5, 2.5, lambda: bar(0, 0, 2, 5)); m.block(9.7, -11.6, 8, 1.4, 2.2, 1.9, cap); m.block(10.4, -16, 8, 3.4, 1.99, 3, lambda: bar(0, 0, 3, 2))
    for y in (-10.4, -4.2): m.block(8, y, 8, 3.1, 1.6, 3.1, ring)
    if lean is None: rolled(m, cloth, hem, tie, brim, ring, cap, band, dark)
    else: canopy(m, cloth, hem, metal, ring, lean)
    # stepped spearhead with a ridge
    def blade(w, h, t):
        return m.patch(w, h, lambda x, y: ramp(metal, t + (.22 if x == w // 2 else .06 if x < w // 2 else -.2)))
    for y, h, w, d, t in ((22.8, 1, 3, 2.2, .45), (23.8, 1.5, 5.6, 1.8, .58), (25.3, 1.6, 4.4, 1.7, .62), (26.9, 1.6, 3.2, 1.5, .67), (28.5, 1.6, 2, 1.3, .73), (30.1, 1.9, .9, .9, .85)):
        f = blade(max(1, round(w)), max(1, round(h)), t)
        m.box([8 - w / 2, y, 8 - d / 2], [8 + w / 2, y + h, 8 + d / 2], {k: f() for k in ("north", "south", "east", "west", "up", "down")})
        if w > 2.5: m.box([8 - d / 2 + .05, y + .1, 8 - w * .36], [8 + d / 2 - .05, y + h - .1, 8 + w * .36], {k: f() for k in ("north", "south", "east", "west", "up", "down")})
    return m


ICON = """
..............Hh
............HHHh
...........HHHh.
..........MHHh..
.......BCCMWh...
......BCCCcM....
......CCcCCc....
......BCCcCB....
....BTTTCcB.....
...LCCcTT.......
...CCcCcL.......
..LCcCcL........
...WMcL.........
..WMw...........
.Xx..M..........
.xXXx...........""".strip().split("\n")


def icon(alloy):
    cloth, (hem, tie, brim), metal, wood = LOOK[alloy]
    key = {"X": (metal if alloy == "wrenchbrella" else wood, .7), "x": (metal if alloy == "wrenchbrella" else wood, .3), "H": (metal, .82), "h": (metal, .35), "M": (metal, .6), "C": (cloth, .62), "c": (cloth, .3), "B": (brim, .7), "T": (tie, .75), "L": (hem, .65), "W": (wood, .7), "w": (wood, .3)}
    out = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ICON):
        for x, c in enumerate(row):
            if c in "Cc": c = "Cc"[(x + y) in (13, 15, 17)]          # folds run along the shaft
            if c != ".": out.putpixel((x, y), ramp(*key[c]))
    return out


for alloy in LOOK:
    m = build(alloy); m.img.save(OUT / f"{alloy}.png"); icon(alloy).save(OUT / f"{alloy}_icon.png")
    assert all(-16 <= v <= 32 for p in m.parts for v in p["from"] + p["to"])
    (OUT / f"{alloy}.json").write_text(json.dumps({"texture_size": [64, 64], "elements": m.parts}))
    for state, lean in (("half", (48, 72)), ("open", (14, 38))):
        m = build(alloy, lean); m.img.save(OUT / f"{alloy}_{state}.png")
        (OUT / f"{alloy}_{state}.json").write_text(json.dumps({"texture_size": [64, 64], "elements": m.parts}))
print(len(m.parts), "parts")
