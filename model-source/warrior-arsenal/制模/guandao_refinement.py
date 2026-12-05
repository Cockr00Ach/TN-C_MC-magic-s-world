"""Author the playable guandao as continuous steel, bronze and walnut surfaces.

Run this file to rebuild only crescent_guandao's Forge OBJ and two material maps.
The existing JSON display transforms, grip and fallback elements are preserved.
"""
from pathlib import Path
import argparse
import json
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

from obj_faces import load_obj_faces

REPO = Path(__file__).resolve().parents[3]
ASSETS = REPO / 'src/main/resources/assets/tnc'
MESH = ASSETS / 'models/item/weapon_surfaces/crescent_guandao.obj'
TEXTURES = ASSETS / 'textures/item/weapon_surfaces'
BODY = 'tnc:item/weapon_surfaces/crescent_guandao_body'
HAFT = 'tnc:item/weapon_surfaces/crescent_guandao_haft'
PATCHES = {'steel': (0., 0., .5, 1.), 'edge': (.5, 0., .75, .5),
           'spine': (.75, 0., 1., .5), 'bronze': (.5, .5, .75, 1.),
           'silk': (.75, .5, 1., 1.)}


class Sculpt:
    def __init__(self):
        self.faces = []

    def add(self, vertices, material, expected=None):
        for i in range(1, len(vertices) - 1):
            points = np.array([vertices[0], vertices[i], vertices[i+1]], float)
            normal = np.cross(points[1] - points[0], points[2] - points[0])
            length = np.linalg.norm(normal)
            if length < 1e-7:
                continue
            normal /= length
            if expected is not None and np.dot(normal, expected) < 0:
                points, normal = points[::-1], -normal
            self.faces.append((points, normal, material))

    def write(self):
        lines = ['mtllib crescent_guandao.mtl', 'o crescent_guandao']
        normals = {}
        for points, normal, material in self.faces:
            for point in points:
                key = (material, tuple(np.round(point, 7)))
                normals[key] = normals.get(key, np.zeros(3)) + normal
        indices = {'v': {}, 'vt': {}, 'vn': {}}

        def index(kind, values):
            key = tuple(round(float(value), 7) for value in values)
            entries = indices[kind]
            if key not in entries:
                entries[key] = len(entries) + 1
                lines.append(kind + ' ' + ' '.join(map(str, key)))
            return entries[key]

        previous = None
        for points, normal, material in self.faces:
            if material != previous:
                lines.append('usemtl ' + ('haft' if material == 'wood' else material))
                previous = material
            refs = []
            for point in points:
                if material == 'wood':
                    uv = (.5 + (point[0] - 7) * .4, (point[2] + 10) / 34)
                else:
                    u0, v0, u1, v1 = PATCHES[material]
                    u = np.clip((point[0] - 5) / 7.2, .01, .99)
                    v = np.clip((point[2] - 10.2) / 13.5, .01, .99)
                    uv = (u0 + u * (u1 - u0), v0 + v * (v1 - v0))
                smooth = normals[(material, tuple(np.round(point, 7)))]
                smooth = smooth / np.linalg.norm(smooth)
                refs.append(f'{index("v", point / 16)}/{index("vt", uv)}/{index("vn", smooth)}')
            lines.append('f ' + ' '.join(refs))
        MESH.parent.mkdir(parents=True, exist_ok=True)
        MESH.write_bytes(('\n'.join(lines) + '\n').encode('ascii'))
        materials = [('haft', HAFT)] + [(key, BODY) for key in PATCHES]
        text = ''.join(f'newmtl {key}\nKa 0 0 0\nKd 1 1 1\nmap_Kd {texture}\n\n' for key, texture in materials)
        MESH.with_suffix('.mtl').write_bytes(text.encode('ascii'))


def ring(center, radius, count=10):
    x, y, z = center
    return [(x + radius * math.cos(2 * math.pi * i / count),
             y + radius * math.sin(2 * math.pi * i / count), z) for i in range(count)]


def sleeve(mesh, first, last, material):
    center = np.mean(first + last, axis=0)
    for i in range(len(first)):
        j = (i + 1) % len(first)
        vertices = [first[i], first[j], last[j], last[i]]
        mesh.add(vertices, material, np.mean(vertices, axis=0) - center)


def turned(mesh, stops, material='bronze'):
    rings = [ring((7, .5, z), radius) for z, radius in stops]
    for first, last in zip(rings[:-1], rings[1:]):
        sleeve(mesh, first, last, material)
    mesh.add(rings[0][::-1], material, (0, 0, -1))
    mesh.add(rings[-1], material, (0, 0, 1))


def tube(mesh, points, radius, material='bronze', sides=6):
    points = np.array(points, float)
    rings = []
    for i, point in enumerate(points):
        tangent = points[min(i + 1, len(points) - 1)] - points[max(0, i - 1)]
        tangent /= np.linalg.norm(tangent)
        axis = np.array((0, 1, 0)) if abs(tangent[1]) < .9 else np.array((1, 0, 0))
        u = np.cross(tangent, axis)
        u /= np.linalg.norm(u)
        v = np.cross(tangent, u)
        rings.append([point + radius * (math.cos(2 * math.pi * k / sides) * u + math.sin(2 * math.pi * k / sides) * v)
                      for k in range(sides)])
    for first, last in zip(rings[:-1], rings[1:]):
        sleeve(mesh, first, last, material)


