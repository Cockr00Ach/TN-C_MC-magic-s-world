"""Survey the shipped island and build the underground city into the fresh-world starter."""
import functools
import argparse
import io
import math
from pathlib import Path
import zipfile

import numpy as np
from stoneanvil_settlements import DATA, AIR, ROLES, WORK, Settlement, anvil, block_state, village
from stoneanvil_starter import bake_starter, source_archive
from stoneanvil_lower_city import excavate_lower_city, build_lower_city
from stoneanvil_high_city import add_high_city
from stoneanvil_canal_ward import add_canal_ward


class Survey:
    def __init__(self, archive):
        self.archive = archive
        self.regions = {}
        self.chunks = {}

    @functools.lru_cache(None)
    def section(self,cx,sy,cz):
        region = cx//32,cz//32
        if region not in self.regions:
            self.regions[region]=anvil.region_chunks(self.archive.read(f'realm/region/r.{region[0]}.{region[1]}.mca'))
        if (cx,cz) not in self.chunks:
            self.chunks[cx,cz]=anvil.read_chunk(self.regions[region][cx%32+32*(cz%32)])
        section=next((s for s in self.chunks[cx,cz]['sections'] if int(s['Y'])==sy),{})
        if 'block_states' not in section:
            return [block_state(AIR)],np.zeros((16,16,16),np.uint16)
        s=section['block_states']
        return list(s['palette']),anvil.decode(s).reshape((16,16,16))

    def block(self,x,y,z):
        pal,arr=self.section(x//16,y//16,z//16)
        return pal[arr[y%16,z%16,x%16]]

    @functools.lru_cache(None)
    def bounds(self,x,z):
        rock=[]
        for sy in range(5,23):
            pal,arr=self.section(x//16,sy,z//16)
            solid=np.array([self.natural(str(tag['Name'])) for tag in pal],bool)
            rock.extend(solid[arr[:,z%16,x%16]])
        bounds=np.flatnonzero(np.diff(np.r_[False,rock,False])).reshape((-1,2))
        if not len(bounds): return 400,80
        lo,hi=max(bounds,key=lambda q:q[1]-q[0])
        return 80+int(lo),79+int(hi)

    @staticmethod
    def natural(name):
        return (any(k in name for k in ('limestone','slate','schist','gneiss','granite','chalk','basalt','dolomite','shale','dolostone','marble','rhyolite')) or
                name.split(':')[-1] in {'stone','tuff','andesite','diorite','calcite','dripstone_block','blackstone','gravel','dirt','coarse_dirt','grass_block','podzol','moss_block'})


def tunnel(city,survey,xz,start,end,*,outdoor=0):
    """Constrain both ends, the grade and rock cover along the authored route."""
    course=[]
    for (ax,az),(bx,bz) in zip(xz,xz[1:]):
        count=max(abs(bx-ax),abs(bz-az))
        for j in range(count+1):
            point=(round(ax+(bx-ax)*j/count),round(az+(bz-az)*j/count))
            if not course or point!=course[-1]: course.append(point)
    limits=[]
    for i,(x,z) in enumerate(course):
        lo,hi=survey.bounds(x,z)
        if i<outdoor:
            limits.append((lo+2,hi+4))
        else:
            limits.append((lo+2,hi-5))
    limits[0]=(start,start); limits[-1]=(end,end)
    # Backward reachability followed by a smooth forward choice.
    for i in reversed(range(len(limits)-1)):
        lo,hi=limits[i]; l,h=limits[i+1]
        limits[i]=max(lo,l-1),min(hi,h+1)
        if limits[i][1]<limits[i][0]: raise ValueError(('route outside rock',course[i],limits[i],xz))
    y=start
    way=[]
    for i,((x,z),(lo,hi)) in enumerate(zip(course,limits)):
        target=round(start+(end-start)*i/(len(course)-1))
        y=max(y-1,lo,min(y+1,hi,target))
        way.append((x,y,z))
    city.passage(way,2,4)


def make_city(survey):
    c=Settlement(69037)
    excavate_lower_city(c,survey)
    # The measured roof permits a flat, walkable sill at Y129.
    c.chamber(-252,129,-148,32,20,34)
    c.chamber(-232,122,-94,19,16,22)
    c.chamber(-261,131,-56,21,15,20)
    c.chamber(-244,125,-24,16,11,14)
    c.chamber(-251,190,-203,19,12,20)
    for x,z,h,rad in [(-263,-155,26,4),(-244,-139,26,3),(-239,-97,15,2),
                        (-267,-59,14,2),(-244,-202,15,2),(-257,-203,18,2)]:
        floor=129 if z<-130 and z>-180 else 122 if z<-80 and z>-130 else 190 if z<-180 else 131
        c.hall_column(x,floor+1,z,h,rad)
    # Windows and recessed homes wrap the walls, opening onto lit terraces.
    for j,(x,y,z,d) in enumerate([
            (-273,129,-150,3),(-268,129,-136,2),(-250,129,-133,2),(-234,129,-137,1),
            (-268,129,-160,0),(-252,129,-162,0),
            (-246,122,-96,3),(-238,122,-106,0),(-224,122,-105,0),(-219,122,-92,1),
            (-276,131,-59,3),(-271,131,-66,0),(-257,131,-68,0),(-246,131,-60,1),
            (-269,131,-46,2),(-252,131,-46,2),(-254,125,-24,3),(-234,125,-23,1)]):
        c.house(x,y,z,d,ROLES[j%6])
    # Furnace windows stand vertically at the back; the grate keeps the floor walkable.
    for dx in range(-4,5):
        for dy in range(1,10-abs(dx)//2):
            c.put(-232+dx,122+dy,-83,'polished_deepslate' if abs(dx)>=3 or dy>=6 else 'deepslate_bricks')
        if dx in (-2,0,2):
            c.put(-232+dx,124,-84,'blast_furnace[facing=north,lit=true]')
            c.put(-232+dx,125,-84,'magma_block')
            c.put(-232+dx,126,-84,'iron_bars')
    for dx in (-6,6): c.pier(-232+dx,123,-85,3)
    for x in range(-255,-234):
        c.put(x,124,-22,'prismarine_bricks');c.put(x,125,-22,'water')
        for z in (-23,-21):c.put(x,125,z,'mossy_stone_bricks')
    for x in range(-253,-234,3):
        for z in (-29,-19):
            c.put(x,126,z,'moss_block');c.put(x,127,z,c.rng.choice(['red_mushroom','brown_mushroom','azalea']))
    for dx in range(-7,8):
        c.put(-251+dx,191,-207,'dark_oak_planks')
        if dx%3==0: c.put(-251+dx,192,-207,'lantern')
        if dx%2==0: c.put(-251+dx,191,-209,'polished_blackstone_brick_stairs[facing=north]')
    for dx in (-9,9): c.pier(-251+dx,191,-207,4)
    # Independent mine road goes south of the casino then under the west ridge.
    surface=[(-125,65),(-123,76),(-137,76)]
    surface_y=[survey.bounds(x,z)[1] for x,z in surface]
    c.passage([(x,y,z) for (x,z),y in zip(surface,surface_y)],2,4,'open')
    gate_y=surface_y[-1]
    tunnel(c,survey,[(-137,76),(-151,78),(-175,76),(-193,68),(-202,53),(-228,53),
                       (-235,29),(-232,5),(-226,-23),(-221,-53),(-218,-78),(-214,-97),
                       (-223,-116),(-231,-131),(-230,-144)],gate_y,142,outdoor=10)
    for side in (-1,1):
        for dx in (-1,0,1):
            for dy in range(5):
                c.put(-137+dx,gate_y+dy,76+4*side,'chiseled_deepslate' if dy in (1,4) else 'deepslate_tiles')
            c.put(-137+dx,gate_y+5,76+3*side,'waxed_cut_copper')
        c.put(-136,gate_y+3,76+3*side,'lantern')
    for dz in range(-2,3):
        c.put(-137,gate_y+6,76+dz,'waxed_cut_copper')
    for xyz,rot,lines in [
            ((-124,surface_y[0]+1,65),4,('石砧王国','西镇山门','循铜灯下行','')),
            ((-137,gate_y+1,79),4,('石砧氏族','西镇山门','过桥入城','')),
            ((-239,143,-143),0,('石桥主厅','上层 · 议事厅','下层 · 炉场','水渠 · 民居'))]:
        c.signs[xyz]=lines
        c.put(*xyz,'spruce_sign[rotation='+str(rot)+']')
    # The gallery opens midway up the main chamber; steps meet the inhabited floor.
    c.passage([(-230,142,-144),(-237,142,-145),(-252,142,-149),(-269,142,-148),
               (-276,139,-145),(-276,135,-139),(-270,129,-137)],2,4,'bridge')
    for x in (-264,-254,-244):
        for dy in range(130,142):
            c.put(x,dy,-148,'tuff' if dy<139 else 'polished_deepslate')
    # Three masonry arches run along the underside of the natural bridge.
    for x in range(-268,-236):
        phase=(x+268)%10
        rise=round(3.7*math.sin(math.pi*phase/10))
        for dz in (-1,0,1):
            for y in range(136+rise,142):
                c.put(x,y,-148+dz,'tuff' if y==136+rise else 'deepslate_bricks')
    c.passage([(-257,142,-150),(-257,142,-162),(-243,142,-163)],1,4,'bridge')
    c.house(-258,142,-164,0,ROLES[2])
    c.house(-243,142,-164,0,ROLES[3])
    tunnel(c,survey,[(-240,-136),(-238,-128),(-231,-116),(-231,-103)],129,122)
    tunnel(c,survey,[(-233,-83),(-244,-75),(-254,-64)],122,131)
    tunnel(c,survey,[(-261,-46),(-261,-38),(-257,-35),(-245,-33)],131,125)
    tunnel(c,survey,[(-260,-159),(-274,-167),(-276,-181),(-261,-194),(-245,-186),
                      (-236,-196),(-243,-201)],129,190)
    for k,station in ((6,(-237,123,-86)),(7,(-230,123,-86)),(8,(-223,123,-89)),
                      (10,(-265,132,-54)),(16,(-250,126,-26))):
        role,spawn,bed,_=c.residents[k]
        c.residents[k]=(role,spawn,bed,station)
        c.put(station[0]+1,station[1],station[2],WORK[ROLES.index(role)])
    # Interior desks for the two leatherworkers are set back from the road.
    for k,station,bench in ((3,(-230,130,-137),(-230,130,-136)),(15,(-252,132,-42),(-253,132,-42))):
        role,spawn,bed,_=c.residents[k]
        c.residents[k]=(role,spawn,bed,station)
        c.put(*bench,'loom')
    # Stamp signs and their support after widening the roads and raising the bridge.
    for xyz in c.signs:
        rot=0 if xyz[1]==143 else 4
        c.put(xyz[0],xyz[1]-1,xyz[2],'polished_deepslate')
        c.put(*xyz,'spruce_sign[rotation='+str(rot)+']')
    build_lower_city(c,survey)
    add_high_city(c,survey)
    add_canal_ward(c,survey)
    for (x,y,z),state in list(c.blocks.items()):
        if state not in ('deepslate_brick_wall','iron_bars'):continue
        sides=[]
        for side,(dx,dz) in zip(('north','east','south','west'),((0,-1),(1,0),(0,1),(-1,0))):
            adjacent=c.blocks.get((x+dx,y,z+dz),'air')
            linked=adjacent==state or adjacent.startswith(state+'[') or adjacent in ('tuff','deepslate_bricks','polished_deepslate')
            if linked:sides.append(side+('=low' if state.endswith('_wall') else '=true'))
        if sides:c.put(x,y,z,state+'['+','.join(sides)+']')
    return c


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source',type=Path,help='Archived original terrain when its Git blob is unavailable')
    parser.add_argument('--island-only',action='store_true',help='Update the capital without rewriting overworld villages')
    args=parser.parse_args()
    if not args.island_only:
        for i in range(3):
            village(i).write_template(DATA/'structures/clan'/f'village_{i}.nbt')
    target=DATA/'skyhaven/starter.zip'
    original,blob=source_archive(target,args.source)
    with zipfile.ZipFile(io.BytesIO(original)) as archive:
        survey=Survey(archive)
        city=make_city(survey)
        bake_starter(target,blob,survey,city)
