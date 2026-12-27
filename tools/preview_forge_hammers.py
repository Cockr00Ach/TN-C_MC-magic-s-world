"""Validate and render the actual OBJ/MTL files, without starting Minecraft."""
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from build_forge_hammers import ASSETS, GRIP, ITEM, POLL, HEAD, rotate, transform


def load(name):
    model = json.loads((ITEM / (name+'.json')).read_text())
    assert model["loader"] == "forge:obj" and not model["flip_v"]
    obj = ASSETS / model["model"].split(":")[1]
    raw = {"v": [], "vn": [], "vt": []}
    faces = []
    for row in obj.read_text().splitlines():
        tag, *data = row.split()
        if tag in raw:
            raw[tag].append([float(v) for v in data])
        elif tag == "mtllib":
            mtl = (obj.parent / data[0]).read_text()
            tex = mtl.split("map_Kd tnc:")[1].split()[0]
            atlas = np.array(Image.open(ASSETS / "textures" / (tex+".png")))
        elif tag == "usemtl":
            assert f"newmtl {data[0]}\n" in mtl
        elif tag == "f":
            assert len(data) == 4
            faces.append([[int(i)-1 for i in v.split("/")] for v in data])
    indices = np.array(faces)
    assert indices.min() >= 0
    vertices, uv, normals = [np.array(raw[k])[indices[:, :, i]]
                             for i, k in enumerate(("v", "vt", "vn"))]
    assert np.isfinite(vertices).all() and uv.min() > 0 and uv.max() < 1
    assert (np.ptp((uv*8).astype(int), axis=1) == 0).all()
    for i in (1, 2):
        n = np.cross(vertices[:, i]-vertices[:, 0], vertices[:, i+1]-vertices[:, 0])
        assert ((n*normals[:, 0]).sum(axis=1) > 1e-9).all()
    # Same grip and wrist transforms as WarriorForgeClient.hand at contact.
    local = (vertices*32 - GRIP) @ rotate(2, -45)
    poll = local[np.isclose(local[:, :, 0], POLL)]
    assert len(poll) >= 8 and np.isclose(local[:, :, 0].min(), POLL)
    center = (poll.max(axis=0)+poll.min(axis=0))*.5
    assert np.allclose(center, [POLL, HEAD, 0], atol=1e-5)
    for side in (-1, 1):
        wrist = [.24736*side, -.08103, -1.02]
        r = rotate(1, -48*side) @ rotate(0, -35) @ rotate(2, 102*side)
        pos = wrist + r @ ((rotate(2, -45) @ center)*[side, 1, side]) * .75/32
        assert np.linalg.norm(pos[:2]) < .00001 and pos[2] < -1
    pose = model["display"]["gui"]
    p = ((vertices-.5) @ transform(pose["rotation"]).T)*pose["scale"] + np.array(pose["translation"])/16
    assert abs(p[:, :, :2]).max() < .47
    print(name, len(vertices), "quads OK, both wrists aligned, GUI fits")
    return vertices-.5, uv, normals[:, 0], atlas, model["display"]


def render(mesh, image, view, cx, cy, size):
    vertices, uv, normals, atlas, poses = mesh
    if isinstance(view, str):
        pose = poses[view]
        r = transform(pose["rotation"])
        screen = (vertices @ r.T)*pose["scale"] + np.array(pose["translation"])/16
    else:
        r = transform(view)
        screen = vertices @ r.T
        screen -= (screen.max(axis=(0, 1))+screen.min(axis=(0, 1)))*.5
    screen = screen * [size, -size, size] + [cx, cy, 0]
    zbuf = np.full(image.shape[:2], -np.inf)
    for face, tex, n in zip(screen, uv, normals @ r.T):
        if n[2] <= 0:
            continue
        shade = .70 + .43*max(0, n@[-.52, .71, .47]) + .26*max(0, n@[.81, .31, .36])
        for i in (1, 2):
            a, b, c = face[[0, i, i+1]]
            x0, y0 = np.maximum(0, np.floor(np.minimum(np.minimum(a, b), c)[:2]).astype(int))
            x1, y1 = np.minimum(image.shape[1::-1], np.ceil(np.maximum(np.maximum(a, b), c)[:2]).astype(int))
            if x1 <= x0 or y1 <= y0:
                continue
            y, x = np.ogrid[y0:y1, x0:x1]
            x, y = x+.5-a[0], y+.5-a[1]
            dx, dy, dz = b-a
            ex, ey, ez = c-a
            det = dx*ey-dy*ex
            if abs(det) < 1e-8:
                continue
            u, v = (x*ey-y*ex)/det, (y*dx-x*dy)/det
            z = a[2] + u*dz + v*ez
            depth = zbuf[y0:y1, x0:x1]
            mask = (u >= -1e-6) & (v >= -1e-6) & (u+v <= 1.000001) & (z > depth)
            depth[mask] = z[mask]
            coords = tex[0]+u[mask, None]*(tex[i]-tex[0])+v[mask, None]*(tex[i+1]-tex[0])
            tx, ty = (coords*atlas.shape[1::-1]).astype(int).T
            image[y0:y1, x0:x1][mask] = np.minimum(255, atlas[ty, tx]*shade)


def preview():
    # One large view from the slot transform and a close profile for each grade.
    models = [load(n) for n in ("warrior_forge_hammer", "fine_forge_hammer")]
    frame = np.empty((1840, 2880, 3), dtype=np.uint8)
    frame[:] = [21, 26, 34]
    for i, model in enumerate(models):
        cx = 720+i*1440
        render(model, frame, "gui", cx, 690, 1090)
        render(model, frame, [8, -12, 45], cx, 2060, 1620)
    board = Image.fromarray(frame)
    labels = ImageDraw.Draw(board)
    font = ImageFont.truetype("msyhbd.ttc", 57)
    for i, name in enumerate(("锻造锤", "精工锻造锤")):
        color = ("#ecaf79", "#89eddb")[i]
        x = 720+1440*i
        labels.text((x, 90), name, font=font, anchor="mm", fill=color)
        labels.line((x-595, 1280, x+595, 1280), fill="#38414c", width=2)
    labels.line((1440, 80, 1440, 1800), fill="#38414c", width=2)
    out = Path(__file__).resolve().parents[1] / "docs/previews/forge-hammers.png"
    out.parent.mkdir(exist_ok=True, parents=True)
    board.resize((1440, 920), Image.Resampling.LANCZOS).save(out)


if __name__ == "__main__":
    preview()
