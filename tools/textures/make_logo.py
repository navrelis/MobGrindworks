"""
make_logo.py - the mod icon and the logo: the Mob Grindwheel on the ringglow backdrop.

    py tools/textures/make_logo.py

Writes assets/obscuras_mob_grinder/icon.png (128 px) and tools/textures/logo_400.png. The machine is ray cast from
the elements of mob_grindwheel.json and the boxes of GrindwheelRenderer.createLayer(), with the mod's own textures.
Needs Pillow and the ringglow skill's scripts in the folder RINGGLOW (not part of this repository).
"""
import json, math, os, sys
from collections import Counter

RINGGLOW = os.path.expanduser('~/.claude/skills/ringglow/scripts')
sys.path.insert(0, RINGGLOW)
sys.dont_write_bytecode = True
import textured as tx, frame
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, '../../src/main/resources/assets/obscuras_mob_grinder')
HUE = '#ff6a3d'
EDGE = (30, 22, 30, 255)
SPIN = 22.5     # how far the wheels are turned

png = lambda p: Image.open(p).convert('RGBA')
BASE = png(A + '/textures/block/mob_grindwheel_base.png')
WHEELS = png(A + '/textures/tiles/mob_grindwheel_wheels.png')

# the family's isometric view: screen x = R.p, screen y = D.p, VIEW points at the viewer. Written as the 45 degree
# rotation: its rounding decides ties between texels, so plain 1 and .5 would change single pixels.
_s, _c = math.sin(math.radians(45)) * math.sqrt(2), math.cos(math.radians(45)) * math.sqrt(2)
R, D = (_c, -_s, 0), (_s / 2, _c / 2, -1.25)
VIEW = (R[1] * D[2] - R[2] * D[1], R[2] * D[0] - R[0] * D[2], R[0] * D[1] - R[1] * D[0])
if VIEW[2] < 0:
    VIEW = tuple(-x for x in VIEW)

class Part:
    """A box in block units (x, y = model z, z = up), optionally turned about the x axis around the shaft.
    faces: {'up','south','east','north','west','down': image seen upright from outside}."""
    def __init__(self, group, lo, hi, faces, angle=0.0, gain=1.0):
        self.group, self.lo, self.hi, self.faces, self.angle, self.gain = group, lo, hi, faces, angle, gain


def turn(v, a):
    c, s = math.cos(a), math.sin(a)
    return [v[0], c * v[1] - s * v[2], s * v[1] + c * v[2]]


