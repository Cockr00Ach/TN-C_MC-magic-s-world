from pathlib import Path as P
import sys,json,re,zipfile,collections,csv,tomllib,html
out=P(__file__).resolve().parent
root=out.parents[1]
g=P(sys.argv[1])
j=root/'src/main/java/com/tnc/tnc/journey'
d=root/'src/main/resources/data/tnc/commissions'
a={p.stem:json.loads(p.read_text('utf8')) for p in sorted(d.glob('*.json'))}
a={k:v for k,v in a.items() if not v.get('retired')}
for i,t,b,s,l,c,x,r in re.findall(r'new Offer\("(.+?)", "(.+?)", "(.+?)",\s*"(.+?)", (\d+), (\d+), (\d+), (\d+)\)',(j.parent/'adventure/BossCommissions.java').read_text('utf8')):
 a[i]=dict(title=t,story=s,kind='special',target=b,level=int(l),coins=int(c),xp=int(x),reputation=int(r),count=1)
expedition={}
with (out.parent/'commission-curation/新增远征委托.csv').open(encoding='utf-8-sig') as source:
 plans={r[1]:r for r in list(csv.reader(source))[1:]}
for file in sorted((root/'expedition/resources/data/tnc/commissions').glob('*.json')):
 offer=json.loads(file.read_text('utf8'))
 assert file.stem not in a and offer['title'] in plans
 expedition[offer['title']]=file.stem
 a[file.stem]=offer
mods=[];lang={};sites={};adv={};owners={};support=collections.defaultdict(set)
jars={f.name:f for f in (g/'mods').glob('*.jar')}
for pending in sys.argv[2:]:
 f=P(pending)
 if f.suffix!='.jar' or not f.is_file():raise ValueError(pending)
 jars[f.name]=f
for f in sorted(jars.values(),key=lambda f:f.name.lower()):
 with zipfile.ZipFile(f) as z:
  names=z.namelist()
  raw=z.read('META-INF/mods.toml').decode('utf-8-sig','replace') if 'META-INF/mods.toml' in names else ''
  try: meta=tomllib.loads(raw)['mods']
  except Exception:meta=[dict(modId=m) for m in re.findall(r'(?m)^\s*modId\s*=\s*"([\w.-]+)"',raw.split('[[dependencies')[0])]
  if not meta and 'fabric.mod.json' in names:
   try:
    m=json.loads(z.read('fabric.mod.json'));meta=[dict(modId=m['id'],displayName=m.get('name',m['id']),description=m.get('description',''))]
   except Exception:pass
  ids=[m['modId'] for m in meta]
  for mid in ids:owners[mid]=f.name
  desc=' / '.join(' '.join(str(m.get('description','')).split()) for m in meta)
  mods.append((f.name,ids,' / '.join(m.get('displayName',m['modId']) for m in meta),desc))
  for n in names:
   if n.endswith('/lang/zh_cn.json'):
    try:lang.update(json.loads(z.read(n).decode('utf-8-sig')))
    except Exception:pass
   m=re.fullmatch(r'data/([^/]+)/(worldgen/structure|worldgen/biome|advancements|recipes|loot_tables/entities)/(.+)\.json',n)
   if not m:continue
   ns,cat,path=m.groups();key=ns+':'+path
   if cat.startswith('worldgen'):sites[key]=cat.split('/')[-1]
   if cat=='advancements' and not path.startswith('recipes/'):
    try:
     obj=json.loads(z.read(n));dis=obj.get('display')
     if dis:adv[key]=dis
    except Exception:pass
   if cat=='loot_tables/entities':support[f.name].add(path)
for p in (g/'kubejs/data').glob('*/worldgen/*/*.json'):
 if p.parent.name in ('structure','biome'):sites[p.parents[2].name+':'+p.stem]=p.parent.name
