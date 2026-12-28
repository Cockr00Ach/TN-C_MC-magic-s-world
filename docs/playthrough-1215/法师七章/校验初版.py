from pathlib import Path
from collections import Counter
import json
import re
import nbtlib

game=Path('D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions/元素觉醒1.4.3-魔改版-20260915')
source=Path('初版路线')
chapters=game/'config/ftbquests/quests/chapters'
manifest=json.loads((source/'变更检查.json').read_text('utf8'))
def parse(text):
    lines=[v.rstrip() for v in text.splitlines() if v.strip()]
    for i in range(len(lines)-1):
        if not lines[i].endswith(('{','[',',')) and lines[i+1].lstrip()[0] not in ']}':
            lines[i]+=','
    return nbtlib.parse_nbt('\n'.join(lines))
occupied=set()
for f in chapters.glob('*.snbt'):
    occupied.update(re.findall(r'\bid:\s*"([0-9A-Fa-f]{16})"',f.read_text('utf-8-sig')))
material=Counter()
new_total=0
for name in manifest:
    old=parse((chapters/name).read_text('utf8'))
    new=parse((source/name).read_text('utf8'))
    assert set(old)-{'images'}==set(new)-{'images'}
    assert all(old[k]==new[k] for k in old if k not in ('images','quests'))
    original={str(q['id']):q for q in old['quests']}
    assert len(original)==5
    assert {str(q['id']) for q in new['quests'][:5]}==set(original)
    local_new=set()
    for index,q in enumerate(new['quests']):
        ident=str(q['id'])
        if ident in original:
            before={k:v for k,v in original[ident].items() if k not in ('x','y','size')}
            after={k:v for k,v in q.items() if k not in ('x','y','size')}
            assert before==after,name
        else:
            assert index>=5 and ident not in occupied
            assert set(map(str,q.get('dependencies',[])))<=local_new
            assert 'rewards' not in q and len(q['tasks'])==1
            task=q['tasks'][0]
            assert str(task['id']) not in occupied and not bool(task['consume_items'])
            local_new.add(ident)
            occupied.update((ident,str(task['id'])))
            new_total+=1
        for task in q['tasks']:
            if str(task['type'])=='item':
                material['原版' if str(task['item']).startswith('minecraft:') else '非原版']+=1
    assert len(local_new)==5
print(f'{len(manifest)}章，{new_total}新增任务，原任务和非视觉字段完整一致，物品检测 {dict(material)}')

