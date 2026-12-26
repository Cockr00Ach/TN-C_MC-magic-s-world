"""Bake the fire-hand titan from the installed nightmare sculpt family. Run from repository root."""
import numpy as np, struct
from pathlib import Path
from math import pi,cos,sin
root=Path('src/main/resources/assets/tnc/models')
def read(i):
 with (root/f'nightmare{i}.bin').open('rb') as b:
  for j in range(struct.unpack('>i',b.read(4))[0]):
   *meta,n=struct.unpack('>7fi',b.read(32))
   d=np.frombuffer(b.read(52*n),dtype=[('color','>i'),('v','>f4',(4,3))])
   yield meta,d['v'].astype(float),d['color']
bones=[[] for _ in range(14)]
def push(i,p,c):
 bones[i].append((c,np.asarray(p)))
def palette(c):
 r,g,b=c>>16,(c>>8)&255,c&255
 return (0xffc555 if r>125 else 0xff5509) if r>g*2 else min(255,int(r*1.46))<<16|int(g*.77)<<8|int(b*.66)
for j,(m,v,c) in enumerate(read(4)):
 for q,l in zip(v,c):
  x,y,z=q.mean(0)
  if j==5:
   if y>23:push(1,(q-[0,23,0])*[.30,.24,.3]+[0,-.35,-.74],palette(l))
  elif j in (0,2,4) and y>9 and abs(x)<11.2:
   push(0,(q-[0,10,0])*[.475,.45,.44]+[0,-.2,-.28],palette(l))
  elif j==3 and 11<y<21:
   push(11,(q-[6,17,3])*[.28,-.046,.29]+[0,.68,.15],palette(l))
for j,(m,v,c) in enumerate(read(5)):
 if 13<=j<=19:
  for q,l in zip(v,c):
   p=(q-[2.3,42,6])*[.116,.116,.056]+[0,4.55,2.16]
   push(j-10,p,0xffed94 if l>>16>110 else palette(l))
red=0xb21f10;iron=0x35151a;black=0x160d19;gold=0xed802e;light=0xffed82;fire=0xff5205
rng=np.random.default_rng(833)
def sweep(i,pts,color,n=9,steps=2):
 # Cardinal spline with parallel-transport frames. The last two columns control the cross section.
 pts=np.array([list(p)+([p[3]] if len(p)==4 else []) for p in pts])
 q=np.vstack((pts[0],pts,pts[-1]))
 rows=[]
 for a,b,c,d in zip(q,q[1:],q[2:],q[3:]):
  for f in np.arange(steps)/steps:
   rows.append(b+.5*f*(c-a+f*(2*a-5*b+4*c-d+f*(3*(b-c)+d-a))))
 rows=np.array(rows+[pts[-1]])
 def unit(v):return v/max(1e-9,np.linalg.norm(v))
 u=np.array([1.,0.,0.]) if abs(unit(rows[1,:3]-rows[0,:3])[0])<.93 else np.array([0.,1.,0.])
 for k,(row,delta) in enumerate(zip(rows,np.gradient(rows[:,:3],axis=0))):
  t=unit(delta);v=unit(np.cross(t,u));u=np.cross(v,t)
  ring=[row[:3]+u*max(.002,row[3])*cos(a)+v*max(.002,row[4])*sin(a) for a in np.arange(n)*2*pi/n]
  if k:
   for h in range(n):
    val=.69+.28*cos(h*2*pi/n-1.1)+rng.uniform(-.065,.065)
    col=color if color in (light,fire) else sum(int(min(255,((color>>b)&255)*val))<<b for b in [16,8,0])
    push(i,[prev[h-1],prev[h],ring[h],ring[h-1]],col)
  prev=ring
def pair(i,pts,c,n=9,steps=2):
 for s in (-1,1):sweep(i,[(x*s,*p) for x,*p in pts],c,n,steps)
sweep(0,[(0,-2,0,1.8,1.3),(0,2,0,2.25,1.5),(0,5.7,0,3.88,1.97),(0,6.7,0,3.6,1.65),(0,7.8,0,1.2),(0,8,0,0)],red,18)
pair(0,[(.04,5.7,1.17,.2),(.69,5.8,1.36,1.06,.8),(2,5.89,1.07,1.16,1.14),(3.42,6.45,.23,.52),(3.9,6.5,.1,.01)],red,14)
pair(0,[(1.85,6.54,0,.3),(3.22,6.22,0,1.6,1.72),(4.2,6.07,.1,1.36),(4.96,5.79,.14,.04)],iron,12)
for j in range(4):
 x=2.65+.47*j
 pair(0,[(x-.4,5.63,.84,.12),(x,6.54,.56,.72,.88),(x+.49,7.37-.21*j,.22,.51),(x+.86+.2*j,8.63-.42*j,-.4,.02)],black,7)
 pair(0,[(x-.51,5.78,1.02,.04),(x,6.47,1.43,.085),(x+.48,7.29-.21*j,.75,.025)],fire,4)
 pair(0,[(.6,3.7-j*.75,1.68,.025),(1.64,4.05-j*.69,1.55,.24,.3),(2.61-j*.16,4.75-j*.55,.52,.12)],gold,6)
