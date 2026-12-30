"""Collect installed FTB layout and icon samples for the review page."""
from pathlib import Path
import base64
import csv
import io
import json
import re
import sys
from zipfile import ZipFile
from PIL import Image, ImageDraw, ImageStat
from functools import lru_cache

folder = Path(__file__).resolve().parent
versions = Path(sys.argv[1])
fool = versions / "愚者"
tnc = versions / "元素觉醒1.4.3-魔改版-20260915"
mods = [ZipFile(p) for p in [*fool.glob("*.jar"), *(fool/"mods").glob("*.jar"), *(tnc/"mods").glob("*.jar")]]
assets = {n: z for z in mods for n in z.namelist() if n.startswith("assets/")}
def get(name):
    return assets[name].read(name) if name in assets else None

def text(value):
    return re.sub(r"[&§][0-9a-fk-or]", "", value, flags=re.I)

def numeric(value, default=0):
    return float(value.rstrip("dDfF")) if value else default

chapters = []
for line in Path(sys.argv[2]).read_text(encoding="utf-8-sig").splitlines():
    f = line.split("\t")
    if f[0] == "c":
        page = dict(file=f[1], group="引言" if f[2].startswith("104") else "主线", order=int(f[3]), title=text(f[4]), icon=f[5], nodes=[])
        chapters.append(page)
    elif f[0] == "q":
        _, uid, title, icon, x, y, size, deps, types, items, rewards, hidden = f
        page["nodes"].append(dict(id=uid,title=text(title),icon=icon or items.split(",")[0], x=numeric(x), y=numeric(y), size=numeric(size,1),deps=re.findall("[0-9A-F]{16}",deps),types=types,items=items,rewards=rewards, hidden=hidden=="true"))
chapters.sort(key=lambda c:(c["group"]=="主线",c["order"]))

@lru_cache(None)
def model(ns, obj):
    raw = get(f"assets/{ns}/models/{obj}.json")
    if not raw:
        return {}
    try:
        data = json.loads(raw)
    except ValueError:
        return {}
    p = data.get("parent","")
    if p:
        pn, po = p.split(":") if ":" in p else (ns,p)
        parent = model(pn,po)
        textures = dict(parent.get("textures",{}),**data.get("textures",{}))
        return dict(parent,**data) | {"textures":textures}
    return data

def texture(ns, obj):
    if ":" in obj:
        ns, obj = obj.split(":",1)
    return get(f"assets/{ns}/textures/{obj}.png")

def thumb(raw):
    image = Image.open(io.BytesIO(raw)).convert("RGBA")
    if image.height>1.5*image.width and image.height%image.width==0:
        image = image.crop((0,0,image.width,image.width))
    image.thumbnail((96,96), Image.Resampling.LANCZOS)
    return image

def pack(image):
    stream = io.BytesIO()
    image.save(stream,format="PNG", optimize=True)
    return "data:image/png;base64,"+base64.b64encode(stream.getvalue()).decode()

def blocks(ns, geom):
    # Small review thumbnail from the visible model faces and real texture colors.
    project = lambda x,y,z: (48+(x-z)*2.8, 57+(x+z-16)*1.25-(y-7)*3.1)
    output = Image.new("RGBA",(96,96))
    draw = ImageDraw.Draw(output)
    faces=[]
    palette={}
    for entry in geom["elements"]:
        x,y,z = entry["from"]
        a,b,c = entry["to"]
        for face, poly, light in [
            ("south", [(x,y,c),(a,y,c),(a,b,c),(x,b,c)],.76),
            ("east", [(a,y,z),(a,y,c),(a,b,c),(a,b,z)],.90),
            ("up", [(x,b,z),(a,b,z),(a,b,c),(x,b,c)],1.18)
        ]:
            spec = entry.get("faces",{}).get(face)
            if not spec:
                continue
            ref = spec["texture"]
            for _ in range(8):
                if not ref.startswith("#"):
                    break
                ref=geom.get("textures",{}).get(ref[1:],"")
            if ref not in palette:
                raw=texture(ns,ref)
                palette[ref]=ImageStat.Stat(thumb(raw).convert("RGB")).mean if raw else (100,166,170)
            color=tuple(min(255,int(v*light)) for v in palette[ref])
            faces.append((sum(x+y*.45+z for x,y,z in poly)/4, [project(*pt) for pt in poly], color))
    for _, pts, color in sorted(faces):
        draw.polygon(pts,fill=color)
    box=output.getbbox()
    return output.crop(box) if box else output

