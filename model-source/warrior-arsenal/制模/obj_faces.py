"""Read the textured Forge OBJ geometry used by the offline weapon previews."""
from pathlib import Path
import math


def load_obj_faces(path, assets_root=None, *, flip_v=False):
    """Return triangle faces in OBJ block units, with image-normalized UVs.

    Existing TN-C OBJ files already use block units and image-oriented V. Pass
    the JSON loader's ``flip_v`` flag when it explicitly overrides that mapping.
    The caller applies the item's display matrix, including the -.5 centering.
    """
    path = Path(path)
    if assets_root is None:
        assets_root = next(parent for parent in path.parents if parent.name == 'assets')
    assets_root = Path(assets_root)
    vertices, coordinates, normals = [], [], []
    materials, faces = {}, []
    active = None

    def index(value, count):
        number = int(value)
        return number - 1 if number > 0 else count + number

    for line in path.read_text('utf8').splitlines():
        tokens = line.split()
        if not tokens or tokens[0].startswith('#'):
            continue
        command, values = tokens[0], tokens[1:]
        if command == 'mtllib':
            material = None
            for mtl_line in (path.parent / ' '.join(values)).read_text('utf8').splitlines():
                parts = mtl_line.split()
                if not parts:
                    continue
                if parts[0] == 'newmtl':
                    material = parts[1]
                elif parts[0] == 'map_Kd':
                    reference = parts[-1]
                    namespace, name = reference.split(':', 1) if ':' in reference else ('minecraft', reference)
                    materials[material] = str((assets_root / namespace / 'textures' / (name + '.png')).resolve())
        elif command == 'v':
            vertices.append(tuple(float(value) for value in values[:3]))
        elif command == 'vt':
            u, v = (float(value) for value in values[:2])
            coordinates.append((u, 1 - v if flip_v else v))
        elif command == 'vn':
            normals.append(tuple(float(value) for value in values[:3]))
        elif command == 'usemtl':
            active = values[0]
        elif command == 'f':
            if active not in materials:
                raise ValueError(f'{path} has a face without a mapped diffuse material')
            corners = []
            for value in values:
                parts = value.split('/')
                vertex = index(parts[0], len(vertices))
                uv = index(parts[1], len(coordinates)) if len(parts) > 1 and parts[1] else None
                normal = index(parts[2], len(normals)) if len(parts) > 2 and parts[2] else None
                corners.append((vertex, uv, normal))
            for offset in range(1, len(corners) - 1):
                triangle = (corners[0], corners[offset], corners[offset + 1])
                face = dict(vertices=[vertices[corner[0]] for corner in triangle],
                            uv=[coordinates[corner[1]] if corner[1] is not None else (.5, .5) for corner in triangle],
                            texture=materials[active], part='weapon', alpha=1.)
                if triangle[0][2] is not None:
                    face['normals'] = [normals[corner[2]] for corner in triangle]
                    averaged = [sum(normal[axis] for normal in face['normals']) for axis in range(3)]
                    length = math.sqrt(sum(value * value for value in averaged))
                    face['normal'] = tuple(value / length for value in averaged) if length > 1e-12 else face['normals'][0]
                faces.append(face)
    for texture in set(materials.values()):
        if not Path(texture).is_file():
            raise FileNotFoundError(texture)
    return faces
