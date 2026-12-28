from contextlib import ExitStack
from pathlib import Path
import hashlib
import json
import msvcrt
import os
import tempfile
from PIL import Image

source = Path(__file__).resolve().parent/'科技初版'
game = Path('D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions/元素觉醒1.4.3-魔改版-20260915').resolve(strict=True)
chapters = game/'config/ftbquests/quests/chapters'
textures = game/'kubejs/assets/tnc/textures/quest/origin_miracle_review'
manifest = json.loads((source/'科技实装清单.json').read_text('utf8'))
def sha(raw):
    return hashlib.sha256(raw).hexdigest()
def stage_replace(target, raw):
    with tempfile.NamedTemporaryFile(dir=target.parent, prefix='.route-', suffix='.tmp', delete=False) as stream:
        name=Path(stream.name)
        stream.write(raw)
    try:
        os.replace(name,target)
    finally:
        name.unlink(missing_ok=True)
with ExitStack() as stack:
    paths=list((game/'saves').glob('*/session.lock'))
    assert paths
    for path in paths:
        lock=stack.enter_context(path.open('r+b'))
        try:
            msvcrt.locking(lock.fileno(),msvcrt.LK_NBLCK,1)
        except OSError as error:
            raise RuntimeError(f'世界仍在使用：{path.parent.name}') from error
    before={p:sha(p.read_bytes()) for p in chapters.glob('*.snbt')}
    progress={q:sha(q.read_bytes()) for q in (game/'saves').glob('*/ftbquests/*.snbt')}
    writes={}
    for i,(name,spec) in enumerate(manifest.items(),1):
        current=chapters/name
        assert before.get(current)==spec['before'],name
        image=source/(spec['key']+'游戏.png')
        with Image.open(image) as art:
            assert art.size==(1920,1080)
            art.verify()
        destination=textures/spec['image']
        assert spec['image'].endswith(destination.name)
        writes[destination]=image.read_bytes()
        writes[current]=(source/name).read_bytes()
    rollback={target:target.read_bytes() if target.exists() else None for target in writes}
    committed=[]
    try:
        for target in sorted(writes,key=lambda path:path.suffix!='.png'):
            stage_replace(target,writes[target])
            committed.append(target)
        assert all(p.read_bytes()==raw for p,raw in writes.items())
        assert all(sha(p.read_bytes())==h for p,h in before.items() if p not in writes)
        assert all(sha(p.read_bytes())==h for p,h in progress.items())
    except Exception:
        for target in reversed(committed):
            original=rollback[target]
            if original is None:
                target.unlink(missing_ok=True)
            else:
                stage_replace(target,original)
        raise
    result={'chapter_files':list(manifest),'texture_files':[p.name for p in writes if p.suffix=='.png'],
            'other_chapters_verified':sum(p not in writes for p in before),'progress_files_verified':len(progress)}
    (source/'安装结果.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),'utf8')
    print(json.dumps(result,ensure_ascii=False,indent=2))
