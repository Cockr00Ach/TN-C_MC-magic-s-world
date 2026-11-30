"""照着 cava（矮人铁匠）的皮肤生成几个同款不同色的矮人。

输入：`textures/entity/cava.png`（64×64，通用 NPC 渲染器用）和
      `textures/entity/cava_bedrock.png`（256×256，矮人专属烘焙模型用）。
输出：每个矮人一对 `<id>.png` / `<id>_bedrock.png`，外加一张对比图供肉眼检查。

做法是**保留明暗、只换色相/饱和度**（HSV 里改 H、缩放 S，V 基本不动）：
直接改像素可能把 UV 画歪，这样改只动颜色，模型和 UV 一点不变。

用法：
    python tools/gen_dwarf_skins.py            # 生成 5 个（cava 自己 + 4 个新的）
    python tools/gen_dwarf_skins.py --check    # 校验文件存在、尺寸对、颜色确实不同
"""

from __future__ import annotations

import argparse
import colorsys
import os
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "tnc", "textures", "entity")
PREVIEW = os.path.join(ROOT, "docs", "previews", "dwarf-variants-20261125.png")

# id -> (中文名, 色相偏移(度), 饱和度倍数, 明度倍数, 说明)
VARIANTS = {
    # cava 自己不动，只作为对比基线
    "cava": ("卡瓦", dict(cloth_hue=0.46, cloth_sat=1.0, leather_hue=0.06, leather_sat=1.0,
                          value=1.0), "老铁匠（原版）"),
    "dwarf_brom": ("布罗姆", dict(cloth_hue=0.03, cloth_sat=1.15, leather_hue=0.06, leather_sat=1.1,
                                  value=0.98), "掌炉工：赤褐皮围裙、炉火熏红的脸"),
    "dwarf_kadi": ("卡迪", dict(cloth_hue=0.11, cloth_sat=0.75, leather_hue=0.08, leather_sat=0.8,
                                value=1.10), "学徒：亚麻色围裙、浅皮革"),
    "dwarf_orn": ("奥恩", dict(cloth_hue=0.50, cloth_sat=1.10, leather_hue=0.48, leather_sat=0.9,
                               value=0.95), "淬火匠：水汽青围裙、湿手套"),
    "dwarf_torvi": ("托尔维", dict(cloth_hue=0.60, cloth_sat=0.35, leather_hue=0.62, leather_sat=0.18,
                                   value=0.86, neutral_sat=0.25), "老矿工：煤黑上衣、灰白胡须"),
    "dwarf_hargin": ("哈金", dict(cloth_hue=0.66, cloth_sat=0.95, leather_hue=0.60, leather_sat=0.55,
                                    value=0.82, neutral_sat=0.30), "族长：深靛长袍、银须"),
}


def classify(hh: float, ss: float, vv: float) -> str:
    """把像素分成三类：皮肤（不动）、布料/围裙（青绿系）、皮革（暖褐系）。"""
    if ss < 0.14:
        return "neutral"
    if 0.02 <= hh <= 0.13 and vv >= 0.55 and ss >= 0.22:
        return "skin"
    if 0.30 <= hh <= 0.60:
        return "cloth"
    return "leather"


def shift_image(image: Image.Image, spec: dict) -> Image.Image:
    """按"材质类"换色：布 → 目标色相，皮革 → 目标色相；皮肤不参与。

    <p>为什么不用"整张图统一转色相"：皮革是暖褐、围裙是青绿，统一转 290° 会把皮革转成品红，
    人就变成紫色矮人了。按类分开映射，颜色才是可控的。
    """
    out = image.convert("RGBA").copy()
    pixels = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = pixels[x, y]
            if a == 0:
                continue
            hh, ss, vv = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            kind = classify(hh, ss, vv)
            if kind == "cloth":
                hh = spec["cloth_hue"]
                ss = max(0.0, min(1.0, ss * spec["cloth_sat"]))
            elif kind == "leather":
                hh = spec["leather_hue"]
                ss = max(0.0, min(1.0, ss * spec["leather_sat"]))
            elif kind == "neutral":
                ss = max(0.0, min(1.0, ss * spec.get("neutral_sat", 1.0)))
            vv = max(0.0, min(1.0, vv * spec["value"]))
            nr, ng, nb = colorsys.hsv_to_rgb(hh % 1.0, ss, vv)
            pixels[x, y] = (int(nr * 255), int(ng * 255), int(nb * 255), a)
    return out

def generate() -> list[tuple[str, str]]:
    written = []
    for base in ("cava.png", "cava_bedrock.png"):
        src_path = os.path.join(TEX, "cava" if base == "cava.png" else "", base)
        src_path = os.path.join(TEX, base)
        with Image.open(src_path) as src:
            src = src.convert("RGBA")
            for npc_id, (_, spec, _) in VARIANTS.items():
                if npc_id == "cava":
                    continue
                out_name = npc_id + (".png" if base == "cava.png" else "_bedrock.png")
                shift_image(src, spec).save(os.path.join(TEX, out_name))
                written.append((npc_id, out_name))
    return written


def preview() -> None:
    """把 5 个矮人的 256×256 皮肤并排画出来，方便一眼比较。"""
    names = list(VARIANTS)
    tiles = []
    for npc_id in names:
        path = os.path.join(TEX, npc_id + "_bedrock.png")
        with Image.open(path) as image:
            tiles.append((npc_id, image.convert("RGBA").resize((192, 192), Image.NEAREST)))
    pad = 14
    width = len(tiles) * (192 + pad) + pad
    height = 192 + 70
    sheet = Image.new("RGBA", (width, height), (12, 14, 19, 255))
    draw = ImageDraw.Draw(sheet, "RGBA")
    font = None
    for path in (r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        try:
            font = ImageFont.truetype(path, 17)
            break
        except OSError:
            continue
    for i, (npc_id, tile) in enumerate(tiles):
        x = pad + i * (192 + pad)
        sheet.alpha_composite(tile, (x, 46))
        title, _, note = VARIANTS[npc_id]
        if font:
            draw.text((x, 20), title + "  " + npc_id, font=font, fill=(228, 234, 244, 255))
            draw.text((x, 46 + 192 + 8), note, font=font, fill=(150, 160, 176, 255))
    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    sheet.save(PREVIEW)


def check() -> int:
    problems = []
    signatures = {}
    for npc_id in VARIANTS:
        for name, size in ((npc_id + ".png", (64, 64)), (npc_id + "_bedrock.png", (256, 256))):
            path = os.path.join(TEX, name)
            if not os.path.exists(path):
                problems.append(f"缺 {name}")
                continue
            with Image.open(path) as image:
                if image.size != size:
                    problems.append(f"{name} 尺寸 {image.size} != {size}")
                if name.endswith("_bedrock.png"):
                    signatures[npc_id] = tuple(sorted(image.convert("RGBA").getcolors(100000)))
    if len(set(signatures.values())) != len(signatures):
        problems.append("有两个矮人的皮肤一模一样（换色没生效）")
    if problems:
        print("发现问题：")
        for line in problems:
            print("  " + line)
        return 1
    print(f"ok：{len(VARIANTS)} 个矮人皮肤齐全、尺寸正确、彼此不同")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    if args.check:
        return check()
    written = generate()
    preview()
    print(f"wrote {len(written)} skins + preview {os.path.relpath(PREVIEW, ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
