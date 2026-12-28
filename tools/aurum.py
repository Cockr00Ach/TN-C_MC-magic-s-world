from PIL import Image, ImageDraw,ImageFilter
import math,random,json,re,sys,zipfile
from pathlib import Path as P
from math import sin,cos,pi
A=P("src/main/resources/assets/tnc")
D=P("questbook/dawn/tech/assets/tnc")
(D/'textures/item/aurum').mkdir(parents=True,exist_ok=True)
(D/'models/item/aurum_held').mkdir(parents=True,exist_ok=True)
ids=re.findall(r'\("([a-z_]+)"',P("src/main/java/com/tnc/tnc/life/routes/RouteKind.java").read_text('utf8'))
assert len(ids)==51
ids+='magic_forge forge_firebrick forge_core forge_exhaust mana_copper_coil mana_meter mana_building_ruler flowing_mana_bucket abyssal_mana_water_bucket mana_bottle refined_mana_bottle collapsed_mana_singularity mana_ash botanical_mana_filament energy_saving_crystal forge_guide mana_generator mana_battery mana_work_lamp mana_paper_press mana_cable forge_copper_frame forge_input_port forge_output_port forge_mana_injector insulating_forge_clay copper_coin silver_coin gold_coin'.split()
ids+=[n+'_'+str(i) for n in ('mana_bottle','refined_mana_bottle') for i in range(1,5)]
K='#180f23';S='#462135';B='#934628';G='#eda044';Y='#fff0a5';W='#fffef3';Dk='#16213a';M='#385170';L='#9db5cc'
pal=[('#0b4356','#17bbc4','#88fff0'),('#772130','#ff6528','#ffdf57'),('#37206a','#9753fe','#f5adff'),('#164538','#50bc57','#e0ff74'),('#493058','#548ef8','#b7efff')]
def ln(p,c,w=1):d.line(p,c,w,joint='curve')
def poly(p,c,o=K):d.polygon(p,c,o)
def box(x,y,u,v,c,o=K):d.rectangle((x,y,u,v),c,o)
def el(x,y,a,b,c,o=K,w=1):d.ellipse((x-a,y-b,x+a,y+b),c,o,w)
def ray(x,y,t,r):return round(x+cos(t)*r),round(y+sin(t)*r)
def bar(p,w=6,metal=False):
 for j,c in enumerate((K,Dk,M,L,W) if metal else (K,S,B,G,Y)):
  ln(p,c,max(1,w-2*j))
def star(x,y,r,c=W):
 poly([(x-r,y),(x-1,y-1),(x,y-r),(x+1,y-1),(x+r,y),(x+1,y+1),(x,y+r),(x-1,y+1)],c,None)
