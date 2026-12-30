import gzip,struct,itertools
from math import sin,cos
from pathlib import Path

OUT=Path(__file__).resolve().parents[1]
NBT=OUT/'src/main/resources/data/tnc/structures/tribes'
TITLES=['逐风人马','潮汐人鱼','木精灵']
CODES=['windstep','tideglass','heartwood']

class Model:
 def __init__(self,t,code,*_):
  self.t=t
  self.id=CODES[t]+'_'+code


# Original authored layouts with vanilla furniture and explicit block states.
palette=dict(log='spruce_log',oak='stripped_oak_log',wood='spruce_planks',deck='oak_planks',dark='dark_oak_planks',red='red_wool',wine='red_terracotta',sand='smooth_sandstone',cloth='white_wool',ochre='yellow_terracotta',blue='cyan_wool',lamp='shroomlight',gold='gold_block',stone='stone_bricks',moss='mossy_stone_bricks',slate='deepslate_tiles',reef='prismarine',tile='prismarine_bricks',deep='dark_prismarine',white='quartz_block',pearl='sea_lantern',foam='calcite',aqua='cyan_concrete',rose='pink_concrete',coral='brain_coral_block',sun='horn_coral_block',violet='bubble_coral_block',kelp='warped_wart_block',leaf='oak_leaves',olive='azalea_leaves',lime='lime_terracotta',pine='green_terracotta',teal='oxidized_cut_copper',flower='flowering_azalea_leaves',pot='terracotta',soil='rooted_dirt',hay='hay_block',berry='nether_wart_block',green='moss_block',fruit='honeycomb_block')
palette.update(bark='stripped_spruce_log',pendant='lantern',chain='chain',lantern='lantern',wet_chain='chain',
 wet_lamp='soul_lantern',barrel='barrel',smoker='smoker',low_table='spruce_slab',eave='dark_oak_slab',
 rug_blue='cyan_carpet',rug_green='moss_carpet',rug_gold='yellow_carpet',rug_wine='red_carpet',
 pot_small='flower_pot',pot_fern='potted_fern',pot_azalea='potted_flowering_azalea_bush',
 target='target',cake='cake',candles='yellow_candle',shell_slab='quartz_slab',
 fletcher='fletching_table',cartography='cartography_table',books='bookshelf',craft='crafting_table',
 pane='lime_stained_glass',lectern='lectern',composter='composter')
props={'pendant':dict(hanging='true'),'wet_lamp':dict(hanging='true',waterlogged='false'),
 'wet_chain':dict(waterlogged='false'),'shell_slab':dict(waterlogged='false'),
 'low_table':dict(type='top'),'eave':dict(type='top'),'candles':dict(lit='true',candles='3')}
for key,mat in [('chair','dark_oak'),('seat','spruce'),('reef','prismarine_brick')]:
 for direction in ['north','east','south','west']:
  k=key+'_'+direction[0]
  palette[k]=mat+'_stairs'
  props[k]=dict(facing=direction,waterlogged='false')

palette.update(rail='spruce_fence',cauldron='water_cauldron',anvil='anvil',smith='smithing_table',brazier='campfire')
props['cauldron']=dict(level='3')
palette['ladder']='ladder'
props['ladder']=dict(facing='south')
# Structure placement uses knownShape, so bake the vanilla horizontal connections.
def rail_sides(v,p):
 x,y,z=p
 return {name:str(v.get((x+dx,y,z+dz)) in ('rail','log','wood','deck','bark','oak','books','barrel','pine','teal')).lower()
         for name,dx,dz in [('north',0,-1),('south',0,1),('west',-1,0),('east',1,0)]}

def block_variant(v,p):
 if v[p]!='rail':return v[p]
 sides=rail_sides(v,p)
 key='fence_'+''.join(k[0] for k,value in sides.items() if value=='true')
 palette[key]=palette['rail']
 props[key]=sides
 return key
