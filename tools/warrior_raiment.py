"""Build original TN-C wearable geometry, its UV atlases, sprites and the fitting-room proof."""
from pathlib import Path
import json, math, os
import warrior_elemental_raiment as elemental
from PIL import Image, ImageDraw, ImageFont

ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/tnc'
OUT=ROOT/'docs/previews'
# Fabric, lacquer, edge metal, sash, highlights.
LOOKS={
'jade':('青衿短打','踏草履','踏风','249682 15434c e2be76 9e3530 b5f8df',0),
'ember':('赤缨铁衣','镇石靴','铁壁','92453a 303345 d6a457 d33627 ffe499',0),
'goose':('雁翎札甲','逐雁靴','穿云','496491 1e334a eab564 9b502d e2edff',0),
'tide':('玄鳞战袍','渡云靴','回潮','14506d 12273d 47c3ba 3d83a1 94ffff',0),
'sun':('白帝明光铠','定岳战靴','断岳','e8ddbf 3e465c e9ad40 ad2b23 fff6be',0),
'frost':('霜牙猎衣','冰脊猎靴','凝霜','7896b3 303e56 d8ebff 304786 63eeff',4),
'abyss':('渊海龙衣','惊涛长靴','潮汐','2d7286 172549 64e1c5 614f9b bdffe8',5),
'forge':('焚狱重铠','熔心铁履','熔锋','713b36 35232e ff9933 d43e15 fff08a',5),
'eclipse':('蚀月冥衣','断誓影靴','背水','673956 251f39 cc8aa4 9e1949 ff5f81',5)}
LOOKS.update({
'ironheart':('玄铁卫甲','沉铁战靴','铁壁','4d5361 252a34 b3c0cf 525c6e e7f2ff',0),
'ranger':('赤羽轻铠','猎风短靴','迅猎','8b4034 332832 f0a15b 6e2730 ffe4b4',0),
'duelist':('流云武服','踏月战靴','迅斩','496b86 20253a b9dcff 394967 f0f7ff',0)})
BASE_LOOKS=tuple(LOOKS)
LOOKS.update(elemental.ELEMENTS)
RIM=['','9caaba','76ce94','5fc8ff','c486ff','ffc75e','fc6573']
def col(s): return tuple(bytes.fromhex(s))
def shade(c,f): return tuple(min(255,max(0,round(v*f))) for v in c[:3])
def pal(k,t):
    a,b,g,s,h=map(col,LOOKS[k][3].split())
    return shade(a,.75+.05*t),b,shade(g,.58+.085*t),s,h
def save(path,im):
    path.parent.mkdir(parents=True,exist_ok=True)
    im.save(path,optimize=True)
def write(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,separators=(',',':'))+'\n',encoding='utf8',newline='\n')
def frame(t):
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);g=col(RIM[t])
    for u,v in [(1,1),(1,-1),(-1,1),(-1,-1)]:
        def q(x,y):return (x if u>0 else 31-x,y if v>0 else 31-y)
        for i in range(3,16):
            for x,y in ((1,i),(i,1)):
                d.point(q(x,y),shade(g,.85 if i<=6 else .38))
                if i<=7:d.point(q(x-1 if x==1 else x,y-1 if y==1 else y),shade(g,.29))
        for x,y in [(2,2),(3,2),(2,3),(3,3),(4,2),(2,4)]:
            d.point(q(x,y),shade(g,1.5 if x+y==4 else .88))
        if t==6:d.line([q(6,3),q(8,2),q(10,3)],fill='#ffd279')
    for i in range(min(t,5)): d.rectangle((16-(min(t,5)-1)*2+i*4-1,29,16-(min(t,5)-1)*2+i*4+1,30),fill=shade(g,1.4))
    return im
