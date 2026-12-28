"""Build additive FTB pages against the selected instance. Does not write saves."""
import json, re, sys, zipfile, hashlib, shutil, datetime, os
from pathlib import Path
base=Path(__file__).resolve().parent
g=Path(sys.argv[1])
q=g/'config/ftbquests/quests'
dest=base/'chapters'
dest.mkdir(exist_ok=True)
chap=q/'chapters'
def uid(s):return hashlib.sha256(('miracle_1215/'+s).encode()).hexdigest()[:16].upper()
group=uid('group')
groups=q/'chapter_groups.snbt'
old=groups.read_text(encoding='utf-8-sig')
new=old if group in old else old.replace('chapter_groups: [','chapter_groups: [\n\t\t{ id: "'+group+'", title: "&6&l启程 · 冒险手记" }',1)
assert new.count(group)==1
paths={}
data={}
with zipfile.ZipFile(g/'mods/tnc-1.0.0.jar') as z:
    for f in z.namelist():
        if f.startswith('data/tnc/advancements/') and f.endswith('.json'):
            data[f[22:-5]]=json.loads(z.read(f))
def add(key,icon,title,note,dep):
    idx=len(page['quests'])
    pre=page['quests'][dep-1] if dep else None
    x,y=(pre['x']+2,pre['y']) if pre else (0,2*sum(not a.get('dependencies') for a in page['quests']))
    while any(a['x']==x and a['y']==y for a in page['quests']):y+=2
    task={'id':uid(name+'/'+key+'/task')}
    if key.startswith('!'):task.update(type='item',item=key[1:],consume_items=False)
    else:
        key=key if '/' in key else 'onboarding/'+key
        assert key in data,key
        task.update(type='advancement',advancement='tnc:'+key,criterion='')
    a=dict(id=uid(name+'/'+key),icon='minecraft:'+icon,title=title,description=[note,'',('&7随身持有即可，不消耗。' if key.startswith('!') else '&7按对应游戏进度记录。')],x=x,y=y,shape='hexagon' if not pre else 'circle',size=1.25 if not pre else 1.0,tasks=[task])
    if pre:a['dependencies']=[pre['id']]
    page['quests'].append(a)
for line in (base/'routes.txt').read_text(encoding='utf8').splitlines():
    if not line:continue
    if line.startswith('#'):
        title,icon=line[1:].split('|')
        i=len(paths)+1
        name=f'om_travel_{i:02d}'
        page=dict(id=uid(name),filename=name,group=group,title=f'&6{i:02d}  &f{title}',icon='minecraft:'+icon,order_index=i,disable_toast=True,default_hide_dependency_lines=False,quests=[])
        paths[chap/(name+'.snbt')]=page
    else:
        dep,key,icon,title,note=line.split('|')
        add(key,icon,title,note,int(dep))
for k,label,icon in [('desert','黄沙遗庭','sandstone'),('crypt','锁钟地牢','iron_bars'),('tide','沉潮回廊','prismarine'),('astral','星眠幻庭','amethyst_shard')]:
    for i,note in enumerate(['先探路，确认能回去。','回看前五层最缺的消耗品。','带一套处理不同距离的手段。','给队友和自己留撤退空间。','检查耐久与剩余补给再继续。','这一条路线走到了尽头，其他三路各自记录。'],1):
        add(f'dungeon/{k}_{i*5}',icon,f'{label} · {i*5} 层',note,len(page['quests']) if i>1 else 0)
assert len(paths)==10
seen=set(re.findall(r'\b[A-F0-9]{16}\b',old.replace(group,'')))
for p in chap.glob('*.snbt'):
    if p not in paths:seen.update(re.findall(r'\b[A-F0-9]{16}\b',p.read_text('utf8')))
assert group not in seen
seen.add(group)
pending={}
for p,c in paths.items():
    prior=set()
    for a in c['quests']:
        assert set(a.get('dependencies',[]))<=prior
        prior.add(a['id'])
    raw=json.dumps(c,ensure_ascii=False,indent=2)+'\n'
    for v in re.findall(r'"id": "([A-F0-9]{16})"',raw):
        assert v not in seen,v
        seen.add(v)
    (dest/p.name).write_bytes(raw.encode())
    if p.exists():
        assert p.read_text('utf8')==raw, 'Local file differs: '+str(p)
    else:pending[p]=raw
for a,b in zip(['&b&l世界观','&e提升之路','&f世界地图','&f挑战目录','&f休闲分类','&b&lRouchNao · 生活与魔导'],['&b城镇 · 人物与生活','&e流派 · 装备与法术','&3远征 · 地区索引','&c试炼 · 首领与迷宫','&a典藏 · 饮食与博物','&b研习 · 生态与魔导']):
    new=new.replace('"'+a+'"','"'+b+'"')
if old!=new:pending[groups]=new
legacy=chap/'tnc_play_00_main.snbt'
before=legacy.read_text('utf8')
after=before.replace('&6&l主线 · 找到天空岛','&7城镇旧录 · 置办与安家').replace('沿天空岛邀请与传送阵上岛。你的旅程从这里开始。','新旅程从酒馆开始。先读「启程 · 冒险手记」，人物线跟随个人剧情指引。').replace('找到天空岛','抵达天空岛')
if before!=after:pending[legacy]=after
if '--stage' in sys.argv:
    stage=base.parents[1]/'build/tmp/omcheck/quests'
    (stage/'chapters').mkdir(parents=True,exist_ok=True)
    for p in [groups,*chap.glob('*.snbt'),*paths]:
        t=stage/p.relative_to(q)
        t.write_bytes(pending[p].encode() if p in pending else p.read_bytes())
print('chapters',len(paths),'nodes',sum(len(c['quests'])for c in paths.values()),'pending',len(pending))
if '--apply' in sys.argv and pending:
    import subprocess
    check=subprocess.check_output(['powershell','-NoProfile','-Command',r"""$ErrorActionPreference='Stop'; (Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'").CommandLine | Where-Object {$_ -match '--gameDir|forgeclient'} | Measure-Object | Select-Object -ExpandProperty Count"""])
    assert int(check.strip())==0,'Game running'
    assert groups.read_text(encoding='utf-8-sig')==old
    backup=g/'backups/tnc-team'/('travel-'+datetime.datetime.now().strftime('%Y%m%d%H%M%S'))
    backup.mkdir(parents=True)
    assert legacy.read_text('utf8')==before
    for f in (legacy,groups):shutil.copy2(f,backup/f.name)
    for p,s in pending.items():
        tmp=p.with_suffix('.tmp-'+uid(s))
        with tmp.open('xb') as f:f.write(s.encode())
        if p in (groups,legacy):os.replace(tmp,p)
        else:tmp.rename(p)
        assert p.read_bytes()==s.encode()
    print('installed',backup)

