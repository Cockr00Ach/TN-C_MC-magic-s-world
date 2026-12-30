from pathlib import Path
import json
R=Path('src/main/resources')
def write(name,obj):
 (R/name).write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n','utf8')
names={}
items=dict(ember_briar="耐火荆棘",blink_vine="短距折跃藤",return_pinion="折跃信标",star_aegis="星幕护盾",lightning_rail="引雷晶轨",wind_brake="逆风刹车环",fiend_core='魔物熔核',stellar_pinion='星髓擒纵轮',eclipse_lens='昼夜透镜',solar_heart='日冕心脏',lunar_crown='月华冠冕',dawn_spark='初曦火种')
blocks=dict(deep_bank='深渊蓄魔阵',root_junction='地脉分流枢纽',world_root='世界根锚',root_satellite='地脉副锚',artificial_sun='人造太阳')
retrofit='ecology_restraint_cage mana_pressure_tread mana_spray_provoker living_mana_hood mana_relief_valve star_basin dimensional_mana_prism singularity_mana_core spirit_nurture_altar corona_focusing_mirror moon_tide_basin star_mirror arcane_observatory abyss_mana_tower abyss_tower_brick mana_lantern mana_lantern_lit realm_coupler realm_top relief_wheel'.split()
for k in [*items,*blocks,'sun_orb','sun_halo',*reversed(retrofit)]:
 title=blocks.get(k)
 if title:names['block.tnc.'+k]=title
 raw=json.loads(Path('art/dawn-machines/'+k+'.bbmodel').read_bytes())
 m=dict(parent='minecraft:block/block',textures=dict(skin='tnc:block/rootworks',particle='tnc:block/rootworks'))
 parts=[]
 for e in raw['elements']:
  faces={a:dict(texture='#skin',uv=[v/4 for v in f['uv']]) for a,f in e['faces'].items()}
  part={'name':e['name'],'from':e['from'],'to':e['to'],'faces':faces}
  for axis,angle in zip('xyz',e.get('rotation',[])):
   if angle:part['rotation']=dict(origin=e['origin'],axis=axis,angle=angle)
  parts.append(part)
 if k in ('deep_bank','root_junction','root_satellite'):
  def socket(a,b,idx):
   u,v=idx%4*4,idx//4*4
   parts.append(dict(name='crystal_socket',**{'from':a,'to':b},faces={d:dict(texture='#skin',uv=[u,v,u+4,v+4]) for d in 'north south west east up down'.split()}))
  for side in [0,1]:
   def port(x,w,y,h,z,d,c):
    a=16-x-w if side else x
    socket([a,y,z],[a+w,y+h,z+d],c)
   port(1.5,1.25,2,6,6.5,3,4)
   port(1,2,6.25,3.5,6.25,3.5,5)
   port(.5,.5,6.5,3,6.5,3,7)
   port(0,.5,7,2,7,2,9)
  socket([7,0,7],[9,.7,9],9)
 for e in parts:
  if 'rotation' in e:continue
  for j,d in enumerate('west east down up north south'.split()):
   ax=j//2
   if any(f!=e and 'rotation' not in f and e[['from','to'][j%2]][ax]==f[['to','from'][j%2]][ax] and all(f['from'][i]<=e['from'][i] and f['to'][i]>=e['to'][i] for i in range(3) if i!=ax) for f in parts):
    e['faces'].pop(d,None)

 for part in parts:
  assert abs(part.get('rotation',{}).get('angle',0)) in (0,22.5,45),part
 if k=='mana_relief_valve':
  parts=[part for part in parts if part['name'] not in ('wheel','spoke','locknut')]
  write('assets/tnc/models/item/'+k+'.json',dict(m,elements=parts+json.loads((R/'assets/tnc/models/block/relief_wheel.json').read_bytes())['elements']))
 if k in items or title:write('assets/tnc/models/item/'+k+'.json',dict(m,elements=parts))
 if k in items:
  names['item.tnc.'+k]=items[k]
  continue
 write('assets/tnc/models/block/'+k+'.json',dict(m,elements=parts))
 if not title:continue
 write('assets/tnc/blockstates/'+k+'.json',dict(variants={'':dict(model='tnc:block/'+k)}))
 write('data/tnc/loot_tables/blocks/'+k+'.json',json.loads((R/'data/tnc/loot_tables/blocks/life_tree.json').read_text().replace('life_tree',k)))
for loc in ('zh_cn','en_us'):
 f='assets/tnc/lang/'+loc+'.json'
 obj=json.loads((R/f).read_bytes());obj.update({k:v if loc=='zh_cn' else k.split('.')[-1].replace('_',' ').title() for k,v in names.items()})
 write(f,obj)


def recipe(k,*ids):
 args=[dict(item=i if ':' in i else 'tnc:'+i) for i in ids]
 assert len(args)<=9
 write('data/tnc/recipes/hearth/'+k+'.json',dict(type='minecraft:crafting_shapeless',ingredients=args,result=dict(item='tnc:'+k)))
recipe('deep_bank',*['star_basin']*4,'mana_relief_valve',*['star_marrow']*4)
write('data/tnc/recipes/hearth/stellar_pinion.json',dict(type='tnc:mana_forging',ingredients=[dict(item='tnc:'+i,count=1) for i in ['star_marrow','pattern_scroll','prism_crown_petal','chime_bobbin']],result=dict(item='tnc:stellar_pinion',count=2),mana=240,work_ticks=100,category='workshop'))
recipe('return_pinion','stellar_pinion','star_mirror','fiend_core')
recipe('star_aegis','eclipse_lens','pulse_core','mist_cloth','mist_cloth')
recipe('lightning_rail','storm_crown_tip','storm_crown_tip','star_marrow','star_thread','star_thread')
recipe('wind_brake','sky_mana_relay_ring','dewgrass_thread','dewgrass_thread')
recipe('root_junction','deep_bank','stellar_pinion',*['radiant_thread']*4)
recipe('root_satellite',*['star_marrow','sealed_tile','star_thread']*2)
write('data/tnc/recipes/hearth/eclipse_lens.json',dict(type='tnc:mana_forging',ingredients=[dict(item='tnc:'+i,count=1) for i in ['foldleaf_film','cycle_sandgrain','amber_varnish','radiant_gold']],result=dict(item='tnc:eclipse_lens',count=2),mana=120,work_ticks=100,category='workshop'))
recipe('solar_heart','pure_gold_crystal','fiend_core','ember_glaze','eclipse_lens','minecraft:nether_star')
recipe('lunar_crown','moon_resin','pulse_core','tide_bead','eclipse_lens','star_marrow')
recipe('artificial_sun','solar_heart','lunar_crown','deep_bank','stellar_pinion','stellar_pinion','fiend_core','fiend_core','star_marrow','star_marrow')
recipe('dawn_spark','solar_heart','lunar_crown','minecraft:dragon_breath','crown_heart')
