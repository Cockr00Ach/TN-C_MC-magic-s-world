"""Record read-only evidence from the installed pack and reviewed releases."""
from __future__ import annotations
import argparse
from collections import Counter
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile
import json
import re
import tomllib

CANDIDATES = {
    "Yazz": ("Yazz's Dungeons", "ydtwo"),
    "Cult of Azazel": ("cultofazazel", "netherman"),
    "Skarrier": ("skarrier_mobs", "skarrier_mobs"),
    "Dwarf’s Tyranny": ("dwarfs_tyranny", "dwarfs_tyranny"),
    "Archie’s Dinosaurs": ("ec_ad-forge", "ec_ad"),
    "Devourer": ("dog-", "dog"),
    "Twilight Endgame": ("TwilightEndgame", "twilight_endgame"),
    "More Warden Plus": ("wardenplus-", "wardenplus"),
    "Just Enough Guns": ("JustEnoughGuns", "jeg"),
    "Peligoro Legacy": ("smop-", "smop"),
    "Luxium": ("Luxium-", "luxium"),
    "Kings & Monsters": ("kingsandmonsters-", "kingsandmonsters"),
    "Mebahel’s RPG": ("mebahel-rpg-quest-", "mebahelrpgrquest"),
    "Mebahel’s API": ("mebahels-api-", "mebahelsapi"),
    "Animalia Exotica": ("animalia-forge-", "animalia"),
    "Creature Feature Forge Port": ("creaturefeature-forge-", "creaturefeature"),
    "Streams Reflowing": ("StreamsReflowing-", "streamsreflowing"),
    "Big Globe": ("Big Globe-", "bigglobe"),
    "Room For Two": ("roomfortwo-forge-", "roomfortwo"),
    "Cinematic Interactions": ("Cinematic.Interaction", "cinematicinteractions"),
}

def digest(path: Path) -> str:
    h = sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()

def record(path: Path) -> dict:
    with ZipFile(path) as z:
        files=z.namelist()
        registered=[]
        dependencies=set()
        if "META-INF/mods.toml" in files:
            meta=tomllib.loads(z.read("META-INF/mods.toml").decode("utf-8-sig"))
            registered=[m["modId"] for m in meta["mods"]]
            for reqs in meta.get("dependencies",{}).values():
                dependencies.update((x["modId"],x["versionRange"]) for x in reqs if x.get("mandatory"))
            loader=f"Forge / {meta.get('loaderVersion','未注明')}"
        elif "fabric.mod.json" in files:
            meta=json.loads(z.read("fabric.mod.json"))
            registered=[meta["id"]]
            for key,value in meta.get("depends",{}).items():
                dependencies.add((key," / ".join(value) if isinstance(value,list) else value))
            loader="Fabric"
        else:
            raise ValueError(f"Loader metadata missing in {path.name}")
        exact={}
        for variant in ("en_us","zh_cn"):
            for entry in files:
                if entry.startswith("assets/") and entry.endswith("/lang/"+variant+".json"):
                    try: lang=json.loads(z.read(entry))
                    except (ValueError,UnicodeError): continue
                    exact.update({k[7:].replace(".",":",1):re.sub(r"§.", "",v) for k,v in lang.items()
                                  if k.startswith("entity.") and k.count(".")==2 and isinstance(v,str)})
        categories=Counter()
        milestones=[]
        for entry in files:
            if entry.endswith(".json"):
                for name,pattern in (("进度",r"/advancements/(?!recipes/)"),
                                     ("实体掉落表",r"/loot_tables/entities/"),
                                     ("世界结构",r"/worldgen/structure/"),
                                     ("配方",r"/recipes/")):
                    if re.search(pattern,entry):
                        categories[name]+=1
                if re.search(r"/advancements/(?!recipes/)",entry):
                    milestones.append(entry.removesuffix(".json").split("/advancements/",1)[1])
        return dict(file=path.name,loader=loader,ids=registered,dependencies=sorted(dependencies),entities=exact,
                    sha=digest(path),resources=dict(categories),milestones=sorted(milestones))

def write_report(standards, rows, out: Path):
    lines=[
        "# 模组候选静态核验",
        "",
        f"正式实例加载器来自 PCL 版本 JSON　**{standards}**。",
        "读取 ZIP 的声明和资源文件。文件中出现的实体、进度、配方和语言键属于资源证据。运行时实际能否注册、生成、触发进度及与现有包一同工作，须以 Forge 实机为准。",
        "",
        "|来源|文件|加载器／ID|声明为必需的依赖|资源数|",
        "|---|---|---|---|---|",
    ]
    for label,info in rows:
        deps="、".join(f"{key} {version}" for key,version in info["dependencies"]) or "未声明"
        stats="、".join(f"{k} {n}" for k,n in sorted(info["resources"].items())) or "—"
        lines.append(f"|{label}|{info['file']}|{info['loader']} · {', '.join(info['ids'])}|{deps}|{stats}|")
    lines+=["","## 校验和",""]
    for label,info in rows:
        lines.append(f"- {info['file']} · {info['sha']}")
    lines+=["","## 玩法证据",""]
    for label,info in rows:
        if not (info["entities"] or info["milestones"]): continue
        lines.extend([f"### {info['file']}",""])
        if info["entities"]:
            picked=sorted(info["entities"].items())
            lines.append("实体语言键示例　"+"、".join(f"{v}（{k}）" for k,v in picked[:24])+"。")
        if info["milestones"]:
            lines.append("进度资源示例　"+"、".join(info["milestones"][:25])+"。")
        lines.append("")
    out.write_text("\n".join(lines),encoding="utf8")

def main():
    here=Path(__file__).resolve().parent
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("game",type=Path)
    parser.add_argument("attachment",type=Path)
    parser.add_argument("--candidates",type=Path,default=here.parents[2]/"build/tmp/mod-audit")
    args=parser.parse_args()
    version=json.loads((args.game/(args.game.name+".json")).read_text(encoding="utf-8-sig"))
    forge=next(lib["name"] for lib in version["libraries"] if lib["name"].startswith("net.minecraftforge:fmlloader:"))
    rows=[("用户上传",record(args.attachment))]
    for file in sorted((args.game/"mods").glob("*.jar")):
        if file.name.startswith(("hadean_breathe-", "witherreincarnated-", "vzling-", "mebahel")):
            rows.append(("正式包",record(file)))
    for path in sorted(args.candidates.glob("*.jar")):
        if any(path.name.lower().startswith(prefix.lower()) for prefix,_ in CANDIDATES.values()):
            rows.append(("作者候选",record(path)))
    write_report(forge,rows,here/"静态核验.md")
    print(f"Inspected {len(rows)} archives for {forge}.")

if __name__=="__main__":
    main()

