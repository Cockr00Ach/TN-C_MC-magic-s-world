from pathlib import Path
import zipfile,sys,json,re,collections,base64,csv
g=Path(sys.argv[1]);z=zipfile.ZipFile(g/'mods/tnc-1.0.0.jar');mc=zipfile.ZipFile(next(g.glob('*.jar')))
out=Path('questbook/dawn');src=Path('src/main/java/com/tnc/tnc/life/routes')
read=lambda k:json.loads(z.read(k))
cat=read('data/tnc/life_routes/catalogue.json')
lang=read('assets/tnc/lang/zh_cn.json')
kinds={a:(b,int(c),int(d)) for a,b,c,d in re.findall(r'\("([a-z_]+)","([^"]+)",(\d+),(\d+)\)',(src/'RouteKind.java').read_text(encoding='utf8'))}
recipes={}
for f in z.namelist():
 if not f.startswith('data/tnc/recipes/') or not f.endswith('.json'):continue
 v=read(f);o=v.get('result',{})
 if not isinstance(o,dict):continue
 a=collections.Counter()
 for i in ([v['key'][j] for j in ''.join(v['pattern']) if j!=' '] if 'pattern' in v else v.get('ingredients',[])):
  if isinstance(i,dict):a[i.get('item','#'+i.get('tag','?'))]+=i.get('count',1)
 if a:recipes.setdefault(o.get('item','').split(':')[-1],[]).append((a,o.get('count',1),v.get('mana',0),v.get('work_ticks',0),f))
names=dict(zip('iron_ingot brick cobblestone furnace copper_ingot amethyst_shard glass_bottle bucket dirt shears fern string stone_bricks clay_ball iron_axe glass stick stone oak_log oak_planks gold_ingot diamond paper quartz'.split(),'铁锭 红砖 圆石 熔炉 铜锭 紫水晶碎片 玻璃瓶 铁桶 泥土 剪刀 蕨 线 石砖 黏土球 铁斧 玻璃 木棍 石头 橡木原木 橡木木板 金锭 钻石 纸 下界石英'.split()))
def name(k):
 t=k.split(':')[-1]
 return kinds[t][0] if t in kinds else names.get(t,lang.get('item.tnc.'+t,lang.get('block.tnc.'+t,k)))
def recipe(t):
 return ' / '.join(' + '.join(name(i)+' ×'+str(n) for i,n in a.items())+(' ｜炉炼 %d M · %g 秒'%(m,w/20) if m else ' ｜工作台')+' → '+str(c) for a,c,m,w,f in recipes.get(t,[]))
def icon(t):
 p=out/f'tech/assets/tnc/textures/item/aurum/{t}.png'
 if not p.exists():p=Path(f'src/main/resources/assets/tnc/textures/item/{t}.png')
 if t=='furnace':t='furnace_front'
 if t=='magic_soil_source':t='dirt'
 if p.exists():b=p.read_bytes()
 else:
  for jar,ns in [(z,'tnc'),(mc,'minecraft')]:
   for folder in ['item','block']:
    path=f'assets/{ns}/textures/{folder}/{t}.png'
    if path in jar.namelist():return base64.b64encode(jar.read(path)).decode()
  m=read(f'assets/tnc/models/item/{t}.json')
  uv=m['elements'][0]['faces']['north']['uv']
  print(t,uv)
  return [base64.b64encode(z.read('assets/tnc/textures/block/route_goods.png')).decode(),uv]
 return base64.b64encode(b).decode()
