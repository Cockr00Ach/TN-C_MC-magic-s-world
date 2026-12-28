from pathlib import Path
from PIL import Image,ImageDraw
import json
p=Path(__file__).parent/'src/main/resources'
def put(n,v):
 f=p/(n+'.json');f.parent.mkdir(parents=True,exist_ok=True);f.write_text(json.dumps(v,ensure_ascii=False,indent=2),encoding='utf8')
a='assets/tnclens/';d='data/tnclens/';t='memory_bloom';id='tnclens:'+t
im=Image.new('RGBA',(32,32));b=ImageDraw.Draw(im)
for x,y in [(7,22),(23,24)]:
 b.polygon([(16,31),(x-4,y-3),(x+3,y),(16,30)],'#348456','#123937')
 b.line([(16,30),(x,y)],'#9ad462')
b.line([(16,30),(16,12)],'#154940',4);b.line([(15,29),(15,13)],'#78ce84',1)
for x,y in [(16,5),(10,7),(22,7),(8,13),(24,13),(12,18),(20,18)]:
 b.ellipse((x-4,y-4,x+4,y+4),'#4f63a2','#1d2c47');b.ellipse((x-3,y-3,x+2,y+2),'#b9a8ff')
for r,c in [(8,'#252342'),(7,'#e0a24b'),(6,'#ffe8ac'),(5,'#134a55'),(4,'#2cdac3'),(3,'#052f43')]:b.ellipse((16-r,12-r,16+r,12+r),c)
b.rectangle((13,9,15,11),'white');b.point((18,14),'#92fff8')
f=p/(a+'textures/block/'+t+'.png');f.parent.mkdir(parents=True,exist_ok=True);im.save(f)
put(a+'models/item/'+t,dict(parent='minecraft:item/generated',textures={'layer0':'tnclens:block/'+t}))
def box(low,high,faces,uv):return {'from':low,'to':high,'faces':{k:dict(texture='#flower',uv=uv) for k in faces}}
put(a+'models/block/'+t,dict(parent='minecraft:block/block',render_type='minecraft:cutout',textures=dict(particle='tnclens:block/'+t,flower='tnclens:block/'+t),elements=[box([0,0,5],[16,16,5.25],['north','south'],[0,0,16,16]),box([8,0,3],[8.25,15,13],['east','west'],[2,1,14,16])]))
put(a+'blockstates/'+t,dict(variants={'facing='+s:dict(model='tnclens:block/'+t,y=i*90) for i,s in enumerate(['north','east','south','west'])}))
for locale,title in [('zh_cn','留影花'),('en_us','Memory Bloom')]:put(a+'lang/'+locale,{'block.tnclens.memory_bloom':title})
put(d+'recipes/'+t,dict(type='minecraft:crafting_shapeless',ingredients=[dict(item='minecraft:'+n) for n in ['allium','amethyst_shard','spyglass']],result=dict(item=id)))
put(d+'loot_tables/blocks/'+t,dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(type='minecraft:item',name=id)],conditions=[dict(condition='minecraft:survives_explosion')])]))
(p/'pack.mcmeta').write_text('{"pack":{"pack_format":15,"description":"Memory Bloom"}}')
