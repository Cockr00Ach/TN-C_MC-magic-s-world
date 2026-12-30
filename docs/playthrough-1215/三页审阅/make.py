from pathlib import Path
import zipfile,json,re,base64,random,math,io,subprocess,os,csv,hashlib
from PIL import Image
G=Path('D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions/元素觉醒1.4.3-魔改版-20260915')
Z=[zipfile.ZipFile(f) for f in [G/'mods/tnc-1.0.0.jar',next((G.parent.parent/'libraries/net/minecraft/client').glob('1.20.1*/*extra.jar'))]+[next((G/'mods').glob(w+'*.jar')) for w in ['cultofazazel','dwarfs_tyranny']]]
def read(p):
 for z in Z:
  if p in z.namelist():return z.read(p)
def asset(t,kind):
 m,_,s=t.partition(':');return 'assets/'+(m if _ else 'minecraft')+'/'+kind+'/'+(s if _ else t)
def tex(t):return read(asset(t,'textures')+'.png')
def model(t):
 p=asset(t,'models')+'.json';return json.loads(read(p) or '{}')
def data(b):return 'data:image/png;base64,'+base64.b64encode(b).decode()
def sprite(t,x,y,w):
 if ':' not in t:t='minecraft:'+t
 m,i=t.split(':');t=m+':item/'+i
 d=model(t);raw=tex(t)
 if i=='magic_forge':raw=tex('tnc:block/magic_forge_top_lit')
 if 'wand_' in i:raw=tex('tnc:item/wands/'+i)
 if not raw and d.get('textures',{}).get('layer0'):raw=tex(d['textures']['layer0'])
 if not raw and d.get('parent','').startswith('tnc:'):d=model(d['parent'])
 if not raw and len(d.get('elements',[]))==1 and 'sprite' in d.get('textures',{}):
  e=d['elements'][0];a,b,c,h=e['faces']['north']['uv'];s=d['textures']['sprite']
  return f'<svg x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" viewBox="{a} {b} {c-a} {h-b}"><image width="16" height="16" href="{data(tex(s))}"/></svg>'
 if not raw and d.get('elements'):
  def project(x,y,z):return ((x-z)*.866,(x+z)*.45-y)
  pieces=[];bb=[]
  for e in sorted(d['elements'],key=lambda e:sum(e['from'])+sum(e['to'])):
   a,b,c=e['from'];u,v,h=e['to']
   for face,pts,alpha in [('south',[(a,b,h),(u,b,h),(u,v,h),(a,v,h)],.82),('east',[(u,b,h),(u,b,c),(u,v,c),(u,v,h)],.58),('up',[(a,v,c),(u,v,c),(u,v,h),(a,v,h)],1)]:
    if face not in e['faces']:continue
    k=e['faces'][face]['texture'].strip('#');buf=tex(d['textures'].get(k,''))
    rgb=Image.open(io.BytesIO(buf)).convert('RGB').resize((1,1)).getpixel((0,0)) if buf else (90,184,192)
    color='#'+''.join('%02x'%min(255,int(l*alpha*1.35)) for l in rgb)
    xy=[project(*p) for p in pts];bb.extend(xy);pieces.append('<polygon points="'+' '.join(f'{r},{s}' for r,s in xy)+f'" fill="{color}" stroke="#f7df9b" stroke-opacity=".38" stroke-width=".14"/>')
  if bb:
   xx,yy=zip(*bb);return f'<svg x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" viewBox="{min(xx)} {min(yy)} {max(xx)-min(xx)} {max(yy)-min(yy)}">'+''.join(pieces)+'</svg>'
 if not raw:raw=tex('minecraft:block/'+dict(oak_log='oak_log',furnace='furnace_front').get(i,i))
 if not raw:print('missing',i);return ''
 return f'<image x="{x-w/2}" y="{y-w/2}" width="{w}" height="{w}" href="{data(raw)}" style="image-rendering:pixelated"/>'
def polar(x,y,r,a):return (x+r*math.cos(math.radians(a)),y+r*math.sin(math.radians(a)))
def star(x,y,r,c):
 return f'<path transform="translate({x} {y}) scale({r})" fill="{c}" d="M0 -1 Q.06 -.08 .72 0 Q.06 .08 0 1 Q-.06 .08 -.72 0 Q-.06 -.08 0 -1"/>'
