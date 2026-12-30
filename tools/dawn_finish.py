from pathlib import Path as P
import sys,json,zipfile,re,base64,math,random,fitz,shutil,io,hashlib,os
from PIL import Image
g=P(sys.argv[1]);q=g/'config/ftbquests/quests/chapters';o=P('questbook/dawn');z=zipfile.ZipFile(g/'mods/tnc-1.0.0.jar')
import nbtlib as nb
def read(path):
 s=path.read_text('utf8')
 return nb.parse_nbt(re.sub(r'(?<=[}\]"ebdLf0-9])\n(?=\s*[^}\]\s])',',\n',s))

stage=P('build/dawn-corrected')
res=stage/'kubejs/assets/tnc'
tex=res/'textures/item/dawn'
models=res/'models/item'
bg=res/'textures/quest/paths'
chap=stage/'config/ftbquests/quests/chapters'
for p in (tex,models,bg,chap):p.mkdir(exist_ok=True,parents=True)
art={p.stem:p.read_bytes()for d in (o/'inventory',o/'mage/art')for p in d.glob('*.png')if not p.name.startswith('preview')}
assert len(art) in (52,72)
flat=set(art)
for p in (o/'tech/assets/tnc/textures/item/aurum').glob('*.png'):
 if p.stem not in ('commission_board','magic_garden_book') and 'assets/tnc/models/item/'+p.stem+'.json'in z.namelist():art.setdefault(p.stem,p.read_bytes())
preview,items,_=json.JSONDecoder().raw_decode((o/'four/index.html').read_text('utf8').split('const [pages,items,bio]=')[1])[0]
def iconfrom(k,key):
 if key in items and type(items[key][3])==str:art.setdefault(k,base64.b64decode(items[key][3]))
for k in 'mana_sawmill hand_mill blood_font night_ward spring_idol trial_chime wax_press heat_rack mana_crock mana_pulp_press vine_rail root_vat mana_thread'.split():iconfrom(k,k)
for k,key in zip('hand_mill blood_font night_ward spring_idol trial_chime wax_press heat_rack root_vat'.split(),'mill blood lamp idol chime presswax kiln vat'.split()):iconfrom(k,key)
for k in ('dark_giant_spawn_egg','wind_warden_spawn_egg'):
 (models/(k+'.json')).write_text('{"parent":"minecraft:item/template_spawn_egg"}','utf8')
for k,blob in art.items():
 path='assets/tnc/models/item/'+k+'.json'
 assert path in z.namelist(),k
 base=json.loads(z.read(path))
 uri='tnc:item/dawn/'+k
 gui={'parent':'minecraft:item/generated','textures':{'layer0':uri}}
 model=gui
 if k not in flat:
  if 'loader' in base:continue
  (models/'dawn_held').mkdir(exist_ok=True)
  (models/'dawn_held'/(k+'.json')).write_bytes(z.read(path))
  model=dict(loader='forge:separate_transforms',textures=dict(particle=uri),base=dict(parent='tnc:item/dawn_held/'+k),perspectives=dict(gui=gui))
 (models/(k+'.json')).write_text(json.dumps(model,indent=2),'utf8')
 (tex/(k+'.png')).write_bytes(blob)
 im=Image.open(io.BytesIO(blob));assert im.width==im.height and im.width in [16,32,64,128,256] and im.getbbox(),k
print('inventory',len(list(tex.glob('*.png'))))
def img(name,w,h):
 return nb.Compound(image=nb.String('tnc:textures/quest/paths/'+name+'.png'),height=nb.Double(h*7/6),width=nb.Double(w*7/6),x=nb.Double(0),y=nb.Double(0),rotation=nb.Double(0))
def save(path,d):
 name=path.name
 before=read(path)
 old={t['id']:t for t in before['quests']}
 assert d['id']==before['id']
 for t in d['quests']:
  if t['id'] in old:
   orig=old.pop(t['id'])
   for key in ['tasks','rewards','dependencies']:
    assert orig.get(key)==t.get(key) or ('welcome'in name and key=='dependencies'),(name,t['title'],key)
  icon=t.get('icon','')
  if isinstance(icon,dict):icon=icon['id']
  assert not icon.endswith('.png'),icon
  if icon.startswith('tnc:'):assert 'assets/tnc/models/item/'+icon[4:]+'.json'in z.namelist(),icon
 assert not old
 out=chap/name;out.write_text('\n'.join(l.rstrip()for l in d.snbt(indent=2).splitlines())+'\n','utf8')
 assert nb.parse_nbt(out.read_text('utf8'))==d
def pos(t,x,y,r):
 t.update(x=nb.Double(round(x,5)),y=nb.Double(round(y,5)),size=nb.Double(r))
