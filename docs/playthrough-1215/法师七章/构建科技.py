from pathlib import Path
import hashlib,json,re,nbtlib
from xml.etree import ElementTree
exec(Path('绘制.py').read_text('utf8').split('snapshot={}')[0])
out=Path('科技初版');out.mkdir(exist_ok=True)
route_data=json.loads(Path('魔力科技路线.json').read_text('utf8'))
def parse(text):
 lines=[v.rstrip() for v in text.splitlines() if v.strip()]
 for i in range(len(lines)-1):
  if not lines[i].endswith(('{','[',',')) and lines[i+1].lstrip()[0] not in ']}':
   lines[i]+=','
 return nbtlib.parse_nbt('\n'.join(lines))
def ident(s):
 return '0'+hashlib.sha256(('tnc-om-technology-v1:'+s).encode()).hexdigest()[:15].upper()
B=nbtlib
def position(q,x,y,size):
 for k,v in zip(('x','y','size'),((x-960)/80,(y-540)/80,size)):q[k]=B.Double(v)
def item_icon(q):
 icon=q.get('icon','minecraft:book')
 return str(icon['id'] if isinstance(icon,B.Compound) else icon)
def trace(a,b,t):
 x,y=a;u,v=b
 d=f'M{x} {y} C{(x+u)*.5} {y} {(x+u)*.5} {v} {u} {v}'
 c=gold if t=='金' else light
 return line(d,c,2,.75,'stroke-dasharray="5 9"' if t=='青' else '')+line(d,ivory,3,.72,'stroke-dasharray="1 54" stroke-linecap="round"')
def tile(x,y,w,h):
 return f'<rect x="{x-w/2}" y="{y-h/2}" width="{w}" height="{h}" rx="12" fill="#0c1c32" fill-opacity=".5" stroke="{light}" stroke-width="1" stroke-opacity=".55"/>'
base_sprite=sprite
def sprite(t,x,y,w):
 aliases={'tnc:forge_mana_injector':'tnc:block/forge_injector_front','tnc:forge_firebrick':'tnc:block/forge_firebrick'}
 if t in aliases:
  return f'<image x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" href="{data(tex(aliases[t]))}" style="image-rendering:pixelated"/>'
 return base_sprite(t,x,y,w)
manifest={}
occupied=set()
for f in chapters.glob('*.snbt'):
 occupied.update(re.findall(r'\bid:\s*"([0-9A-Fa-f]{16})"',f.read_text('utf-8-sig')))
# Item models are checked in the actually installed pack.
with zipfile.ZipFile(G/'mods/tnc-1.0.0.jar') as installed:
 models=set(installed.namelist())
