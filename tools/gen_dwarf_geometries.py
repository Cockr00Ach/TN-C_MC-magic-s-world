"""在卡瓦那套矮人骨架上做四套**不同的形制**（不是换色）。

用户 2026-11-25："我要更不一样"。上一轮只换了皮肤颜色，四只矮人的轮廓还是一模一样；
这一轮直接改几何：肩甲、围裙长度、手套厚度、背上的火钳、安全帽、背包、胡子长度……

原则：
- **不新画 UV**：新加的方块一律借用已有方块的 uv 起点（布料/皮革都在 128×128 皮肤上有对应区域），
  所以不会出现"新方块贴到空白像素"的破图。
- **只做轴对齐的方块**：这套 geo 是方块 UV 模型，斜插的物件没法可靠摆放。
- 改完必须能一眼看出是谁：轮廓差异优先于配色差异。

用法：
    python tools/gen_dwarf_geometries.py            # 写 4 个 geo
    python tools/gen_dwarf_geometries.py --check    # 校验文件存在、骨骼齐、和卡瓦不同
"""

from __future__ import annotations

import argparse
import copy
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GEO = os.path.join(ROOT, "src", "main", "resources", "assets", "tnc", "geo", "entity")
SRC = os.path.join(GEO, "cava.geo.json")


def load(path):
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)


def bones_of(geo):
    return geo["minecraft:geometry"][0]["bones"]


def bone(bones, name):
    for entry in bones:
        if entry["name"] == name:
            return entry
    raise KeyError(name)


def resize(bones, bone_name, index, size=None, origin=None):
    cube = bone(bones, bone_name)["cubes"][index]
    if size is not None:
        cube["size"] = list(size)
    if origin is not None:
        cube["origin"] = list(origin)


def drop(bones, bone_name, indices):
    cubes = bone(bones, bone_name)["cubes"]
    for index in sorted(indices, reverse=True):
        del cubes[index]


def add_cubes(bones, bone_name, cubes):
    """把方块**塞进已有骨骼**，而不是新开骨骼。

    原因：游戏里这套模型是 `HumanoidModel`，它只画 head/hat/body/两只手/两条腿这些固定部件；
    新开一根根骨骼（比如 `pack`）挂在 root 下，是**不会**被画出来的 —— 只有塞进 body/armLeft
    这样的既有部件里才随身体一起渲染，而且跟着手臂一起摆动才对（水桶应该在手上）。
    """
    bone(bones, bone_name)["cubes"].extend(cubes)


def cube(origin, size, uv):
    return {"origin": list(origin), "size": list(size), "uv": list(uv)}


def variant_brom(geo):
    """掌炉工：宽肩、长皮围裙、背后一把长火钳、厚手套。"""
    bones = bones_of(geo)
    resize(bones, "armRight", 0, size=[5, 5, 5], origin=[-9.5, 13.55, -2.67])
    resize(bones, "armLeft", 0, size=[5, 5, 5], origin=[4.6, 13.41, -2.66])
    resize(bones, "armRight", 3, size=[5, 4, 5], origin=[-9.75, 7.5, -2.7])
    resize(bones, "armLeft", 3, size=[5, 4, 5], origin=[4.81, 7.0, -2.63])
    resize(bones, "body", 0, size=[10, 9, 6], origin=[-5, 9.05, -2.9])
    resize(bones, "body", 1, size=[12, 4, 6], origin=[-6, 14.74, -2.98])
    resize(bones, "body", 3, size=[11, 9, 2], origin=[-5.35, 6.8, -3.12])
    resize(bones, "body", 4, size=[11, 2, 2], origin=[-5.35, 5.8, -3.21])
    # 掌炉工的肩膀上有一对厚垫肩（借帽檐那块铁灰 uv），比背火钳更好认，也不会挡视线
    add_cubes(bones, "body", [
        cube([-7.4, 16.9, -2.9], [4, 2, 6], [69, 25]),
        cube([3.4, 16.9, -2.9], [4, 2, 6], [69, 25]),
        cube([-7.0, 18.6, -2.2], [3, 1, 4], [99, 68]),
        cube([4.0, 18.6, -2.2], [3, 1, 4], [99, 68]),
    ])
    return geo


def variant_kadi(geo):
    """学徒：瘦小、没胡子、护目镜大一号、腰上一个小工具袋。"""
    bones = bones_of(geo)
    resize(bones, "armRight", 0, size=[3, 5, 3], origin=[-8.5, 13.55, -1.67])
    resize(bones, "armLeft", 0, size=[3, 5, 3], origin=[5.6, 13.41, -1.66])
    resize(bones, "armRight", 1, size=[3, 4, 3], origin=[-8.7, 10.63, -1.6])
    resize(bones, "armLeft", 1, size=[3, 4, 3], origin=[5.8, 10.31, -1.6])
    resize(bones, "armRight", 3, size=[3, 3, 3], origin=[-8.75, 7.72, -1.7])
    resize(bones, "armLeft", 3, size=[3, 3, 3], origin=[5.8, 7.24, -1.63])
    drop(bones, "head", [14, 15, 16, 17, 18, 19, 20])      # 年轻学徒不留大胡子
    for index in (1, 4):
        resize(bones, "hat", index, size=[4, 4, 2])
    for index in (2, 5):
        resize(bones, "hat", index, size=[4, 3, 2])
    add_cubes(bones, "body", [
        cube([-5.4, 8.6, -4.3], [4, 4, 3], [13, 63]),
        cube([-5.3, 12.6, -4.2], [4, 1, 2], [21, 56]),
    ])
    return geo