def block_model():
    """The elements of mob_grindwheel.json with their own UVs."""
    out = []
    for e in json.load(open(A + '/models/block/mob_grindwheel.json'))['elements']:
        (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
        faces = {}
        for name, f in e['faces'].items():
            im = BASE.crop(tuple(v * 2 for v in f['uv']))
            faces[name] = im.rotate(f.get('rotation', 0), expand=True)
        out.append(Part(1, (x0, z0, y0), (x1, z1, y1), faces))
    return out


def cube_faces(u, v, w, h, d):
    """Vanilla ModelPart box UVs on the 64x32 layer (the sheet has 2 texels per unit)."""
    c = lambda x, y, a, b: WHEELS.crop((round(2 * x), round(2 * y), round(2 * (x + a)), round(2 * (y + b))))
    return {'down': c(u + d, v, w, d), 'up': c(u + d + w, v, w, d), 'west': c(u, v + d, d, h),
            'north': c(u + d, v + d, w, h), 'east': c(u + d + w, v + d, d, h), 'south': c(u + 2 * d + w, v + d, w, h)}


def wheels():
    """createLayer(): (outline group, texOffs, x0, y0, z0, w, h, d, cross) around the pivot (8, 8, 8)."""
    rows = [(2, 0, 16, -6, -1, -1, 12, 2, 2, 0), (3, 0, 0, -5, -3.5, -3.5, 3.5, 7, 7, 0),
            (4, 0, 0, 1.5, -3.5, -3.5, 3.5, 7, 7, 0), (2, 44, 10, -6, -1.5, -1.5, 1, 3, 3, 0),
            (2, 44, 10, 5, -1.5, -1.5, 1, 3, 3, 0), (2, 44, 0, -1, -2, -2, 2, 4, 4, 0),
            (3, 22, 0, -4.75, -3.5, -3.5, 3, 7, 7, 45), (4, 22, 0, 1.75, -3.5, -3.5, 3, 7, 7, 45)]
    return [Part(g, (8 + x, 8 + z, 8 + y), (8 + x + w, 8 + z + d, 8 + y + h), cube_faces(u, v, w, h, d),
                 math.radians(SPIN + cross), 1.12) for g, u, v, x, y, z, w, h, d, cross in rows]


FACE = {(0, 1): 'east', (0, -1): 'west', (1, 1): 'south', (1, -1): 'north', (2, 1): 'up', (2, -1): 'down'}
PIVOT = (8, 8, 8)


def cast(parts, o):
    """Nearest hit towards the viewer: (t, part, colour) or None."""
    best = None
    for p in parts:
        oo, dd = o, VIEW
        if p.angle:
            oo = [q + c for q, c in zip(turn([o[i] - PIVOT[i] for i in range(3)], -p.angle), PIVOT)]
            dd = turn(VIEW, -p.angle)
        t0, t1, n = -1e9, 1e9, None
        for i in range(3):
            if abs(dd[i]) < 1e-9:
                if not p.lo[i] <= oo[i] < p.hi[i]:
                    t0 = 1e9
                continue
            a, b = sorted(((p.lo[i] - oo[i]) / dd[i], (p.hi[i] - oo[i]) / dd[i]))
            t0 = max(t0, a)
            if b < t1:
                t1, n = b, (i, 1 if dd[i] > 0 else -1)
        if t0 >= t1 or (best and t1 <= best[0]):
            continue
        im = p.faces.get(FACE[n])
        if im is None:
            continue
        h = [oo[i] + dd[i] * t1 for i in range(3)]
        r = [min(.999, max(0, (h[i] - p.lo[i]) / (p.hi[i] - p.lo[i]))) for i in range(3)]
        a, b = {'up': (r[0], r[1]), 'down': (r[0], 1 - r[1]), 'south': (r[0], 1 - r[2]),
                'north': (1 - r[0], 1 - r[2]), 'east': (1 - r[1], 1 - r[2]), 'west': (r[1], 1 - r[2])}[FACE[n]]
        c = im.getpixel((min(im.width - 1, int(a * im.width)), min(im.height - 1, int(b * im.height))))
        if c[3] < 128:
            continue
        nv = [0, 0, 0]
        nv[n[0]] = n[1]
        nv = turn(nv, p.angle)
        drop = 2.3 * nv[0] ** 2 + .3 * nv[1] ** 2 + (-1.2 if nv[2] > 0 else 2.0) * nv[2] ** 2
        best = (t1, p, tx.lit([min(255, v * p.gain) for v in c[:3]], drop))
    return best


def render(parts, k):
    """The machine at k screen px per block unit. Small k is supersampled and voted, so no texel noise."""
    rr, dd, rd = sum(x * x for x in R), sum(x * x for x in D), sum(a * b for a, b in zip(R, D))
    det = rr * dd - rd * rd
    n = int(48 * k) + 8
    ss = 1 if k >= 4 else 4
    px = {}
    for sy in range(n):
        for sx in range(n):
            hits = []
            for i in range(ss):
                for j in range(ss):
                    X, Y = (sx - n / 2 + (i + .5) / ss) / k, (sy - n / 2 + (j + .5) / ss) / k
                    # R.o = X + R.centre, D.o = Y + D.centre
                    X += sum(a * 8 for a in R)
                    Y += sum(a * 8 for a in D)
                    al, be = (X * dd - Y * rd) / det, (Y * rr - X * rd) / det
                    h = cast(parts, [al * R[m] + be * D[m] for m in range(3)])
                    if h:
                        hits.append(h)
            if len(hits) * 2 >= ss * ss:
                g = Counter(h[1].group for h in hits).most_common(1)[0][0]
                mine = [h for h in hits if h[1].group == g]
                col = Counter(h[2] for h in mine).most_common(1)[0][0]
                px[sx, sy] = (col, g, sum(h[0] for h in mine) / len(mine))
    line = max(1, int(k / 4))
    im = Image.new('RGBA', (n, n))
    near = [(a, b) for a in range(-line, line + 1) for b in range(-line, line + 1) if 0 < abs(a) + abs(b) <= line]
    for (x, y), (col, g, t) in px.items():
        for a, b in near:
            q = px.get((x + a, y + b))
            if q and q[1] != g and q[2] > t + (.02 if k >= 4 else .3):
                col = EDGE
        im.putpixel((x, y), col)
    for (x, y) in {(x + a, y + b) for x, y in px for a, b in near} - set(px):
        im.putpixel((x, y), EDGE)
    return im.crop(im.getbbox())


def art(room):
    """The machine at the largest scale that fits into room px."""
    parts = block_model() + wheels()
    k = 4 * (room - 2) / max(render(parts, 4).size)
    k = math.floor(k) if k >= 4 else k
    im = render(parts, k)
    while max(im.size) > room:
        k -= 1 if k > 4 else .05
        im = render(parts, k)
    return im


if __name__ == '__main__':
    out = {'logo_400.png': os.path.join(HERE, 'logo_400.png'), 'icon_128.png': os.path.join(A, 'icon.png')}
    for name, size, grid, _ in frame.SIZES:
        if name in out:
            frame.framed(art, HUE, size, grid, 0, pixel=True).save(out[name])
