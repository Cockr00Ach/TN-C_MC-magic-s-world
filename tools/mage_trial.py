from pathlib import Path as P
import sys,re,json,zipfile,base64,io,html,math
from PIL import Image
g=P(sys.argv[1]);o=P('questbook/dawn/mage');o.mkdir(exist_ok=True)
z=zipfile.ZipFile(g/'mods/tnc-1.0.0.jar');v=zipfile.ZipFile(g/(g.name+'.jar'))
a='assets/tnc/'
def url(b):return 'data:image/png;base64,'+base64.b64encode(b).decode()
def tex(t):
 ns,path=t.split(':')
 src=P('src/main/resources/assets/tnc/textures')/(path+'.png')
 if ns=='tnc' and src.is_file():return src.read_bytes()
 return (z if ns=='tnc' else v).read('assets/'+ns+'/textures/'+path+'.png')
def mage_icon(k):
 def path(c,d):return f'<path fill="#{c}" d="{d}"/>'
 def line(c,d,w=1):return f'<path fill="none" stroke="#{c}" stroke-width="{w}" d="{d}"/>'
 p=path;l=line
 if k=='loom_filament':
  a=p('1c1221','M-14-17H-10V-19H9V-17H13V-11H10V11H13V17H9V19H-10V17H-14V11H-11V-11H-14Z')
  for y in [-15,13]:
   a+=f'<g transform="translate(0 {y})">'+p('98502c','M-12-1H11V3H8V5H-9V3H-12Z')+p('edaa4d','M-12-1H11V1H5V3H-9V1H-12Z')+p('fff4af','M-9-2H-2V1H-9Z')+'</g>'
  a+=p('155269','M-10-10H9V12H-10Z')
  for y in range(-10,11,4):
   a+=f'<g transform="translate(0 {y})">'+p('22989c','M-9 0H8V3H-9Z')+p('66ecdb','M-9 0H4V2H-9Z')+p('e1fff2','M-6 0H-2V2H-6Z')+'</g>'
  a+=l('10777c','M-9-9L8 5M-8 10L9-4',2)+l('b3fff4','M-9-10L8 4M-8 9L9-5',1.3)+l('66ecdb','M5 5Q21-5 16 10T22 16',2)+p('fffbd0','M15-14L16-10L20-9L16-8L15-4L14-8L10-9L14-10Z')
  return '<g transform="rotate(-24)">'+a+'</g>'
 if k=='arcwood_blank':
  a=p('1f1218','M-21-7L-10-14L17-9L21-4V9L11 15L-21 9Z')+p('763827','M-19-5L10 0V13L-19 7Z')+p('c57938','M-19-6L-10-12L18-7L10 0Z')+p('ffcd78','M12 1L19-5V7L12 12Z')+l('ad592b','M14 7V3L17 1V6L15 8',1.6)+l('3f1e1a','M-18 3L-9 5L-6 3L7 6M-15 0L-5 2M-2 9L8 11',2)+l('ffe09a','M-16-6L-8-5M-7-9L12-6M1-3L9-2',1.6)+l('24ada5','M-9 7L-9-3L-2-9M-9 2L-3 0L0-3',2.4)+l('bcfff2','M-9 5V-2L-5-6',1.2)
  return '<g transform="rotate(-29)">'+a+'</g>'
 a=p('1d1221','M-6 24V9L-4 6V-18L0-27L5-19V9L6 11V24L0 27Z')+p('91462b','M-4 23V10L-2 6V-18L0-23L3-18V23Z')+p('e39a4c','M-3 22V11L-1 6V-18L0-23L1-18V21Z')+l('ffe19a','M-2 6V-17L0-22',1.6)+p('4b241e','M-4 11H4V21H-4Z')
 for y in [8,12,16,20]:a+=l('ffc764',f'M-4 {y+2}L4 {y}',2)
 a+=l('55f3d8','M-3 4L3 1M-3 0L3-3',2)+p('b1fff5','M0-24L2-18L0-12L-2-18Z')
 return '<g transform="rotate(42)">'+a+'</g>'
