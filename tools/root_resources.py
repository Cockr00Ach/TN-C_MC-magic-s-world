from pathlib import Path
import json
A=Path('src/main/resources/assets/tnc')
D=Path('src/main/resources/data/tnc')
def save(f,m):
 f.parent.mkdir(parents=True,exist_ok=True)
 f.write_text(json.dumps(m,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
items=dict(travelling_leaf='随身树叶',arcwood_rod='魔法木棍',arcwood_blank='浸魔木坯',loom_filament='魔法丝线',rune_vellum='铭纹纸',sealed_tile='封魔瓷板',amber_varnish='琥珀灵漆',pattern_scroll='术式卷轴',resonance_gel='共鸣凝胶',jaw_sample='带颚芽培养片',ironwood_winch='铁木绞盘',wet_iron_grit='湿铁矿砂',wet_gold_grit='湿金矿砂',pure_iron_crystal='纯铁晶',pure_gold_crystal='纯金晶',warm_slag='温热矿渣',living_alloy='生纹合金',singing_foil='导鸣金箔',ore_dew='蚀矿蜜露',acid_sac='闭路酸囊',ember_glaze='余烬陶釉',reflux_dew='回流露')
blocks=dict(life_tree='生命之树',jaw_crusher='裂颚粉碎机',thermal_pitcher='地热猪笼草',root_vat='灵质调和釜',sap_still='药性分馏器',digest_pool='魔力消化池',mana_spring='回魔温泉')
for lang in ['zh_cn','en_us']:
 f=A/'lang'/(lang+'.json')
 s=f.read_text(encoding='utf8');m=json.loads(s);extra={}
 for group,vals in [('item',items),('block',blocks)]:
  for k,v in vals.items():
   key=group+'.tnc.'+k
   if key not in m:extra[key]=v if lang=='zh_cn' else k.replace('_',' ').title()
 if extra:f.write_text(s.rstrip()[:-1].rstrip()+',\n'+json.dumps(extra,ensure_ascii=False,indent=2)[2:]+'\n',encoding='utf8')
for k in blocks:
 save(D/'loot_tables/blocks'/(k+'.json'),dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name='tnc:'+k)],conditions=[dict(condition='minecraft:survives_explosion')])]))
def ident(x):return x if ':' in x else 'tnc:'+x
def recipe(k,n,cost,**inputs):
 ingredients=[]
 for key,count in inputs.items():
  id=ident(key.replace('mc_','minecraft:'))
  if cost:ingredients.append({('tag' if key=='mc_logs' else 'item'):id,'count':count})
  else:ingredients.extend([dict(item=id)]*count)
 m=dict(type='tnc:mana_forging' if cost else 'minecraft:crafting_shapeless',ingredients=ingredients,result=dict(item=ident(k),count=n))
 if cost:m.update(mana=cost,work_ticks=80,category='workshop')
 save(D/'recipes/rootworks'/(k+'.json'),m)
recipe('loom_filament',8,40,mc_copper_ingot=1,mc_amethyst_shard=1)
recipe('arcwood_blank',2,20,mc_logs=1,loom_filament=1)
recipe('sealed_tile',6,30,forge_firebrick=1,mc_clay_ball=2)
recipe('pattern_scroll',2,0,rune_vellum=2,amber_varnish=1,dewgrass_thread=1)
recipe('life_tree',1,0,mc_oak_sapling=1,verdant_branch=2,amber_varnish=1,resonance_gel=1)
recipe('travelling_leaf',1,0,rune_vellum=1,dewgrass_thread=2,mc_oak_leaves=1)
recipe('root_vat',1,0,spirit_iron=3,pattern_scroll=1,sealed_tile=1)
recipe('ironwood_winch',1,0,arcwood_rod=2,spirit_iron=2,vine_sinew=1)
recipe('jaw_crusher',1,0,ironwood_winch=1,jaw_sample=1,sealed_tile=2)
recipe('thermal_pitcher',1,0,jaw_sample=1,spirit_iron=2,mc_magma_block=1,mc_glass=2)
recipe('acid_sac',1,0,foldleaf_film=2,singing_foil=1,spirit_iron=1)
recipe('living_alloy',2,120,pure_iron_crystal=2,resonance_gel=1)
recipe('singing_foil',4,90,pure_gold_crystal=1,loom_filament=1)
recipe('digest_pool',1,0,mana_basin=1,sealed_tile=2,verdant_branch=1)
recipe('mana_spring',1,0,amber_varnish=1,sealed_tile=2,mc_water_bucket=1)
recipe('sap_still',1,0,resonance_gel=1,elemental_igniter=1,mc_glass_bottle=2)
recipe('vine_culture',1,0,resonance_gel=1,mc_glass=4,spirit_iron=2)
for ore in ['iron','gold']:
 save(D/'recipes/rootworks'/('smelt_'+ore+'.json'),dict(type='minecraft:smelting',ingredient=dict(item='tnc:pure_'+ore+'_crystal'),result='minecraft:'+ore+'_ingot',experience=.3,cookingtime=200))