def jewel(x,y,a,b,p=None):
 u,v,w=p or C
 top=(x,y-b);right=(x+a,y);bot=(x,y+b);left=(x-a,y);m=(x-a//3,y-2)
 poly([top,right,bot,left],u);poly([top,m,left,bot],v,None);poly([top,right,m,left],w,None)
 ln([left,top,right,bot,left],K);ln([left,top,m,bot],w);ln([left,top,m],W);ln([m,right],v)
 if a>6:star(x-a//3,y-3,4)
def deck(x,y,r,h=7,col=None):
 a,b,c=col or (S,B,G);v=r//3
 poly([(x-r,y),(x+r,y),(x+r,y+h),(x,y+h+v),(x-r,y+h)],a)
 poly([(x-r+1,y+1),(x,y+v),(x,y+v+h-1),(x-r+1,y+h-1)],b,None)
 poly([(x-r,y),(x,y-v),(x+r,y),(x,y+v)],c)
 ln([(x-r+1,y+1),(x,y+v+1),(x+r-1,y+1)],Y)
 ln([(x-r+2,y+h-2),(x,y+v+h-2),(x+r-2,y+h-2)],G)
def disk(x,y,r,h=6):
 el(x,y+h,r,r//3,S);box(x-r,y,x+r,y+h,B,None);el(x,y,r,r//3,G);el(x,y,r-3,r//3-2,Dk,Y)
def stand(r=19):
 deck(32,47,r,6,(K,Dk,M));deck(32,43,r-3,5);bar([(32,44),(32,22)],13)
def ring(x,y,r,gear=False):
 for j in range(12):
  a=j*pi/6
  if gear:bar([ray(x,y,a,r-2),ray(x,y,a,r+4)],6)
 el(x,y,r,r,None,K,7);el(x,y,r-1,r-1,None,B,5);el(x,y,r-2,r-2,None,G,3);el(x,y,r-3,r-3,None,Y)
 for j in range(4):jewel(*ray(x,y,j*pi/2,r-2),3,4)
def steam(x,y):
 for k in [-1,1]:ln([(x+5*k,y),(x+8*k,y-5),(x+4*k,y-10),(x+6*k,y-15)],c,2)
def arrow(x,y,k):
 ln([(x-10*k,y),(x+9*k,y)],c,4);ln([(x+1*k,y-8),(x+9*k,y),(x+1*k,y+8)],c,4)
def wing(x,y,k):
 for j in range(3):
  u=x+k*(16-3*j);v=y-13+j*7
  poly([(x,y+j*3),(u,v),(u-2*k,v+7),(x,y+j*3+6)],L)
  ln([(x,y+j*3),(u,v)],W,2)
def torch(x,y):
 poly([(x-9,y+6),(x-11,y-2),(x-7,y-12),(x-5,y-7),(x+1,y-21),(x+10,y-5),(x+9,y+6),(x,y+11)],b)
 jewel(x,y,6,10,(b,c,W))
def cabinet():
 deck(32,43,24,8,(K,Dk,M));box(12,23,52,44,Dk)
 for x in [13,50]:bar([(x,21),(x,43)],7)
 deck(32,17,24)
def leaf(x,y,k):
 poly([(x,y),(x+3*k,y-11),(x+14*k,y-17),(x+12*k,y-6)],'#36ad68')
 ln([(x,y),(x+10*k,y-13)],'#dcff7d',2)
def draw(i,n):
 global im,d,C,a,b,c
 im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
 C=pal[next((j for j,g in enumerate([[5,8,11,12,20,22,26,30,32,46,51,52,53,54,55,66,72,75],[6,9,17,28,29,35,39,41,44,45,50,63,69,76],[2,16,18,23,24,25,34,36,38,49,64],[3,4,10,15,21,31,33,40,42,43,47,48,59,61]] ,1) if i in g),0)]
 C=pal[{2:0,5:0,6:1,7:2,8:0,9:1,10:2,11:0,12:4,33:1,45:2,47:1,56:1,59:0,60:4,64:2,65:3,89:2,90:3,91:0,92:2,93:2,94:0,95:4,96:3}[i]] if i in [2,5,6,7,8,9,10,11,12,33,45,47,56,59,60,64,65,89,90,91,92,93,94,95,96] else C
 a,b,c=C
 if i>=89:
  if i==89:
   for x,y in [(19,38),(43,38),(31,22)]:deck(x,y,16,13,(Dk,M,a));jewel(x,y+7,3,5)
  if i==90:
   bar([(14,55),(44,15)],9);ring(43,18,14)
   leaf(30,36,-1);jewel(43,18,6,10)
  if i==91:
   el(31,34,22,23,a);el(29,32,19,20,b);el(22,26,8,8,c);leaf(33,17,1);leaf(32,16,-1);star(20,26,6)
  if i==92:
   for j in range(8):bar([ray(32,32,j*pi/4,13),ray(32,32,j*pi/4,28)],6)
   ring(32,32,21);jewel(32,32,13,23);star(32,32,9)
  if i==93:
   for k in (-1,1):jewel(32+16*k,36,9,17)
   jewel(32,31,13,26);ln([(19,32),(32,42),(45,32)],G,3)
  if i==94:
   for x,y in [(12,19),(34,27)]:
    poly([(x,y),(x+16,y),(x+16,y+13),(x+23,y+19),(x+24,y+28),(x,y+28)],M)
    ln([(x,y+24),(x+23,y+24)],G,4);wing(x+6,y+7,-1);jewel(x+10,y+8,5,7)
  if i==95:
   for k in [-1,1]:
    for j in range(5):
     x=32+k*(28-j*3)
     poly([(32,40+j*3),(x,4+j*9),(x-k*2,21+j*7)],pal[[2,4,0,3,1][j]][1])
     ln([(32,40+j*3),(x,4+j*9)],Y,2)
   jewel(32,39,7,16)
  if i==96:
   bar([(10,54),(47,11)],7)
   for x in [24,40]:leaf(x,64-x,-1);leaf(x,64-x,1)
   jewel(47,13,6,10)
 elif n.endswith('_coin'):
  u,v,w,h=[('#6e2922','#be542a','#ff9954','#ffdf98'),('#293255','#617ca6','#bddff5','#ffffff'),('#883616','#e38418','#ffce36','#fff8b1')][i-78]
  el(32,35,26,25,u);el(32,33,26,24,v)
  for x in range(10,56,4):
   y=round(33+math.sqrt(26**2-(x-32)**2));ln([(x,y-4),(x,y)],w,2)
  for r,col in [(26,u),(25,w),(23,v),(22,u),(20,w),(18,v)]:el(32,29,r,r,col,None)
  for j in range(24):ln([ray(32,29,j*pi/12,19),ray(32,29,j*pi/12,21)],h,2)
  for j in range(i-77):
   x=32+8*j-4*(i-78);bar([(x,22),(x,36)],6);ln([(x-1,21),(x-1,36)],h,2)
  for k in [-1,1]:
   ln([(32,45),(32+11*k,39),(32+15*k,28)],w,2)
   for j in range(3):ln([(32+k*(8+j*3),40-j*4),(32+k*(5+j*3),36-j*4)],h,2)
  ln([(21,20),(32,13),(43,20)],h,3);star(15,12,6);star(49,44,4,h)
 elif i in [8,9,10,34,37,39]:
  r=26
  if i==39:
   deck(32,29,r,10);deck(32,26,22,4,C);arrow(32,26,1);return
  if i in [9,10,34]:disk(32,46,19)
  deck(32,30,r,15,(K,a,b));deck(32,27,r,5)
  poly([(10,27),(32,20),(54,27),(32,34)],b,a)
  ln([(12,27),(32,32),(51,26)],c,2)
  if i==37:
   for j in range(9):el(32+(j%3-j//3)*6,22+(j%3+j//3)*3,3,2,pal[j%5][2])
  else:
   jewel(32,43,5,7)
   if i==34:el(32,17,12,12,Y);el(37,13,11,11,Dk,None)
   else:
    for j in range({8:1,9:2,10:3}[i]):jewel(32+(j-(i-8)/2)*13,21-3*(j%2),5,8+j*2)
  star(19,24,4)
 elif i in [5,6,7,56,65,72]:
  for j in range(3):
   y=42-j*10;el(31,y,22,10,None,K,9);el(31,y-1,21,9,None,B if i==56 else a,7);el(31,y-2,20,8,None,G if i==56 else b,4);el(31,y-3,20,7,None,Y if i==56 else c)
  bar([(14,14),(10,39),(17,52)],7, i==72)
  jewel(46,36,7,10)
  if i in [7,65]:star(32,12,8)
  if i==72:bar([(42,16),(56,9)],6,True)
 elif i in [11,12,33,43,44,48,51]:
  if i not in [43,44,48]:stand()
  y=29 if i in [43,44,48] else 24
  if i==12:wing(20,37,-1);wing(44,37,1)
  if i==33:
   for j in range(12):ln([ray(32,y,j*pi/6,17),ray(32,y,j*pi/6,23)],Y,3)
  if i in [11,12,33,48]:el(32,y,17,17,a);el(32,y,14,14,b);ln([(20,y+4),(36,y-12)],c,4)
  ring(32,y,23 if i in [43,44,48] else 18,i==51)
  if i==48:poly([(21,42),(30,26),(44,13),(35,33)],'#e95037');jewel(32,y,4,5)
  elif i in [43,44]:
   for j in range(1 if i==43 else 2):ln([(21,34+j*8),(32,22+j*8),(43,34+j*8)],c,4)
   wing(20,50,-1);wing(44,50,1)
  elif i==51:
   for j in range(3):jewel(32+(j-1)*11,y+3-(j%2)*9,5,9,pal[j])
  else:star(32,y,11)
 elif i in [14,15,19,27,30,41,50,70]:
  if i==30:stand();ring(32,23,18,True);jewel(32,23,8,8);return
  el(32,11,8,8,None,G,3)
  if i==50:steam(32,20)
  if i!=27:
   box(15,21,49,48,a);el(32,34,14,16,b);el(32,34,10,13,c)
   for k in [-1,1]:bar([(32+k*16,21),(32+k*13,49)],6)
   disk(32,48,17);jewel(32,50,4,6)
   if i==15:wing(17,32,-1);wing(47,32,1)
   if i==19:leaf(31,43,-1);leaf(33,43,1)
   if i==41:ln([(18,25),(46,43),(18,43),(46,25)],M,3)
   if i==50:disk(32,33,22,14);jewel(32,43,7,9)
   if i==70:box(18,26,46,44,a);star(32,34,9)
   else:star(32,31,6)
  else:
   el(32,49,6,7,G);poly([(9,48),(16,36),(19,20),(32,13),(45,20),(48,36),(55,48)],B);ln([(23,23),(21,37),(16,45)],Y,4);disk(32,47,24,3);jewel(32,33,6,8)
  poly([(7,23),(32,8),(57,23),(32,20)],M if i==70 else B);ln([(8,22),(32,18),(56,22)],G,3);jewel(32,15,4,6)
 elif i in [1,2,3,18,23,28,36,40,46,47,49]:
  stand();disk(32,40,18)
  if i==2:leaf(31,40,-1);leaf(33,40,1);jewel(32,21,10,16)
  if i==3:
   for x,y in [(16,22),(30,15),(46,22)]:ln([(x,y),(x-4,y+6),(x,y+14)],c,3)
   el(32,31,9,8,G);jewel(32,32,5,5)
  if i==1:
   ring(32,23,18);jewel(32,24,10,17);star(19,12,5)
  if i in [18,40]:
   bar([(32,38),(32,16),(49,16)],9);disk(32,15,19)
   for x in (13,23,45,54):jewel(x,28+5*(x%2),3,6)
   if i==40:arrow(32,38,1)
  if i==23:el(32,26,13,17,'#ffdb89');jewel(32,24,5,7);leaf(29,42,-1)
  if i==28:ring(32,24,14);jewel(32,35,7,11);star(42,12,6)
  if i==36:
   for j in range(3):jewel(16+j*16,26-6*(j%2),6,11)
   el(32,11,16,5,None,Y,2)
  if i==46:
   for x in [19,45]:bar([(x,36),(x,10)],7);jewel(x,10,4,6)
   jewel(32,23,7,12);ln([(25,22),(39,22)],W,2)
  if i==47:torch(32,27)
  if i==49:
   for x,y in [(21,17),(32,11),(43,17)]:el(x,y,4,6,c)
   jewel(32,30,12,11);wing(20,37,-1);wing(44,37,1)
 elif i in [4,13,17,20,22,24,25,26,31,32,35,38]:
  stand()
  if i==4:
   for r,col in [(20,G),(17,K),(15,b),(11,Y),(8,b),(4,W)]:el(32,24,r,r,col)
  if i==13:
   bar([(9,40),(54,40)],13);ring(32,22,14,True);ln([(19,22),(45,22)],G,4)
  if i==17:disk(32,32,24,10);[el(17+j*8,27-j%2*6,5,5,'#dfa944') for j in range(5)];leaf(34,21,1)
  if i==20:ring(32,25,18,True);bar([(7,48),(52,19)],11);jewel(32,31,5,5)
  if i==22:box(13,17,51,39,B);steam(32,19);ln([(15,24),(49,24),(49,31),(15,31)],c,3)
  if i==24:bar([(24,47),(14,22),(37,10),(46,23)],12);jewel(14,22,6,6);ln([(38,40),(36,28),(46,22),(56,28),(54,40)],G,4)
  if i==25:poly([(8,16),(56,16),(38,36),(26,36)],B);disk(32,16,24);[el(21+10*j,14,5,5,pal[j][1]) for j in range(3)];leaf(32,41,1)
  if i==26:
   for k in range(4):bar([(5,30+k*9),(39,8+k*9)],5)
   for k in (0,13):bar([(6+k,48+k//2),(40+k,10+k//2)],7,True)
  if i==31:disk(32,36,21);torch(32,25);ring(32,28,18)
  if i==32:
   for k in [-1,1]:ln([(32,18),(32+14*k,9),(32+24*k,17),(32+27*k,30)],c,2)
   disk(32,19,12);jewel(32,15,5,9)
  if i==35:bar([(17,31),(50,13)],17);el(50,13,9,10,b,Y,3);star(48,11,6);ln([(30,35),(16,56)],G,4)
  if i==38:
   for x in (14,48):bar([(x,45),(x,16)],6)
   deck(32,15,23);jewel(32,30,8,10);ln([(20,24),(44,38),(20,38),(44,24)],Y,2)
 elif i in [29,42,45,63,66]:
  if i==29:
   stand(25)
   for j in range(4):disk(32,40-j*9,21-j*4,4)
   jewel(32,12,6,11);ln([(6,33),(16,22),(11,14)],c,2)
  elif i in [45,63]:
   el(32,32,21,21,a);ring(32,32,23)
   for j in range(3):
    t=j*2*pi/3;ln([ray(32,32,t+k*.1,4+k*.64) for k in range(37)],b,3)
   el(32,32,11,11,K,c,2);star(20,29,6)
   if i==63:ln([(20,4),(27,15),(23,21),(34,36),(30,43),(42,60)],Y,3)
  else:
   jewel(32,32,19,29)
   if i==42:
    for k in [-1,1]:ln([(32,4),(32+k*27,21),(32+k*19,44),(32,58)],Y,2)
   else:leaf(32,51,-1);leaf(32,51,1)
 elif i in [57,58]:
  bar([(10,54),(51,10)],12);bar([(13,54),(54,12)],4,True)
  if i==57:ring(41,20,14);jewel(41,20,6,10)
  else:
   for j in range(5):ln([(14+j*7,42-j*7),(20+j*7,48-j*7)],Y,2)
   jewel(52,11,6,8)
 elif i in [59,60]:
  el(32,26,22,22,None,L,3);poly([(9,22),(55,22),(48,53),(32,58),(16,53)],M)
  disk(32,22,23,3);el(32,22,19,5,b);jewel(32,41,9,12)
  ln([(14,28),(19,50)],L,4);star(23,21,5)
 elif i in [61,62] or i>=81:
  filled=0 if i<81 else (i-81)%4+1
  C=pal[2 if n.startswith('refined') else 0];a,b,c=C
  el(32,38,20,21,Dk,L,2);box(24,10,40,27,M,Y);disk(32,10,12)
  for y in range(55-8*filled,56):
   w=int(math.sqrt(max(0,17**2-(y-38)**2)));ln([(32-w,y),(32+w,y)],b if y>57-8*filled else c)
  ln([(18,41),(18,32),(22,28)],W,3);ln([(14,46),(32,56),(50,46)],G,4);jewel(32,53,4,6)
  if n.startswith('refined'):wing(20,34,-1);wing(44,34,1)
 elif i in [64,77]:
  for j in range(3):deck(21+22*(j%2)+10*(j//2),39-17*(j//2),17,11,C if i==64 else (S,B,G))
  if i==64:star(32,17,7)
 elif i==67:
  poly([(7,14),(46,4),(58,48),(18,59)],B);ln([(7,14),(17,57),(56,48)],Y,4);ring(34,30,14,True);torch(34,31)
 elif i in [78,79,80]:raise AssertionError
 else:
  cabinet()
  if i==71:box(14,25,50,44,M)
  if i in [16,71]:bar([(14,39),(14,12),(50,12),(50,39)],8);disk(32,31,14);bar([(32,6),(32,24)],8);ln([(15,39),(49,39)],W,4)
  elif i==21:
   for j in range(7):ln([(17+5*j,12),(17+5*j,40)],c if j%2 else G,2)
   bar([(10,28),(53,21)],6)
  elif i==52:box(20,25,44,45,K,G);torch(32,35)
  elif i==53:
   for j in range(3):ln([(14,24+j*7),(49,24+j*7)],G,2);ln([(24+j%2*12,25+j*7),(24+j%2*12,31+j*7)],B,3)
  elif i==54:ring(32,32,14);jewel(32,32,9,14)
  elif i==55:disk(32,14,14,10);steam(32,16)
  elif i==68:ring(32,31,12,True);star(32,31,8)
  elif i==69:
   for j in range(3):box(19+9*j,25,25+9*j,40,b,Y)
  elif i==73:box(19,25,44,40,K,G);ln([(19,25),(44,40),(44,25),(19,40)],G,2)
  elif i in [74,75]:arrow(32,32,1 if i==74 else -1)
  elif i==76:jewel(32,25,9,18);arrow(32,40,-1)
  else:raise ValueError((i,n))
ids+='abyss_tower_brick symbiosis_marker giant_mana_fruit astral_wand_core shadow_mana_crystal tailwind_boots aurora_wings verdant_branch'.split()
def finish(i,n):
 draw(i,n)
 if i==12:ln([(17,22),(31,10),(47,23)],W,2);jewel(32,23,6,11)
 if i==71:ln([(21,37),(43,37),(47,51),(25,51),(21,37)],W,4)
 if i==7:wing(16,36,-1);star(47,17,7)
 if i==22:ln([(16,38),(48,38)],Y,2);jewel(32,28,5,8,pal[1])
 if i==3:wing(19,31,-1);wing(45,31,1)
 if i==8:el(32,28,14,3,None,W)
 if i==42:star(31,32,9)

 rng=random.Random(41+i)
 for y in range(64):
  for x in range(64):
   r,g,b,t=im.getpixel((x,y))
   if t:
    k=1+.11*math.cos((x+y*.65)*.32)+.08*math.sin(y*.43)+.10*(1-y/32)+rng.uniform(-.05,.05)
    im.putpixel((x,y),tuple(min(255,int(f*k)) for f in (r,g,b))+(255,))
 mask=im.getchannel('A').filter(ImageFilter.MaxFilter(3))
 img=Image.new('RGBA',im.size,K);img.putalpha(mask);img.alpha_composite(im)
 img.save(D/f'textures/item/aurum/{n}.png')
 old=(A/f'models/item/{n}.json').read_bytes()
 v=json.loads(old)
 overrides=v.pop('overrides',None)
 (D/f'models/item/aurum_held/{n}.json').write_bytes(old if not overrides else json.dumps(v,indent=2).encode())
 tex='tnc:item/aurum/'+n
 wrap={'loader':'forge:separate_transforms','textures':{'particle':v.get('textures',{}).get('particle',tex)},'base':{'parent':'tnc:item/aurum_held/'+n},'perspectives':{'gui':{'parent':'minecraft:item/generated','textures':{'layer0':tex}}}}
 if overrides:wrap['overrides']=overrides
 (D/f'models/item/{n}.json').write_text(json.dumps(wrap,indent=2)+'\n')
 return img
if __name__=='__main__':
 sheet=Image.new('RGB',(8*100,12*100),'#131928')
 for j,n in enumerate(ids):
  v=finish(j+1,n).resize((88,88),0);sheet.paste(v,((j%8)*100+6,(j//8)*100+6),v)
 sheet.save('questbook/dawn/tech-preview.png')
