from pathlib import Path
import hashlib
import itertools
import xml.etree.ElementTree as ET
import shutil
import sys
exec(Path('绘制.py').read_text('utf8').split('snapshot={}')[0])
root=Path('初版路线')
root.mkdir(exist_ok=True)
config=json.loads(Path('材料路线.json').read_text('utf8'))
asset_root='tnc:textures/quest/origin_miracle_review/'
fields=re.compile(r'^(\t{3})(x|y|size): [^\r\n]+',re.M)
images=re.compile(r'^\timages: \[\{?\r?\n.*?^\t\}?\]\r?\n',re.M|re.S)
quests_pattern=re.compile(r'^\t\t\{\r?\n.*?^\t\t\}',re.M|re.S)
positions=[
 [(300,315),(680,680),(1490,650),(890,520),(1580,395)],
 [(245,265),(393,337),(1480,718),(890,520),(1608,386)],
 [(890,520),(640,322),(638,650),(1450,715),(1570,388)],
 [(278,270),(685,655),(1449,688),(890,520),(1600,380)],
 [(890,520),(613,342),(1162,355),(1048,680),(1600,389)],
 [(350,215),(655,665),(1430,700),(890,520),(1600,382)],
 [(304,277),(681,697),(1498,734),(890,520),(1580,376)]]
branch_points=[
 [(699,355),(102,516),(185,690),(359,738),(513,820)],
 [(1090,360),(129,487),(343,602),(300,812),(544,780)],
 [(140,296),(275,503),(377,670),(120,807),(304,868)],
 [(133,430),(271,610),(455,688),(331,838),(585,850)],
 [(694,677),(162,319),(181,561),(369,623),(1320,841)],
 [(120,360),(246,449),(389,539),(230,740),(562,814)],
 [(128,438),(295,544),(419,640),(275,788),(525,885)]]
# Static aids retain the actual wand order. Keys are editable independently from item tasks.
slot_rows=[
 [(890,322,'stick',4)],
 [(733,348,'stick',4),(1067,668,'copper_ingot',2)],
 [],
 [(733,345,'feather',6),(1049,340,'stick',4),(1098,631,'copper_ingot',2)],
 [],
 [(742,348,'diamond',3),(1040,328,'ender_pearl',8),(1142,531,'stick',4),(1084,662,'copper_ingot',2)],
 [(699,316,'diamond',4),(902,282,'netherite_ingot',2),(1097,335,'amethyst_shard',10),(1160,529,'stick',4),(1080,667,'copper_ingot',2)]]
Z.append(zipfile.ZipFile(next((G/'mods').glob('kingsandmonsters*.jar'))))
layout_file=Path('初版布局.json')
if not layout_file.exists():
 layout_file.write_text(json.dumps({'原任务位置':positions,'材料任务位置':branch_points,'配方槽':slot_rows},ensure_ascii=False,indent=2),'utf8')
layout_data=json.loads(layout_file.read_text('utf8'))
positions=layout_data['原任务位置']
branch_points=layout_data['材料任务位置']
slot_rows=layout_data['配方槽']
Z.append(zipfile.ZipFile(next((G/'mods').glob('L_Enders_Cataclysm-*.jar'))))
icon_aliases={'ancient_debris':'minecraft:block/ancient_debris_side','minecraft:ancient_debris':'minecraft:block/ancient_debris_side','ec_ad:amber_lamp':'ec_ad:block/amber_lamp','goety:forbidden_scroll':'goety:item/forbidden_scroll','dwarfs_tyranny:mythril_ingot':'dwarfs_tyranny:item/mythril_ingot'}
_legacy_sprite=sprite
def sprite(item,x,y,w):
 if item in icon_aliases and (png:=tex(icon_aliases[item])):
  return f'<image x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" href="{data(png)}" style="image-rendering:pixelated"/>'
 return _legacy_sprite(item,x,y,w)
ids_used=set()
rows_out=[]
report={}
def uid(section,slot,kind):
 token=hashlib.sha256(f'tnc-om-mage-supply-v1:{section}:{slot}:{kind}'.encode()).hexdigest()[:15].upper()
 ident='0'+token
 assert ident not in ids_used
 ids_used.add(ident)
 return ident
