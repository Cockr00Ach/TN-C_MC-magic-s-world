"""Compare route proposals with resource files. Never invent quest targets from names."""
import csv,json
from pathlib import Path
folder=Path("questbook/dawn/four")
assets=Path("src/main/resources/assets/tnc")
lang=json.loads((assets/"lang/zh_cn.json").read_text(encoding="utf8"))
lookup={}
for k,v in lang.items():
 if k.startswith(("item.tnc.","block.tnc.")): lookup[v]=k.split(".")[-1]
alias=dict(desk='tree_desk',mod='jaw_winch',rootport='root_port',bank="mother_case",vat="root_vat",gel="resonance_gel",gut="digest_pool",leafkey="travelling_leaf",pot="sap_still",tonic="reflux_dew",culture="vine_culture",vine="frenzy_vine",bath="mana_spring",sample="jaw_sample",jawpress="jaw_crusher",grit="wet_iron_grit",heatpot="thermal_pitcher",pure="pure_iron_crystal",alloy="living_alloy",ash="ember_glaze",winch="ironwood_winch",acid="ore_dew",safe="acid_sac",slag="warm_slag",goldleaf="singing_foil")
features=dict(relic="消化池菜单内改装，非独立方块",stomach="消化池内置九格，非独立物品",pollen="已合并到随身树叶",buds="树仓容量档位",branchs="树仓容量档位",crown="树仓容量档位",forest="树仓容量档位")
rows=[]
for row in csv.DictReader((folder/"routes.csv").open(encoding="utf-8-sig")):
 if row["阶段"]!="生根的工坊":continue
 k,name=row["代号"],row["名称"]
 local=alias.get(k,lookup.get(name,k))
 item=note=""
 if k=="memory_bloom" and Path("lensflower/src/main/resources/assets/tnclens/models/item/memory_bloom.json").exists():
  item="tnclens:memory_bloom";note="留影花 · 主包内置"
 elif k in features:note=features[k]
 elif k in ("shears","fern","bucket"):item="minecraft:"+k
 elif (assets/"models/item"/(local+".json")).exists():
  item="tnc:"+local
  note=lang.get("item.tnc."+local,lang.get("block.tnc."+local,"缺译名"))
 else:note="待核对注册与来源"
 rows.append([k,name,item,note])
assert len(rows)==len(set(r[0] for r in rows))==57
with (folder/"root-bindings.csv").open("w",encoding="utf-8-sig",newline="") as f:
 w=csv.writer(f)
 w.writerow(["代号","规划名","候选图标（仅资源检查）","实际译名或差异"])
 w.writerows(rows)
print([r[0] for r in rows if not r[2] and r[0] not in features])