def edge(page,a,b,col,major=False):
 x,y=a;u,v=b
 length=math.hypot(u-x,v-y)
 dx=(u-x)/length;dy=(v-y)/length
 gap=28 if major else 24
 p=x+dx*gap,y+dy*gap
 x2,y2=u-dx*gap,v-dy*gap
 page.draw_line(p,(x2,y2),color=col,width=2.6 if major else 1.5,dashes='[6 3] 0' if major else '[2 4] 0')
 if major or abs(dy)>.01:
  page.draw_polyline([(x2-dx*7-dy*5,y2-dy*7+dx*5),(x2,y2),(x2-dx*7+dy*5,y2-dy*7-dx*5)],width=2,color=col)
def export(doc,page,name,scale,alpha=False):
 page.get_pixmap(matrix=fitz.Matrix(scale,scale),alpha=alpha).save(str(bg/(name+'.png')))
 doc.close()
S=48
for name in ['om_review_welcome','om_mage_atlas']:
 path=q/(name+'.snbt');d=read(path);new=read(o/path.name)
 by={t['id']:t for t in d['quests']}
 if name.endswith('welcome'):
  for t in new['quests']:
   if t['title'] in ('酒馆里的委托','整理行囊','个人资料 · J','帽子与衣服'):
    assert not t.get('dependencies')
    if t['id'] in by:by[t['id']].update(t);by[t['id']].pop('dependencies',None)
    else:d['quests'].append(t)
   if t['title'].startswith('魔法植物'):by[t['id']]['hide_dependency_lines']=nb.Byte(1)
  assert len(d['quests'])==17
 else:
  for j,t in enumerate(d['quests'][:7]):t['icon']=nb.String('tnc:mana_crystal_'+str(j+1))
 save(path,d)
for path in q.glob('om_review_mage*.snbt'):
 d=read(path);n=d['quests'];name=path.stem
 scale=1 if len(d['images'])>1 and 'paths/' in d['images'][-1]['image'] else 6/7
 doc=fitz.open();w,h=24,13.5;page=doc.new_page(width=w*S,height=h*S)
 loc={}
 for t in n:
  k=t.get('icon','')
  if type(k)==nb.String and k.endswith('.png'):
   b=P(k).stem
   t['icon']=nb.String('tnc:'+('mana_crystal_'+str(int(b[-1])+1) if b.startswith('seal') else b))
  x=float(t['x'])*scale;y=float(t['y'])*scale
  r=round(float(t.get('size',1))*(.93 if scale!=1 else 1),3)
  pos(t,x,y,r);t['hide_dependency_lines']=nb.Byte(1)
  assert abs(x)+r/2<w/2 and abs(y)+r/2<h/2
  loc[t['id']]=((x+w/2)*S,(y+h/2)*S)
 for t in n:
  for dep in t.get('dependencies',[]):
   if dep in loc:edge(page,loc[dep],loc[t['id']],(1,.8,.46) if t['size']>1.3 else (.52,.89,.91),t['size']>1.3)
 export(doc,page,name,1.5,True)
 d['images']=nb.List([d['images'][0],img(name,w,h)])
 save(path,d)
