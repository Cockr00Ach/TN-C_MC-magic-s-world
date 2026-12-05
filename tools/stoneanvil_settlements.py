"""Author the clan's seed-selected village templates and the Skyhaven underground city.

All coordinates in the island layout are in the shipped template's world space.
Only the packaged starter is an input. No live world is read or written.
"""
import gzip
import io
import math
import random
from pathlib import Path

import nbtlib as n
import numpy as np
from finish_skyhaven_gateway import anvil

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / 'src/main/resources/data/tnc'
ROLES = ('ore_sorter','charcoal_burner','haft_carver','leatherworker','porter','rivet_smith')
WORK = ('stonecutter','smoker','fletching_table','loom','barrel','smithing_table')
WOOD = ('spruce','dark_oak','oak','spruce','dark_oak','oak')
BED = ('cyan','gray','green','orange','blue','light_gray')
AIR = 'air'
FLOOR = ('tuff','andesite','polished_andesite','stone')
DIRECTIONS = ('north','east','south','west')
VECTORS = ((0,-1),(1,0),(0,1),(-1,0))


def block_state(name):
    raw, _, properties = name.partition('[')
    state = n.Compound({'Name': n.String(raw if ':' in raw else 'minecraft:'+raw)})
    if properties:
        state['Properties'] = n.Compound({k:n.String(v) for k,v in
            (pair.split('=') for pair in properties.rstrip(']').split(','))})
    return state


def nbt_bytes(tag):
    stream = io.BytesIO()
    n.File(tag).write(stream)
    return gzip.compress(stream.getvalue(), mtime=0)