route={}
dim={'WORLD':'主世界','NETHER':'下界','TWILIGHT':'暮色森林','AETHER':'天境','"minecraft:the_end"':'末地','"jerotesvillage:second_round_world"':'二轮世界'}
for k,w,i,t in re.findall(r'site\("([^"]+)",([^,]+),"([^"]+)"(?:,"([^"]+)")?\)',(j/'CommissionRoutes.java').read_text('utf8')):
 route[k]=(dim[w],i,t)
for k,i,t in re.findall(r'dungeon\("([^"]+)","([^"]+)","([^"]+)"\)',(j/'CommissionRoutes.java').read_text('utf8')):
 route[k]=('主世界','tnc:dungeon_gate_'+i,t)
for k,v in a.items():
 if v['kind'] in ['structure','biome','ride']:route.setdefault(k,('主世界',v['target'],''))
native=set(route)
names=dict(x.split('=',1) for x in """sealed_echo_vault=封印密窟 ancient_city=远古城市 amethyst_nest=紫水晶巢穴 ruined_citadel=废墟城堡 burning_arena=燃烧竞技场 sunken_city=沉沦之城 frosted_prison=苦寒监牢 soul_black_smith=灵魂锻造厂 cursed_pyramid=被诅咒的金字塔 lich_tower=巫妖塔 hydra_lair=九头蛇巢穴 labyrinth=地下迷宫 knight_stronghold=哥布林骑士要塞 dark_tower=黑暗塔 yeti_cave=雪怪洞穴 aurora_palace=极光宫殿 final_castle=最终城堡 ogre_kings_quarry=王室采石场 maze=教团迷宫 underground_cabin=地下小屋 bronze_dungeon=青铜地牢 gold_dungeon=黄金地牢 silver_dungeon=白银地牢 brass_dungeon=黄铜地牢 platinum_dungeon=白金地牢 frostmaw_spawn=霜喉栖地 umvuthana_grove=日祭林地 stonecrest_fortress=石冠堡垒 final_terminal=终末永狱 obsidiceratops=黑曜角龙围栏 crater=陨坑 amber_fossil=琥珀化石 pipes=废弃管路 gingerbread_town=姜饼镇 dwarf_village=地下矮人村 elden_coastal_castle=滨海旧堡 crag_gardens=峭壁花园 village=外地矮人盟镇 abandoned_village=废弃矮人村 ship=冰封海船 blighted_shack=朽坏木屋 crypt=墓穴 sorcerous_keep=巫师堡垒 wind_shrine=烈风神龛 weeping_witch_forest=垂泪女巫森林 howling_peaks=呼啸山峰 magnetic_caves=磁力洞穴 ogre_kings_fort=食人魔王堡 ogre_outpost_plains=平原食人魔哨站 primordial_caves=原始洞穴 rainbow_beach=彩虹海滩 red_rock_valley=红岩谷 tunnel_gore_lair_x=骸骨巢道 shattered_glacier=破碎冰川 fantasy_tavern=野外酒馆 toxic_caves=毒性洞穴""".split())
for line in """主世界 mowziesmobs:wrought_chamber 锻铁密室 wroughtnaut
暮色森林 twilightforest:naga_courtyard 纳迦庭院 naga
主世界 cataclysm:ancient_factory 远古工厂 harbinger
主世界 bosses_of_mass_destruction:lich_tower 巫妖高塔 night_lich
下界 bosses_of_mass_destruction:gauntlet_arena 铁掌竞技场 nether_gauntlet
末地 bosses_of_mass_destruction:obsidilith_arena 黑曜巨石柱竞技场 obsidilith
主世界 bosses_of_mass_destruction:void_blossom 虚空之花洞窟 void_blossom
主世界 aquamirae:ship 冰封海船 cornelia
主世界 minecraft:deep_frozen_ocean 冰冻深海 maze_mother
下界 goety:black_assembly 黑暗集会 goety_black_assembly
主世界 goety:crypt 墓穴 goety_buried_studies
下界 minecraft:fortress 下界要塞 goety_wither_necromancer
主世界 minecraft:stronghold 要塞（末地传送门） dragon
末地 minecraft:end_highlands 末地高地 archie_ender creature_dreamweaver_watch creature_solis_watch dog_slayer
主世界 alexscaves:underground_cabin 地下小屋 cave_chart
主世界 alexscaves:abyssal_chasm 深渊海沟 hullbreaker deep_one_trade deep_one_helpful cave_abyss_altar cave_abyss_capture
主世界 alexscaves:candy_cavity 糖果洞穴 gum_worm cave_candy_fish cave_candy_hook
主世界 alexscaves:forlorn_hollows 荒寂洞窟 forsaken
主世界 alexscaves:primordial_caves 原始洞穴 prehistoric_watch primordial_raptor_observe cave_ancient_dinosaur
主世界 alexscaves:magnetic_caves 磁力洞穴 cave_magnetic_rail
主世界 alexscaves:toxic_caves 毒性洞穴 hi_caves_observe_nuclear
主世界 dwarfs_tyranny:village 外地矮人盟镇 dwarfs_tyranny_gas dwarfs_tyranny_tank dwarfs_tyranny_mole
主世界 kingsandmonsters:ogre_kings_quarry 王室采石场 bog_iron_sample
主世界 minecraft:swamp 沼泽 mud_hydra marsh_flag_watch mireheart quick_kill_slime quick_delivery_slime_ball
主世界 minecraft:mangrove_swamp 红树林沼泽 peligoro_marsh_traverse
主世界 minecraft:desert 沙漠 peligoro_gt quick_kill_husk
主世界 minecraft:badlands 恶地 peligoro_klifto_bond
主世界 minecraft:river 河流 peligoro_river_nose quick_kill_drowned
主世界 minecraft:beach 沙滩 peligoro_sandy_shore
主世界 minecraft:taiga 针叶林 wild_fox
主世界 minecraft:plains 平原 wild_horse mudsnout_boar
主世界 minecraft:savanna 热带草原 animalia_hippo animalia_watermelon elephant_herd_watch
主世界 minecraft:jungle 丛林 jaguar_forest_watch
主世界 minecraft:warm_ocean 暖水海洋 archie_coral archie_master
主世界 minecraft:lush_caves 繁茂洞穴 archie_lush
主世界 minecraft:deep_dark 深暗之域 archie_sculk
主世界 minecraft:village_plains 平原村庄 raid_freakager raid_magispeller raid_spiritcaller village_guard
主世界 minecraft:mineshaft 废弃矿井 quick_kill_cave_spider
主世界 minecraft:stronghold 要塞 quick_kill_silverfish
主世界 minecraft:swamp_hut 沼泽小屋 quick_kill_witch
主世界 minecraft:snowy_plains 积雪的平原 quick_kill_stray
天境 aether:skyroot_meadow 天根草甸 aether_moa""".splitlines():
 w,i,t,*ks=line.split()
 for k in ks:
  assert k in a
  route[k]=(w,i,t)