def icon_image(key):
    if ":" not in key:
        return None
    ns,obj=key.split(":",1)
    if re.fullmatch(r"tnc:water_wand_[1-5]",key):
        tier=key[-1]
        name="water_focus_1" if tier=="1" else "water_staff_"+tier
        asset=folder.parents[2]/f"src/main/resources/assets/tnc/textures/guide/{name}.png"
        if asset.is_file():
            return pack(thumb(asset.read_bytes()))
    if key=="minecraft:shield":
        raw=get("assets/minecraft/textures/entity/shield_base_nopattern.png")
        if raw:
            return pack(Image.open(io.BytesIO(raw)).crop((1,1,13,23)))
    if key=="ageofmythology:minecraft_cat_item":
        raw=get("assets/minecraft/textures/entity/cat/tabby.png")
        if raw:
            return pack(Image.open(io.BytesIO(raw)).crop((5,5,13,12)))
    if obj.startswith("textures/"):
        raw=get(f"assets/{ns}/{obj}")
        return pack(thumb(raw)) if raw else None
    for candidate in (f"item/{obj}",f"block/{obj}"):
        raw=texture(ns,candidate)
        if raw:
            return pack(thumb(raw))
    data=model(ns,f"item/{obj}")
    ref=data.get("textures",{}).get("layer0")
    if ref and (raw:=texture(ns,ref)):
        return pack(thumb(raw))
    elements=data.get("elements",[])
    if len(elements)==1:
        e=elements[0]
        face=e.get("faces",{}).get("north",{})
        uv=face.get("uv")
        ref=face.get("texture","")
        if uv and e["to"][2]-e["from"][2]<=1 and ref.startswith("#"):
            raw=texture(ns,data.get("textures",{}).get(ref[1:],""))
            if raw:
                sheet=Image.open(io.BytesIO(raw)).convert("RGBA")
                x,y,u,v=uv
                crop=sheet.crop((int(min(x,u)*sheet.width/16),int(min(y,v)*sheet.height/16),
                                 int(max(x,u)*sheet.width/16),int(max(y,v)*sheet.height/16)))
                if crop.getbbox():
                    return pack(crop.crop(crop.getbbox()))
    if elements:
        return pack(blocks(ns,data))
    if (ref := data.get("textures", {}).get("all")) and (raw := texture(ns,ref)):
        return pack(thumb(raw))
    return None

tnc_ids = """mana_bottle magic_soil_source magic_forge spirit_iron dew_collector mana_thread mana_basin mana_lantern spellflame_cauldron leyline_compass radiant_gold radiant_basin star_marrow star_basin elemental_phase_shifter abyss_mana_tower dimensional_mana_prism singularity_mana_core"""
mc_ids = """writable_book book wooden_pickaxe stone_pickaxe stone_axe bread torch lantern compass feather spyglass bell wheat redstone_lamp amethyst_shard shield iron_sword anvil crafting_table leather iron_ingot gold_ingot emerald map diamond paper name_tag ender_eye blue_orchid experience_bottle"""
keys = {"tnc:"+v for v in tnc_ids.split()} | {"minecraft:"+v for v in mc_ids.split()}
for c in chapters:
    keys.add(c["icon"])
    keys.update(q["icon"] for q in c["nodes"] if q["icon"])
career_data=(folder/"progression.js").read_text("utf8")
orders=list(csv.DictReader((folder/"委托目录.tsv").read_text("utf-8-sig").splitlines(),delimiter="	"))
bosses=json.loads((folder/"boss-audit.json").read_text("utf8"))
keys.update(q["图标"] for q in orders)
keys.update(re.findall(r"'([a-z_]+:[a-z_0-9]+)'",career_data))
icons = {key: result for key in sorted(keys) if (result:=icon_image(key))}
print(len(chapters),sum(len(c["nodes"]) for c in chapters),len(icons),"/",len(keys))
for c in chapters:
    nodes = c["nodes"]
    print(c["title"],c["icon"],len(nodes),sum("item" in q["types"].split(",") for q in nodes),sum(q["types"]=="checkmark" for q in nodes))
print("Technological samples",sorted(k for k in icons if k.startswith("tnc:")))
art = Image.open(folder.parents[2]/"src/main/resources/assets/tnc/textures/guide/onboarding_header.png").convert("RGBA")
art = art.crop(art.getbbox())
art.thumbnail((1450,900))
buffer=io.BytesIO()
art.save(buffer,format="WEBP",quality=87,method=6)
island="data:image/webp;base64,"+base64.b64encode(buffer.getvalue()).decode()
art_root=folder.parents[2]/"menuclient/art"
def atmospheric(path, box=None):
    scenic=Image.open(path).convert("RGB")
    if box:
        scenic=scenic.crop(box)
    scenic.thumbnail((1080,640))
    packed=io.BytesIO()
    scenic.save(packed,format="WEBP",quality=78,method=5)
    return "data:image/webp;base64,"+base64.b64encode(packed.getvalue()).decode()
views={
    "library": atmospheric(art_root/"library.png"),
    "field": atmospheric(art_root/"forest.jpg"),
    "alchemy": atmospheric(folder.parents[2]/"src/main/resources/assets/tnc/textures/guide/alchemy_banner.png"),
    "forge": atmospheric(art_root/"library.png",(0,60,1250,760))
}
payload=json.dumps(dict(chapters=chapters,icons=icons,island=island,art=views,orders=orders,bosses=bosses),ensure_ascii=False).replace("</","<\\/")
(folder/"样式对照.html").write_text((folder/"preview.template.html").read_text(encoding="utf-8-sig").replace("/* PAYLOAD */",payload)
    .replace("/* REVISION_CSS */",(folder/"revision.css").read_text("utf8")+chr(10)+(folder/"scroll.css").read_text("utf8")+chr(10)+(folder/"contracts.css").read_text("utf8"))
    .replace("/* CAREER_DATA */",career_data)
    .replace("/* CAREER_UI */",(folder/"revision.js").read_text("utf8")+chr(10)+(folder/"contracts.js").read_text("utf8")),encoding="utf8")