def icon(k):
 if k in ('arcwood_blank','arcwood_rod','loom_filament'):return mage_icon(k)
 if ':' in k:return '<image x="-24" y="-24" width="48" height="48" href="'+url(tex(k))+'"/>'
 try:return icon('tnc:item/'+k)
 except KeyError:pass
 m=json.loads(P('src/main/resources/assets/tnc/models/item/'+k+'.json').read_bytes())
 if 'layer0' in m.get('textures',{}):return icon(m['textures']['layer0'])
 if not m.get('elements'):m=json.loads(P('src/main/resources/assets/tnc/models/'+m['parent'][4:]+'.json').read_bytes())
 imgs={};polys=[]
 def point(x,y,z):return (x*.90-z*.65,(x+z)*.40-y)
 for e in m['elements']:
  x,y,b=e['from'];X,Y,B=e['to']
  for face,points,factor in [('up',[(x,Y,b),(X,Y,b),(X,Y,B),(x,Y,B)],1.25),('south',[(x,Y,B),(X,Y,B),(X,y,B),(x,y,B)],1),('east',[(X,Y,b),(X,Y,B),(X,y,B),(X,y,b)],.78)]:
   if face not in e['faces']:continue
   f=e['faces'][face];t=m['textures'][f['texture'][1:]]
   if t not in imgs:imgs[t]=Image.open(io.BytesIO(tex(t))).convert('RGBA')
   im=imgs[t];u,w,U,W=f['uv'];c=im.getpixel((int((u+U)/32*im.width)%im.width,int((w+W)/32*im.height)%im.height))
   if not c[3]:continue
   color='#'+''.join('%02x'%min(255,int(h*factor)) for h in c[:3])
   polys.append((x+X+y+Y+b+B,[point(*p) for p in points],color))
 xx,yy=zip(*(p for _,ps,_ in polys for p in ps));cx=(max(xx)+min(xx))/2;cy=(max(yy)+min(yy))/2;scale=48/max(max(xx)-min(xx),max(yy)-min(yy))
 return ''.join('<polygon fill="'+c+'" stroke="'+c+'" stroke-width=".45" points="'+' '.join(f'{(x-cx)*scale:.1f},{(y-cy)*scale:.1f}' for x,y in ps)+'"/>' for _,ps,c in sorted(polys))
src=(g/'config/ftbquests/quests/chapters/om_review_mage.snbt').read_text('utf8')
nodes=[]
for chunk in src.split('\n\t\t{'):
 r=re.search(r'\n\t\t\ttitle: "([^"]+)"',chunk)
 if not r:continue
 name=r[1];id=re.search(r'\n\t\t\tid: "(.*?)"',chunk)[1]
 k=re.search(r'icon: [^"]*"([^"]+)"',chunk)[1].split(':')[1]
 desc=' '.join(re.findall('"([^"]*)"',chunk.split('description:')[-1].split('entity_vis_size')[0]))
 nodes.append([name,k,desc,id])