pages=[
('炉火与绿脉','让第一株绿脉枝独立锯完一根原木。先找湿林，育苗时再去筑炉。',[
'iron_ingot forge_firebrick magic_forge spirit_iron dew_collector mana_thread mana_basin mana_sawmill oak_planks',
'0 shears fern verdant_vein_seed','1 brick cobblestone','2 forge_core amethyst_shard copper_ingot','3 mana_meter glass','4 mana_infuser mana_bottle magic_soil_source','5 string','6 clay_ball','7 iron_axe','8 oak_log',
'-1 furnace','-2 forge_exhaust','-4 flowing_mana_bucket bucket','-5 stone_bricks','-6 mana_lantern','-7 mana_pulp_press paper','-8 mist_loom']),
('牧场与工坊','把兽栏、餐桌与药房接进同一座工坊。先看产量，再决定扩建哪条支线。',[
'pasture_staff empty_breath_jar breath_collector radiant_gold beast_resonance_pedestal radiant_thread radiant_basin mana_valve carved_mana_platter',
'0 pasture_cage','1 mana_incubator','2 color_target','4 mana_feed_plate','3 gold_ingot','5 dewgrass_thread mana_mirror','6 foldleaf_film climate_lantern gentle_irrigator','7 shadow_hour_petal seed_sorter harvest_arm','8 meal_dryer',
'-1 ward_bell','-2 mana_cart_track','-3 mana_extractor elemental_igniter','-4 elixir_fumigator','-5 leyline_compass','-6 bright_mana_lantern','-7 arcane_sprinkler','-8 quartz']),
('星髓与远境','让工坊支撑王杖温养与异界据点。天象、生态、交通各自独立选修。',[
'diamond star_marrow star_thread star_basin elemental_phase_shifter spirit_nurture_altar abyss_mana_tower dimensional_mana_prism singularity_mana_core',
'1 star_mirror','2 storm_crown_tip geothermal_mana_core','3 cycle_sandgrain corona_focusing_mirror','4 arcane_observatory','5 moon_tide_basin','6 abyss_tower_brick','7 sky_mana_launch_ring sky_mana_relay_ring','8 aurora_wings',
'-1 ecology_restraint_cage','-2 mana_pressure_tread','-3 mana_spray_provoker','-4 living_mana_hood','-5 accessory_charger','-6 mana_relief_valve','-7 collapsed_mana_singularity'])]

