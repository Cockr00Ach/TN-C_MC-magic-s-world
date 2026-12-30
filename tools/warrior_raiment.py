"""Build original TN-C wearable geometry, its UV atlases, sprites and the fitting-room proof."""
from pathlib import Path
import json, math, os
import warrior_elemental_raiment as elemental
from PIL import Image, ImageDraw, ImageFont, ImageFilter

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
def glow_layer(im):
    """Keep a crisp emissive thread and add a restrained soft halo around it."""
    core=im.copy()
    soft=im.filter(ImageFilter.GaussianBlur(2.6))
    alpha=im.getchannel('A').filter(ImageFilter.GaussianBlur(3.8))
    alpha=alpha.point(lambda v:min(96,int(v*.30)))
    soft.putalpha(alpha)
    return Image.alpha_composite(soft,core)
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

HEADWEAR={
    'jade':('青衿束发冠','knot'), 'ember':('赤缨兜鍪','plume'), 'goose':('雁翎游猎盔','wing'),
    'tide':('玄鳞覆额','fin'), 'sun':('白帝通天冠','diadem'), 'frost':('霜牙兽首','fang'),
    'abyss':('渊海龙冠','antler'), 'forge':('焚狱角盔','horn'), 'eclipse':('蚀月鬼面','mask'),
    'ironheart':('玄铁虎卫盔','visor'), 'ranger':('赤羽猎帽','feather'), 'duelist':('流云斗笠','straw'),
    'fire':('烬羽凤冠','phoenix'), 'water':('沧溟潮冠','wave'), 'lightning':('紫霆雷冕','bolt'),
    'wind':('青鸾翎冠','fan'), 'earth':('玄岳山盔','peak'), 'light':('日轮金冕','halo'), 'dark':('夜魇月冠','moon')
}
CLOSED={'plume','fang','horn','mask','visor','peak'}
def hat_icon(k,t):
    a,b,g,s,h=pal(k,t); ink=shade(b,.36); kind=HEADWEAR[k][1]
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    def poly(c,*p):d.polygon(p,fill=c,outline=ink)
    if kind=='straw':
        poly(a,(2,18),(13,8),(17,7),(29,17),(26,20),(14,22),(5,20))
        for x in (6,10,16,20,24):d.line((15,9,x,19),fill=shade(a,1.36))
        d.line([(4,18),(13,20),(27,18)],fill=g,width=2)
        d.line([(24,20),(23,26),(21,27)],fill=h)
        return im
    if kind=='halo':
        d.ellipse((5,3,26,24),outline=g,width=2);d.arc((7,5,24,22),170,320,fill=h)
    if kind in ('plume','feather','knot'):
        poly(s,(12,12),(14,5),(21,3),(26,7),(21,6),(18,12))
        d.line((15,7,21,4),fill=g)
    if kind in CLOSED or kind in ('wing','feather','knot'):
        poly(b,(6,20),(7,13),(11,9),(17,7),(23,10),(26,18),(24,24),(19,26),(18,20),(10,20),(8,24))
        poly(a,(7,16),(10,11),(16,8),(21,11),(23,16))
        d.line([(9,14),(12,11),(16,10)],fill=shade(a,1.46))
    for side in (-1,1):
        x=lambda i:15+side*i
        if kind in ('wing','fan','fin','wave','phoenix'):
            for j in range({'fan':4,'wing':3,'fin':2,'wave':2,'phoenix':3}[kind]):
                y=(5 if kind in ('phoenix','fan') else 8)+4*j
                poly(a if j%2==0 else g,(x(6),18+j),(x(9),y+3),(x(13),y),(x(12),y+5),(x(8),19+j))
                d.line((x(9),y+5,x(12),y+2),fill=h)
        if kind in ('horn','antler','bolt','moon','mask','fang'):
            u=9 if kind in ('moon','mask','fang') else 13
            poly(g,(x(6),17),(x(11),12),(x(u),4),(x(13),9),(x(12),16),(x(8),20))
            d.line([(x(8),16),(x(11),13),(x(u),6)],fill=h)
            if kind=='antler':d.line([(x(11),13),(x(8),8),(x(8),5)],fill=g,width=2)
        if kind in CLOSED:
            poly(b,(x(6),18),(x(11),17),(x(10),25),(x(5),27),(x(7),22))
            d.line((x(8),19,x(8),24),fill=g)
        if kind in ('diadem','peak','phoenix','bolt','halo','moon','wave'):
            poly(g,(x(1),18),(x(5),8 if kind!='peak' else 11),(x(7),17))
    poly(b,(5,15),(15,17),(25,15),(24,20),(15,23),(6,20))
    d.line([(6,16),(15,19),(24,16)],fill=g,width=2)
    d.line([(7,16),(15,18),(22,16)],fill=h)
    if kind in ('diadem','peak','phoenix','bolt','halo'):poly(g,(12,16),(15,4),(18,16))
    if kind in ('mask','visor','fang'):
        poly(b,(9,21),(15,23),(21,21),(18,26),(15,28),(11,26))
        d.line((15,22,15,26),fill=g)
    poly(g,(11,18),(15,13),(19,18),(15,23))
    d.rectangle((14,16,16,19),fill=h);d.point((14,16),fill='white')
    for n in range(1,(t+1)//2):d.point((8+2*n,19),fill=h);d.point((22-2*n,19),fill=h)
    return im

def crown(k,head,bone,box):
    # Keep the eye line at y=-3.5 open. All ornaments rotate with the wearer’s head.
    kind=HEADWEAR[k][1]
    if kind=='straw':
        for i,w in enumerate((15,12,9,6,3)):
            box(head,(-w/2,-6.35-i,-w/2),(w,1,w),'gold' if i==0 else 'cloth',.04)
        for sign in (-1,1):box(head,(sign*5-.5,-5.6,2),(1,6,1),'sash',-.22)
    else:
        if kind in CLOSED or kind in ('wing','feather'):
            box(head,(-4,-8,-4),(8,3,8),'plate',.43)
            box(head,(-3,-9,-3),(6,1,6),'mail',.31)
            box(head,(-4,-5,3),(8,5,1),'mail',.32)
        box(head,(-4,-6.8,-4),(8,2,8),'pelt' if k=='frost' else 'cloth',.38)
        box(head,(-4,-6.5,-4),(8,1,8),'gold',.45)
        if kind in ('fin','wave','moon','fan','antler','bolt','phoenix','halo'):
            box(head,(-4,-7.4,-4),(8,1,8),'mail',.27)
        if kind in ('knot','plume','feather','diadem'):
            box(head,(-2,-9,-1),(4,2,4),'plate',.14)
            box(head,(-3,-9,0),(6,1,1),'gold',.05)
        if kind in ('knot','plume','feather'):
            plume=bone('plume',head,(1 if kind=='feather' else 0,-8,1),(-.53,0,.86 if kind=='feather' else -.17))
            box(plume,(-1,-5,-.5),(2,5,1),'sash',-.06)
            box(plume,(-.5,-5,-.6),(1,5,1),'gold',-.23)
            box(head,(-1,-9,3),(2,5,1),'cord',.05)
        if kind in ('mask','visor','fang'):
            box(head,(-3,-2,-4),(6,2,1),'plate',.49)
            box(head,(-1,-3,-4.7),(2,3,1),'mail',.06)
        if kind=='halo':
            for i in range(14):
                r=i*math.pi/7
                section=bone('ray'+str(i),head,(6*math.sin(r),-5-6*math.cos(r),3.3),(0,0,r))
                box(section,(-1.5,-.5,-.5),(3,1,1),'light',-.15)
        for sign in (-1,1):
            if kind in CLOSED:
                box(head,(sign*4-.5,-5,-3),(1,5,5),'plate',.13)
                box(head,(sign*4-.5,-5,-3.5),(1,5,1),'gold',-.07)
            if kind in ('wing','fan','fin','wave','phoenix'):
                count={'fan':4,'wing':3,'fin':2,'wave':2,'phoenix':3}[kind]
                for i in range(count):
                    feather=bone('wing%d_%d'%(sign,i),head,(4*sign,-5.6+i*.29,-2),(-.45-i*.26,0,sign*(.37+i*.22)))
                    length=(6 if kind in ('fan','phoenix') else 5)-i
                    box(feather,(-.5,-length,-1),(1,length,2),'gold' if i%2 else 'cloth',-.09)
                    box(feather,(-.5,-length,-1.24),(1,length,1),'light',-.29)
            if kind in ('horn','antler','bolt','moon','mask','fang'):
                horn=bone('horn'+str(sign),head,(3.65*sign,-6,-2.4),(-.2,0,sign*(.49 if kind!='moon' else .76)))
                box(horn,(-1,-4,-1),(2,4,2),'plate' if k=='forge' else 'gold',-.15)
                end=bone('point'+str(sign),horn,(0,-3,0),(0,0,sign*(-1.36 if kind in ('moon','mask') else -.54)))
                box(end,(-.5,-3,-.5),(1,3,1),'light',-.07)
                if kind=='antler':
                    branch=bone('tine'+str(sign),horn,(0,-2,-.6),(0,0,-sign*1.1))
                    box(branch,(-.5,-3,-.5),(1,3,1),'gold',-.06)
                if kind=='bolt':
                    box(horn,(-.5,-5,-1.35),(1,5,1),'light',-.18)
                if kind=='fang':box(head,(sign*2.2-.5,-2.4,-4.8),(1,3,1),'pelt',-.14)
            if kind=='peak':
                box(head,(sign*2.6-1,-9.9,-3.9),(2,4,2),'plate',.01)
            if kind in ('diadem','peak','phoenix','bolt','halo','wave'):
                crest=bone('spire'+str(sign),head,(2*sign,-5.6,-3.9),(0,0,sign*(.61 if kind=='wave' else .22)))
                box(crest,(-.5,-3,-.5),(1,3,1),'gold',.03)
            if kind=='diadem':
                box(head,(sign*3.65-.5,-8.5,-3.8),(1,8,1),'gold',-.26)
            if kind in ('knot','fin','feather','fan','moon','wave'):
                box(head,(4*sign-.5,-5,1),(1,6,1),'sash',-.17)
        if kind=='diadem':box(head,(-4,-10,-4),(8,1,9),'plate',.15)
        if kind in ('diadem','peak','phoenix','bolt','halo'):
            box(head,(-1,-10,-4),(2,5,1),'plate',.11)
            box(head,(-.5,-11,-4.2),(1,5,1),'gold',-.02)
    gem=bone('brow',head,(0,-5.9,-4.57),(0,0,.785))
    box(gem,(-1,-1,-.4),(2,2,1),'gold',-.07)
    box(gem,(-.5,-.5,-.82),(1,1,1),'jewel',-.01)

# UVs in model units. Paint at 3 physical texels per unit so small bevels survive mipmaps.
def build(k,t):
    parts=[]; uv={};x=y=row=0; S=3
    special=k in elemental.ELEMENTS
    atlas_height=160
    atlas=Image.new('RGBA',(128*S,atlas_height*S))
    glow=Image.new('RGBA',atlas.size)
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
                        lit=mat in ('light','jewel','gold')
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
                        if lit and style==k:glow.putpixel(texel,shade(l,.74)+(255,))
            x+=width+1;row=max(row,height)
        assert len(pos)==len(size)==3 and len(uv[key])==2
        parent['boxes'].append(dict(position=pos,size=size,uv=uv[key],inflate=pad))
    head=bone('head');bone('hat');crown(k,head,bone,box)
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
        # Integrated leg wraps are part of the outfit, with no separately equipped footwear.
        box(leg,(-2,7,-2),(4,5,4),'cuff',.24)
        box(leg,(-2,7,-2),(4,1,4),'gold',.31)
        box(leg,(-2,10,-3),(4,2,5),'sole',.15)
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
            save(A/f'textures/models/armor/warrior_{k}_glow.png',glow_layer(glow))
            write(A/f'models/armor/warrior_{k}.json',geom)
            save(A/f'textures/models/armor/warrior_{k}_coat_{t}.png',tex)
            for kind in ('coat','hat','boots'):
                name=f'warrior_{k}_{kind}_{t}'
                save(A/f'textures/item/gear/{name}.png',hat_icon(k,t) if kind=='hat' else icon(k,t,kind=='boots'))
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
    mag=zoom*2;W,H=int(28*mag),int(41*mag)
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
        o=mag*(view@(offset+tr@(np.array(box['position'])-inflate)-[0,5,0]))+[W/2,H/2,0]
        x,y,z=(mag*R*(np.array([w,h,d])+2*inflate)).T
        for p,a,b,uv,norm in [(o,x,y,(u+d,v+d,w,h),-R[:,2]),(o+z+x,-x,y,(u+2*d+w,v+d,w,h),R[:,2]),
            (o+z,-z,y,(u,v+d,d,h),-R[:,0]),(o+x,z,y,(u+d+w,v+d,d,h),R[:,0]),
            (o+z,x,-z,(u+d,v,w,d),-R[:,1]),(o+y,x,z,(u+d+w,v,w,d),R[:,1])]:
            if norm[2]<-.001:quad(p,a,b,box.get('color',uv),.76+.33*max(0,norm@[-.44,-.62,-.64]))
    bones={'root':(np.eye(3),np.zeros(3))}
    for part in model['parts']:
        name=part['name'];parent=part['parent']
        R,o=bones[parent];shift=o+R@part['pivot'];r=R@rotation(*part['rotation'])
        if name.endswith('_arm'):r=r@rotation(0,0,(.09 if name=='right_arm' else -.09))
        if name.endswith('_leg'):r=r@rotation(.09 if name=='left_leg' else -.09,0,0)
        bones[name]=(r,shift)
        for box in part['boxes']:cuboid(r,shift,box)
        if name.endswith('_arm'):cuboid(r,shift,dict(position=(-3 if name=='right_arm' else -1,8,-2),size=(4,2,4),color='b68160'))
    for pos,size,color in [((-4,-8,-4),(8,8,8),'b98060'),((-4.15,-8.2,-4.15),(8.3,2.4,8.3),'22222c'),
        ((-4,-7,2.2),(8,7,2),'292535'),((-4.1,-6,-4.12),(1.4,4,8),'2e2830'),((2.6,-6,-4.12),(1.4,3,8),'282330'),
        ((-2.8,-3.85,-4.05),(1.45,.72,.2),'35272b'),((1.35,-3.85,-4.05),(1.45,.72,.2),'35272b')]:
        cuboid(np.eye(3),np.zeros(3),dict(position=pos,size=size,color=color))
    return Image.fromarray(rgba).resize((W//2,H//2),Image.Resampling.LANCZOS)

def preview():
    OUT.mkdir(exist_ok=True)
    im=Image.new('RGB',(1400,1168),'#0e1522')
    d=ImageDraw.Draw(im)
    def label(x,y,text,size,color='#f0e8d8'):
        font=ImageFont.truetype(os.getenv('TNC_CJK','C:/Windows/Fonts/msyh.ttc'),size)
        d.text((x,y),text,font=font,fill=color)
    label(32,15,'石砧协会    /    战帽与衣甲',30)
    label(994,27,'八系锻造     ·     四套首领     ·     七系元素',17,'#b4cbdc')
    for i,(k,(title,_)) in enumerate(HEADWEAR.items()):
        x=24+(i%5)*272;y=76+(i//5)*270
        t=LOOKS[k][-1] or 5
        d.rounded_rectangle((x,y,x+257,y+254),10,'#192435')
        accent='#'+LOOKS[k][3].split()[4]
        label(x+14,y+12,title,19,accent)
        label(x+14,y+42,LOOKS[k][0],14,'#b6c5d6')
        model=wearer(k,t,-.34,5.28)
        im.paste(model,(x+95,y+27),model)
        ico=hat_icon(k,t).resize((80,80),Image.Resampling.NEAREST)
        im.paste(ico,(x+11,y+78),ico)
        label(x+14,y+205,'首领限定' if i in range(5,9) else '魔·棱晶' if i>=12 else '锻造台',15,'#eac58d')
        label(x+14,y+228,'T'+str(t) if LOOKS[k][-1] else 'T1 – T5',13,'#91acc2')
    label(1126,981,'同系战帽 + 衣甲',21)
    label(1126,1026,'套装按较低阶生效',16,'#b6c5d6')
    label(1126,1055,'发光纹路随套装明暗起伏',16,'#b6c5d6')
    save(OUT/'warrior-headgear.png',im)

if __name__=='__main__':
    generate_warriors()
    preview()
