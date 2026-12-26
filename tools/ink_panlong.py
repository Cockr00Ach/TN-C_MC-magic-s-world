"""Author the ink court dragon from cross sections, scroll curves and overlapping lamellae.

No source mesh is loaded.  Units here are rig space, before the encounter's 6x transform.
Generate all three tessellations from the same curves; never subsample triangle soup.
"""
import base64
import io
import json
import math
import struct
import sys
import uuid
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'model-source/ink-panlong'
TARGET = ROOT / 'src/main/resources/assets/tnc/meshes/ink_celestial_dragon.mesh'
PIVOT = dict(body=(0, 5, 0), head=(-4, 5, 0), jaw=(-5.7, 4.15, 0),
             mane=(-4.7, 5.3, 0), beard=(-7.65, 3.1, 0),
             whiskers=(-8.35, 5.15, 0), tail=(17, 5, 0))
V = np.asarray
PI = np.pi
UP = V([0., 1., 0.])
SIDE = V([0., 0., 1.])


def norm(a):
    return a / np.maximum(1e-10, np.linalg.norm(a, axis=-1, keepdims=True))


def curve(points, u):
    """Catmull-Rom with a one-sided tangent at both ends."""
    p = V(points, float)
    x = np.clip(V(u), 0, 1) * (len(p)-1)
    k = np.minimum(x.astype(int), len(p)-2)
    t = (x-k)[..., None]
    a, b, c, d = p[np.maximum(0, k-1)], p[k], p[k+1], p[np.minimum(k+2, len(p)-1)]
    return b + .5*t*((c-a)+t*(2*a-5*b+4*c-d+t*(-a+3*b-3*c+d)))


def transport(p, up):
    t = norm(np.gradient(p, axis=0))
    n = np.empty_like(t)
    initial = up if abs(np.dot(t[0], up)) < .955 else np.eye(3)[np.argmin(abs(t[0]))]
    n[0] = norm(initial-t[0]*np.dot(t[0], initial))
    for i in range(1, len(t)):
        # Shortest rotation between successive tangents; no twist at a vertical bend.
        h = t[i-1]+t[i]
        n[i] = n[i-1]-h*(n[i-1]@t[i])/max(1e-8, 1+t[i-1]@t[i])
    return t, n, np.cross(t, n)


def faces(m, n, closed=True):
    i, j = np.indices((m-1, n if closed else n-1)).reshape(2, -1)
    a, b = i*n+j, i*n+(j+1)%n
    return np.stack([a,b,b+n,a,b+n,a+n], -1).reshape(-1, 3)


class Carving:
    def __init__(self, lod):
        self.lod = lod
        self.parts = []
        self.stations = {}

    def grid(self, group, name, xyz, ink, closed=True, cap=False):
        m, n, _ = xyz.shape
        f = faces(m,n,closed)
        v = xyz.reshape(-1,3)
        ink = np.broadcast_to(ink, (m,n)).flatten()
        if cap:
            a = np.arange(n)
            b = (a+1)%n
            last = (m-1)*n
            f = np.vstack([f, np.stack([a*0+len(v),b,a],-1),
                           np.stack([a*0+len(v)+1,a+last,b+last],-1)])
            v = np.vstack([v,xyz[0].mean(0),xyz[-1].mean(0)])
            ink = np.r_[ink,ink[:n].mean(),ink[-n:].mean()]
        self.parts.append((group,name,v,f,np.uint8(np.clip(ink,3,255))))

    def stroke(self, group, name, points, widths, tone, *, up=UP, flat=1,
               steps=None, sides=5, glint=0, band=0):
        """Swept ink line, including calligraphic flattened and fluted solids."""
        d = self.lod
        k = (len(points)-1 if steps is None else steps)
        count = round(k*(2.6,1.65,1)[d])+1
        n = round(sides*(1.5,1.18,1)[d])
        u = np.linspace(0,1,count)
        p = curve(points,u)
        _, a, b = transport(p,up)
        r = np.maximum(.005, np.interp(u,np.linspace(0,1,len(widths)),widths))
        q = 2*PI*np.arange(n)/n
        offset = a[:,None]*np.cos(q)[:,None]+flat*b[:,None]*np.sin(q)[:,None]
        val = tone*(.82+.18*offset[:,:,1]) + glint*np.maximum(0,np.sin(q+.4))**4
        if band:
            val *= (1-.32*np.maximum(0,np.cos(u*2*PI*band))**4)[:,None]
        self.grid(group,name,p[:,None]+r[:,None,None]*offset,val,cap=True)

    def profile(self, group, name, sections, tone, *, sides=12):
        # x, top, bottom, cheek breadth, lower cheek taper
        s = curve(sections,np.linspace(0,1,(len(sections)-1)*(3,2,1)[self.lod]+1))
        n = sides*(2,1.5,1)[self.lod]
        a = 2*PI*np.arange(int(n))/n
        x,hi,lo,width,taper = s.T[:,:,None]
        cy = np.sign(np.cos(a))*abs(np.cos(a))**.76
        y = (hi+lo)*.5 + (hi-lo)*.5*cy
        z = width*np.sign(np.sin(a))*abs(np.sin(a))**.77*(1+taper*cy)
        self.grid(group,name,np.stack([np.broadcast_to(x,y.shape),y,z],-1),
                  tone*(.69+.27*cy+.1*np.cos(4*a)),cap=True)

    def pearl(self, group, name, center, radii, tone, *, tilt=0, sides=8, rings=5):
        rows, cols = (round(k*(1.85,1.4,1)[self.lod]) for k in (rings,sides))
        a,b = np.meshgrid(np.arange(cols)*2*PI/cols,np.linspace(-1.53,1.53,rows))
        x,y,z = radii
        X = x*np.cos(b)*np.cos(a)
        Y = y*np.sin(b)
        p = np.stack([X, Y+X*tilt, -z*np.cos(b)*np.sin(a)],-1)
        self.grid(group,name,p+center,tone*(.86+.14*np.sin(b)),cap=True)