notes=dict(line.split(' ',1) for line in """iron_ingot 先留两锭打剪刀。另备十二锭炼灵纹铁，三锭做桶、三锭做铁斧。若做检流尺再加一锭。
shears 两铁锭斜放成剪刀。进森林找矮蕨，选下雨淋到的，或蕨下方土块侧面贴水的。
fern 手持剪刀右键蕨，每隔两秒试一次。有效采样每次一成机会，第十次保底。看不到计数时检查群系和水位。
verdant_vein_seed 一次取两粒。一粒留作集露盏，另一粒种在灌溉的魔法土上。成株每两秒存 1 M，最多 40 M。剪枝会取走两根导魔枝和一粒种子，植株回到生长期。
forge_firebrick 红砖用黏土球烧。炉身用 24，炉口用 8，排烟顶用 7。做十批共 40 块，余一块。
magic_forge 按三层搭 3×3。底层铺满九砖。中层中心炉核，正面中间炉口，其余七砖。顶层中心排烟顶，周围八砖。右键炉口，先用自身魔力，每次最多 25 M。
spirit_iron 首炉放铁锭，空炉至少按三次注魔，累计够 60 M。第一批做十二枚，四台设备各用三枚。检流尺另算。
mana_infuser 潜行右键开面板，分次放玻璃瓶和空桶。空手按住右键，每秒转入 5 M。做一瓶一桶共需 500 M，可以分段恢复后再注。
mana_bottle 玻璃瓶在注能台充入 100 M。先把这瓶留给土源。
magic_soil_source 工作台中间一瓶满魔力，外围八块泥土。放在田边，约十秒后检查周围土壤。此图以泥土示意。
flowing_mana_bucket 空桶在注能台充 400 M。倒在土源旁，土层同高或高一格，水平各方向八格内有效。普通水只用于湿林采样。
dew_collector 同一玩家种植并放盏。盏检查周围 3×3×3，根贴盏最稳。收集上限 4 M/s。留一株常年不剪，另一片再取枝。
mana_thread 盏、晶纤、浅魔池、晶纤、锯台依次贴面。晶纤可转弯，分叉用阀。接回炉口才能替代手动注魔。
mana_basin 先不放原木，观察池中余额上升。若一直为零，依次查植株成熟、灌溉、归属、盏和线路。
mana_sawmill 放一根橡木原木，耗 12 M，工作四秒出六块木板。单株从零攒够这笔魔力理论上需要 24 秒，慢在供给时加种比换线更有用。
oak_planks 验收建议采用锯台真实加工记录。原版木板也能手搓，不能用背包里有木板代替验收。
mana_meter 先看盏，再看储池，最后看设备。盏有余量而池不涨，查线路。池空而机器间歇工作，先扩产。
mana_pulp_press 紧贴清水，放两根甘蔗或潮苇茎，16 M、四秒出三张纸。
mist_loom 两份雾棉纤维、帆纤维或草木魔力丝，选同一种。30 M、六秒织出雾布。
meal_dryer 放一份饱食值至少六的食物，旁放纸，24 M、六秒制旅粮。
pasture_staff 先安置并亲喂自己的异兽，用杖选兽再点集息器。下方图鉴可查每种饲料。
breath_collector 绑定的异兽需在十二格内。检查采集方向，给兽充能时线路方向相反。储魔鲸不能当无限魔源。
color_target 曳彩角羚走色靶支线，单独布置接收端。
beast_resonance_pedestal 贴集息器或色靶放置。亲手喂食后等异兽实际供魔，一次照料对应一份凝结。
mana_mirror 用检流尺潜行右键依次选两面镜，直线无遮挡。普通十二格，远折二十四格，混搭按短的一端。
climate_lantern 围出九乘九封闭温室，检查墙面和屋顶，再看护候状态。
mana_extractor 一份原料，15 M、三秒提纯。把草木魔力丝送到织机，或将药材送到药房。
elemental_igniter 贴药锅放，左拍加火，右拍降温，每次 5 M，温度变化六十。
elixir_fumigator 一份药消耗 40 M，十秒作用于三乘三范围。
leyline_compass 存够 200 M 再寻迹，F8 看三十秒指引。
carved_mana_platter 摆入二至九味食材，按 F8 看五行生克，空手装盘。建议以做出一餐收尾，保留独立的料理发展线。
elemental_phase_shifter 左槽放元素信物，太阳或太阴魔力等量转为对应元素，信物不消耗。
spirit_nurture_altar 放入王杖，供给匹配元素至一万 M，持下界之星、龙息或突破核右键觉醒。仅法师选修。
abyss_mana_tower 预留每秒 100 M 维护费，再考虑跨维输出。目标是在无魔区维持半径 48 格的绿洲。
dimensional_mana_prism 契约选项消耗当前生命的九成换棱镜。主世界塔旁四格内放一面，检流尺潜行选中后再点异界另一面。
collapsed_mana_singularity 查虚空吞噬者的掉落逻辑。不要把普通熔炼或任意击杀写成获取条件。
accessory_charger 普通饰品最高每秒 16 M，机铠最高 128 M。检查全程最窄的一段线路。""".splitlines())
products={i['product']:i for i in cat['magic']}
data=[];items={}
for title,sub,lines in pages:
 nodes=[]
 for j,line in enumerate(lines):
  words=line.split();i=int(words.pop(0)) if j else 0
  for h,t in enumerate(words):
   x,y=(abs(i),(-1 if not line.startswith('-') else 1)*(h+1)) if j else (h,0)
   parent=(x,y-(1 if y>0 else -1)) if j else (x-1,0)
   nodes.append([t,x,y,*parent])
   a=notes.get(t,'')
   for mat in [t]+[m.split(':')[-1] for r in recipes.get(t,[]) for m in r[0]]:
    if mat in products:
     v=products[mat];a+=' '+name(mat)+'取自'+v['name']+'。'+v.get('discovery','')
   items[t]=[name(t),recipe(t),a,icon(t),kinds.get(t,['',0,0])[1:]]
 assert len(set((n[1],n[2]) for n in nodes))==len(nodes)
 data.append([title,sub,nodes])
assert set(kinds)<=items.keys()
print(len(items),[k for k,v in items.items() if not v[3]])
with (out/'workshop.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f);w.writerow('篇 ID 列 行 引导起列 引导起行 名称 材料与产量 玩法 资源'.split())
 for title,_,nodes in data:
  for n in nodes:w.writerow([title,*n,*items[n[0]][:3],';'.join(r[-1] for r in recipes.get(n[0],[]))])
bio=[[i['name'],name(i['product']),i.get('discovery',''),i.get('use','')] for i in cat['magic']]+[[i['name'],name(i['food']),name(i['product']),i['role']] for i in cat['animals']]
(out/'workshop.html').write_text(Path('tools/workshop.template.html').read_text(encoding='utf8').replace('/*DATA*/',json.dumps([data,items,bio],ensure_ascii=False)),encoding='utf8')

