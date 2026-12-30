from pathlib import Path
import json,csv,base64,math,sys
from PIL import Image,ImageDraw
root=Path('questbook/dawn')
out=root/'craft'
assets=out/'assets/tnc'
for p in ['textures/item','models/item','lang']:(assets/p).mkdir(exist_ok=True,parents=True)
ids='arcwood_rod rune_vellum amber_varnish pattern_scroll mist_belt chime_bobbin eclipse_lens stellar_pinion'.split()
labels='魔法木棍 铭纹纸 琥珀灵漆 术式卷轴 雾纱传动带 响绒线轴 昼夜透镜 星髓擒纵轮'.split()
def sprite(k):
 im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
 ink='#181323';gold='#dd912e';light='#ffed9d';bronze='#834126';blue='#35daca';ice='#dbfff5'
 def line(p,c,w=1):d.line(p,c,w)
 def poly(p,c):d.polygon(p,c,ink)
 def oval(x,y,r,h,c,o=ink):d.ellipse((x-r,y-h,x+r,y+h),c,o)
 def gem(x,y,r,c=blue):
  poly([(x-r,y),(x,y-r-1),(x+r,y),(x,y+r+1)],c);line([(x-r+1,y),(x,y-r)],ice);line([(x,y+r),(x+r-1,y)],'#305494')
 def shaft(x,y,l,w,c,h):
  for a,b in [(w+2,ink),(w,c),(max(1,w//2),h)]:line([(x,y),(x+l,y-l)],b,a)
  line([(x-1,y-1),(x+l-1,y-l-1)],light)
 def spark(x,y):
  line([(x-2,y),(x+2,y)],blue);line([(x,y-2),(x,y+2)],ice)
 if k==0:
  shaft(4,27,23,5,bronze,'#be7034')
  line([(5,27),(11,21),(13,21),(17,17),(17,15),(25,7)],blue)
  for x in [7,20,23]:
   y=31-x;line([(x-3,y-3),(x+3,y+3)],ink,3);line([(x-3,y-3),(x+3,y+3)],gold,2);line([(x-2,y-2),(x,y)],light)
  gem(26,5,3);poly([(13,16),(8,14),(7,9),(12,11)],'#409762');line([(8,10),(12,15)],'#bafb7d');spark(20,4)
 if k in [1,3]:
  for shift in ([4,2,0] if k==1 else [0]):
   poly([(4,10+shift),(19,3+shift),(27,19+shift),(12,26+shift)],'#b47841' if shift else '#ffe0a2')
  line([(7,11),(18,6),(24,18),(13,23),(7,11)],gold)
  for x,y in [(11,11),(16,20)]:line([(x,y),(x+7,y-3)],bronze)
  gem(15,14,3)
  if k==3:
   shaft(3,12,10,5,bronze,gold);shaft(17,28,11,5,bronze,gold)
   poly([(15,15),(24,13),(29,22),(24,20),(23,25)],'#ac3043');oval(19,16,5,5,bronze);gem(19,16,4)
 if k==2:
  poly([(11,5),(20,5),(20,11),(27,17),(25,26),(17,29),(7,26),(5,17),(11,11)],'#61638d')
  oval(16,21,9,7,'#9c3428',light);oval(16,19,8,4,'#ff9225',gold)
  for y in [4,6,9,12]:line([(10,y),(21,y)],bronze,3);line([(11,y-1),(20,y-1)],light)
  line([(7,20),(8,17),(11,15)],ice,2);gem(18,20,4);spark(25,9)
 if k==4:
  oval(16,18,13,10,'#32436b');oval(16,14,13,10,'#7e97e5');oval(16,14,10,7,'#2e2145',ice);oval(16,16,8,4,(0,0,0,0))
  for x in [5,9,13,17,21,25]:
   y=26-int((x-15)**2*.05);line([(x-1,y),(x+1,y-3)],blue)
  poly([(17,21),(23,19),(24,26),(18,28)],gold);gem(20,23,2)
 if k==5:
  oval(16,24,11,5,bronze);oval(16,23,11,4,gold)
  for y in range(22,7,-2):oval(16,y,8,3,'#805976','#edbac8')
  oval(16,8,11,5,bronze);oval(16,7,11,4,gold,light);oval(16,6,4,2,ink);gem(16,17,4)
  line([(22,17),(27,19),(27,26),(30,27)],ice)
 if k in [6,7]:
  if k==7:
   for j in range(10):
    a=j*math.pi/5;line([(16,16),(16+13*math.cos(a),16+13*math.sin(a))],ink,6);line([(16,16),(16+13*math.cos(a),16+13*math.sin(a))],gold,4)
  oval(16,16,12,12,bronze);oval(15,15,11,11,gold,light);oval(15,15,9,9,'#443581' if k==6 else '#244361')
  if k==6:
   oval(14,15,7,7,'#fef1b0',None);oval(17,13,7,7,'#6557ba',None);spark(18,12);spark(24,5)
  else:
   for j in range(4):
    a=j*math.pi/2;line([(15,15),(15+9*math.cos(a),15+9*math.sin(a))],gold,2)
   gem(15,15,6,'#9c79ff')
  for x,y in [(5,15),(25,15),(15,5),(15,25)]:gem(x,y,2)
 return im
def save(k):
 t=ids[k];im=sprite(k);assert im.getbbox() and im.getpixel((0,0))[3]==0
 im.save(assets/f'textures/item/{t}.png')
 (assets/f'models/item/{t}.json').write_text(json.dumps(dict(parent='minecraft:item/handheld' if not k else 'minecraft:item/generated',textures=dict(layer0='tnc:item/'+t)),indent=2))
save(0)
if '--sample' in sys.argv:quit()
for i in range(1,8):save(i)
(assets/'lang/zh_cn.json').write_text(json.dumps(dict(zip(['item.tnc.'+i for i in ids],labels)),ensure_ascii=False,indent=2),encoding='utf8')
old=(root/'workshop.html').read_text(encoding='utf8')
pages,items,bio=json.JSONDecoder().raw_decode(old.split('const [pages,items,bio]=')[1])[0]
def img(t):return base64.b64encode((assets/f'textures/item/{t}.png').read_bytes()).decode()
rows=[
('mana_sawmill','任意原木 ×1 + 导魔枝 ×1',4,12,4,'副槽放导魔枝，主槽放原木。成熟绿脉枝剪一次得两枝和一粒种，可开两批。先留第二株供魔，或等浅魔池攒好 12 M 再剪。空副槽照旧锯板。',[]),
('mana_pulp_press','纸皮 ×1 + 旋页丝 ×1',4,16,4,'墨信树取纸皮，旋页蕨取丝。压机贴清水，副槽加丝才压纹。原来的甘蔗造纸保留。',[]),
('mana_extractor','导魔枝 ×1',3,15,3,'第二根导魔枝交给剥离台，留下能封存魔力的树脂。保留原有草木丝和药粉配方。',[]),
('','铭纹纸 ×2 + 琥珀灵漆 ×1 + 露丝 ×1',2,0,0,'工作台无序合成。垂露丝草的露丝负责导魔，纸张承载指令，灵漆保护纹路。',[1,2]),
('mist_loom','雾布 ×1 + 琥珀灵漆 ×1',2,24,5,'先将两份雾棉织成一份雾布（30 M、6 秒）。布进主槽，灵漆进副槽，织成耐磨传动带。',[2]),
('','魔法木棍 ×1 + 响绒 ×1 + 露丝 ×1',2,0,0,'工作台无序合成。先用基础牧务杖和魔法笼安置响铃羊，取得响绒再扩建。入门集息器不需要线轴。',[0]),
('magic_forge','折叶膜 ×1 + 昼夜砂 ×1 + 琥珀灵漆 ×1 + 曜纹金 ×1',2,120,6,'寻找温差折叶和昼夜砂穗。两枚透镜正好分别供日冕镜与月华盘使用。',[2]),
('magic_forge','星髓晶 ×1 + 术式卷轴 ×1 + 虹折片 ×1 + 雾纱传动带 ×1',2,240,8,'从低阶工坊回收整条加工线的价值。每批两件，优先留给转相仪与温养祭坛。',[3,4])]
delta={
0:'mana_pulp_press mana_extractor harvest_arm gentle_irrigator mana_cart_track mana_feed_plate seed_sorter meal_dryer',
1:'mana_lantern ward_bell seed_sorter mana_mirror',
2:'mana_valve radiant_basin bright_mana_lantern',
3:'mist_loom leyline_compass climate_lantern mana_valve arcane_sprinkler sky_mana_relay_ring',
4:'harvest_arm mana_cart_track meal_dryer mana_feed_plate living_mana_hood',
5:'beast_resonance_pedestal mana_incubator mana_pressure_tread',
6:'corona_focusing_mirror moon_tide_basin arcane_observatory star_mirror',
7:'elemental_phase_shifter spirit_nurture_altar abyss_mana_tower mana_relief_valve'}
replace=dict(line.split(' ',1) for line in """spirit_nurture_altar minecraft:crying_obsidian ×2
mist_loom 石砖 ×1
mana_pulp_press 石砖 ×1
mana_extractor 石砖 ×1
harvest_arm 石砖 ×1
gentle_irrigator 石砖 ×1
mana_cart_track 石砖 ×1
mana_feed_plate 石砖 ×1
seed_sorter 石砖 ×1
meal_dryer 石砖 ×1
mana_lantern 石砖 ×1
ward_bell 石砖 ×1
mana_mirror 石砖 ×1
radiant_basin 石砖 ×1
bright_mana_lantern 石砖 ×1
mana_valve 石砖 ×1
leyline_compass 紫水晶碎片 ×2
climate_lantern 石砖 ×1
sky_mana_relay_ring 紫水晶碎片 ×4
mana_incubator 石砖 ×1
arcane_observatory 紫水晶碎片 ×4
star_mirror 石砖 ×1
moon_tide_basin minecraft:prismarine_crystals ×4""".splitlines())
new={};changes={}
for i,t in enumerate(ids):
 device,mats,count,cost,secs,note,deps=rows[i]
 process=items[device][0] if device else '工作台'
 expr=mats+' ｜'+process+(' %s M · %s 秒'%(cost,secs) if cost else '')+' → '+str(count)
 targets=delta[i].split()
 for j,r in enumerate(rows):
  if i in r[-1]:targets.append(ids[j])
 new[t]=dict(name=labels[i],recipe=expr,uses=targets,inputs=[ids[j] for j in deps],machine=device,notes=note)
 items[t]=[labels[i],expr,note,img(t),[0,0]]
for i,ts in delta.items():
 for t in ts.split():changes.setdefault(t,[]).append(ids[i])
for t,adds in changes.items():
 before=items[t][1];a,b=before.split(' ｜');removed=replace.get(t)
 parts=a.split(' + ')
 if removed:parts.remove(removed)
 parts.extend(new[v]['name']+' ×1' for v in adds)
 assert len(parts)<=4 if '炉炼' in b else sum(int(x.split('×')[-1]) for x in parts)<=9,(t,parts)
 after=' + '.join(parts)+' ｜'+b
 changes[t]=dict(before=before,after=after,inputs=adds)
 items[t][1]=after
 items[t][2]+='　旧配方：'+before
for t in ids:items[t][2]+='　去向：'+'、'.join(items[k][0] for k in new[t]['uses'])
for k in ['mana_sawmill','mana_extractor','mana_pulp_press','mist_loom']:
 items[k][2]+='　新工艺：'+'；'.join(labels[i]+' ← '+items[ids[i]][1] for i,r in enumerate(rows) if r[0]==k)
items['oak_planks'][2]='保留普通锯木作便利功能。主线验收改为取得魔法木棍。'
items['verdant_branch']=['导魔枝','成熟绿脉枝 + 剪刀 → 2','剪完重新生长，第一枝锯棍、第二枝制漆。',base64.b64encode((root/'tech/assets/tnc/textures/item/aurum/verdant_branch.png').read_bytes()).decode(),[0,0]]
items['mana_sawmill'][2]='锯台靠浅魔池取能。单株蓄满一批约需 24 秒。'+items['mana_sawmill'][2].split('新工艺：')[1]+'。只放原木仍可锯板。'
pages[0][1]='第一批魔法木棍，先用两根架起压机和剥离台。'
pages[0][2]=[n if n[0]!='oak_planks' else [ids[0],*n[1:]] for n in pages[0][2]]
def chapter(title,desc,lines):
 nodes=[]
 for j,l in enumerate(lines):
  a=l.split();i=int(a.pop(0)) if j else 0
  for h,t in enumerate(a):
   x,y=(abs(i),(-1 if i>=0 else 1)*(h+1)) if j else (h,0)
   nodes.append([t,x,y,x if j else x-1,y-(1 if y>0 else -1) if j else 0])
 assert len(set((n[1],n[2]) for n in nodes))==len(nodes)
 return [title,desc,nodes]
pages.insert(1,chapter('枝与墨','一株两用 · 上方追溯原料，下方查看设备用途。新材料用青色角标。',[
'verdant_branch mana_sawmill arcwood_rod mana_pulp_press rune_vellum pattern_scroll mist_loom mist_belt harvest_arm',
'0 verdant_vein_seed fern shears','1 oak_log','2 mana_extractor amber_varnish','3 mana_basin','4 mana_lantern','5 dewgrass_thread','6 radiant_gold','7 mana_feed_plate','8 gentle_irrigator',
'-1 oak_planks','-2 seed_sorter','-3 paper','-4 ward_bell','-5 mana_valve climate_lantern','-6 chime_bobbin beast_resonance_pedestal','-7 meal_dryer','-8 mana_cart_track']))
pages[2][2].append(['chime_bobbin',4,-2,4,-1])
pages[3][2].extend([['eclipse_lens',1,-2,1,-1],['stellar_pinion',5,2,5,1]])
# Verify proposed gates recursively; existing gathering and unchanged recipes are external roots.
graph={k:v['inputs']+([v['machine']] if v['machine'] else []) for k,v in new.items()}
graph.update({k:v['inputs'] for k,v in changes.items()})
def visit(k,path):
 assert k not in path,path+[k]
 for c in graph.get(k,[]):visit(c,path+[k])
for t in graph:visit(t,[])
assert all(t not in changes for t in 'mana_sawmill mana_infuser mana_basin mana_thread dew_collector magic_forge'.split())
assert all(n[0] in items and items[n[0]][3] for _,_,ns in pages for n in ns)
(out/'plan.json').write_text(json.dumps(dict(materials=new,changes=changes,pages=pages),indent=2,ensure_ascii=False),encoding='utf8')
with (out/'recipes.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f);w.writerow(['ID','名称','现行','提案','说明'])
 for t in graph:w.writerow([t,items[t][0],changes.get(t,{}).get('before','新增'),items[t][1],items[t][2].split('旧配方')[0]])
print(len(changes),sum(len(p[2]) for p in pages))


html=Path('tools/workshop.template.html').read_text(encoding='utf8').replace('/*DATA*/',json.dumps([pages,items,bio],ensure_ascii=False))
html=html.replace('魔力科技</h1>','魔力科技 · 材料改版</h1>').replace('工坊札记','审阅提案　·　尚未安装').replace('金线为建议阅读顺序，竖线为材料与选修。','金线为阅读顺序，竖线为关联支线，实际用料见下方。').replace('magic_forge\',\'breath_collector','magic_forge\',\'arcwood_rod\',\'breath_collector').replace('show();draw(0)','show();draw(1)').replace('图标混用','8 种材料和 31 项配方变更为提案，其他图标混用').replace('第一株绿脉枝独立锯完一根原木','第一株绿脉枝独立锯完一根原木').replace('第一批六块木板','第一批四根魔法木棍').replace('锯木的 12 M 交给植物。','先蓄 12 M 再剪枝。首批用掉一根导魔枝，余下一根留给剥离台。')
html=html.replace('</style>','.fresh{outline:2px solid #74eada;box-shadow:0 0 17px #28efc852}.fresh span{color:#99fff1}.fresh.active{outline:3px solid white}#tray{display:flex;justify-content:space-evenly;margin:14px 0;background:#141e29;border:1px solid #36494e}#tray i{display:block;width:66px;aspect-ratio:1;image-rendering:pixelated;margin:auto;background-repeat:no-repeat}#tray button{font-size:13px;color:#aef7ed}#tray button:hover{background:#28444a}nav{gap:6px}#info{background:#171821;padding:14px}</style>').replace('class="node \'+(y?', 'class="node \'+(fresh.includes(t)?"fresh ":"")+(y?')
html=html.replace('<details open>','<div id=tray></div><details open>',1).replace('query.oninput=show;',"""const fresh="""+json.dumps(ids)+""";tray.innerHTML=fresh.map((t,i)=>'<button onclick="choose(fresh['+i+'])">'+pic(t)+items[t][0]+'</button>').join('');query.oninput=show;""")
html=html.replace('上方追溯原料，下方查看设备用途。新材料用青色角标。','点击下方八件新材料，查看工艺和用途。青框为新增。')
html=html.replace('r||a,t','r||a,t,a.split("旧配方")[0]').replace('材料索引','提案材料索引')
html=html.replace('第一批四根魔法木棍','第一批四根魔法木棍').replace('<details open><summary>开工','<details open><summary>第一轮扩建 · 用掉四根木棍</summary><table><tr><td>第一根 · 剥离台</td><td>另炼三枚灵纹铁，备一片紫水晶。把剪枝剩下的导魔枝分成三份琥珀灵漆。</td></tr><tr><td>第二根 · 纸皮压机</td><td>再炼三枚灵纹铁，带两份旋页丝，一份装机，一份配墨信树的纸皮，压出四张铭纹纸。</td></tr><tr><td>第三根 · 分拣器</td><td>留一张铭纹纸给分拣器。另取两张、灵漆一份和露丝一份，合出两个术式卷轴。一个卷轴装织机，另一个可做分流阀。剩一张纸留给魔导灯。</td></tr><tr><td>第四根 · 选方向</td><td>缺灌溉选轻灌器。想自动收割就先织雾纱传动带再做收获臂。想养异兽就等响铃羊产绒后制作线轴。三条任选。</td></tr></table></details><details open><summary>开工')
(out/'index.html').write_text(html,encoding='utf8')

