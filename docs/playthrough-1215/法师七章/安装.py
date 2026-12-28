from pathlib import Path
import hashlib, json, os, re, tempfile
from PIL import Image
import msvcrt

game = Path('D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions/元素觉醒1.4.3-魔改版-20260915').resolve(strict=True)
chapters = game/'config/ftbquests/quests/chapters'
assets = game/'kubejs/assets/tnc/textures/quest/origin_miracle_review'
plan = json.loads(Path('实装清单.json').read_text('utf8'))
pages={'om_review_mage'+suffix+'.snbt': f'M{i}' for i,suffix in enumerate(['','_expert','_hero','_king','_saint','_god','_legend'],1)}
assert set(plan) == set(pages)
images = re.compile(r'^\timages: \[\{?\r?\n.*?^\t\}?\]\r?\n', re.M|re.S)
visual = re.compile(r'^(\t{3})(x|y|size|icon): [^\r\n]+', re.M)
quest = re.compile(r'^\t\t\{\r?\n.*?^\t\t\}', re.M|re.S)
def digest(raw):
    return hashlib.sha256(raw).hexdigest()
def files_at(root, pattern):
    return {str(p.relative_to(game)):digest(p.read_bytes()) for p in root.rglob(pattern) if p.is_file()}
def logic(s):
    start=s.index('\tquests: [')
    return images.sub('',s[:start])+visual.sub('',s[start:])
before_chapters=files_at(chapters,'*.snbt')
before_progress={}
for world in (game/'saves').iterdir():
    if world.is_dir():
        before_progress.update(files_at(world/'ftbquests','*'))
        for parent in ('ftbteams','serverconfig'):
            before_progress.update(files_at(world/parent,'*ftb*.snbt'))
writes={}
chapter_audit={}
for name,page in pages.items():
    path=chapters/name
    source=path.read_bytes()
    settings=plan[name]
    assert digest(source)==settings['before'], name
    s=source.decode('utf8')
    newline='\r\n' if '\r\n' in s else '\n'
    start=s.index('\tquests: [')
    src_head=s[:start]
    oldimages=images.findall(src_head)
    assert len(oldimages)==1, name
    old_refs=re.findall(r'image: "([^"]+)"',oldimages[0])
    assert old_refs==[f'tnc:textures/quest/origin_miracle_review/{page.lower()}.png'],name
    texture=assets/(page.lower()+'.png')
    assert texture.exists(),texture
    header=images.sub('',src_head)
    idx=header.index('\torder_index:') if '\torder_index:' in header else header.index('\tquest_links:')
    visual_image=f'''\timages: [
\t\t{{
\t\t\tclick: ""
\t\t\tcorner: false
\t\t\tdev: false
\t\t\theight: 15.75d
\t\t\timage: "tnc:textures/quest/origin_miracle_review/{texture.name}"
\t\t\torder: 0
\t\t\trotation: 0.0d
\t\t\twidth: 28.0d
\t\t\tx: 0.0d
\t\t\ty: 0.0d
\t\t}}
\t]
'''.replace('\n',newline)
    header=header[:idx]+visual_image+header[idx:]
    seen=set()
    def move(m):
        q=m.group()
        ident=re.search(r'^\t{3}id: "([0-9A-F]{16})"',q,re.M)[1]
        assert ident not in seen and ident in settings['quests']
        seen.add(ident)
        pos=settings['quests'][ident]
        log=[]
        def change(v):
            k=v[2]
            log.append(k)
            if k=='icon':return f'\t\t\ticon: "{pos[k]}"'
            return f'\t\t\t{k}: {float(pos[k])}d'
        q=visual.sub(change,q)
        assert sorted(log)==['icon','size','x','y'],(name, ident,log)
        return q
    updated=header+quest.sub(move,s[start:])
    assert seen==set(settings['quests'])
    assert logic(updated)==logic(s),name
    png=Path(page+'透明装饰.png')
    with Image.open(png) as im:
        assert im.mode=='RGBA' and im.size==(1920,1080)
        for p in settings['quests'].values():
            coord=(round(960+p['x']*80),round(540+p['y']*80))
            assert im.getpixel(coord)[3]==0,(name,coord)
            # Compare native quest center with compensated chapter texture sample.
            for zoom in (4,9,16,28):
                button=1.5*zoom
                pitch=button+.25*zoom
                tx=(coord[0]/1920-.5)*28*button
                ty=(coord[1]/1080-.5)*15.75*button
                assert abs(tx-p['x']*pitch)<1e-8 and abs(ty-p['y']*pitch)<1e-8
    writes[texture]=png.read_bytes()
    writes[path]=updated.encode('utf8')
    chapter_audit[name]={'tasks':len(seen),'logic_unchanged':True,'after':digest(writes[path])}
assert len(writes)==14
icon_names={'wind_wand_3_icon.png','dark_wand_4_icon.png'}
for name in sorted(icon_names):
    raw=(Path(name)).read_bytes()
    with Image.open(Path(name)) as im:
        assert im.mode=='RGBA' and im.size==(64,64)
    writes[assets/name]=raw
writes={target:raw for target,raw in writes.items() if not target.exists() or target.read_bytes()!=raw}
with (game/'saves/FTB视觉审阅/session.lock').open('r+b') as world_lock:
    msvcrt.locking(world_lock.fileno(),msvcrt.LK_NBLCK,1)
    staged={}
    try:
        for target,raw in writes.items():
            target.parent.mkdir(parents=True,exist_ok=True)
            with tempfile.NamedTemporaryFile(dir=target.parent,prefix='.ftb-review-',suffix='.tmp',delete=False) as f:
                staged[target]=Path(f.name)
                f.write(raw)
        for target in sorted(staged,key=lambda p:p.suffix!='.png'):
            if target.suffix=='.snbt':
                assert digest(target.read_bytes())==before_chapters[str(target.relative_to(game))]
            os.replace(staged[target],target)
        assert all(p.read_bytes()==content for p,content in writes.items())
    finally:
        for temp in staged.values():
            temp.unlink(missing_ok=True)
after_chapters=files_at(chapters,'*.snbt')
assert set(before_chapters)==set(after_chapters)
changed={Path(p).name for p,sha in after_chapters.items() if sha!=before_chapters[p]}
assert changed<=set(pages),changed
assert all(digest((game/p).read_bytes())==sha for p,sha in before_progress.items())
print(json.dumps({'chapters':chapter_audit,'other_chapters_unchanged':len(before_chapters)-3,'progress_files_unchanged':len(before_progress),'files':[str(x.relative_to(game)) for x in writes]},ensure_ascii=False,indent=2))