def mask(d):
    d.profile('head','cloud snout and vaulted cranium',[
        (-8.98,5.56,5.12,.23,0),(-8.82,5.94,4.88,.85,.04),(-8.42,6.07,4.78,1.09,0),
        (-7.96,5.84,4.85,1.18,-.07),(-7.49,5.59,4.68,1.07,-.12),(-6.98,5.74,4.57,1.06,-.13),
        (-6.44,6.32,4.67,1.23,.12),(-5.76,6.82,4.39,1.54,.07),(-5.14,6.98,3.86,1.68,.05),
        (-4.22,6.82,3.54,1.57,.04),(-3.26,6.47,3.8,1.32,.03),(-2.93,5.76,4.61,.78,0)],65,sides=18)
    d.profile('head','roof of mouth',[(-8.65,5,4.71,.48,0),(-8.25,5,4.65,1.05,0),
        (-7.45,4.9,4.55,.99,0),(-6.5,4.92,4.52,.97,0),(-5.29,4.97,3.81,1.19,0)],15)
    d.profile('jaw','chin',[(-8.83,3.29,3.12,.29,0),(-8.6,3.51,2.87,.79,.05),
        (-8.2,3.44,2.75,1.01,.08),(-7.81,3.13,2.66,.98,.06),(-7.1,3.24,2.78,.9,.12),
        (-6.27,3.71,3.04,.97,.18),(-5.66,4.42,3.22,1.18,.1),(-5.15,4.56,3.67,1.22,0)],59)
    d.profile('jaw','tongue',[(-8.46,3.37,3.11,.26,0),(-7.85,3.36,2.9,.66,0),
        (-6.9,3.62,3.11,.61,0),(-6.31,4,3.44,.67,0),(-5.38,4.56,3.52,.78,0)],42)
    d.pearl('head','throat',[-5.53,4.21,0],[.53,.87,1.08],6)
    for s in (-1,1):
        def line(name,path,r,ink,group='head',**kwargs):
            d.stroke(group,name+str(s),V(path)*[1,1,s],r,ink,**kwargs)
        def orb(name,x,y,z,axes,color,**kwargs):
            d.pearl('head',name+str(s),[x,y,z*s],axes,color,**kwargs)
        line('lip curl',[(-8.98,5.06,.03),(-8.79,4.94,.8),(-8.21,5,1.13),(-7.7,4.83,1.16),
            (-7.12,4.69,1.14),(-6.52,4.81,1.2),(-5.87,5.06,1.45),(-5.44,4.97,1.51),
            (-5.37,4.57,1.51),(-5.67,4.11,1.28)],[.09,.145,.12,.09,.135,.05],148,steps=15,glint=70)
        line('jaw rim',[(-8.84,3.34,.01),(-8.54,3.41,.74),(-8.12,3.27,1.02),(-7.64,3.13,.98),
            (-6.84,3.36,.94),(-6.16,3.91,1.15),(-5.5,4.5,1.34)],[.1,.12,.08,.125,.075],133,'jaw',steps=10,glint=60)
        line('mandible scroll',[(-8.71,3.06,.41),(-8.31,2.82,.84),(-7.64,2.76,.91),
            (-6.79,3.03,.9),(-6.12,3.48,1.1),(-5.32,3.78,1.42)],[.03,.09,.05,.1,.025],103,'jaw')
        # The eye is set outside the skull, under a rising blade-shaped overhang.
        orb('eye hollow',-6.04,5.83,1.435,(.731,.421,.287),7,tilt=.34)
        orb('silver eye',-6.12,5.86,1.603,(.472,.222,.207),255,tilt=.34,sides=12)
        orb('vertical pupil',-6.33,5.8,1.784,(.049,.177,.034),11,tilt=.24,sides=6,rings=4)
        line('lashes',[(-6.46,5.72,1.43),(-6.07,5.55,1.61),(-5.58,5.72,1.66),
            (-5.02,6.24,1.69),(-4.65,6.32,1.65)],[.035,.075,.11,.08,.01],123,glint=48)
        line('wrath brow',[(-6.96,5.71,.82),(-6.59,5.93,1.28),(-6.06,6.18,1.62),
            (-5.33,6.57,1.62),(-4.94,6.67,1.57),(-4.43,7.26,1.72)],
            [.055,.205,.26,.255,.16,.009],71,flat=.85,steps=9,glint=94)
        line('brow pinstripe',[(-6.76,5.89,1.14),(-6.21,6.28,1.73),(-5.4,6.67,1.77),
            (-4.97,6.74,1.68),(-4.5,7.21,1.73)],[.012,.069,.096,.046,.006],202,steps=7)
        line('nose bridge',[(-8.57,5.99,.1),(-8.12,5.93,.31),(-7.48,5.61,.36),
            (-6.94,5.83,.48),(-6.42,6.43,.59),(-5.86,6.74,.56),(-5.17,7.39,.42)],
            [.02,.14,.105,.18,.22,.15,.009],105,glint=73,steps=10)
        line('muzzle fork',[(-8.62,5.36,.96),(-8.02,5.28,1.2),(-7.36,5.02,1.14),
            (-6.9,5.16,1.07),(-6.45,5.65,1.25)],[.065,.126,.06,.1,.01],100,glint=55)
        orb('nose wing',-8.55,5.736,.73,(.489,.425,.468),68)
        # Recessed black nostril surrounded by a raised spiral viewed from front and side.
        o = V([-8.824,5.912,.997])
        a,b = norm(V([1.,0.,1.])),norm(V([.44,1.,-.44]))
        ring = [o+.357*a*np.cos(q)+.249*b*np.sin(q) for q in np.linspace(-.87*PI,1.35*PI,12)]
        line('nostril surround',ring,[.022,.09,.112,.092,.021],106,glint=54)
        orb('nose shadow',-8.838,5.925,1.01,(.199,.183,.19),6)
        line('nose fold',[(-8.866,5.82,.16),(-8.67,6.13,.37),(-8.3,6.03,.75),
             (-7.93,5.69,1),(-7.37,5.47,.935),(-6.86,5.57,1.014)],
             [.02,.086,.051,.067,.052,.015],151,steps=9,sides=4)
        line('gum',[(-8.51,3.23,.593),(-8.07,3.16,.844),(-7.51,3.12,.876),
             (-6.88,3.34,.924),(-6.43,3.82,.983),(-5.82,4.16,1.08)],
             [.12,.16,.16,.172,.21,.134],56,'jaw',steps=8,sides=5)
        line('tusk',[(-8.18,4.89,.935),(-8.22,4.48,1.012),(-8.18,4.06,1.085),
            (-7.98,3.68,1.12)],[.231,.18,.104,.009],238,sides=7,steps=6)
        line('lower fang',[(-8.54,3.22,.715),(-8.59,3.62,.788),(-8.66,3.95,.766)],
             [.168,.103,.008],222,'jaw',steps=4)
        for i in range(7):
            x = -7.83+.283*i
            y = 4.67+.14*math.cos(i*.91+.61)+.11
            h = [.39,.35,.29,.345,.32,.36,.48][i]
            z = .89+.035*i
            line('incisor'+str(i),[(x,y+.09,z),(x,y-.12,z+.024),(x+.079,y-h,z+.055)],
                 [.129,.104,.008],199,steps=2,sides=4)
            if i<6:
                low = 3.17+.029*i*i
                line('lower incisor'+str(i),[(x-.085,low-.13,.83),(x-.104,low+.06,.86),(x-.06,low+.25,.896)],
                     [.105,.074,.006],184,'jaw',steps=2,sides=4)
        for i in range(3):
            z = .11+.215*i
            line('snag'+str(i),[(-8.76,4.99,z),(-8.78,4.72,z),(-8.71,4.45+.058*i,z)],
                 [.113,.096,.005],215,sides=4)
        line('whisker',[(-8.31,5.15,1.01),(-8.83,5.12,1.47),(-9.62,4.41,2.16),
            (-10.2,3.79,3.45),(-9.66,3.06,4.56),(-8.18,3.23,5.46),
            (-6.2,4.18+.5*s,5.71),(-4,4.52+.66*s,5.48),(-2.38,5.17+.67*s,5.09),
            (-1.51,6.54+.76*s,4.94)],[.129,.097,.078,.065,.05,.016,.004],172,'whiskers',steps=32,glint=72)
        line('ribbon',[(-8.44,5.15,1.03),(-9.3,4.39,1.68),(-9.55,3.21,2.62),(-8.94,2.64,3.68),
             (-8.12,2.72,4.17),(-7.42,3.26,4.21)],[.081,.048,.036,.01],102,'whiskers',steps=14,sides=4)

        line('antler',[(-4.97,6.43,1.06),(-4.33,7.35,1.46),(-3.38,7.94,1.94),
            (-2.18,8.1,2.45),(-1.19,8.46,2.91),(-.08,9.45,3.37),(.36,10.34,3.61)],
            [.536,.49,.393,.302,.222,.113,.006],153,steps=15,sides=8,band=11,glint=87)
        line('hook tine',[(-3.17,7.92,1.97),(-2.88,8.58,2.09),(-2.91,9.28,2.03),(-2.68,9.87,2.23)],
             [.26,.212,.12,.007],177,steps=7,glint=46)
        line('lower tine',[(-2.05,8.04,2.45),(-1.24,7.94,3.02),(-.45,8.07,3.67),(.17,8.51,4.08)],
             [.189,.156,.081,.009],155,steps=7,glint=55)
        line('temple', [(-5.73,5.35,1.4),(-5.02,5.75,1.7),(-4.49,6.29,1.6),(-3.67,6.57,1.75),(-2.76,7.29,1.93)],
             [.02,.25,.226,.14,.008],115,glint=73,steps=8)
        line('ear',[(-4.38,5.82,1.23),(-3.86,6.35,2.01),(-3.31,6.97,2.73),(-2.49,7.1,3.16)],
             [.174,.49,.294,.009],62,glint=73,flat=.49,steps=6)
        # A fan of broad, creased brush locks, split by pale dry-brush edges.
        for i in range(10):
            y = 6.83-i*.33+.1*math.cos(2*i)
            length = [3.65,4.56,3.77,5.35,4.45,5.66,4.16,3.94,3.67,2.93][i]
            x = -4.99-.43*math.sin(i*.47)
            rise = (4.4-i)*.59+.32*math.sin(i*2.4)
            z = 1.17+.49*math.sin(i*.34)
            path = [[x,y,z],[x+.85,y+rise*.18+.12,z+.53],[x+length*.46,y+rise*.38-.08,z+.91],
                    [x+length*.69,y+rise*.66+.07,z+1.38],[x+length*.88,y+rise*.79-.13,z+1.69],
                    [x+length,y+rise+.34,z+2.12+.13*math.cos(i)]]
            line('flame'+str(i),path,[.18,.41,.43,.235,.154,.005],(46,80,36,67)[i%4],'mane',
                 steps=8,flat=.52,glint=77)
            edge=V(path)+V([[0,.04,.12],[0,.18,.24],[0,.16,.26],[0,.114,.15],[0,.09,.08],[0,0,0]])
            line('silvering'+str(i),edge,[.007,.08,.054,.041,.019,.003],(172,113,191)[i%3],
                 'mane',steps=7,sides=3)
        for i in range(4):
            x = -8.43+.4*i
            y = 2.97+.01*i
            z = .17+.19*i
            line('beard'+str(i),[(x,y,z),(x-.28,y-.49,z+.17),(x-.12,y-1.06,z+.42),
                 (x+.69,y-1.51,z+.75),(x+1.47,y-1.52+.21*i,z+.85),(x+2.28,y-2.07+.29*i,z+1.13)],
                 [.13,.265,.2,.15,.12,.005],(160,78,118,59)[i],'beard',flat=.68,glint=66,steps=8)
        for i in range(3):
            path = [(-6.21+.36*i,6.49+.16*i,.09+.23*i),(-5.26,7.17,.18+.29*i),
                    (-4.71,7.67,.62+.17*i),(-4.15,7.96+.4*i,.82+.26*i),(-3.71,8.82+.41*i,.71+.27*i)]
            line('poll'+str(i),path,[.09,.31,.19,.127,.006],(75,110,50)[i],'mane',glint=70,flat=.6,steps=7)
    d.stroke('head','imperial keel',[(-6.53,6.2,0),(-6.23,6.77,0),(-5.69,7.15,0),
             (-5.36,7.75,0),(-5.44,8.27,0)],[.11,.26,.23,.165,.005],191,steps=8,glint=63)


