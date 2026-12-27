"""Bake the two smith's hammers. Run with Python 3, NumPy and Pillow.

Local coordinates are 1/32 block, with +Y along the haft and -X toward the
striking face. The anvil renderer uses ItemDisplayContext.NONE, so the grip
and the contact point must be baked into the mesh, not the display transform.
"""
from pathlib import Path
import json
import math

import numpy as np
from PIL import Image

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/tnc"
ITEM = ASSETS / "models/item"
PALETTE = ASSETS / "textures/item/warrior_forge_hammer_palette.png"
GRIP = np.array([12.5, 8.5, 16.0])
HEAD = 17.781657
POLL = -6.515102

# Each row runs from the dark recess to the light-catching edge.
RAMPS = {
    "steel": "202534 353e50 515f72 708195 90a4b6 b6c9d6 d4e4ea f0f7f7",
    "bronze": "45282b 673829 95502d b96a37 d7874b e9a566 f8c883 ffe2aa",
    "gold": "563031 80422a a86128 cb842d e2a741 f7cb65 ffe198 fff3c7",
    "blue": "101828 17263f 223c57 295572 417b95 609eae 83c7cb c2e6eb",
    "oak": "2c1a21 49272a 653630 854631 a55d36 be7947 d99659 e9b475",
    "hide": "26171d 43252a 61332e 804439 a85c40 c37f58 e0a574 f6c790",
    "wrap": "101725 1c2736 2b3d4c 3a5361 516f79 729395 93bbba cce5dc",
    "gem": "062333 044559 006977 008f95 03c7b9 52ecd8 a6fff2 eaffff",
}


def palette():
    """Padded atlas cells keep the material colours separate through mip level 4."""
    rng = np.random.default_rng(824)
    y, x = np.mgrid[:16, :16]
    atlas = np.empty((128, 128, 3), dtype=np.uint8)
    for row, (metal, ramp) in enumerate(RAMPS.items()):
        for i, hex_color in enumerate(ramp.split()):
            rgb = np.array(list(bytes.fromhex(hex_color)))
            grain = rng.integers(-4, 5, (16, 16))
            if metal == "oak":
                tint = grain + 9 * np.sin(2.7*x + .5*np.sin(y*.56+x))
            elif metal in ("wrap", "hide"):
                tint = grain + (7-y)*1.4 + (x % 4 == 0)*3
            else:
                # Slightly stepped polish in the same scale as the block textures.
                k = x + y//3
                tint = grain + (7-y)*1.1 + ((k >= 4) & (k <= 6))*10 - (k >= 14)*7
                if metal == "gem":
                    tint = tint * .32
            tile = np.clip(rgb + tint[..., None], 0, 255)
            atlas[row*16:row*16+16, i*16:i*16+16] = tile
    Image.fromarray(atlas).save(PALETTE)


def rotate(axis, degrees):
    a = math.radians(degrees)
    j, k = (axis+1) % 3, (axis+2) % 3
    r = np.eye(3)
    r[j, j] = r[k, k] = math.cos(a)
    r[k, j], r[j, k] = math.sin(a), -math.sin(a)
    return r


def transform(angles):
    return rotate(0, angles[0]) @ rotate(1, angles[1]) @ rotate(2, angles[2])


def octagon(w, h, c):
    return np.array([(-w+c, -h), (w-c, -h), (w, -h+c), (w, h-c),
                     (w-c, h), (-w+c, h), (-w, h-c), (-w, -h+c)])


