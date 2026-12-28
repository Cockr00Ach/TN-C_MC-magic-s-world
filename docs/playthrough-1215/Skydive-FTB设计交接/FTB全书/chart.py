import math
art={k:(m,g) for k,m,g in [l.split('|') for l in (D/'章法.txt').read_text('utf8').splitlines()]}
def ring(c,r,n):
 return [(c+r*math.sin(i*math.tau/n),-r*math.cos(i*math.tau/n)) for i in range(n)]
table=['页码\t位置\t名称\tx\ty\t指向（视觉）\t判定\t来源']
for p in rows:
 k=p['id'];p['motif'],p['gate']=art[k];ns=p['nodes'];a=sum(n[0][0]=='主' for n in ns);b=len(ns)-a
 edges=[]; pos={}
 def place(keys,xy):
  assert len(keys)==len(xy)
  for key,(x,y) in zip(keys,xy):pos[key]=[round(x,2),round(y,2)]
 def link(src,end):
  for t in src:edges.append([t,end])
 def add(name,kind,code,tip):
  token='材'+str(len(ns)-a-b+1);ns.append([token,name,kind,code,tip]);return token
 u=[n[0] for n in ns[:a]];v=[n[0] for n in ns[a:]]
 if k in ['M1','M2','M4','M6','M7']:
  tier=['M1','M2','M4','M6','M7'].index(k)+1
  center=u[-3];feed=u[:-3];new=[]
  if tier>1:
   new=[add('木棍 ×4','持有检查','minecraft:stick','木板制棍。每次制杖重新备料。'),add('铜锭 ×2','持有检查','minecraft:copper_ingot','从矿脉采粗铜后熔炼，留两枚。')]
   idx={2:1,3:1,4:2,5:4}[tier];amount=tier*2
   ns[idx][1:]=['同系 ×'+str(amount),'单系任选','七选一 ×'+str(amount),'水·海晶碎片，海底神殿守卫者。火·烈焰粉，下界要塞烈焰棒研磨。雷·紫水晶碎片，晶洞成熟簇。风·羽毛，养鸡。土·下界石英，开采石英矿。光·荧石粉，下界荧石。暗·末影珍珠，末影人或交易。任选一项足量，不混算。']
   if tier>=4:new.append(add('冒险 Lv.'+str([50,85][tier-4]),'事件设计','本人等级','同系材料与等级分别判断。'))
  feed=feed+new
  place(feed,ring(-4,3.5,len(feed)));place([center]+u[-2:],[(-4,0),(-4,5.6),(0,5.6)])
  link(feed,center);link([u[-2]],u[-1]);p['reel']=True
  if k=='M1':
   place(v,[(4,-4),(4,-2.4),(6.4,0),(4,2.4),(1.6,0),(4,0)]);link(v[1:5],v[-1])
  else:place(v,ring(4,3,6))
 elif k=='T3':
  place(u,[(-3,-4),(3,-4),(0,-2),(0,1),(0,3),(0,5)])
  place(v,[(-7,-2),(-7,2),(-4,0),(7,-3),(7,0),(7,3),(4,0)])
  link([u[2]]+v[:2],v[2]);link([u[2]]+v[3:6],v[6]);link([v[2],v[6]],u[3])
 elif k=='T2':
  extras=[add(name,'持有检查',code,'用于星池。可在准备星髓期间提前储备。') for name,code in [('循环砂粒','tnc:cycle_sandgrain'),('石砖','minecraft:stone_bricks')]]
  ns[5][1]+=' ×3'
  ns[5][4]+='。每炉一枚，共需三颗钻石、1800 魔力。左右两个虚影只是同一任务的配方投影。'
  place(u,[(-7,0),(-5,0),(-5,-3),(-2,-3),(-5,3),(2,-1),(7,1)])
  place(extras,[(2,1),(2,3)]);place(v,[(-7,-5),(-4,-5),(-1,-5),(2,-5),(5,-5),(7,-2)])
  link(u[1:3],u[3]);link([u[1],u[4]],u[5]);link([u[5]]+extras,u[6])
 elif k[0] in 'FP' or k in ['A','H2','X3','M5']:
  place(u,ring(0,2.65,a));place(v,ring(0,5.4,b))
 elif k[0] in 'WD':
  for side,keys in [(-1,u),(1,v)]:
   place(keys,[(side*(2+4*math.sin(i*math.pi/(len(keys)-1))),-5+10*i/(len(keys)-1)) for i in range(len(keys))])
 else:
  for sign,keys in [(-1,u),(1,v)]:
   place(keys,[(-7+14*i/(len(keys)-1),sign*(2.8+1.3*math.cos(i*1.45))) for i in range(len(keys))])
 if not edges and k not in ['A','X3','F2','P1','P2','D4','H4']:
  for x,y in zip(u,u[1:]):link([x],y)
 assert len(pos)==len(ns)
 assert min(math.dist(x,y) for i,x in enumerate(pos.values()) for y in list(pos.values())[i+1:])>1.35,k
 p.update(pos=pos,edges=edges)
 for t,name,kind,code,tip in ns:table.append('\t'.join([k,t,name,*map(str,pos[t]),','.join(y for x,y in edges if x==t),kind,code]))
(D/'排版坐标与依赖.tsv').write_text('\n'.join(table),'utf-8-sig')
print(len(table)-1,collections.Counter(n[2] for p in rows for n in p['nodes']))
