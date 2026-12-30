from pathlib import Path
exec(Path('tools/root_models.py').read_text().split('def forge(')[0].replace('img.save(atlas)',''))
R=Path('src/main/resources')
def write(path,obj):
 p=R/path;p.parent.mkdir(exist_ok=True,parents=True);p.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
names={}
def recipe(n,ingredients):
 a=[]
 for i in ingredients.split():
  id,count=(i.split('*')+['1'])[:2]
  a.extend([{'tag' if id.startswith('#') else 'item':id.lstrip('#') if ':' in id else 'minecraft:'+id.lstrip('#')}]*int(count))
 write('data/tnc/recipes/hearth/'+n+'.json',dict(type='minecraft:crafting_shapeless',ingredients=a,result=dict(item='tnc:'+n)))
def export(n,label,ingredients='',block=True):
 names[('block.' if block else 'item.')+'tnc.'+n]=label
 save(n)
 if block:
  write('assets/tnc/blockstates/'+n+'.json',dict(variants={'':dict(model='tnc:block/'+n)}))
  write('data/tnc/loot_tables/blocks/'+n+'.json',json.loads((R/'data/tnc/loot_tables/blocks/life_tree.json').read_text().replace('life_tree',n)))
  write('assets/tnc/models/item/'+n+'.json',dict(parent='tnc:block/'+n))
 else:
  m=A/(n+'.json');dst=A.parent/'item'/m.name;dst.write_bytes(m.read_bytes());m.unlink()
 if ingredients:recipe(n,ingredients)
def disk(i,y,h,width,corner=2,g='rim'):
 b(i,8,y,8,width,h,width-2*corner,g)
 for z in [-1,1]:b(i,8,y,8+z*(width-corner)/2,width-2*corner,h,corner,g)
def feet(w=5):
 for x in (8-w,8+w):
  for z in (8-w,8+w):
   b(4,x,.75,z,3,1.5,3,'foot');b(6,x,1.75,z,2,0.5,2,'foot')
feet();disk(1,3,2,14);disk(5,4.5,1,14);disk(3,6,2,13);disk(0,7.25,.5,12)
for x in (3,13):
 b(5,x,4,2,1.75,4,1);b(7,x,4,1.4,.75,.75,.25)
b(4,8,3,1,4,2,2);b(8,8,3,.25,3,1,.5);b(9,8,2.5,.25,1,.5,.5)
for z in (1.9,14.1):
 for x in (5,8,11):b(6,x,4.5,z,1,1,1,r=45)
for x in (1.65,14.35):
 b(5,x,4.25,8,1.25,4,3);b(7,x,5.5,8,1.4,.6,3.2);b(9,x,4.2,8,1.5,1,1)
export('hand_mill','手摇榨魔磨','cobblestone*4 #planks*2 stick')
disk(3,8.5,2,12);disk(4,9.75,.5,12);disk(6,10.25,.5,5,1);b(5,8,11,8,2,2,2)
b(2,10.5,12,8,7,1,1.5);b(6,13,12.8,8,2,.5,2);b(1,13,14,8,1.25,2,1.25);b(7,13,15.25,8,1.5,.5,1.5)
for x,z in [(4,8),(8,4),(8,12),(12,8)]:b(1,x,9.6,z,1,.2,1)
for x in (5,8,11):
 for z in (2.4,13.6):b(0,x,8.5,z,.5,1.6,1.4)
save('hand_mill_rotor')
disk(4,1,2,16);disk(3,2.5,1,16);disk(12,3.25,.5,14)
for i in [-1,1]:
 b(1,8,4,8+7*i,12,2,2);b(1,8+i*7,4,8,2,2,12)
 b(6,8,5.15,8+7*i,6,.3,1);b(6,8+i*7,5.15,8,1,.3,6)
 for j in [-1,1]:
  b(5,8+6*i,4.5,8+6*j,2,3,2);b(13,8+6*i,6.25,8+6*j,1.5,.5,1.5)
  b(13,8+3*i,3.6,8+j*2,2,.2,1)
b(13,8,3.6,8,3,.2,4);b(14,8,3.8,8,1,.2,2)
for z in (0.25,15.75):
 for x in (5,8,11):b(14,x,4,z,1,.75,.5,r=45)
export('blood_font','血契池','stone_bricks*4 redstone*2 bucket')
disk(4,1,2,10);disk(6,2.25,.5,9);disk(1,3,1,7);b(8,8,6,8,3,6,3)
disk(5,8,1,8);disk(7,8.75,.5,9);b(15,8,11,8,5,4,5)
for x in (5,11):
 for z in (5,11):b(5,x,11,z,.75,5,.75)
disk(4,13.5,1,9);disk(8,14.5,1,7);b(7,8,15.5,8,2,1,2)
for s in [-1,1]:
 b(6,8+4*s,6,8,1,5,1,r=22.5*s);b(9,8+s*5,8,8,1,1,1)
export('night_ward','逐夜灯台','tnc:arcwood_blank glass*2 torch')
feet();b(1,8,2.5,8,14,1,13)
for x in (2,14):
 b(2,x,6,8,1.5,8,12);b(5,x,10.5,8,2,1,13)
 for z in (3,13):b(7,x,7,z,2,1,1)