class Settlement:
    def __init__(self, seed):
        self.blocks = {}
        self.residents = []
        self.signs = {}
        self.rng = random.Random(seed)

    def put(self,x,y,z,state):
        self.blocks[int(x),int(y),int(z)] = state

    def pier(self,x,y,z,height,cap='lantern'):
        self.put(x,y,z,'polished_deepslate')
        for dy in range(1,height):
            self.put(x,y+dy,z,'deepslate_brick_wall')
        self.put(x,y+height,z,cap)

    def chamber(self,x,floor,z,rx,rz,h,walled=False):
        # Unequal scallops and a slightly skewed roof break the symmetry of the hall.
        for dz in range(-rz-1,rz+2):
            for dx in range(-rx-1,rx+2):
                angle = math.atan2(dz/rz,dx/rx)
                r = math.hypot(dx/rx,dz/rz)
                edge = .975+.021*math.sin(3*angle+.4)+.018*math.sin(5*angle)
                if r > edge+.05: continue
                roof = max(2,round(h*math.sqrt(max(0,1-(r/(edge+.05))**2))))
                for dy in range(roof+2):
                    if dy == 0:
                        self.put(x+dx,floor,z+dz,self.rng.choices(FLOOR,[5,4,1,4])[0])
                    elif dy <= roof and r < edge:
                        self.put(x+dx,floor+dy,z+dz,AIR)
                    elif walled:
                        self.put(x+dx,floor+dy,z+dz,'tuff' if (dy+dx//5)%7<3 else 'stone')
                if r < edge-.1 and roof>7 and self.rng.random()<.035:
                    self.put(x+dx,floor+roof,z+dz,'glow_lichen[up=true]')

    def hall_column(self,x,y,z,h,radius):
        for dy in range(h):
            r = radius*(.56+.44*abs(2*dy/max(1,h-1)-1)**2)
            for dz in range(-radius,radius+1):
                for dx in range(-radius,radius+1):
                    if dx*dx+dz*dz <= r*r+.35:
                        self.put(x+dx,y+dy,z+dz,('dripstone_block','tuff','calcite','tuff')[(dy//4+abs(dx))%4])

    def passage(self,points,width=2,height=4,style='road',lining=False):
        steps = []
        for a,b in zip(points,points[1:]):
            dx,dy,dz = (b[i]-a[i] for i in range(3))
            length = max(abs(dx),abs(dz))
            if abs(dy)>length: raise ValueError(('steep route',a,b))
            for j in range(length+1):
                p = tuple(round(a[i]+(b[i]-a[i])*j/length) for i in range(3))
                if not steps or p!=steps[-1]: steps.append(p)
        # Stair treads are stamped perpendicular to travel so the next tread
        # cannot overwrite a previous elevation on the following cross-section.
        columns = {}
        for i,(x,y,z) in enumerate(steps):
            nxt = steps[min(i+1,len(steps)-1)]
            prev = steps[max(0,i-1)]
            along_x = abs(nxt[0]-prev[0]) >= abs(nxt[2]-prev[2])
            for side in range(-width,width+1):
                px,pz=(x,z+side) if along_x else (x+side,z)
                columns[px,pz]=(y,side,i)
        for (x,z),(y,side,i) in columns.items():
            self.put(x,y-1,z,'tuff')
            self.put(x,y,z,'polished_deepslate' if abs(side)==width else
                     ('andesite','stone_bricks','cracked_stone_bricks')[(i//5+int(side==0))%3])
            for dy in range(1,height+1): self.put(x,y+dy,z,AIR)
            if lining: self.put(x,y+height+1,z,'tuff')
            if abs(side)==width and i%12==4 and style!='open':
                self.put(x,y+1,z,'chiseled_stone_bricks')
                self.put(x,y+2,z,'lantern')
            if style=='bridge' and abs(side)==width and i%5!=0:
                self.put(x,y+1,z,'deepslate_brick_wall')

    def house(self,x,y,z,turn,role):
        """Origin is the threshold, positive local depth points into the hillside."""
        index=ROLES.index(role)
        wood=WOOD[index]
        fx,fz=VECTORS[turn]
        sx,sz=-fz,fx
        facing=DIRECTIONS[turn]
        def pos(u,v,w): return (x+u*sx+w*fx,y+v,z+u*sz+w*fz)
        def put(u,v,w,block): self.put(*pos(u,v,w),block)
        length=5+index%3
        for w in range(-1,length+1):
            for u in range(-4,5):
                roof=5 if abs(u)<3 else 4 if abs(u)==3 else 3
                for v in range(roof+1):
                    if v==0: mat=wood+'_planks' if w>0 else 'andesite'
                    elif w<0: mat=AIR
                    elif w==0:
                        if abs(u)<=1 and v<=3: mat=AIR
                        elif (abs(u)==2 and v in (2,3)) or (abs(u)==1 and v==4) or (u==0 and v==5): mat='stripped_'+wood+'_log'
                        elif abs(u)==3 and v==2: mat='yellow_stained_glass'
                        else: mat=wood+'_planks'
                    elif w==length or abs(u)==4 or v==roof:
                        mat=wood+'_planks' if v==roof else ('mossy_stone_bricks' if (u+w)%5==0 else 'stone_bricks')
                    else: mat=AIR
                    put(u,v,w,mat)
        head=pos(-2,1,length-1); foot=pos(-2,1,length-2)
        self.put(*head,BED[index]+'_bed[facing='+facing+',part=head]')
        self.put(*foot,BED[index]+'_bed[facing='+facing+',part=foot]')
        put(2,1,length-1,'barrel');put(2,2,length-1,'lantern')
        put(3,1,2,WORK[index]);put(-3,2,0,'yellow_stained_glass')
        put(-3,1,-1,'chiseled_stone_bricks');put(-3,2,-1,'lantern')
        put(3,1,-1,'flower_pot' if role=='leatherworker' else 'moss_carpet')
        if index in (0,5):
            for u in range(-3,4):
                put(u,4 if abs(u)<3 else 3,-1,'cut_copper_slab[type=top]')
            put(3,1,-1,'chiseled_deepslate')
        elif index in (1,4):
            for u in (-4,4):
                put(u,1,-1,'barrel');put(u,2,-1,'spruce_fence')
                put(u,3,-1,wood+'_slab[type=top]')
        else:
            put(3,1,-1,'moss_block');put(3,2,-1,'azalea')
            put(-3,3,0,'yellow_stained_glass')
        spawn=pos(0,1,1);work=pos(2,1,2)
        self.residents.append((role,spawn,head,work))

    def write_template(self,path):
        low=tuple(min(k[i] for k in self.blocks) for i in range(3))
        high=tuple(max(k[i] for k in self.blocks) for i in range(3))
        if min(low)<0: raise ValueError(low)
        ids={}
        blocks=[]
        for pos,state in self.blocks.items():
            idx=ids.setdefault(state,len(ids))
            blocks.append(n.Compound({'pos':n.List[n.Int](pos),'state':n.Int(idx)}))
        entities=[]
        for role,spawn,bed,work in self.residents:
            at=(spawn[0]+.5,spawn[1],spawn[2]+.5)
            entities.append(n.Compound({'pos':n.List[n.Double](at),'blockPos':n.List[n.Int](spawn),
                              'nbt':resident_tag(role,spawn,bed,work)}))
        tag={'size':n.List[n.Int]([v+1 for v in high]),'DataVersion':n.Int(3465),
             'palette':n.List[n.Compound]([block_state(k) for k in ids]),
             'blocks':n.List[n.Compound](blocks),'entities':n.List[n.Compound](entities)}
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_bytes(nbt_bytes(tag))


def packed(pos):
    x,y,z=pos
    value=((x&0x3ffffff)<<38)|((z&0x3ffffff)<<12)|(y&0xfff)
    return value-(1<<64) if value>>63 else value


def resident_tag(role,spawn,bed,work):
    def offset(pos): return n.Long(packed(tuple(a-b for a,b in zip(pos,spawn))))
    return n.Compound({'id':n.String('tnc:'+role),'PersistenceRequired':n.Byte(1),
                       'BedOffset':offset(bed),'WorkOffset':offset(work),'Health':n.Float(20)})


def village(index):
    v=Settlement(20261202+index)
    v.chamber(26,2,24,21-index,17+index,10+index,True)
    plots=[(13,19,3),(14,32,3),(19,13,0),(33,13,0),(39,19,1),(39,31,1)]
    if index==1: plots[0]=(17,36,2)
    if index==2: plots[3]=(33,36,2)
    for j,(x,z,d) in enumerate(plots):
        v.house(x,2,z,d,ROLES[(j+2*index)%6])
    # Two workers from each village cross the common hall to a shared workbench.
    for number, station in [(1,(17,3,26)),(4,(35,3,27))]:
        role,spawn,bed,_=v.residents[number]
        v.residents[number]=(role,spawn,bed,station)
        v.put(station[0],3,station[2]+1,WORK[ROLES.index(role)])
    v.passage([(26,2,27),(26,2,35),(26,22,55),(26,22,58)],2,4,lining=True)
    # The last steps and open porch emerge above ground.
    for z in range(54,59):
        for x in range(24,29):
            for y in range(27,31): v.put(x,y,z,AIR)
    for x in (23,29):
        v.pier(x,23,54,2)
        v.put(x,23,57,'chiseled_stone_bricks')
    for x,z in [(18,24),(34,25)]:
        v.hall_column(x,3,z,8,2)
        v.pier(x+2,3,z,2)
    for x in range(22,30):
        v.put(x,3,22,'polished_andesite')
    v.put(22,4,22,'lantern');v.put(29,4,22,'lantern')
    return v
