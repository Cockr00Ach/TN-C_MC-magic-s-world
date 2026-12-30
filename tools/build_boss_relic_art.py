"""Forge OBJ sculptures and inventory portraits for the eight boss relics.
Run from the repository with Python, numpy and Pillow. Units match weapon_gen.
"""
from pathlib import Path
from math import cos, sin, pi, hypot, radians
import json
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageChops

ROOT = Path(__file__).resolve().parents[1]
ASSET = ROOT/'src/main/resources/assets/tnc'
MODEL = ASSET/'models/item'
SURFACE = MODEL/'weapon_surfaces'
TEXTURE = ASSET/'textures/item'
IDS = ('skyfall_executioner','leviathan_tide_spear','ignis_solar_maul','netherite_core_hammer',
       'maledictus_blood_dao','ancient_remnant_bone_scythe','ender_guardian_void_halberd','frostgrave_wither_jian')
# Each row goes from recess to light-catching bevel.
RAMPS = (
 '100f1c 192034 28324a 40506a 607494 8ca5bc c3d8df f2fcff',
 '351e20 653520 985021 ca7d30 efad47 ffda80 fff0ac fffcdc',
 '051d2e 073754 075772 008b99 06c9bc 56f7da b2fff1 f4ffff',
 '081031 102060 154292 197bd2 3cb7f6 75eaff b7f7ff f3ffff',
 '2d0c19 610e23 9d1225 e1321b ff630e ffa322 ffe362 fffbd1',
 '28091d 580b26 930e30 c91836 ff3241 ff6971 ffa9a0 fff1df',
 '1c0d34 37155e 592692 8643cb b565ff e8a1ff f5d8ff fff8ff',
 '33202b 593434 865744 ae8060 d0ab7c ead3a7 f9eacb fffdf2',
)
COLORS = [tuple(bytes.fromhex(c)) for ramp in RAMPS for c in ramp.split()]
STEEL,GOLD,JADE,SEA,FIRE,BLOOD,VOID,BONE=range(0,64,8)
ACCENTS=(JADE,SEA,FIRE,FIRE,BLOOD,JADE,VOID,VOID)
def circle(x,y,r,n=12,phase=0):
    return [(x+r*cos(phase+i*2*pi/n),y+r*sin(phase+i*2*pi/n)) for i in range(n)]

