"""Generate one consistent 32px icon language for every warrior weapon.

The inventory icons share a transparent navy frame, identical lighting and a
rank-coloured border. Weapon families keep their silhouettes so the icon is
recognisable at a glance. The generator is deterministic and can be re-run.
"""
from __future__ import annotations

import re
from pathlib import Path
from typing import Iterable

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/tnc"
ICON_DIR = ASSETS / "textures/item/arsenal_icons"
MODEL_DIR = ASSETS / "models/item/arsenal_icons"
R = 4
SIZE = 32
W = SIZE * R

RANK_BORDER = {
    0: (130, 143, 164),
    1: (174, 184, 196),
    2: (70, 205, 137),
    3: (79, 160, 255),
    4: (183, 111, 255),
    5: (255, 196, 78),
}
# Boss relics get a separate border language. Blessings use a prismatic aqua
# edge, curses use a blood-violet edge, so neither is confused with crafted rank 5.
SPECIAL_BORDER = {
    "skyfall_executioner": (88, 238, 228),
    "leviathan_tide_spear": (72, 206, 255),
    "ignis_solar_maul": (255, 174, 62),
    "netherite_core_hammer": (255, 214, 96),
    "maledictus_blood_dao": (238, 62, 96),
    "ancient_remnant_bone_scythe": (185, 82, 238),
    "ender_guardian_void_halberd": (146, 72, 226),
    "frostgrave_wither_jian": (186, 72, 126),
}
FAMILY = {
    "sword": ((110, 132, 160), (209, 228, 240)),
    "great": ((100, 111, 128), (225, 186, 115)),
    "hammer": ((81, 99, 120), (221, 164, 79)),
    "spear": ((74, 132, 143), (224, 187, 92)),
    "halberd": ((67, 116, 132), (222, 181, 81)),
    "scythe": ((67, 49, 91), (207, 115, 236)),
    "bow": ((106, 69, 45), (202, 151, 84)),
}


def catalogue() -> dict[str, tuple[str, int]]:
    text = (ROOT / "src/main/java/com/tnc/tnc/warrior/WarriorWeaponRanks.java").read_text(encoding="utf8")
    return {i: (b, int(rank)) for i, b, rank in re.findall(
        r'new Entry\("([^"]+)", Branch\.([A-Z]+), (\d)\)', text)}


def all_ids() -> list[str]:
    ids = set(catalogue())
    for path in ICON_DIR.glob("*.png"):
        ids.add(re.sub(r"_pulling_[012]$", "", path.stem))
    ids.update({"bronze_dagger", "bronze_dao", "bronze_halberd", "wind_relic_sword", "wind_relic_spear"})
    return sorted(ids)


def branch(path: str, data: dict[str, tuple[str, int]]) -> tuple[str, int]:
    if path in data:
        b, rank = data[path]
        return {"LONGSWORD": "sword", "GREATSWORD": "great", "HAMMER": "hammer",
                "SPEAR": "spear", "HALBERD": "halberd", "SCYTHE": "scythe", "BOW": "bow"}[b], rank
    p = path.lower()
    if "bow" in p:
        return "bow", 3
    if any(x in p for x in ("hammer", "mace", "mallet", "maul")):
        return "hammer", 3
    if any(x in p for x in ("scythe", "sickle")):
        return "scythe", 3
    if any(x in p for x in ("halberd", "fangtian", "_ji", "_ge")):
        return "halberd", 3
    if any(x in p for x in ("spear", "lance", "staff")):
        return "spear", 3
    if any(x in p for x in ("greatsword", "warblade", "spade")):
        return "great", 3
    return "sword", 3


def rgba(rgb, a=255):
    return (*rgb, a)


def scale(points: Iterable[tuple[float, float]]) -> list[tuple[int, int]]:
    # Geometry below is authored directly in the 128px supersampled canvas.
    # Only the stroke widths use the supersampling factor.
    return [(round(x), round(y)) for x, y in points]


def line(d: ImageDraw.ImageDraw, points, fill, width=1, joint="curve"):
    d.line(scale(points), fill=rgba(fill), width=width * R, joint=joint)


def poly(d: ImageDraw.ImageDraw, points, fill, outline=(13, 18, 28), width=1):
    p = scale(points)
    d.polygon(p, fill=rgba(fill))
    d.line(p + [p[0]], fill=rgba(outline), width=width * R, joint="curve")