def sx(px):return (px-960)/80
def sy(py):return (py-540)/80
def curve(xy,target,col,w=1.65,dashed=False):
 x,y=xy;u,v=target
 d=f'M{x} {y}C{(x+u)/2} {y} {(x+u)/2} {v} {u} {v}'
 return line(d,col,w,.67,'stroke-dasharray="4 9"' if dashed else '')+line(d,'#fff1d0',3,.63,'stroke-dasharray="1 62" stroke-linecap="round"')
for i,suffix in enumerate(suffixes):
 key=f'M{i+1}'
 filename=f'om_review_mage{suffix}.snbt'
 raw=(chapters/filename).read_bytes()
 s=raw.decode('utf8').replace('\r\n','\n')
 original=load('mage'+suffix)
 assert len(original)==5,filename
 idx=s.index('\tquests: [')
 head=s[:idx]
 tail=s[idx:]
 icons=re.findall(r'^\t{3}icon: "([^"]+)"',tail,re.M)
 assert len(icons)==5
 preserved={}
 all_nodes=[]
 quest_ids={r['id'] for r in original}
 def move(m):
  fragment=m[0]
  ident=re.search(r'^\t{3}id: "([0-9A-F]{16})"',fragment,re.M)[1]
  index=next(j for j,n in enumerate(original) if n['id']==ident)
  x,y=positions[i][index]
  size=1.85 if (x,y)==(890,520) else (1.42 if index==4 else 1.12)
  place={'x':sx(x),'y':sy(y),'size':size}
  result=fields.sub(lambda f:f.group(1)+f.group(2)+': '+str(place[f.group(2)])+'d',fragment)
  assert fields.sub('',result)==fields.sub('',fragment)
  preserved[ident]=hashlib.sha256(fields.sub('',fragment).encode()).hexdigest()
  all_nodes.append((ident, x,y,size,icons[index],'原任务',original[index]['title']))
  return result
 tail=quests_pattern.sub(move,tail)
 assert set(preserved)==quest_ids
 added=[]
 by_slot={}
 new_edges=[]
 for j,(slot,item,count,title,desc,*deps) in enumerate(config[key]['items']):
  item_id=uid(key,slot,'quest')
  task_id=uid(key,slot,'item')
  x,y=branch_points[i][j]
  all_nodes.append((item_id,x,y,1.04,item,'材料任务',title))
  requirements=''
  if deps:
   assert len(deps)==1 and deps[0] in by_slot
   req,point=by_slot[deps[0]]
   requirements=f'\n\t\t\tdependencies: ["{req}"]'
   new_edges.append((point,(x,y)))
  by_slot[slot]=(item_id,(x,y))
  added.append(f'''\t\t{{{requirements}
\t\t\tdescription: [{json.dumps(desc,ensure_ascii=False)}]
\t\t\ticon: "{item}"
\t\t\tid: "{item_id}"
\t\t\tshape: "hexagon"
\t\t\tsize: 1.04d
\t\t\ttasks: [{{
\t\t\t\tconsume_items: false
\t\t\t\tcount: {count}L
\t\t\t\tid: "{task_id}"
\t\t\t\titem: "{item}"
\t\t\t\ttype: "item"
\t\t\t}}]
\t\t\ttitle: {json.dumps(title,ensure_ascii=False)}
\t\t\tx: {sx(x)}d
\t\t\ty: {sy(y)}d
\t\t}}''')
 end=tail.index('\n\t]\n')
 tail=tail[:end]+'\n'+'\n'.join(added)+tail[end:]
 ref=asset_root+'route_'+key.lower()+'.png'
 head=images.sub(f'''\timages: [{{
\t\tclick: ""
\t\theight: 15.75d
\t\timage: "{ref}"
\t\torder: 0
\t\trotation: 0.0d
\t\twidth: 28.0d
\t\tx: 0.0d
\t\ty: 0.0d
\t}}]
''',head)
 (root/filename).write_bytes((head+tail).encode())
 report[filename]={'before':hashlib.sha256(raw).hexdigest(),'preserved':preserved,'added':len(added),'image':ref}
 light,mid,deep=colors[i]
 random.seed(3991+i)
 cx,cy=890,520
 background=scenery()
 layers=[f'<g transform="translate({cx} {cy})">',circle(0,0,373,'none',0,1,'url(#aurora)')]
 for radius,width,opacity in [(368,2.5,.84),(351,1,.49),(279,1,.42),(129,1.7,.68)]:
  layers.append(circle(0,0,radius,gold,width,opacity))
 for j in range(8):
  angle=j*45
  layers.append(f'<g transform="rotate({angle})">'+line('M0 -364V-344',gold,2,.65)+star(0,-366,19 if j%2==0 else 11,ivory)+'</g>')
 layers.extend([line(polygon(8,277,22.5),light,1.1,.34),'</g>'])
 points={ident:(x,y) for ident,x,y,*_ in all_nodes}
 for original_task in original:
  for dep in original_task['requires']:
   if dep in points:layers.append(curve(points[dep],points[original_task['id']],gold))
 for a,b in new_edges:layers.append(curve(a,b,light,1,True))
 for (x,y,item,quantity) in slot_rows[i]:
  layers.append(curve((x,y),(cx,cy),gold,1.35))
  layers.append(circle(x,y,43,light,1.2,.68,'#0d1c26'))
  layers.append(sprite(item,x,y,62))
  layers.append(engrave_amount(x,y+52,quantity))
  rows_out.append([key,'配方静态','','',item,quantity,x,y,sx(x),sy(y)])
 # Show how the newly introduced material route approaches the chapter's work.
 target=(cx,cy)
 hints_by_chapter=[[(0,3),(1,2),(3,2),(4,2)],[(4,1)],[(1,1),(2,2)],[(0,2),(2,2),(3,2),(4,2)],[(0,3),(2,3),(3,3),(4,3)],[(0,1),(1,2)],[(0,2),(1,2),(2,2)]]
 for j,original_index in hints_by_chapter[i]:
  layers.append(curve(branch_points[i][j],positions[i][original_index],light,1,True))
 masks=[]
 native_preview=[]
 boxes=[]
 for ident,x,y,size,icon,kind,title in all_nodes:
  h=size*40*6/7+7
  box=(x-h,y-h,x+h,y+h)
  for a,b,c,d in boxes:assert box[0]>=c or box[2]<=a or box[1]>=d or box[3]<=b,(key,title)
  boxes.append(box)
  masks.append(f'<rect x="{x-h}" y="{y-h}" width="{2*h}" height="{2*h}" rx="6" fill="black"/>')
  if (x,y)==target:
   layers.append(circle(x,y,h+17,gold,2.4,.85))
  else:
   layers.append(f'<g transform="translate({x} {y})">'+line(polygon(4,(h+9)*math.sqrt(2),45),gold if kind=='原任务' else light,1.45,.78)+'</g>')
  native_preview.append(circle(x,y,h-3,gold,1,1,'#142833')+sprite(icon,x,y,size*56))
  rows_out.append([key,kind,ident,title,icon,'',x,y,sx(x),sy(y)])
 mask='<defs><mask id="clicks"><rect width="1920" height="1080" fill="white"/>'+''.join(masks)+'</mask></defs>'
 content=frame()+mask+background+'<g mask="url(#clicks)">'+''.join(layers)+'</g>'
 for name,extra in [('游戏', ''),('预览',''.join(native_preview))]:
  final=content+extra+'</svg>'
  ET.fromstring(final)
  assert not re.search(r'<text\b',final)
  (root/(key+name+'.svg')).write_text(final,'utf8')
(root/'变更检查.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf8')
with (root/'坐标.tsv').open('w',encoding='utf-8-sig',newline='') as f:
 writer=csv.writer(f,delimiter='\t')
 writer.writerow(['章','类型','任务ID','任务名','图标','配方份数','画布X','画布Y','FTB X','FTB Y'])
 writer.writerows(rows_out)


