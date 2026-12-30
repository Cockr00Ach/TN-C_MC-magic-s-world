from pathlib import Path
import json,base64,uuid
from PIL import Image
A=Path('src/main/resources/assets/tnc/models/block')
O=Path('art/dawn-machines')
# Native pixel atlas, all opaque
palette='221828 493133 8c4930 394654 162430 98502a e59c42 ffd880 14545b 63ffdb 356437 80af42 6d193b d44542 ff9361 fff2c3'.split()
img=Image.new('RGB',(64,64))
for i,h in enumerate(palette):
 for x in range(16):
  for y in range(16):
   v=(12 if x==0 or y==0 else -16 if x==15 or y==15 else ((x//5+y//2*3)%7-3)*3)
   if i in [10,11] and (x==8 or (y+abs(8-x))%7==0):v+=22
   if i in [12,13] and (x*3+y*5)%29==0:v+=36
   if i in [5,6,7]:v+=[-24,21,34,4,0,-5,-8,-12,-13,-17,-18,-20,-15,2,14,-28][y]
   if i in [8,9]:v+=18 if x in [2,3,8] or y==2 else -22 if x>11 or y>13 else -7
   if i in [10,11]:v+=17 if x<7 else -22
   if i in [12,13]:v+=21 if y<3 or (x//2+y//2*3)%13==0 else -23 if y>11 else -9
   if i==15:v-=int(34*y/16)
   img.putpixel((i%4*16+x,i//4*16+y),tuple(max(0,min(255,int(h[j:j+2],16)+v)) for j in (0,2,4)))
atlas=A.parents[1]/'textures/block/rootworks.png'
img.save(atlas)
png='data:image/png;base64,'+base64.b64encode(atlas.read_bytes()).decode()
E=[]
def b(i,x,y,z,w,h,d,g='frame',r=0):
 uv=[i%4*4,i//4*4,i%4*4+4,i//4*4+4]
 lo=[round(c-v/2,4) for c,v in zip([x,y,z],[w,h,d])]
 hi=[round(c+v/2,4) for c,v in zip([x,y,z],[w,h,d])]
 assert min(lo)>=0 and max(hi)<=16
 e={'name':g+'_'+str(len(E)),'from':lo,'to':hi,'faces':{f:dict(uv=uv,texture='#skin') for f in 'west east up down north south'.split()}}
 if r:e['rotation']=dict(axis='z',angle=r,origin=[x,y,z])
 E.append(e)
def save(n):
 assert len(E)<=90
 groups={};cubes=[]
 for e in E:
  g=e['name'].split('_')[0]
  def uid(s):return str(uuid.uuid5(uuid.NAMESPACE_URL,n+s))
  groups.setdefault(g,dict(name=g,uuid=uid(g),origin=[8,8,8],children=[]))['children'].append(uid(e['name']))
  faces={k:dict(texture=0,uv=[v*4 for v in f['uv']]) for k,f in e['faces'].items()}
  rot=e.get('rotation',{})
  cubes.append(dict(e,type='cube',uuid=uid(e['name']),faces=faces,origin=rot.get('origin',[8,8,8]),rotation=[rot.get('angle',0) if rot.get('axis')==axis else 0 for axis in 'xyz']))
  if rot:continue
  for j,d in enumerate('west east down up north south'.split()):
   ax=j//2
   if any(f!=e and 'rotation' not in f and e[['from','to'][j%2]][ax]==f[['to','from'][j%2]][ax] and all(f['from'][k]<=e['from'][k] and f['to'][k]>=e['to'][k] for k in range(3) if k!=ax) for f in E):del e['faces'][d]
 print(n,len(E),sum(len(e['faces']) for e in E))
 (A/(n+'.json')).write_text(json.dumps(dict(parent='minecraft:block/block',textures=dict(skin='tnc:block/rootworks',particle='tnc:block/rootworks'),elements=E),indent=2)+'\n')
 (O/(n+'.bbmodel')).write_text(json.dumps(dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name=n,resolution=dict(width=64,height=64),elements=cubes,outliner=list(groups.values()),textures=[dict(name='rootworks.png',source=png,uuid=uid('atlas'),id='0',internal=True,width=64,height=64,uv_width=64,uv_height=64)])))
 E.clear()
def forge(n,part=None):
 save(n)
 state=A.parents[1]/'blockstates'/(n+'.json')
 state.write_text(json.dumps({'variants':{'':dict(model='tnc:block/'+n)}}))
 model=json.loads((A/(n+'.json')).read_text())
 if part:
  model['elements']+=json.loads((A/(n+'_'+part+'.json')).read_text())['elements']
 else:model=dict(parent='tnc:block/'+n)
 (A.parent/'item'/(n+'.json')).write_text(json.dumps(model,indent=2))
def base():
 b(4,8,.6,8,13,1.2,12)
 b(5,8,1.52,8,12,.64,11)
 b(6,8,2,8,12.4,.32,11.4)
 for x in [2.5,13.5]:
  for z in [3,13]:b(7,x,1.22,z,.5,.35,.5)
def leaf(x,y,z,r=0):
 b(10,x,y,z,2.8,1.15,2.6,'leaf',r)
 b(11,x,y+.64,z,2.5,.3,1.55,'leaf',r)
exec(Path('tools/root_pair.py').read_text(encoding='utf8'))
for x in [3,13]:
 for z in [4,12]:
  b(4,x,.75,z,2.8,1.5,2.8)
  b(5,x,2.1,z,1.6,1.2,1.6)
  b(7,x,2.76,z,2,.32,2)
b(3,8,3.24,8,11.7,.8,10.6)
b(5,8,4.24,8,8.65,1.2,7.5)
b(8,8,7,8,11,4,10)
for y in [5.35,8.42]:b(6,8,y,8,11.5,.55,10.5)
b(9,8,9.12,8,10,.26,9,'liquid')
for x in [2,14]:
 b(5,x,8,8,1.14,11.68,1.3)
 b(7,x,12.4,8,1.6,1.1,1.7)
b(4,8,13.6,8,13,.86,1)
b(6,8,12,8,.7,5.8,.72,'agitator')
b(5,8,14.55,8,3,1,3)
b(9,8,15.18,8,1.6,.26,1.6)
for i in [0,1,2,3]:
 x=4.4+i*2.4
 b(5,x,6.86,13.23,.44,3.27,.5,'stave')
 pin(x,7.6,13.56,.45,.45,.2)
for x in [2,14]:
 b(4,x,10.5,8,1.75,2,2)
 b(6,x,3.1,8,1.88,1,2.2)
 b(7,x,11,9.19,.89,.89,.38,'drive',45)
b(4,8,7,13.65,1.75,1.75,.42,'dial',45)
b(9,8,7,13.94,1.1,1.1,.21,'dial',45)
for x in [5.4,10.6]:
 b(5,x,9.74,8,1.45,.89,.76,'paddle')
b(6,8,10.23,8,6.16,.4,.47,'paddle')
for x,y in [(4,9.32),(6,9.33),(11,9.35)]:
 b(11,x,y,10,1.18,.17,.85,'bud')
b(6,10,14.81,8,4,.44,.54,'crank')
b(1,12,15.12,8,.75,1.5,.8,'crank')
forge('root_vat')
for x in [5,11]:
 b(4,x,.75,8,5.87,1.5,8)
 b(6,x,1.62,8,5.45,.32,7.4)
 b(3,x,2,8,5.23,.44,6.6)
b(1,8,1,8,2,.76,6.3)
for x,y in [(5,9),(11,6)]:
 b(5,x,3,8,5,1.7,6)
 b(8,x,(y+4)/2,8,4.4,y-3.6,5)
 b(9,x,(y+4)/2,10.6,2,y-4,.25)
 b(6,x,y+.4,8,4.8,.8,5.35)
 b(5,x,y+1.4,8,3.3,1.2,3.6)
 b(7,x,y+2.25,8,2,.5,2)
 b(5,x,(y+16)/2,8,1,12-y,1)
b(6,8,14.4,8,7,.8,1)
for y in [9.5,11,12.5]:b(6,11,y,8,2.2,.68,2.2)
for x,y in [(5,9),(11,6)]:
 for sign in [-1,1]:
  b(6,x+sign*1.71,(y+4)/2,10.59,.29,y-3.7,.26,'rim')
 b(5,x,14.36,8,1.5,1.46,1.42,'joint')
for j in range(5):pin(4.5,4.56+.85*j,10.81,.7 if j%2==0 else .4,.14,.17)
b(4,11,6.49,11.1,1.36,1.36,1,'tap')
b(6,11,6.49,12.36,.65,.65,1.63,'tap')
b(6,11,6.1,13.27,.78,1.13,.7,'tap')
b(9,11,4.88,13.27,.46,.46,.44,'drop',45)
b(5,11,2.52,12.56,3.66,.44,3.9,'tray')
b(2,11,3.39,13.27,1.84,1.3,1.8,'vial')
b(7,11,4.18,13.27,1.36,.28,1.34,'vial')
forge('sap_still')
for n in ['digest_pool','mana_spring']:
 base()
 for x in [2,14]:b(3,x,3.7,8,2,3.1,12)
 for z in [2.75,13.25]:b(3,8,3.7,z,10,3.1,1.5)
 b(8 if n=='digest_pool' else 9,8,3.3,8,10,2.2,9,'fluid')
 if n=='digest_pool':
  for x in [3,13]:
   for z in [5,8,11]:leaf(x,5.5,z)
  for x in [5,7,9,11]:
   b(15,x,5.62,13,.75,1.3,.65,'teeth')
   b(15,x,6.51,13,.34,.51,.3,'teeth')
  for x in [2,14]:
   petal(x,7,6,1.4,4.2,2.4,22.5 if x<8 else -22.5)
   petal(x,7,10,1.4,4.2,2.4,-22.5 if x<8 else 22.5,11)
  for z in [4,11]:b(12,8,4.67,z,7,.66,1.49,'throat')
  b(0,8,4.53,7.6,6.74,.34,5.78,'throat')
  for x in [6,8,10]:b(9,x,4.87,5.8,.5,.48,.45,'enzyme')
  b(6,8,3.79,14.11,9,.76,.32)
  b(5,8,3.83,14.42,2.1,2.1,.38,'gate',45)
  b(9,8,3.83,14.69,1.12,1.12,.24,'gate',45)
 else:
  b(4,8,7.25,3,7,4,2.5)
  b(6,8,9.65,3,6,.8,2.6)
  b(8,8,8,5,3,1,2)
  b(9,8,6.45,6,2,4.1,.34,'fluid')
  for x in [3,13]:
   leaf(x,5.54,4)
   b(1,x,6.4,3,1.4,6.5,1.5,'shrine')
   b(6,x,8.76,3,1.8,.46,2,'shrine')
   b(4,x,10.67,3,2.1,1.18,3,'shrine')
   b(7,x,8.64,4.22,.68,1.5,.85,'lantern')
  b(2,8,10.44,3,13,.76,2.3,'shrine')
  for sign in [-1,1]:
   petal(8+sign*3.16,12.08,3,7.13,.82,4.2,-sign*22.5,4)
   petal(8+sign*3.16,11.58,3,7.13,.36,4.3,-sign*22.5,6)
  b(6,8,13.69,3,1.2,.7,4.6,'ridge')
  b(9,8,11.44,4.34,1.12,1.12,.5,'shrine',45)
  for x in [4,12]:
   b(10,x,4.55,10,2.8,.3,2.4,'lotus')
   for sign in [-1,1]:petal(x+sign*.46,5.13,10,.63,1.5,.88,-sign*45,14)
   b(15,x,5.28,10,.58,1.36,.64,'lotus')
 forge(n)
# A bonsai around the heart crystal, with an exposed root system.
b(4,8,.55,8,12,1.1,10)
b(5,8,1.46,8,10,.72,9)
b(6,8,2.02,8,11,.4,10)
b(10,8,2.44,8,10,.44,9)
b(1,7.7,6,8,3.72,7,3.6,'heart',-22.5)
for s in [-1,1]:
 for z in [5.4,9.8]:
  b(2,8+s*2.64,3.39,z,4.76,1.26,1.69,'roots',s*-22.5)
 b(1,8+s*2.64,8.7,8,1.4,6,1.5,'branches',-s*45)
 b(6,8+s*2.8,8.84,8,1.7,.52,1.74,'branches',-s*45)
b(5,8,6.36,10.03,3.29,3.29,.74,'heart',45)
b(8,8,6.36,10.5,2.73,2.73,.45,'heart',45)
b(9,8,6.36,10.87,1.68,1.68,.34,'heart',45)
b(7,8,6.36,11.12,.62,.62,.22,'heart',45)
for x,y,z,w,d in [(4,10.85,8,6.5,6),(11.8,11.8,7,6,6.4),(7,12.76,5.8,6,5),(8.23,13.6,9.4,6.35,5.5)]:
 b(10,x,y,z,w,2,d,'crown')
 b(11,x,y+1.38,z,w*.8,.86,d*.8,'crown')
 b(10,x,y-.5,z+d*.46,w*.7,1.73,1.45,'crown')
 b(7,x,y-1.52,z+d*.46,.43,1.26,.43,'fruit')
 b(9,x,y-2.3,z+d*.46,.79,.79,.79,'fruit',45)
forge('life_tree')
