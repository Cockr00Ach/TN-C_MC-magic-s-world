"""Bake articulated champion regalia using opaque swatches from each existing skin.
Run from the repository root with Python, Pillow and NumPy. Keeps the authored rigs intact.
"""
import json
import math
from functools import lru_cache
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/tnc'
GOLD, BRONZE, IVORY, INK = 'e7b76d','926039','f1e1bf','271e27'
RED, JADE, STEEL = 'b73a28','488f7d','afc6d4'
# Silhouette, characteristic colour, lining, front plane of garment and collar height.
CAST = {
 'longsword':('scholar','527769',IVORY,2.48,1),
 'greatsword':('guard','52606b',STEEL,2.94,.8),
 'hammer':('panda','382d2e',GOLD,4.6,-.8),
 'spear':('ape','905332',GOLD,3.5,-1.3),
 'halberd':('captain','244e45',GOLD,3,.9),
 'scythe':('veil','332b43','bf9eb6',3.25,.6),
 'bow':('falcon','593e2e','d9ac71',4,0),
 'longsword_elite':('wanderer','405c43','e8b459',2.72,1),
 'greatsword_elite':('monk','b35a31','612e20',2.87,.9),
 'hammer_elite':('pangolin','9c784b','d4af78',3.4,3),
 'spear_elite':('crane','292b37',IVORY,4,-.6),
 'halberd_elite':('marshal','274a68',GOLD,3,1),
 'scythe_elite':('owl','594868','cfac6c',4,0),
 'bow_elite':('archer','2c5563','93ddc8',2.78,1),
 'longsword_master':('deer','567656','e5cda3',3.22,2),
 'greatsword_master':('tiger','a03628','e4ad59',4.25,2),
 'hammer_master':('yak','694333',GOLD,4.25,2),
 'spear_master':('silver','41566a',STEEL,3,1),
 'halberd_master':('warlord','41314b',GOLD,3.16,.8),
 'scythe_master':('bone','4c3c45','e5d6b2',3.37,.9),
 'bow_master':('lynx','40594b',IVORY,3.27,2),
 'longsword_legend':('fox','498683',IVORY,3.26,2),
 'greatsword_legend':('sage','812a23',GOLD,3.08,1),
 'hammer_legend':('turtle','576f56','dabc76',4.57,3.7),
 'spear_legend':('river','285376','c5dceb',2.82,.87),
 'halberd_legend':('star','514059',GOLD,3.05,1),
 'scythe_legend':('mantis','395938','b9cb60',2.36,-1),
 'bow_legend':('phoenix','a13022','ffc571',4,0)
}

def palette(texture):
    # Minecraft's unfolded box UV crosses four sides. Select the whole island,
    # not just the centre pixel, so rear views never sample transparent cloth.
    a=np.asarray(Image.open(texture).convert('RGBA'),dtype=float)
    step=a.shape[1]//128
    sums=np.pad(a.cumsum(0).cumsum(1),((1,0),(1,0),(0,0)))
    @lru_cache(None)
    def candidates(w,h):
        w,h=w*step,h*step
        avg=(sums[h:,w:]-sums[:-h,w:]-sums[h:,:-w]+sums[:-h,:-w])[::step,::step]/(w*h)
        y,x=np.where(avg[:,:,3]>254)
        if not len(x):raise ValueError((texture,w,h))
        return avg[y,x,:3],x,y
    @lru_cache(None)
    def pick(w,h,col):
        colors,x,y=candidates(w,h)
        i=np.argmin(((colors-list(bytes.fromhex(col)))**2).sum(axis=1))
        return [int(x[i]),int(y[i])]
    return pick

