"""Build the replacement Ink sovereign dragon from a fresh procedural rig.

This generator intentionally does not import or transform the former dragon
sculpture.  It authors a new rising spine, a heavy chest, a crowned head and a
long brush-tail directly in the runtime coordinate system used by the renderer.
The dense scale layers are near-camera detail only; the compact LOD keeps the
large silhouette and stays below the established 40k triangle shadow budget.
"""
from __future__ import annotations
import base64, json, math, struct
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'model-source/ink-sovereign-dragon'
OUT.mkdir(parents=True,exist_ok=True)
TARGET=ROOT/'src/main/resources/assets/tnc/meshes/ink_celestial_dragon.mesh'
PALETTE=[(.018,)*3,(.045,)*3,(.085,)*3,(.14,)*3,(.22,)*3,(.34,)*3,(.48,)*3,(.64,)*3,(.80,)*3,(.96,)*3]
GROUPS=['body','head','jaw','mane','beard','whiskers','tail','fore_leg_-1','fore_leg_1','hind_leg_-1','hind_leg_1']
PARTS=[]

def unit(v):
    v=np.asarray(v,dtype=float); return v/max(float(np.linalg.norm(v)),1e-10)

def spline(points,count):
    p=np.array([points[0],*points,points[-1]],dtype=float);out=[]
    for t in np.linspace(0,len(points)-1,count):
        i=min(int(t),len(points)-2);u=t-i;a,b,c,d=p[i:i+4]
        out.append(.5*((2*b)+(-a+c)*u+(2*a-5*b+4*c-d)*u*u+(-a+3*b-3*c+d)*u**3))
    return np.asarray(out)

def frames(path):
    tangent=np.array([unit(v) for v in np.gradient(path,axis=0)])
    normal=[];binormal=[]
    for t in tangent:
        n=unit(np.cross([0,0,1],t))
        b=unit(np.cross(t,n));normal.append(n);binormal.append(b)
    return tangent,np.asarray(normal),np.asarray(binormal)

def part(name,v,f,material,group):
    if len(f):
        PARTS.append({'name':name,'v':np.asarray(v,dtype=float),'f':np.asarray(f,dtype=np.int32),
                      'm':np.full(len(f),material,dtype=np.int32) if np.isscalar(material) else np.asarray(material,dtype=np.int32),
                      'group':group})

def tube(name,points,radii,material,group,sides=14,count=32,elliptic=1.0):
    p=spline(points,count);t,n,b=frames(p);r=np.interp(np.linspace(0,1,count),np.linspace(0,1,len(radii)),radii)
    v=[];f=[]
    for j,x in enumerate(p):
        for k in range(sides):
            a=math.tau*k/sides;v.append(x+r[j]*(math.cos(a)*n[j]+math.sin(a)*b[j]*elliptic))
    for j in range(count-1):
        for k in range(sides):
            a=j*sides+k;c=j*sides+(k+1)%sides
            f.extend([(a,c,c+sides),(a,c+sides,a+sides)])
    v.extend([p[0],p[-1]]);base=len(v)-2
    for k in range(sides):
        f.extend([(base,(k+1)%sides,k),(base+1,(count-1)*sides+k,(count-1)*sides+(k+1)%sides)])
    part(name,v,f,material,group)

def ellipsoid(name,center,scale,material,group,sides=20,rings=12):
    v=[];f=[];c=np.asarray(center,dtype=float);s=np.asarray(scale,dtype=float)
    for j in range(rings+1):
        lat=-math.pi/2+math.pi*j/rings
        for k in range(sides):
            a=math.tau*k/sides;v.append(c+[s[0]*math.cos(lat)*math.cos(a),s[1]*math.sin(lat),s[2]*math.cos(lat)*math.sin(a)])
    for j in range(rings):
        for k in range(sides):
            a=j*sides+k;b=j*sides+(k+1)%sides
            f.extend([(a,b,b+sides),(a,b+sides,a+sides)])
    part(name,v,f,material,group)

def blade(name,points,width,material,group):
    p=spline(points,16);v=[];f=[]
    for i,x in enumerate(p):
        t=unit(p[min(i+1,len(p)-1)]-p[max(i-1,0)]);n=unit(np.cross(t,[0,0,1]));w=width*math.sin(math.pi*(i+.35)/(len(p)+.35))**.75
        v.extend([x-n*w,x+np.array([0,.035,0]),x+n*w])
    for i in range(len(p)-1):
        a=i*3;f.extend([(a,a+3,a+1),(a+1,a+3,a+4),(a+1,a+4,a+2),(a+2,a+4,a+5)])
    part(name,v,f,material,group)