for x in 'stronghold fortress village_plains mineshaft swamp_hut ancient_city'.split():sites['minecraft:'+x]='structure'
for x in 'end_highlands swamp mangrove_swamp desert badlands river beach taiga plains savanna jungle warm_ocean lush_caves deep_dark snowy_plains'.split():sites['minecraft:'+x]='biome'
other={}
for line in """末地 中心岛·返回传送门 dragon
下界 使徒召唤仪式 goety_apostle
自选 远离住宅的召唤空地 wither
主世界 天然洞厅·无固定建筑 marsh_nehemoth skarrier_wretch rocklamp moonlamp
主世界 地底矿道·非固定刷新 yazz_excavator
主世界 焦土龙巢·查看地表焦痕 wild_fire_dragon
主世界 冰龙巢·寒地冰面 wild_ice_dragon
主世界 雷龙巢·风暴巢地 wild_lightning_dragon
墨境 玄翎墨鹤战场 ink_crane
墨境 墨渊水域 ink_drake
风系试场 苍岚战场 canglan_warlord
火系试场 巨龟战场 volcanic_tortoise
雪原 霜星剧情遭遇 torches_frost_nova
待核 爱国者剧情战场 torches_patriot
主世界 暖区河岸·鳄鱼巢 animalia_croc animalia_egg_keeper
主世界 归岚罗盘前往迎风群岛 windward_isles""".splitlines():
 w,t,*ks=line.split()
 for k in ks:other[k]=(w,t)
