"""Generate socket-independent fiber geometry and inventory spools."""
from pathlib import Path
from PIL import Image
import json
A=Path(__file__).resolve().parents[1]/'src/main/resources/assets/tnc'
dirs='west east down up north south'.split()
for tier,palette in dict(mana='0c343d 11646a 1fb9b3 77f6da dffff0',radiant='56202b ab402a f98c27 ffd765 fff4bf',star='291947 593aa6 ae62ec 71d9ff fcfaff').items():
 name=tier+'_thread'
 colors=palette.split()+'221c29 573427 aa6231 e5aa53 ffdf99'.split()
 im=Image.new('RGB',(64,16))
 for x in range(16):
  for y in range(16):
   d=max(abs(x-7.5),abs(y-7.5))
   gem=abs(x-7.5)+abs(y-7.5)
   core=5 if d>6 else (9 if x+y<15 else 7) if d>5 else 0 if gem>5 else 4 if gem<2 else 3 if x+y<15 else 2
   wire=[0,1,2,2,3,4,3,3,2,2,2,1,1,1,0,0][y]
   if (x+y//3)%16 in (0,1) and 2<y<14:wire=min(4,wire+1)
   for j,c in enumerate([core,wire,[6,8,9,8,7,8,7,7,7,7,7,6,6,7,8,5][y],5 if y>12 else 6 if y<4 else 0]):
    im.putpixel((x+16*j,y),tuple(bytes.fromhex(colors[c])))
 im.save(A/'textures/block'/('filigree_'+tier+'.png'))
 def write(key,es,display=None):
  m=dict(parent='minecraft:block/block',textures=dict(skin='tnc:block/filigree_'+tier,particle='tnc:block/filigree_'+tier),elements=es)
  if display:m['display']=display
  (A/'models'/(key+'.json')).write_text(json.dumps(m,indent=2)+'\n')
 def segment(k,a,b,width,tile,ends=True):
  i=k//2;lo=[8-width/2]*3;hi=[8+width/2]*3
  lo[i],hi[i]=(8+a,8+b) if k%2 else (8-b,8-a)
  faces={}
  for j,d in enumerate(dirs):
   if i==j//2 and not ends:continue
   t=0 if i==j//2 else tile
   f=dict(texture='#skin',uv=[t*4,0,t*4+4,16])
   if i==1 or i==2 and j//2==1:f['rotation']=90
   faces[d]=f
  return {'from':lo,'to':hi,'faces':faces}
 core=segment(1,-1.5,1.5,3,0)
 prefix='block/fiber_'+name+'_'
 write(prefix+'core',[core])
 for k,d in enumerate(dirs):
  es=[segment(k,1.5,2.1,2.45,2),segment(k,2.1,7.45,1.42,1,False),segment(k,7.45,8,2,2)]
  del es[0]['faces'][dirs[k^1]]
  write(prefix+d,es)
 # Spindle with two brass flanges and wound crystal thread.
 es=[segment(3,-4,4,7,1,False)]
 for k in (2,3):
  es.extend([segment(k,4,5,10,2),segment(k,5,6,5,3)])
 for y in [-3,-1,1,3]:es.append(segment(3,y-.3,y+.3,7.65,1))
 write('item/'+name,es,dict(gui=dict(rotation=[25,35,-26],translation=[0,0,0],scale=[1,1,1])))