# Curved seams break up the pectorals, following their convex planes.
for j in range(3):
 y=5.43+.26*j
 pair(0,[(.42,y,2.01,.009),(.89,y+.08,2.22,.048),(1.52,y+.18,2.29,.054),(2.13,y+.2,2.19,.041),(2.85,y+.4,1.72,.016)],fire if j==0 else iron,4)
pair(0,[(.12,5.91,2.06,.03),(.72,6.48,2.09,.15),(1.97,6.93,1.84,.17),(3.14,7.34,1.23,.06)],gold,6)
pair(0,[(.19,5.96,2.08,.03),(.83,6.61,2.06,.09),(1.97,7.05,1.75,.12),(3.17,7.47,1.06,.02)],black,6)
# Crown, split basalt brow, lid, cheek and hinged tusks
sweep(1,[(0,-.75,.4,.46),(0,-.25,.19,1.11,1.03),(0,.64,0,1.24,1.06),(0,1.25,-.1,.85),(0,1.46,0,.02)],iron,14)
pair(1,[(.01,.06,1.24,.09),(.48,.44,1.12,.34,.27),(1.4,.96,.53,.405),(1.73,1.62,.22,.31),(1.57,2.73,.04,.125),(1.37,3.31,.15,0)],black,11,3)
pair(1,[(.11,.01,1.25,.02),(.45,.09,1.29,.134),(.92,.37,.95,.005)],light,6)
pair(1,[(.97,.43,.79,.08),(.89,-.16,.88,.32),(.67,-.62,1.12,.135),(.51,-.92,1.28,.002)],gold,8)
pair(1,[(.09,-.45,1.26,.07),(.47,-.37,1.27,.145),(.81,-.27,.93,.05)],red,7)
sweep(1,[(0,.36,1.04,.065),(0,-.29,1.27,.231),(0,-.435,1.27,.04)],black,6)
sweep(2,[(0,-.47,.88,.56,.34),(0,-.75,.87,.85,.59),(0,-1.14,.74,.48,.36),(0,-1.68,.87,.01)],iron,10)
for j in range(4):
 x=.105+j*.158
 pair(1,[(x,-.42,1.31,.094),(x,-.63-.28*(j==3),1.38,.002)],light,5,1)
 pair(2,[(x,-.66,1.31,.09),(x,-.51,1.37,.005)],gold,5,1)
for j in range(6):
 pair(1,[(.81,.35,.3,.17),(1.06+j*.119,.14-j*.103,.65,.24),(1.15+j*.217,-.79,.65,.16),(1.02+j*.31,-2.51+.26*j,.74,.005)],fire if j%3==1 else iron,6)
# Upper arm and vambrace use normalized axial coordinates.
sweep(10,[(0,-.21,0,.01),(0,0,0,1.13),(.1,.41,.13,1.32),(0,.83,0,1.04),(0,1.16,0,.04)],red,13,3)
sweep(11,[(0,-.15,0,.03),(0,.02,0,1.07),(.09,.31,0,1.28),(0,.76,0,.94),(0,1,0,.64),(0,1.08,0,.01)],iron,13,3)
for j in range(3):
 y=.51+.104*j
 sweep(11,[(0,y-.038,0,1.14-.09*j),(0,y,0,1.25-.09*j),(0,y+.03,0,1.16-.09*j)],gold if j!=1 else fire,18,1)
for j in range(9):
 a=j*2*pi/9
 def line(i,coords,col,n):sweep(i,[(r*cos(a),y,r*sin(a),w) for y,r,w in coords],col,n)
 line(11,[(.02,.96,.01),(.26,1.22,.26),(.58,1.11,.19),(.91,.82,.01)],black,6)
 line(11,[(.12,1.24,.01),(.31,1.46,.045),(.62,1.28,.008)],fire,4)
 line(10,[(.09,1.08,.01),(.37,1.31,.085),(.77,1.11,.01)],red,5)
sweep(12,[(0,0,-.85,.03),(0,0,-.43,.77,.47),(0,0,.31,1.07,.57),(0,0,.79,.8,.34),(0,0,.91,.01)],red,11)
sweep(12,[(-.48,0,0,.27),(-1.06,.14,.51,.295),(-1.25,.12,1.09,.19),(-1.05,-.19,1.55,.004)],iron,8)
for j in range(4):
 x=(j-1.5)*.49
 sweep(13,[(x,0,-.24,.18),(x,.13,.35,.26),(1.15*x,.08,1,.217),(1.24*x,-.25,1.46-abs(x)*.3,.14),(x*1.21,-.64,1.6-abs(x)*.31,.002)],iron,8)
 sweep(13,[(x,.21,.1,.01),(x,.381,.36,.063),(x*1.15,.28,.95,.015)],fire,4)
with (root/'cinder_regent.bin').open('wb') as out:
 for bone in bones:
  out.write(struct.pack('>i',len(bone)))
  for col,v in bone:out.write(struct.pack('>i12f',col,*v.flatten()))
print([len(b) for b in bones])
