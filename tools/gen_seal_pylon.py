"""Faceted conductor shared by the spell and Yan's existing pylon renderer."""
from pathlib import Path
from math import sin,cos,pi
import json
from PIL import Image

root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/tnc'
mesh=[]
# Sized to the existing render origin (4,0,4), with the terminal at 73% of 30.4.
colors=['161829','303146','494d68','926139','dc9e49','ffdc8b','62cbfa','e0fcff']
atlas=Image.new('RGB',(128,16))
for i,color in enumerate(colors):
    base=bytes.fromhex(color)
    for x in range(16):
        for y in range(16):
            v=1-.016*abs(x-6)+.12*(x in (2,12))+.035*sin(y*7+x*2)
            atlas.putpixel((i*16+x,y),tuple(min(255,round(c*v)) for c in base))
atlas.save(root/'textures/block/thunder_seal/conductor.png')

def face(pts,k):
    u=k*2
    mesh.append(dict(vertices=[[round(v,4) for v in p] for p in pts],
                     uv=[[u+.1,15.8],[u+.1,.2],[u+1.9,.2],[u+1.9,15.8]],glow=k>=6))

def lathe(rows,n=8,phase=pi/8):
    prev=None
    for y,r,k in rows:
        ring=[(4+r*cos(phase+2*pi*i/n),y,4+r*sin(phase+2*pi*i/n)) for i in range(n)]
        if prev:
            for i in range(n):
                face([prev[i-1],ring[i-1],ring[i],prev[i]],k[i%len(k)] if isinstance(k,list) else k)
        prev=ring

lathe([(0,.04,0),(.6,2.6,1),(1.1,3.1,4),(1.6,3,1),(1.9,3,5),(2.6,2.35,3),
       (3,2.25,0),(3.25,2.28,6),(4,1.86,2),(5,1.2,4),(13.4,.87,[0,1,2,1]),
       (14,1.42,4),(14.45,1.54,5),(15,1.34,1),(15.2,1.4,6),(16.3,1.8,3),
       (16.7,2.35,4),(17.2,2.35,0),(17.45,2.42,5),(18.1,1.2,2),(19,.01,4)])
lathe([(19.35,.01,6),(21.9,1.46,[6,1,6,2]),(22.25,1.59,7),(22.58,1.43,6),
       (25.25,.01,[6,7,6,5])],6,0)

def fin(a,rows):
    prev=None
    for y,d,w,h,k in rows:
        ring=[(4+(d+l)*cos(a)-b*sin(a),y,4+(d+l)*sin(a)+b*cos(a)) for l,b in [(h,0),(0,w),(-h,0),(0,-w)]]
        if prev:
            for i in range(4):
                face([prev[i-1],ring[i-1],ring[i],prev[i]],k[i] if isinstance(k,list) else k)
        prev=ring

for i in range(4):
    a=i*pi/2+pi/4
    fin(a,[(.1,3.9,.01,.01,0),(1.35,3.12,.75,.68,[3,4,1,0]),(2.8,2.9,.62,.6,2),
           (3,2.88,.62,.6,5),(6.8,1.45,.24,.29,[4,2,1,0]),(8.4,1.12,.01,.01,5)])
    fin(a,[(12.8,1,.01,.01,0),(16.6,2.3,.54,.6,3),(18.4,3.4,.91,.69,[5,4,1,2]),
           (18.9,3.44,.93,.68,6),(19.4,3.42,.94,.67,0),(22.8,3.1,.74,.53,[4,2,0,3]),
           (24,3,.7,.51,5),(24.22,2.96,.68,.5,6),(26,2.58,.51,.42,[5,1,0,4]),
           (30.4 if i%2==0 else 28,1.19,.01,.01,[5,4,2,3])])
    fin(a,[(19.6,4.02,.01,.01,0),(21,3.88,.15,.12,7),(23.85,3.53,.01,.01,6)])
    fin(a+pi/4,[(4,1.88,.01,.01,0),(5.4,1.22,.22,.13,5),(11.6,.98,.12,.1,6),(13.35,.89,.01,.01,7)])
    fin(a+pi/4,[(17.7,2.12,.01,.01,0),(19.6,2.82,.48,.37,[5,4,2,1]),(21,2.57,.01,.01,5)])
tex='tnc:block/thunder_seal/conductor'
model={'loader':'tnc:botanical_mesh','textures':{'plant':tex,'particle':tex},'surfaces':mesh}
for folder in ['item','spell']:
    path=root/f'models/{folder}/thunder_seal_pylon.json'
    model['display']=json.loads(path.read_bytes())['display']
    path.write_text(json.dumps(model,separators=(',',':'))+'\n',encoding='utf8')
print(len(mesh),'facets')
