from pathlib import Path
import zipfile,json,hashlib,sys
base=Path(__file__).resolve().parent
res=base/'src/main/resources'
art=res/'assets/tnc'
ids=[s.split('.')[-1] for s in json.loads((art/'lang/zh_cn.json').read_text('utf8')) if s.startswith('block.tnc.wild_')]
assert len(ids)==27
for k in ids:
 variants=json.loads((art/f'blockstates/{k}.json').read_text())['variants']
 assert len(variants) in (4,16)
 assert len({v['model'] for v in variants.values()})==4
 for model in set(v['model'] for v in variants.values())|{'tnc:item/'+k}:
  desc=json.loads((art/('models/'+model[4:]+'.json')).read_text())
  assert (art/desc['geometry'][4:]).is_file()
  assert (art/('textures/'+desc['textures']['plant'][4:]+'.png')).is_file()
for mesh in (art/'botanical_meshes/wild_encounters').glob('*.json'):
 faces=json.loads(mesh.read_text())
 assert faces and all(len(f['vertices'])==len(f['uv'])==4 for f in faces)
fauna=res/'assets/tncwonders'
models=sorted((fauna/'models/block/fauna').glob('*.json'))
assert len(models)==76
for f in models:
 m=json.loads(f.read_text())
 assert m['loader']=='tnc:botanical_mesh'
 mesh=fauna/m['geometry'].split(':')[1]
 assert (fauna/('textures/'+m['textures']['plant'].split(':')[1]+'.png')).is_file()
 faces=json.loads(mesh.read_text())
 assert faces and all(len(x['vertices'])==len(x['uv'])==4 for x in faces)
out=Path(sys.argv[2])
with zipfile.ZipFile(sys.argv[1]) as code,zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
 for n in code.namelist():
  if n.endswith('.class') and 'WonderTests' not in n:z.writestr(n,code.read(n))
 for f in sorted(res.rglob('*')):
  if f.is_file() and f.suffix!='.nbt':z.write(f,f.relative_to(res))
with zipfile.ZipFile(out) as z:
 assert z.testzip() is None
 print(len(z.namelist()),out.stat().st_size,hashlib.sha256(out.read_bytes()).hexdigest())