def frame(d: ImageDraw.ImageDraw, rank: int, path: str = ""):
    # A shared four-corner forge frame leaves the middle transparent.
    c = SPECIAL_BORDER.get(path, RANK_BORDER[rank])
    dark = tuple(max(0, x // 3) for x in c)
    light = tuple(min(255, int(x * 1.22)) for x in c)
    d.rounded_rectangle((2 * R, 2 * R, 29 * R, 29 * R), radius=2 * R,
                        outline=rgba(dark), width=2 * R)
    d.rounded_rectangle((2 * R, 2 * R, 29 * R, 29 * R), radius=2 * R,
                        outline=rgba(c), width=R)
    line(d, [(4, 4), (9, 4)], light, 1)
    line(d, [(23, 4), (27, 4)], light, 1)
    line(d, [(4, 28), (9, 28)], dark, 1)
    line(d, [(23, 28), (27, 28)], dark, 1)


def shaft(d, p0, p1, core, accent, width=2):
    line(d, [p0, p1], (20, 24, 33), width + 2)
    line(d, [p0, p1], core, width)
    # One common upper-left highlight makes all branches read as the same set.
    line(d, [(p0[0] - .35, p0[1] - .35), (p1[0] - .35, p1[1] - .35)], accent, 1)


def collar(d, x, y, rank, accent):
    c = RANK_BORDER[rank]
    poly(d, [(x - 2.4, y - 1.5), (x + 2.4, y - 1.5), (x + 2.4, y + 1.5),
             (x - 2.4, y + 1.5)], c, width=1)
    line(d, [(x - 1.5, y - 1), (x + 1.4, y - 1)], accent, 1)


def gem(d, x, y, rank):
    c = RANK_BORDER[rank]
    poly(d, [(x, y - 1.4), (x + 1.5, y), (x, y + 1.4), (x - 1.5, y)], c,
         outline=(16, 22, 31), width=1)
    line(d, [(x, y - 1), (x + .7, y)], tuple(min(255, v + 60) for v in c), 1)


def sword(d, path, rank, core, accent, great=False):
    hilt = (34, 101)
    tip = (106, 20)
    dx, dy = tip[0] - hilt[0], tip[1] - hilt[1]
    length = max(1, (dx * dx + dy * dy) ** .5)
    nx, ny = -dy / length, dx / length
    wide = 4.2 if great else (3.0 if "dao" in path or "katana" in path else 2.25)
    shoulder = 8 if great else (5 if "dao" in path or "katana" in path else 3.5)
    base = (hilt[0] + dx * .06, hilt[1] + dy * .06)
    p = [(base[0] + nx * shoulder, base[1] + ny * shoulder),
         (tip[0] + nx * .15, tip[1] + ny * .15),
         (tip[0] - nx * .75, tip[1] - ny * .75),
         (base[0] - nx * wide, base[1] - ny * wide)]
    if great:
        p = [(hilt[0] + nx * 7, hilt[1] + ny * 7), (tip[0] + nx * .6, tip[1] + ny * .6),
             (tip[0] - nx * 1.1, tip[1] - ny * 1.1), (hilt[0] - nx * 7, hilt[1] - ny * 7)]
    poly(d, p, core, width=1)
    line(d, [p[0], p[1]], accent, 1)
    line(d, [p[3], p[2]], tuple(max(0, x // 2) for x in core), 1)
    if "dao" in path or "katana" in path:
        line(d, [(hilt[0] + nx * 2, hilt[1] + ny * 2), (tip[0] + nx * .25, tip[1] + ny * .25)], accent, 1)
    if "rapier" in path:
        line(d, [(hilt[0] + 2, hilt[1] - 3), (hilt[0] - 3, hilt[1] + 2)], accent, 1)
    shaft(d, (24, 111), hilt, (116, 72, 41), accent, 2)
    line(d, [(25, 108), (31, 102)], tuple(min(255, x + 30) for x in accent), 1)
    collar(d, 34, 99, rank, accent)
    line(d, [(25, 108), (24, 113)], (53, 37, 32), 2)
    gem(d, 24, 114, rank)
    line(d, [(hilt[0] - 8, hilt[1] + 2), (hilt[0] + 8, hilt[1] - 10)], accent, 1)


def hammer(d, rank, core, accent):
    shaft(d, (24, 111), (73, 61), (126, 75, 43), accent, 2)
    for i in range(5):
        x, y = 28 + i * 4.2, 107 - i * 4.2
        line(d, [(x - 2, y + 1), (x + 2, y - 3)], (180, 111, 67), 1)
    collar(d, 72, 62, rank, accent)
    poly(d, [(64, 56), (67, 40), (76, 35), (96, 39), (102, 46), (98, 55),
             (78, 59), (70, 56)], core, width=1)
    poly(d, [(65, 42), (70, 35), (78, 35), (81, 53), (75, 58), (68, 55)],
         accent, outline=(24, 29, 38), width=1)
    line(d, [(71, 38), (94, 42)], tuple(min(255, x + 35) for x in accent), 1)
    gem(d, 82, 45, rank)
    line(d, [(97, 41), (101, 45), (97, 51)], (232, 238, 244), 1)
    gem(d, 23, 114, rank)


def spear(d, rank, core, accent, halberd=False):
    shaft(d, (24, 111), (98, 27), (118, 74, 41), accent, 1 if not halberd else 2)
    collar(d, 39, 93, rank, accent)
    collar(d, 27, 107, rank, accent)
    if halberd:
        poly(d, [(77, 52), (80, 31), (90, 25), (96, 31), (90, 38), (103, 35),
                 (98, 47), (86, 53)], core, width=1)
        line(d, [(80, 32), (90, 26), (98, 32)], accent, 1)
        line(d, [(87, 51), (98, 36)], tuple(max(0, x // 2) for x in core), 1)
    else:
        poly(d, [(98, 28), (106, 16), (104, 31), (99, 37)], accent, width=1)
        line(d, [(99, 29), (104, 18)], (236, 244, 246), 1)
    gem(d, 23, 114, rank)


def scythe(d, rank, core, accent):
    shaft(d, (25, 111), (78, 53), (108, 68, 45), accent, 2)
    collar(d, 77, 54, rank, accent)
    pts = [(76, 57), (82, 41), (95, 25), (106, 20), (101, 35), (91, 49),
           (82, 57), (91, 47), (99, 31)]
    poly(d, pts, core, width=1)
    line(d, [(80, 54), (94, 36), (105, 21)], accent, 1)
    line(d, [(86, 52), (99, 33)], (231, 204, 240), 1)
    gem(d, 23, 114, rank)


def bow(d, path, rank, core, accent, stage=None):
    top, bottom = (91, 25), (42, 99)
    shaft(d, (26, 110), (46, 94), (130, 78, 45), accent, 2)
    collar(d, 45, 94, rank, accent)
    pts = [(top[0], top[1]), (99, 34), (98, 51), (88, 67), (72, 83),
           (57, 96), (bottom[0], bottom[1]), (50, 88), (66, 72), (81, 54), (91, 25)]
    line(d, pts, core, 3)
    line(d, [(91, 25), (82, 53), (67, 73), (42, 99)], accent, 1)
    # Common string, with three pull stages for bows.
    pull = 0 if stage is None else stage
    bend = 4 + pull * 3
    line(d, [(91, 25), (42, 99)], (205, 218, 224), 1)
    if stage is not None:
        line(d, [(42, 99), (73 - bend, 62), (91, 25)], (236, 243, 244), 1)
        line(d, [(73 - bend, 62), (100 - pull * 6, 28 + pull * 5)], accent, 1)
    for off in (0, 1.2):
        line(d, [(91 + off, 25), (82 + off, 53), (67 + off, 73), (42 + off, 99)],
             tuple(max(0, x // 2) for x in core), 1)
    gem(d, 23, 114, rank)


def icon(path: str, family: str, rank: int, stage=None) -> Image.Image:
    core, accent = FAMILY[family]
    im = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    frame(d, rank, path)
    if family == "sword":
        sword(d, path, rank, core, accent)
    elif family == "great":
        sword(d, path, rank, core, accent, True)
    elif family == "hammer":
        hammer(d, rank, core, accent)
    elif family == "spear":
        spear(d, rank, core, accent)
    elif family == "halberd":
        spear(d, rank, core, accent, True)
    elif family == "scythe":
        scythe(d, rank, core, accent)
    else:
        bow(d, path, rank, core, accent, stage)
    # A small transparent halo keeps the border readable on light slots.
    return im.resize((SIZE, SIZE), Image.Resampling.LANCZOS)


def write_models(ids: Iterable[str], data: dict[str, tuple[str, int]]):
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    for path in ids:
        family, _ = branch(path, data)
        stages = family == "bow"
        base = {
            "parent": "minecraft:item/generated",
            "gui_light": "front",
            "textures": {"layer0": f"tnc:item/arsenal_icons/{path}"},
        }
        if stages:
            base["overrides"] = [{"predicate": {"pulling": 1, "pull": i / 3},
                                  "model": f"tnc:item/arsenal_icons/{path}_pulling_{i}"}
                                 for i in range(3)]
        (MODEL_DIR / f"{path}.json").write_text(json_text(base), encoding="utf8", newline="\n")
        if stages:
            for i in range(3):
                staged = {"parent": "minecraft:item/generated", "gui_light": "front",
                          "textures": {"layer0": f"tnc:item/arsenal_icons/{path}_pulling_{i}"}}
                (MODEL_DIR / f"{path}_pulling_{i}.json").write_text(json_text(staged), encoding="utf8", newline="\n")


def json_text(value):
    import json
    return json.dumps(value, ensure_ascii=False, indent=2) + "\n"


def main():
    data = catalogue()
    ids = all_ids()
    ICON_DIR.mkdir(parents=True, exist_ok=True)
    for path in ids:
        family, rank = branch(path, data)
        icon(path, family, rank).save(ICON_DIR / f"{path}.png")
        if family == "bow":
            for stage in range(3):
                icon(path, family, rank, stage).save(ICON_DIR / f"{path}_pulling_{stage}.png")
    write_models(ids, data)
    print(f"wrote {len(ids)} base icons and {sum(branch(i, data)[0]=='bow' for i in ids)*3} bow stages")


if __name__ == "__main__":
    main()
