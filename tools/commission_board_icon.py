from PIL import Image,ImageDraw
from pathlib import Path
import random,json
A=Path('src/main/resources/assets/tnc')
im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
r=random.Random(515)
ink='#211323';brown='#65311f';gold='#e9a343';hi='#ffed9a'
def box(x,y,u,v,c,o=None):d.rectangle((x,y,u,v),c,o)
def line(a,c,w=1):d.line(a,c,w)
def stud(x,y):
 box(x-1,y-1,x+2,y+2,brown);box(x-1,y-1,x+1,y+1,gold);box(x-1,y-1,x,y,hi)
for x in (8,48):
 box(x,18,x+7,61,ink);box(x+1,20,x+5,59,brown);box(x+1,48,x+2,58,'#bd6933')
 box(x-2,58,x+9,62,ink);box(x-1,59,x+8,60,gold)
box(3,12,60,53,ink)
for y in range(15,51,6):
 box(5,y,58,y+4,r.choice(['#70311e','#803b20','#793b27']))
 for j in range(7):
  x=r.randint(5,50);line([(x,y+j%4),(x+7,y+j%4)],r.choice(['#5c2920','#954d2a']))
for x in [3,55]:
 box(x,12,x+5,52,ink);box(x+1,13,x+4,49,'#8e4b2b');box(x+1,14,x+1,49,'#de8f40')
for y in [10,47]:
 box(1,y,62,y+6,ink);box(2,y+1,61,y+4,brown);box(2,y+1,61,y+1,'#efb351');box(3,y+2,60,y+2,'#a75a28')
 for x in (5,58):stud(x,y+3)
for x,y,a in [(11,22,8),(38,20,-8),(23,18,-3)]:
 w,h=(18,25) if x==23 else (14,19)
 p=Image.new('RGBA',(w+4,h+4));f=ImageDraw.Draw(p)
 f.rectangle((1,2,w+2,h+2),'#38191c')
 f.rectangle((0,0,w,h),'#dfad60','#8a4b23')
 f.rectangle((1,1,w-2,h-3),'#fbe2a0');f.line((1,1,w-2,1),'#ffffdc')
 f.line((1,h-2,w-1,h-2),'#af652d')
 for j in [5,8,11,14,17]:
  if j<h-3:f.line((3,j,r.randrange(w-6,w-2),j),'#9b5d37')
 if x==23:
  f.rectangle((2,4,15,15),'#ffe3a0')
  for k in [1,-1]:
   f.line((9-k*5,5,9+k*4,14),'#753627',2)
   f.line((9+k*1,14,9+k*5,10),'#753627',2)
 f.ellipse((w-7,h-7,w,h),'#8a1923',ink);f.ellipse((w-6,h-6,w-2,h-2),'#ee3825');f.point((w-5,h-5),hi)
 p=p.rotate(a,0,expand=True);im.alpha_composite(p,(x-1,y))
 stud(x+w//2,y+2)
for k in (1,-1):
 for j in range(3):
  x=32+k*(6+4*j)
  d.polygon([(32+k*3,16),(x+k*7,6+j),(x+k*5,14),(32+k*3,19)],gold,brown)
  line([(x+k*6,8+j),(32+k*4,15)],hi)
d.polygon([(32,1),(41,10),(32,20),(23,10)],gold,ink)
d.polygon([(32,4),(38,10),(32,17),(26,10)],'#10344b',hi)
d.polygon([(32,5),(35,10),(32,15),(29,10)],'#18c5bf')
line([(32,6),(32,12)],'#f2fff5');line([(30,9),(34,9)],'#e2ffff')
im.save(A/'textures/item/commission_board.png')
im.resize((320,320),0).save('build/commission-icon.png')
model={'loader':'forge:separate_transforms','textures':{'particle':'tnc:block/alchemy_wood'},'base':{'parent':'tnc:block/commission_board'},'perspectives':{'gui':{'parent':'minecraft:item/generated','textures':{'layer0':'tnc:item/commission_board'}}}}
(A/'models/item/commission_board.json').write_text(json.dumps(model,indent=2)+'\n')
