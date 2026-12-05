"""Check two-block walking clearance in the actual authored blocks and source terrain."""
from collections import deque
import zipfile
import io
import numpy as np
from bake_stoneanvil_kingdom import Survey, make_city
from stoneanvil_settlements import DATA, ROLES, WORK, village
from stoneanvil_starter import source_archive
from stoneanvil_lower_city import LOW_LANDMARKS
from stoneanvil_high_city import HIGH_LANDMARKS
from stoneanvil_canal_ward import CANAL_LANDMARKS


def obstacle(name):
    name=name.split(':')[-1].split('[')[0]
    return name not in {'air','cave_air','void_air','water','glow_lichen','grass','tall_grass','fern','large_fern',
                        'moss_carpet','spruce_sign','brown_mushroom','red_mushroom','flower_pot','blue_orchid'}


def walk(s,entrance,survey=None):
    pts=np.array(list(s.blocks))
    low=pts.min(axis=0)-[2,2,2];hi=pts.max(axis=0)+[3,5,3]
    nx,ny,nz=hi-low
    solid=np.ones((ny,nz,nx),bool)
    if survey is not None:
        for cx in range(low[0]//16,(hi[0]-1)//16+1):
            for cz in range(low[2]//16,(hi[2]-1)//16+1):
                for sy in range(low[1]//16,(hi[1]-1)//16+1):
                    pal,arr=survey.section(cx,sy,cz)
                    masks=np.array([obstacle(str(t['Name'])) for t in pal])
                    off=np.array((sy*16-low[1],cz*16-low[2],cx*16-low[0]))
                    lo=np.maximum(0,off);top=np.minimum(off+16,solid.shape)
                    dst=tuple(slice(a,b) for a,b in zip(lo,top))
                    sub=tuple(slice(a,b) for a,b in zip(lo-off,top-off))
                    solid[dst]=masks[arr[sub]]
    for (x,y,z),name in s.blocks.items():solid[y-low[1],z-low[2],x-low[0]]=obstacle(name)
    standing=np.zeros_like(solid)
    standing[1:-1]=solid[:-2]&~solid[1:-1]&~solid[2:]
    def local(p):return (p[1]-low[1],p[2]-low[2],p[0]-low[0])
    begin=local(entrance)
    if not standing[begin]:raise AssertionError(('entrance obstructed',entrance))
    seen=np.zeros_like(solid)
    seen[begin]=True;q=deque([begin])
    while q:
        y,z,x=q.popleft()
        for a,b in ((0,1),(1,0),(0,-1),(-1,0)):
            xx,zz=x+a,z+b
            if not (0<=xx<nx and 0<=zz<nz):continue
            for yy in (y,y+1,y-1):
                if 0<yy<ny-1 and standing[yy,zz,xx] and not seen[yy,zz,xx]:
                    seen[yy,zz,xx]=True;q.append((yy,zz,xx))
    failed=[]
    for role,spawn,bed,work in s.residents:
        if not any(s.blocks.get((work[0]+dx,work[1],work[2]+dz),'').split('[')[0]==WORK[ROLES.index(role)]
                   for dx,dz in ((0,1),(1,0),(-1,0),(0,-1))):
            failed.append((role,'missing workstation',work))
        if '_bed[' not in s.blocks.get(bed,'') or 'part=head' not in s.blocks[bed]:
            failed.append((role,'missing bed',bed))
        for name,pos in [('spawn',spawn),('work',work)]:
            if not seen[local(pos)]:failed.append((role,name,pos,s.blocks.get(pos),s.blocks.get((pos[0],pos[1]-1,pos[2]))))
        if not any(seen[local((bed[0]+dx,bed[1],bed[2]+dz))] for dx,dz in ((0,1),(1,0),(-1,0),(0,-1))):
            failed.append((role,'bed unreachable',bed))
    if survey is not None:
        for x,y,z in s.signs:
            if not obstacle(s.blocks.get((x,y-1,z),'air')):failed.append(('unsupported sign',(x,y,z)))
        for p in [(-251,191,-203),(-252,143,-149),(-232,123,-94),(-261,132,-56),(-244,126,-24), *LOW_LANDMARKS, *HIGH_LANDMARKS, *CANAL_LANDMARKS]:
            if not seen[local(p)]:failed.append(('district',p))
    print('walkable tiles:',seen.sum(),'households:',len(s.residents),'issues:',failed)
    if failed:raise AssertionError('disconnected destinations')


if __name__=='__main__':
    for i in range(3):walk(village(i),(26,23,56))
    original,_=source_archive(DATA/'skyhaven/starter.zip')
    with zipfile.ZipFile(io.BytesIO(original)) as z:
        survey=Survey(z)
        walk(make_city(survey),(-125,survey.bounds(-125,65)[1]+1,65),survey)