# A new silhouette: the neck rises into a crowned head, the chest is broad and
# the tail sweeps down in one clean calligraphic stroke.
CONTROLS=[[-4,5.5,0],[-2,6.8,.05],[0,8.4,.10],[3,9.3,.25],[7,8.8,.20],
          [12,7.0,-.05],[18,5.0,-.25],[25,4.2,-.2],[32,5.5,.05],[39,7.4,.18],
          [46,7.0,.05],[53,4.6,-.18],[61,2.3,0],[68,1.72,0]]
BODY=spline(CONTROLS,190);TANG,NORM,BINORM=frames(BODY)
TS=np.linspace(0,1,len(BODY));RAD=np.interp(TS,[0,.09,.22,.42,.62,.80,.94,1],[1.35,1.75,2.10,2.25,2.00,1.55,.75,.035])
tube('new_body_core',CONTROLS,[1.35,1.75,2.10,2.25,2.00,1.55,.75,.035],1,'body',sides=28,count=190,elliptic=.92)

# Dense overlapping ink scales. These are deliberately separate from the core
# so LOD2 can discard them while preserving the body contour.
for layer,ring_shift in enumerate([0.0,.13,.26]):
    for j in range(5,len(BODY)-7):
        for k in range(24):
            a=math.tau*(k+.5*(j&1)+ring_shift)/24
            outward=math.cos(a)*NORM[j]+math.sin(a)*BINORM[j]
            around=-math.sin(a)*NORM[j]+math.cos(a)*BINORM[j]
            c=BODY[j]+outward*(RAD[j]+.055+layer*.025)
            tangent=TANG[j];length=.46+RAD[j]*.34;width=.26+RAD[j]*.22
            outline=[(-.52,0),(-.30,-.82),(.06,-1),(.55,-.62),(.90,0),(.55,.62),(.06,1),(-.30,.82)]
            base=[c+outward*.075*RAD[j]];v=base[:];f=[]
            for x,y in outline:v.append(c+tangent*x*length+around*y*width)
            for q in range(8):f.append((0,q+1,1+(q+1)%8))
            part(f'body_scale_{layer}_{j:03d}_{k:02d}',v,f,4 if abs(math.sin(a))>.72 else 2,'body')

# A continuous back crest gives the new spine a readable top edge at distance.
for j in range(5,len(BODY)-9,4):
    p=BODY[j]+NORM[j]*(RAD[j]+.05)
    blade(f'back_crest_{j:03d}',[p,p+NORM[j]*(.35+.25*(1-TS[j]))+TANG[j]*.25,p+NORM[j]*(.10+.55*(1-TS[j]))+TANG[j]*.85],.16,0,'body')

# New head: high brow, blunt muzzle, heavy jaw and an asymmetric crown.
ellipsoid('new_cranium',[-4.15,7.20,0],[2.40,1.70,2.00],1,'head',24,14)
ellipsoid('new_brow_bridge',[-5.05,7.62,0],[1.35,.75,1.30],2,'head',20,12)
ellipsoid('new_muzzle',[-6.55,5.65,0],[2.20,.78,1.20],2,'head',24,12)
ellipsoid('new_nose',[-8.10,5.82,0],[.60,.45,.82],3,'head',18,10)
ellipsoid('new_jaw',[-6.45,4.52,0],[2.00,.42,1.10],2,'jaw',22,10)
ellipsoid('new_mouth_shadow',[-6.65,5.02,0],[1.65,.20,.88],0,'jaw',20,8)
for s in [-1,1]:
    ellipsoid(f'new_cheek_{s}',[-4.85,6.55,s*.98],[.90,.72,.45],1,'head',18,10)
    ellipsoid(f'new_eye_socket_{s}',[-5.05,7.20,s*1.16],[.42,.24,.18],0,'head',16,8)
    ellipsoid(f'new_eye_{s}',[-5.24,7.18,s*1.32],[.20,.08,.06],9,'head',14,8)
    tube(f'new_brow_{s}',[[-5.55,7.32,s*1.20],[-5.05,7.65,s*1.32],[-4.50,7.50,s*1.05]],[.12,.15,.01],0,'head',10,20)
    tube(f'new_horn_{s}',[[-4.18,7.85,s*.92],[-3.80,9.05,s*1.15],[-3.10,10.55,s*1.45],[-2.55,11.10,s*1.56]],[.30,.23,.12,.008],6,'head',12,34)
    tube(f'new_horn_fork_{s}',[[-3.58,9.10,s*1.18],[-2.70,9.70,s*1.56],[-2.15,10.55,s*1.72]],[.14,.07,.002],7,'head',10,22)
    tube(f'new_whisker_{s}',[[-7.90,5.72,s*.54],[-9.65,5.85,s*1.05],[-11.30,6.40,s*1.58],[-12.20,6.00,s*2.0]],[.07,.055,.025,.002],6,'whiskers',8,46)
    tube(f'new_lower_whisker_{s}',[[-7.20,4.98,s*.62],[-9.0,4.45,s*1.15],[-10.40,3.70,s*1.52]],[.05,.028,.002],5,'whiskers',8,36)
    for i in range(6):
        x=-7.65+i*.30
        tube(f'new_upper_fang_{s}_{i}',[[x,5.20,s*.62],[x-.08,4.75-(i%2)*.12,s*.65],[x-.13,4.42-(i%3)*.08,s*.66]],[.07,.035,.002],8,'jaw',8,8)
    for i in range(5):
        x=-7.40+i*.33
        tube(f'new_lower_fang_{s}_{i}',[[x,4.25,s*.57],[x-.05,4.55,s*.60]],[.06,.002],9,'jaw',8,6)
    for i in range(13):
        p=np.array([-4.65+i*.10,7.75+(i%3)*.12,s*(.75+i*.045)])
        blade(f'new_face_plate_{s}_{i}',[p,p+[.35,.18,s*.05],p+[.75,.10,s*.08]],.075,3+i%3,'head')