assert len(nodes)==23
print([n[1] for n in nodes])
nodes[5][0]='工具木柄'
nodes[3][2]='在潮生制杖屋交给莉娅两枚铁锭、两根魔法木棍、两束魔法丝线和一枚初级魔力水晶。先完成协会登记，再选元素。首单免工费，成杖法强 10。'
nodes[8][2]='两份雾棉纤维与线可手制雾布。已有雾纱织机也可以用两份帆纤维或两份草木魔力丝织一匹，消耗 30 M。'
nodes.extend([list(x)+[''] for x in [
('魔法丝线 ×2','loom_filament','铜锭与紫水晶碎片各一份，在载魔炉投入 40 M，得八束。两束留给莉娅，一束浸木。'),
('浸魔木坯','arcwood_blank','一根原木和一束魔法丝线，载魔炉注入 20 M，得两坯。'),
('魔导锯台','mana_sawmill','三锭灵纹铁、一把铁斧和一块封魔瓷板。潜行空手注魔，放入木坯。'),
('载魔炉','magic_forge','在「炉火与初杖」查看搭建方式。空手潜行右击炉口供魔。'),
('紫水晶碎片','amethyst_shard','在紫晶洞采集成熟晶簇，留一枚碎片炼丝。'),
('铜锭','copper_ingot','熔炼粗铜。与紫水晶碎片同炉制丝。'),
('石镐','stone_pickaxe','三块圆石与两根木棍制成，用来开采铁矿。'),
('试法风铃','trial_chime','可选练习。在工坊摆好风铃，比较单发与附加词的消耗。')]])
nodes[22][0]='杖身 · 魔法木棍 ×2'
nodes[21][0]='杖首 · 初级魔力水晶 ×1'
nodes[1][0]='杖箍 · 铁锭 ×2'
nodes[0][2]='在酒馆先领 Self 的首杖材料。带着冒险手册去潮生制杖屋，向莉娅确认订单，再到艾琳处登记。'
nodes[4][2]='在云溪酒馆找艾琳确认初级职称。完成登记、备齐四种材料后，再向莉娅订制第一把元素杖。'
pos=[(-6,-5),(-3.45,0),(-8,6),(0,0),(0,-3.45),(-12,0),(-10,6),(-12,4),(-10,4),(-6,5.6),(5.8,0),(8,0),(10,-2),(10,0),(12,0),(10,2),(-12,-2),(-10,0),(-12,2),(-10,-2),(-6,-2),(2.85,-1.95),(0,3.45),(-2.44,2.44),(-3.6,4),(-1.75,5.6),(-6,2.2),(-8,3),(-6,0),(-8,-2),(12,2)]
edges=[[16,5,17],[5,18],[16,19,29,20,1,3],[17,19],[0,4,3],[21,3],[22,3],[20,28,26,23,3],[27,26],[26,9,25],[23,24,25,22],[7,2,21],[8,2],[6,21],[31,21],[3,10,11,12],[11,13,14],[11,15,30]]
# Retire four accessory positions only in the review graph. Do not reuse their quest IDs.
for i,point,name,key,note in [
 (2,(7.6,-4.65),'封魔瓷板 ×1','sealed_tile','耐火炉砖一块、黏土球两颗，载魔炉 30 M，四秒出六块。留一块凝晶，另一块做锯台。'),
 (6,(4.15,-5.65),'凝晶 · 紫水晶碎片 ×4','amethyst_shard','四枚留给水晶，另备一枚与铜锭炼丝。若已收下 Self 的水晶，跳过凝晶。'),
 (7,(10.8,-5.7),'耐火炉砖','forge_firebrick','红砖和圆石各一，工作台出四块。搭炉余下的一块可烧成封魔瓷板。'),
 (8,(10.8,-3.6),'黏土球 ×2','clay_ball','在河床取得，别全烧成红砖。与一块耐火炉砖同炉。'),
 (31,(5.65,-2.45),'凝晶 · 魔法丝线 ×2','loom_filament','来自左下的同一炉丝线。自行凝晶留两束，浸木用一束，制杖另留两束，合计五束。')]:
 if i==len(nodes):nodes.append([]);pos.append(point)
 nodes[i]=[name,key,note,''];pos[i]=point
nodes[21][2]='首枚可由 Self 赠送，或自行制作。工作台无序合成，紫水晶碎片 ×4、魔法丝线 ×2、封魔瓷板 ×1。右上支线只表示自制途径。'
nodes[23][2]='载魔炉放铜锭、紫水晶碎片各一，40 M 出八束。制杖留两束，浸木一束。自行凝晶再分两束给阵右上。'
nodes[27][2]='自制水晶时采五枚。一枚配铜锭炼丝，四枚直接凝晶。若领了赠晶，炼丝只需一枚。'

def xy(i):
 x,y=pos[i];return 840+60*x,472.5+60*y
