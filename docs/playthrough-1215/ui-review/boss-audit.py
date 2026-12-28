"""Compare the planning list with the actual PCL questbook and local assets."""
from pathlib import Path
from collections import Counter, defaultdict
from zipfile import ZipFile
import csv
import json
import re
import sys

work=Path(__file__).resolve().parent
game=Path(sys.argv[1])
rows=list(csv.DictReader((work/'boss-plan.tsv').open(encoding='utf-8-sig'),delimiter='\t'))
quest=game/'config/ftbquests/quests/chapters/boss.snbt'
base=set(re.findall(r'\bentity:\s*"([^"]+)"',quest.read_text('utf8')))
names={}
loot=set()
for jar in sorted((game/'mods').glob('*.jar')):
    with ZipFile(jar) as z:
        for entry in z.namelist():
            f=re.fullmatch(r'assets/([^/]+)/lang/(zh_cn|en_us)\.json',entry)
            if f:
                try:
                    for name,value in json.loads(z.read(entry)).items():
                        if name.startswith('entity.') and isinstance(value,str):
                            names[(name[7:].replace('.',':',1),f[2])]=re.sub(r'§.', '',value)
                except (ValueError,AttributeError):
                    pass
            t=re.fullmatch(r'data/([^/]+)/loot_tables/entities/(.+)\.json',entry)
            if t:
                loot.add(f'{t[1]}:{t[2]}')
keys=[r['实体ID'] for r in rows]
assert len(keys)==len(set(keys))
miss=base-set(keys)
if miss:
    print("Missing entries in the planning list:",sorted(miss))
rollup=[]
for row in rows:
    key=row['实体ID']
    origin=[]
    if key in base: origin.append('旧图鉴')
    if (key,'zh_cn') in names or (key,'en_us') in names: origin.append('本机实体语言')
    if key in loot: origin.append('原生战利品表')
    if key.startswith('minecraft:'): origin.append('原版实体')
    rollup.append(dict(row,名称=names.get((key,'zh_cn'),names.get((key,'en_us'),
            {'minecraft:wither':'凋灵','minecraft:ender_dragon':'末影龙'}.get(key,key.split(':',1)[1]))),核对='、'.join(origin) or '待核注册'))
with (work/'boss-audit.json').open('w',encoding='utf8') as f:
    json.dump(rollup,f,ensure_ascii=False,separators=(',',':'))
counts=Counter(r['档位'] for r in rollup if r['入口建议']!='剧情与场景')
modes=Counter(r['入口建议'] for r in rollup)
namespaces=Counter(r['实体ID'].split(':')[0] for r in rollup if r['入口建议']!='剧情与场景')
print('Legacy entries',len(base),'total rows',len(rollup),'selectable candidates',sum(counts.values()))
print('By rank',counts,'by entrance',modes,'namespaces',len(namespaces))
print('Awaiting registry check',[r['实体ID'] for r in rollup if r['核对']=='待核注册'])
meta=f"""# 正式包 Boss 与委托分级

旧 Boss 图鉴含 {len(base)} 个不同实体 ID。以此为底，补入本机资源确认到的外部首领、原版和 TN-C 遭遇。本表共 **{len(rollup)}** 项，其中 **{sum(counts.values())} 项委托候选**、**{modes['剧情与场景']} 项剧情或环境遭遇**，涉及 {len(namespaces)} 个命名空间。这个数按可区分的遭遇入口统计，语言文件与掉落表仅证明包内线索。实体是否能进普通轮换、原址派单与擂台是否都可用，仍需运行验证。场内召唤体、同一场的阶段、分身和重复的竞技场皮肤合到原挑战。按各命名空间去重，原版与模组的同名首领分计。

|首玩档位|委托候选|推荐体验|
|---|---:|---|
|初级 Lv.1–9|{counts['初级']}|先做区域短单。Lv.7–9 左右开始遇到任选的单首领训练，招式间隙清楚，有撤退点|
|中级 Lv.10–24|{counts['中级']}|完整地域首领、短地牢和跨地区任务。已有 Lv.15 钢铁守护者、Lv.20 娜迦原址牌保持现行门槛|
|高级 Lv.25–39|{counts['高级']}|多阶段、环境要求、驻地侦查等综合挑战。例如 Lv.35 的先驱者|
|特级 Lv.40+|{counts['特级']}|大型、多阶段或有明确跨维前置的首领战|

候选擂台 {modes['候选擂台']} 项，原址挑战 {modes['走原址']} 项，本包遭遇结算 {modes['本包遭遇']} 项。初级牌先以野外遭遇、修理和递信为主。首只完整首领放在进入中级前后，颜色和技能预警强于数值。低级试场可用同一敌人的独立训练版，原生奖杯和进阶道具从正式遭遇发放。

第一批优先试 **钢铁守护者和滑行魔石的短演练**、**暮色娜迦、霜冻巨兽的原址**、**高级先驱者与特级利维坦的原址**。同时做一张地牢守关单，覆盖玩家偏好砍首领、观察机关和跑地下城的三条路。下界铁掌作为第二批隔离擂台候选。推荐等级是试验值，验证标准是单人初见耗时、队伍耗材与折返率。

## 逐项表

|档位|首领|来源及编号|入口|委托计划|本机证据|
|---|---|---|---|---|---|
"""
def cell(s): return str(s).replace('|','／').replace('\n',' ')
rank={k:i for i,k in enumerate(['初级','中级','高级','特级'])}
for r in sorted(rollup,key=lambda q:(rank[q['档位']],q['入口建议']=='剧情与场景')):
    fields=[r['档位'],r['名称'],chr(96)+r["实体ID"]+chr(96),r['入口建议'],r['地点与考核'],r['核对']]
    meta+='|'+ '|'.join(map(cell,fields))+'|\n'
if miss:
    meta+=f'\n旧图鉴中尚未归档到本计划的条目为 {", ".join(sorted(miss))}。\n'
(work/'Boss分级与接入表.md').write_text(meta,encoding='utf8')