for k in ['mebahel_armed_oath','mebahel_companion','mebahel_no_banner']:route[k]=route['village_guard']
for k in ['cave_submarine','cave_submarine_repair']:route[k]=route['hullbreaker']
for k in ['goblin_patrol','expedition_record']:route[k]=route['desert_survey']
for k in ['creature_detritus_watch']:other[k]=('主世界','天然洞穴')
for k in ['creature_mockingbird','creature_vertigo_watch','animalia_rhino_watch','stream']:other[k]=('主世界',a[k]['story'].split('，')[0][:16])
draft={
'leviathan':'潜水员把下潜绳收回来时，绳头已被咬断。先将守卫者之眼摆在工作台中央，外圈铺八枚海晶碎片，制成深渊祭品。带足水下呼吸药水，沿沉沦之城找到深渊祭坛，献上祭品。利维坦离水便不受伤，在水中侧移避开触手，参与击败它后再沿标记上浮。',
'cornelia':'沉船上藏着船长最后一道命令。先搜冰封海船，把贝壳号角带回寒冰迷宫的水边。找一段能从水里爬回冰面的缓坡，等同伴到齐再吹响号角。听见回声别急着走，击败现身的船长科妮莉亚才算结案。',
'maze_mother':'从冰缝下潜前，先把出口上方的冰打通，在冰沿留一盏灯。带好水肺，沿冰下水道找迷宫之母。触须挡住回程就绕到侧面，药效快尽时循灯上浮。击败迷宫之母即可，船长的贝壳号角留给另一趟远航。',
'frozen_ship_visit':'先顺着冰脊找露出冰面的桅杆，从破口踏进船舱，在舱内停一息。协会只要一份到访记录。若搜出贝壳号角，先收进包里，接到「冰船的最后一声号令」再带到寒冰迷宫水边吹响。',
'yazz_twisted':'石印要由活人揭开。进入封印密窟，在强化深板岩旁清出一片干燥的平地，主手持回响碎片，潜行右键石印。若已有扭曲监守者在场，便收起碎片。退到能侧移的通道迎战，参与击败它再回报。',
'dragon':'循要塞的石砖走廊找传送门房，按本包的门框要求补齐眼睛。过门后先从落脚台登上末地中心岛，射掉塔顶水晶，铁笼内的留到能安全登塔时再拆。龙落在岛心祭坛时绕开吐息攻头，击败末影龙后再走返回传送门。',
'wither':'请把试场留在屋舍之外。以四块灵魂沙立成丁字，横梁两侧下方留空，再将三颗凋灵骷髅头颅排在梁上。放下最后一颗就撤入掩体，等蓄力爆炸结束再出手。半血后箭矢难以奏效，换近战完成讨伐。',
'knight_phantom':'黑森林的石门要认得一件战利品。带上暮色首领的战利品，把它放上入口底座，待屏障退去再下楼。沿岔道留下火把，找到骑士墓室。看准显形的幻影骑士再出手，留心从侧墙穿出的同伴。',
'alpha_yeti':'先检查暮色进度，若暴雪仍在阻路，回头补上恶魂高塔的战果。沿雪坡找到洞口，进洞后避开正中的空地。雪怪首领跃起时向外撤，抬头避开落冰，等它坐倒喘息再近身。普通雪怪不计入这份悬赏。',
'remnant':'在金字塔外先备一把刷子。进入遗址留意可疑的沙子，逐块刷出藏物，找到沙漠项链再走向沉睡的远古遗魂。手持项链对它使用，立刻离开正前方，绕开冲撞和踩踏。唤醒只是开始，待讨伐记入手册再收队。',
'deep_dark_city':'城墙外的幽匿只说明你走近了。带羊毛和锄头，沿羊毛路潜行进城，在廊道里稍停，看手册是否记下到访。若仍无记录，沿墙走进下一座建筑。无需开箱或惊动监守者。',
'animalia_egg_keeper':'岸边的小窝最怕一脚踩空。先等亲鳄游远，再贴着岸边潜行，按住潜行键亲手挖下鳄鱼卵，拾起完整的蛋。核对 Animalia 的取卵进度，单从别人的箱子里取一枚蛋无法代替亲手采卵。',
'mudsnout_boar':'带一把橡实去找没有骑手的泥鼻野猪，挑定同一头，亲手分几次喂给它。轮流投喂会让它重新认人，同行者暂且收起口粮。等它真正接受驯养、亮起交友进度，再回委托栏领报酬。',
'wild_fox':'在针叶林找两只成年狐狸，蹲下接近，别追着它们跑。用围栏留出一小片空地，亲自给两只各喂一份甜浆果或发光浆果。等幼狐出生，检查手册再撤围栏。带回野外遇到的幼狐不能替代繁育。',
'wild_horse':'空手骑上成年马，被掀下来就再试，直到两匹马都愿意让你坐稳。把它们牵到同一片围场，亲自给每匹各喂一根金胡萝卜或一个金苹果。看见小马出生再查手册，两匹亲马只驯服还不够。',
'hi_caves_observe_nuclear':'穿好防辐射装备，先在岩壁转角记好退路。在十二格内正面看清活着的核爆苦力怕，视线别被石块遮住，停一息便可核对记录。无需等它充能，听见危险动静就退到岩壁后。',
'deep_one_helpful':'第一次交换只算彼此打过照面。沿海沟找到深潜者的祭坛，带足珍珠，分次向它们献礼，留出取走回礼的空隙。别让随行者误伤对方。等关系升到友善、对应进度亮起，再把这趟见闻带回去。',
'windward_isles':'把指南针、紫水晶碎片、羽毛与末影之眼制成归岚罗盘。出发前挑一处安全的落脚点，再手持罗盘使用。抵达迎风群岛后先核对到访记录，别把罗盘留在岛上，返程还要再用一次。'}
def goal(v):
 t=v['target'];return v.get('goal') or lang.get('entity.'+t.replace(':','.'),t)
