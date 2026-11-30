"""把三件氏族道具的方块模型画成等轴测小图（看**形状**够不够"堆/桶"）。

不是游戏截图：只做等轴测投影 + 每个面用贴图平均色 + 三档明暗，用来判断
"堆是不是小丘、桶是不是有桶沿"，形状一眼能看出来即可。

用法：python tools/preview_clan_props.py
"""

from __future__ import annotations

import json
import math
import os

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "tnc", "models", "block")
BLOCK_TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "tnc", "textures")
OUT = os.path.join(ROOT, "docs", "previews", "clan-props-shape-20261125.png")

PROPS = [("dwarf_ore_heap", "矮人矿堆"), ("dwarf_coal_heap", "矮人煤堆"),
         ("dwarf_ale_barrel", "矮人酒桶"), ("clan_banner", "石砧氏族旗")]

COS30 = math.cos(math.radians(30))
SIN30 = math.sin(math.radians(30))


def project(x, y, z, cx, cy, scale):
    """等轴测：+x 往右下、+z 往左下、+y 往上。"""
    sx = (x - z) * COS30
    sy = (x + z) * SIN30 - y
    return (cx + sx * scale, cy + sy * scale)


def texture_average(ref: str):
    namespace, _, path = ref.partition(":")
    if not path:
        namespace, path = "tnc", ref
    png = os.path.join(BLOCK_TEX, "..", "..", "..", namespace, "textures", path + ".png")
    png = os.path.normpath(os.path.join(ROOT, "src", "main", "resources", "assets",
                                       namespace, "textures", path + ".png"))
    if not os.path.exists(png):
        return (150, 150, 150)
    with Image.open(png) as image:
        image = image.convert("RGBA")
        total = [0, 0, 0]
        count = 0
        for r, g, b, a in image.getdata():
            if a < 8:
                continue
            total[0] += r
            total[1] += g
            total[2] += b
            count += 1
        if count == 0:
            return (150, 150, 150)
        return tuple(c // count for c in total)


def shade(color, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in color)


def render_block(name: str, size: int) -> Image.Image:
    with open(os.path.join(MODELS, name + ".json"), encoding="utf-8") as handle:
        model = json.load(handle)
    textures = {key: texture_average(value) for key, value in model["textures"].items()}
    image = Image.new("RGBA", (size, size), (18, 20, 26, 255))
    draw = ImageDraw.Draw(image, "RGBA")
    scale = size / 26.0
    cx, cy = size / 2, size * 0.66

    def face_color(element, face, fallback):
        spec = element["faces"].get(face) or {}
        ref = spec.get("texture", fallback)
        return textures.get(ref, (150, 150, 150))

    # 按"离镜头远近"排序：先画远的（z 大、x 小的先画）
    elements = sorted(model["elements"], key=lambda e: (-(e["from"][2] + e["to"][2]),
                                                       e["from"][0] + e["to"][0]))
    for element in elements:
        (x0, y0, z0), (x1, y1, z1) = element["from"], element["to"]
        faces = [
            # 顶面
            ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
             shade(face_color(element, "up", "#all"), 1.0)),
            # +x 面（右）
            ([(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)],
             shade(face_color(element, "east", "#all"), 0.80)),
            # +z 面（前）
            ([(x0, y0, z1), (x0, y1, z1), (x1, y1, z1), (x1, y0, z1)],
             shade(face_color(element, "south", "#all"), 0.64)),
        ]
        for corners, color in faces:
            points = [project(c[0], c[1], c[2], cx, cy, scale) for c in corners]
            draw.polygon(points, fill=color + (255,), outline=(24, 22, 20, 255))
    return image


def main() -> int:
    size = 300
    pad = 16
    top = 34
    sheet = Image.new("RGBA", (pad + len(PROPS) * (size + pad), top + size + pad),
                      (18, 20, 26, 255))
    draw = ImageDraw.Draw(sheet, "RGBA")
    font = None
    for path in (r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        try:
            font = ImageFont.truetype(path, 17)
            break
        except OSError:
            continue
    for i, (name, label) in enumerate(PROPS):
        x = pad + i * (size + pad)
        sheet.alpha_composite(render_block(name, size), (x, top))
        if font:
            draw.text((x, 8), label, font=font, fill=(228, 234, 244, 255))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    print(f"wrote {OUT} ({sheet.width}x{sheet.height})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