class Mesh:
    # Local xy is the plane of the blade, d its relief. OBJ maps (x,y,d) -> (x,d,y).
    def __init__(self):
        self.faces=[]

    def face(self,vertices,c):
        assert 0<=c<len(COLORS)
        self.faces.append((tuple(vertices),c))

    def plate(self,p,d,c,bevel=.16,base=0):
        """Convex chamfered plate, closed at its narrow edge and chased on both faces."""
        if sum(x*v-y*u for (x,y),(u,v) in zip(p,p[1:]+p[:1]))>0:
            p=p[::-1]
        x=sum(a for a,b in p)/len(p)
        y=sum(b for a,b in p)/len(p)
        inside=[(a+(x-a)*bevel,b+(y-b)*bevel) for a,b in p]
        rim=base+.69*(d-base)
        for i,(a,b) in enumerate(p):
            u,v=p[i-1]
            self.face([(u,v,-rim),(a,b,-rim),(a,b,rim),(u,v,rim)],max(c//8*8,c-2))
            k=(2 if v-b+u-a>0 else -1)
            for side in (1,-1):
                def emit(q,color):
                    self.face(q if side>0 else q[::-1],color)
                A=(*inside[i-1],side*d)
                B=(*inside[i],side*d)
                emit([(u,v,side*rim),(a,b,side*rim),B,A],min(c//8*8+7,c+k))
                emit([A,B,(x,y,side*d)],c)

    def bar(self,x,y,w,h,d,c,cut=.15):
        a,b=x-w/2,x+w/2
        l,r=y-h/2,y+h/2
        t=min(w,h)*cut
        self.plate([(a+t,l),(b-t,l),(b,l+t),(b,r-t),(b-t,r),(a+t,r),(a,r-t),(a,l+t)],d,c,.2)

    def ribbon(self,pts,d,colors,base=0):
        """Tapered curved metal, five longitudinal ridges, profiled on both sides."""
        rings=[]
        for i,(x,y,width) in enumerate(pts):
            a,b,_=pts[max(0,i-1)]
            u,v,_=pts[min(len(pts)-1,i+1)]
            length=hypot(v-b,u-a)
            nx,ny=(v-b)/length,(a-u)/length
            h=min(d,width*1.7)
            rings.append([(x+nx*width*f,y+ny*width*f,base+h*g) for f,g in
                          ((-1,.14),(-.7,.65),(-.08,1),(.62,.69),(1,.14))])
        for a,b in zip(rings,rings[1:]):
            for j,c in enumerate(colors):
                q=[a[j],b[j],b[j+1],a[j+1]]
                self.face(q,c)
                self.face([(x,y,-z) for x,y,z in reversed(q)],c)
            for j in (0,-1):
                q=[a[j],(a[j][0],a[j][1],-a[j][2]),(b[j][0],b[j][1],-b[j][2]),b[j]]
                self.face(q if j==0 else q[::-1],colors[1])
        for i in (0,-1):
            for a,b in zip(rings[i],rings[i][1:]):
                q=[a,b,(*b[:2],-b[2]),(*a[:2],-a[2])]
                self.face(q if i==0 else q[::-1],colors[1])

    def inset(self,p,d,c):
        self.ribbon(p,.038,[c+1,c,c-1,c],d)

    def jewel(self,x,y,w,h,d,c,trim=GOLD):
        self.plate([(x-w,y),(x,y+h),(x+w,y),(x,y-h)],d,trim+4,.24)
        self.ribbon([(x,y-h*.79,.012),(x,y,w*.72),(x,y+h*.79,.012)],
                    .26,[c+6,c+4,c+2,c+5],d+.012)

    def ring(self,x,y,r,w,d,c,n=16):
        outer=circle(x,y,r,n)
        inner=circle(x,y,r-w,n)
        for i in range(n):
            self.plate([outer[i-1],outer[i],inner[i],inner[i-1]],d,c,.12)

    def shaft(self,bottom,top,r,c,metal=GOLD):
        self.ribbon([(0,bottom,r),(0,top,r)],r,[4,3,1,2])
        for y in (bottom,top):
            self.bar(0,y,2.7*r,.44,r*1.34,metal+3)
            self.bar(0,y,2.84*r,.16,r*1.44,metal+5)
        for i in range(9):
            y=-1.63+i*.41
            self.plate([(-r,y),(r,y+.19),(r,y+.49),(-r,y+.3)],r+.04,2,.14)
        for y in (-1.88,1.96):
            self.bar(0,y,2.45*r,.22,r+.13,metal+4)
        if top>7:
            self.inset([(0,2.18,.014),(0,3,.085),(0,top-.32,.035)],r+.01,c+4)
            for y in (top-1.6,top-1.12,top-.81):
                self.bar(0,y,r*2.3,.14,r+.12,metal+4)
            self.ribbon([(0,bottom-1.89,.018),(0,bottom-.38,r*1.28),(0,bottom,r*.8)],r,[6,3,1,metal+4])
        else:
            self.jewel(0,bottom-.36,r*1.59,.88,r+.13,c,metal)

    def wings(self,points,d,colors,base=0):
        for s in (-1,1):
            self.ribbon([(s*x,y,w) for x,y,w in points],d,colors,base)

def skyfall(m):
    m.shaft(-2.42,3.2,.42,JADE)
    m.ribbon([(0,2.9,.83),(0,5.5,1.68),(0,7.1,1.37),(0,14.7,1.22),(0,16.9,1.48),(0,20.9,.014)],
             .47,[22,3,1,20])
    m.wings([(.34,4.5,.23),(.88,7,.31),(.75,14.4,.13),(.99,16.65,.12),(.1,20.2,.008)],.12,[14,12,10,13],.32)
    m.inset([(0,4,.02),(0,7.7,.36),(0,10,.09),(0,15.8,.07),(0,18.9,.009)],.49,20)
    for y in (9.6,12.6,15.6):
        m.jewel(0,y,.31,.77,.54,JADE)
    for offset in (0,1):
        m.wings([(.1,3.32,.5),(1.6,3.5+offset*.59,.59),(2.74-offset*.67,4.48+offset*.68,.38),
                 (3.35-offset*.88,6.43+offset*.94,.019)],.5,[14,12,9,13],.23)
    m.wings([(.51,3.62,.21),(1.92,2.92,.33),(2.64,2.03,.01)],.36,[21,19,17,13],.24)
    m.wings([(.19,3,.32),(.95,4.56,.51),(1.54,6.92,.02)],.3,[21,18,17,14],.61)
    m.jewel(0,3.96,.86,1.76,.99,JADE)

def tide(m):
    m.shaft(-9.2,11.6,.36,SEA)
    m.ribbon([(0,10.7,.45),(0,13,.86),(0,15.1,.59),(0,17.2,1.09),(0,19.5,.56),(0,22.47,.016)],
             .46,[30,28,25,29])
    m.inset([(0,12.6,.03),(0,16.97,.26),(0,21.1,.01)],.465,30)
    m.wings([(.18,11.1,.34),(1.26,12.34,.42),(2,13.8,.4),(2.17,15.46,.29),(1.82,17.49,.012)],.32,[14,27,25,29])
    m.wings([(1.87,13.41,.15),(2.54,14.34,.21),(2.99,15.74,.01)],.18,[22,20,25,14])
    m.wings([(.12,10.99,.18),(.8,11.93,.36),(1,13.22,.21),(.76,14.24,.01)],.31,[14,12,10,13],.2)
    m.jewel(0,12.62,.86,1.23,.65,JADE)
    for s in (1,-1):
        m.ribbon([(s*.35,10.95,.2),(s*1.04,9.98,.31),(s*1.24,8.68,.22),
                  (s*1.98,7.95,.18),(s*2.32,6+s*.8,.012)],.11,[22,20,18,27])
    m.ring(0,11,1.11,.14,.31,12)
    for i in range(3):
        z=4.9+1.19*i
        m.inset([(-.34,z,.02),(0,z+.47,.103),(.34,z+1,.02)],.38,13)
    for y in (-7.7,-7.26,-3.4,3.22):
        m.bar(0,y,.92,.17,.47,12)

def sun(m):
    m.shaft(-4.5,9.42,.49,FIRE)
    y=12
    for i in range(12):
        a=i*pi/6
        def polar(r,t,w):
            return r*cos(a+t),y+r*sin(a+t),w
        m.ribbon([polar(2,0,.47),polar(3.41,0,.68),polar(3.95,.058,.4),polar(5.08 if i%3==0 else 4.42,.18,.014)],
                 .77,[14,12,10,35])
    for s in (-1,1):
        m.bar(3.66*s,y,1.55,3.49,1.38,11,.24)
        m.bar(4.29*s,y,.67,3.94,1.55,12)
        m.bar(3.4*s,y,.41,2.97,1.45,34)
    m.plate(circle(0,y,3.04,12),1.46,9)
    m.ring(0,y,3.04,.36,1.66,13,12)
    m.ring(0,y,2.41,.39,1.69,35,12)
    for x,z in circle(0,y,2.66,12):
        m.plate(circle(x,z,.14,4),1.78,38)
    m.plate(circle(0,y,1.82,8),1.89,12)
    m.plate(circle(0,y,1.54,8),1.98,34)
    m.ribbon([(0,y-1.27,.012),(0,y-.39,.98),(0,y+.45,.61),(.24,y+1.45,.012)],.34,[38,37,35,36],2)
    m.jewel(0,y-.35,.37,.83,2.39,FIRE)

def core(m):
    m.shaft(-4.36,10.57,.52,FIRE,STEEL)
    m.bar(0,12.15,8.52,4.47,1.85,2)
    m.bar(0,12.15,5.43,4.97,1.96,3)
    for s in (-1,1):
        for x,w,h,d,c in ((4.4,1.31,5.1,2.18,3),(3.61,.45,4.59,2.01,35),(2.96,.85,5.41,2.25,2)):
            m.bar(s*x,12.15,w,h,d,c)
        for y in (10.65,12.15,13.65):
            m.bar(s*4.42,y,1.04,.39,2.24,1)
        for y in (10.3,14):
            m.plate(circle(s*2.96,y,.24,6),2.32,11)
        m.inset([(s*.75,11.86,.15),(s*1.76,12.53,.21),(s*1.59,13.2,.11),(s*2.52,14.43,.055)],2,36)
        m.inset([(s*1.25,11.72,.17),(s*1.9,10.83,.12),(s*1.64,9.8,.04)],2.01,35)
    m.plate(circle(0,12.15,1.85,8,pi/8),2.21,1)
    m.ring(0,12.15,1.6,.24,2.33,35,8)
    m.jewel(0,12.15,1.11,1.34,2.44,FIRE,STEEL)
    for sign in (-1,1):
        for z in (10.07,14.23):
            m.bar(4.35*sign,z,1.15,.21,2.22,11)
        for z in (11.36,12.94):
            m.plate(circle(4.35*sign,z,.23,6),2.31,4)
            m.plate(circle(4.35*sign,z,.115,6),2.36,34)
    m.bar(0,14.92,2.46,.78,1.22,3)
    for y in (8.86,8.33,7.8):
        m.bar(0,y,1.35,.23,.74,35)

def blood(m):
    m.shaft(-2.55,2.55,.33,BLOOD)
    arc=[(0,2.42,.54),(-.31,6.22,.79),(-.39,9.62,.9),(-.07,12.46,.97),
         (.64,15.13,1.07),(1.58,17.02,.9),(3.1,18.91,.49),(4.89,20.19,.009)]
    m.ribbon(arc,.33,[46,44,41,3])
    m.inset([(x+.14*w,y,w*.2) for x,y,w in arc],.345,44)
    for i in range(4):
        x,y=arc[i+1][:2]
        m.inset([(x-.49,y-.67,.008),(x-.19,y+.22,.09),(x+.32,y+.94,.008)],.39,46)
    m.inset([(x+.62*w,y,w*.055) for x,y,w in arc],.273,12)
    m.jewel(-.17,4.94,.32,.96,.45,BLOOD)
    for j in range(6):
        y=-1.51+j*.59
        m.inset([(-.26,y,.03),(0,y+.19,.084),(.26,y+.34,.03)],.38,43)
    m.ribbon([(-2.47,1.4,.01),(-1.54,2.33,.43),(0,2.91,.46),(1.73,3.42,.37),(2.38,4.55,.01)],
             .66,[13,11,9,44])
    m.ribbon([(.37,2.83,.37),(1.12,4,.42),(.98,5.34,.18),(1.32,6.79,.01)],.43,[13,3,1,44],.11)
    m.jewel(0,2.91,.74,1.18,.75,BLOOD)
    m.ring(0,-3.67,.67,.17,.26,12,10)
    for j in (0,1):
        m.ribbon([(-.39,-3.72,.14),(-1.5,-3.91,.24),(-2.62,-3.5+j*.47,.23),
                  (-3.6,-3.29+j*.7,.15),(-4.9+j*.76,-3.81+j*1.2,.012)],.11,[44,43,41,42])

def bone(m):
    m.shaft(-6.12,13.64,.43,JADE,BONE)
    for i in range(5):
        m.bar(0,3.24+i*.91,1.09,.42,.52,58+i%2)
    path=[(2.89,13.16,.016),(1.48,14.32,.64),(0,14.28,1.13),(-2.26,13.98,1.27),
          (-4.22,13.27,1.18),(-6.41,11.9,1.04),(-8.21,9.97,.84),(-9.51,7.84,.57),
          (-10.39,5.71,.32),(-10.84,3.55,.012)]
    m.ribbon(path,.44,[63,60,58,61])
    m.inset([(x,y,.18*w) for x,y,w in path],.45,18)
    for x,y in [(-1.84,14.4),(-3.12,14.11),(-4.42,13.6),(-5.74,12.84),(-7,11.68)]:
        m.ribbon([(x+.25,y-.44,.19),(x,y+.34,.39),(x+.29,y+1.59,.012)],.39,[63,60,57,59],.12)
    for j in range(5):
        y=9.38+.83*j
        m.wings([(.04,y-.39,.14),(.48+j*.08,y,.31),(.88+j*.17,y+.67,.022)],.38,[63,60,58,61],.18)
    m.plate([(-1.23,14.52),(-.87,15.52),(.58,15.59),(1.16,14.99),(.94,13.66),(.15,12.51),(-.74,12.89)],.84,60)
    for s in (-1,1):
        m.ribbon([(s*.32,13.49,.16),(s*.54,12.89,.22),(s*.42,11.71,.012)],.27,[63,60,57,61],.62)
        m.ribbon([(s*.15,14.01,.045),(s*.51,14.27,.29),(s*.89,14.6,.013)],.12,[17,19,21,17],.89)
    m.jewel(0,15.12,.39,.69,.95,JADE,BONE)
    m.wings([(.77,14.8,.34),(1.5,15.74,.39),(1.81,16.77,.2),(1.76,17.48,.01)],.52,[63,59,57,61])

def void(m):
    m.shaft(-8.84,11.7,.405,VOID,STEEL)
    m.ribbon([(0,10.8,.49),(0,14.3,.39),(0,16.17,1.1),(0,17.71,.58),(0,21.35,.014)],
             .41,[54,51,49,53])
    m.wings([(.2,11.26,.29),(1.49,12.22,.49),(2.78,13.7,.33)],.4,[6,3,1,52])
    m.wings([(1.89,9.23,.012),(3.16,11.15,.65),(3.72,13.64,.94),(3.41,15.65,.72),(2.68,17.3,.29),(1.88,18.54,.014)],
            .47,[54,50,2,52])
    m.wings([(3.21,11.17,.01),(3.75,13.48,.17),(3.37,15.61,.09),(2.75,17.02,.012)],.04,[53,52,51,53],.48)
    m.wings([(1.03,13.28,.01),(1.75,14.17,.38),(1.96,15.92,.012)],.25,[6,52,50,54])
    m.jewel(0,13,1.04,1.75,.64,VOID,STEEL)
    m.jewel(0,16.23,.33,.81,.45,VOID,STEEL)
    m.ring(0,13,1.5,.15,.45,51,8)
    for y in (3.6,6.4,9.2,-5.1):
        m.jewel(0,y,.5,1.14,.47,VOID,STEEL)

def frost(m):
    m.shaft(-2.05,2.64,.31,VOID,STEEL)
    m.ribbon([(0,2.56,.6),(0,4.99,1.07),(0,6.23,.73),(0,14.68,.65),(0,16.13,.83),(0,19.61,.011)],
             .35,[31,29,26,30])
    m.inset([(0,3.44,.1),(0,5.45,.45),(0,7.46,.12),(0,16.29,.068),(0,18.35,.008)],.355,50)
    for y in (7.42,8.51,9.6,15.45):
        m.jewel(0,y,.24,.57,.41,VOID,STEEL)
    for j in range(3):
        m.wings([(.18,2.62,.31),(.97+j*.16,3.08+j*.59,.37),(2.35-j*.34,3.14+j*.87,.28),
                 (3.57-j*.83,4.12+j*1.31,.012)],.45,[31,29,27,6])
    m.wings([(.18,2.8,.35),(1.27,2.28,.26),(2.27,1.19,.01)],.31,[54,51,49,6])
    m.jewel(0,3.48,.81,1.45,.66,VOID,STEEL)
    m.ring(0,3.48,1.25,.14,.51,5,8)

def build(i):
    mesh=Mesh()
    (skyfall,tide,sun,core,blood,bone,void,frost)[i](mesh)
    return mesh

def export(mesh,name):
    # 16x16 padded colour tiles stay isolated through the four vanilla mip levels.
    atlas=Image.new('RGB',(128,128))
    for k,col in enumerate(COLORS):
        x,y=k%8*16,k//8*16
        atlas.paste(col,(x,y,x+16,y+16))
    atlas.save(TEXTURE/'weapon_surfaces/boss_relic_metals.png')
    (SURFACE/'boss_relic_metals.mtl').write_text(
        'newmtl metal\nKa 0 0 0\nKd 1 1 1\nmap_Kd tnc:item/weapon_surfaces/boss_relic_metals\n',encoding='ascii')
    display=json.loads((MODEL/'cloudridge_jian.json').read_bytes())['display']
    verts={}
    faces=[]
    normals={}
    grip=(7, .5, 1.75)
    for points,c in mesh.faces:
        p=np.array([(x+grip[0],z+grip[1],y+grip[2]) for x,y,z in points])/16
        n=np.cross(p[1]-p[0],p[2]-p[0])
        assert np.linalg.norm(n)>1e-9
        n=tuple(np.round(n/np.linalg.norm(n),6))
        ni=normals.setdefault(n,len(normals)+1)
        vi=[verts.setdefault(tuple(np.round(v,6)),len(verts)+1) for v in p]
        faces.append('f '+' '.join(f'{v}/{4*c+j+1}/{ni}' for j,v in enumerate(vi)))
    lines=['mtllib boss_relic_metals.mtl','o '+name,'usemtl metal']
    lines+=['v %.6f %.6f %.6f'%v for v in verts]
    # Keep a nonzero tangent basis for shader packs while staying inside the tile.
    lines+=['vt %.6f %.6f'%((c%8+u)/8,(c//8+v)/8) for c in range(64)
            for u,v in ((.3,.3),(.7,.3),(.7,.7),(.3,.7))]
    lines+=['vn %.6f %.6f %.6f'%n for n in normals]
    (SURFACE/f'{name}.obj').write_text('\n'.join(lines+faces)+'\n',encoding='ascii')
    x,_,z=np.array(list(verts)).T*16
    size=14/max(np.ptp(x),np.ptp(z))
    center=[(8-(a.max()+a.min())*.5)*size for a in (x,z)]
    for slot in ('gui','fixed'):
        display[slot]={'rotation':[-90,0,0],'scale':[round(size,5)]*3,'translation':[round(t,4) for t in center]+[0]}
    display['ground']={'rotation':[-90,0,0],'scale':[round(size*.65,5)]*3,'translation':[round(center[0]*.65,4),round(4.5+center[1]*.65,4),0]}
    mat='tnc:item/weapon_surfaces/boss_relic_metals'
    # Use the farthest actual mesh point for the blade trail, including curved blades.
    tip=max(verts,key=lambda v: sum((16*p-g)**2 for p,g in zip(v,grip)))
    data={'loader':'forge:obj','model':f'tnc:models/item/weapon_surfaces/{name}.obj',
          'automatic_culling':False,'emissive_ambient':False,'flip_v':False,
          'tnc_grip':grip,'tnc_blade_tip':[round(float(p)*16,4) for p in tip],
          'textures':{'0':mat,'particle':mat},'display':display}
    (MODEL/f'{name}.json').write_text(json.dumps(data,indent=2)+'\n',encoding='ascii')

def render(mesh,box,angle,tilt,icon=False):
    """Orthographic depth-buffer render of the exported triangle/quad topology."""
    a,b=radians(angle),radians(tilt)
    transform=np.array([[cos(a),sin(a),0],[sin(a),-cos(a),0],[0,0,1]]) @ np.array(
        [[cos(b),0,sin(b)],[0,1,0],[-sin(b),0,cos(b)]])
    pts=np.array([p for f,_ in mesh.faces for p in f])
    if icon:
        pts[:,0]*=1.5
        # Foreshorten the shaft for an identifiable head in a single inventory cell.
        pts[:,1]-=np.clip(pts[:,1]-2.4,0,7)*.33
        pts[:,1]-=np.minimum(0,pts[:,1]+1.75)*.45
    pts=pts@transform.T
    pts[:,:2]-=(pts[:,:2].min(0)+pts[:,:2].max(0))*.5
    pts*=min((np.array(box)-3)/np.ptp(pts[:,:2],axis=0))
    pts[:,:2]+=np.array(box)*.5
    w,h=box
    depth=np.full((h,w),-np.inf)
    pixels=np.zeros((h,w,4),dtype=np.uint8)
    pos=0
    for f,c in mesh.faces:
        q=pts[pos:pos+len(f)]
        pos+=len(f)
        n=np.cross(q[1]-q[0],q[2]-q[0])
        if n[2]<=0: continue
        n/=np.linalg.norm(n)
        light=max(0,np.dot(n,[-.43,-.59,.68]))
        shade=.75+.4*light+.22*light**9
        rgb=np.clip(np.array(COLORS[c])*shade*(1.16 if icon else 1),0,255)
        for j in range(1,len(q)-1):
            tri=q[[0,j,j+1]]
            x0,y0=np.floor(tri[:,:2].min(0)).astype(int)
            x1,y1=np.ceil(tri[:,:2].max(0)).astype(int)
            A,B,C=tri
            u,v=B-A,C-A
            det=u[0]*v[1]-u[1]*v[0]
            if det<=1e-8:continue
            Y,X=np.ogrid[y0:y1,x0:x1]
            X=X+.5-A[0]
            Y=Y+.5-A[1]
            s=(X*v[1]-Y*v[0])/det
            t=(Y*u[0]-X*u[1])/det
            z=A[2]+s*u[2]+t*v[2]
            current=depth[y0:y1,x0:x1]
            mask=(s>=0)&(t>=0)&(s+t<=1)&(z>current)
            current[mask]=z[mask]
            pixels[y0:y1,x0:x1][mask]=[*rgb,255]
    return Image.fromarray(pixels)

def portrait(name):
    from generate_warrior_arsenal_icons import icon
    return icon(name,5)

def load_obj(name):
    data=json.loads((MODEL/f'{name}.json').read_bytes())
    obj=ASSET/data['model'].split(':')[1]
    atlas=Image.open(TEXTURE/'weapon_surfaces/boss_relic_metals.png')
    vertices,uv,normals=[],[],[]
    mesh=Mesh()
    for line in obj.read_text().splitlines():
        k,*rest=line.split()
        if k=='v':
            x,d,y=np.array(rest,float)*16-data['tnc_grip']
            vertices.append((x,y,d))
        elif k=='vt':
            u,v=map(float,rest)
            uv.append(COLORS.index(atlas.getpixel((int(u*128),int(v*128)))))
        elif k=='vn':
            normals.append(np.array(rest,float))
        elif k=='f':
            indices=[list(map(int,s.split('/'))) for s in rest]
            p=[vertices[j-1] for j,_,_ in indices]
            assert len(p) in (3,4) and len(set(p))==len(p)
            n=normals[indices[0][2]-1]
            a,b,c=np.array(p)[:3,[0,2,1]]
            assert abs(np.linalg.norm(n)-1)<1e-5 and np.dot(np.cross(b-a,c-a),n)>0
            mesh.face(p,uv[indices[0][1]-1])
    return mesh

def preview():
    names=json.loads((ASSET/'lang/zh_cn.json').read_bytes())
    board=Image.new('RGB',(1440,1030),'#0d121d')
    d=ImageDraw.Draw(board)
    def text(x,y,msg,size,color,bold=False):
        f=ImageFont.truetype('msyhbd.ttc' if bold else 'msyh.ttc',size)
        d.text((x,y),msg,font=f,fill=color,anchor='lm')
    text(46,47,'首领遗兵',35,'#f1e6cb',True)
    text(236,53,'T 5     /     兵 器 谱',17,'#ba9e70')
    text(1120,52,'模型正投影     ·     背包图标',18,'#a0afbd')
    for i,name in enumerate(IDS):
        mesh=load_obj(name)
        x,y=40+i%4*343,95+i//4*461
        tint=np.array(COLORS[ACCENTS[i]+4])
        Y,X=np.ogrid[:444,:329]
        radius=((Y-176)/201)**2+((X-164)/168)**2
        card=np.array([19,25,37])+np.exp(-radius[:,:,None]*1.4)*(tint*.092+9)
        board.paste(Image.fromarray(card.astype(np.uint8)),(x,y))
        d.line((x,y,x+328,y),fill=tuple((tint*.64).astype(int)),width=2)
        text(x+18,y+26,'0'+str(i+1),16,'#aab6c2')
        body=render(mesh,(900,1035),[29,34,22,24,14,47,27,30][i],-21 if i in (2,3) else -13)
        body=body.resize((300,345),Image.Resampling.LANCZOS)
        board.paste((4,7,12),(x+21,y+22,x+321,y+367),body.getchannel('A').filter(ImageFilter.GaussianBlur(7)))
        board.paste(body,(x+15,y+14),body)
        d.line((x+16,y+362,x+313,y+362),fill='#37404c')
        icon=Image.open(TEXTURE/'arsenal_icons'/f'{name}.png').resize((64,64),Image.Resampling.NEAREST)
        board.paste(icon,(x+249,y+370),icon)
        text(x+18,y+389,names['item.tnc.'+name],22,'#e6e9ee',True)
        boss=('末影龙','利维坦','伊格尼斯','下界合金巨兽','马勒迪克图斯','远古残骸','末影守卫','凋灵')[i]
        text(x+19,y+419,('祝福' if i<4 else '诅咒')+'    /    '+boss,15,'#b9cbdc' if i<4 else '#dca5b1')
    board.save(ROOT/'docs/previews/boss-relic-weapons.png')

if __name__=='__main__':
    for i,name in enumerate(IDS):
        export(build(i),name)
        portrait(name).save(TEXTURE/'arsenal_icons'/f'{name}.png')
    preview()