class Mesh:
    def __init__(self):
        self.faces = []

    def face(self, points, material, level, shade=True):
        p = np.array(points)
        n = np.cross(p[1]-p[0], p[2]-p[0])
        assert np.linalg.norm(n) > 1e-6
        n /= np.linalg.norm(n)
        assert max(abs((p-p[0]) @ n)) < 1e-5
        if shade:
            level += round(n[1]*1.32 - n[0]*.60)
        # Project each face into its own padded atlas cell.
        flat = np.delete(p, np.argmax(abs(n)), axis=1)
        uv = (flat-flat.min(axis=0)) / np.ptp(flat, axis=0)
        uv[:, 1] = 1-uv[:, 1]
        tile = np.array([min(7, max(0, level)), list(RAMPS).index(material)])
        self.faces.append((p, n, (tile*16 + 1.5 + uv*13)/128))

    def loft(self, axis, steps, center=(0, 0, 0), rake=0, caps=True):
        # Sections: position along axis, radii, corner cut, incoming surface.
        rings = []
        for pos, w, h, corner, mat, tone in steps:
            ring = []
            for u, v in octagon(w, h, corner):
                pt = [(pos, u, v), (u, pos+rake*u, -v), (u, v, pos)][axis]
                ring.append(np.array(pt) + center)
            if rings:
                prev = rings[-1]
                for i in range(8):
                    self.face([prev[i-1], prev[i], ring[i], ring[i-1]], mat, tone)
            rings.append(ring)
        if caps:
            for i in (0, -1):
                for q in ((0, 1, 4, 5), (1, 2, 3, 4), (5, 6, 7, 0)):
                    self.face([rings[i][j] for j in (q if i else q[::-1])], *steps[i][-2:])

    def band(self, y, h, w, material, level, chamfer=.11, rake=0):
        b = chamfer
        self.loft(1, [
            (y, w-b, w-b, w*.40, material, level-1),
            (y+b, w, w, w*.44, material, level-1),
            (y+h-b, w, w, w*.44, material, level),
            (y+h, w-b, w-b, w*.40, material, level+1)], rake=rake)

    def relief(self, points, depth, material, tone):
        # Mirror a raised inlay onto both cheeks. Wind each face outwards.
        q = np.array([(x, HEAD+y, depth) for x, y in points])
        if np.cross(q[1]-q[0], q[2]-q[0])[2] < 0:
            q = q[::-1]
        self.face(q, material, tone, False)
        self.face(q[::-1] * [1, 1, -1], material, tone, False)

    def write(self, name):
        r = rotate(2, -45)
        vertices, coords, normals = {}, {}, {}
        faces = []
        for p, normal, uv in self.faces:
            v = (p @ r.T + GRIP)/32
            n = normals.setdefault(tuple(r @ normal), len(normals)+1)
            indices = []
            for xyz, xy in zip(v, uv):
                j = vertices.setdefault(tuple(xyz), len(vertices)+1)
                k = coords.setdefault(tuple(xy), len(coords)+1)
                indices.append(f"{j}/{k}/{n}")
            faces.append("f " + " ".join(indices))
        lines = ["# tools/build_forge_hammers.py", "mtllib warrior_forge_hammer.mtl"]
        for tag, pool in (("v", vertices), ("vt", coords), ("vn", normals)):
            lines.extend(tag + " " + " ".join(f"{x:.7f}" for x in pt) for pt in pool)
        lines.extend(["o " + name, "usemtl forge_palette", *faces])
        (ITEM / (name+".obj")).write_text("\n".join(lines)+"\n", encoding="ascii", newline="\n")
        return np.array(list(vertices))


def haft(m, fine):
    trim, grip = ("gold", "wrap") if fine else ("bronze", "hide")
    m.loft(1, [(-6, 1.35, 1.22, .55, "oak", 1),
               (5, 1.24, 1.18, .53, "oak", 2),
               (9.9, 1.12, 1.04, .48, "oak", 4),
               (15.6, 1.42, 1.32, .56, "oak", 3)])
    # Slanted leather courses share a continuous dark seam, even under the hand.
    m.band(-5.3, 10.6, 1.395, grip, 0)
    for i in range(8):
        m.band(-4.83+1.21*i, 1.16, 1.48+.10*abs(i-3.5)/3.5, grip, 3+i%2, .14, -.20)
    for y in (-5.48, 4.96):
        m.band(y, .51, 1.62, trim, 4)
    m.band(-6.58, 1.05, 1.7, "blue" if fine else "steel", 2, .25)
    if fine:
        m.band(-6.71, .39, 1.48, trim, 5)
        m.band(5.49, .92, 1.51, "blue", 2)
        m.band(6.34, .31, 1.46, trim, 5, .08)
    m.band(10.62, .48, 1.56, trim, 4)
    m.loft(1, [(11.08, 1.46, 1.44, .56, "steel", 0),
               (13.74, 1.91, 1.76, .76, "blue" if fine else "steel", 2),
               (14.67, 2.22, 2.07, .88, "steel", 3)])
    m.band(13.11, .68, 2.03, trim, 4)
    m.band(14.02, .85, 2.33, "blue" if fine else "steel", 2)
    m.band(14.64, .57, 2.53, trim if fine else "steel", 4)