def interpolate(z, table, column):
    for i in range(len(table) - 1):
        if z <= table[i + 1][0]:
            a, b = table[i], table[i + 1]
            t = (z - a[0]) / (b[0] - a[0])
            before, after = table[max(0, i - 1)], table[min(len(table) - 1, i + 2)]
            slope_a = (b[column] - before[column]) / (b[0] - before[0])
            slope_b = (after[column] - a[column]) / (after[0] - a[0])
            span = b[0] - a[0]
            return (2*t**3 - 3*t*t + 1)*a[column] + (t**3 - 2*t*t + t)*span*slope_a + \
                   (-2*t**3 + 3*t*t)*b[column] + (t**3 - t*t)*span*slope_b
    return table[-1][column]


def blade(mesh):
    # The spine hook is brief and close to the socket. The cutting edge is a
    # continuous convex curve with a broad belly and a long, narrowing point.
    profile = [(11.65, 6.58, 7.78), (12.5, 6.62, 9.0), (13.5, 6.68, 10.0),
               (14.1, 5.9, 10.47), (14.45, 6.74, 10.70), (16.1, 7.06, 11.40),
               (18.1, 7.65, 11.61), (20.1, 8.47, 11.20), (22.0, 9.40, 10.55),
               (23.2, 10.05, 10.05)]
    rows = []
    for z in np.linspace(profile[0][0], profile[-1][0], 76):
        back, edge = interpolate(z, profile, 1), interpolate(z, profile, 2)
        width = max(0, edge - back)
        crown = min(1, width / .8)
        x = [back, back + width * .12, edge - width * .24, edge]
        depth = [0.04, .30 * crown, .30 * crown, .13 * crown + .016]
        rows.append([[float(x[k]), .5 + depth[k], float(z)] for k in range(4)] +
                    [[float(x[k]), .5 - depth[k], float(z)] for k in reversed(range(4))])
    roles = ('spine', 'steel', 'edge', 'edge', 'edge', 'steel', 'spine', 'spine')
    for first, last in zip(rows[:-1], rows[1:]):
        center = np.mean(first + last, axis=0)
        for i in range(8):
            j = (i + 1) % 8
            vertices = [first[i], first[j], last[j], last[i]]
            mesh.add(vertices, roles[i], np.mean(vertices, axis=0) - center)
    mesh.add(rows[0][::-1], 'spine', (0, 0, -1))

    # A single open cloud-scroll follows the lower steel, leaving most of the
    # broad blade clear. Both cheeks receive the same shallow wire engraving.
    for sign in (-1, 1):
        points = [(7.38, .5 + sign*.315, 12.25), (7.90, .5 + sign*.32, 12.9),
                  (8.44, .5 + sign*.315, 13.6), (8.60, .5 + sign*.305, 14.3),
                  (8.25, .5 + sign*.31, 14.85), (7.90, .5 + sign*.315, 14.7),
                  (7.88, .5 + sign*.315, 14.28), (8.18, .5 + sign*.315, 14.13)]
        controls = np.array(points)
        smooth = []
        for i in range(len(controls) - 1):
            a, b, c, d = controls[max(0, i-1)], controls[i], controls[i+1], controls[min(i+2, len(controls)-1)]
            for t in (0., .5):
                smooth.append(.5*((2*b) + (-a+c)*t + (2*a-5*b+4*c-d)*t*t + (-a+3*b-3*c+d)*t*t*t))
        smooth.append(controls[-1])
        tube(mesh, smooth, .027, sides=4)
        tube(mesh, [(8.19, .5+sign*.315, 14.11), (8.40, .5+sign*.315, 13.92),
                    (8.55, .5+sign*.315, 14.01), (8.50, .5+sign*.315, 14.20)], .022, sides=4)


def socket(mesh):
    turned(mesh, [(10.58, .44), (10.70, .52), (10.92, .52), (11.06, .45)])
    # Dragon-mouth casting opens around the blade foot, with a dark jade brow,
    # bronze jaw ridges and a pair of small horns rooted in the same solid ring.
    stops = [(11.02, .44), (11.28, .64), (11.75, .76), (12.18, .62), (12.47, .44)]
    turned(mesh, stops, 'bronze')
    for side in (-1, 1):
        tube(mesh, [(7 + side*.42, .72, 11.16), (7 + side*.70, .81, 11.68),
                    (7 + side*.53, .79, 12.21), (7 + side*.31, .71, 12.50)], .065)
        tube(mesh, [(7 + side*.51, .58, 11.79), (7 + side*.82, .54, 12.12),
                    (7 + side*.96, .50, 12.53)], .085)
        for face in (-1, 1):
            eye = [(7 + side*.28, .5 + face*.58, 11.72),
                   (7 + side*.47, .5 + face*.49, 11.91),
                   (7 + side*.52, .5 + face*.45, 11.72)]
            mesh.add(eye, 'edge', (0, face, 0))