# Central crown and swept cheek fins are new, independent of the old antler rig.
tube('new_crown_bridge',[[-4.60,8.05,0],[-4.0,8.70,0],[-3.20,9.05,0],[-2.45,8.78,0]],[.30,.33,.22,.01],7,'head',12,28)
for s in [-1,1]:
    tube(f'new_crown_spike_{s}',[[-3.85,8.70,s*.20],[-3.25,9.65,s*.42],[-2.55,10.65,s*.62]],[.18,.10,.002],8,'head',10,24)
    blade(f'new_cheek_fin_{s}',[[-4.55,6.65,s*1.32],[-3.45,6.75,s*1.85],[-2.40,6.25,s*2.08]],.32,0,'mane')
    blade(f'new_mane_sweep_{s}',[[-3.90,6.35,s*1.2],[-2.0,6.25,s*1.95],[.2,6.75,s*2.12]],.26,1,'mane')

# Four planted, articulated limbs with oversized foreclaws.
for limb,j in [('fore',28),('fore',52),('hind',83),('hind',112)]:
    for s in [-1,1]:
        group=f'{limb}_leg_{s}';root=BODY[j]+BINORM[j]*s*RAD[j]*.78
        upper=root+np.array([.45,-.70,s*.42]);wrist=root+np.array([.30,-2.05,s*1.00]);paw=root+np.array([-.15,-2.55,s*1.18])
        tube(f'{group}_upper',[root,upper],[.38,.30,.20],1,group,14,20)
        tube(f'{group}_forearm',[upper,wrist,paw],[.25,.19,.17],2,group,12,18)
        ellipsoid(f'{group}_palm',paw,[.48,.24,.43],1,group,16,8)
        for d in range(5):
            off=(d-2)*.19;start=paw+np.array([-.12,0,off]);tip=start+np.array([-.78-(2-abs(d-2))*.12,-.18,off*.65])
            tube(f'{group}_digit_{d}',[start,start+[-.36,-.12,off*.35],tip],[.11,.07,.035],2,group,8,12)
            tube(f'{group}_talon_{d}',[tip,tip+[-.22,-.14,0],tip+[-.34,-.05,-off*.20]],[.065,.03,.002],8,group,8,10)

# Tail brush fan: a broad root that closes into a single ink stroke.
tailbase=BODY[-12]
for s in [-1,1]:
    blade(f'tail_fan_{s}',[tailbase+BINORM[-12]*s*.22,tailbase+[-.6,.65,s*1.0],tailbase+[-1.8,1.0,s*1.65]],.20,0,'tail')
for i in range(11):
    p=BODY[-8]+NORM[-8]*(i-5)*.04
    blade(f'tail_brush_{i:02d}',[p,p+[-.7,.30,(i-5)*.09],p+[-1.9,.65,(i-5)*.17]],.075+(i%3)*.018,0,'tail')

def face_normals(v,f):
    n=np.cross(v[f[:,1]]-v[f[:,0]],v[f[:,2]]-v[f[:,0]])
    l=np.linalg.norm(n,axis=1);return n/np.maximum(l[:,None],1e-10)

