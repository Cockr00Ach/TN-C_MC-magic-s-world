from PIL import Image,ImageDraw,ImageFilter
from pathlib import Path
import math,json,sys,zipfile
A=Path('src/main/resources/assets/tnc')
ids='season_handbook magic_garden_book mana_workshop_book creative_mana_prism homecoming_tea warning_moss_lantern homeward_lamp purity_amulet'.split()
dark='#211326';gold='#efad49';sun='#fff3ab';br='#914222';sh='#54232a';white='#ffffef'
sheet=Image.new('RGB',(864,416),'#19212f')
def line(p,c,w=1):d.line(p,c,w,joint='curve')
def poly(p,c,o=None):d.polygon(p,c,o)
def oval(x,y,a,b,c,o=None,w=1):d.ellipse((x-a,y-b,x+a,y+b),c,o,w)
def rim(p,w=4):
 line(p,sh,w+2);line(p,gold,w);line(p,sun,1)
def gem(x,y,a,b,cs):
 t=(x,y-b);l=(x-a,y);r=(x+a,y);v=(x,y+b);m=(x-a//3,y-b//4)
 for pts,c in zip([(l,v,r),(l,m,v),(m,r,v),(t,r,m),(t,m,l)],cs):poly(pts,c)
 line([l,t,r,v,l],cs[0]);line([l,t,m,r],cs[-1])
def star(x,y,r,c=white):
 poly([(x-r,y),(x-1,y-1),(x,y-r),(x+1,y-1),(x+r,y),(x+1,y+1),(x,y+r),(x-1,y+1)],c)
jade=['#123044','#177b8b','#0f475b','#33edcd','#defff1']
ruby=['#5b172b','#f45729','#bd2438','#ffbf45','#fff4ad']
blue=['#311e78','#925cff','#4637b4','#59c7ff','#e9ffff']
def leaf(x,y,k,c,h):
 poly([(x,y),(x+2*k,y-6),(x+10*k,y-10),(x+8*k,y-3)],c,dark)
 line([(x+k,y-1),(x+8*k,y-8)],h,2)
for i,n in enumerate(ids):
 im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
 if i<3:
  base,mid,lit=[('#4a2025','#963c27','#ca6332'),('#0c2930','#0d554a','#28846b'),('#191638','#293870','#4562a1')][i]
  poly([(10,7),(52,7),(55,12),(55,57),(10,57)],base,dark)
  d.rounded_rectangle((9,46,53,56),4,'#9e673c',dark,2)
  line([(14,50),(52,50)],'#ffdc91',5);line([(16,51),(50,51)],'#d59351')
  poly([(8,6),(51,6),(54,9),(54,49),(9,49)],base,dark)
  d.rectangle((14,8,52,46),mid);d.rectangle((17,10,50,44),None,gold)
  d.rectangle((19,12,48,42),base);line([(10,9),(10,46)],lit,3)
  for y in (11,39):
   d.rectangle((7,y,16,y+5),br,dark);line([(8,y+1),(15,y+1)],sun);line([(9,y+3),(15,y+3)],gold)
  for y,k in [(7,1),(48,-1)]:
   poly([(41,y),(54,y),(54,y+12*k)],gold,sh);line([(44,y+k),(52,y+k),(52,y+8*k)],sun)
  if i==0:
   line([(33,41),(33,18)],gold,2)
   for y in (36,30,24):
    for k in [-1,1]:leaf(33,y,k,'#db7b22',sun)
   gem(33,17,3,6,ruby)
  if i==1:
   line([(33,39),(33,24)],'#8ff375',2)
   for k in [-1,1]:leaf(33,33,k,'#27ad6e','#dcff95')
   gem(33,22,6,9,jade);star(29,19,3)
  if i==2:
   for j in range(8):
    t=j*math.pi/4;line([(33+8*math.cos(t),27+8*math.sin(t)),(33+13*math.cos(t),27+13*math.sin(t))],gold,5)
   oval(33,27,10,10,br,sun,2);gem(33,27,6,8,blue)
  poly([(21,49),(26,49),(26,61),(23,58),(21,61)],'#e75637',sh)
  im=im.rotate(15,Image.Resampling.NEAREST)
 elif i==3:
  for k in (-1,1):
   poly([(32,60),(32+k*24,32),(32+k*18,8),(32+k*10,22)],br,sh)
   rim([(32,57),(32+k*23,32),(32+k*18,10)],3)
  gem(32,31,16,29,blue);gem(32,30,9,17,jade)
  if i==3:
   pts=[(32+29*math.cos(t/40),32+9*math.sin(t/40)-10*math.cos(t/40)) for t in range(-35,146)]
  rim(pts,2);star(29,22,8);star(54,12,4);star(10,48,4,sun)
 elif i==4:
  for x in (21,30):
   line([(x,21),(x+4,15),(x-1,10),(x+2,5)],'#ffedc8',2)
  oval(30,51,27,8,'#824423',dark);oval(30,49,27,7,'#fff2c4',gold,2);oval(30,49,20,5,'#906349')
  oval(48,35,12,10,None,br,5);oval(48,34,11,9,None,sun,3)
  for j in range(26):
   w=int(20-10*(j/26)**2)
   line([(28-w,25+j),(28+w,25+j)],'#245052')
   line([(30-w,25+j),(24+w,25+j)],'#65b3a1')
   line([(32-w,25+j),(16+w,25+j)],'#d9f4cd')
  oval(28,25,21,8,'#fff6ce',br);oval(28,26,18,6,'#b4451a',gold,2);oval(26,28,12,3,'#f78d24');star(19,26,3)
  leaf(37,21,1,'#34834e','#d1fc83');leaf(37,21,-1,'#208451','#e0fc8a')
  gem(29,40,6,8,jade);line([(18,50),(38,50)],gold,2)
 elif i in [5,6]:
  hot=i==5
  oval(32,11,7,9,None,sh,5);oval(32,10,6,8,None,gold,2)
  poly([(13,21),(51,21),(48,51),(32,60),(16,51)],'#342134',dark)
  for j in range(15,0,-1):
   oval(32,36,j,j+2,(['#982531','#e54521','#ff9023','#ffce56','#fff5af'] if hot else ['#164864','#107b90','#1bbac1','#73f5eb','#ebfff1'])[4-j//4])
  for k in [-1,1]:
   rim([(32+k*18,23),(32+k*15,49),(32,57)],2)
   line([(32+k*11,22),(32+k*9,49)],'#5c372b',2)
  poly([(7,25),(23,12),(41,12),(57,25),(32,21)],'#73502b' if hot else '#184962',dark)
  rim([(8,24),(32,19),(56,24)],2);rim([(23,13),(41,13)],2)
  gem(32,17,5,6,ruby if hot else jade)
  if hot:
   poly([(25,44),(24,36),(29,39),(33,25),(40,37),(38,44)],white)
   for k in [-1,1]:leaf(32+14*k,53,k,'#43653a','#cbec71')
  else:star(32,36,9);gem(32,54,5,7,jade)
 else:
  oval(32,9,6,7,None,br,4);oval(32,9,6,7,None,sun,2)
  oval(32,32,21,21,None,gold,3);oval(32,32,18,18,None,'#ffecbf')
  for k in [-1,1]:
   for j in range(3):
    x=32+k*(29-4*j);y=13+10*j
    poly([(32+k*6,42+j*4),(x,y),(x-k,13+y),(x-7*k,y+20)],'#788cc8',dark)
    line([(32+k*6,42+j*4),(x,y),(x-k,y+10)],'#edffff',3)
   rim([(32,55),(32+15*k,33),(32,11)],3)
  gem(32,33,11,19,jade);star(30,28,7);gem(32,55,4,7,blue)
 if i==7:
  for k in [-1,1]:
   for j in range(3):
    line([(32+k*(27-4*j),23+j*10),(32+k*10,42+4*j)],'#98b6e0',1)
  star(33,34,6)
 if i==4:
  line([(12,35),(20,40),(29,43),(38,40),(46,35)],gold,1)
  line([(13,38),(21,44),(29,46),(38,44),(44,38)],br,1)
  gem(29,40,5,7,jade)
 if i<3:
  for a,b in [(17,22),(41,13),(26,44),(49,36)]:
   star(a,b,2,gold)
 if i in [5,6]:
  for k in [-1,1]:
   line([(32+17*k,29),(32+13*k,34),(32+17*k,39)],gold,1)
   line([(32+8*k,13),(32+13*k,20)],gold,1)
  line([(20,49),(32,52),(44,49)],gold,2)
 import random
 rng=random.Random(32+i)
 for yy in range(64):
  for xx in range(64):
   R,G,B,alpha=im.getpixel((xx,yy))
   if not alpha:continue
   amount=1+.12*math.cos((xx+yy*.45)*.29)+.1*math.cos((xx-yy)*.17)+.12*(1-yy/32)+rng.choice([-.045,0,0,.045])
   if i<3 and (xx+yy)%27 in [2,3]:amount+=.12
   im.putpixel((xx,yy),tuple(min(255,int(q*amount)) for q in (R,G,B))+(alpha,))
 mask=im.getchannel('A').filter(ImageFilter.MaxFilter(3));bg=Image.new('RGBA',im.size,dark);bg.putalpha(mask);bg.alpha_composite(im);im=bg
 p=A/f'textures/item/{n}.png';im.save(p)
 mp=A/f'models/item/{n}.json';model=json.loads(mp.read_bytes())
 icon=dict(parent='minecraft:item/generated',textures=dict(layer0='tnc:item/'+n))
 if i in [3,5,6,7]:
  h=A/f'models/item/material_held/{n}.json'
  if 'loader' not in model:h.write_bytes(mp.read_bytes())
  icon=dict(loader='forge:separate_transforms',textures=dict(particle='tnc:item/'+n),base=dict(parent='tnc:item/material_held/'+n),perspectives=dict(gui=icon))
 mp.write_text(json.dumps(icon,indent=2)+'\n','utf8')
 big=im.resize((192,192),0);sheet.paste(big,(i%4*216+12,i//4*208+8),big)
sheet.save('build/guild-items.png')