def preview(parts, filename, view, width, height, target=None, span=None, opening=-7):
    """Orthographic inspection of the actual triangle buffers with the game jaw pivot."""
    axis = norm(V(view,float))
    side = norm(np.cross(UP,axis))
    basis = np.stack([side,-np.cross(axis,side),-axis]).T
    tris, values = [], []
    for group, _, v, f, ink in parts:
        if group in ('jaw','beard'):
            a = np.radians(opening)
            p = V(PIVOT['jaw'])
            v = (v-p)@V([[np.cos(a),np.sin(a),0],[-np.sin(a),np.cos(a),0],[0,0,1]])+p
        tris.append((v@basis)[f])
        values.append(ink[f])
    tris, tones = np.concatenate(tris), np.concatenate(values).astype(float)
    lo, hi = tris.min((0,1)), tris.max((0,1))
    center = (lo+hi)*.5 if target is None else V(target)@basis
    scale = width/span if span else .91*min(width/(hi[0]-lo[0]), height/(hi[1]-lo[1]))
    tris = (tris-center)*scale+[width/2,height/2,0]
    normal = norm(np.cross(tris[:,1]-tris[:,0],tris[:,2]-tris[:,0]))
    normal *= np.where(normal[:,2:3]>0,-1,1)
    tones *= (.6+.4*np.maximum(0,normal@norm(V([-.45,-.75,-.78]))))[:,None]
    zbuf = np.full((height,width),np.inf)
    pixels = np.full((height,width),235.)
    for (a,b,c), col in zip(tris,tones):
        x0 = max(0,int(min(a[0],b[0],c[0])))
        x1 = min(width,int(max(a[0],b[0],c[0]))+1)
        y0 = max(0,int(min(a[1],b[1],c[1])))
        y1 = min(height,int(max(a[1],b[1],c[1]))+1)
        if x1<=x0 or y1<=y0: continue
        v, w = b-a, c-a
        den = v[0]*w[1]-w[0]*v[1]
        if abs(den)<1e-9: continue
        x,y = np.arange(x0,x1)+.5-a[0], np.arange(y0,y1)[:,None]+.5-a[1]
        u,t = (x*w[1]-y*w[0])/den, (y*v[0]-x*v[1])/den
        depth = a[2]+u*v[2]+t*w[2]
        dst = zbuf[y0:y1,x0:x1]
        ok = (u>=0)&(t>=0)&(u+t<=1)&(depth<dst)
        if ok.any():
            dst[ok] = depth[ok]
            pixels[y0:y1,x0:x1][ok] = col[0]+u[ok]*(col[1]-col[0])+t[ok]*(col[2]-col[0])
    Image.fromarray(pixels.astype(np.uint8)).resize((width//2,height//2),Image.Resampling.LANCZOS).save(OUT/filename)


# x/y/z, radius. One continuous centreline: rearing neck, low embracing
# foreground coil, high hoop behind the face, receding counter-curve.
ARC = V([
    [-4.61,5.07,0,1.29],[-3.17,5.78,.03,1.39],[-1.22,6.53,.21,1.41],
    [.89,6.46,.95,1.53],[2.43,5.58,2.43,1.61],[2.76,3.71,4.08,1.67],
    [1.41,2.32,5.26,1.61],[-.79,1.93,4.93,1.51],[-2.39,1.81,2.92,1.48],
    [-2.7,1.74,-.57,1.44],[-1.44,1.85,-4.32,1.42],[1.1,2.54,-6.54,1.39],
    [4.43,4.39,-7.32,1.35],[6.46,7.59,-7.5,1.31],[6.89,11.19,-6.17,1.28],
    [6.14,13.72,-3.12,1.25],[5.31,14.54,.48,1.21],[5.85,13.53,4.01,1.18],
    [7.55,10.99,6.61,1.12],[9.57,7.32,7.04,1.07],[12.42,4.75,5.32,1.01],
    [15.82,4.04,1.81,.96],[18.82,4.84,-1.85,.91],[20.11,7.75,-3.94,.82],
    [19.35,10.39,-4.15,.74],[17.57,11.56,-2.65,.65],[16.66,11.27,-.36,.56],
    [17.02,10.13,1.85,.49],[19.28,9.27,3.28,.41],[22.19,9.56,3.45,.34],
    [24.46,11.14,2.64,.25],[25.81,12.95,1.15,.12]])


class Spine:
    def __init__(self):
        data = curve(ARC,np.linspace(0,1,2200))
        dist = np.r_[0, np.cumsum(np.linalg.norm(np.diff(data[:,:3],axis=0),axis=1))]
        self.length = dist[-1]
        self.arc = np.linspace(0,self.length,1200)
        self.p = np.stack([np.interp(self.arc,dist,c) for c in data.T],-1)
        self.t, self.n, self.b = transport(self.p[:,:3], UP)

    def sample(self, distance):
        k = np.clip(distance/self.length*(len(self.arc)-1),0,len(self.arc)-1.00001)
        i = np.int32(k)
        def lerp(arr):
            return arr[i]+(arr[i+1]-arr[i])*(k-i)[...,None]
        pr = lerp(self.p)
        return pr[...,:3],pr[...,3:],lerp(self.t),lerp(self.n),lerp(self.b)


def body(d, path):
    lod = d.lod
    count = (326,210,128)[lod]
    n = (24,16,12)[lod]
    u = np.linspace(0,path.length,count)
    p,r,t,up,side = path.sample(u)
    a = np.arange(n)*2*PI/n
    normal = up[:,None]*np.cos(a)[:,None]+side[:,None]*np.sin(a)[:,None]
    d.grid('body','unbroken trunk',p[:,None]+normal*r[:,None],17+12*(1-np.cos(a)),cap=True)
    d.stations['unbroken trunk'] = np.r_[np.repeat(u,n),u[0],u[-1]]
    # Each row of scallops overlaps the previous row and is staggered by half
    # a scale. A dark groove, a soft shoulder and a pearl edge share vertices.
    rows, cols, along, across = [(125,16,3,5),(99,13,2,4),(78,10,2,3)][lod]
    u = np.linspace(0,1,rows+1)
    stations = path.length*(1.36*u-.36*u*u)
    j,i,h,w = np.meshgrid(np.arange(rows), np.arange(cols),np.linspace(0,1,along+1),
                          np.linspace(-1,1,across+1),indexing='ij')
    scallop = (1-w*w)**.68
    theta = (i+.5*(j%2)+.493*w)*2*PI/cols
    spacing = stations[j+1]-stations[j]
    s = stations[j]+spacing*(-.02+h*(.89+.43*scallop))
    center,radius,_,n,b = path.sample(s)
    outward = n*np.cos(theta[...,None])+b*np.sin(theta[...,None])
    ridge = (1-w*w)*np.sin(PI*h*.82)
    v = center+radius*(1.012+.076*ridge+.029*h)[...,None]*outward
    # Blue-black back to a light, segmented underside. No continuous white rings.
    ventral = np.maximum(0,-np.cos(theta))**5
    tint = 11*np.sin(j*19+i*32)+6*np.cos(j*3-i*9)
    color = (28+tint+69*ridge+43*h**5+ventral*111)*(1-.34*abs(w)**6)
    v = v.reshape(rows*cols,along+1,across+1,3)
    color = color.reshape(rows*cols,along+1,across+1)
    tiles = faces(along+1,across+1,False)
    for row in range(rows):
        idx = slice(row*cols,(row+1)*cols)
        f = tiles+np.arange(cols)[:,None,None]*(along+1)*(across+1)
        d.parts.append(('body','lamella %03d'%row,v[idx].reshape(-1,3),f.reshape(-1,3),
                        color[idx].clip(5,246).astype('u1').flatten()))
        d.stations['lamella %03d'%row] = s[row].flatten()
    # Flame crests swept towards the tail, rooted in the dorsal surface.
    for k, distance in enumerate(np.linspace(1.8,path.length-2, (60,51,42)[lod])):
        p,r,t,n,b = path.sample(distance)
        size = r[0]*(1.02+.2*np.sin(k*3.43))
        base = p+.87*r*n
        a = n+.17*b*math.sin(k*1.6)
        points = [base,base+size*(.25*t+.44*a),base+size*(.64*t+.73*a),
                  base+size*(1.13*t+.83*a),base+size*(1.64*t+1.34*a)]
        d.stroke('body','wave crest %d'%k,points,size*V([.2,.31,.21,.113,.007]),
                 53,up=n,flat=.42,glint=105,steps=5,sides=4)
        # Each spike is rigidly rooted on the correct coil, even where two coils touch.
        d.stations[d.parts[-1][1]] = np.full(len(d.parts[-1][2]),distance)
        if lod<2 or k%3==0:
            d.stroke('body','crest splinter %d'%k,[base,base+size*(.1*t+.57*n),
                base+size*(.24*t+.99*n),base+size*(.72*t+1.39*n)],size*V([.085,.15,.09,.005]),
                113,up=n,flat=.48,sides=3)
            d.stations[d.parts[-1][1]] = np.full(len(d.parts[-1][2]),distance)
    # Brush tail is a cluster of distinct flowing, folded vanes.
    p,r,t,n,b = path.sample(path.length-.77)
    PIVOT['tail'] = p.tolist()
    for i in range(-6,7):
        a = i*.46
        radial = n*np.cos(a)+b*np.sin(a)
        m = .52+.26*math.sin(i*2.9)
        f = t*(1.11+.38*math.sin(i*4.71)+.14*math.cos(i))
        d.stroke('tail','flying silk %d'%i,[p,p+.89*t+.27*radial,p+1.61*t+m*radial,
            p+2.52*f+1.1*m*radial+.47*n,p+3.7*f+1.65*m*radial+.68*n+.51*b,
            p+4.88*f+2.25*m*radial+.45*n+1.81*b,p+5.78*f+2.31*m*radial+2.33*b-.25*n],
            [.102,.21,.29,.21,.17,.114,.008],(40,88,151)[i%3],up=radial,glint=78,flat=.55,steps=12,sides=4)


def paws(d, path):
    # Shoulder, folded elbow, wrist and palm centre are individually posed.
    for limb,s,dist,elbow,wrist,palm in [
            ('fore', 1,9.9,[3.39,4.51,6.5],[.12,5.29,7.43],[-1.99,4.89,7.92]),
            ('fore',-1,6.4,[1.22,4.34,-1.94],[-2.18,4.79,-3.64],[-4.85,4.21,-5.31]),
            ('hind', 1,59.2,[10.81,9.31,8.39],[10.24,7.24,9.17],[8.51,6.35,9.42]),
            ('hind',-1,68.4,[13.22,3.71,-.21],[12.91,2.45,-2.9],[11.24,2.19,-4.63])]:
        shoulder = path.sample(dist)[0]
        group = limb+'_leg_'+str(s)
        PIVOT[group] = shoulder.tolist()
        e,w,p = (V(q,float) for q in [elbow,wrist,palm])
        g = 1 if limb=='fore' else .78
        d.stroke(group,'sinew',[shoulder,(shoulder+e)*.5+.41*UP,e,(e+w)*.5-.13*UP,w,p],
                 g*V([.85,.93,.64,.73,.45,.64]),67,sides=8,steps=13,glint=41)
        d.pearl(group,'palm',p,[.93*g,.54*g,1.08*g],72)
        forward = norm((p-w)*[1,0,1])
        right = np.cross(forward,UP)*s
        for i in range(5):
            a = (i-1.73)*.53
            direction = forward*math.cos(a)+right*math.sin(a)
            base = p+g*(.23*forward+(i-2)*.35*right)
            knuckle = base+g*(direction*.73+UP*(.12+.1*math.sin(i)))
            tip = knuckle+g*(direction*(.58-.04*abs(i-2))-.31*UP)
            d.stroke(group,'finger %d'%i,[base,knuckle,.5*(tip+knuckle)+.06*UP,tip],
                     g*V([.35,.319,.25,.245]),88,steps=4,sides=5,glint=39)
            d.stroke(group,'hook %d'%i,[tip-.18*g*direction,tip+.29*g*direction-.13*g*UP,
                     tip+.44*g*direction-.51*g*UP,tip+.33*g*direction-.95*g*UP],
                     g*V([.215,.18,.108,.006]),216,steps=4,sides=5,glint=39)
            d.stroke(group,'tendon %d'%i,[p+.48*g*UP,knuckle+.28*g*UP,tip+.19*g*UP],
                     g*V([.05,.108,.019]),134,sides=3)
        for i in range(4):
            a = i*.42
            root = e*(1-a*.61)+w*a*.61+.34*g*UP+.27*s*SIDE
            lift = UP*(1.61-.16*i)+SIDE*.35*s
            d.stroke(group,'elbow flame %d'%i,[root,root+g*(.39*lift-.57*forward),
                     root+g*(.57*lift-1.62*forward),root+g*(lift-2.21*forward)],
                     g*V([.27,.35,.18,.007]),58,glint=87,flat=.58,steps=5,sides=4)
        for i in range(6):
            base = e+(w-e)*((i+1)/8)
            d.stroke(group,'scute %d'%i,[base+.48*g*UP-.41*g*right,base+.69*g*UP,
                     base+.55*g*right,base-.45*g*UP],g*V([.08,.142,.12,.01]),108,glint=39,sides=4)


def sculpt(lod):
    d = Carving(lod)
    spine = Spine()
    mask(d)
    body(d,spine)
    paws(d,spine)
    return d.parts


def blockbench(parts):
    """One embedded gradient for vertex tones, with independently editable plates and locks."""
    def uid(key):
        return str(uuid.uuid5(uuid.NAMESPACE_URL, 'tnc:panlong/'+key))
    texture = io.BytesIO()
    Image.fromarray(np.tile(np.arange(256,dtype=np.uint8),(16,1))).convert('RGB').save(texture,format='PNG')
    elements, groups = [], {name:[] for name in PIVOT}
    for group,name,v,f,shades in parts:
        ident = uid(group+'/'+name)
        groups[group].append(ident)
        keys = ['v'+str(i) for i in range(len(v))]
        faceset = {}
        for i,tri in enumerate(f.tolist()):
            order = [keys[k] for k in tri]
            uv = [[int(shades[k])+.5,y] for k,y in zip(tri,(2,13,5))]
            if uv[0][0]==uv[1][0]==uv[2][0]:
                uv[2][0] -= .25
            faceset['f'+str(i)] = dict(vertices=order,uv=dict(zip(order,uv)),texture=0)
        elements.append(dict(type='mesh',name=name,uuid=ident,origin=[0,0,0],rotation=[0,0,0],
                             vertices=dict(zip(keys,(v*16).round(5).tolist())),faces=faceset,
                             export=True,visibility=True,locked=False,autouv=0))
    outliner = [dict(name=g,uuid=uid(g),origin=(V(PIVOT[g])*16).round(5).tolist(),
                     rotation=[0,0,0],children=children,isOpen=False,visibility=True,export=True)
                for g,children in groups.items()]
    assert len(set(e['uuid'] for e in elements))==len(elements)
    doc = dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),
               name='玄墨天龍 · 抱月',model_identifier='ink_panlong',resolution=dict(width=256,height=16),
               elements=elements,outliner=outliner,animations=[],display={},
               textures=[dict(name='sumi.png',id='0',uuid=uid('sumi'),mode='bitmap',saved=False,
                              width=256,height=16,uv_width=256,uv_height=16,
                              source='data:image/png;base64,'+base64.b64encode(texture.getvalue()).decode())])
    (OUT/'ink_panlong.bbmodel').write_text(json.dumps(doc,ensure_ascii=False,separators=(',',':')),encoding='utf-8')