def selected(p,lod):
    f=p['f'];m=p['m'];name=p['name']
    if lod==0:return f,m
    if 'scale_' in name:
        if lod==2:
            # Keep a sparse eighth of the authored scales in the compact rig;
            # this gives the body a real inked surface without returning to the
            # old 30k+ scale submission on every frame.
            bits=name.split('_'); key=sum(int(x) for x in bits[2:])
            if key%8:return np.empty((0,3),dtype=np.int32),np.empty(0,dtype=np.int32)
            return f,m
        ids=np.arange(len(f))[::3];return f[ids],m[ids]
    if 'face_plate' in name or 'filament' in name:
        if lod==2:return np.empty((0,3),dtype=np.int32),np.empty(0,dtype=np.int32)
        ids=np.arange(len(f))[::2];return f[ids],m[ids]
    ids=np.arange(len(f)) if lod==1 else np.arange(len(f))[::2]
    return f[ids],m[ids]

def export_mesh():
    batches={g:[p for p in PARTS if p['group']==g] for g in GROUPS}
    pivots={'body':[0,6,0],'head':[-4,6,0],'jaw':[-6.4,4.5,0],'mane':[-4,6.4,0],
            'beard':[-6.5,4.5,0],'whiskers':[-8,5.5,0],'tail':[57,2.6,0]}
    out=bytearray(struct.pack('>IIII',0x49444D31,1,len(GROUPS),3));tri=[]
    for g in GROUPS:
        name=g.encode('ascii');out.extend(struct.pack('>H',len(name))+name)
        out.extend(struct.pack('>fff',*pivots.get(g,[0,5,0])))
        for lod in range(3):
            verts=[];cols=[]
            for p in batches[g]:
                f,m=selected(p,lod)
                if not len(f):continue
                n=face_normals(p['v'],f);brightness=.35+.48*np.abs(n@unit(np.array([-.45,.85,.65])))+.17*np.abs(n@unit(np.array([.65,.25,-.8])))
                verts.append(p['v'][f].reshape(-1,3))
                # Use the authored ink material as the vertex colour.  Lighting is
                # supplied by the game renderer; keeping one colour per material
                # lets the topology pass weld adjacent faces instead of uploading
                # a separate transform vertex for every baked face shade.
                c=np.asarray(PALETTE)[m];cols.append(np.uint8(np.clip(c*255,0,255)).repeat(3,axis=0))
            v=np.concatenate(verts).astype('>f4') if verts else np.empty((0,3),dtype='>f4')
            c=np.concatenate(cols) if cols else np.empty((0,3),dtype=np.uint8)
            packed=np.empty(len(v),dtype=[('position','>f4',(3,)),('rgba','u1',(4,))]);packed['position']=v;packed['rgba'][:,:3]=c;packed['rgba'][:,3]=255
            out.extend(struct.pack('>I',len(v))+packed.tobytes());tri.append(len(v)//3)
    TARGET.parent.mkdir(parents=True,exist_ok=True);TARGET.write_bytes(out)
    return tri

def export_bbmodel():
    tex=Image.new('RGB',(256,32));draw=ImageDraw.Draw(tex)
    for i,c in enumerate(PALETTE):draw.rectangle((i*25,0,i*25+24,31),fill=tuple(round(x*255) for x in c))
    tex.save(OUT/'ink_sovereign_palette.png');raw=__import__('io').BytesIO();tex.save(raw,format='PNG')
    elements=[];groups={}
    for p in PARTS:
        uid=__import__('uuid').uuid5(__import__('uuid').NAMESPACE_URL,'tnc/ink_sovereign/'+p['name'])
        vertices={f'v{i}':(v*16).round(5).tolist() for i,v in enumerate(p['v'])};faces={}
        for i,(f,m) in enumerate(zip(p['f'],p['m'])):
            keys=[f'v{x}' for x in f];u=int(m)*25;faces[f'f{i}']={'vertices':keys,'uv':dict(zip(keys,[[u+2,2],[u+22,2],[u+12,28]])),'texture':0}
        elements.append({'name':p['name'],'type':'mesh','uuid':str(uid),'origin':[0,0,0],'rotation':[0,0,0],
                         'vertices':vertices,'faces':faces,'color':0,'visibility':True,'export':True,'locked':False,'autouv':0})
        groups.setdefault(p['group'],[]).append(str(uid))
    outliner=[{'name':g,'uuid':str(__import__('uuid').uuid5(__import__('uuid').NAMESPACE_URL,'tnc/ink_sovereign/group/'+g)),
               'origin':[0,0,0],'rotation':[0,0,0],'children':children,'export':True,'isOpen':False,'visibility':True} for g,children in groups.items()]
    doc={'meta':{'format_version':'4.10','model_format':'free','box_uv':False},'name':'墨渊天龙 · 威严重制',
         'model_identifier':'ink_sovereign_dragon','resolution':{'width':256,'height':32},'elements':elements,'outliner':outliner,
         'textures':[{'name':'ink_sovereign_palette.png','id':'0','uuid':str(__import__('uuid').uuid4()),'mode':'bitmap','saved':False,
                      'source':'data:image/png;base64,'+base64.b64encode(raw.getvalue()).decode(),'width':256,'height':32,'uv_width':256,'uv_height':32}],
         'animations':[],'display':{}}
    (OUT/'ink_sovereign_dragon.bbmodel').write_text(json.dumps(doc,ensure_ascii=False,separators=(',',':')),encoding='utf-8')

def preview(path):
    eye=np.array([16,10,45.]);target=np.array([24,6,0.]);forward=unit(target-eye);right=unit(np.cross(forward,[0,1,0]));up=unit(np.cross(right,forward));basis=np.array([right,up,forward]);w=h=1400;span=78;scale=w/span
    image=np.zeros((h,w,3),dtype=np.float32);image[:]=[.93,.925,.91];depth=np.full((h,w),np.inf,dtype=np.float32)
    for p in PARTS:
        vv=(p['v']-target)@basis.T;screen=np.column_stack([vv[:,0]*scale+w*.5,-vv[:,1]*scale+h*.5,vv[:,2]]);n=face_normals(p['v'],p['f']);sh=.3+.55*np.abs(n@unit(np.array([-.6,.8,1])))
        for f,m in zip(p['f'],p['m']):
            tri=screen[f];x0=max(0,int(tri[:,0].min()));x1=min(w-1,int(tri[:,0].max()+1));y0=max(0,int(tri[:,1].min()));y1=min(h-1,int(tri[:,1].max()+1))
            if x1<x0 or y1<y0:continue
            a,b,c=tri;den=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1])
            if abs(den)<1e-8:continue
            yy,xx=np.mgrid[y0:y1+1,x0:x1+1];xx=xx+.5;yy=yy+.5
            w0=((b[1]-c[1])*(xx-c[0])+(c[0]-b[0])*(yy-c[1]))/den;w1=((c[1]-a[1])*(xx-c[0])+(a[0]-c[0])*(yy-c[1]))/den;w2=1-w0-w1;z=w0*a[2]+w1*b[2]+w2*c[2];r=depth[y0:y1+1,x0:x1+1];mask=(w0>=0)&(w1>=0)&(w2>=0)&(z<r)
            if np.any(mask):image[y0:y1+1,x0:x1+1][mask]=np.clip(np.asarray(PALETTE)[m]*(.35+.55*abs(sh[f[0]])),0,1);r[mask]=z[mask]
    pic=Image.fromarray(np.uint8(np.clip(image,0,1)*255));ImageDraw.Draw(pic).text((28,28),'INK SOVEREIGN DRAGON / FRESH RIG / LOW-MODEL SAFE',fill=(40,40,40));pic.save(path)

def main():
    tri=export_mesh();export_bbmodel();preview(OUT/'preview_sovereign.png')
    totals=[sum(tri[l::3]) for l in range(3)]
    points=np.concatenate([p['v'] for p in PARTS]);stats={'parts':len(PARTS),'triangles_lod0':totals[0],'triangles_lod1':totals[1],'triangles_lod2':totals[2],
        'bounds':[points.min(axis=0).round(3).tolist(),points.max(axis=0).round(3).tolist()],'groups':GROUPS,'source':'fresh procedural sovereign rig'}
    (OUT/'model_stats.json').write_text(json.dumps(stats,ensure_ascii=False,indent=2),encoding='utf-8')
    (OUT/'README.txt').write_text('墨渊天龙·威严重制版\n\n本模型完全由 gen_ink_sovereign_dragon_mesh.py 从新的脊柱路线和龙首结构生成，不继承旧盘龙网格。\nBlockbench 可编辑文件：ink_sovereign_dragon.bbmodel。默认游戏 LOD2 只保留躯干、龙首、冠鳍、爪和尾部大轮廓。\n',encoding='utf-8')
    print(json.dumps(stats,ensure_ascii=False))

if __name__=='__main__':main()