def line(d,c='#efca80',w=1,a=1,extra=''):return f'<path d="{d}" stroke="{c}" stroke-width="{w}" opacity="{a}" fill="none" {extra}/>'
def circle(x,y,r,c,w=1,a=1,fill='none',other=''):return f'<circle cx="{x}" cy="{y}" r="{r}" stroke="{c}" stroke-width="{w}" opacity="{a}" fill="{fill}" {other}/>'
def txt(x,y,t,size=22,c='#fff1c8',font='KaiTi',anchor='middle',ex=''):return f'<text x="{x}" y="{y}" font-size="{size}" font-family="{font}" text-anchor="{anchor}" fill="{c}" {ex}>{t}</text>'
def polygon(n,r,a):
 pts=[polar(0,0,r,a+360*i/n) for i in range(n)];return 'M'+'L'.join('%.2f %.2f'%p for p in pts)+'Z'
gold='#efc276';ivory='#ffe6a6';ink='#081525'
def metal(d):return line(d,'url(#gold)',2)
def disc(x,y,r):
 s=[f'<g transform="translate({x} {y}) scale({r/390})">']
 A=s.append
 A(circle(0,0,390,'none',0,1,'url(#aurora)'))
 for i in range(8):
  A(f'<g transform="rotate({45*i})">')
  A(line('M0 -390L-38 -292L0 -136L38 -292Z',light,1.35,.52))
  A(line('M0 -299 Q-42 -175 -210 -210 Q-175 -42 -299 0',gold,1,.58))
  A(line('M-15 -310L0 -374L15 -310 M0 -317V-136',gold,1.2,.7))
  A('<path d="M0 -407L11 -366L0 -335L-11 -366Z" fill="url(#gold)"/><path d="M0 -393L5 -367L0 -351L-5 -367Z" fill="'+light+'"/>')
  A(line('M-38 -355 Q-25 -353 -18 -373 L0 -395 L18 -373 Q25 -353 38 -355',gold,2))
  for j in range(3):
   yy=-314+j*8;A(line(f'M-24 {yy}H-3 M3 {yy}H24' if i>>j&1 else f'M-24 {yy}H24',ivory,4))
  A('</g>')
 for r1,w,al in [(377,.7,.7),(365,2,.9),(359,1,.6),(330,1,.9),(326,2,.65),(289,1,.8),(265,.7,.5),(181,1,.6),(138,1.3,.9),(123,.9,.8),(107,2,.9)]:
  A(circle(0,0,r1,gold if r1%2 else light,w,al))
 for j in range(2):
  A(line(polygon(4,289,22.5+j*45),gold,1.65,.8))
  A(line(polygon(4,181,45*j),light,1.2,.7))
 A(line(polygon(8,326,22.5),light,1.3,.65))
 for i in range(120):
  A(line('M0 -376V-'+str(367 if i%5 else 360),gold,1.5,.9,f'transform="rotate({i*3})"'))
  if i%15==0:continue
  j=i*3;A(f'<g transform="rotate({j}) translate(0 -345)">'+line(random.choice(['M-4 6V-6L4 0L-4 3','M0 7V-7M-4 -4L0 1L4 -4','M0 6L-4 0L0 -6L4 0Z','M-4 6L4 -6M-4 -5L4 5','M0 6V-6L5 -2M0 -2L-5 2']),ivory,1.6,.84)+'</g>')
 for i in range(16):
  a,b=polar(0,0,289,i*22.5);A(star(a,b,10 if i%2 else 15,ivory))
 A('<circle r="127" fill="url(#core)"/>')
 return ''.join(s)+'</g>'
def scenery():
 a=['<rect width="1920" height="1080" fill="url(#night)"/>']
 for i in range(1100):
  x=random.randrange(1920);y=random.randrange(1080)
  a.append(circle(x,y,random.choice([.55,.86,1.15]),'none',0,random.uniform(.16,.78),ivory if i%4 else light))
  if i%29==0:a.append(star(x,y,random.uniform(3,9),ivory))
 for j in range(4):
  pts=[]
  for i in range(163):
   x=i*12;y=860+j*61+random.randrange(-17,17)-abs(math.cos(x/160+j*4))*100-abs(x-960)*.17
   pts.append(f'{x} {int(y)}')
  a.append('<path d="M0 1080L'+'L'.join(pts)+'V1080Z" fill="'+[mid,'#102238','#0c192b','#060f1b'][j]+'" opacity=".65"/>')
 for x in [55,1700,1750,1815,1855,112,172]:
  y=random.randrange(645,830);w=random.randrange(17,32)
  a.append(f'<path d="M{x-w} 1080V{y}l{w} -120l{w} 120V1080Z" fill="#091120"/>')
  for i in range(9):a.append(line(f'M{x+random.choice([-6,6])} {y+16*i}v6',gold,3,random.random()*.7))
 a.append('<rect width="1920" height="1080" fill="url(#shade)"/>')
 return ''.join(a)