# Each column runs outwards from the main row. Layout tracks never change quest gates.
layouts={
'hearth':(list(range(9)),[[9,10,11],[12,13],[14,15],[16,17],[18],[19,20],[21],[22,23],[24]],[[25,26],[27,28],[29,30],[31,32],[33,34],[35],[36,37],[38],[39]]),
'rootworks':([2,3,4,7,14,15,20,21,22,47,51,55],
[[1,0],[10,11,12],[5,6],[8,9],[13,16],[17,18,19],[23,24,25,26],[27,28],[41,42,43,44],[45,46],[50,57],[58,59]],
[[29,30,31,32],[34,35,36],[37,38,33],[39,40],[],[],[60],[61,62,63],[],[48,49],[52,53,54],[56]]),
'pasture':([0,1,4,6,7,9,12,15,16,40,45],
[[2,3],[5],[17,18,19],[8,10,11],[13,14],[20,21],[23,53,24],[22,48],[25,49,50],[41,42],[43,44]],
[[26,27,28],[29,30,31],[32,33,34],[35,36,37],[38,39],[],[51,52],[],[47],[],[46]]),
'realm':([0,1,4,5,8,12,13,18,23,26,28,30,33],
[[52],[2,3],[54,55],[6,7],[9,10,11],[14,15],[16,17],[19,20],[21,22],[24,25,27],[29],[31,56],[32,57,58]],
[[50,51,53],[36,37],[38,39],[40,41],[42,43],[44,45,46],[47],[34,35],[48,49],[59,60,61],[],[],[]])}
for idx,(key,(main,top,bottom))in enumerate(layouts.items()):
 path=q/('om_'+key+'.snbt');d=read(path);n=d['quests']
 assert sorted(main+sum(top+bottom,[]))==list(range(len(n))),key
 dx=2.32 if idx else 2.55;dy=1.88
 up=max(map(len,top));down=max(map(len,bottom))
 w=dx*len(main)+.3;h=(up+down+1)*dy+.45
 doc=fitz.open();W=w*S;H=h*S;page=doc.new_page(width=W,height=H)
 tint=[(.39,.205,.115),(.055,.285,.254),(.27,.17,.345),(.14,.20,.39)][idx]
 rng=random.Random(102+idx)
 for l in range(130):
  v=l/130
  col=tuple(.044+.04*i+c*(1-abs(v-.47)*1.8)**1.6 for i,c in enumerate(tint))
  page.draw_rect((0,v*H,W,(l+1)*H/130+1),fill=col,color=None)
 for j in range(850):
  x=rng.random()*W;y=rng.random()*H
  page.draw_circle((x,y),rng.uniform(.18,.93),fill=(1,.84,.63),color=None,fill_opacity=rng.uniform(.14,.7))
 for level in range(3):
  pts=[(0,H)]+[(j*W/100,H*(.77+.058*level+.035*math.sin(j*.29+level)+rng.random()*.08)) for j in range(101)]+[(W,H)]
  page.draw_polyline(pts,fill=(.035,.044,.094),color=None,fill_opacity=.45)
 gold=(1,.78,.4)
 for l in [5,8]:page.draw_rect((l,l,W-l,H-l),color=gold,width=.6,stroke_opacity=.5)
 for x in (16,W-16):
  for y in (16,H-16):page.draw_polyline([(x-4,y),(x,y+7),(x+4,y),(x,y-7)],color=None,fill=gold)
 coords={}
 for j,k in enumerate(main):
  for r,u in [(0,k)]+[(-a-1,t)for a,t in enumerate(top[j])]+[(a+1,t)for a,t in enumerate(bottom[j])]:
   x=(j-(len(main)-1)/2)*dx;y=(r+(up-down)/2)*dy-.18
   coords[u]=((w/2+x)*S,(h/2+y)*S)
   pos(n[u],x,y,1.32 if r==0 else 1.13)
   n[u]['shape']=nb.String('square')
   n[u]['hide_dependency_lines']=nb.Byte(1)
 for j,k in enumerate(main):
  if j:edge(page,coords[main[j-1]],coords[k],gold,True)
  for col in [top[j],bottom[j]]:
   for a,b in zip([k]+col,col):
    x,y=coords[a];u,v=coords[b]
    if v<y:y,v=v,y
    page.draw_line((x,y+38),(u,v-23),color=(.87,.8,.67),width=1.4,dashes='[2 3] 0')
 for j,t in enumerate(n):
  x,y=coords[j]
  assert 34<x<W-34 and 32<y<H-41
  text=str(t['title']);sz=min(13.6,(dx*S-8)/len(text))
  if j in main:
   page.draw_rect((x-28,y-28,x+28,y+28),width=1.6,color=gold)
   for a in (-1,1):
    for b in (-1,1):page.draw_circle((x+28*a,y+28*b),1.8,fill=gold,color=None)
  for delta,c in [(1.2,(.02,.02,.04)),(0,gold if j in main else (1,.95,.85))]:
   page.insert_text((x-len(text)*sz/2,y+40+delta),text,fontname='china-s',fontsize=sz,color=c)
 export(doc,page,path.stem,1.25)
 d['images']=nb.List([img(path.stem,w,h)])
 d['default_hide_dependency_lines']=nb.Byte(1)
 save(path,d)
 print(key,len(coords))
for f in models.glob('*.json'):
 v=json.loads(f.read_text('utf8'))
 if v.get('parent')=='minecraft:item/template_spawn_egg':continue
 gui=v.get('perspectives',{}).get('gui',v)
 layer=gui['textures']['layer0']
 assert layer.startswith('tnc:item/dawn/') and (tex/(layer.split('/')[-1]+'.png')).is_file()
 if 'base'in v:assert (res/('models/'+v['base']['parent'][4:]+'.json')).is_file()
for f in chap.glob('*.snbt'):
 d=nb.parse_nbt(f.read_text('utf8'))
 if not f.stem in ('om_mage_atlas','om_review_welcome'):
  for t in d['quests']:
   for a,b in [('x','width'),('y','height')]:
    assert abs(float(t[a]))*7/6+float(t['size'])/2<float(d['images'][0][b])/2,(f,t['title'])
print('resolved',len(list(chap.glob('*.snbt'))),'chapters')
if '--install' in sys.argv:
 for f in stage.rglob('*'):
  if not f.is_file():continue
  r=f.relative_to(stage)
  for dst in (g/r,(P('modpack')/g.name/r if r.parts[0]=='kubejs' else o/f.name)):
   dst.parent.mkdir(parents=True,exist_ok=True)
   shutil.copyfile(f,dst)
   assert dst.read_bytes()==f.read_bytes()
 print('verified',sum(p.is_file() for p in stage.rglob('*')))
