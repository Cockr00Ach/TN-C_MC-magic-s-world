from pathlib import Path
import json,uuid,base64,math
from PIL import Image
O=Path('art/dawn-machines');O.mkdir(exist_ok=True,parents=True)
colors=['30222a','743b28','b76a37','394150','202933','a45128','e49541','ffcd73','166663','58ffdf','737c88','c4d3d6','493330','8c5330','c79152','eee3aa']
atlas=Image.new('RGB',(64,64))
for i,c in enumerate(colors):
 for x in range(16):
  for y in range(16):
   n=([0,5,-7,3,2,-10,6,-3][(y+(x//6 if i in [1,2,13,14] else 0))%8]+(11 if y==0 or x==0 else -12 if y==15 or x==15 else 0))
   atlas.putpixel((16*(i%4)+x,16*(i//4)+y),tuple(max(0,min(255,int(c[j:j+2],16)+n)) for j in [0,2,4]))
atlas.save(O/'foundry.png')
src='data:image/png;base64,'+base64.b64encode((O/'foundry.png').read_bytes()).decode()
def uid():return str(uuid.uuid4())
def group(n,p=(0,0,0)):
 global g
 g=dict(name=n,origin=p,uuid=uid(),children=[],isOpen=False);groups.append(g)
def box(i,x,y,z,w,h,d,a=0,axis=2):
 r=[0]*3;r[axis]=a
 u,v=i%4*16,i//4*16
 p=[x,y,z];s=[w/2,h/2,d/2]
 b={'name':g['name']+'_'+str(len(E)),'type':'cube','uuid':uid(),'origin':p,'rotation':r,'from':[a-b for a,b in zip(p,s)],'to':[a+b for a,b in zip(p,s)],'faces':{f:dict(uv=[u,v,u+16,v+16],texture=0) for f in 'north south east west up down'.split()}}
 E.append(b);g['children'].append(b['uuid'])
def disk(i,y,r,h):
 box(i,0,y,0,r*2,h,r*.83)
 for k in [-1,1]:
  box(i,0,y,k*r*.7,r*.83,h*.98,r*.6)
  for j in [-1,1]:box(i,j*.5*r,y,k*.5*r,r*.70,h*.96,r*.69,45,1)
def save(name):
 assert len(E)<110
 print(name,len(E))
 data=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name=name,resolution=dict(width=64,height=64),elements=E,outliner=groups,textures=[dict(name='foundry.png',source=src,uuid=uid(),id='0',internal=True,width=64,height=64,uv_width=64,uv_height=64)])
 (O/(name+'.bbmodel')).write_text(json.dumps(data),encoding='utf8')
 models.append(data)
models=[];groups=[];E=[]
group('cast_iron')
for x in [-5.7,5.7]:
 for z in [-4.4,4.4]:
  box(4,x,.6,z,3.3,1.2,3.2);box(1,x,4.4,z,2.35,6.4,2.35)
  for y in [1.5,7]:box(6,x,y,z,2.6,.65,2.6)
  box(7,x,6,z+(.0 if z<0 else 1.2),.6,.6,.35,45)
 box(5,x,3.3,0,1.8,1.15,8)
box(12,0,3,0,11,1,8)
box(3,0,5.45,0,9,3.9,7.8)
for x in [-3,3]:
 box(5,x,5.55,0,.85,4,8.3)
for z in [-4,4]:
 box(6,0,5.25,z,3,3,.45,45);box(8,0,5.25,z*1.08,2.35,2.35,.35,45);box(9,0,5.25,z*1.14,1.35,1.35,.25,45)
for z in [-3.57,3.57]:
 box(4,0,7.85,z,16,.95,6.54)
 box(2,0,8.75,z,16,.85,6.54)
 box(6,0,8.45,z*1.92,16,.45,.25)
 for x in [-6,6]:box(5,x,8.48,z,1.05,1.49,6.65)
for z in [-5,5]:
 box(3,0,9.57,z,15,.78,.85);box(6,0,10,z,15,.16,.68)
for x in [-6,6]:
 for z in [-5,5]:box(7,x,10.18,z,.6,.2,.6)
group('blade',(0,8.25,0))
for a in range(0,180,30):box(10 if a%60 else 11,0,8.25,0,9.4,2.52,.34+a*.00065,a)
for a in range(0,360,20):
 t=math.radians(a);box(11,4.86*math.cos(t),8.25+4.86*math.sin(t),0,1.14,.87,.29,a+38)
box(5,0,8.25,0,2.3,2.3,.52,45)
group('stock',(-5,10.3,0))
box(13,-5.2,10.48,0,5.3,2.54,3.4)
for x in [-7.88,-2.52]:box(14,x,10.48,0,.09,2.35,3.2)
for z in [-1.72,1.72]:box(9,-5.2,10.48,z,5.25,.15,.08)
save('sawmill')
groups=[];E=[];group('basalt')
for x in [-4.6,4.6]:
 for z in [-4.6,4.6]:
  box(4,x,.6,z,3,1.2,3);box(6,x,1.35,z,2.6,.44,2.6);box(1,x,2.65,z,2.45,2.2,2.45)
disk(1,3.88,7.3,1.1);disk(6,4.55,7.1,.3);disk(3,5.7,6.75,1.99);disk(8,6.78,6.48,.2)
box(5,0,4.6,7.13,3,2,1.4);box(9,0,4.38,7.86,1.95,.49,.15)
box(4,0,.5,6,5,1,3.9);box(8,0,1,6,4.4,.2,3.5)
for x in [-2.2,2.2]:box(6,x,1.45,6,.46,1,3.8)
for z in [4.28,7.72]:box(5,0,1.45,z,4.2,1,.42)
group('wheel',(0,8,0))
disk(10,8.14,6.35,2.45);disk(5,9.59,6.38,.42)
for a in range(0,360,45):
 t=math.radians(a);x,z=math.sin(t),math.cos(t)
 box(6,x*6.32,8.37,z*6.32,1.24,2.98,.49,a,1)
 box(9,x*6.62,8.27,z*6.62,.62,.62,.18,a,1)
box(4,0,10,0,3.3,.6,3.3,45)
box(6,0,10.75,0,2.2,.95,2.2)
box(2,2.65,11.57,0,7.52,.86,1.42)
box(9,0,12.24,0,1.1,.51,1.1,45)
box(4,5.7,13.8,0,1.2,3.8,1.2)
for y in [12.26,15.65]:box(7,5.7,y,0,1.55,.6,1.55)
box(13,5.7,14,0,1.43,2.7,1.43)
# recessed feed cup and brass lip, carried on the rotating disk
box(4,-3.9,9.98,0,2.5,.39,2.5)
for k in [-1,1]:
 box(6,-3.9+k*1.39,10.43,0,.36,1.32,3.15)
 box(5,-3.9,10.43,k*1.39,2.42,1.32,.36)
box(1,-3.9,10.34,0,1.6,.54,1.2,23,1)
save('gristmill')
groups=[];E=[];group('sanctuary')
box(4,0,.6,0,12,1.2,10)
box(6,0,1.36,0,11.4,.36,9.4)
box(10,0,1.96,0,10.6,.86,8.8)
box(3,0,2.6,0,9.6,.54,8.1)
box(8,0,2.92,0,8.6,.17,7.3)
for x in [-1,1]:
 box(11,x*4.57,3.15,0,.84,1.1,8.1)
 for z in [-3.55,3.55]:
  box(6,x*4.55,3.74,z,1.05,.35,1.1)
  box(9,x*4.55,4.14,z,.56,.52,.56,45)
for z in [-3.7,3.7]:box(11,0,3.15,z,8.35,1.1,.72)
box(6,0,2.43,4.51,1.94,1.94,.45,45)
box(8,0,2.43,4.79,1.4,1.4,.22,45)
box(9,0,2.43,4.96,.7,.7,.14,45)
group('oracle')
box(11,0,4.37,-1,4.25,2.77,3.1)
box(10,0,6.58,-1,3.5,1.65,2.7)
box(6,0,7.5,-1,3.5,.35,2.79)
box(11,0,8.67,-1,3.65,2,2.64)
box(8,0,8.14,.47,1.2,3.9,.31)
box(4,0,11.6,-.75,3.23,3.55,3.03)
box(11,0,13.5,-.93,3.78,.94,3.81)
box(11,0,14.12,-1.28,2.72,.45,3)
box(6,0,13.31,1.04,3.95,.35,.3)
box(6,0,13.32,1.25,1,1,.35,45)
box(9,0,13.32,1.46,.5,.5,.15,45)
for x in [-1,1]:
 box(11,x*1.74,11.59,-.74,.68,3.03,3.65)
 box(9,x*.6,11.85,.805,.45,.22,.15)
 box(6,x*1.25,9.78,.51,2.88,.42,.53,x*28)
 box(11,x*2.36,8.74,.46,1.5,1.67,3.57,17,0)
 box(6,x*2.36,8.23,2.22,1.67,1.77,.46)
 box(11,x*1.8,8.09,2.79,1.86,1.06,1.33,-x*15)
 box(10,x*2.05,6.05,-1.45,.98,5.94,2.4,x*11)
 for j in range(3):
  box(11,x*(3.2+j*1.1),9.97-j*.74,-2.42,.96,6.8-j*.68,1.3,-x*(16+j*10))
  box(6,x*(4.1+j*1.23),13.16-j*1.22,-2.42,1,.54,1.35,-x*(16+j*10))
for a in range(0,360,30):
 t=math.radians(a)
 box(6,4.52*math.cos(t),10.73+4.52*math.sin(t),-3.64,.4,2.46,.52,a)
box(7,0,15.22,-3.64,1.42,1.42,.64,45)
box(9,0,15.22,-3.23,.83,.83,.24,45)
group('spring',(0,9.64,2.95))
box(9,0,9.64,2.95,1.45,1.45,1.45,45)
box(7,0,8.45,2.95,1.36,.24,1.36)
save('spring')
if (O/'index.html').exists():
 old=(O/'index.html').read_text(encoding='utf8')
 license,lib=old.split('<script>/*',1)[1].split(chr(10)+'const models=',1)[0].split('*/'+chr(10),1)
else:
 license=Path('build/three-license.txt').read_text()
 lib=Path('build/workshopThree.js').read_text()
(O/'index.html').write_text('<!doctype html><meta charset=utf-8><script>/*'+license+'*/\n'+lib+'\nconst models='+json.dumps(models)+'</script>'+Path('tools/dawn-show.html').read_text(encoding='utf8'),encoding='utf8')
