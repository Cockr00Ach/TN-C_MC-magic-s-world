"""给三台锻造工位的调色板贴图做"温度校正"，让它们一眼能分清。

三台工位是 OBJ 模型，颜色来自 64×64 的 palette 贴图（`*_palette.png`），
OBJ 的 UV 直接指向具体像素 —— 所以**只改颜色不动 UV**是安全的，形状一点不变。

- 赤膛炉：往暖里推（红 +，蓝 −），像炉火烤过的铁
- 百锻砧：往冷里推（蓝 +，红 −），像淬过火的好钢
- 淬锋槽：更冷更青（蓝 +，绿 + 一点），像常年潮着的石槽

用法：
    python tools/tint_forge_palettes.py            # 就地改（会基于原色重算，可重复跑）
    python tools/tint_forge_palettes.py --check    # 校验三张的"温度"确实分开了
"""

from __future__ import annotations

import argparse
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "tnc", "textures", "block")

# 文件 -> (红增益, 绿增益, 蓝增益)，乘在 0..255 上（1.0 = 不变）
TINT = {
    "warrior_hearth_palette.png": (1.10, 1.02, 0.90),
    "warrior_anvil_palette.png": (0.94, 1.00, 1.10),
    "warrior_quench_bath_palette.png": (0.92, 1.04, 1.14),
}

# 这三张是从"原始调色板"派生的：把原始值存一份旁路文件，保证反复跑不会越染越偏。
# 原图放 work/ 下，**不要**放进 assets（否则会被打进 jar 当多余贴图）
SOURCE_DIR = os.path.join(ROOT, "work", "forge-palette-originals")


def tint(image: Image.Image, gains) -> Image.Image:
    out = image.convert("RGBA").copy()
    pixels = out.load()
    w, h = out.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = pixels[x, y]
            if a == 0:
                continue
            nr = max(0, min(255, int(round(r * gains[0]))))
            ng = max(0, min(255, int(round(g * gains[1]))))
            nb = max(0, min(255, int(round(b * gains[2]))))
            pixels[x, y] = (nr, ng, nb, a)
    return out


def warmth(image: Image.Image) -> float:
    """(红 - 蓝) / 亮度：>0 偏暖，<0 偏冷。"""
    total = 0.0
    count = 0
    for r, g, b, a in image.convert("RGBA").getdata():
        if a == 0:
            continue
        total += (r - b) / max(1.0, (r + g + b) / 3.0)
        count += 1
    return total / max(1, count)


def apply() -> int:
    for name, gains in TINT.items():
        path = os.path.join(TEX, name)
        if not os.path.exists(path):
            print(f"[fail] 缺 {name}")
            return 1
        os.makedirs(SOURCE_DIR, exist_ok=True)
        source = os.path.join(SOURCE_DIR, name)
        if not os.path.exists(source):
            # 第一次跑：留一份原图，之后永远从原图派生（幂等）
            with Image.open(path) as image:
                image.convert("RGBA").save(source)
        with Image.open(source) as base:
            tint(base, gains).save(path)
        print(f"tinted {name} ×{gains}")
    return 0


def check() -> int:
    values = {}
    for name in TINT:
        path = os.path.join(TEX, name)
        if not os.path.exists(path):
            print(f"[fail] 缺 {name}")
            return 1
        with Image.open(path) as image:
            values[name] = warmth(image.convert("RGBA"))
    hearth = values["warrior_hearth_palette.png"]
    anvil = values["warrior_anvil_palette.png"]
    bath = values["warrior_quench_bath_palette.png"]
    problems = []
    if hearth <= anvil:
        problems.append(f"赤膛炉不够暖：hearth={hearth:.3f} vs anvil={anvil:.3f}")
    if not bath < anvil + 0.01:
        problems.append(f"淬锋槽不够冷：bath={bath:.3f} vs anvil={anvil:.3f}")
    if problems:
        print("发现问题：")
        for line in problems:
            print("  " + line)
        return 1
    print(f"ok：hearth={hearth:+.3f}（暖） anvil={anvil:+.3f} bath={bath:+.3f}（冷）")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    return check() if args.check else apply()


if __name__ == "__main__":
    sys.exit(main())
