"""The five alloy spears, all our own drawing. Writes <alloy>.json (a model standing point up), .png and _icon.png here, and a preview into build/.
Run this, then tools/gen_gear.py."""
import json, math, pathlib
import numpy as np
from PIL import Image
HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE
R = {k: [tuple(int(c[i:i+2], 16) for i in (0, 2, 4)) for c in v.split()] for k, v in dict(
 BLOOD="1c0508 3f0a12 6d101b a31a26 d83a3c ff8a74", STEEL="1b2028 363f4b 56636f 80909b b4c2ca eef5f6",
 VIOLET="1e1636 382a63 55428f 7a65b8 a995dc e2d8fb", ROSE="260b22 551640 8c2560 c24480 ec83ac ffd6e2",
 GOLD="4a2a0c 8a5516 c68a27 edbd45 ffe382 fffbd6", VOID="07040d 130b22 22133b 36205a 55378a 8a66c8",
 FROST="0d2c35 1c5a64 38949a 6fcac9 b0f0ea f2ffff", EDGE="0d2c35 1a3f55 2a5f78 3f8f9c 67bfc0 a8ebe4",
 DUSK="120b12 2a1c28 43303d 5c4350 7a5c68 a08490", WOOD="1f1408 33230c 4a3512 65491a 7d5c22 94712f").items()}
ALLOYS = ["blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged", "primordial"]

# which ramp each part uses, by height y (only primordial and the thaumiums change along the length)
def light_run(y):
    return "ROSE" if y < 20 else "GOLD" if y < 25.5 else "FROST"
STYLE = {
 "blood_steel": dict(edge=lambda y: "STEEL", core=lambda y: "STEEL", ridge=lambda y: "BLOOD", seam="BLOOD", fit="BLOOD", trim="STEEL", wrap="BLOOD", shaft="WOOD"),
 "sanguine_thaumium": dict(edge=lambda y: "VIOLET", core=lambda y: "ROSE" if y < 20.5 else "VIOLET", ridge=lambda y: "ROSE", seam="ROSE", fit="ROSE", trim="VIOLET", wrap="VIOLET", shaft="WOOD"),
 "auric_thaumium": dict(edge=lambda y: "GOLD", core=lambda y: "VIOLET" if y < 21 else "GOLD", ridge=lambda y: "GOLD", seam="VIOLET", fit="GOLD", trim="VIOLET", wrap="VIOLET", shaft="WOOD"),
 "voidforged": dict(edge=lambda y: "EDGE", core=lambda y: "VOID", ridge=lambda y: "VOID", seam="EDGE", fit="VOID", trim="EDGE", wrap="VOID", shaft="VOID"),
 "primordial": dict(tine=lambda y: "ROSE" if y < 16.8 else "GOLD" if y < 22.5 else "FROST", edge=lambda y: "DUSK", core=lambda y: "DUSK", ridge=light_run, seam="GOLD", fit="DUSK", trim="GOLD", wrap="DUSK", shaft="DUSK"),
}
# base level on the lit side, on the shaded side, on faces seen edge-on
LEVEL = {"edge": (5, 3, 3), "core": (3, 2, 1), "ridge": (5, 3, 3), "fit": (3, 2, 2), "trim": (4, 3, 3), "shaft": (3, 2, 2), "dark": (1, 0, 0), "seam": (4, 3, 3), "tine": (4, 3, 2)}
TUNE = {("blood_steel", "core"): (2, 1, 1), ("blood_steel", "ridge"): (4, 3, 3), ("voidforged", "core"): (3, 2, 1), ("voidforged", "ridge"): (5, 4, 4), ("voidforged", "edge"): (5, 4, 3), ("primordial", "edge"): (5, 3, 2), ("primordial", "core"): (2, 1, 1),
        ("primordial", "ridge"): (4, 3, 3), ("voidforged", "fit"): (4, 3, 2), ("primordial", "fit"): (3, 2, 2), ("auric_thaumium", "edge"): (4, 3, 2), ("blood_steel", "edge"): (5, 4, 3), ("sanguine_thaumium", "edge"): (5, 4, 3)}

NORMAL = dict(north=(0, 0, -1), south=(0, 0, 1), east=(1, 0, 0), west=(-1, 0, 0), up=(0, 1, 0), down=(0, -1, 0))

