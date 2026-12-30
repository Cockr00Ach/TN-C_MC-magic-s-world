from pathlib import Path as P
src=P('tools/dawn_finish.py').read_text('utf8')
exec(src.split('art={')[0].replace('dawn-corrected','dawn-wide'))
exec(src[src.index('def img('):src.index('for name in [')])
exec(src[src.index('layouts='):src.index('for idx,(key')])
import numpy as np
from scipy.ndimage import zoom
ret=[f for f in q.glob('*.snbt') if f.stem in '3061DAB8FCCB715B 500552A3129FF14C tnc_field_01_expeditions tnc_preserved_02_botany tnc_preserved_03_pasture tnc_preserved_04_workshop tnc_sky_academy tnc_magic_progression tnc_alchemy tnc_deep_arcana tnc_field_04_workshop'.split() or f.stem in '1325F0684FE975ED 2168A1F561C76718 3A49366CC2EE2DA6 5F6818AC32FDA88C 6DAA3041BE0CA8A9'.split() or f.stem.startswith('om_review_workshop') or ('544E434755494445' in f.read_text('utf8') and f.stem!='tnc_equipment' and read(f).get('group')=='544E434755494445')]
print([f.stem for f in ret])
ids={i:f.name for f in ret for i in re.findall(r'\bid:\s*"([A-F0-9]{16})"',f.read_text('utf8'))}
for f in q.glob('*.snbt'):
 if f not in ret:
  hit=set(re.findall(r'[A-F0-9]{16}',f.read_text('utf8')))&ids.keys()
  if hit: raise ValueError(f.name,len(hit),set(ids[i]for i in hit))
print(len(ids))
assert len(ret) in (34,0)
def source(path):
 d=read(path);a=d['quests'];b=read(P('build/dawn-corrected/config/ftbquests/quests/chapters')/path.name)['quests']
 assert [t['id'] for t in a]==[t['id'] for t in b]
 for t,u in zip(a,b):
  for k in ('x','y','size'):t[k]=u[k]
 return d,a
def check(n):
 for j,t in enumerate(n):
  for u in n[:j]:
   if max(abs(t[k]-u[k])for k in ('x','y')) < (t['size']+u['size'])*.5: raise ValueError(t['title'],u['title'])
for path in q.glob('om_review_mage*.snbt'):
 d,n=source(path);name=path.stem
 a=next(i for i,t in enumerate(n)if '协会' in t['title'] and ('登记'in t['title'] or '授衔'in t['title']))
 n[a]['icon']=nb.String('tnc:adventure_handbook')
 extra=[]
 if name=='om_review_mage':
  center=3
  extra=[(2,21),(31,21),(6,21)]
  changes={2:(6.3,-4.25),6:(2.45,-5),31:(5,-1.75),21:(2.45,-1.75)}
 else:
  center=a+1
  changes={a-3:(-1.57,0),a:(2.9,-3.2),a-1:(6,-4.7),a-2:(9.3,-4.7),center+1:(5.8,0),center+2:(9,0)}
  if '研习'in n[center]['title']:n[center]['icon']=nb.String('tnc:water_wand_2' if 'hero'in name else 'tnc:fire_wand_3')
 changes[center]=(0,0)
 assert 'wand_' in str(n[center]['icon'])
 fac=1.43;w,h=24*fac,13.5*fac
 doc=fitz.open();page=doc.new_page(width=w*S,height=h*S)
 loc={}
 for i,t in enumerate(n):
  x,y=changes.get(i,(t['x'],t['y']))
  pos(t,x*fac,y*fac,1.91 if i==center else 1.13)
  loc[t['id']]=((w/2+t['x'])*S,(h/2+t['y'])*S)
 check(n)
 for i,t in enumerate(n):
  for dep in list(t.get('dependencies',[]))+[n[j]['id']for j,k in extra if k==i]:
   if dep in loc:
    u,v=loc[dep];x,y=loc[t['id']];dist=math.hypot(x-u,y-v)
    r=19 if i==center else 2
    edge(page,(u,v),(x+(u-x)*r/dist,y+(v-y)*r/dist),(1,.79,.43)if i==center else (.54,.89,.92),i==center)
 export(doc,page,name,1.22,True)
 base=d['images'][0];base.update(width=nb.Double(w*7/6),height=nb.Double(h*7/6))
 d['images']=nb.List([base,img(name,w,h)])
 save(path,d)
 print(name,n[center]['title'],n[center]['icon'])