rules=dict(item='主背包持有指定物品，不扣除',boss='接单后参与击败指定首领，核对参战记录',special='酒馆委托栏潜行右键备案，参与击败，再潜行右键交差',kill='接单后击杀指定目标',delivery='放在主背包，交单扣除实物',observe='活体正面无遮挡，距离不超过12格，停留一秒',structure='本人进入结构范围，停一秒核对',biome='本人进入指定群系，留意地下高度',ride='本人骑马、驴或骡进入指定群系',stream='双脚踏入指定溪流',floor='按通关层数累计',advancement='本人取得指定进度，已达成可识别',breed='本人促成幼崽出生')
def label(x):
 if isinstance(x,dict):return x.get('text') or lang.get(x.get('translate'),x.get('translate',''))
 return str(x or '')
def row(k,v):
 t=v['target'];kind=v['kind'];ns=t.split(':')[0] if ':' in t else 'tnc'
 w,name=other.get(k,('不限地点' if kind in ['delivery','kill'] else '依流程','交付实物' if kind=='delivery' else '野外遭遇' if kind=='kill' else '见行程'))
 mode='无固定目标' if k not in other else '需核实入口';i=''
 if k in route:
  w,i,name=route[k];mode='群系' if sites[i]=='biome' else '结构'
  name=lang.get(sites[i]+'.'+i.replace(':','.'),name or names.get(i.split(':')[1],i))
 if k.startswith('exp_'):
  plan=plans[v['title']]
  w,name=plan[3],plan[5]
  if plan[6] in sites and plan[6] in v['story']:
   i=plan[6];mode='群系' if sites[i]=='biome' else '结构'
 text=draft.get(k,v['story'])
 if kind=='observe' and k not in draft:text+='在十二格内正对活体，视线无遮挡，停一息核对手册。'
 if i and not k.startswith('exp_'):text=f'【{w} · {name}】探险者指南针切到{mode}，搜「{i}」。'+text
 boss=lang.get('entity.'+t.replace(':','.'),v.get('goal',t)) if kind in ['special','boss'] else {'dog_slayer':'神明吞噬者','ender_warden_awakening':'末影监守者','mireheart':'泥沼沉响'}.get(k,'')
 return [ns,v['title'],w,name,mode,i,boss,text,rules[kind],goal(v),t,v['count'],v['level'],v['coins'],v['xp'],v.get('reputation',''),'特别' if kind=='special' else '讨伐' if v.get('quick') else '常规',kind,k,v['story'],'手册路线' if k in native else '建议起点' if i else '按操作触发或待核','重写' if k in draft else '原文短，待细化' if len(v['story'])<60 and not v.get('quick') else '待复核',owners.get(ns,'原版' if ns=='minecraft' else '')]