def corners(f, a, b):
    """top-left, top-right, bottom-left of a face as seen from outside: the way the game lays uv on it"""
    (x, y, z), (X, Y, Z) = a, b
    return {"north": ((X, Y, z), (x, Y, z), (X, y, z)), "south": ((x, Y, Z), (X, Y, Z), (x, y, Z)),
            "east": ((X, Y, Z), (X, Y, z), (X, y, Z)), "west": ((x, Y, z), (x, Y, Z), (x, y, z)),
            "up": ((x, Y, z), (X, Y, z), (x, Y, Z)), "down": ((x, y, Z), (X, y, Z), (x, y, z))}[f]

def rot(p, r):
    if not r: return np.array(p, float)
    a = math.radians(r["angle"]); c, s = math.cos(a), math.sin(a); o = np.array(r["origin"], float); x, y, z = np.array(p, float) - o
    return o + {"x": (x, y*c - z*s, y*s + z*c), "y": (x*c + z*s, y, -x*s + z*c), "z": (x*c - y*s, x*s + y*c, z)}[r["axis"]]

class Spear:
    def __init__(s, name): s.name, s.el, s.st = name, [], STYLE[name]
    def box(s, a, b, part, axis=None, angle=0, origin=None, **k):
        a, b = [round(v, 4) for v in a], [round(v, 4) for v in b]
        r = None
        if axis: r = dict(angle=round(angle, 3), axis=axis, origin=[round(v, 4) for v in (origin or [(p+q)/2 for p, q in zip(a, b)])])
        s.el.append((a, b, r, part, k))
    def post(s, y0, y1, w, part, turned=False, **k):
        s.box((8-w/2, y0, 8-w/2), (8+w/2, y1, 8+w/2), part, "y" if turned else None, 45, **k)
    def bar(s, p, q, w, t, part, side=0, z=8, plane="x", **k):
        """solid bar from p to q (offsets from the axis, height); side: which side of the line its width lies on.
        plane z turns the whole thing a quarter, for the wings that point front and back"""
        dx, dy = q[0]-p[0], q[1]-p[1]; L = math.hypot(dx, dy)
        n = (-dy/L, dx/L); c = ((p[0]+q[0])/2 + n[0]*side*w/2, (p[1]+q[1])/2 + n[1]*side*w/2)
        if abs(dy) >= abs(dx): ang, hx, hy = math.degrees(math.atan2(-dx, dy)), w/2, L/2
        else: ang, hx, hy = math.degrees(math.atan2(dy, dx)), L/2, w/2
        while ang > 45.001: ang -= 180
        while ang < -45.001: ang += 180
        if plane == "x": s.box((8+c[0]-hx, c[1]-hy, z-t/2), (8+c[0]+hx, c[1]+hy, z+t/2), part, "z", ang, **k)
        else: s.box((z-t/2, c[1]-hy, 8+c[0]-hx), (z+t/2, c[1]+hy, 8+c[0]+hx), part, "x", -ang, **k)

    def leaf(s, y0, y1, y2, base, wide):
        """main blade: thin cutting edge, thicker body, and a square ridge set on its corner"""
        for m in (-1, 1):
            e = 0 if m < 0 else .06
            S, T, B = (m*wide, y1), (0, y2), (m*base, y0)
            a = math.atan2(wide, y2-y1); ew = 1.0
            # upper edge, cut off where its inner corner reaches the middle
            d = (-m*math.sin(a), math.cos(a)); L = math.hypot(wide, y2-y1) - ew/math.tan(a)*.62
            top = (S[0]+d[0]*L, S[1]+d[1]*L)
            s.bar((S[0]-d[0]*.15, S[1]-d[1]*.15), top, ew, .9-e, "edge", side=m)
            s.bar(B, S, ew, .8-e, "edge", side=m, dim=1)
            # body, set in from the edge
            i = .75; cw = max(wide-1.35, .9)
            S2 = (S[0]-m*i, S[1])
            for j, (o, ww) in enumerate(((0, cw*.55), (cw*.5, cw*.5))):
                P = (S2[0]-m*o*math.cos(a), S2[1]-o*math.sin(a)); L2 = L*1.02 - (ww+i+o)/math.tan(a)*.7
                s.bar((P[0]-d[0]*(.3+j), P[1]-d[1]*(.3+j)), (P[0]+d[0]*L2, P[1]+d[1]*L2), ww, 1.55+.2*j-e, "core", side=m)
            s.bar((B[0]-m*i*.8, B[1]), S2, cw, 1.84-e, "core", side=m, dim=1)
        s.post(y0-.5, y2-5, 1.6, "ridge", True)
        s.post(y2-5, y2-2.6, 1.2, "ridge", True)
        s.post(y2-2.6, y2-1.1, .8, "ridge", True)
        s.post(y2-1.1, y2, .4, "ridge", True)

    def wing(s, pts, ws, t=1.1, plane="x", part="core", edge=True):
        """side blade along pts, narrowing; the outer side carries the cutting edge"""
        for m in (-1, 1):
            for i in range(len(pts)-1):
                p, q = [(m*a, b) for a, b in pts[i:i+2]]; w = ws[i]; tt = t - .12*i - (.05 if m > 0 else 0)
                if i < len(pts)-2:  # run on a little so the joint is closed
                    L = math.hypot(q[0]-p[0], q[1]-p[1]); q = (q[0]+(q[0]-p[0])*.3/L, q[1]+(q[1]-p[1])*.3/L)
                if not edge: s.bar(p, q, w, tt, part, side=m, plane=plane); continue
                if i == len(pts)-2:
                    p, q = np.array(p), np.array(q)
                    u = (q-p)/np.hypot(*(q-p)); n = np.array([-u[1], u[0]])*m; c = min(.55, w*.3)
                    s.bar(tuple(p), tuple(q), c, tt*.62, "tine", side=m, plane=plane)                      # outer edge
                    s.bar(tuple(p+n*w), tuple(q+n*c*.9), c, tt*.62-.07, "tine", side=-m, plane=plane)      # inner edge, closing on it
                    s.bar(tuple(p+n*c*.8), tuple(p+n*c*.8+(q-p)*.5), (w-c)*.52, tt*.62-.14, "tine", side=m, plane=plane)  # between them
                    s.bar(tuple(p+n*c*.88), tuple(p+n*c*.88+(q-p)*.2), (w-c)*.8, tt*.62-.21, "tine", side=m, plane=plane)
                    continue
                n = np.array([-(q[1]-p[1]), q[0]-p[0]])/math.hypot(q[0]-p[0], q[1]-p[1])*m*w*.33
                s.bar(p, q, w*.4, tt*.62, "tine", side=m, plane=plane)
                g = (np.array(q)-p)*.012; s.bar(tuple(p+n+g), tuple(q+n-g), w*.67, tt, part, side=m, plane=plane)

    # ---- painting
    def colour(s, part, k, f, u, v, nu, nv, pos, nrm, turned):
        st, up = s.st, pos[1]
        if part == "wrap":   # leather strap winding round the grip
            i = {"south": 0, "east": 1, "north": 2, "west": 3}.get(f, 0)
            x = (int(v) + int(u) + i*nu) % 4
            return R[st["wrap"]][[3, 3, 2, 1][x]] if s.name != "primordial" else R["DUSK"][[4, 3, 2, 1][x]]
        lit, dark, side = TUNE.get((s.name, "edge" if part == "tine" and s.name != "primordial" else part), LEVEL[part])
        # "left" as the viewer sees it, for whichever broad side the face looks to
        view = 1 if nrm[2] >= 0 else -1
        if f in ("north", "south") and not turned: left = (pos[0]-8)*view < 0; l = lit if left else dark
        elif turned and f not in ("up", "down"): l = lit if nrm[0]*view < 0 else dark
        else: l = lit if f == "up" else 0 if f == "down" else side
        l = max(0, l - k.get("dim", 0))
        ramp = st["edge"] if part == "tine" and part not in st else st.get(part, "WOOD"); ramp = ramp(up) if callable(ramp) else ramp
        if part == "dark": ramp = st["fit"]
        if part == "shaft" and f not in ("up", "down"):
            l = lit if u < 1 else dark
            if int(up) % 7 == 3 and u < 1: l += 1
            if s.name == "primordial" and u >= 1 and int(up+16) % 6: return R["ROSE" if up < -1 else "GOLD"][3]
            if s.name == "voidforged" and u >= 1 and int(up+16) % 6 == 2: return R["EDGE"][3]
        
        if s.name == "primordial" and part == "edge" and up > 26: ramp, l = "FROST", max(l-1, 2)
        return R[ramp][max(0, min(5, l))]

    def finish(s):
        tex = np.zeros((64, 64, 4), np.uint8); used = np.zeros((64, 64), bool); seen = {}; out = []; pics = []
        for a, b, r, part, k in s.el:
            fs = {}
            for f in NORMAL:
                tl, tr, bl = [np.array(c, float) for c in corners(f, a, b)]
                nu, nv = [max(1, round(np.linalg.norm(e-tl))) for e in (tr, bl)]
                n = rot(NORMAL[f], dict(r, origin=[0, 0, 0]) if r else None); im = np.zeros((nv, nu, 4), np.uint8)
                for v in range(nv):
                    for u in range(nu):
                        pos = rot(tl + (tr-tl)*(u+.5)/nu + (bl-tl)*(v+.5)/nv, r)
                        im[v, u] = (*s.colour(part, k, f, u, v, nu, nv, pos, n, bool(r and r["axis"] == "y")), 255)
                fs[f] = im
            pics.append(fs)
        todo = sorted({(im.shape[0], im.shape[1], im.tobytes()) for fs in pics for im in fs.values()}, reverse=True)
        for h, w, raw in todo:
            x, y = next((x, y) for y in range(65-h) for x in range(65-w) if not used[y:y+h, x:x+w].any())
            used[y:y+h, x:x+w] = True; tex[y:y+h, x:x+w] = np.frombuffer(raw, np.uint8).reshape(h, w, 4); seen[h, w, raw] = (x, y)
        for (a, b, r, *_), fs in zip(s.el, pics):
            e = {"from": a, "to": b}
            if r: e["rotation"] = r
            e["faces"] = {}
            for f, im in fs.items():
                h, w = im.shape[:2]; x, y = seen[h, w, im.tobytes()]
                e["faces"][f] = {"uv": [x/4, y/4, (x+w)/4, (y+h)/4], "texture": "#t"}
            out.append(e)
            assert all(-16 <= v <= 32 for v in a+b), (a, b)
            ys = [rot(c, r)[1] for f in ("up", "down") for c in corners(f, a, b)]; assert max(ys) <= 32.01 and min(ys) >= -16.01, (s.name, a, b, r)
        t = f"bloodforge:item/gear/{s.name}_spear_in_hand"
        s.model = {"texture_size": [64, 64], "textures": {"t": t, "particle": t}, "elements": out}; s.tex = tex
        (OUT/f"{s.name}.json").write_text(json.dumps(s.model, indent=1)); Image.fromarray(tex).save(OUT/f"{s.name}.png")
        s.fill = used.mean()
        return s