def haft(mesh):
    turned(mesh, [(-8.55, .35), (-7.7, .40), (0, .425), (4.1, .425), (10.75, .40)], 'wood')
    turned(mesh, [(-9.35, .04), (-8.80, .35), (-8.2, .46), (-7.70, .44), (-7.57, .38)])
    for z in (-7.65, -.15, 3.95, 10.5):
        turned(mesh, [(z-.12, .435), (z-.07, .49), (z+.07, .49), (z+.12, .435)])
    # Three broad leather windings mark the grip without covering the walnut.
    for z in (.55, 1.65, 2.75):
        turned(mesh, [(z, .43), (z+.14, .452), (z+.48, .452), (z+.55, .43)], 'spine')
    # Two compact silk ribbons hang under the casting.
    for offset in (0, .19):
        top = [(7.40+offset, .35, 11.20), (7.74+offset, .25, 10.35),
               (8.04+offset, .18, 9.50), (8.12+offset, .26, 8.80)]
        low = [(x+.15, y+.055, z-.05) for x, y, z in top]
        for i in range(3):
            mesh.add([top[i], top[i+1], low[i+1], low[i]], 'silk', (0, -1, 0))


def paint_materials():
    TEXTURES.mkdir(parents=True, exist_ok=True)
    image = np.zeros((512, 512, 3), np.float64)
    colors = {'steel': (117, 145, 146), 'edge': (213, 229, 223),
              'spine': (48, 79, 77), 'bronze': (163, 126, 65), 'silk': (126, 42, 34)}
    for key, (u0, v0, u1, v1) in PATCHES.items():
        x0, y0, x1, y1 = (round(v * 512) for v in (u0, v0, u1, v1))
        yy, xx = np.mgrid[:y1-y0, :x1-x0]
        texture = 2.2*np.sin(xx*.19+yy*.013) + 1.1*np.cos(xx*.71-yy*.015)
        broad = 10*np.sin(xx/max(1, x1-x0)*math.pi) + 4*np.cos(yy*.007)
        image[y0:y1, x0:x1] = np.array(colors[key]) + (texture + broad)[..., None]
    Image.fromarray(np.uint8(np.clip(image, 0, 255)), 'RGB').save(TEXTURES/'crescent_guandao_body.png')
    yy, xx = np.mgrid[:512, :128]
    grain = 3*np.sin(xx*.53+3*np.sin(yy*.017)) + 2*np.cos(xx*.23+yy*.004)
    broad = 9*np.sin(xx/127*math.pi)
    wood = np.array((54, 35, 27)) + (grain+broad)[..., None]
    Image.fromarray(np.uint8(np.clip(wood, 0, 255)), 'RGB').save(TEXTURES/'crescent_guandao_haft.png')


def preview(output):
    sys.path.insert(0, str(REPO/'work/guan-rebuild-20261205'))
    from render import Camera, Renderer, font
    faces = load_obj_faces(MESH)
    # Put the weapon upright for a near-front view of both bevels and the socket.
    for face in faces:
        face['vertices'] = [(x-.44, z-.4, -y+.03) for x, y, z in face['vertices']]
        face['normals'] = [(x, z, -y) for x, y, z in face['normals']]
        x, y, z = face['normal']
        face['normal'] = (x, z, -y)
    canvas = Image.new('RGB', (1500, 1150), '#17212a')
    draw = ImageDraw.Draw(canvas)
    draw.text((28, 20), '青龙偃月刀 · 生产 OBJ 近景', font=font(27), fill='#eadfbd')
    views = [(0, (.8, .7, 4.8), (.1, .3, 0), 650, 1030, 35),
             (650, (.77, 1.02, 2.6), (.12, .76, 0), 850, 1030, 27)]
    for x, eye, target, width, height, fov in views:
        camera = Camera(eye, target, width, height, fov)
        canvas.paste(Renderer(camera).render(faces), (x, 80))
    output.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(output)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--preview', type=Path)
    args = parser.parse_args()
    mesh = Sculpt()
    haft(mesh)
    blade(mesh)
    socket(mesh)
    paint_materials()
    mesh.write()
    faces = load_obj_faces(MESH)
    assert all(np.isfinite(p).all() for face in faces for p in face['vertices'])
    assert all(np.linalg.norm(np.cross(np.subtract(face['vertices'][1], face['vertices'][0]),
                                     np.subtract(face['vertices'][2], face['vertices'][0]))) > 1e-12 for face in faces)
    if args.preview:
        preview(args.preview)
    print(json.dumps(dict(obj=str(MESH), polygons=len(mesh.faces), triangles=len(faces),
                          bounds=[np.min([p for f in faces for p in f['vertices']], axis=0).tolist(),
                                  np.max([p for f in faces for p in f['vertices']], axis=0).tolist()])))


if __name__ == '__main__':
    main()