def head(m, fine):
    trim, body = ("gold", "blue") if fine else ("bronze", "steel")
    # Broad polished poll at -X, tall, narrow cross-peen at the other end.
    m.loft(0, [
        (POLL, 2.58, 2.42, .61, "steel", 4),
        (-6.16, 2.97, 2.81, .81, "steel", 6),
        (-5.35, 2.97, 2.81, .81, "steel", 4),
        (-5.08, 2.74, 2.58, .76, "steel", 1),
        (-4.78, 2.74, 2.58, .76, "steel", 0),
        (-4.42, 3.04, 2.88, .86, trim if fine else "steel", 4),
        (-2.39, 3.04, 2.88, .86, body, 2),
        (-2.05, 3.34, 3.18, .96, body, 4),
        (2.05, 3.34, 3.18, .96, body, 2),
        (2.43, 2.99, 2.83, .84, body, 1),
        (3.20, 2.99, 2.83, .84, body, 2),
        (6.82, 2.20, .98, .43, body, 3),
        (7.57, 2.03, .69, .31, "steel", 5),
        (7.74, 1.85, .56, .27, "steel", 6)], (0, HEAD, 0))
    for x in (-1.91, 1.91):
        m.loft(0, [(x-.33, 3.28, 3.12, .95, trim, 1),
                   (x-.20, 3.53, 3.37, 1.04, trim, 6),
                   (x+.20, 3.53, 3.37, 1.04, trim, 4),
                   (x+.33, 3.28, 3.12, .95, trim, 2)], (0, HEAD, 0))
    m.band(HEAD+3.28, .54, 1.40, trim if fine else "oak", 3)
    if fine:
        m.band(HEAD+3.74, .36, 1.19, "blue", 3)
        # Broad gold guard and chisel-cut ribs on the peen.
        m.loft(0, [(-4.59, 2.94, 2.78, .8, trim, 3),
                   (-4.34, 3.34, 3.18, .95, trim, 6),
                   (-3.86, 3.34, 3.18, .95, trim, 4),
                   (-3.70, 3.00, 2.84, .82, trim, 1)], (0, HEAD, 0))
        for x in (3.51, 4.42):
            y = 2.99 - (x-3.2)*.218
            z = 2.83 - (x-3.2)*.511
            m.loft(0, [(x-.20, y+.11, z+.17, .75, trim, 6),
                       (x+.20, y+.04, z-.03, .66, trim, 4)], (0, HEAD, 0))
        # A diamond in a gold bezel. Individual facets catch light on the return.
        corners = [(0, -2.22), (1.71, 0), (0, 2.22), (-1.71, 0)]
        for sign in (-1, 1):
            old = None
            for depth, size, mat, tone in [(3.13, 1, trim, 1), (3.51, 1, trim, 2),
                                            (3.68, .88, trim, 5), (3.68, .72, trim, 4),
                                            (3.55, .65, "blue", 0), (3.89, .29, "gem", 4)]:
                rim = [np.array([x*size, HEAD+y*size, depth*sign]) for x, y in corners]
                if old:
                    for j in range(4):
                        points = [old[j-1], old[j], rim[j], rim[j-1]]
                        m.face(points[::sign], mat, (4, 2, 4, 6)[j] if mat=="gem" else tone)
                old = rim
            m.face(old[::sign], "gem", 6)
        for sign in (-1, 1):
            for wing in (-1, 1):
                m.relief([(wing*1.31, sign*1.09), (0, sign*2.03),
                          (0, sign*2.38), (wing*1.31, sign*1.28)], 3.21, trim, 5)
    else:
        # Raised anvil maker's mark with a horn, waist and stepped foot.
        m.relief([(-1.32,.79), (1.15,.79), (1.15,.25), (-.65,.25)], 3.21, trim, 6)
        m.relief([(-.62,.25), (.84,.25), (.36,-.51), (-.20,-.51)], 3.21, trim, 4)
        m.relief([(-.28,-.51), (.42,-.51), (1.03,-.91), (-.9,-.91)], 3.21, trim, 5)
        for sign in (-1, 1):
            for offset in (-1.67, 1.67):
                m.loft(2, [(sign*3.12,.34,.34,.19,"steel",0),
                           (sign*3.28,.25,.25,.14,"steel",5)][::sign], (0, HEAD+offset, 0))


def display(vertices):
    def pose(rotation, translation, scale):
        return {"rotation": rotation, "translation": translation, "scale": [scale]*3}

    def framed(angles, span, y_offset=0):
        p = (vertices-.5) @ transform(angles).T
        scale = round(span/max(np.ptp(p[:, :2], axis=0)), 4)
        offset = -8*scale*(p.min(axis=0)+p.max(axis=0))
        return pose(angles, [round(offset[0], 4), round(offset[1]+y_offset, 4), 0], scale)

    poses = {"gui": framed([18, 24, 7], .92), "fixed": framed([0, 180, 0], .87),
             "ground": framed([0, 0, 0], .45, 2.4),
             "head": pose([0, 180, 0], [0, 13, 7], 1)}
    for side, sign in (("right", 1), ("left", -1)):
        poses[f"thirdperson_{side}hand"] = pose([0, -90*sign, 55*sign], [0, 4, .5], .85)
        poses[f"firstperson_{side}hand"] = pose([0, -65*sign, 25*sign], [1.13, 3.2, 1.13], .68)
    return poses


def build():
    palette()
    for name in ("warrior_forge_hammer", "fine_forge_hammer"):
        fine = name.startswith("fine")
        mesh = Mesh()
        haft(mesh, fine)
        head(mesh, fine)
        vertices = mesh.write(name)
        model = {"loader": "forge:obj", "model": f"tnc:models/item/{name}.obj",
                 "automatic_culling": False, "shade_quads": True, "flip_v": False,
                 "emissive_ambient": False, "gui_light": "side",
                 "textures": {"particle": "tnc:item/"+name}, "display": display(vertices)}
        (ITEM / (name+".json")).write_text(json.dumps(model, indent=2)+"\n",
                                           encoding="ascii", newline="\n")
        print(name, len(vertices), "positions,", len(mesh.faces), "quads")


if __name__ == "__main__":
    build()
