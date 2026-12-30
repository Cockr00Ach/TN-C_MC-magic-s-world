from pathlib import Path
import csv,hashlib,json,random,re
import numpy as np
import nbtlib
from PIL import Image,ImageDraw
base=Path('questbook/dawn/four')
pack=Path('modpack/元素觉醒1.4.3-魔改版-20260915')
chapters=pack/'config/ftbquests/quests/chapters'
lang=json.loads(Path('src/main/resources/assets/tnc/lang/zh_cn.json').read_text('utf8'))
table={k:(t,i) for k,t,i,_ in list(csv.reader((base/'root-bindings.csv').read_text('utf-8-sig').splitlines()))[1:]}
for k in 'thorn_mortar pod_bud wet_gold_grit pure_gold_crystal botanical_mana_filament vine_rail mutant_thorn'.split():
    table[k]=(lang.get('item.tnc.'+k) or lang['block.tnc.'+k],'tnc:'+k)
manual=dict(fern='shears',relic='gut',stomach='gut',buds='life_tree',branchs='life_tree',crown='life_tree',forest='life_tree',pollen='leafkey')
# Keep multi-input instructions in the text. Only locally adjacent links gate progression.
def uid(k):return '0'+hashlib.sha256(('om_rootworks/'+k).encode()).hexdigest()[:15].upper()
quests=[]; points={}
for line in (base/'rootworks.txt').read_text('utf8').splitlines():
    if not line or line.startswith('#'):continue
    k,x,y,d,desc=line.split(maxsplit=4)
    x,y=int(x),int(y)
    t,i=table[k]
    task=dict(id=uid('task/'+k),type='item',item=i,consume_items=False)
    body=[desc]
    if k in manual:
        i=table[manual[k]][1]
        task=dict(id=task['id'],type='checkmark')
        body.append('§6实操自查 · 确认后手动勾选')
    big=k in 'gel life_tree alloy thorn_mortar vine tonic'.split()
    assert k not in points and (x,y) not in points.values()
    points[k]=(x,y)
    quests.append(dict(id=uid(k),title=t,icon=i,description=body,x=(x-7)*2.0,y=y*2.0,size=1.4 if big else 1.18 if not y else 0.96,shape='diamond' if big else 'hexagon' if not y else 'circle',dependencies=[] if d=='-' else list(map(uid,d.split(','))),tasks=[task]))
assert points.keys()==table.keys(),points.keys()^table.keys()
chapter=dict(filename='om_rootworks',id=uid('chapter'),group='0A48B151D1EC2098',title='&a&l根脉与生纹',icon='tnc:life_tree',order_index=-1,images=[dict(image='tnc:textures/quest/rootworks.png',x=0.,y=0.,width=32.,height=20.,rotation=0.)],quests=quests)
ids=[chapter['id']]+[x['id'] for q in quests for x in (q,q['tasks'][0])]
assert len(ids)==len(set(ids))
existing=''.join(p.read_text('utf8') for p in chapters.glob('*.snbt') if p.stem!='om_rootworks')
assert not any(i in existing for i in ids)
done=set()
for _ in quests:
    for q in quests:
        if set(q['dependencies'])<=done:done.add(q['id'])
assert len(done)==len(quests)
s=json.dumps(chapter,ensure_ascii=False,indent=2)
assert len(nbtlib.parse_nbt(s)['quests'])==len(quests)
(base/'rootworks.json').write_text(s,'utf8')
(chapters/'om_rootworks.snbt').write_text(s,'utf8')
print(len(quests),'nodes',len(manual),'self-checks')
from workshop_sky import sky
sky(pack,'rootworks')