def build(i):
    s = Spear(ALLOYS[i])
    # butt spike
    s.post(-16, -14.2, .7, "ridge", True); s.post(-14.2, -12, 1.3, "ridge", True)
    s.post(-12, -10.2, 1.9, "fit", True)
    s.post(-10.2, -9, 2.6, "trim")
    # shaft and wrapped grip, held at y=8
    s.post(-9, 14, 1.7, "shaft")
    s.post(4, 12, 2.2, "wrap"); s.post(3.1, 4, 2.7, "fit"); s.post(12, 12.9, 2.7, "fit")
    # collar: two steps with an eight-sided ring
    c = 14
    s.post(c, c+1, 3.2, "trim"); s.post(c+1, c+3, 2.6, "fit"); s.post(c+1.2, c+2.6, 2.7, "seam", True)
    s.post(c+3, c+3.9, 3.4, "trim")
    y = c+3.9
    if i == 0:
        s.leaf(y, 21.5, 32, 1.4, 2.6)
        s.wing([(1.2, 15.4), (3.2, 16.6)], [1.3], 1.4, edge=False, part="fit")
    if i == 1:
        s.leaf(y, 21.5, 32, 1.5, 2.8)
        s.wing([(1, 14.9), (3.8, 16.2), (5, 20.4)], [2.2, 1.7], 1.5)
    if i == 2:
        s.leaf(y, 21.5, 32, 1.5, 3.0)
        s.wing([(1, 14.8), (4.6, 16), (6.3, 19), (6.1, 23.4)], [2.4, 2.1, 1.6], 1.6)
        s.wing([(1.2, 16.2), (3.6, 13)], [1.2], 1.1, edge=False, part="fit")
    if i == 3:
        s.leaf(y, 21.3, 32, 1.5, 3.1)
        s.wing([(1, 14.6), (5, 15.8), (7.4, 19.4), (7.4, 22.6), (6, 27)], [2.6, 2.5, 2.1, 1.6], 1.7)
        s.wing([(3, 15.4), (5.6, 13.8), (7, 10)], [1.5, 1.4], 1.2)
    if i == 4:
        s.leaf(y, 22, 32, 1.6, 3.3)
        s.wing([(1, 14.6), (5, 15.4), (7.9, 18.8), (8, 23), (6.4, 28.6)], [2.8, 2.7, 2.3, 1.8], 1.8)
        s.wing([(3, 15.2), (6, 13.4), (7.6, 9)], [1.7, 1.6], 1.3)
        s.wing([(1, 14.8), (3.6, 16.2), (4.6, 20.6)], [2.2, 1.7], 1.5, plane="z")
    if i >= 3: s.wing([(.9, -10.6), (2.6, -12.8)], [.9], .9, edge=False, part="edge")
    if i == 4: s.wing([(.9, -10.6), (2.6, -12.8)], [.9], .9, edge=False, part="edge", plane="z")
    return s.finish()

