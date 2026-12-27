"""Bake original 32-pixel spirit seals, shard facets, item models and same-kind recipes."""
from pathlib import Path
from PIL import Image, ImageDraw
import json
import math

resources = Path(__file__).resolve().parents[2] / 'src/main/resources'
assets = resources / 'assets/tnc'
# Seven-point seal masks, keyed by stable forge ID.
types = [
 ('dragon','青龙','Azure Dragon','26c99c','1100011 0111110 0010010 0011110 0110000 1100110 0111100'),
 ('crane','丹鹤','Crane','fee5b6','0000111 1000100 1100100 0111011 0011100 0101000 1001000'),
 ('tortoise','玄龟','Tortoise','28a6b5','0001000 1011101 0110110 0101010 0110110 1011101 0001000'),
 ('falcon','猎隼','Falcon','528bfa','1000001 1101011 0111110 0011100 0110110 1100011 0001000'),
 ('mantis','螳螂','Mantis','a4d635','0100010 0010100 1011101 1101011 0101010 0011100 0001000'),
 ('tiger','白虎','White Tiger','bcdcf8','1111111 0001000 0111110 0001000 0001000 0001000 1111111'),
 ('fox','九尾狐','Nine-Tailed Fox','dc85f2','1000001 1100011 1011101 0100010 0110110 0011100 0001000'),
 ('stag','灵鹿','Spirit Stag','43e8c5','0100010 1100011 0110110 0010100 1111111 0011100 0001000'),
 ('phoenix','朱雀','Vermilion Bird','ff5930','0001000 0011001 1010110 1111101 0101011 0110110 0011100'),
 ('luna','月蝶','Moon Butterfly','9861ff','1100011 1110111 0111110 0001000 0111110 1101011 0100010')]
def write(p,obj):
    p.parent.mkdir(exist_ok=True,parents=True)
    p.write_bytes((json.dumps(obj,indent=2)+'\n').encode())

def bake(name,color,mask,pearl):
    base=bytes.fromhex(color)
    def tint(f):
        return tuple(round(min(255,c*f+max(0,f-1)*117)) for c in base)
    img=Image.new('RGBA',(32,32))
    d=ImageDraw.Draw(img)
    if pearl:
        d.ellipse((1,1,30,30),fill='#21192d',outline='#38273b')
        d.ellipse((2,2,29,29),fill='#b47838',outline='#ffe49b')
        for y in range(3,29):
            for x in range(3,29):
                r=math.hypot(x-15.5,y-15.5)
                if r<12.65:
                    k=.28+.35*(r/13)**3+.64*math.exp(-((r-10.7)/1.3)**2)+.54*math.exp(-((x-19)**2+(y-24)**2)/16)
                    d.point((x,y),tint(k))
        for i in range(8):
            a=i*math.pi/4
            x,y=round(15.5+13*math.cos(a)),round(15.5+13*math.sin(a))
            d.polygon([(x-2,y),(x,y-2),(x+2,y),(x,y+2)],fill='#ffd47a')
            d.point((x,y),'#fff7d5')
        for y,row in enumerate(mask.split()):
            for x,v in enumerate(row):
                if v=='1':
                    u,w=9+x*2,9+y*2
                    d.rectangle((u,w,u+1,w+1),fill='#fff8cb')
                    d.point((u+1,w+1),tint(1.53))
        d.arc((5,5,26,26),205,266,fill='white',width=2)
    else:
        outline=[(5,24),(10,10),(24,2),(27,14),(19,26),(7,29)]
        d.polygon(outline,'#211b35')
        points=[(7,24),(11,11),(23,4),(25,14),(18,25),(8,27)]
        for i,k in enumerate([.85,1.53,1.12,.43,.69,1.29]):
            d.polygon([points[i],points[(i+1)%6],(17,16)],tint(k))
        d.polygon([(8,24),(17,16),(22,6),(15,15)],'#fff3c2')
        d.line([(9,26),(16,22),(23,15)],fill=tint(1.45))
        for x,y in [(6,10),(25,23)]:
            d.line((x-1,y,x+1,y),'#ffe594')
            d.line((x,y-2,x,y+2),'#fff6dd')
    img.save(assets/f'textures/item/{name}.png')
    write(assets/f'models/item/{name}.json',dict(parent='minecraft:item/generated',textures={'layer0':'tnc:item/'+name}))

for key,cn,en,color,mask in types:
    shard,pearl='spirit_shard_'+key,'spirit_pearl_'+key
    bake(shard,color,mask,False)
    bake(pearl,color,mask,True)
    write(resources/f'data/tnc/recipes/{pearl}.json',dict(type='minecraft:crafting_shaped',category='misc',
          pattern=['###']*3,key={'#':{'item':'tnc:'+shard}},result={'item':'tnc:'+pearl,'count':1}))
for locale in ['zh_cn','en_us']:
    path=assets/f'lang/{locale}.json'
    old=path.read_text(encoding='utf-8')
    names={}
    for key,cn,en,_,_ in types:
        names['item.tnc.spirit_shard_'+key]=cn+'幻兽碎片' if locale=='zh_cn' else en+' Spirit Shard'
        names['item.tnc.spirit_pearl_'+key]=cn+'幻兽珠' if locale=='zh_cn' else en+' Spirit Pearl'
    for k,v in names.items():
        if k not in json.loads(old):
            old=old.replace('{\n','{\n  "'+k+'": "'+v+'",\n',1)
    path.write_bytes(old.encode())