def header():
 a=[]
 for x,y,s,t in [(26,26,1,1),(1894,26,-1,1),(26,1054,1,-1),(1894,1054,-1,-1)]:
  a.append(f'<g transform="translate({x} {y}) scale({s} {t})">'+metal('M0 170V36L36 0H230 M9 128V45L45 9H128 M0 0Q8 53 82 29Q20 31 29 82Q53 8 0 0Z')+star(24,24,16,ivory)+'</g>')
 a.append(line('M210 26H1710 M210 1054H1710 M26 190V890 M1894 190V890',gold,.9,.52))
 a.append(txt(92,84,'O R I G I N   ✦   M I R A C L E',18,gold,'Georgia','start'))
 a.append(txt(92,156,title,56,ivory,'STXingkai','start'))
 a.append(txt(96,198,subtitle,22,light,'KaiTi','start'))
 a.append(txt(1812,86,chapter,26,gold,'KaiTi','end'))
 a.append(txt(1810,120,'✦    '+roman+'    ✦',18,ivory,'Georgia','end'))
 a.append(line('M86 960H1834',gold,1,.52))
 a.append(txt(96,1012,'◆  现有任务       ◇  配方与指引       '+('┄  规划位 · 未接入' if key!='T2' else '┄  规划位 · 未接入     ✧  配方投影'),21,ivory,'KaiTi','start'))
 a.append(txt(1820,1012,'云溪界   /   '+key+'     ·     静态审阅稿',20,'#c4c1ae','KaiTi','end'))
 return ''.join(a)
def scroll(x,y,t,w):
 s=f'<g transform="translate({x} {y})"><path d="M{-w} -26Q0 -18 {w} -26V26Q0 18 {-w} 26Z" fill="url(#paper)" stroke="#8a592b" stroke-width="2"/>'
 for j in [-w,w]:
  s+=f'<rect x="{j-6}" y="-34" rx="5" width="12" height="68" fill="url(#gold)" stroke="#553323"/>'+star(j,-35,8,ivory)+star(j,35,8,ivory)
 return s+txt(0,8,t,24,'#39241c')+'</g>'
def route(d,ghost=False):
 return line(d,light if ghost else gold,2,.73,'stroke-dasharray="5 9"' if ghost else '')+line(d,ivory,4,.9,'stroke-dasharray="1 56" stroke-linecap="round"')
def node(x,y,name,icon='',idx=-1,r=34,mode='说明',place='bottom'):
 real=idx>=0
 c=gold if real else light if mode=='提案' else '#bfaf86'
 a=[];append=a.append
 append(f'<g transform="translate({x} {y})">')
 if real:
  append(circle(0,0,r+14,'none',0,1,'url(#core)'))
  append(line(polygon(8,r+8,22.5),gold,2))
  for i in range(4):
   u,v=polar(0,0,r+7,i*90);append(star(u,v,11,ivory))
 append(circle(0,0,r,c,3 if real else 1.4,1,'url(#bezel)','stroke-dasharray="4 4"' if mode=='提案' else ''))
 append(circle(0,0,r-5,c,1,.72))
 if real:parts.append(''.join(a)+'</g>');a.clear();append(f'<g transform="translate({x} {y})">')
 if icon.startswith('!'):append(txt(0,10,icon[1:],30,c))
 elif icon:append(sprite(icon,0,0,r*1.42))
 else:append(star(0,0,r*.64,c))
 if real:foreground.append(''.join(a)+'</g>');a.clear();append(f'<g transform="translate({x} {y})">')
 yy=r+34 if place=='bottom' else -r-19 if place=='top' else 7
 xx=r+18 if place=='right' else 0
 append(txt(xx,yy,('◆ ' if real else '')+name,24 if real else 21,ivory if real else '#d5ece5','KaiTi','start' if xx else 'middle','style="paint-order:stroke;stroke:#091522;stroke-width:5"'))
 append('</g>');parts.append(''.join(a))
 ids=quests[idx] if real else {}
 coords.append(dict(page=key,label=name,x=x,y=y,ftbX=round((x-960)/80,4),ftbY=round((y-540)/80,4),size=round(r*2/80,3),kind='原任务' if real else mode,icon=icon,**ids))
