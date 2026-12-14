"""Build the client assets from the approved .bbmodel files and MCP mesh captures."""
import argparse
import base64
from io import BytesIO
import json
from pathlib import Path
import struct
import numpy as np
from PIL import Image

parser = argparse.ArgumentParser()
parser.add_argument('collection',type=Path,help='TN-C-Animals directory')
root = parser.parse_args().collection.resolve()
res = Path(__file__).parent/'src/main/resources/assets/tncanimals'
test = Path(__file__).parent/'build/samples'
for folder in (res/'rigs',res/'textures',test):
    folder.mkdir(parents=True,exist_ok=True)

# World lengths. Non-wildlife lengths are presentation choices, not hitboxes.
wild = dict(zip('crystal_mole light_lizard stalactite_bat moon_snail treasure_cat canopy_giant chime_finch cloud_sheep blossom_rabbit oasis_turtle mirage_fox spring_camel moon_fish island_whale snow_sprite snow_stag storm_ray elder_stag cloud_serpent'.split(),
                [.84,1.1,1.55,9,1,12,.48,1.8,.72,36,1.3,2.6,.76,72,.65,7,49,32,96]))
lengths = dict(reedwake_swallow=.58, leafscript_starling=.56, sunwheel_eagle=1.56,
    gloamveil_bat=.74, windchime_crane=1.78, reef_glass_school=.34,
    silverwake_school=.41, veilbell_jelly=.68, lantern_nudibranch=.53, bellwool_sheep=1.54,
    stonebarrow_boar=1.69, emberback_hog=1.39, tideback_newt=1.47, froststride_fowl=1.18,
    apiary_toad=.91, starfelt_hare=.84, dusk_lantern_deer=1.52, pattern_shell_snail=.81,
    post_heron=1.85, watch_mantis=1.07, mirrorwing_moth=.73, forgegill_tapir=1.93,
    mistbelly_otter=1.28, ringstone_tortoise=1.18, papersail_ray=1.64, wirecall_lizard=1.33,
    dewbound_whale=4.65, satchelback_runner=1.89, bowlhorn_rhino=2.5, pageforage_raccoon=1.29,
    patternbuild_beaver=1.42, springhoof_strider=1.62, prismatic_antelope=1.64,
    drumbelly_otter=1.37, pillowlight_marten=1.16, rainbow_unicorn=2.62, mountain_goat=2.54,
    snow_wolf=3.26)
assert len(wild|lengths)==57
def floats(f,data):
    f.write(np.asarray(data,dtype='>f4').tobytes())

def bake(name,length):
    folder=root/'models'/name
    model=json.loads((folder/(name+'.bbmodel')).read_text(encoding='utf8'))
    capture=root/'work'/(name+'.sample') if name!='mirage_fox' else root.parent/'TN-C-Mirage/work/sample.json'
    snap=json.loads(capture.read_text())
    png=base64.b64decode(model['textures'][0]['source'].split(',')[1])
    assert np.array_equal(Image.open(BytesIO(png)).convert('RGBA'),Image.open(folder/(name+'.png')).convert('RGBA'))
    (res/'textures'/(name+'.png')).write_bytes(png)
    groups={g['uuid']:g for g in model['groups']}
    order,parents,owner=[],[],{}
    def visit(node,parent):
        if isinstance(node,str):
            owner[node]=parent
            return
        index=len(order)
        order.append(node['uuid'])
        parents.append(parent)
        for child in node['children']:
            visit(child,index)
    visit(model['outliner'][0],-1)
    pivots=np.array([groups[u]['origin'] for u in order])
    assert len(order)==len(groups) and len(model['animations'])==3
    assert [e['name'] for e in model['elements']]==[g[0] for g in snap['geometry']]
    geom=np.array([g[1] for g in snap['geometry']]).reshape(-1,6,4,3)[:,:,[0,2,3,1],:]
    uv=np.array([g[2] for g in snap['geometry']]).reshape(-1,6,4,2)[:,:,[0,2,3,1],:]
    uv[:,:,:,1]=1-uv[:,:,:,1]
    rest=np.array(snap['rest']).reshape(-1,4,4)
    xyz=np.einsum('bfvi,bij->bfvj',geom,rest[:,:3,:3])+rest[:,None,None,3,:3]
    assert np.max(abs(xyz.min((1,2))[:,0]-xyz.max((1,2))[:,0]))>0
    with (res/'rigs'/(name+'.bin')).open('wb') as f:
        neck=next((i for i,u in enumerate(order) if groups[u]['name']=='neck'),-1)
        f.write(struct.pack('>IfHHh',0x544e4302,length,len(order),len(geom),neck))
        for i,u in enumerate(order):
            p=parents[i]
            f.write(struct.pack('>h',p))
            floats(f,pivots[i]-(pivots[p] if p>=0 else [8,0,8]))
        for i,e in enumerate(model['elements']):
            bone=owner[e['uuid']]
            fleece=name=='bellwool_sheep' and i in (21,24,25,26,27,28,29,30,31,32,33,34)
            f.write(struct.pack('>H?',bone,fleece))
            for face,tex in zip(xyz[i],uv[i]):
                normal=np.cross(face[1]-face[0],face[2]-face[0])
                floats(f,normal/np.linalg.norm(normal))
                floats(f,np.column_stack((face-pivots[bone],tex)))
        for clip in model['animations']:
            tracks=clip['animators']
            count=max(len([k for k in t['keyframes'] if k['channel']==c]) for t in tracks.values() for c in ['position','rotation'])-1
            frames=np.zeros((count+1,len(order),6))
            for i,u in enumerate(order):
                keys=tracks.get(u,{}).get('keyframes',[])
                for ch,offset in [('position',0),('rotation',3)]:
                    row=sorted([k for k in keys if k['channel']==ch],key=lambda k:k['time'])
                    if not row:continue
                    assert len(row)==count+1 and all(k['interpolation']=='linear' for k in row)
                    assert np.allclose([k['time'] for k in row],np.linspace(0,clip['length'],count+1),atol=.00001)
                    vals=np.array([[float(k['data_points'][0][a]) for a in 'xyz'] for k in row])
                    frames[:,i,offset:offset+3]=np.radians(vals) if offset else vals
            f.write(struct.pack('>fH',clip['length'],count))
            floats(f,frames)
    # Independent reference positions from Blockbench on every frame and cube.
    with (test/(name+'.ref')).open('wb') as f:
        for frames in snap['clips'].values():
            matrices=np.asarray(frames).reshape(len(frames),-1,4,4)
            f.write(struct.pack('>H',len(frames)))
            coords=np.einsum('bvi,tbij->tbvj',geom[:,0],matrices[:,:,:3,:3])+matrices[:,:,None,3,:3]
            floats(f,coords-[8,0,8])

for name,size in (wild|lengths).items():
    bake(name,size)
(res/'species.txt').write_text(''.join(('tncwonders:' if n in wild else 'tnc:')+n+'\n' for n in (wild|lengths)),encoding='ascii')
print('Compiled 57 rigs')