def variant_orn(geo):
    """淬火匠：厚手套、及踝皮围裙、左手拎一只水桶、胡子修短。"""
    bones = bones_of(geo)
    resize(bones, "armRight", 3, size=[5, 4, 5], origin=[-9.8, 7.4, -2.7])
    resize(bones, "armLeft", 3, size=[5, 4, 5], origin=[4.8, 7.0, -2.6])
    resize(bones, "body", 3, size=[10, 10, 2], origin=[-4.85, 5.6, -3.12])
    resize(bones, "body", 4, size=[10, 2, 2], origin=[-4.9, 4.6, -3.21])
    drop(bones, "head", [19, 20])
    add_cubes(bones, "armLeft", [
        cube([3.2, 3.4, -3.0], [6, 6, 6], [35, 1]),       # 桶身（借躯干的帆布 uv）
        cube([3.0, 9.2, -3.2], [7, 1, 7], [69, 25]),       # 桶沿
        cube([5.6, 2.6, -1.2], [1, 1, 2], [21, 56]),       # 提手
    ])
    return geo


def variant_torvi(geo):
    """老矿工：硬顶盔 + 矿灯、背上背包、最长的白胡子。"""
    bones = bones_of(geo)
    hat = bone(bones, "hat")
    hat["cubes"] = [
        cube([-4.6, 24.1, -3.9], [9, 4, 8], [89, 1]),      # 盔顶
        cube([-5.5, 24.0, -4.5], [11, 1, 9], [69, 25]),    # 盔檐
        cube([-3.4, 25.2, -4.6], [3, 3, 1], [41, 62]),     # 额前灯座
        cube([-2.6, 25.6, -5.1], [2, 2, 1], [99, 68]),     # 矿灯
    ]
    add_cubes(bones, "body", [
        cube([-3.5, 9.8, 2.6], [7, 8, 3], [1, 18]),        # 背包
        cube([-4.2, 16.6, 2.4], [8, 1, 1], [21, 56]),      # 背带
        cube([-2.6, 17.8, 2.8], [5, 2, 2], [95, 46]),      # 卷起的铺盖
    ])
    resize(bones, "head", 20, size=[2, 5, 2], origin=[0.95, 11.0, -4.45])   # 长须及胸
    resize(bones, "head", 19, size=[2, 3, 2], origin=[-3.13, 12.6, -4.48])
    return geo


def variant_hargin(geo):
    """族长：兜帽、及腰银须、左手一根石砧氏族的节杖。"""
    bones = bones_of(geo)
    hat = bone(bones, "hat")
    hat["cubes"] = [
        cube([-4.8, 24.0, -4.1], [10, 4, 9], [89, 1]),      # 兜帽顶
        cube([-4.4, 20.6, 2.6], [9, 5, 2], [1, 18]),        # 脑后披下的帽檐
        cube([-5.2, 23.8, -4.6], [11, 1, 10], [69, 25]),    # 帽沿一圈
    ]
    resize(bones, "head", 20, size=[2, 7, 2], origin=[0.95, 9.4, -4.45])    # 银须及腰
    resize(bones, "head", 19, size=[2, 5, 2], origin=[-3.13, 11.6, -4.48])
    add_cubes(bones, "armLeft", [
        cube([6.0, 4.0, -2.4], [1, 12, 1], [65, 1]),        # 节杖杆
        cube([5.3, 15.6, -3.0], [3, 2, 2], [99, 68]),       # 杖头（铁灰）
        cube([5.6, 4.0, -2.2], [2, 1, 2], [99, 68]),        # 杖尾
    ])
    return geo


VARIANTS = {
    "dwarf_brom": ("布罗姆", variant_brom),
    "dwarf_kadi": ("卡迪", variant_kadi),
    "dwarf_orn": ("奥恩", variant_orn),
    "dwarf_torvi": ("托尔维", variant_torvi),
    "dwarf_hargin": ("哈金", variant_hargin),
}


def build_all():
    base = load(SRC)
    for npc_id, (_, edit) in VARIANTS.items():
        geo = edit(copy.deepcopy(base))
        geo["minecraft:geometry"][0]["description"]["identifier"] = "geometry.tnc." + npc_id
        with open(os.path.join(GEO, npc_id + ".geo.json"), "w", encoding="utf-8") as handle:
            json.dump(geo, handle, ensure_ascii=False, indent=1)
            handle.write("\n")


def signature(geo):
    bones = bones_of(geo)
    return tuple((b["name"], len(b.get("cubes", [])),
                  tuple(tuple(c["size"]) for c in b.get("cubes", [])))
                 for b in bones)


def check() -> int:
    base = load(SRC)
    base_sig = signature(base)
    problems = []
    seen = {}
    for npc_id in VARIANTS:
        path = os.path.join(GEO, npc_id + ".geo.json")
        if not os.path.exists(path):
            problems.append(f"缺 {npc_id}.geo.json")
            continue
        geo = load(path)
        sig = signature(geo)
        names = {b["name"] for b in bones_of(geo)}
        if not {"head", "body", "armRight", "armLeft", "legRight", "legLeft"} <= names:
            problems.append(f"{npc_id} 少了基础骨骼：{sorted(names)}")
        if sig == base_sig:
            problems.append(f"{npc_id} 和卡瓦完全一样（没改几何）")
        if sig in seen:
            problems.append(f"{npc_id} 和 {seen[sig]} 撞了同样的几何")
        seen[sig] = npc_id
    if problems:
        print("发现问题：")
        for line in problems:
            print("  " + line)
        return 1
    print(f"ok：{len(VARIANTS)} 套矮人几何齐全，且彼此、与卡瓦都不同")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    if args.check:
        return check()
    build_all()
    print(f"wrote {len(VARIANTS)} geometries into {os.path.relpath(GEO, ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