def seq(x,x2):return range(min(x,x2),max(x,x2)+1)
class Site:
 def __init__(self,t,code,name):
  self.model=Model(t,code,name,'建筑');self.v={}
 def P(self,x,y,z,c):self.v[x,y,z]=c
 def C(self,x,y,z,X,Y,Z,c):
  for k in itertools.product(seq(x,X),seq(y,Y),seq(z,Z)):self.v[k]=c
 def col(self,x,z,y,Y,c):self.C(x,y,z,x,Y,z,c)
 def disc(self,x,y,z,r,c,cut=0,edge=False):
  for a in range(-r,r+1):
   k=r-max(0,abs(a)+cut-r)
   for b in range(-k,k+1):
    if not edge or max(abs(a),abs(b))==r or abs(a)+abs(b)==2*r-cut:self.P(x+a,y,z+b,c)
 def flag(self,x,z,y,h,c='red',s=1):
  self.col(x,z,y,y+h,'log');self.P(x,y+h,z,'gold')
  self.C(x+s,y+h-1,z,x+3*s,y+h-2,z,c)
  self.P(x+s*2,y+h-1,z,'ochre' if c!='cloth' else 'blue')
  self.P(x+s*4,y+h-2,z,c)
 def tree(self,x,z,h,r=3):
  self.col(x,z,0,h,'log')
  for q in [-1,1]:
   self.col(x+q,z,h-3,h-1,'log')
   self.col(x,z+q,0,2,'log')
  for j in range(3):self.disc(x,h+j,z,r-max(0,j-1),['leaf','olive','flower'][j],min(r-1,2))
  self.disc(x,h+3,z,max(1,r-2),'olive',1)
 def fan(self,x,z,y,s=1,c='violet'):
  self.col(x,z,y,y+3,c); self.col(x+s,z,y+1,y+2,c);self.col(x-s,z,y+2,y+4,c)
  self.P(x+s,y+3,z,'rose');self.P(x,y+4,z,'pearl')
 def panel(self,x,y,z,c='red'):
  for j,ww in enumerate([1,2,2,2,1]):
   self.C(x-ww,y+j,z,x+ww,y+j,z,'wood')
   for d in range(-ww,ww+1):
    r=abs(2-j)+abs(d)
    self.P(x+d,y+j,z-1,c if r in (0,3) else 'cloth' if r==1 else 'ochre')
 def wind(self,i):
  P,C,L,D=self.P,self.C,self.col,self.disc
  if i==0:
   D(0,0,0,8,'wood',4);D(0,0,0,7,'deck',4)
   for y in range(1,6):
    D(0,y,0,7,('wine','cloth','cloth','cloth','red')[y-1],4,True)
    for x in range(-2,3):
     if y<=4:self.v.pop((x,y,-7))
   C(-1,1,-9,1,1,5,'red');C(-2,0,-9,2,0,-8,'wood')
   for j,r in enumerate([8,7,6,5,4,3,2,1]):
    D(0,6+j,0,r,['red','wine','cloth','cloth','ochre','red','wine','gold'][j],r//2,True)
    if j<7:D(0,6+j,0,r-1,'log' if j==0 else ['red','cloth','cloth','ochre','red','wine','gold'][j],(r-1)//2,True)
    for s in [-1,1]:
     for u in [-1,1]:
      P(r*s,6+j,u*(r-r//2),'ochre')
      P((r-r//2)*s,6+j,u*r,'ochre')
   C(-1,13,-1,1,13,1,'ochre');self.flag(0,0,13,5)
   for q in [-1,1]:
    for x,z in [(3,-7),(7,-3),(7,3),(3,7)]:L(x*q,z,1,6,'log')
    C(q*4,1,-2,q*4,1,4,'dark');C(q*5,1,-2,q*5,1,4,'hay')
    C(q*3,1,-9,q*3,6,-9,'log');P(q*3,7,-9,'lamp');P(q*3,8,-9,'gold')
    C(q*3,5,-9,q*3,5,-7,'wine');C(q*4,5,-9,q*4,7,-9,'red')
    C(q*3,6,-9,q*3,6,-6,'wood')
    P(q*2,5,-9,'lamp');L(q*7,-4,1,8,'log');P(q*7,9,-4,'gold')
    C(q*7,7,-4,q*7,8,-2,'blue')
   C(-3,6,-9,3,6,-9,'ochre');C(-2,7,-9,2,7,-9,'red')
   P(0,8,-9,'gold');P(0,7,-9,'lamp')
   C(-2,1,5,2,1,6,'dark');C(-1,2,6,1,4,6,'wine');P(0,4,6,'gold')
  if i==1:
   C(-5,0,-2,5,0,2,'wood')
   for q in (-1,1):
    for z in (-1,1):
     L(q*4,z,1,7,'log');P(q*4,2,z,'ochre');P(q*4,6,z,'ochre')
     C(q*4,7,z,q*5,8,z,'wine');P(q*5,9,z,'gold')
    self.flag(q*4,0,0,12,'cloth',q)
    C(q*3,5,-1,q*3,7,1,'red');P(q*3,5,-2,'lamp')
    for j in range(3):C(q*(j+1),8+j,-1,q*(j+1),9+j,-1,'cloth')
   C(-4,7,-1,4,7,1,'wood');C(-3,8,0,3,8,0,'red')
   L(0,-1,7,9,'gold');P(0,6,-1,'lamp')
   C(-2,0,-2,2,0,2,'wine')
  if i==2:
   C(-6,0,-4,6,0,4,'wood');C(-5,0,-3,5,0,3,'deck')
   for q in [-1,1]:
    for u in [-1,1]:
     L(q*5,u*3,1,6,'log');P(q*5,4,u*3,'ochre')
    C(-4,1,2*q,4,1,2*q,'dark')
   for x in range(-6,7):
    for z in range(-4,5):
     y=8-abs(z)//2
     c='cloth' if (x+1)%4<2 else 'red'
     if abs(z)==4:L(x,z,y-(x%2),y,c)
     elif abs(z) in (1,3):L(x,z,y-1,y,c)
     else:P(x,y,z,c)
   C(-6,8,0,6,8,0,'ochre');C(-6,6,-3,6,6,-3,'log');C(-6,6,3,6,6,3,'log')
   C(-4,1,0,4,2,0,'wood')
   for x in [-3,0,3]:P(x,3,0,'fruit' if x else 'lamp');L(x,0,6,7,'dark');P(x,5,0,'lamp')
  if i==3:
   C(-15,0,-4,15,0,4,'wood');C(-14,0,-3,14,0,3,'deck')
   for j in range(-2,3):
    x=j*6;L(x,2,1,5,'log');self.panel(x,2,2)
    for q in [-1,1]:P(x+q,1,2,'hay');P(x+q,1,1,'hay')
    C(x,0,-4,x,0,0,'wine');P(x,0,-3,'cloth')
   for q in [-1,1]:self.flag(15*q,2,0,8,'red',-q)
 def sea(self,i):
  P,C,L,D=self.P,self.C,self.col,self.disc
  if i==0:
   D(0,0,0,9,'deep',4);D(0,1,0,8,'tile',4);D(0,1,0,6,'reef',3)
   C(-3,0,-10,3,0,-7,'tile');C(-2,1,-9,2,1,-7,'white')
   for j,r in enumerate([9,8,7,6,5,4,3,2]):
    y=8+j
    D(0,y,0,r,['white','deep','reef','reef','tile','tile','aqua','white'][j],r//2,True)
    D(0,y,0,r-1,'tile' if j else 'deep',(r-1)//2,True)
    for q in [-1,1]:
     for k in [-1,1]:
      P(q*r,y,k*(r-r//2),'white');P(k*(r-r//2),y,q*r,'white')
     P(q*r,y,0,'pearl' if j%3==1 else 'white');P(0,y,q*r,'white')
   D(0,15,0,2,'white',1);D(0,16,0,1,'pearl',1);P(0,17,0,'pearl')
   for q in (-1,1):
    for x,z in [(4,-7),(7,-4),(7,0),(7,4),(4,7)]:
     L(x*q,z,2,8,'white');L(x*q,z,2,3,'deep');P(x*q,6,z,'pearl')
     L((x-1)*q,z,7,8,'tile')
    for u in [-1,1]:
     x=7*q;z=6*u; D(x,0,z,1,'deep');L(x,z,1,10,'tile')
     L(x+q,z,1,6,'deep');L(x,z+u,1,8,'reef');P(6*q,8,7*u,'tile');P(x,10,z,'white');L(x,z,11,12,'pearl')
     for k in [-1,1]:L(x+k,z,10,11,'white')
     self.fan(8*q,4*u,1,q,'coral')
    L(q*3,-8,1,5,'deep');L(q*3,-8,5,7,'white')
    for j in range(4):L(q*(3-j),-8,6+j,7+j,'white')
    P(q*3,4,-9,'pearl');L(q*3,-9,1,3,'tile')
    C(q*3,2,-3,q*3,2,4,'deep')
    for z in [-4,0,4]:P(q,1,z,'pearl')
   L(0,-9,9,10,'pearl');P(0,11,-9,'white')
   D(0,2,5,2,'white',1)
   for k in range(-3,4):
    L(k,6,2,6-abs(k),'rose' if k%2 else 'foam')
   D(0,3,5,1,'pearl',1)
  if i==1:
   C(-7,0,-2,7,0,2,'reef')
   for q in [-1,1]:
    C(3*q,1,-1,5*q,3,1,'deep')
    L(4*q,0,3,9,'tile');L(3*q,-1,2,6,'white');L(3*q,1,2,6,'white')
    L(4*q,-1,3,7,'reef');P(4*q,5,-1,'pearl')
    for k in range(4):
     C(q*(3-k),6+k,-1,q*(3-k),7+k,1,'tile')
     P(q*(3-k),6+k,-1,'white')
    L(5*q,0,4,7,'reef');L(4*q,0,9,10,'white');P(q*4,11,0,'pearl')
    self.fan(q*6,-1,1,-q,'coral' if q>0 else 'violet')
   L(0,0,7,11,'white');L(0,-1,8,10,'pearl');P(0,12,0,'pearl')
  if i==2:
   D(0,0,0,6,'reef',3);D(0,0,0,5,'sand',3)
   for q in [-1,1]:
    C(q*5,1,-2,q*5,2,3,'tile');C(2*q,1,4,5*q,3,4,'deep')
    self.fan(4*q,1,1,q,'sun');self.fan(5*q,-3,1,q,'violet')
    L(q*3,-4,1,2,'white');P(q*3,3,-4,'pearl')
   for x in range(-4,5):
    h=8-abs(x)
    C(x,1,4,x,h,5,'coral' if x%2 else 'rose')
    C(x,h-1,1,x,h,4,'white' if x%2 else 'foam');P(x,h,0,'rose');P(x,h-1,0,'white')
   for x,z in [(-2,-2),(2,-2),(0,1)]:
    D(x,1,z,1,'tile',1);P(x,2,z,'pearl')
  if i==3:
   D(0,0,0,3,'deep',2);D(0,1,0,2,'tile',1)
   for q in [-1,1]:
    for s in [-1,1]:
     L(q,s,2,8,'white');L(2*q,s,2,4,'deep')
    self.fan(2*q,0,1,q,'violet')
   D(0,7,0,2,'tile',1);D(0,8,0,3,'white',2)
   D(0,9,0,2,'deep',1);C(-1,10,-1,1,12,1,'pearl')
   D(0,13,0,2,'tile',1);D(0,14,0,1,'white');L(0,0,15,16,'pearl')

 def forest(self,i):
  P,C,L,D=self.P,self.C,self.col,self.disc
  def roof(r,length,y,ox=0,oz=0):
   for d in range(-r,r+1):
    h=y+r-abs(d);x=ox+d
    C(x,h-1,oz-length,x,h,oz+length,'pine' if d%2 else 'teal')
    for q in [-1,1]:
     z=oz+length*q;L(x,z,h-1,h,'oak' if d else 'fruit')
     if abs(d)==r:L(x,z+q,h,h+1,'olive')
    if abs(d)==r:
     C(x,h-1,oz-length+1,x,h-1,oz+length-1,'leaf')
     for z in range(-length+1,length,3):L(x,z+oz,h-3,h-1,'flower')
   C(ox,y+r,oz-length-1,ox,y+r,oz+length+1,'lime')
   for q in [-1,1]:L(ox,oz+q*(length+1),y+r,y+r+1,'fruit')
  if i==0:
   self.tree(-6,2,12,4);self.tree(6,3,14,4)
   for q in [-1,1]:
    for z in [-4,4]:
     L(q*4,z,0,10,'log');L(q*5,z,0,2,'log');L(q*3,z,3,4,'log')
   C(-5,4,-5,5,4,5,'wood');C(-4,4,-4,4,4,4,'deck')
   C(-4,5,4,4,10,4,'wood');C(-2,6,4,2,9,4,'lime')
   for q in [-1,1]:
    C(4*q,5,-3,4*q,6,3,'wood');C(4*q,9,-3,4*q,10,3,'wood')
    L(4*q,0,5,10,'log')
    C(q*2,5,-3,q*4,10,-3,'oak')
    C(q*2,5,-4,q*2,9,-4,'log')
    P(q*3,7,-4,'lamp');P(q*3,8,-4,'leaf')
    C(q*3,5,-5,q*5,5,-5,'olive');P(q*4,5,-5,'flower')
    C(q*3,5,-1,q*3,5,2,'dark')
    for j in range(4):L(q*2,-9+j,0,j+1,'log');P(q*2,j+1,-9+j,'olive')
   for j in range(4):C(-1,0,-9+j,1,j,-9+j,'wood')
   C(-2,9,-4,2,10,-4,'dark');C(-3,10,5,3,10,5,'log');C(-3,5,5,3,5,5,'olive');L(0,5,7,9,'lamp')
   for j in range(4):C(j-3,11+j,-3,3-j,11+j,-3,'wood')
   L(0,-4,10,13,'lime');P(0,11,-5,'lamp')
   for q in [-1,1]:L(q,-4,11,12,'olive')
   roof(6,5,10)
   C(-1,5,2,1,5,3,'dark');P(0,6,3,'lamp')
  if i==1:
   for z in range(-9,10):
    h=2+(abs(z)+1)//4
    C(-1,h,z,1,h,z,'deck')
    for q in [-1,1]:
     L(q*2,z,h-1,h,'log')
     if z%3==0:L(2*q,z,h,h+2,'oak')
     L(2*q,z,h+1,h+2,'leaf' if z%4 else 'flower')
     if abs(z)==9:
      L(2*q,z,0,h+4,'log');P(2*q,h+5,z,'lamp');P(2*q,h+6,z,'olive')
     elif abs(z)%3==1:L(2*q,z,h-2,h-1,'leaf')
    if abs(z) in (3,7): C(-1,h-1,z,1,h-1,z,'wood')
  if i==2:
   C(-5,0,-4,5,0,4,'log');C(-4,0,-3,4,0,3,'green')
   for q in [-1,1]:
    for z in [0,4]:L(4*q,z,1,6,'log')
    C(2*q,1,-3,4*q,1,0,'soil')
    for z in [-3,-1]:
     P(q*3,2,z,'pot');L(q*3,z,3,3+(z==-1),'flower' if z==-1 else 'olive')
    C(q*2,1,2,q*4,2,4,'wood');P(q*3,3,2,'fruit');P(q*2,3,2,'pot')
   C(-4,5,0,4,5,0,'log');C(-4,5,4,4,5,4,'log')
   for x in [-2,0,2]:P(x,4,0,'lamp')
   for x in range(-5,6):
    C(x,6,-1,x,6,5,'leaf' if x%2 else 'flower')
    if abs(x)<5:C(x,7,0,x,7,4,'olive')
    if abs(x)<3:C(x,8,1,x,8,3,'leaf')
   self.tree(-5,3,6,2)
  if i==3:
   self.tree(0,1,13,3)
   for q in [-1,1]:
    for z in [-2,2]:
     L(q*2,z,0,11,'log');L(3*q,z,0,2,'olive')
    C(q*3,8,-2,q*3,8,2,'flower')
    C(q*2,8,-3,q*3,8,-3,'leaf')
    P(2*q,10,-3,'lamp')
   C(-3,7,-3,3,7,3,'wood');C(-3,11,-3,3,11,3,'wood')
   for j in range(7):
    C(-1,0,-10+j,0,j,-10+j,'oak');L(1,-10+j,0,j+1,'log')
   roof(4,3,12)
 def build(self,i):
  (self.wind,self.sea,self.forest)[self.model.t](i)
  furnish(self,self.model.t,i)
  return self

def furnish(s,t,i):
 P,C,L=s.P,s.C,s.col
 def drop(x,y,z):s.v.pop((x,y,z),None)
 def pendant(x,y,z,length=1,sea=False):
  L(x,z,y-length,y-1,'wet_chain' if sea else 'chain')
  P(x,y-length-1,z,'wet_lamp' if sea else 'pendant')
 if t==0:
  if i==0:
   # Lower the runner flush to the deck and dress the inner wall bays.
   for z in range(-9,5):
    for x in [-1,0,1]:
     P(x,0,z,'wine' if x==0 else 'wood')
     P(x,1,z,'rug_gold' if x and z%4==0 else 'rug_wine')
   for q in [-1,1]:
    for z in range(-2,5):
     P(q*4,1,z,'chair_e' if q<0 else 'chair_w')
     P(q*5,1,z,'wood')
     if z%2==0:P(q*5,2,z,'rug_blue')
    for z in [-3,0,3]:
     L(q*6,z,1,4,'bark')
     P(q*6,3,z,'ochre')
     P(q*6,4,z,'lamp')
     P(q*6,5,z,'eave')
    for z in [-5,0,5]:L(q*3,z,6,10-abs(z)//2,'chain');pendant(q*3,6,z,2)
    for z in [-3,1,5]:
     P(q*2,1,z,'low_table');P(q*2,2,z,'pot_small' if z!=1 else 'lantern')
    L(2*q,6,2,4,'bark');P(q*2,5,6,'lantern')
    for z in [-5,-4]:P(q*5,1,z,'barrel')
    P(q*5,2,-4,'pot_fern')
    for j in range(3):
     P(q*(2+j),5,-8,'eave');P(q,5+j,6,'gold' if j==2 else 'wine')
    P(q*2,2,5,'chair_n');P(q*2,4,7,'blue')
   for x in range(-1,2):P(x,2,5,'rug_wine')
   for x,z in [(1,1),(-1,1),(-1,-1),(1,-1)]:
    L(x,z,7,11,'chain');P(x,6,z,'pendant')
   for x in [-1,1]:
    for z in [-1,0,1]:P(x,7,z,'eave')
    P(0,7,x,'eave')
  if i==1:
   for q in [-1,1]:
    for z in [-2,2]:
     L(q*5,z,1,3,'bark');P(q*5,4,z,'lantern')
     P(q*4,4,z,'wine');P(q*4,5,z,'eave')
    P(q*2,6,0,'chain');P(q*2,5,0,'pendant')
    for z in [-2,-1,0,1,2]:P(2*q,0,z,'ochre' if z%2 else 'wine')
  if i==2:
   for x in range(-4,5):
    drop(x,2,0);drop(x,3,0)
    P(x,1,0,'low_table')
    P(x,2,0,['cake','pot_small','candles','rug_wine','lantern','rug_wine','candles','pot_small','cake'][x+4])
    for q in [-1,1]:
     P(x,1,2*q,'chair_n' if q>0 else 'chair_s')
     if x%2==0 and (x,q)!=(-2,-1):P(x,1,q,'rug_blue')
   for q in [-1,1]:
    for z in [-3,3]:
     P(q*5,5,z,'bark');P(q*4,5,z,'eave')
     pendant(q*3,6,z,1)
    for x in range(-3,4):P(x,4,q*4,'pendant' if x%2 else 'eave')
    for z in [-1,0,1]:
     P(q*5,1,z,'barrel' if z else 'smoker')
     if z:P(q*5,2,z,'pot_fern' if z<0 else 'lantern')
  if i==3:
   for j in range(-2,3):
    x=6*j
    P(x,4,1,'target')
    P(x,1,1,'log')
    for q in [-1,1]:
     L(x+q*2,2,1,2,'bark')
     P(x+q*2,6,2,'eave');P(x+q*2,5,2,'eave')
     P(x+q*2,1,1,'hay')
    for dx in range(-2,3):P(x+dx,7,2,'eave')
    P(x,7,2,'lantern')
    for z in [-4,-3,-2,-1]:P(x,0,z,'cloth' if z==-3 else 'wine')
   for q in [-1,1]:
    for z in [-2,0,2]:P(q*15,1,z,'barrel' if z==-2 else 'hay')
    P(q*15,2,-2,'lantern')
 if t==1:
  if i==0:
   for z in range(-7,5):
    P(0,1,z,'aqua' if z%4 else 'pearl')
    for q in [-1,1]:
     P(2*q,1,z,'white' if z%4 else 'pearl')
     if abs(z)<=4:P(q,1,z,'tile' if z%2 else 'deep')
   for q in [-1,1]:
    for z in range(-3,5):
     P(3*q,2,z,'reef_w' if q>0 else 'reef_e')
     if z%2==0:P(4*q,2,z,'shell_slab')
    for z in [-5,-2,2,5]:
     L(5*q,z,2,3,'tile');P(q*5,4,z,'pearl');P(5*q,5,z,'shell_slab')
     L(4*q,z,8,10,'wet_chain');pendant(4*q,8,z,2,True)
    for z in range(-4,5):
     P(7*q,7,z,'deep' if z%2 else 'white')
     if z%2:P(7*q,6,z,'shell_slab')
    for j in range(4):
     P(q*(1+j),7-j,6,'white')
     P(q*(1+j),6-j,6,'rose' if j%2 else 'pearl')
   for dx,dz in [(2,0),(-2,0),(0,2),(0,-2)]:
    L(dx,dz,10,14,'wet_chain');P(dx,9,dz,'pearl');P(dx,8,dz,'shell_slab')
   L(0,0,11,14,'wet_chain');P(0,10,0,'pearl')
  if i==1:
   for q in [-1,1]:
    for z in [-2,2]:
     P(q*4,3,z,'white');P(q*4,4,z,'pearl');P(q*4,5,z,'shell_slab')
     for k in range(3):P(q*(3-k),6+k,z,'shell_slab')
    for z in [-1,0,1]:P(q*6,0,z,'tile')
    P(q,0,0,'pearl')
  if i==2:
   for q in [-1,1]:
    for x,z in [(q*2,-2),(q*3,2)]:
     for i1,k in [(1,0),(-1,0),(0,1),(0,-1)]:
      P(x+i1,1,z+k,'shell_slab')
     P(x,1,z,'pearl')
    for z in [0,2]:
     P(q*5,3,z,'shell_slab');P(q*4,1,z,'deep')
    for k in range(3):P(q*(4-k),4+k,4,'pearl' if k==1 else 'aqua')
    pendant(q*2,5,2,1,True)
   for z in [-5,-3,-1]:P(0,0,z,'pearl')
  if i==3:
   for q in [-1,1]:
    for j in [-1,1]:
     P(q*2,5,j,'pearl');P(q*2,6,j,'shell_slab')
     P(q*2,9,j,'shell_slab');L(q*2,j,10,12,'white')
     P(q*2,12,j,'pearl')
    for z in [-3,3]:P(q,8,z,'pearl')
 if t==2:
  if i==0:
   for q in [-1,1]:
    for z in range(-2,4):
     P(4*q,7,z,'pane' if z!=0 else 'log');P(4*q,8,z,'pane' if z!=0 else 'log')
     if z in [-1,1,2]:P(3*q,5,z,'seat_w' if q>0 else 'seat_e')
    for z in [-2,2]:L(2*q,z,11,12,'chain');pendant(2*q,11,z,2)
    for x in [2,3]:
     L(q*x,3,5,7,'books');P(q*x,8,3,'eave')
    P(q*2,5,-1,'low_table');P(q*2,6,-1,'pot_fern')
    P(q*3,6,0,'lantern')
    L(q*3,3,1,3,'barrel');P(q*3,1,2,'cartography')
    P(q*3,2,2,'lantern');P(q*4,5,-2,'pot')
    for z in range(-4,5,2):P(5*q,5,z,'olive' if z%4 else 'flower')
    for z in [-2,2]:P(q*3,1,z-1,'books')
    P(q*2,5,1,'lectern')
    for z in range(-3,2):P(q,5,z,'rug_green')
   for z in [-4,-3,-2,-1,1]:P(0,5,z,'rug_gold' if z%3==0 else 'rug_green')
   for x in [-1,1]:P(x,6,2,'seat_n')
   for x in range(-2,3):P(x,10,3,'eave')
   P(0,9,3,'pendant');P(0,10,3,'bark')
  if i==1:
   for z in range(-9,10):
    h=2+(abs(z)+1)//4
    P(0,h,z,'bark' if z%3 else 'wood')
    for q in [-1,1]:
     if z%3==0:
      L(q*2,z,h+1,h+2,'bark');P(q*2,h+3,z,'lantern')
     elif abs(z)%3==1:P(q*2,h+2,z,'flower')
     if abs(z) in [3,7]:P(q,h,z,'lamp')
  if i==2:
   for q in [-1,1]:
    for z in [-2,0]:
     P(3*q,2,z,'composter');P(4*q,2,z,'pot_fern')
    P(q*2,3,2,'pot_fern');P(q*3,3,2,'lantern')
    P(q*3,2,3,'barrel');P(q*4,3,3,'pot_azalea')
    for z in [1,3]:pendant(q,6,z,1)
    for z in range(-3,2):P(q,0,z,'bark' if z%2 else 'deck')
   P(0,1,4,'craft');P(0,2,4,'pot_azalea')
  if i==3:
   for q in [-1,1]:
    L(q*2,0,8,9,'books')
    P(q*2,10,0,'eave');P(q*2,8,-1,'barrel')
    P(q*2,9,-1,'lantern')
    P(q*2,1,-1,'barrel');P(q*2,2,-1,'pot_fern')
    for z in range(-2,3):P(q*3,8,z,'flower' if z%2 else 'olive')
   P(1,8,-2,'cartography');P(1,9,-2,'pot_small')
   P(-1,8,-2,'lectern');P(1,1,-1,'craft')
   for j in range(0,7,2):P(1,j+2,-10+j,'lantern')

def streets(s,t):
 P,C,L=s.P,s.C,s.col
 if t==0:
  for z in range(-4,5):
   P(3,0,z,'cloth' if z%2 else 'wine');P(2,0,z,'deck')
  for z in [-9,9]:
   L(3,z,1,2,'log');P(3,3,z,'lantern')
  for z in [-12,12]:
   C(10,0,z,15,0,z,'deck')
  # A working bow bench and a saddle canopy west of the white gate.
  for x in [-21,-16]:
   for z in [-17,-13]:
    L(x,z,0,4,'bark');P(x,5,z,'lamp')
  for x in range(-21,-15):
   for z in range(-17,-12):P(x,5+(z in (-15,-16)),z,'red' if x%2 else 'cloth')
   P(x,0,-14,'wood')
   if -21<x<-16:P(x,1,-16,'fletcher' if x%2 else 'barrel')
  for x in [-19,-17]:P(x,2,-16,'lantern')
  for z in [-16,-14]:P(-20,1,z,'hay')
  # Keep the archer and judge visible, clear the east line of fire.
  for z in range(-12,13,6):P(14,0,z,'ochre')
 elif t==1:
  for x in [-12,-6,6,12]:
   for z in [-7,-3]:
    if (x,1,z) not in s.v:
     P(x,0,z,'deep');P(x,1,z,'pearl');P(x,2,z,'shell_slab')
  for x in range(-10,11):
   if abs(x)>2:P(x,0,-5,'pearl' if x%3==0 else 'tile')
 else:
  for q in [-1,1]:
   for x in [4,10]:
    z=-11;L(q*x,z,1,2,'bark');P(q*x,3,z,'lantern')
   for i in range(4):P(q*7,0,-8+i,'deck')
   for z in [0,4,8]:
    L(q*4,z,1,2,'bark');P(q*4,3,z,'lantern')
sites=[
 [('great_yurt','赤旌王帐'),('oath_gate','白羽弓约门'),('feast','长席宴棚'),('archery','五靶驰射场')],
 [('hall','贝灯大厅'),('arch','深海迎潮拱'),('nursery','育幼湾'),('beacon','贝灯引航塔')],
 [('lodge','鹿角树屋'),('bridge','树冠藤桥'),('garden','林下育苗圃'),('watch','巡林望楼')]]
def build(t,i):return Site(t,*sites[t][i]).build(i)

def districts(s,t):
 P,C,L,D=s.P,s.C,s.col,s.disc
 if t==0:
  # Saddle yard with an open front, water troughs and stalls facing the camp.
  C(-35,0,-12,-23,0,2,'wood')
  for z in [-12,-7,-2,2]:
   for x in [-34,-24]:
    L(x,z,1,6,'bark');P(x,5,z,'ochre')
   C(-34,1,z,-28,2,z,'dark')
   P(-24,4,z+1,'lantern') if z<2 else None
   if z<2:C(-25,3,z+1,-24,3,z+1,'wood')
  C(-34,1,-12,-34,3,2,'log')
  for x in range(-35,-22):
   y=6+(6-abs(x+29))//2
   C(x,y,-13,x,y,3,'red' if x%4==0 else 'wine')
   for z in [-13,3]:P(x,y-1,z,'ochre')
  for z in [-10,-5,0]:
   C(-33,1,z,-32,1,z+1,'hay');P(-32,2,z,'hay')
   P(-28,1,z,'cauldron');P(-33,4,z,'lamp')
  # Round felt sleeping tent. A smoke crown, blue lining, bunks and a central brazier.
  D(-27,0,12,6,'deck',3)
  for y in range(1,5):
   D(-27,y,12,5,['pine','cloth','cloth','blue'][y-1],3,True)
   if y<4:
    for x in range(-28,-25):s.v.pop((x,y,7),None)
  for j in range(5):
   D(-27,5+j,12,6-j,['blue','cloth','cloth','ochre','dark'][j],max(1,3-j//2),True)
   D(-27,5+j,12,5-j,'wood',1,True)
  P(-27,1,12,'brazier')
  for a in [-1,1]:
   for z in [10,13]:
    C(-27+3*a,1,z,-27+3*a,1,z+1,'low_table')
    P(-27+3*a,2,z,'rug_blue');P(-27+3*a,2,z+1,'rug_gold')
   L(-27+2*a,8,1,5,'log');P(-27+2*a,4,7,'lamp')
   P(-27+a,1,16,'barrel')
  # Northern fur market with two unequal awnings.
  for i,(x,z,w) in enumerate([(-17,-25,5),(-4,-26,4)]):
   C(x-w,0,z-3,x+w,0,z+4,'deck')
   for q in [-1,1]:
    for k in [-3,3]:L(x+q*(w-1),z+k,1,5,'log')
    P(x+q*(w-1),4,z+4,'lamp')
   for j in range(-w,w+1):
    for k in range(-4,5):
     P(x+j,6-abs(k)//2+i,z+k,'cloth' if (j+w)%4<2 else ['red','blue'][i])
   C(x-w+1,1,z+1,x+w-1,1,z+1,'low_table')
   for j in range(-w+2,w-1,2):
    P(x+j,2,z+1,'pot_small' if i else 'cake')
    C(x+j,1,z-2,x+j,2,z-2,'barrel' if i else 'hay')
  # Southern smithy. A slate flue rises out of a pitched timber roof.
  C(-1,0,18,13,0,30,'stone')
  C(0,1,29,12,4,29,'wood')
  for x in [0,6,12]:
   for z in [19,29]:L(x,z,1,6,'log')
   P(x,4,18,'lamp')
  for z in range(18,31):
   h=9-abs(z-24)//2;C(-1,h,z,13,h,z,'slate' if z%3 else 'dark')
   for x in [-1,13]:P(x,h-1,z,'log')
  C(8,1,26,10,10,28,'slate');C(8,1,25,10,2,25,'smoker')
  P(9,3,25,'brazier');P(7,1,23,'anvil');P(4,1,23,'smith')
  for x in [1,2,3]:P(x,1,27,'barrel');P(x,2,27,'lantern' if x==2 else 'pot_small')
  C(-25,0,3,-19,0,5,'wood');C(-28,0,3,-26,0,6,'wood')
  C(-10,0,-25,-8,0,-20,'wine');C(4,0,11,6,0,20,'wood')
  for z in [20,25]:s.flag(-6,z,0,7,'red',1)
  return
 if t==1:
  # Stepped nacre terraces, different coral forms, inhabited shell and pearl workshops.
  for x,z,h,radius in [(-22,12,3,7),(21,14,6,8),(-15,-19,4,6),(13,-19,2,6)]:
   for j in range(h+1):D(x,j,z,radius-j//3,'sand' if j==h else 'reef' if j%2 else 'deep',3)
   for a,b in [(-1,-1),(1,-1),(-1,1),(1,1)]:
    s.fan(x+a*(radius-2),z+b*(radius-2),h,a,'coral' if a==b else 'violet')
   P(x,h,z,'pearl')
  # Nautilus home, layered bands and a curved open lip to the north.
  for j,w in enumerate([5,6,6,6,5,4,3,2,1]):
   D(-22,4+j,12,w,'white' if j%3==0 else 'rose' if j%2 else 'foam',w//2,True)
   if j<5:
    for x in range(-23,-20):
     for z in range(6,10):s.v.pop((x,4+j,z),None)
   for q in [-1,1]:P(-22+q*w,4+j,12,'pearl' if j in (2,5) else 'tile')
  D(-22,4,15,2,'shell_slab',1);P(-22,5,15,'pearl')
  for q in [-1,1]:C(-22+3*q,4,11,-22+3*q,4,14,'reef_e' if q<0 else 'reef_w')
  # Raised vault with a luminous ribbed ceiling.
  for x in range(16,27):
   h=15-abs(x-21)
   C(x,h,9,x,h,19,'white' if x%2 else 'tile')
   for z in [9,14,19]:
    L(x,z,h-1,h,'foam' if x%3 else 'pearl')
    if abs(x-21)==5:L(x,z,7,h,'white')
  for z in [11,16]:
   C(18,7,z,24,7,z,'deep')
   for x in [18,21,24]:P(x,8,z,'pearl' if x==21 else 'shell_slab')
  L(21,14,11,14,'wet_chain');P(21,10,14,'pearl')
  # Two small northern workshops with open entries, a spiralling tower and a scallop awning.
  for j in range(11):
   D(-15,5+j,-19,4-j//4,'tile' if j%4 else 'white',1,True)
   for k in [-1,0,1]:
    if j<4:s.v.pop((-15+k,5+j,-15),None)
   P(-15+round(4*cos(j*.9)),5+j,-19+round(4*sin(j*.9)),'pearl')
  D(-15,16,-19,3,'deep',2);P(-15,17,-19,'pearl')
  for q in [-1,1]:
   L(13+4*q,-21,3,8,'white');L(13+4*q,-16,3,6,'deep')
   C(13+2*q,3,-22,13+2*q,3,-17,'shell_slab')
  for x in range(8,19):
   for z in range(-23,-14):
    h=11-abs(x-13)//2-(z+23)//3
    P(x,h,z,'aqua' if x%2 else 'white')
  C(10,3,-22,16,4,-22,'tile')
  for x in [10,13,16]:P(x,5,-22,'pearl')
  for q in [-1,1]:
   for j in range(7):
    x=q*(9+j);z=6+j
    L(x,z,0,1+j//2,'tile');P(x,2+j//2,z,'pearl')
  return
 # A raised canopy with three distinct rooms and a clear three-wide rope walk.
 for x,z,h in [(-23,16,22),(23,16,25),(-25,-14,21),(25,-13,23)]:
  s.tree(x,z,h,5)
  C(x-1,0,z-1,x+1,h,z+1,'log')
  for q in [-1,1]:
   L(x+q*2,z,0,5,'bark');L(x,z+q*2,0,3,'bark')
   C(x,15,z,x+q*4,15,z,'log');L(x+q*4,z,16,h-2,'log')
 for j in range(13):
  z=-24+j
  C(-1,0,z,1,j,z,'wood')
  for q in [-1,1]:
   L(q*2,z,0,j+1,'bark');P(q*2,j+2,z,'lantern' if j%3==0 else 'flower')
 for q in [-1,1]:
  # Canopy walks reach a scriptorium, a herb pavilion and a hanging bunkhouse.
  C(0,12,5,24*q,12,7,'deck')
  C(23*q,12,-14,25*q,12,11,'deck')
  for x in range(3,25):
   for z in [4,8]:
    if z==8 and x>=23:continue  # three clear blocks into each pavilion
    P(x*q,13,z,'rail')
    if x%5==0:L(q*x,z,12,14,'log');P(q*x,15,z,'lantern')
  for z in range(-9,5):
   for x in [22,26]:
    P(q*x,13,z,'rail')
    if z%4==0:L(q*x,z,12,14,'log');P(q*x,15,z,'lantern')
  D(21*q,12,13,6,'wood',3)
  for x in [17,25]:
   for z in [10,17]:
    L(q*x,z,0,17,'bark');P(q*x,16,z,'lamp')
  for z in [11,15]:
   C(17*q,13,z,17*q,15,z,'books' if q<0 else 'barrel')
   P(18*q,13,z,'lectern' if q<0 else 'composter')
  if q<0:
   for x in range(-27,-15):
    h=22-abs(x+21)
    C(x,h,8,x,h,18,'teal' if x%2 else 'pine')
    P(x,h-1,8,'oak')
   C(-25,13,18,-17,16,18,'books')
   for x in [-20,-22]:P(x,13,11,'low_table');P(x,14,11,'pot_fern')
  else:
   for j in range(5):D(21,17+j,13,7-j,'flower' if j%2 else 'olive',3)
   for x in [19,21]:
    C(x,13,12,x,13,16,'soil')
    for z in [12,14,16]:P(x,14,z,'pot_azalea' if z!=14 else 'pot_fern')
  for z in range(-10,5):C(23*q,13,z,25*q,15,z,None)
  D(23*q,12,-14,6,'deck',3)
  for x in [19,27]:
   for z in [-17,-11]:L(q*x,z,0,17,'bark');P(q*x,16,z,'lamp')
  if q<0:
   for z in range(-19,-8):
    h=21-abs(z+14)//2
    C(-28,h,z,-18,h,z,'dark' if z%3 else 'olive')
   for x in [-22,-20]:
    C(x,13,-17,x,13,-15,'low_table');P(x,14,-17,'rug_green');P(x,14,-16,'rug_gold')
  else:
   for q1 in [-1,1]:
    L(23+q1*3,-14,13,20,'bark')
    C(23+q1*3,19,-17,23+q1*3,19,-11,'flower')
   D(23,20,-14,5,'pine',3);D(23,21,-14,3,'leaf',2);L(23,-14,22,24,'lamp')
   P(20,13,-15,'cartography');P(20,14,-15,'lantern');P(22,13,-16,'lectern')
 # Remove hanging leaves on the two main paths. The bridge must remain traversable end to end.
 C(-24,13,5,24,15,7,None)
 C(-1,13,5,1,15,10,None)
 for k in [k for k,v in s.v.items() if v is None]:del s.v[k]

def finish_canopy(s):
 # The elder hall has a working lower floor. The south-facing ladder
 # on the entrance trunk meets the gap in the north balustrade.
 for x in range(-4,5):
  for z in range(9,18):
   edge=abs(x)==4 or z in (9,17)
   s.v.setdefault((x,8,z),'bark' if edge else 'wood')
   if edge:
    s.v.setdefault((x,7,z),'log')
    if (x,z)!=(0,9):s.v.setdefault((x,9,z),'rail')
 s.col(0,8,1,8,'ladder')
 for q in (-1,1):
  for z in (10,16):
   s.P(q*3,7,z,'bark')
  # Bolster each corner and keep the outer entrance clear.
  s.C(q*23,12,8,q*25,12,8,'deck')
 for (x,y,z),c in list(s.v.items()):
  if c=='rail':s.v.setdefault((x,y-1,z),'wood')

def compound(t):
 s=Site(t,'village',TITLES[t]+'聚落')
 # Leave terrain around the footings intact, place the paths first.
 P,C=s.P,s.C
 def lane(x,z,X,Z):
  c=['deck','reef','wood'][t]
  C(x,0,z,X,0,Z,c)
  if t==1:
   for k in range(min(x,X),max(x,X)+1,7):
    for j in range(min(z,Z),max(z,Z)+1,7):P(k,0,j,'pearl')
 loc=[[(0,10),(0,-15),(-15,-4),(0,-21)],[(0,9),(0,-12),(-16,-4),(15,-5)],[(0,11),(0,-6),(-15,-3),(15,0)]][t]
 if t==0:
  # The five aim points look out over the long edge of the plaza.
  loc=[(-9,12),(-9,-17),(-16,-3),(19,0)]
  lane(-10,-18,-8,4);lane(-13,-6,16,-3);lane(13,-15,16,15)
  for k in [-13,9]:lane(7,k,13,k);s.flag(7,k,0,7)
 elif t==1:
  lane(-1,-14,1,1);lane(-14,-6,15,-4)
  for k in [-9,8]:
   for j in [-3,3]:s.fan(k,j,0,1,'coral')
 else:
  loc=[(0,13),(0,-3),(-15,-4),(15,2)]
  lane(-2,-17,2,9);lane(-14,-10,15,-8)
  # Bridge entrance descends at the outer end and lands directly on the raised porch.
  for j in range(5):C(-1,0,-16+j,1,j,-16+j,'wood')
  for q in [-1,1]:
   s.tree(q*6,-12,8,3)
   lane(q*7,-8,q*7,-4);s.tree(q*7,-4,10,3)
 used=set()
 for j,(X,Z) in enumerate(loc):
  a=build(t,j)
  for (x,y,z),c in a.v.items():
   if t==2 and j==0 and z<=-6:continue
   if j==3 and t==0:x,z=z,-x
   if t==2 and j in (0,1):
    if j==0 and y==0 and c=='log':s.col(x+X,z+Z,0,7,'log')
    if j==1 and y==0 and c=='log':s.col(x+X,z+Z,0,7,'log')
    y+=8
   key=(x+X,y,z+Z)
   assert key not in used,(t,j,key)
   used.add(key);s.v[key]=c
 if t==2:
  C(-1,12,6,1,12,8,'deck')
  C(-1,0,7,1,11,7,'log')
  for q in (-1,1):s.col(q*2,7,0,11,'log')
 streets(s,t)
 districts(s,t)
 if t==2:finish_canopy(s)
 return s

# Java Edition 1.20.1 structure template (unnamed root compound, big endian).
def to_nbt(s):
 I=lambda n:struct.pack('>i',n)
 U=lambda key:struct.pack('>H',len(key.encode()))+key.encode()
 T=lambda k,n,b:bytes([k])+U(n)+b
 def L(n,ty,b):
  b=list(b);return T(9,n,bytes([ty])+I(len(b))+b''.join(b))
 def state(c):
  body=T(8,'Name',U('minecraft:'+palette[c]))
  if palette[c].endswith('_leaves'):body+=T(10,'Properties',T(8,'persistent',U('true'))+b'\0')
  if c in props:body+=T(10,'Properties',b''.join(T(8,k,U(v)) for k,v in props[c].items())+bytes(1))
  return body+b'\0'
 lo=list(map(min,zip(*s.v)));dims=[max(axis)-v+1 for axis,v in zip(zip(*s.v),lo)]
 assert max(dims)<=(72 if s.model.id.endswith("_village") else 48)
 variants={p:block_variant(s.v,p) for p in s.v}
 keys=sorted(set(variants.values()))
 def block(p,c):
  return L('pos',3,map(I,[a-b for a,b in zip(p,lo)]))+T(3,'state',I(keys.index(c)))+b'\0'
 buf=T(10,'',T(3,'DataVersion',I(3465))+L('size',3,map(I,dims))+L('palette',10,map(state,keys))+L('blocks',10,(block(p,variants[p])for p in sorted(s.v,key=lambda p:(p[1],p[2],p[0]))))+L('entities',10,[])+b'\0')
 f=NBT/(s.model.id+'.nbt');f.write_bytes(gzip.compress(buf,mtime=0))
 return dict(id=s.model.id,size=dims,blocks=len(s.v),palette=len(keys),file=f.relative_to(OUT).as_posix())


if __name__=='__main__':
 for t in range(3):
  for i in range(4):print(to_nbt(build(t,i)))
  print(to_nbt(compound(t)))