for z in range(3,14,2):b(3,8,8,z,11,.75,.75)
for x in range(4,14,2):b(13,x,4,8,1,1,10)
b(5,8,4,2,8,2,1);b(14,8,4,1.25,5,.75,.5)
for x in (2,14):
 for z in (4,8,12):b(5,x,6,z,2.2,8,1)
b(1,8,5,13.5,11,1,1);b(5,8,5,14.1,6,2,.5)
for x in (6,8,10):b(14,x,5,14.5,.5,1,.5)
export('heat_rack','余热烘架','iron_bars #wooden_slabs*2')
feet();b(1,8,3,8,14,2,12);b(5,8,4.25,8,12,.5,10);b(4,8,4.75,8,8,.5,8)
for x in (3,13):
 b(2,x,8,8,2,8,3);b(6,x,10,8,2.5,1,3.5)
b(1,8,12,8,14,2,3);b(5,8,10,8,2,9,2);b(6,8,7,8,6,1,6);b(12,8,5.25,8,4,.5,4)
b(5,8,14.75,8,9,.75,1);b(13,4,15,8,2,1.5,2)
for x in (3,13):
 b(5,x,6,8,2.3,1,3.5);b(7,x,8,9.6,1,1,.5,r=45)
b(5,8,12,9.65,5,2,.6);b(9,8,12,10,1.25,1.25,.5,r=45)
export('wax_press','封蜡压印台','tnc:sealed_tile copper_ingot*2 smooth_stone*2')
disk(4,1,2,11);disk(6,2.5,1,10);disk(8,4,2,8);b(3,8,7,8,5,5,4);b(8,8,11,8,5,4,5);b(4,8,11,5.5,4,2,.5)
for s in [-1,1]:
 b(9,8+s,11,5,.5,.75,.5);b(6,8+s*3,8,6,1.25,4,1.25,r=-22.5*s)
 for j in range(3):b(10+j%2,8+s*(4+j),7+j*2,9+j,1.5,5-j,1.5,r=-22.5*s)
 b(7,8+s*3,13,8,1,4,1,r=-22.5*s)
b(9,8,8,4,2,2,2,r=45);b(7,8,13.5,8,5,1,5);b(9,8,14.75,8,1.5,1.5,1.5,r=45)
b(4,8,11,10.5,4,2,.5)
for x in (7,9):b(9,x,11,11,.5,.75,.5)
for i in (-1,1):
 b(5,8+4*i,6,9,2,1,3);b(6,8+i*4,6.8,9,1,1,3)
 b(8,8+2*i,8,10,2,4,1,r=22.5*i)
b(7,8,8,10.6,2.8,2.8,.5,r=45);b(9,8,8,11,1.8,1.8,.5,r=45)
export('spring_idol','归泉雕像','tnc:sealed_tile chiseled_stone_bricks*2 copper_ingot')
disk(1,.75,1.5,9);disk(6,1.75,.5,8)
for x in (2,14):
 b(2,x,7.5,8,1,13,1);b(5,x,1,8,2,2,5);b(7,x,12.5,8,2,1,2)
b(1,8,14,8,15,1,2);b(6,8,15,8,4,1,2)
for i,x in enumerate([4,6,8,10,12]):
 y=4+abs(i-2);b(7,x,12,8,.25,3,.25);b(5,x,(11+y)/2,8,1,11-y,1);b(9,x,y,8,1.25,.75,1.25)
b(1,8,1,8,12,1,3)
for x in (2,14):
 for y in (4,12):b(6,x,y,8,1.6,.5,1.6)
for x in (4,6,8,10,12):b(7,x,10.5,8,1.25,.5,1.25)
export('trial_chime','试法风铃','copper_ingot*2 tnc:loom_filament stick')
for id,title,tint in [('dew_flask','露珠收集瓶',9),('cloudy_flask','浑浊魔力瓶',6),('mana_crock','余魔陶罐',2)]:
 disk(4,2,1,7);disk(8 if tint==9 else 1,5.75,6.5,10);disk(tint,6,4,10.5);disk(7,9.25,.5,8);b(5,8,11,8,4,3,4);b(6,8,12.5,8,5,1,5);b(2,8,14,8,3,2,3);b(15,6,7,2.6,1,2,.5)
 if tint==2:
  for x in (2,14):b(6,x,8,8,1,4,1);b(6,x,10,8,3,.75,1)
  b(9,8,6,2.4,2,2,.5,r=45)
 export(id,title,'brick*3 copper_ingot' if tint==2 else '',False)
for id,title,i in [('blank_seal','空蜡印',5),('dew_seal','含露蜡印',9)]:
 b(12,8,8,8,10,7,2);b(13,8,8,8,7,10,2);b(7,8,8,6,5,5,1,r=45);b(i,8,8,5,3,3,1,r=45)
 for s in (-1,1):b(12,8+s*2,3,9,2,5,1,r=-22.5*s)
 export(id,title,'',False)
b(1,10,10,8,1,12,1,r=-45)
for j in range(5):b(6+j%2,3+j,5-j*.4,8,1,5,1,r=-22.5)
b(8,6,6,8,5,1.5,1.5,r=45)
export('dew_broom','拂露帚','stick*2 wheat*3 string',False)
for loc in ['zh_cn','en_us']:
 p=R/('assets/tnc/lang/'+loc+'.json');obj=json.loads(p.read_bytes());obj.update({k:v if loc=='zh_cn' else k.split('.')[-1].replace('_',' ').title() for k,v in names.items()});p.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