def text(x,y,s,n=21,c=None):parts.append(txt(x,y,s,n,c or light))
def frame():
 return f'''<svg xmlns="http://www.w3.org/2000/svg" width="1920" height="1080" viewBox="0 0 1920 1080"><defs>
 <linearGradient id="gold"><stop stop-color="#88562d"/><stop offset=".25" stop-color="#ffd989"/><stop offset=".5" stop-color="#fff3c9"/><stop offset=".78" stop-color="#ebad57"/><stop offset="1" stop-color="#a66231"/></linearGradient>
 <linearGradient id="paper" x2="0" y2="1"><stop stop-color="#9c673a"/><stop offset=".22" stop-color="#ebc78d"/><stop offset=".55" stop-color="#ffe6ad"/><stop offset="1" stop-color="#b77c3c"/></linearGradient>
 <radialGradient id="night" cx=".43" cy=".55" r=".68"><stop stop-color="{mid}"/><stop offset=".68" stop-color="{deep}"/><stop offset="1" stop-color="#050b15"/></radialGradient>
 <radialGradient id="shade"><stop offset=".52" stop-color="#041123" stop-opacity="0"/><stop offset="1" stop-color="#030918" stop-opacity=".48"/></radialGradient>
 <radialGradient id="aurora"><stop stop-color="{light}" stop-opacity=".4"/><stop offset=".4" stop-color="{deep}" stop-opacity=".82"/><stop offset=".8" stop-color="{mid}" stop-opacity=".68"/><stop offset=".96" stop-color="{light}" stop-opacity=".12"/><stop offset="1" stop-color="{mid}" stop-opacity="0"/></radialGradient>
 <radialGradient id="bezel"><stop stop-color="{mid}"/><stop offset=".78" stop-color="#0b182b"/><stop offset="1" stop-color="#030b18"/></radialGradient>
 <radialGradient id="core"><stop stop-color="{light}" stop-opacity=".65"/><stop offset=".65" stop-color="{mid}" stop-opacity=".84"/><stop offset="1" stop-color="{light}" stop-opacity="0"/></radialGradient></defs>'''
def load(t):
 s=(G/('config/ftbquests/quests/chapters/om_review_'+t+'.snbt')).read_text('utf8')
 return [dict(id=re.search(r'^\t{3}id: "(\w+)"',q,re.M)[1],requires=re.findall(r'dependencies: \["(\w+)"',q),check=re.findall(r'(?:item|advancement): "([^"]+)"',q),count=int((re.findall(r'count: (\d+)L',q) or ['1'])[0]),title=re.search(r'^\t{3}title: "(.*)"',q,re.M)[1]) for q in re.findall(r'\n\t\t\{\n([\s\S]*?)\n\t\t\}',s.split('quests: [')[-1])]
