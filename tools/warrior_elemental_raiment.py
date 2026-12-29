"""Element-specific silhouettes and insignia for the TN-C raiment atlas."""
import math

ELEMENTS={
    'fire':('烬羽焚天铠','踏焰战靴','焚天','c54324 3d1926 f69c34 a51620 ffe477',5),
    'water':('沧溟流华袍','分潮履','沧溟','237cb0 102c56 8fdfff 42d4ed affffa',5),
    'lightning':('紫霆破军甲','惊雷战靴','破军','7052c4 23214e d6b0ff 5933b2 ebf8ff',5),
    'wind':('青鸾乘风衣','凌空翎靴','乘风','37b894 123944 c8f8ce 1c7875 adffeb',5),
    'earth':('玄岳镇山铠','磐岩重靴','镇山','93663c 353032 f1b35d 7c301d ffd073',5),
    'light':('日轮天曜甲','逐日金靴','天曜','f1ead5 605037 f6ba40 d39929 fffcca',5),
    'dark':('夜魇残月袍','遁影靴','残月','482660 1a142f b775d9 952775 ff73da',5)
}
LABELS=['火','水','雷','风','土','光','暗']
HEARTS=['熔日','沉渊','晦雷','苍岚','镇岳','曙辉','蚀夜']
CAPE={'fire':11,'water':18,'lightning':13,'wind':10,'earth':12,'light':16,'dark':19}
HEM={'fire':5,'water':9,'lightning':6,'wind':4,'earth':7,'light':8,'dark':8}
LAYERS={'fire':2,'water':1,'lightning':2,'wind':1,'earth':3,'light':2,'dark':2}
# Curves on the back panel; both the woven texture and active luminous layer share the same UVs.
def insignia(k,u,v):
    x=abs(u)
    r=math.hypot(u,v)
    if k=='fire':return abs(x-3-math.sin(v*.52)*1.6)<1 and -6<v<5 or x+abs(v-4)<3.4
    if k=='water':return abs(r-5)<1 and v>0 or abs(x-5-v*.66)<1 and v<=0 or x+abs(v-1)<2
    if k=='lightning':return abs(u+v*.58+(-2 if v<0 else 2))<1.35 or abs(v)<1 and x<3
    if k=='wind':return abs(v-2.6*math.sin(u*.34))<.96 or abs(r-4)<.9 and u<3 and v<2
    if k=='earth':return 5<max(x,abs(v))<7 or abs(abs(v)+x-3)<1
    if k=='light':return abs(r-4)<1 or (x<1 or abs(v)<1 or abs(x-abs(v))<1) and 5<r<9
    if k=='dark':return r<7.1 and math.hypot(u-3,v+2)>6 or abs(u-3)+abs(v+2)<2
    return False

def mantle(k,bone,box):
    # Back-mounted geometry follows the torso, so the arm animation stays unobstructed.
    if k=='light':
        for i in range(16):
            a=math.tau*i/16
            spoke=bone('sun_arc_'+str(i),'body',(7*math.sin(a),1.2-7*math.cos(a),4.35),(0,0,a))
            box(spoke,(-1.5,-.5,-.5),(3,1,1),'gold',-.08)
            if i%2==0:
                box(spoke,(-.5,-2.1,-.48),(1,2,1),'light',-.08)
    if k=='earth':
        for i in range(3):
            box(bone('stone_seal_'+str(i),'cape',(0,3+3*i,1.15),(0,0,math.pi/4)),
                (-1,-1,-.5),(2,2,1),'jewel' if i==1 else 'plate',.05)
    for sign in [-1,1]:
        def detail(name,parent,pivot,rot):
            return bone(name+str(sign),parent,pivot,rot)
        if k in ('water','dark','wind'):
            angle={'water':.22,'wind':.52,'dark':.31}[k]
            length={'water':15,'wind':14,'dark':17}[k]
            strand=detail('train_','cape',(sign*3.3,1,1.1),(.11,0,-sign*angle))
            box(strand,(-1,0,-.5),(2,length,1),'sash',-.12)
            tip=detail('ribbon_tip_',strand,(0,length,0),(0,0,sign*.68))
            box(tip,(-1,-.8,-.5),(2,2,1),'jewel',-.12)
        if k=='fire':
            for n in range(3):
                plume=detail('blaze_'+str(n)+'_', 'cape',(sign*(1.1+1.4*n),6+1.7*n,.92),(.17,0,-sign*(.1+.14*n)))
                box(plume,(-1,0,-.45),(2,10-2*n,1),'sash',-.09)
                box(plume,(-.5,8-2*n,-.48),(1,3,1),'gold',-.05)
        if k=='lightning':
            shard=detail('thunder_pike_','body',(sign*3.2,4,4),(.18,0,sign*.51))
            box(shard,(-.5,-10,-.5),(1,13,1),'plate',.1)
            box(shard,(-.5,-12,-.5),(1,4,1),'light',-.13)
            box(shard,(-1.5,-7,-.5),(3,1,1),'gold')
        if k=='dark':
            for j in range(5):
                a=(j-2)*.53
                tip=detail('hook_'+str(j)+'_','body',(sign*(4.2+3.3*math.cos(a)),1+3.3*math.sin(a),4.25),(0,0,sign*a))
                box(tip,(-.5,-1,-.5),(1,2,1),'light' if j in (0,4) else 'gold',-.06)
        # Two-part gorget framing the inset on the breast.
        chain=detail('collar_','body',(sign*2.32,2,-2.94),(0,0,sign*.76))
        box(chain,(-.5,-2.4,-.46),(1,5,1),'gold',-.15)
        if k in ('water','wind','dark'):
            tassel=detail('silk_','body',(sign*3.35,9,-3.22),(-.11,0,-sign*.23))
            box(tassel,(-.5,0,-.5),(1,HEM[k]+2,1),'sash',-.09)

