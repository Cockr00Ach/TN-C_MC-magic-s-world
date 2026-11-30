"""把五只矮人（卡瓦 + 四只新的）渲染成对比图，用来看**轮廓**差异。

复用 `tools/preview_geo_anim.py` 的方块 UV 渲染器（和游戏里烘焙的是同一套面/UV 规则），
喂一个空动画，从前 3/4 角和背面各出一张，横向拼成一条。

用法：
    python tools/preview_dwarf_geometry.py
    python tools/preview_dwarf_geometry.py --out a.png --views front,back
"""

from __future__ import annotations

import argparse
import importlib.util
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GEO = os.path.join(ROOT, "src", "main", "resources", "assets", "tnc", "geo", "entity")
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "tnc", "textures", "entity")
OUT = os.path.join(ROOT, "docs", "previews", "dwarf-geometry-20261125.png")

DWARFS = [("cava", "卡瓦", "原版"), ("dwarf_brom", "布罗姆", "掌炉工：宽肩＋火钳"),
          ("dwarf_kadi", "卡迪", "学徒：瘦小、无须、工具袋"),
          ("dwarf_orn", "奥恩", "淬火匠：厚手套＋水桶"),
          ("dwarf_torvi", "托尔维", "矿工：硬顶盔＋背包＋长须"),
          ("dwarf_hargin", "哈金", "族长：兜帽＋节杖＋银须")]

VIEWS = {"front": (196, 12), "three": (222, 16), "side": (268, 12), "back": (12, 10)}


def load_preview_module():
    path = os.path.join(ROOT, "tools", "preview_geo_anim.py")
    spec = importlib.util.spec_from_file_location("preview_geo_anim", path)
    module = importlib.util.module_from_spec(spec)
    assert spec and spec.loader
    spec.loader.exec_module(module)          # 这个脚本的 main() 只在 __main__ 里跑，导入是安全的
    return module


def render_one(module, npc_id: str, view: str, size: int) -> Image.Image:
    bones, order = module.load_geo(os.path.join(GEO, npc_id + ".geo.json"))
    module._GEO = bones
    module._CACHE.clear()
    module._TEX = Image.open(os.path.join(TEX, npc_id + "_bedrock.png")).convert("RGBA")
    anim = {"bones": {}, "animation_length": 1.0, "loop": False}
    azimuth, elevation = VIEWS[view]
    lo, hi = module.model_bounds(bones, order, anim, 0.0)
    center = [(lo[i] + hi[i]) / 2.0 for i in range(3)]
    span = max(hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2])
    zoom = size * 0.62 / max(1.0, span)
    return module.render(bones, order, anim, 0.0, size, azimuth, elevation, zoom, "",
                         center=tuple(center))


def label(image: Image.Image, title: str, note: str, font) -> None:
    draw = ImageDraw.Draw(image)
    draw.text((8, 6), title, font=font, fill=(232, 238, 247, 255))
    draw.text((8, 26), note, font=font, fill=(150, 160, 176, 255))


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=OUT)
    ap.add_argument("--views", default="front,three")
    ap.add_argument("--size", type=int, default=340)
    args = ap.parse_args()

    module = load_preview_module()
    views = [v.strip() for v in args.views.split(",") if v.strip() in VIEWS]
    font = None
    for path in (r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        try:
            font = ImageFont.truetype(path, 15)
            break
        except OSError:
            continue

    cols = len(DWARFS)
    rows = len(views)
    sheet = Image.new("RGB", (args.size * cols, args.size * rows), (20, 22, 28))
    for row, view in enumerate(views):
        for col, (npc_id, name, note) in enumerate(DWARFS):
            cell = render_one(module, npc_id, view, args.size).convert("RGB")
            cell = cell.copy()
            if row == 0 and font is not None:
                label(cell, name, note, font)
            sheet.paste(cell, (col * args.size, row * args.size))
    os.makedirs(os.path.dirname(args.out), exist_ok=True)
    sheet.save(args.out)
    print(f"wrote {args.out} ({sheet.width}x{sheet.height})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
