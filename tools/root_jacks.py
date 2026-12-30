from pathlib import Path
import json,math
P=Path('src/main/resources/assets/tnc/models/block')
names='jaw_crusher thermal_pitcher root_vat sap_still mana_spring digest_pool life_tree mana_pulp_press meal_dryer mist_loom mana_extractor'.split()
def bounds(e):
 lo=e['from'][:];hi=e['to'][:];r=e.get('rotation')
 if r:
  i='xyz'.index(r['axis']);a=(i+1)%3;b=(i+2)%3
  theta=math.radians(r['angle']);c=abs(math.cos(theta));s=abs(math.sin(theta))
  w=(hi[a]-lo[a])*.5;h=(hi[b]-lo[b])*.5
  for j,radius in [(a,w*c+h*s),(b,h*c+w*s)]:
   lo[j]=r['origin'][j]-radius;hi[j]=r['origin'][j]+radius
 return lo,hi
def gap(parts,a,s,center,rad):
 hits=[(lo[a] if not s else 16-hi[a]) for lo,hi in map(bounds,parts) if all(j==a or lo[j]<center[j]+rad-1e-6 and hi[j]>center[j]-rad+1e-6 for j in range(3))]
 return min(hits,default=16)
D='west east down up north south'.split()
for n in names:
 f=P/(n+'.json');m=json.loads(f.read_text())
 parts=m['elements']=[e for e in m['elements'] if not e['name'].startswith('jack_')]
 m['textures']['joint']='tnc:block/rootworks'
 def add(lo,hi,mat,tag):
  assert all(-.001<=x<y<=16.001 for x,y in zip(lo,hi)),(lo,hi)
  u,v=mat%4*4,mat//4*4
  parts.append(dict(name='jack_'+tag,**{'from':[round(q,5) for q in lo],'to':[round(q,5) for q in hi]},faces={d:dict(texture='#joint',uv=[u,v,u+4,v+4]) for d in D}))
 for k,d in enumerate(D):
  a,s=divmod(k,2)
  if d=='up' and n in ['jaw_crusher','thermal_pitcher','mana_spring','digest_pool','mist_loom']:continue
  def seg(l,h,r,mat):
   lo=[8-r]*3;hi=[8+r]*3
   lo[a],hi[a]=(16-h,16-l) if s else (l,h)
   add(lo,hi,mat,d)
  depth=gap(parts,a,s,[8]*3,1.03)
  if depth<.002:continue
  end=min(depth,.34)
  seg(0,end,1.03,8)
  if depth<=.34:continue
  stop=min(.76,depth)
  seg(.34,stop,1.03,6)
  if stop==depth:continue
  reach=gap(parts[:-2],a,s,[8]*3,.65)
  if reach<=5 and not (n=='jaw_crusher' and a==0):
   seg(stop,reach,.65,4)
   continue
  if n=='sap_still' and a==2:
   seg(stop,3,.45,4)
   z=12.55 if s else 3.45
   add([4.55,7.55,z-.45],[8.45,8.45,z+.45],5,d)
   add([4.55,7.55,10.73 if s else 3.9],[5.45,8.45,12.1 if s else 5],4,d)
   continue
  if a==1:
   seg(stop,reach,.65,4);continue
  # Standoff to the first solid surface underneath the outer connector.
  mid=1.28
  if n=='sap_still':mid=2.6
  if n=='jaw_crusher' and a==0:mid=1.48
  if n=='mana_extractor':mid=3.93
  if n=='life_tree':mid=4
  if n=='mist_loom' and a==2:mid=3.57
  if n=='mana_spring':mid=2.25
  if n=='digest_pool':mid=2.75
  at=16-mid if s else mid
  lo=[7.55,0,7.55];hi=[8.45,8.45,8.45]
  lo[a]=at-.45;hi[a]=at+.45
  top=max([v[1] for u,v in map(bounds,parts[:-2]) if v[1]<=7.55 and all(u[j]<hi[j] and v[j]>lo[j] for j in (0,2))],default=0)
  assert top>0,(n,d)
  lo[1]=top
  add(lo,hi,5,d)
  if mid-.45>stop:seg(stop,mid-.45,.45,4)
 f.write_text(json.dumps(m,indent=2)+'\n')
 if n in ['jaw_crusher','thermal_pitcher']:
  item=P.parent/'item'/f.name
  m['elements']+=json.loads((P/(n+('_head' if n=='jaw_crusher' else '_lid')+'.json')).read_text())['elements']
  item.write_text(json.dumps(m,indent=2)+'\n')