def render(s, yaw, pitch=0, px=10, ylim=(-16.5, 32.5), half=9.5):
    W, H = int(half*2*px), int((ylim[1]-ylim[0])*px); img = np.full((H, W, 3), 128, np.uint8); zb = np.full((H, W), -1e9)
    cy, sy, cp, sp = [f(math.radians(v)) for v in (yaw, pitch) for f in (math.cos, math.sin)]
    def cam(p):
        x, y, z = p[0]-8, p[1]-8, p[2]-8; x, z = x*cy+z*sy, -x*sy+z*cy; y, z = y*cp-z*sp, y*sp+z*cp
        return np.array([(x+half)*px, (ylim[1]-8-y)*px, z])
    for e in s.model["elements"]:
        for f, d in e["faces"].items():
            A, B, C = [cam(rot(c, e.get("rotation"))) for c in corners(f, e["from"], e["to"])]
            U, V = B-A, C-A; det = U[0]*V[1]-U[1]*V[0]
            if det <= 1e-6: continue
            n = np.cross(U, V); n = n/np.linalg.norm(n); sh = .82 + .18*max(0, float(n @ np.array([-.45, -.6, .66])))
            pts = np.array([A, B, C, B+C-A]); x0, y0 = np.floor(pts[:, :2].min(0)).astype(int).clip(0); x1, y1 = np.ceil(pts[:, :2].max(0)).astype(int)+1
            X, Y = np.meshgrid(np.arange(x0, min(x1, W))+.5, np.arange(y0, min(y1, H))+.5)
            if not X.size: continue
            a = ((X-A[0])*V[1]-(Y-A[1])*V[0])/det; b = (U[0]*(Y-A[1])-U[1]*(X-A[0]))/det; z = A[2]+a*U[2]+b*V[2]
            yi, xi = Y.astype(int), X.astype(int); ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z > zb[yi, xi])
            u0, v0, u1, v1 = [t*4 for t in d["uv"]]
            c = s.tex[(v0+b[ok]*(v1-v0)).astype(int), (u0+a[ok]*(u1-u0)).astype(int), :3]
            img[yi[ok], xi[ok]] = (c*sh).astype(np.uint8); zb[yi[ok], xi[ok]] = z[ok]
    return Image.fromarray(img)