lang.update({'entity.minecraft.ender_dragon':'末影龙','entity.minecraft.wither':'凋灵','entity.fromtheshadows.nehemoth':'Nehemoth','entity.skarrier_mobs.wretch':'洞穴饿鬼','entity.twilight_endgame.ruler_of_the_land':'领土统治者'})
rows=[row(k,v) for k,v in a.items()]
def csvout(file,table):
 with (out/file).open('w',encoding='utf-8-sig',newline='') as f:
  csv.writer(f).writerows(table)
head='目标域 委托 维度或起点 地名或线索 指南针模式 搜索ID 首领 建议刊文及流程 交差判定 目标 目标ID 数量 等级参数 铜 经验 特别声望 分类 判定类型 委托键 当前原文 定位依据 编辑状态 来源JAR'.split()
assert len(set(r[18] for r in rows))==len(a) and all(len(r)==len(head) for r in rows)
for r in rows:
 if r[5]:assert r[5] in sites and r[5] in r[7] and r[3]
csvout('委托总表.csv',[head]+rows)
cur=out.parent/'commission-curation'
extra={}
if (cur/'实装模组排查.csv').exists():
 with (cur/'实装模组排查.csv').open(encoding='utf-8-sig') as f:extra={x['JAR']:x for x in csv.DictReader(f)}
mh=['模组','标识','直接关联','委托','首领','结构与群系','可见进度示例','实体掉落表线索','模组自述','文件','复核分流']
mr=[]
for f,ids,n,desc in mods:
 q=[r for r in rows if r[-1]==f]
 ss=[i for i in sites if i.split(':')[0] in ids]
 aa=[label(x.get('title')) for i,x in adv.items() if i.split(':')[0] in ids]
 mr.append([n or f,', '.join(ids),len(q),'、'.join(r[1] for r in q),'、'.join(r[6] for r in q if r[6]),'、'.join(ss),'、'.join(aa[:10]),'、'.join(sorted(support[f])),desc,f,extra.get(f,{}).get('分流','待核')])
