from pathlib import Path
import json
R=Path('src/main/resources')
def write(name,obj):
 (R/name).write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n','utf8')
names={}
items={'moon_sail':'月光滑帆','thin_feed':'稀薄营养液','root_humus':'营养泥','trail_pack':'远征蓄能匣','root_cell':'携行根座','moon_resin':'月光树脂','spring_leaf':'回弹簧片','tide_bead':'潮息珠','crystal_bore':'结晶枪膛','crown_heart':'孢冠心核','flow_fuse':'断流种荚','pod_seed':'荚壳种胚','piercing_seed':'穿刺种','snaring_seed':'缠绕种','mist_seed':'毒雾种','spore_film':'孢膜'}
for k,title,ingredients in [
 ('lure_pitcher','诱捕猪笼草',['jaw_sample','resonance_gel','foldleaf_film']),
 ('soul_lotus','命魂莲',['pure_iron_crystal']*2+['pulse_core','resonance_gel','mirror_lotus_seed']),
 ('grove_gate','林庭互市门',['mana_mirror']*2+['pulse_core','pattern_scroll']),
 ('rock_vine','破岩蔓',['living_alloy']*2+['ironwood_winch','vine_sinew','vine_sinew','jaw_sample']),
 ('moon_sail','',['moon_resin','moon_resin','mist_cloth','arcwood_rod']),('thin_feed','',[]),('root_humus','',['thin_feed']*4),('trail_pack','',[]),('root_cell','',['sealed_tile','sealed_tile','trail_pack']),
 ('crystal_bore','',['living_alloy']*2+['singing_foil']*2+['mutant_thorn']),
 ('moon_resin','',[]),('spring_leaf','',[]),('tide_bead','',[]),('crown_heart','',[]),('crown_flower','',[]),
 ('flow_fuse','',['sealed_tile','rainproof_pod']),
 ('pod_seed','',['dream_humus','minecraft:wheat_seeds','rainproof_pod']),
 ('piercing_seed','',['pod_seed']*8+['mutant_thorn']),
 ('snaring_seed','',['pod_seed']*8+['vine_sinew']),
 ('mist_seed','',['pod_seed']*8+['spore_film']),
 ('spore_film','',[]),
 ('shell_nut','铁壳坚果',['night_gourd','living_alloy','dream_humus']),
 ('spore_carrier','',[]),
 ('pressure_briar','',[]),
 ('gauge_flower','感压花',['mana_meter','dewgrass_thread','verdant_branch']),
 ('workshop_spillway','溢流阀',['spirit_iron']*2+['sealed_tile']+['loom_filament']*2),
 ('calm_bed','稳压花坛',['pure_iron_crystal','verdant_branch','verdant_branch','magic_soil_source'])]:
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
 if k in ('rock_vine','soul_lotus','grove_gate'):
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
 if k=='crown_flower':
  write('assets/tnc/models/block/crown_flower.json',dict(m,elements=parts))
  continue
 if k=='spore_carrier':
  groups={name:[] for name in 'thorax head belly left right cap tripod_a tripod_b'.split()}
  for e in parts:
   name=e['name']
   if name in ('snout','brow','eye','fang','horn'):name='head'
   groups[name].append(e)
  for name,es in groups.items():
   assert es
   write('assets/tnc/models/block/spore_'+name+'.json',dict(m,elements=es))
  continue
 if k=='pressure_briar':
  for side in ['north','south']:
   half=[e for e in parts if (e['from'][2]<8)==(side=='north')]
   assert len(half)==13
   write('assets/tnc/models/block/briar_'+side+'.json',dict(m,elements=half))
  continue
 write('assets/tnc/models/item/'+k+'.json',dict(m,elements=parts))
 if k in items:
  names['item.tnc.'+k]=items[k]
  if ingredients:write('data/tnc/recipes/hearth/'+k+'.json',dict(type='minecraft:crafting_shapeless',ingredients=[dict(item=i if ':' in i else 'tnc:'+i) for i in ingredients],result=dict(item='tnc:'+k,count=8 if k.endswith("_seed") else 1)))
  continue
 if k=='rock_vine':
  for key,nameset in [('rock_vine_head',{'arm','clamp','tooth','leaf','bud','eye'}),('rock_vine_auger',{'auger'})]:
   selected=[e for e in parts if e['name'] in nameset]
   assert selected
   write('assets/tnc/models/block/'+key+'.json',dict(m,elements=selected))
  parts=[e for e in parts if e['name'] in ('rim','crystal_socket')]
 if k=='lure_pitcher':
  write('assets/tnc/models/block/lure_pitcher_jaw.json',dict(m,elements=[e for e in parts if e['name'] not in ('base','rim')]))
  parts=[e for e in parts if e['name'] in ('base','rim')]
 if k=='shell_nut':
  write('assets/tnc/models/block/shell_nut_body.json',dict(m,elements=[e for e in parts if e['name'] not in ('root','rim') or e['from'][1]>5]))
  parts=[e for e in parts if e['name'] in ('root','rim') and e['from'][1]<=5]
 if k=='gauge_flower':
  hand=next(e for e in parts if e['name']=='hand')
  parts.remove(hand)
  write('assets/tnc/models/block/gauge_needle.json',dict(m,elements=[hand]))
 write('assets/tnc/models/block/'+k+'.json',dict(m,elements=parts))
 write('assets/tnc/blockstates/'+k+'.json',dict(variants={'':dict(model='tnc:block/'+k)}))
 write('data/tnc/loot_tables/blocks/'+k+'.json',json.loads((R/'data/tnc/loot_tables/blocks/life_tree.json').read_text().replace('life_tree',k)))
 write('data/tnc/recipes/hearth/'+k+'.json',dict(type='minecraft:crafting_shapeless',ingredients=[dict(item='tnc:'+i) for i in ingredients],result=dict(item='tnc:'+k)))
names['entity.tnc.spore_carrier']='孢子寄生兽'
for loc in ('zh_cn','en_us'):
 f='assets/tnc/lang/'+loc+'.json'
 obj=json.loads((R/f).read_bytes());obj.update({k:v if loc=='zh_cn' else k.split('.')[-1].replace('_',' ').title() for k,v in names.items()})
 write(f,obj)

f='data/tnc/loot_tables/blocks/shell_nut.json'
loot=json.loads((R/f).read_bytes())
loot['pools'][0]['entries'][0]['functions']=[dict(function='minecraft:copy_nbt',source='block_entity',ops=[dict(source='ForgeData.ShellHP',target='BlockEntityTag.ForgeData.ShellHP',op='replace')])]
write(f,loot)