# ---- 16x16 icons. cell (a, b): a pixels left of the point's corner, b down; a == b is the shaft line.
WINGS = [[(7, 5)], [(7, 5), (7, 4), (6, 3)], [(7, 5), (8, 4), (8, 3), (7, 2), (8, 5)], [(7, 5), (8, 4), (8, 3), (7, 2), (7, 1), (9, 5), (10, 5)], [(7, 5), (8, 4), (9, 3), (8, 3), (8, 2), (7, 1), (6, 0), (9, 5), (10, 5), (11, 6)]]
def icon(i):
    n = ALLOYS[i]; st = STYLE[n]; g = {}
    wood = st["shaft"]
    for k in range(6, 15): g[k, k] = R[wood][4 if wood == "WOOD" else 3]; g[k+1, k] = R[wood][2 if wood == "WOOD" else 1]
    for k in (9, 10): g[k, k] = R[st["wrap"]][3]; g[k+1, k] = R[st["wrap"]][1]
    for c, l in (((15, 15), 3), ((14, 14), 4), ((15, 14), 2), ((14, 15), 1)): g[c] = R[st["fit"]][l]
    for a in range(7):
        for b in range(7):
            d, t = a-b, a+b
            if abs(d) > (min(1+t//3, 2) if t < 9 else 1) or t > 10 or t == 0 and d: continue
            h = 31-t*1.4
            if d == 0: r, l = st["ridge"](h), 4 if n != "voidforged" else 5
            elif abs(d) == 1: r, l = st["core"](h), 3 if d > 0 else 1
            else: r, l = st["edge"](h), 4 if d > 0 else 2
            if t < 3 and d: r, l = st["edge"](h), 4 if d > 0 else 2
            g[a, b] = R[r][l]
    for a, b in WINGS[i]:
        w = ("FROST" if a+b < 10 else "GOLD") if i == 4 else st["edge"](18); far = a+b < 13 or a-b > 5; g[a, b] = R[w][4 if far else 3]; g[b, a] = R[w][2 if far else 1]
    g[6, 6] = R[st["trim"]][4]; g[7, 6] = R[st["trim"]][2]; g[6, 7] = R[st["trim"]][1]
    im = Image.new("RGBA", (16, 16))
    for (a, b), c in g.items():
        if 0 <= a < 16 and 0 <= b < 16: im.putpixel((15-a, b), (*c, 255))
    im.save(OUT/f"{n}_icon.png"); return im

def main():
    sp = [build(i) for i in range(5)]; W = 380; sheet = Image.new("RGB", (W*5, 490+400+180), (128, 128, 128))
    for i, s in enumerate(sp):
        sheet.paste(render(s, 0), (i*W, 0)); sheet.paste(render(s, 40, 18), (i*W+190, 0))
        sheet.paste(render(s, -28, 12, 20, (12, 32.5), 9.5), (i*W, 490))
        ic = icon(i).resize((160, 160), 0); sheet.paste(ic, (i*W+30, 900), ic); im = icon(i).resize((32, 32), 0); sheet.paste(im, (i*W+240, 960), im)
        print(s.name, len(s.el), "elements, texture used", round(s.fill, 2))
    (HERE.parent.parent/"build").mkdir(exist_ok=True); sheet.save(HERE.parent.parent/"build/spears.png")
main()

def flicker(s):
    """pairs of faces lying in one plane, facing the same way, overlapping, with different colours there"""
    F = []; bad = []
    for n, e in enumerate(s.model["elements"]):
        for f, d in e["faces"].items():
            A, B, C = [rot(c, e.get("rotation")) for c in corners(f, e["from"], e["to"])]
            k = np.cross(C-A, B-A); F.append((n, f, A, B-A, C-A, k/np.linalg.norm(k), [t*4 for t in d["uv"]]))
    def tex(q, a, b): u0, v0, u1, v1 = q[6]; return tuple(s.tex[int(v0+b*(v1-v0)), int(u0+a*(u1-u0))])
    for i, p in enumerate(F):
        for q in F[i+1:]:
            if p[0] == q[0] or p[5] @ q[5] < .9999 or abs((q[2]-p[2]) @ p[5]) > .008: continue
            hit = 0
            for a in np.arange(.02, 1, .04):
                for b in np.arange(.02, 1, .04):
                    w = p[2]+a*p[3]+b*p[4]-q[2]; x, y = w @ q[3]/(q[3] @ q[3]), w @ q[4]/(q[4] @ q[4])
                    hit += 0 < x < 1 and 0 < y < 1 and tex(p, a, b) != tex(q, x, y)
            if hit > 3: bad.append((s.el[p[0]][3], p[0], s.el[q[0]][3], q[0], p[1], hit))
    return bad
if __name__ == "__main__":
    for i in range(5): print(ALLOYS[i], "flicker:", flicker(build(i)))