# Separate GUI silhouettes using the same brass and enamel palette.
def box(i,x,y,w,h,z=8,d=2,angle=0):
 u=i%4*4;v=i//4*4
 e={'from':[x-w/2,y-h/2,z-d/2],'to':[x+w/2,y+h/2,z+d/2],'faces':{f:dict(texture='#skin',uv=[u,v,u+4,v+4]) for f in 'north south up down east west'.split()}}
 if angle:e['rotation']=dict(origin=[x,y,z],axis='z',angle=angle)
 E.append(e)
for k in items:
 E=[]
 if k=='travelling_leaf':
  box(10,8,8,8,9,8,1,45);box(11,8,8,6,6,9,1,45);box(6,8,6,1,11,10,1,-22.5);box(9,8,8,3,3,11,1,45)
 elif k.endswith('crystal'):
  c=7 if 'gold' in k else 9
  box(4,8,8,8.8,8.8,8,3,45);box(c,8,8,7.5,7.5,9.7,.5,45);box(15,7,10,2,3,10.1,.3,45);box(6,8,3,4,1.3,10,.9)
 elif k.endswith('grit') or k=='warm_slag':
  for x,y,w,h in [(8,4,12,3),(5,6,5,3),(10,7,6,4),(8,10,4,3)]:
   box(3 if 'iron' in k else 5,x,y,w,h);box(15 if 'iron' in k else 7 if 'gold' in k else 13,x-1,y+.6,1.8,.9,9.2,.5)
 elif k in ('amber_varnish','ore_dew','reflux_dew','ember_glaze','resonance_gel'):
  c={'ore_dew':11,'amber_varnish':6,'reflux_dew':9,'ember_glaze':13,'resonance_gel':8}[k]
  box(4,8,6,9,8,8,4);box(c,8,6,7.8,6.6,10.1,.4);box(7,8,10.7,6,1.5);box(2,8,12.5,4,2);box(15,6,7,1,3,10.5,.5);box(15,9,5,2,2,10.5,.5,45)
 elif k in ('arcwood_rod','arcwood_blank','loom_filament','ironwood_winch','pattern_scroll'):
  w={'arcwood_rod':2,'loom_filament':5,'arcwood_blank':4,'ironwood_winch':7,'pattern_scroll':5}[k]
  box(15 if k=='pattern_scroll' else 9 if k=='loom_filament' else 2,8,8,w,13,8,4)
  for y in [3,13]:box(6,8,y,w+1.5,1.4,8,5)
  box(8,8,8,w+1,1.5,8,4.4);box(7,8,8,1.5,1.5,10.5,.5,45)
 else:
  c={'jaw_sample':13,'living_alloy':8,'acid_sac':11,'sealed_tile':3,'rune_vellum':15,'singing_foil':7}[k]
  h=6 if k in ('living_alloy','singing_foil') else 11
  box(5,8,8,11,h+1,8,3);box(c,8,8,10,h,9.6,.5);box(6,8,8,4,4,10,.5,45);box(9 if c!=13 else 11,8,8,2.4,2.4,10.4,.4,45)
 save(A/'models/item'/(k+'.json'),dict(parent='minecraft:block/block',textures=dict(skin='tnc:block/rootworks',particle='tnc:block/rootworks'),elements=E,display=dict(gui=dict(rotation=[13,20,-27 if k.startswith('arcwood') else 0],translation=[0,0,0],scale=[1,1,1]))))