def build(key,settings):
    kind,cloth,trim,depth,level=settings
    path=ROOT/'models/entity/champions'/(key+'_champion.json')
    uv=palette(ROOT/'textures/entity/champions'/(key+'_champion.png'))
    raw=path.read_text('utf8')
    # Preserve the original formatting and authored coordinates.
    a=raw.index('[',raw.index('"parts"'))
    parts,end=json.JSONDecoder().raw_decode(raw,a)
    marker=',\n    {"name":"regalia_'
    base=raw[:end-1].rstrip().split(marker,1)[0]
    additions=[]
    def piece(bone,label,x,y,z,w,h,d,color,roll=0,pitch=0,yaw=0,sway=0):
        def rnd(*v):return [round(t,3) for t in v]
        part=dict(name='regalia_'+label+'_'+str(len(additions)),bone=bone,pivot=rnd(x,y,z),
                  rotation=rnd(pitch,yaw,roll),cubes=[dict(uv=uv(math.ceil(2*(d+w)),math.ceil(d+h),color),
                  size=rnd(w,h,d),**{'from':rnd(-w/2,-h/2,-d/2)})])
        if sway:
            part['motion']={k:rnd(sway*p,0,sway*r) for k,p,r in
                [('idle',.19,.13),('walk',.48,.22),('wind',-.88,.33),('hit',1.13,-.52),('open',.42,.37)]}
        additions.append(part)
    def head(*args,**kw):piece('head',*args,**kw)
    def body(*args,**kw):piece('body',*args,**kw)
    def bead(label,x,y,z,r,col):body(label,x,y,z,r,r,r,col,45)
    birds=kind in ('falcon','owl','crane','phoenix')
    generals=kind in ('guard','captain','marshal','silver','warlord','star')
    if generals:
        spread={'guard':2,'captain':3,'marshal':4,'silver':3,'warlord':5,'star':2}[kind]
        for s in (-1,1):
            for j in range(spread):
                head('crown_fin',s*(3.75+.56*j),-6.38-.56*j,-2.72+.56*j,.49,2.6+j*.34,1.21,
                     trim if j%2==0 else cloth,s*(24+5*j),-21)
                head('temple_guard',s*4.42,-3.83+j*.98,-3.05,.85,1.32,1.65,
                     cloth if j%2==0 else BRONZE,-s*9,11)
            for j in range(3):
                body('lamellar',s*(4.69+.43*j),level+j*1.05,-2.18,3.52,.96,1.19,cloth,s*(9+j*4))
                body('rim',s*(4.69+.43*j),level+.45+j*1.05,-2.26,3.52,.24,1.28,trim,s*(9+j*4))
                bead('rivet',s*(5.26+.44*j),level+.12+j*1.05,-2.9,.35,trim)
            for j in range(3):
                head('crest',s*(.52+j*.81),-6.32-j*.36,-4.72,.99,.35,.4,trim,-s*26)
        head('keystone',0,-6.41,-4.85,1.15,1.15,.57,trim,45)
        head('enamel',0,-6.41,-5.17,.62,.62,.22,RED if kind!='silver' else JADE,45)
        if kind in ('captain','marshal','warlord'):
            for s in (-1,1):
                for j in range(4):
                    head('beard',s*(1.15-.19*j),-1.55+.78*j,-4.39-.15*j,.91,1.51,.6,INK,s*12,-12)
                if kind!='captain':
                    for j in range(5):
                        head('pheasant',s*(1.2+j*.92),-11.38-j*1.38+j*j*.18,1+j*1.45,.64,.79,2.22,
                             RED if kind=='marshal' else cloth,0,39-j*13,s*31,2)
        if kind=='star':
            for j in range(7):
                head('diadem',j-3,-8.56-.24*abs(j-3),-3.85,.38,.43,.56,trim,45)
    elif birds:
        width={'falcon':2.75,'crane':2.12,'owl':3.64,'phoenix':2.75}[kind]
        top={'falcon':-5.96,'crane':-9.45,'owl':-6.34,'phoenix':-6.52}[kind]
        for s in (-1,1):
            for j in range(4):
                head('cheek_plume',s*(width-.17+.39*j),top+2.53+.34*j,-2.2+.63*j,.72,2.08+.24*j,1.07,
                     (IVORY if kind=='crane' else trim) if j%2==0 else cloth,-s*32,28)
            for j in range(6):
                body('wing_tiers',s*(2.9+j*.54),-.81+j*.38,-1.94+.32*j,.9,3.1+.28*j,.89,
                     trim if j%3==0 else cloth,-s*(20+4*j),25,s*9,3)
            for j in range(3):
                head('brow_quill',s*(width*.32+.64*j),top-.22*j,-3.98 if kind!='crane' else -3.55,
                     1,.34,.49,trim,-s*17)
            if kind in ('phoenix','crane'):
                for j in range(6):
                    head('silk_crest',s*(.49+.32*j),top-2.1-.97*j+.106*j*j,.2+1.18*j,
                         .49,.61,1.72,RED if j%3!=2 else trim,0,35-9*j,s*16,2)
            if kind=='owl':
                for j in range(3):head('ear',s*(3.33+j*.52),-7.5-.58*j,-.5,.67,2.6-.37*j,1.1,trim if j==2 else cloth,s*28)
    elif kind in ('panda','tiger','fox','lynx','yak','ape','deer','pangolin'):
        w,y,z,fur,shade={
          'panda':(4.68,-1.7,-1.24,IVORY,'493836'),'fox':(3.5,-3,-1.78,IVORY,'87ADAA'),
          'lynx':(3.53,-3.28,-2.37,'D7D2BF','685B53'),'tiger':(4.34,-2.96,-2.2,'D18439','402621'),
          'yak':(4.23,-3.12,-2.13,'664235','382B2B'),'ape':(3.18,-3.4,-1.94,'ae784b','60442c'),
          'deer':(2.8,-3.21,-1.82,'b18c60','775941'),'pangolin':(2.71,-3.39,-2.22,'B29974','72533F')
        }[kind]
        for s in (-1,1):
            for j in range(5 if kind in ('tiger','fox','yak','lynx') else 3):
                head('ruff',s*(w+.17*j),y+j*.56,z+.24*j,.81,1.85+.17*j,1.06,
                     shade if j%3==0 else fur,-s*(38-j*5),17)
            if kind in ('tiger','lynx','fox','ape'):
                for j in range(3):
                    head('whisker',s*(2.62+j*.28),-1.51+.42*j,-4.23,2.45,.14,.19,IVORY,
                         s*(-12+j*16),0,-s*21,2)
            if kind=='deer':
                for j in range(4):
                    head('antler_tine',s*(3.14+j*.81),-9.66-j*.44,1.4+j*.21,.54,2.25,.69,IVORY,s*38,10)
                    if j%2:head('antler_bud',s*(3.07+j*.81),-10.91-j*.44,1.4+j*.21,.39,1.86,.42,trim,-s*12)
            if kind=='yak':
                for j in range(5):head('horn_tip',s*(5.6+j*.54),-5.2-j*j*.18,.2,1.16-.14*j,1.36,1.21-.16*j,IVORY,s*(50-9*j))
            if kind=='pangolin':
                for j in range(5):
                    body('scale',s*(3.8+.19*j),3.58+1.37*j,-2.21+.16*j,1.94,1.85,.74,
                         trim if j%2 else BRONZE,s*33,11)
            if kind in ('tiger','panda','ape','lynx'):
                for j in range(3):
                    body('shoulder_fur',s*(4.38+.51*j),level+.32*j,-2.48,1.13,2.65,.88,
                         shade if j==1 else fur,-s*34,18)
    elif kind=='turtle':
        for s in (-1,1):
            for j in range(6):
                head('sage_whisker',s*(1.21+.12*j),-.87+.69*j,-4.68-.18*math.sin(j),
                     .59-.065*j,.95,.54,IVORY,s*5,-9,4)
            for j in range(4):
                body('shell_rail',s*(4.86+.42*math.sin(j)),1.67+j*2.68,.68,1.37,2.94,1.47,BRONZE,s*(16-j*12))
                bead('jade_seal',s*(4.86+.42*math.sin(j)),1.67+j*2.68,-.24,.97,trim)
            head('brow',s*1.86,-3.36,-3.18,1.78,.39,.48,IVORY,-s*11)
    elif kind=='mantis':
        for s in (-1,1):
            for j in range(4):
                head('mandible',s*(1.39-.24*j),-3.72+.34*j,-2.68,.49,.93,.59,trim,s*36,-25)
                body('carapace',s*(1.59+.28*j),-1.55+j*1.51,-1.36,1.21,1.92,.86,
                     trim if j%2 else JADE,s*31)
            for j in range(5):
                head('frond',s*(2.3+.54*j),-8.55-.62*j,-.19+j*.28,.39,1.12,.48,
                     cloth if j%2 else trim,s*32,18,0,2)
    else:
        if kind in ('veil','bone'):
            for s in (-1,1):
                for j in range(4):
                    head('mask_inlay',s*(2.56-.51*j),-3.1+.51*j,-4.81,.39,.98,.34,trim,s*39)
                    head('mask_horn',s*(3.66+j*.46),-5.89-j*.93,-3,.77-.11*j,1.46,.87,trim,s*22,-21)
        if kind in ('wanderer','archer','river','scholar'):
            for s in (-1,1):
                for j in range(3):
                    head('temple_lock',s*(3.44+.21*j),-5.88+j*1.75,-3.94,.68,2.2,.65,INK,-s*(10-j*7),-3,2)
            for j in range(4):
                head('pin',3.78+.61*j,-7.11-j*.42,-1.17,.89,.43,.58,trim,-32)
                head('pendant',5.49,-8.03+j*1.08,-1.32,.31,1.21,.33,cloth if j%2 else trim,sway=6)
        if kind in ('sage','monk'):
            for s in (-1,1):
                head('brow',s*1.76,-4.77,-4.17,2.6,.43,.45,IVORY if kind=='sage' else INK,-s*12)
                if kind=='sage':
                    for j in range(6):head('beard',s*(1.4-.16*j),-.76+j*.91,-4.64-.12*j,.95,1.4,.66,
                                           BRONZE if j<4 else trim,s*14,-7,3)
        if kind=='monk':
            for j in range(13):
                a=j*math.pi/12
                bead('prayer',3.69*math.cos(a),1.15+4.43*math.sin(a),-3.12,.88,trim if j%3 else GOLD)
    # A small articulated front clasp or breast-pendant on each existing skeleton.
    if birds:
        for j in range(-2,3):
            body('keel',j*.76,level+1.32-abs(j)*.42,-depth-.55+.11*abs(j),
                 .7,2.7-.43*abs(j),.38,trim if j%2 else IVORY,-j*16,8,0,4)
    elif kind=='monk':
        body('knot',2.5,7.5,-depth,.61,2.8,.46,RED,-15,7,0,8)
    elif not generals and kind not in ('mantis','tiger'):
        side=1 if kind in ('panda','fox','yak','ape') else -1
        bead('pin',side*2.6,level+.73,-depth-.43,1.12,trim)
        for j in range(2):
            body('tie',side*(2.36+j*.58),level+2,-depth-.64,.44,2.6-j*.64,.29,
                 cloth if j else trim,side*(13-j*29),8,0,8)
    elif kind!='mantis':
        for s in (-1,1):
            for j in range(5):
                piece('body','gorget',s*(3.29-j*.69),level+j*.4,-depth-.08*j,
                      1.12,.73,.5,cloth,-s*29)
                piece('body','cord',s*(3.29-j*.69),level+.27+j*.4,-depth-.28-.08*j,
                      1.09,.19,.24,trim,-s*29)
        bead('mount',0,level+2.34,-depth-.72,1.23,BRONZE if generals else trim)
        bead('stone',0,level+2.34,-depth-1.07,.71,trim if generals else cloth)
        body('silk',0,level+3.67,-depth-.82,.46,1.52,.32,cloth,-6,4,0,7)
    if not any('motion' in p for p in additions):
        raise ValueError(key)
    out=base+',\n    '+',\n    '.join(json.dumps(p,separators=(',',':')) for p in additions)+'\n  '+raw[end-1:]
    path.write_bytes(out.replace('\n','\r\n' if b'\r\n' in path.read_bytes() else '\n').encode())

if __name__=='__main__':
    for name,settings in CAST.items():
        build(name,settings)
    print('Baked',len(CAST),'champion outfits')