def shoulder(k,arm,side,sign,bone,box):
    def stud(name,x,y,z,angle):
        return bone(name+'_'+side,arm,(x*sign,y,z),(0,0,sign*angle))
    if k in ('fire','wind','light'):
        for i in range(3):
            height={'fire':(6,5,3),'wind':(7,6,4),'light':(4,3,2)}[k][i]
            angle={'fire':.37,'wind':1.03,'light':.8}[k]+i*.16
            plume=stud('plume'+str(i),2.65,-2+i*1.03,.8-i*.46,angle)
            box(plume,(-.5,-height,-.55),(1,height,1),'sash' if k=='fire' else 'gold',.15)
            box(plume,(-.5,-height-.6,-.5),(1,2,1),'light',-.07)
    if k=='water':
        fin=stud('wave',2.9,-1,.22,.94)
        box(fin,(-.5,-3,-1.5),(1,4,3),'mail',-.04)
        for j in range(3):
            box(fin,(-.5,-4+j*.54,j-1.5),(1,2,1),'light',-.12)
        for i in range(2):
            bead=stud('pearl'+str(i),3.27,1+1.5*i,-1.12,.785)
            box(bead,(-.5,-.5,-.5),(1,1,1),'jewel',.03)
    if k=='lightning':
        for j,(x,y,ang) in enumerate([(3.45,-3,.58),(3.6,-1.42,-.86),(3.9,.12,.54)]):
            bolt=stud('arc'+str(j),x,y,-1.62,ang)
            box(bolt,(-.5,-1.5,-.5),(1,3,1),'light',-.10)
    if k=='earth':
        guard=stud('rampart',3.5,-2,0,.1)
        box(guard,(-1,-1,-2.5),(2,5,5),'plate',.14)
        box(guard,(-1,-1.3,-2.5),(2,1,5),'gold',.24)
        seal=stud('seal',2.6,-.13,-2.8,.785)
        box(seal,(-1,-1,-.5),(2,2,1),'jewel')
    if k=='dark':
        horn=stud('crescent',3.1,-1.7,0,.78)
        box(horn,(-.5,-3,-1),(1,4,2),'plate',.24)
        tip=bone('horn_tip_'+side,horn,(0,-2.7,0),(0,0,-1.06*sign))
        box(tip,(-.5,-2.6,-.5),(1,3,1),'gold')
        box(tip,(-.5,-3.5,-.5),(1,2,1),'light',-.13)

def sprite(k,boots,d,palette):
    a,b,g,s,h=palette
    for sign in (-1,1):
        def line(color,*points):
            d.line([(x if sign==-1 else 31-x,y) for x,y in points],fill=color)
        if boots:
            x,y=(8,10) if sign==-1 else (7,6)
            line(g,(x,y),(x-3,y-2),(x-1,y+2))
            line(h,(x-1,y),(x,y+2))
            continue
        if k in ('fire','wind','light'):
            for i in range(3):
                line(s if k=='fire' else g,(9,9+2*i),(4,7+2*i),(4-i,4+3*i))
                line(h,(4-i,4+3*i),(5,6+2*i))
        if k=='earth':
            d.rectangle((3 if sign==-1 else 22,6,9 if sign==-1 else 28,12),fill=b,outline=g)
            line(h,(4,9),(6,7),(8,9),(6,11),(4,9))
        if k=='water':line(h,(4,9),(7,6),(8,8),(6,9),(4,9))
        if k=='lightning':line(h,(9,4),(4,9),(8,8),(3,14))
        if k=='dark':line(g,(7,10),(3,7),(5,3),(5,6),(9,8))
    if not boots:
        for y in range(-4,5):
            for x in range(-4,5):
                if insignia(k,x*2,y*2):d.point((15+x,10+y),fill=h)