def export():
    from ink_panlong_rig import bake
    bake()
    rigs = [sculpt(i) for i in range(3)]
    raw = bytearray(struct.pack('>4siii',b'IDM1',1,len(PIVOT),3))
    totals = [0,0,0]
    for group,center in PIVOT.items():
        raw.extend(struct.pack('>H',len(group))+group.encode()+struct.pack('>fff',*center))
        for lod,rig in enumerate(rigs):
            chunks = []
            for key,name,v,f,intensity in rig:
                if key!=group:
                    continue
                assert np.isfinite(v).all() and (f>=0).all() and f.max()<len(v), name
                packed = np.empty(len(v),dtype=[('point','>f4',3),('ink','u1',4)])
                packed['point'] = v
                packed['ink'][:,:3] = intensity[:,None]
                packed['ink'][:,3] = 255
                chunks.append(packed[f].tobytes())
            assert chunks,group
            stream = b''.join(chunks)
            raw.extend(struct.pack('>i',len(stream)//16)+stream)
            totals[lod] += len(stream)//48
    assert totals[2]<34000 and totals[2]<totals[1]<totals[0]<180000, totals
    v = np.concatenate([p[2] for p in rigs[0]])
    stats = dict(triangles=totals,parts=len(rigs[0]),bounds=[v.min(0).round(3).tolist(),v.max(0).round(3).tolist()],
                 groups=list(PIVOT),default_lod=2)
    print(stats,flush=True)
    TARGET.write_bytes(raw)
    (OUT/'stats.json').write_text(json.dumps(stats,indent=2),encoding='utf-8')
    blockbench(rigs[0])
    return rigs[2]


if __name__=='__main__':
    OUT.mkdir(exist_ok=True,parents=True)
    rig = sculpt(2) if '--inspect' in sys.argv else export()
    preview(rig,'panlong.png',[-.88,.23,.78],3040,2220,opening=1)
    preview(rig,'snarl.png',[-.58,.04,1],2560,1840,[-4.49,5.54,0],15.9,17)
    preview(rig,'summon.png',[-1,-.25,.08],2130,2020)
    preview(rig,'silhouette.png',[-.27,.04,1],2600,1570)
