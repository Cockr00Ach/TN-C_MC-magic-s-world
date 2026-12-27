from pathlib import Path
import json, math

ROOT = Path(__file__).resolve().parents[1]
MODEL_DIR = ROOT / "src/main/resources/assets/tnc/models/item"
TEX_DIR = ROOT / "src/main/resources/assets/tnc/textures/item/accessories"
RECIPE_DIR = ROOT / "src/main/resources/data/tnc/recipes"

ELEMENTS = [
    ("fire", "e85c44"), ("water", "4f9db6"), ("lightning", "a57bff"),
    ("wind", "cdecf3"), ("earth", "88745c"), ("light", "f8e6a2"), ("dark", "5b4a78")
]
SLOTS = ("head", "necklace", "ring")
CORES = {
    "fire": "blaze_powder", "water": "prismarine_shard", "lightning": "amethyst_shard",
    "wind": "phantom_membrane", "earth": "quartz", "light": "glowstone_dust", "dark": "echo_shard"
}
MATERIALS = ["iron_nugget", "copper_ingot", "gold_ingot", "diamond", "netherite_scrap"]

def adjust(hex_color, factor):
    c = int(hex_color, 16)
    return "".join(f"{max(0, min(255, int(((c >> shift) & 255) * factor))):02x}" for shift in (16, 8, 0))

def png(path, slot, color, tier):
    from PIL import Image, ImageDraw
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    base = tuple(int(color[i:i+2], 16) for i in (0, 2, 4))
    dark = tuple(int(adjust(color, .38)[i:i+2], 16) for i in (0, 2, 4))
    hi = tuple(int(adjust(color, 1.55)[i:i+2], 16) for i in (0, 2, 4))
    if slot == "head":
        d.polygon([(4, 21), (7, 8), (12, 13), (16, 4 + tier), (20, 13), (25, 8), (28, 21)], fill=dark + (255,))
        d.line([(4, 21), (28, 21)], fill=hi + (255,), width=2)
        d.line([(8, 18), (16, 9), (24, 18)], fill=base + (255,), width=3)
        for x in range(8, 25, 4): d.point((x, 24), fill=hi + (220,))
    elif slot == "necklace":
        d.arc((4, 3, 28, 27), 20, 160, fill=dark + (255,), width=5)
        d.arc((6, 5, 26, 25), 20, 160, fill=base + (255,), width=3)
        d.polygon([(13, 19), (16, 25 + tier // 2), (19, 19), (16, 16)], fill=hi + (255,))
        d.line([(11, 16), (16, 20), (21, 16)], fill=hi + (210,), width=1)
    else:
        d.ellipse((5, 7, 27, 29), fill=dark + (255,))
        d.ellipse((8, 10, 24, 26), fill=base + (255,))
        d.ellipse((12, 14, 20, 22), fill=(0, 0, 0, 0))
        d.arc((8, 10, 24, 26), 200, 330, fill=hi + (255,), width=2)
        d.line([(16, 4), (16, 10)], fill=hi + (220,), width=max(1, tier // 2))
    im.save(path)

def shaped(id_, element, tier):
    core = f"minecraft:{CORES[element]}"
    mat = f"minecraft:{MATERIALS[tier-1]}"
    if tier == 1:
        return {
            "type": "minecraft:crafting_shaped",
            "pattern": ["ABA", "BCB", "ABA"],
            "key": {"A": {"item": core}, "B": {"item": "minecraft:iron_nugget"}, "C": {"item": "minecraft:amethyst_shard"}},
            "result": {"item": f"tnc:{id_}", "count": 1}
        }
    prev = f"tnc:elemental_{element}_{id_.split('_')[2]}_t{tier-1}"
    return {
        "type": "minecraft:crafting_shaped",
        "pattern": ["ABA", "BCB", "ABA"],
        "key": {"A": {"item": core}, "B": {"item": prev}, "C": {"item": mat}},
        "result": {"item": f"tnc:{id_}", "count": 1}
    }

def main():
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    TEX_DIR.mkdir(parents=True, exist_ok=True)
    RECIPE_DIR.mkdir(parents=True, exist_ok=True)
    for e, color in ELEMENTS:
        for tier in range(1, 6):
            for slot in SLOTS:
                id_ = f"elemental_{e}_{slot}_t{tier}"
                (MODEL_DIR / f"{id_}.json").write_text(json.dumps({
                    "parent": "minecraft:item/generated",
                    "textures": {"layer0": f"tnc:item/accessories/{id_}"}
                }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
                png(TEX_DIR / f"{id_}.png", slot, color, tier)
                (RECIPE_DIR / f"{id_}.json").write_text(json.dumps(shaped(id_, e, tier), ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for id_, slot, color in (("adventure_sunheart", "head", "fff3a6"), ("adventure_void_oath", "necklace", "251a36")):
        (MODEL_DIR / f"{id_}.json").write_text(json.dumps({
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"tnc:item/accessories/{id_}"}
        }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        png(TEX_DIR / f"{id_}.png", slot, color, 5)

if __name__ == "__main__":
    main()