def icon(k,t,boots):
    a,b,g,s,h=pal(k,t); ink=shade(b,.41)
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    def poly(c,*xy):d.polygon(xy,fill=c,outline=ink)
    def line(c,*xy):d.line(xy,fill=c)
    if boots:
        for x,y in [(13,5),(5,9)]:
            def pts(*p):return [(x+i,y+j) for i,j in p]
            poly(b,*pts((3,0),(13,0),(12,10),(13,14),(13,17),(0,17),(0,14),(5,11)))
            poly(a,*pts((4,1),(12,1),(10,11),(6,10)))
            line(h,*pts((5,2),(6,8)));line(g,*pts((10,3),(9,9),(6,12),(2,14)))
            poly(g,*pts((2,0),(13,0),(13,3),(8,5),(3,3)))
            line(h,*pts((3,1),(10,1)));line(s,*pts((5,8),(10,10)))
            line(g,*pts((1,15),(7,15),(8,14),(11,14)))
            if t>2:line(h,*pts((4,6),(7,7),(10,5)))
            if k in ('goose','jade','eclipse','abyss') and t>=4:line(h,*pts((9,3),(13,1),(14,-2)))
    else:
        poly(a,(8,7),(12,5),(19,5),(24,7),(22,16),(25,25),(18,27),(16,23),(13,27),(7,25),(10,16))
        poly(b,(12,6),(19,6),(17,12),(14,10))
        for flip in [0,1]:
            def pts(*p):return [(31-i if flip else i,j) for i,j in p]
            poly(b,*pts((7,9),(10,11),(8,20),(4,19)))
            poly(a,*pts((5,9),(11,6),(12,12),(8,14),(3,13)))
            line(g,*pts((4,12),(8,12),(11,10)));line(h,*pts((5,9),(10,7)))
            line(s,*pts((5,17),(8,18)));line(g,*pts((5,19),(7,19)))
            for j in range(1+t//2): line(shade(g,.8),*pts((10,20+2*j),(13,21+2*j)))
            line(g,*pts((9,24),(13,25),(15,19)))
            if k in ('ember','forge','sun','frost','abyss') or t>=4:
                poly(g,*pts((4,6),(7,8),(11,7),(9,10),(5,10)))
                line(h,*pts((4,5),(6,8),(9,8)))
            if k in ('eclipse','goose','abyss'):line(h,*pts((4,14),(6,15),(9,14)))
        line(g,(11,6),(18,14));line(h,(20,6),(12,15))
        d.rectangle((10,15,21,17),s);line(g,(10,17),(21,17))
        poly(g,(15,13),(18,16),(15,19),(12,16));d.point((15,15),h)
        if t>=3:line(s,(18,18),(20,22),(24,24));line(g,(13,10),(15,12),(18,10))
        if t>=4:line(h,(12,5),(9,4),(8,5));line(h,(19,5),(22,4),(23,5))
    if k in elemental.ELEMENTS:elemental.sprite(k,boots,d,(a,b,g,s,h))
    return im

# UVs in model units. Paint at 3 physical texels per unit so small bevels survive mipmaps.
def build(k,t):
    parts=[]; uv={};x=y=row=0; S=3
    special=k in elemental.ELEMENTS
    atlas_height=160
    atlas=Image.new('RGBA',(128*S,atlas_height*S))
    glow=Image.new('RGBA',atlas.size) if special else None
    def bone(name,parent='root',pivot=(0,0,0),rot=(0,0,0)):
        item=dict(name=name,parent=parent['name'] if isinstance(parent,dict) else parent,pivot=pivot,rotation=rot,boxes=[])
        parts.append(item)
        return item
    def box(parent,pos,size,mat,pad=0,style=k):
        nonlocal x,y,row
        w,h,z=size; key=(style,mat,size)
        if key not in uv:
            width=2*(w+z);height=h+z
            if x+width>128:x=0;y+=row+1;row=0
            assert y+height<=atlas_height,(k,x,y,key)
            uv[key]=[x,y]
            a,b,g,s,l=pal(style,t if style==k else 4)
            color={'cloth':a,'plate':b,'mail':a,'cuff':b,'sash':s,'hem':a,'gold':g,'light':l,'boot':b,'front':a,'jewel':l,'pelt':l,'sole':shade(b,.55),'cord':s,'plain':(51,42,43)}[mat]
            for fx,fy,fw,fh,lum in [(z,0,w,z,1.2),(z+w,0,w,z,.64),(0,z,z,h,.78),(z,z,w,h,1),(z+w,z,z,h,.88),(2*z+w,z,w,h,.86)]:
                W,H=fw*S,fh*S
                for j in range(H):
                    for i in range(W):
                        m=min(i,W-1-i);n=min(j,H-1-j)
                        f=lum*(.96+.04*((i*19+j*7)%5)/4+.14*(1-j/H))
                        C=color
                        lit=mat in ('light','jewel')
                        if m==0:f*=.73
                        if j==0:f*=1.26
                        if j==H-1:f*=.63
                        if mat in ('cloth','hem','front'):f*=.87+.16*((i+1)%6)/5
                        if mat in ('mail','plate','boot','cuff'):
                            if mat=='mail':
                                u=(i+(j//4%2)*3)%6
                                if (j+abs(3-u)//2)%4==0:C=b;f*=.73
                                if u==2 and j%4==2:f*=1.34
                            if n==1 or (m==1 and t>=3):C=g
                            if m==3 and n==3 and t>=2:C=l
                            if j==H//2 and mat=='cuff':C=s
                        if mat=='hem' and (m<2 or n==1 or j==H-4 and t>=3):C=g
                        if mat=='hem' and w==8 and fw==8 and fx==2*z+w:
                            # Insignia on the back of the mantle. The hem is still visible while riding.
                            X=abs(i-(W-1)*.5);Y=j-H*.37
                            glyph={'goose': abs(Y-X*.8+4)<1.3 or abs(Y-X*.8+9)<1.2,
                              'eclipse': (X*X+Y*Y<68 and (i-W*.5+3)**2+(Y+2)**2>54),
                              'sun': abs(math.hypot(X,Y)-6)<1.2 or abs(X+.7*abs(Y)-3)<1.1,
                              'frost': X<1 or abs(X-abs(Y)*1.5)<1.15 or abs(X+abs(Y)-8)<.9,
                              'forge': X+abs(Y)<7 and X+abs(Y)>3 or abs(X-4)<1 and Y>3,
                              'tide': abs(Y-2.6*math.sin(i*.35))<1.3 or abs(Y-5-2.6*math.sin(i*.35))<1.1}
                            if X<9 and abs(Y)<10:
                                if special and elemental.insignia(k,i-(W-1)*.5,Y): C=l;lit=True
                                elif glyph.get(k,False): C=l if X<2 else g
                        if mat=='pelt': f*=.7+.4*((i//2*73+j//3)%5)/4
                        if mat=='front' and j<H*.63:
                            if abs(i-j*.78-2)<1.7 or abs(W-3-i-j*.78)<1.7:C=g
                            if abs(W-3-i-j*.78)<.65:C=l
                        if mat=='gold' and j==1:C=l
                        if mat=='sash' and n==0:C=g
                        if mat=='jewel' and m+n<2:C=g
                        texel=((x+fx)*S+i,(y+fy)*S+j)
                        atlas.putpixel(texel,shade(C,f)+(255,))
                        if special and lit and style==k:glow.putpixel(texel,shade(l,.74)+(255,))
            x+=width+1;row=max(row,height)
        assert len(pos)==len(size)==3 and len(uv[key])==2
        parent['boxes'].append(dict(position=pos,size=size,uv=uv[key],inflate=pad))
    bone('head');bone('hat')
    body=bone('body');heavy=k in ('forge','ember','sun','frost','fire','earth','lightning','light','ironheart')
    box(body,(-4,0,-2),(8,12,4),'front',.26)
    box(body,(-4,8,-2),(8,2,4),'sash',.49)
    box(body,(-1,8,-3),(2,2,1),'gold',.11)
    box(body,(-.5,8.5,-3.25),(1,1,1),'jewel',.07)
    box(body,(-4,-.35,-2),(8,1,4),'pelt' if k=='frost' else 'cord',.41)
    if k not in ('jade','eclipse'):
        box(body,(-4,4,-2),(8,4,4),'mail',.36)
    if special or heavy or k in ('abyss','eclipse'):
        box(body,(-2,2,-3),(4,4,1),'plate',.07)
        gem=bone('breast_knot','body',(0,4,-3.3),(0,0,.785))
        box(gem,(-1,-1,-.45),(2,2,1),'jewel',.1)
    if k in ('goose','tide','eclipse','jade'):
        belt=bone('bandolier','body',(0,4,-2.65),(0,0,.77 if k in ('jade','goose') else -.77))
        box(belt,(-.5,-5,-.35),(1,10,1),'gold' if k in ('goose','tide') else 'sash')
    cape_len={'goose':12,'eclipse':18,'sun':15,'frost':13,'forge':10,'tide':17}.get(k)
    if special:cape_len=elemental.CAPE[k]
    if cape_len:
        cape=bone('cape','body',(0,0,2.78),(.12,0,0))
        box(cape,(-4,0,0),(8,cape_len,1),'hem',.03)
        if k in ('eclipse','tide','goose'):
            for sig in (-1,1):
                tail=bone('vane_'+str(sig),'cape',(2.9*sig,cape_len-1,.35),(0,0,-sig*.22))
                box(tail,(-1,0,0),(2,3,1),'cord')
        if k in ('sun','frost','forge'):
            box(cape,(-4,0,.3),(8,2,1),'pelt' if k=='frost' else 'cuff',.06)
    if special:elemental.mantle(k,bone,box)
    for sign,side in [(-1,'right'),(1,'left')]:
        arm=bone(side+'_arm','root',(5*sign,2,0))
        cx=sign
        box(arm,(cx-2,-2,-2),(4,11,4),'cloth',.25)
        box(arm,(cx-2,5,-2),(4,4,4),'cuff',.42)
        box(arm,(cx-2,8,-2),(4,1,4),'gold',.48)
        blades=3 if heavy else 2 if k in ('goose','abyss','tide') else 1
        if k in ('goose','jade','eclipse') and sign==1:blades=1
        if special:blades=elemental.LAYERS[k]
        for i in range(blades):
            joint=bone('pauldron_'+side+str(i),arm,(cx+sign*(.18+i*.34),-1.9+i*1.38,0),(0,0,-sign*(.11+i*.045)))
            box(joint,(-2,-.5,-2),(4,2,4),'pelt' if k=='frost' else 'plate' if heavy else 'mail',.52-i*.07)
        if k in ('forge','abyss','eclipse','sun','frost'):
            fin=bone('crest_'+side,arm,(3.15*sign,-1.45,0),(0,0,sign*(.37 if heavy else .71)))
            box(fin,(-.5,-3,-1),(1,4,2),'gold',.12)
            box(fin,(-.5,-4,-.5),(1,2,1),'light',.06)
        if special:elemental.shoulder(k,arm,side,sign,bone,box)
        leg=bone(side+'_leg','root',(1.9*sign,12,0))
        box(leg,(-2,0,-2),(4,11,4),'cloth',.14)
        length=elemental.HEM[k] if special else {'jade':4,'ember':5,'goose':5,'tide':8,'sun':7,'eclipse':8,'frost':6,'forge':5,'abyss':7,'ironheart':6,'ranger':5,'duelist':6}[k]
        # A split cuirass follows each thigh, with separate panels that yield when sitting.
        for face in ['front','back','side']:
            pivot=(2.13*sign,10,-2.78 if face=='front' else 2.78) if face!='side' else (4.45*sign,10,0)
            part=bone(face+'_'+side,'body',pivot,(-.1 if face=='front' else .15 if face=='back' else 0,0,-sign*(.15 if face=='side' else .04)))
            box(part,(-2,0,-.5) if face!='side' else (-.5,0,-2),(4,length,1) if face!='side' else (1,length+1,4),'hem' if not heavy or face=='front' else 'mail',.03)
        if sign==-1:
            tie=bone('sword_tie','body',(-2.9,9,-3.32),(-.15,0,.19))
            box(tie,(-.5,0,-.25),(1,length+2,1),'sash')
        plain=bone('boot_plain',leg['name'])
        box(plain,(-2,8,-2),(4,4,4),'plain',.2)
        for style in LOOKS:
            boot=bone('boot_'+style,leg['name'])
            box(boot,(-2,6,-2),(4,5,4),'boot',.25,style)
            box(boot,(-2,6,-2),(4,1,4),'pelt' if style=='frost' else 'gold',.39,style)
            box(boot,(-2,10,-3),(4,2,5),'sole',.14,style)
            box(boot,(-1,7,-2.7),(2,3,1),'mail',.11,style)
            if style in ('goose','jade','eclipse'):
                box(boot,(1.8*sign-.5,5,0),(1,4,1),'cord',.05,style)
            if style in ('forge','sun','ember','abyss'):box(boot,(-2,10,-3),(4,1,2),'gold',.22,style)
            if style in elemental.ELEMENTS:
                box(boot,(-.5,7.35,-3.07),(1,1,1),'jewel',-.02,style)
                if style in ('wind','light','water','dark'):
                    box(boot,(sign*2.15-.5,4,.1),(1,5,1),'cord',-.08,style)
                else:
                    box(boot,(-2,10,-3),(4,1,2),'gold',.22,style)
    return dict(parts=parts,texture_width=128,texture_height=atlas_height),atlas,glow

def generate():
    for i in range(1,7): save(A/f'textures/item/gear/raiment_frame_{i}.png',frame(i))
    # Keep all original item textures, identities and attributes. The second sprite adds a shared rim.
    for style in ('astral','bastion','runic','wanderer','divine'):
        for typ in ('hat','outfit'):
            for file in (A/'models/item').glob(f'{style}_{typ}_?.json'):
                model=json.loads(file.read_text('utf8'))
                n=int(file.stem[-1])
                assert model['textures']['layer0']=='tnc:item/gear/'+file.stem
                model['textures']['layer1']=f'tnc:item/gear/raiment_frame_{n}'
                file.write_text(json.dumps(model,indent=2)+'\n',encoding='utf8',newline='\n')
    generate_warriors()

def generate_warriors():
    for k,info in LOOKS.items():
        for t in ([5] if k in elemental.ELEMENTS else ([info[-1]] if info[-1] else range(1,6))):
            geom,tex,glow=build(k,t)
            if glow is not None:save(A/f'textures/models/armor/warrior_{k}_glow.png',glow)
            write(A/f'models/armor/warrior_{k}.json',geom)
            save(A/f'textures/models/armor/warrior_{k}_coat_{t}.png',tex)
            for kind in ('coat','boots'):
                name=f'warrior_{k}_{kind}_{t}'
                save(A/f'textures/item/gear/{name}.png',icon(k,t,kind=='boots'))
                write(A/f'models/item/{name}.json',{'parent':'minecraft:item/generated',
                    'textures':{'layer0':'tnc:item/gear/'+name,'layer1':'tnc:item/gear/raiment_frame_'+str(6 if info[-1] and k in BASE_LOOKS else t)}})

def wearer(k,t,az=-.44,zoom=5.7):
    # Orthographic z-buffer proof. Reads the exact atlas, box UVs, parent pivots and rotations.
    import numpy as np
    cs,sn=math.cos,math.sin
    def rotation(x,y,z):
        return np.array([[cs(z),-sn(z),0],[sn(z),cs(z),0],[0,0,1.]])@np.array([[cs(y),0,sn(y)],[0,1.,0],[-sn(y),0,cs(y)]])@np.array([[1.,0,0],[0,cs(x),-sn(x)],[0,sn(x),cs(x)]])
    tex=np.asarray(Image.open(A/f'textures/models/armor/warrior_{k}_coat_{t}.png'))
    model=json.loads((A/f'models/armor/warrior_{k}.json').read_text('utf8'))
    mag=zoom*2;W,H=int(28*mag),int(37*mag)
    rgba=np.zeros((H,W,4),dtype=np.uint8); depth=np.full((H,W),np.inf)
    view=rotation(-.13,0,0)@rotation(0,az,0)
    def quad(o,u,v,c,light):
        dx,dy=u[0]*v[1],u[1]*v[0];det=dx-dy
        if abs(det)<.01:return
        points=np.array([o,o+u,o+v,o+u+v])
        a,b=np.maximum(points[:,:2].min(0).astype(int),0)
        e,f=np.minimum(points[:,:2].max(0).astype(int)+1,(W,H))
        if a>=e or b>=f:return
        Y,X=np.mgrid[b:f,a:e]+.5
        X-=o[0];Y-=o[1];U=(X*v[1]-Y*v[0])/det;V=(Y*u[0]-X*u[1])/det
        z=o[2]+U*u[2]+V*v[2]; db=depth[b:f,a:e]
        hit=(U>=0)&(U<1)&(V>=0)&(V<1)&(z<db)
        if not hit.any():return
        db[hit]=z[hit]
        if isinstance(c,str):pixels=np.array([*col(c),255])
        else:
            xx,yy,ww,hh=c
            pixels=tex[((yy+hh*V[hit])*3).astype(int),((xx+ww*U[hit])*3).astype(int)]
        rgba[b:f,a:e][hit]=np.clip(pixels*np.array([light,light,light,1]),0,255).astype(np.uint8)
    def cuboid(tr,offset,box):
        R=view@tr
        inflate=box.get('inflate',0)
        w,h,d=box['size'];u,v=box.get('uv',(0,0))
        o=mag*(view@(offset+tr@(np.array(box['position'])-inflate)-[0,7,0]))+[W/2,H/2,0]
        x,y,z=(mag*R*(np.array([w,h,d])+2*inflate)).T
        for p,a,b,uv,norm in [(o,x,y,(u+d,v+d,w,h),-R[:,2]),(o+z+x,-x,y,(u+2*d+w,v+d,w,h),R[:,2]),
            (o+z,-z,y,(u,v+d,d,h),-R[:,0]),(o+x,z,y,(u+d+w,v+d,d,h),R[:,0]),
            (o+z,x,-z,(u+d,v,w,d),-R[:,1]),(o+y,x,z,(u+d+w,v,w,d),R[:,1])]:
            if norm[2]<-.001:quad(p,a,b,box.get('color',uv),.76+.33*max(0,norm@[-.44,-.62,-.64]))
    bones={'root':(np.eye(3),np.zeros(3))}
    for part in model['parts']:
        name=part['name'];parent=part['parent']
        if name.startswith('boot_') and name!='boot_'+k:continue
        R,o=bones[parent];shift=o+R@part['pivot'];r=R@rotation(*part['rotation'])
        if name.endswith('_arm'):r=r@rotation(0,0,(.09 if name=='right_arm' else -.09))
        if name.endswith('_leg'):r=r@rotation(.09 if name=='left_leg' else -.09,0,0)
        bones[name]=(r,shift)
        for box in part['boxes']:cuboid(r,shift,box)
        if name.endswith('_arm'):cuboid(r,shift,dict(position=(-3 if name=='right_arm' else -1,8,-2),size=(4,2,4),color='b68160'))
    for pos,size,color in [((-4,-8,-4),(8,8,8),'b98060'),((-4.15,-8.2,-4.15),(8.3,2.4,8.3),'22222c'),
        ((-4,-7,2.2),(8,7,2),'292535'),((-4.1,-6,-4.12),(1.4,4,8),'2e2830'),((2.6,-6,-4.12),(1.4,3,8),'282330'),
        ((-2.8,-3.85,-4.05),(1.45,.72,.2),'35272b'),((1.35,-3.85,-4.05),(1.45,.72,.2),'35272b'),
        ((-1.8,-9.6,-.3),(3.6,2,3.4),'302d35'),((-2,-8.9,-.5),(4,.7,3.8),'c89151'),
        ((-3.4,-6.2,-4.2),(6.8,.68,.6),LOOKS[k][3].split()[3])]:
        cuboid(np.eye(3),np.zeros(3),dict(position=pos,size=size,color=color))
    return Image.fromarray(rgba).resize((W//2,H//2),Image.Resampling.LANCZOS)

def preview():
    OUT.mkdir(exist_ok=True)
    img=Image.new('RGB',(1290,1126),'#10151e');d=ImageDraw.Draw(img)
    def label(pos,s,n,color='#f4e6c9',bold=False):
        font=ImageFont.truetype(os.getenv('TNC_CJK_BOLD' if bold else 'TNC_CJK','C:/Windows/Fonts/msyh'+('bd' if bold else '')+'.ttc'),n)
        d.text(pos,s,font=font,fill=color)
    label((42,24),'石砧协会    /    战士衣甲图录',32,bold=True)
    label((43,79),'五系锻造   T1 — T5      ·      四系首领限定      /      同系衣靴成套，持相合兵器触发联动',18,'#abb9cc')
    for i,(k,(coat,boot,art,colors,drop)) in enumerate((n,LOOKS[n]) for n in BASE_LOOKS):
        x=36+(i%3)*410;y=131+(i//3)*319;t=drop or 5
        accent=shade(col(colors.split()[2]),1.13)
        d.rounded_rectangle((x,y,x+398,y+306),10,fill='#1b2431')
        d.line((x+16,y+55,x+380,y+55),fill='#344050')
        label((x+17,y+10),coat,23,bold=True)
        label((x+232,y+16),('首领限定  T'+str(t)) if drop else '铁匠锻造  T1–5',16,accent)
        for z,az,scale in [(11,-.46,5.45),(162,2.64,4.34)]:
            a=wearer(k,t,az,scale);cx=x+z+a.width//2
            d.ellipse((cx-51,y+241,cx+51,y+256),fill='#121924')
            img.paste(a,(x+z,y+260-a.height),a)
        for j in range(2):
            u=icon(k,t,j);u.alpha_composite(frame(6 if drop else t));u=u.resize((68,68),Image.Resampling.NEAREST)
            img.paste(u,(x+307,y+82+80*j),u)
        label((x+18,y+264),boot+'   /   '+art,18,accent,True)
        label((x+303,y+268),'衣  ·  靴',15,'#b0bfd0')
    label((40,1094),'TN-C     /     穿戴模型与物品贴图离线预览     ·     锻造系列展示五阶造型',15,'#778ba3')
    img.save(OUT/'warrior-raiment.png',optimize=True)
def elemental_preview():
    OUT.mkdir(exist_ok=True)
    sheet=Image.new('RGB',(1600,1048),'#10151f')
    d=ImageDraw.Draw(sheet)
    def label(x,y,txt,size,fill='#f4ebd9',bold=False):
        font=ImageFont.truetype(os.getenv('TNC_CJK_BOLD' if bold else 'TNC_CJK','C:/Windows/Fonts/msyh'+('bd' if bold else '')+'.ttc'),size)
        d.text((x,y),txt,font=font,fill=fill)
    label(43,27,'七曜战衣',37,bold=True)
    label(246,43,'石砧协会    /    T5    终局锻造',19,'#d4b885')
    label(1021,40,'同系衣靴成套，兵器命中附加 20% 对应元素伤害',20,'#bcc8d7')
    d.line((43,94,1558,94),fill='#4b4c53')
    for i,(k,(coat,boots,art,colors,t)) in enumerate(elemental.ELEMENTS.items()):
        x=40+i%4*384
        y=118+i//4*442
        a,b,g,s,h=pal(k,t)
        accent=tuple(int(v*.68+w*.32) for v,w in zip(g,h))
        def tint(w):return tuple(round(base*(1-w)+v*w) for base,v in zip((25,32,45),a))
        d.rounded_rectangle((x,y,x+368,y+422),9,fill=tint(.065))
        d.line((x+18,y+61,x+350,y+61),fill=tint(.29))
        d.rounded_rectangle((x+18,y+15,x+52,y+49),5,fill=tint(.36),outline=accent)
        label(x+24,y+17,elemental.LABELS[i],20,accent,True)
        label(x+65,y+12,coat,25,bold=True)
        label(x+309,y+20,'T5',17,accent,True)
        for j in range(2):
            cx=x+(105 if not j else 275)
            cy=y+198+(12 if j else 0)
            radius=77 if not j else 59
            for r in [radius,radius-5]:
                d.ellipse((cx-r,cy-r,cx+r,cy+r),outline=tint(.21 if r==radius else .12))
            d.ellipse((cx-58, y+321,cx+58,y+334),fill=tint(0))
            model=wearer(k,5,(-.33 if not j else 2.79),(7.12 if not j else 5.87))
            sheet.paste(model,(cx-model.width//2,y+337-model.height),model)
        d.line((x+18,y+345,x+350,y+345),fill=tint(.29))
        label(x+18,y+358,boots,19,accent,True)
        label(x+19,y+390,elemental.HEARTS[i]+'心核',15,'#b4c0d2')
        for j in range(2):
            sprite=icon(k,t,j)
            sprite.alpha_composite(frame(5))
            sprite=sprite.resize((58,58),Image.Resampling.NEAREST)
            sheet.paste(sprite,(x+231+65*j,y+355),sprite)
    x,y=1192,560
    d.rounded_rectangle((x,y,x+368,y+422),9,fill='#1c232d')
    label(x+25,y+24,'锻造台',26,bold=True)
    label(x+244,y+31,'每件各一份',15,'#ccb185')
    for j,(slot,txt,note) in enumerate([('左','魔·棱晶','任选一位七元素首领，击败掉两枚'),('中','常规 T5 衣甲或战靴','五条锻造路线通用，部位保持一致'),('右','同系心核','心核决定成品的元素')]):
        yy=y+86+j*90
        d.line((x+24,yy-14,x+344,yy-14),fill='#38414a')
        label(x+24,yy,slot,19,'#ccb185',True)
        label(x+68,yy,txt,19,'#f5ead5',True)
        label(x+68,yy+34,note,15,'#b4c0d2')
    label(x+24,y+365,'穿好战衣后，手持同系战靴右键装配',17,'#dac493')
    label(42,1001,'TN-C     /     实际装备模型与贴图的离线预览     ·     发光纹饰在游戏内成套激活',16,'#91a1b8')
    sheet.save(OUT/'warrior-seven-raiments.png',optimize=True)

if __name__=='__main__':
    generate()
    preview()
    elemental_preview()