for i,(key,p) in enumerate(route_data.items()):
 light,mid,deep=[('#ade0a0','#26534e','#163143'),('#9de3ff','#2b5074','#10203c'),('#f0bb9a','#5e435a','#1e243b'),('#a5deff','#3b4f77','#161d36')][i]
 name=p['stem']+'.snbt'
 file=chapters/name
 raw=file.read_bytes() if file.exists() else None
 new_file=key=='T4'
 assert new_file==(raw is None)
 if raw:
  qpage=parse(raw.decode('utf-8-sig'))
  baseline=qpage.snbt()
 else:
  qpage=B.Compound({'filename':B.String(p['stem']),'group':B.String('0A48B151D1EC2098'),'icon':B.String('tnc:sky_mana_launch_ring'),'id':B.String(ident(key)),'order_index':B.Int(3),'title':B.String('&b&l'+p['title']),'quests':B.List[B.Compound]()})
  assert str(qpage['id']) not in occupied
 native=qpage['quests']
 assert len(native)==len(p['positions'])
 ground=[];above=[];spots={};sizes=[]
 for j,(n,(x,y)) in enumerate(zip(native,p['positions'])):
  size=1.72 if j==3 else 1.1
  spot=(x,y)
  spots[j]=spot;sizes.append((spot,size,item_icon(n)))
  position(n,x,y,size)
 for slot,item,count,title,desc,x,y,*refs in p['add']:
  assert f'assets/tnc/models/item/{item.split(":")[1]}.json' in models
  key_id=ident(key+'/'+slot+'/quest')
  task_id=ident(key+'/'+slot+'/item')
  assert not ({key_id,task_id}&occupied)
  occupied.update((key_id,task_id))
  task=B.Compound({'id':B.String(task_id),'type':B.String('item'),'item':B.String(item),'count':B.Long(count),'consume_items':B.Byte(0)})
  q=B.Compound({'id':B.String(key_id),'title':B.String(title),'icon':B.String(item),'shape':B.String('hexagon'),'description':B.List[B.String]([desc]),'tasks':B.List[B.Compound]([task])})
  if refs:q['dependencies']=B.List[B.String]([ident(key+'/'+r+'/quest') for r in refs])
  if key=='T4' and slot=='mech':q['dependencies']=B.List[B.String](['0CDCECBF40BF88CC'])
  size=1.7 if slot=='mech' else 1.04
  position(q,x,y,size)
  native.append(q)
  spots[slot]=(x,y);sizes.append(((x,y),size,item))
 graphic='route_'+key.lower()+'.png'
 qpage['images']=B.List[B.Compound]([B.Compound({'click':B.String(''),'image':B.String('tnc:textures/quest/origin_miracle_review/'+graphic),'width':B.Double(28),'height':B.Double(15.75),'x':B.Double(0),'y':B.Double(0),'order':B.Int(0)})])
 export=qpage.snbt(indent=1)
 assert B.parse_nbt(export)==qpage
 if raw:
  unchanged=B.parse_nbt(baseline)
  assert all(v==qpage[k] for k,v in unchanged.items() if k not in ('quests','images'))
  for j,original in enumerate(unchanged['quests']):
   assert {k:v for k,v in original.items() if k not in ('x','y','size')}=={k:v for k,v in native[j].items() if k not in ('x','y','size')}
 (out/name).write_text(export,'utf8')
 manifest[name]={'before':hashlib.sha256(raw).hexdigest() if raw else None,'image':graphic,'key':key,'old':len(p['positions']),'new':len(p['add'])}
 random.seed(826+i)
 bg=scenery()
 for a,b,t in p['routes']:
  ground.append(trace(spots[a],spots[b],t))
 if key=='T2':
  for dy in (-160,0,160):
   for dx in (-160,0,160):ground.append(tile(925+dx,489+dy,152,152))
  for x,y,item in [(765,489,'tnc:star_marrow'),(1085,489,'tnc:star_marrow'),(925,489,'tnc:cycle_sandgrain'),(925,649,'stone_bricks')]:ground.append(sprite(item,x,y,67))
  ground.append(trace((1170,489),spots[3],'金'))
 else:
  center=[(815,482),(925,489),(680,503),(880,486)][i]
  cx,cy=center
  for r in (230,279,292):ground.append(circle(cx,cy,r,light,1.2,.45))
  for a in range(0,360,45):
   x,y=polar(cx,cy,292,a);ground.append(star(x,y,13,ivory))
  if key=='T4':
   for phi in (-16,16):ground.append(f'<ellipse cx="{cx}" cy="{cy}" rx="594" ry="200" transform="rotate({phi} {cx} {cy})" fill="none" stroke="{light}" stroke-opacity=".25"/>')
 holes=[];boxes=[]
 for (x,y),size,icon in sizes:
  h=size*40*6/7+7
  candidate=(x-h,y-h,x+h,y+h)
  assert not any(max(a,candidate[0])<min(c,candidate[2]) and max(b,candidate[1])<min(d,candidate[3]) for a,b,c,d in boxes),key
  boxes.append(candidate)
  holes.append(f'<rect x="{x-h}" y="{y-h}" width="{2*h}" height="{2*h}" rx="6" fill="black"/>')
  ground.append(tile(x,y,2*h+16,2*h+16))
  above.append(circle(x,y,h-3,gold,1.2,1,'#112536')+sprite(icon,x,y,size*56))
 mask='<defs><mask id="slots"><rect width="1920" height="1080" fill="white"/>'+''.join(holes)+'</mask></defs>'
 common=frame()+bg+mask+'<g mask="url(#slots)">'+''.join(ground)+'</g>'
 for suffix,part in [('游戏',''),('预览',''.join(above))]:
  svg=common+part+'</svg>'
  ElementTree.fromstring(svg)
  assert '<text' not in svg
  (out/(key+suffix+'.svg')).write_text(svg,'utf8')
(out/'科技实装清单.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2),'utf8')