s="""<!doctype html><meta charset=utf-8><title>初级 · 第一缕魔力</title><style>*{box-sizing:border-box}body{margin:0;background:#091020;color:#f6dfb1;font:16px system-ui}svg{display:block;width:100%}image{image-rendering:pixelated}g[tabindex]{cursor:pointer;outline:none}g[tabindex]:hover circle,g:focus circle{stroke:white;stroke-width:4}aside{position:fixed;background:#0d142af7;border:1px solid #d1af68;padding:16px;max-width:min(370px,92vw);line-height:1.7;pointer-events:none}small{color:#91d5df}</style><svg viewBox="0 0 1680 945" xmlns="http://www.w3.org/2000/svg"><defs><radialGradient id="well"><stop stop-color="#354561"/><stop offset="1" stop-color="#12152a"/></radialGradient></defs>"""
s+='<image style="image-rendering:auto" width="1680" height="945" href="'+url(tex('tnc:quest/dawn/forge'))+'"/>'
for j,chain in enumerate(edges):
 for i,h in zip(chain,chain[1:]):
  x,y=xy(i);X,Y=xy(h);c='#efc985' if j<7 or h==21 else '#88d6db'
  path=f'M{x} {y} L{X} {Y}'


  s+=f'<path d="{path}" fill="none" stroke="{c}" opacity=".86" stroke-width="3" stroke-dasharray="9 5"/>'
  s+=f'<path d="M-5 -6L2 0L-5 6L0 6L7 0L0 -6Z" fill="{c}" transform="translate({(x+X)/2} {(y+Y)/2}) rotate({math.degrees(math.atan2(Y-y,X-x))})"/>'
for i,(name,k,desc,id) in enumerate(nodes):
 x,y=xy(i);r=56 if i==3 else 46 if i==21 else 37 if i in [1,4,21,22,23] else 30
 c='#f8d38e' if r>30 else '#94d2e2' if not id else '#c6b99d'
 key={26:'forge_guide',7:'minecraft:item/brick',0:'season_handbook',13:'mana_workshop_book',4:'tnc:item/gear/astral_hat_2',3:'tnc:item/wands/water_wand_1',12:'tnc:item/wands/water_wand_1',15:'tnc:item/wands/fire_wand_1'}.get(i,k)
 picwrap=''
 if i in [1,5,6,8,17,18,27,28,29]:key='minecraft:item/'+k
 if i in [16,19,20]:key='minecraft:block/'+('furnace_front' if i==20 else k)
 try:pic=icon(key)
 except Exception as ex:raise ValueError((i,key)) from ex
 s+=f'<g tabindex="0" data-i="{i}" transform="translate({x} {y})"><circle r="{r}" fill="url(#well)" stroke="{c}" stroke-width="2"/><circle r="{r-4}" fill="none" stroke="{c}" opacity=".45"/><g transform="{picwrap} scale({r/32})">{pic}</g></g>'
s+='</svg><aside hidden></aside><script>let data='+json.dumps(nodes,ensure_ascii=False)+""";const box=document.querySelector('aside');for(let n of document.querySelectorAll('[data-i]')){function show(){let [name,k,d,id]=data[n.dataset.i];box.hidden=false;box.innerHTML='<small>'+(id?'原有节点':'拟增 · 导览')+'</small><br><b>'+name+'</b><br>'+d;let r=n.getBoundingClientRect();box.style.left=Math.max(4,Math.min(innerWidth-box.offsetWidth-5,r.left))+'px';box.style.top=(r.bottom+box.offsetHeight+10>innerHeight?Math.max(0,r.top-box.offsetHeight-5):r.bottom+5)+'px'}n.onfocus=n.onmouseenter=n.onclick=show;n.onmouseleave=n.onblur=()=>box.hidden=true}</script>"""
(o/'M1.html').write_text(s,'utf8')
(o/'M1.json').write_text(json.dumps(dict(nodes=[dict(name=n[0],id=n[3],item=n[1],description=n[2],xy=p) for n,p in zip(nodes,pos)],visualOnly=edges),ensure_ascii=False,indent=2),'utf8')
