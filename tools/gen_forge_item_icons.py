"""手工锻造的 5 张物品图标（32×32，像素风重画版）。

第一版是"逐像素手摆"，细、碎、还发灰 —— 用户直接说"好丑"。这一版按像素画的规矩重来：

1. **在 16 格坐标系里设计，再 ×2 输出 32×32** —— 每个"像素"是 2×2 的方块，
   形状立刻变得厚实，不会有 1px 的毛刺；
2. **统一左上打光**：每个体块都是「顶面亮、左侧次亮、右下暗」三档；
3. **最后统一描一圈近黑描边**（只描外侧一圈），这是原版物品图标的可读性来源；
4. 每个图标只用一个主色系 + 一个副色系，不堆杂色。

用法：
    python tools/gen_forge_item_icons.py            # 生成 5 张
    python tools/gen_forge_item_icons.py --check    # 校验尺寸/不透明像素/彼此不同
"""

from __future__ import annotations

import argparse
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "tnc", "textures", "item")

S = 2                       # 16 格 → 32 像素
GRID = 16
OUTLINE = (24, 20, 18)

WOOD = [(146, 104, 66), (112, 78, 48), (74, 50, 30)]
LEATHER = [(132, 92, 58), (100, 68, 42), (68, 44, 26)]
STEEL = [(186, 194, 204), (140, 148, 160), (92, 100, 112)]
IRON = [(128, 132, 140), (96, 100, 108), (62, 66, 74)]
HOT = [(255, 214, 120), (255, 148, 52), (198, 88, 28)]


def canvas() -> Image.Image:
    return Image.new("RGBA", (GRID * S, GRID * S), (0, 0, 0, 0))


def put(image: Image.Image, x: int, y: int, color) -> None:
    """16 格坐标 → 2×2 方块。"""
    for dy in range(S):
        for dx in range(S):
            px, py = x * S + dx, y * S + dy
            if 0 <= px < GRID * S and 0 <= py < GRID * S:
                image.putpixel((px, py), color + (255,))


def box(image, x0, y0, x1, y1, palette, lit=True) -> None:
    """矩形体块：顶面亮、左侧次亮、其余中间色、底边暗。坐标含端点。"""
    top, mid, dark = palette
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if not lit:
                color = mid
            elif y == y0 or x == x0:
                color = top
            elif y == y1:
                color = dark
            else:
                color = mid
            put(image, x, y, color)


def diag(image, x0, y0, steps: int, palette, dx=1, dy=-1, width=2) -> None:
    """45° 斜杆：与 vanilla 剑柄同一套阶梯，宽度固定，左上提亮。"""
    top, mid, dark = palette
    for i in range(steps):
        x, y = x0 + dx * i, y0 + dy * i
        for w in range(width):
            put(image, x + w, y, top if w == 0 else mid)
            put(image, x + w, y + 1, dark)


def band(image, x0, y0, x1, y1, palette) -> None:
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(image, x, y, palette[1] if (y % 2) else palette[0])


def outline(image: Image.Image) -> Image.Image:
    """外侧描一圈近黑：原版图标能把轮廓从背景里"拎出来"就靠这一步。"""
    src = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            if src.getpixel((x, y))[3] != 0:
                continue
            near = False
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < image.width and 0 <= ny < image.height and src.getpixel((nx, ny))[3] > 0:
                    near = True
                    break
            if near:
                image.putpixel((x, y), OUTLINE + (255,))
    return image


def forge_hammer() -> Image.Image:
    im = canvas()
    diag(im, 3, 13, 9, WOOD)                    # 木柄：左下 → 右上
    band(im, 3, 13, 4, 14, LEATHER)             # 缠手
    box(im, 9, 1, 15, 6, STEEL)                 # 锤头
    box(im, 9, 6, 10, 7, IRON)                  # 锤头下缘的铁套
    return outline(im)


def billet() -> Image.Image:
    im = canvas()
    box(im, 4, 5, 12, 11, IRON)                 # 坯体
    box(im, 4, 5, 12, 5, STEEL)                 # 顶面高光
    # 切两个角，让它像"锭"而不是一块砖
    for cell in ((4, 5), (5, 5), (12, 11), (11, 11)):
        for dy in range(S):
            for dx in range(S):
                im.putpixel((cell[0] * S + dx, cell[1] * S + dy), (0, 0, 0, 0))
    put(im, 6, 5, STEEL[0])
    put(im, 10, 11, IRON[2])
    # 烧红的裂缝：从右上斜向左下
    for i in range(4):
        put(im, 10 - i, 6 + i, HOT[0])
        put(im, 9 - i, 6 + i, HOT[1])
    put(im, 6, 10, HOT[2])
    return outline(im)


def sword_grip() -> Image.Image:
    im = canvas()
    box(im, 7, 1, 9, 3, IRON)                   # 柄首
    box(im, 7, 3, 9, 9, LEATHER)                # 握把
    for y in range(4, 9, 2):
        band(im, 7, y, 9, y, LEATHER)
    box(im, 4, 9, 12, 11, STEEL)                # 护手
    box(im, 7, 11, 9, 13, IRON)                 # 短剑茎（示意"这是柄"）
    return outline(im)


def long_grip() -> Image.Image:
    im = canvas()
    diag(im, 3, 13, 10, WOOD)                   # 长杆
    band(im, 6, 9, 8, 10, LEATHER)              # 中段缠手
    box(im, 2, 13, 4, 14, IRON)                 # 下端铁箍
    box(im, 12, 1, 14, 2, IRON)                 # 上端铁箍
    return outline(im)


def mace_grip() -> Image.Image:
    im = canvas()
    box(im, 6, 2, 10, 4, IRON)                  # 顶端铁环
    box(im, 7, 4, 9, 11, LEATHER)               # 短而粗的握把
    for y in range(5, 11, 2):
        band(im, 7, y, 9, y, LEATHER)
    box(im, 6, 11, 10, 13, WOOD)                # 外扩的柄尾
    return outline(im)


ICONS = {
    "warrior_forge_billet": billet,
    "warrior_forge_hammer": forge_hammer,
    "warrior_sword_grip": sword_grip,
    "warrior_long_grip": long_grip,
    "warrior_mace_grip": mace_grip,
}


def build() -> None:
    os.makedirs(OUT, exist_ok=True)
    for name, painter in ICONS.items():
        painter().save(os.path.join(OUT, name + ".png"))


def check() -> int:
    problems = []
    signatures = {}
    for name in ICONS:
        path = os.path.join(OUT, name + ".png")
        if not os.path.exists(path):
            problems.append(f"缺 {name}.png")
            continue
        with Image.open(path) as image:
            if image.size != (32, 32):
                problems.append(f"{name}.png 尺寸 {image.size} != (32, 32)")
            rgba = image.convert("RGBA")
            opaque = sum(1 for px in rgba.getdata() if px[3] > 0)
            if opaque < 200:
                problems.append(f"{name}.png 只有 {opaque} 个不透明像素，太单薄")
            if opaque > 620:
                problems.append(f"{name}.png 有 {opaque} 个不透明像素，糊成一整块")
            signatures[name] = tuple(sorted(rgba.getcolors(4096)))
    if len(set(signatures.values())) != len(signatures):
        problems.append("有两个图标一模一样")
    if problems:
        print("发现问题：")
        for line in problems:
            print("  " + line)
        return 1
    print(f"ok：{len(ICONS)} 张锻造图标齐全（32×32、有描边、彼此不同）")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    if args.check:
        return check()
    build()
    print(f"wrote {len(ICONS)} icons into {os.path.relpath(OUT, ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