for idx,(key,(main,top,bottom))in enumerate(layouts.items()):
 path=q/('om_'+key+'.snbt');d,n=source(path)
 dx=3.04;dy=2.68
 up=max(map(len,top));down=max(map(len,bottom))
 w=dx*(len(main)-1)+4.6;h=(up+down)*dy+4.3
 W,H=int(w*S),int(h*S)
 doc=fitz.open();page=doc.new_page(width=W,height=H)
 rng=np.random.default_rng(idx+77)
 y,x=np.mgrid[:H,:W];x=x/W;y=y/H
 def noise(a,b):
  return zoom(rng.normal(size=(a,b)),(H/a,W/b),order=1)
 fog=sum(noise(5*2**i,6*2**i)*.58**i for i in range(7))
 band=.25+.24*np.sin(x*5+idx)+.09*noise(5,6)
 f=np.clip(.55+fog*.24,0,1.4)**2*np.exp(-((y-band)/.24)**2)
 f+=.42*np.clip(.5-fog*.2,0,1.3)**2*np.exp(-((y-.82+.13*np.sin(x*7))/.18)**2)
 tint=[(182,69,24),(16,146,121),(118,67,156),(44,95,196)][idx]
 rgb=np.clip([12,10,21]+f[:,:,None]*tint+np.maximum(f[:,:,None]-.7,0)*[45,54,46]+rng.random((H,W,1))*4,0,255).astype('uint8')
 for i,j in zip(rng.integers(0,H,1200),rng.integers(0,W,1200)):rgb[i,j]=rng.uniform(.2,.9)*np.array([252,219,179])
 buf=io.BytesIO();Image.fromarray(rgb).save(buf,'PNG');page.insert_image(page.rect,stream=buf.getvalue())
 coords={}
 for j,k in enumerate(main):
  for r,u in [(0,k)]+[(-a-1,t)for a,t in enumerate(top[j])]+[(a+1,t)for a,t in enumerate(bottom[j])]:
   X=(j-(len(main)-1)/2)*dx;Y=(r+(up-down)/2)*dy
   coords[u]=((w/2+X)*S,(h/2+Y)*S)
   pos(n[u],X,Y,1.53 if not r else 1.36)
   n[u]['shape']=nb.String('rsquare')
   n[u]['hide_dependency_lines']=nb.Byte(1)
 def track(a,b):
  X,Y=coords[a];U,V=coords[b];D=math.hypot(U-X,V-Y);vx=(U-X)/D;vy=(V-Y)/D
  page.draw_line((X,Y),(U,V),color=(.61,.52,.51),width=13,stroke_opacity=.51)
  for l in range(30,int(D)-25,10):
   i=X+l*vx;j=Y+l*vy
   page.draw_polyline([(i-3*vx-6*vy,j-3*vy+6*vx),(i+2*vx,j+2*vy),(i-3*vx+6*vy,j-3*vy-6*vx)],width=1.35,color=(.19,.15,.18))
 for j,k in enumerate(main):
  if j:track(main[j-1],k)
  for branch in (top[j],bottom[j]):
   for a,b in zip([k]+branch,branch):track(a,b)
 check(n);assert len(coords)==len(n)
 export(doc,page,path.stem,1)
 d['images']=nb.List([img(path.stem,w,h)])
 save(path,d)
 print(key,len(n))

for path in chap.glob('*.snbt'):
 d=read(path)
 for t in d['quests']:
  for k,m in [('x','width'),('y','height')]:
   assert abs(t[k])*7/6+t['size']/2<d['images'][0][m]/2
for path in stage.rglob('*'):
 if not path.is_file():continue
 r=path.relative_to(stage)
 dest=P('modpack')/g.name/r if r.parts[0]=='kubejs' else o/path.name
 dest.parent.mkdir(exist_ok=True,parents=True)
 shutil.copyfile(path,dest)
if ret:(o/'retired-wide.txt').write_text('\n'.join(f.name for f in ret),'utf8')
if '--install'in sys.argv:
 import subprocess
 assert subprocess.run(['powershell','-NoProfile','-Command','if(Get-Process java* -ErrorAction SilentlyContinue){exit 1}']).returncode==0
 archive=g/'disabled-ftb-wide'
 archive.mkdir(exist_ok=True)
 assert all(not (archive/f.name).exists() for f in ret)
 for f in ret:f.rename(archive/f.name)
 for path in stage.rglob('*'):
  if path.is_file():
   dest=g/path.relative_to(stage)
   shutil.copyfile(path,dest)
   assert path.read_bytes()==dest.read_bytes()
 print('verified',len(ret),len(list(chap.glob('*.snbt'))))