mr.sort(key=lambda r:-r[2])
csvout('模组覆盖.csv',[mh]+mr)
ah=['目标域','进度标题','玩法线索（原文或翻译键）','进度ID','直接命中委托','显示类型']
ar=[[k.split(':')[0],label(v.get('title')),label(v.get('description')),k,'、'.join(r[1] for r in rows if r[10]==k and r[17]=='advancement'),v.get('frame','task')] for k,v in adv.items()]
ar.sort(key=lambda r:(not r[4],r[5]!='challenge',r[0]))
csvout('进度线索.csv',[ah]+ar)
sh=['目标域','地名参考','模式','搜索ID','关联委托']
sr=[[i.split(':')[0],lang.get(t+'.'+i.replace(':','.'),next((r[3] for r in rows if r[5]==i),i.split(':')[1])),'结构' if t=='structure' else '群系',i,'、'.join(r[1] for r in rows if r[5]==i)] for i,t in sites.items()]
sr.sort(key=lambda r:(not r[4],r[0]))
csvout('地点索引.csv',[sh]+sr)
tabs=[['委托',head,rows,[1,0,2,3,4,5,6,7,8,12,13,14]],['首领',head,[r for r in rows if r[6]],[6,1,2,3,4,5,7,8]],['模组',mh,mr,[0,2,3,4,6,10]],['地点',sh,sr,[0,1,2,3,4]],['玩法线索',ah,ar,[0,1,2,3,4]]]
drafts={}
dh=['模组','委托名']
for name in ['模组深挖与委托.csv','新增远征委托.csv']:
 if not (cur/name).exists():continue
 with (cur/name).open(encoding='utf-8-sig',newline='') as f:
  source=csv.reader(f)
  header=next(source)
  for field in header[2:]:
   if field not in dh:dh.append(field)
  for row in source:
   if not row:continue
   if len(row)!=len(header):raise ValueError((name,row[:2]))
   entry=drafts.setdefault(tuple(row[:2]),dict(zip(dh[:2],row[:2])))
   entry.update(zip(header[2:],row[2:]))
   if name=='新增远征委托.csv':
    entry['批次']='新增远征'
    if row[1] in expedition:
     active=a[expedition[row[1]]]
     entry[dh[2]]='已装入·待实测'
     entry[dh[12]]=active['kind']
     entry[dh[13]]=active['target']
if drafts:
 dh.append('接入核对')
 blockers={
  'Hands-On Delight':'需识别现场烹饪动作和操作者，普通工作台合成或拿到成品不能代替。',
  'Ronova':'需验证冥界现场事件与本人的关联，不能只按进入维度结算。',
  'End City Remastered':'附属建筑从组合结构生成，需核对实际结构片段，不能只按抵达主城结算。',
  'Saphyra':'需确认强化治疗瓶底瓶的生存来源。',
  'Macabre':'需要读取本次祈愿实际增加的信仰值，同日重复互动不能计数。'}
 for (mod,title),entry in drafts.items():
  if entry.get('批次')!='新增远征':continue
  plan=plans[title]
  if title in expedition:
   entry['接入核对']='已打包，待进游戏验证。委托键 tnc:'+expedition[title]
  elif plan[12]=='辅助':entry['接入核对']='仅作玩法说明，不发单。'
  elif '暂缓' in plan[16]:entry['接入核对']='暂缓。'+plan[16]+'。'+plan[9]
  else:
   entry['接入核对']=blockers.get(mod, {
    'tnc:plan_fortress_barrel':'需要同时验证原版要塞、指定战利品桶及开桶玩家。',
    'tnc:plan_crush_old':'需要关联粉碎轮投入者与处理结果，空产出也应结算。',
    'world:unicorn':'尚待确认巨木林可在本包主世界实际找到。',
    'tnc:plan_celestial_prism':'待确认树脂碎片和戒指的获取路径与实际召唤者。'
   }.get(plan[13],'待核对'))
 dh.append('批次')
 tabs.append(['委托设计',dh,[[entry.get(k,'') for k in dh] for entry in drafts.values()],[0,1,2,16,3,5,6,8,12]])
page=(out/'template.html').read_text('utf8').replace('/*DATA*/',json.dumps(tabs,ensure_ascii=False).replace('</','<\\/'))
(out/'index.html').write_text(page,'utf8')
print([(tab[0],len(tab[2])) for tab in tabs],collections.Counter(r[4] for r in rows),collections.Counter(r[20] for r in rows),collections.Counter(r[21] for r in rows))