coords=[]
for ix,(key,t,title,subtitle,chapter,roman,light,mid,deep) in enumerate([
 ('M1','mage','第一缕魔力','潮生制杖屋  ·  斧与炉火','初级魔法师','I','#89f8e0','#13555c','#0a2635'),
 ('M4','mage_king','镜中的王冠','星眠幻庭  ·  王杖与真镜','王级魔法师','IV','#e0b5ff','#523871','#211938'),
 ('T2','workshop_storage','让魔力留下','星髓工坊  ·  熔炼与储能','魔法科技','II','#8fdbff','#20557d','#112139')]):
 random.seed(712+ix);quests=load(t);parts=[];foreground=[];A=parts.append
 bg=scenery();A(header())
 if ix<2:
  A(disc(794,512,407))
  for angle in [-22,22]:A(f'<ellipse cx="794" cy="512" rx="475" ry="154" transform="rotate({angle} 794 512)" fill="none" stroke="{light}" stroke-width="1.4" opacity=".43"/>')
  A(route('M890 512H1260Q1380 512 1460 620L1550 735'))
  A(route('M794 512L620 339 M794 512L620 685'))
  A(scroll(794,865,'首杖免单  ·  常价 30 铜' if ix==0 else '冒险等级 25  ·  1,500 铜',162))
  node(794,512,'冒险者法杖' if ix==0 else '王级法杖','tnc:water_wand_1' if ix==0 else 'tnc:wind_wand_3',3,79)
  if ix==0:
   A(route('M126 345H315L620 339 M126 669H315L620 685 M180 836Q330 750 620 685 M180 836H362'))
   node(126,345,'原木','oak_log');node(315,345,'木斧','wooden_axe');node(620,339,'木棍 ×4','stick',r=43)
   node(126,669,'石镐','stone_pickaxe');node(315,669,'熔炉','furnace');node(620,685,'铜锭 ×2','copper_ingot',1,44)
   node(180,836,'冒险手册','tnc:adventure_handbook',0,41)
   node(362,836,'花圃护符','tnc:dew_ward_charm',2,39)
   A(route('M880 448Q1110 250 1360 298Q1620 304 1610 468L1550 735',True))
   node(1360,298,'选择元素','!风',mode='提案');node(1610,468,'同系施法','blaze_powder',mode='提案')
   text(1482,203,'七系择一',30,ivory)
   for j,i in enumerate(['water','fire','wind','earth','lightning','light','dark']):A(sprite('tnc:'+i+'_wand_1',1324+j*53,240,36))
   text(1450,430,'领杖后按 V 学习术式',22)
  else:
   A(route('M967 339L794 512L967 685 M133 674H305L620 685 M125 337H313L620 339'))
   node(620,339,'同系材料 ×6','amethyst_shard',r=43);node(967,339,'木棍 ×4','stick',r=39);node(967,685,'铜锭 ×2','copper_ingot',r=39)
   node(620,685,'钻石 ×2','diamond',1,44);node(133,674,'铁镐','iron_pickaxe');node(305,674,'深层矿道','deepslate')
   node(125,337,'七系源头','ender_pearl');node(313,337,'选定一系','prismarine_shard')
   A(route('M156 833H341 M156 833Q431 830 620 685'))
   node(156,833,'信仰精华','netherman:faith_essence',0,42);node(341,833,'温养祭坛','tnc:spirit_nurture_altar',2,42)
   A(route('M1260 229Q1440 100 1620 229L1720 365L1605 493L1440 375L1300 579L1550 735',True))
   for x,y,label,ic in [(1260,229,'勇者印','!勇'),(1435,165,'冒险 Lv.25','experience_bottle'),(1620,229,'幻庭界门','ender_eye'),(1720,365,'第三十层','tnc:dungeon_handbook'),(1605,493,'法术镜像','enchanted_book'),(1440,375,'静默剑盾','iron_sword'),(1300,579,'真镜碎裂','end_crystal')]:node(x,y,label,ic,mode='提案')
  if ix==0:
   satellites=[(120,483,'花园图鉴','magic_garden_book'),(207,543,'灯鹿落角','lantern_antler'),(302,456,'雾布','mist_cloth'),(416,525,'曜纹金×2','radiant_gold'),(447,402,'灵纹铁','spirit_iron')]
  else:
   satellites=[(134,515,'眠星碎片','star_dream_shard'),(250,445,'坚肤石蜜','elixir_shell'),(359,518,'回春露','elixir_bloom'),(1768,641,'水银退尽以后','dungeon_handbook'),(1740,794,'折光镜','mana_mirror')]
  for sx,sy,st,si in satellites:node(sx,sy,st,'tnc:'+si,r=27,mode='提案')
  A(f'<g transform="translate(1550 735)">'+line(polygon(8,92,22.5),gold,1.8)+line(polygon(4,106,0),gold,1.3)+circle(0,0,89,light,1.2)+''.join(star(*polar(0,0,94,a),12,ivory) for a in range(0,360,45))+'</g>')
  node(1550,735,'初级协会记载' if not ix else '王级协会记载','tnc:dew_ward_charm' if not ix else 'tnc:light_wand_3',4,56)
  text(1550,598,'酒馆 · 艾琳登记' if not ix else '协会审核  Lv.23 · 300 声望',22,ivory)
  coords.append(dict(page=key,label='初级晋升仪式' if not ix else '王级晋升仪式',x=1550,y=891,ftbX=7.375,ftbY=4.3875,size=0,kind='提案',icon='卷轴'))
  A(scroll(1550,891,'初级晋升仪式 · 拟议' if not ix else '王级晋升仪式 · 拟议',147))
 else:
  for cx,cy,r in [(370,450,84),(1644,520,166),(1030,520,391)]:
   A(circle(cx,cy,r,gold,14,.52,'none','stroke-dasharray="13 9"'))
   A(circle(cx,cy,r-9,gold,2,.8))
   A(circle(cx,cy,r+12,light,1.2,.52))
  A(disc(1030,520,400))
  A(line('M460 145Q575 60 784 243 M1288 84Q1412 258 1554 192T1708 153',light,1.5,.6,'stroke-dasharray="1 7" stroke-linecap="round"'))
  for px,py in [(490,122),(662,159),(1320,120),(1550,192),(1695,147)]:A(star(px,py,11,ivory))

  for i in [-1,0,1]:
   for j in [-1,0,1]:
    x=1030+152*i;y=520+152*j
    A(f'<rect x="{x-73}" y="{y-73}" width="146" height="146" rx="10" fill="#071729" fill-opacity=".81" stroke="#d3a860" stroke-width="2"/>')
    A(star(x,y,10,'#ac8857'))
  A(route('M370 450L520 611Q650 611 707 374Q750 238 1030 368 M134 450Q90 700 123 823L306 823H527 M1257 520H1644'))
  A(route('M370 450L540 288 M370 285L540 288 M134 450Q156 206 430 227T790 291'))
  node(134,450,'检流尺','tnc:mana_meter',0,50)
  node(370,450,'载魔锻造炉','tnc:magic_forge',r=54)
  node(370,285,'铁锭','iron_ingot');node(540,288,'灵纹铁','tnc:spirit_iron')
  node(520,611,'钻石','diamond')
  text(561,411,'60 魔力 · 6 秒');text(489,712,'每枚 600 魔力 · 16 秒')
  node(123,823,'粗秘银','dwarfs_tyranny:raw_mythril');node(306,823,'熔炉或高炉','furnace');node(527,823,'秘银锭','dwarfs_tyranny:mythril_ingot',2,42)
  node(1030,368,'星髓晶','tnc:star_marrow',1,36)
  for x in [878,1182]:node(x,520,'✧ 星髓晶','tnc:star_marrow',r=31,mode='投影')
  node(1030,520,'循环砂粒','tnc:cycle_sandgrain',r=32);node(1030,672,'石砖','stone_bricks',r=32)
  A(scroll(1030,850,'三枚星髓  ·  一座星池',151))
  A(f'<g transform="translate(1644 520)">'+line(polygon(8,143,22.5),gold,1.4)+circle(0,0,131,light,1)+line(polygon(4,147,0),gold,2)+'</g>')
  node(1644,520,'星髓储池','tnc:star_basin',3,84)
  for sx,sy,st,si in [(576,137,'载魔线圈','mana_copper_coil'),(715,207,'注能台','mana_infuser'),(1355,140,'蓄能匣','mana_battery'),(1488,218,'铜环魔力瓶','mana_bottle'),(1635,156,'饰品充能台','accessory_charger')]:
   node(sx,sy,st,'tnc:'+si,r=31,mode='提案')
  text(1644,305,'聚星成池',37,ivory);text(1644,717,'三颗钻石  ·  1,800 魔力',22)
  text(1644,759,'星髓任务只检测一枚',21)
  text(1644,799,'其余两枚为配方投影',21)
 for mode,content in [('审阅',bg+''.join(parts+foreground)),('透明装饰',''.join(parts))]:
  if mode=='透明装饰':
   cut=''.join(circle(n['x'],n['y'],n['size']*40-5,'none',0,1,'black') for n in coords if n['page']==key and n.get('id'))
   content='<defs><mask id="holes"><rect width="1920" height="1080" fill="white"/>'+cut+'</mask></defs><g mask="url(#holes)">'+content+'</g>'
  Path(key+mode+'.svg').write_text(frame()+content+'</svg>','utf8')
Path('坐标.json').write_text(json.dumps(coords,ensure_ascii=False,indent=2),'utf8')
