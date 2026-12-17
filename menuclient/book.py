"""Offline 3D renderer. No graphics driver / Python dependencies in the client."""
from pathlib import Path
import sys, struct, io
import moderngl as gl
import numpy as np
from math import *
from PIL import Image

ctx=gl.create_standalone_context(require=330)
W,H=1920,1080
res=(2560,1440)
hdr=ctx.texture(res,4,dtype='f2')
scene=ctx.framebuffer([hdr],ctx.depth_renderbuffer(res))
final=ctx.simple_framebuffer((W,H),components=3)
textures=[]
for i,name in enumerate(['library','cover','paper']):
    im=Image.open('art/'+name+'.png').convert('RGB')
    tex=ctx.texture(im.size,3,im.tobytes())
    tex.build_mipmaps()
    tex.repeat_x=tex.repeat_y=False
    tex.anisotropy=8
    tex.use(i)
    textures.append(tex)
quad="""#version 330
out vec2 uv;
void main(){
    uv=vec2((gl_VertexID<<1)&2,gl_VertexID&2);
    gl_Position=vec4(uv*2-1,0,1);
}"""
def screen(frag):
    p=ctx.program(vertex_shader=quad,fragment_shader='#version 330\nin vec2 uv;out vec4 col;uniform float t;uniform sampler2D img;\n'+frag)
    return p,ctx.vertex_array(p,[])
bg,bgmesh=screen("""
void main(){
    vec2 p=vec2(uv.x,1-uv.y);
    float k=smoothstep(0.,4.8,t);
    vec3 c=texture(img,(p-.5)*(1.-k*.08)+vec2(.5,.5+.038*k)).rgb;
    c*=.78-.29*k;
    c+=vec3(1.,.46,.12)*(.22+.03*sin(t*13.)+.018*sin(t*29.))*exp(-length((p-vec2(.05,.22))*vec2(6,4)));
    c+=vec3(.35,.11,.72)*(.29+.1*sin(4.*t))*exp(-length((p-vec2(.945,.25))*vec2(7,4)));
    col=vec4(c,1);
}""")
post,postmesh=screen("""
void main(){
    vec3 c=textureLod(img,uv,.42).rgb;
    for(int i=2;i<9;i++){
        vec3 l=textureLod(img,uv,float(i)).rgb;
        c+=max(l-.57,vec3(0.))*.19;
    }
    c*=1.03-.76*dot(uv-.5,uv-.5);
    c=mix(c,vec3(1.,.966,.89),smoothstep(4.94,5.48,t));
    col=vec4(c,1.);
}""")
post['img']=3
mat=ctx.program(vertex_shader="""#version 330
uniform mat4 vp;
in vec3 pos;
in vec2 st;
in float surface;
out vec3 world;
out vec2 uv;
flat out int kind;
void main(){
    gl_Position=vp*vec4(pos,1);
    world=pos;uv=st;kind=int(surface);
}""",fragment_shader="""#version 330
flat in int kind;
in vec2 uv;
in vec3 world;
out vec4 col;
uniform vec3 eye;
uniform sampler2D cover,paper;
uniform float t;
void main(){
    vec3 n=normalize(cross(dFdx(world),dFdy(world)));
    vec3 v=normalize(eye-world);
    vec3 l=normalize(vec3(-4,4,1)-world);
    float light=max(0.,dot(n,l));
    vec3 warm=vec3(1.,.73,.4), cold=vec3(.47,.62,1.);
    vec3 illum=.22+warm*light*.62+cold*(.29+.32*max(0.,dot(n,normalize(vec3(.7,1,-1)))));
    vec3 c;
    float spec=pow(max(0.,dot(n,normalize(v+l))),21.);
    if(kind==0){
        float d=length(max(abs(world.xz-vec2(1.54*(1.-smoothstep(1.,1.84,t)),0))-vec2(1.5+1.54*smoothstep(1.,1.84,t),2.04),0.));
        col=vec4(.012,.005,.018,.86*exp(-4.*d));return;
    }else if(kind==1){
        c=texture(cover,uv).rgb;
        float m=smoothstep(.03,.38,c.r-c.b);
        float bevel=length(vec2(dFdx(c.r),dFdy(c.r)));
        float shine=exp(-pow(abs(uv.x-.3*uv.y-(t-.25)*.91)*8.,2.));
        c=c*(illum+.12)+warm*m*(shine*.57+spec+.24*bevel);
        float d=length((uv-.5)*vec2(1.,1.18));
        float pulse=smoothstep(.14,.94,t)*(1.-smoothstep(1.25,1.85,t));
        c+=vec3(.72,.26,1.6)*pulse*exp(-d*13.)*2.4;
    }else if(kind==2){
        vec2 u=vec2(.5+(gl_FrontFacing?.5:-.5)*uv.x,uv.y);
        c=texture(paper,u).rgb;
        if(t<3.15 && abs(n.y)<.92){
            float cut=smoothstep(.08,.43,1.-abs(n.y));
            c=mix(c,texture(paper,vec2(.078+uv.x*.32,.923+fract(uv.y*6.)*.048)).rgb,.7*cut);
        }
        float fold=1.-.49*exp(-uv.x*15.);
        float a=length(vec2((uv.x-.5)*.76,uv.y-.46));
        float magic=smoothstep(2.36,4.4,t);
        float lines=1.-smoothstep(.09,.42,c.r);
        c*=illum*fold*(.83-.32*magic);
        c+=vec3(.94,.52,.19)*lines*magic*exp(-a*3.7);
        float flash=smoothstep(.69,1.4,t)*(1.-smoothstep(1.95,3.25,t));
        c+=vec3(.66,.27,1.34)*flash*(.09+.76*exp(-abs(world.x)*1.42)+.27*exp(-a*5.));
        c+=vec3(.63,.27,1.02)*(.27+.22*sin(t*3.))*exp(-a*4.)*smoothstep(.6,1.5,t);
        c+=vec3(.9,.6,.25)*smoothstep(4.27,5.15,t)*exp(-length(world.xz)*.75);
    }else if(kind==3){
        float k=uv.y*93.;
        float h=fract(sin(floor(k)*87.2)*1342.);
        c=vec3(.99,.79,.49)*(.58+.57*h+.09*sin(6.28*k))*(illum+.19);
        c+=warm*.16*spec;
    }else if(kind==4){
        c=vec3(.044,.054,.15)*illum;
        if(uv.y<.115||uv.y>.885||uv.x<.09||uv.x>.91)
            c=warm*(.35+.38*light+.6*spec+.14*sin(uv.y*12.56));
    }else{
        c=vec3(.06,.08,.21)*illum;
        if(abs(world.z)>2.105){float d=length(world.xy-vec2(0,.6));c=vec3(.065,.05,.128)*(.6+.38*cos(d*76.));if(abs(d-.51)<.018||d<.115||d>.566)c=warm*.82;}else if(abs(world.z)>1.94||abs(abs(world.z)-1.39)<.052||abs(abs(world.z)-.48)<.036)
            c=warm*(.4+.3*light+spec);
    }
    col=vec4(c,1.);
}""")
mat['cover']=1
mat['paper']=2
def mesh(program,fmt,*attrs):
    b=ctx.buffer(reserve=12000000,dynamic=True)
    return b,ctx.vertex_array(program,[(b,fmt,*attrs)])
vb,vao=mesh(mat,'3f 2f 1f','pos','st','surface')
def smooth(a,b,x):
    k=min(1,max(0,(x-a)/(b-a)))
    return k*k*(3-2*k)
def unit(v):return v/np.linalg.norm(v)
def camera(t):
    k=smooth(.55,2.65,t)
    rush=smooth(4.26,5.52,t)
    ang=radians(33+26*smooth(.5,3.7,t)+22*rush)
    az=radians(26-31*smooth(0,4,t)+7*rush)
    center=np.array([1.46*(1-k)+.28*sin(k*pi),.7+.91*sin(k*pi)-.22*k+.65*rush,0])
    distance=7.88+.94*k+1.72*sin(pi*k)+.79*exp(-((t-2.25)/.39)**2)-.5*smooth(2.7,4.5,t)-5.2*rush
    z=np.array([cos(ang)*sin(az),sin(ang),cos(ang)*cos(az)])
    eye=center+distance*z
    x=unit(np.cross([0,1,0],z));y=np.cross(z,x)
    view=np.eye(4);view[:3,:3]=[x,y,z];view[:3,3]=-view[:3,:3]@eye
    proj=np.array([[2.52*9/16,0,0,0],[0,2.52,0,0],[0,0,-1.005,-.2],[0,0,-1,0]])
    return (proj@view).T.astype('f4').tobytes(),eye

def face(a,b,c,d,m):
    p=(*a,0,0,m);q=(*b,1,0,m);r=(*c,1,1,m);s=(*d,0,1,m)
    vertices.extend([p,s,r,p,r,q])
def rot(a,x,h,z):
    return (x*cos(a)-h*sin(a),.60+x*sin(a)+h*cos(a),z)
def slab(a,w,d,h1,h2,m):
    def corners(h):
        return [rot(a,x,h,z) for x,z in [(0,-d),(w,-d),(w,d),(0,d)]]
    lo,hi=corners(h1),corners(h2)
    face(*lo,m);face(*hi,m)
    for j in range(4):
        face(lo[j-1],lo[j],hi[j],hi[j-1],4)
def drawbook(t):
    face((-8,0,-6),(8,0,-6),(8,0,6),(-8,0,6),0)
    slab(0,3.14,2.12,-.593,-.45,1)
    a=pi*smooth(.47,2.46,t)
    slab(a,3.14,2.12,.45,.593,1)
    for j in range(32):
        def spine(i,z):return (.588*cos(pi/2+a+(pi-a)*i/32),.60+.588*sin(pi/2+a+(pi-a)*i/32),z)
        face(spine(j,-2.11),spine(j,2.11),spine(j+1,2.11),spine(j+1,-2.11),5)
        for z in [-2.11,2.11]:face((0,.6,z),spine(j,z),spine(j+1,z),(0,.6,z),5)
    # Each leaf is a curved mesh with its own hinge phase and free-edge lag.
    for j in range(19):
        fixed=j==18
        f=0 if fixed else smooth(.91+j*.059,2.06+j*.059,t)
        h=-.453 if fixed else .425-j*.0237
        thick=.45 if fixed else .02368
        a=f*pi
        def strip(u):
            b=a-.50*sin(a)*u
            arch=(.113*sin(pi*u)**.7+.049*sin(2*pi*u))*((1 if fixed else -f)*smooth(1.6,3.2,t))
            return [rot(b,3.008*u,h+v+arch,z) for v,z in [(0,-2.015),(0,2.015),(thick,-2.015),(thick,2.015)]]
        prev=strip(0.)
        for k in range(1,41):
            now=strip(k/40)
            for side in [0,1]:face(prev[side],now[side],now[2+side],prev[2+side],3)
            for side in [0,2]:
                p,q,r,s=[(*pts[side+v],u/40,v,2) for pts,u,v in [(prev,k-1,0),(now,k,0),(now,k,1),(prev,k-1,1)]]
                vertices.extend([p,s,r,p,r,q])
            prev=now
        face(now[0],now[1],now[3],now[2],3)


fx=ctx.program(vertex_shader="""#version 330
in vec3 pos;
in vec3 rgb;
in float radius;
in float code;
out vec3 tint;
flat out int type;
uniform mat4 vp;
void main(){
    gl_Position=vp*vec4(pos,1.);
    gl_PointSize=clamp(radius*1800./gl_Position.w,1.,1900.);
    tint=rgb;type=int(code);
}""",fragment_shader="""#version 330
flat in int type;in vec3 tint;out vec4 col;
float segment(vec2 p,vec2 a,vec2 b){
    vec2 ab=b-a;return length(p-a-ab*clamp(dot(p-a,ab)/dot(ab,ab),0.,1.));
}
void main(){
    vec2 p=(gl_PointCoord-.5)*2.;
    float r=length(p);
    if(r>1.)discard;
    float f=exp(-6.*r*r);
    vec3 c=tint*f;
    if(type==1){
        float crossbeam=pow(max(0.,1.-abs(p.x)*abs(p.y)*135.),4.)*pow(1.-r,2.);
        c=tint*(.4*f+1.8*crossbeam+2.*exp(-110.*r*r));
    }else if(type>1){
        float a=atan(p.y,p.x);
        float ring=min(abs(r-.82),abs(r-.94));
        ring=min(ring,max(abs(r-.88)-.052,abs(sin(14.*a))*.21));
        float d=1.;
        if(type==2){
            vec2 q=vec2(abs(p.x),p.y);
            d=min(segment(q,vec2(0,-.55),vec2(.29,.02)),abs(length(p-vec2(0,.16))-.32)+max(0.,.02-p.y));
        }else if(type==3){
            d=abs(length(p*vec2(1.,.76)+vec2(.11*sin(6.*p.y),.0))-(.32+.15*p.y));
            d=min(d,abs(length(p-vec2(0,.22))-.116));
        }else if(type==4){
            d=min(segment(p,vec2(.18,-.56),vec2(-.31,.04)),segment(p,vec2(.3,-.04),vec2(-.18,.56)));
            d=min(d,segment(p,vec2(-.31,.04),vec2(.3,-.04)));
        }else if(type==5){
            d=abs(r-(.33+.11*sin(3.*a+r*7.)));
            d=min(d,abs(r-.08));
        }else if(type==6){
            d=min(segment(vec2(abs(p.x),p.y),vec2(0,-.45),vec2(.46,.37)),segment(p,vec2(-.46,.37),vec2(.46,.37)));
            d=min(d,segment(p,vec2(-.38,.12),vec2(.38,.12)));
        }else if(type==7){
            d=min(abs(r-.25),max(abs(r-.455)-.105,abs(sin(4.*a))*.33));
        }else{
            d=abs(max(r-.45,-length(p-vec2(.22,-.16))+.42));
        }
        c=tint*(.14*f+.93*exp(-ring*75.)+2.6*exp(-d*37.));
    }
    col=vec4(c,1.);
}""")
buf,sprites=mesh(fx,'3f 3f 1f 1f','pos','rgb','radius','code')
colors=np.array([[.055,.62,1.],[1.,.13,.032],[.45,.28,1.],[.036,1.,.53],[1.,.48,.04],[1.,.88,.43],[.8,.105,1.]])
def effects(t):
    rng=np.random.default_rng(1717)
    gold=np.array([1.,.65,.21])
    purple=np.array([.54,.16,1.])
    white=np.array([1.,.91,.62])
    dots=[]
    def put(p,c,r,amp,typ=0):
        if amp>.001 and r>0:dots.append((*p,*(c*amp),r,typ))
    for i in range(460):
        x,y,z=rng.uniform([-5,0,-4],[5,4,3])
        p=(x+.16*sin(2*t+i),(y+.29*t)%4,z)
        put(p,gold if i%3 else purple,.024+.043*(i%4==0),1.18*(.52+.48*sin(i+3*t)),int(i%7==0))
    base=pi*smooth(.47,2.46,t)
    jewel=rot(base,1.57,.604,0)
    glow=smooth(.04,.88,t)*(1-smooth(1.15,1.64,t))
    put(jewel,purple,2.2,glow*.65)
    put(jewel,white,.85,glow,1)
    for i in range(180):
        a=2*pi*i/180+t
        put(rot(base,1.16*cos(a)+1.57,.608,1.16*sin(a)),gold,.055,glow*.65*(.5+.5*cos(7*a+4*t)))
    for j in range(420):
        k=smooth(.78,1.65,t)*(1-smooth(2.1,3.32,t))
        a=j*2.39996
        y=(j*.121+t*.64)%1
        r=.26+y*(.72+.45*sin(j))
        put((r*cos(a+t*2),.75+2.45*y,r*sin(a+t*2)),purple if j%3 else white,.056 if j%4 else .136,k*(1-y)*1.47,1)
    put((0,1.15,0),purple,3.35,k*.61)
    for x in [-1.5,1.5]:
        k=smooth(.85,2.48,t)*(1-smooth(3.,4.12,t))
        put((x,1.,0),purple,3.,k*.42)
        for j in range(105):
            a=j*2*pi/105+t*(1 if x>0 else -1)
            put((x+1.18*cos(a),.92,1.18*sin(a)),gold,.046,k*.84)
    collapse=smooth(4.32,5.15,t)
    def orb(i,v):
        q=smooth(2.34+i*.158,3.02+i*.158,v)
        k=smooth(4.32,5.15,v)
        a=2*pi*i/7-pi/2+(1-q)*.8+.32*(v-3.87)+k*3.3
        x=(1-q)*(1.48 if i in [0,1,2,3] else -1.48)+q*1.87*cos(a)*(1-k)
        z=(1-q)*(-.14)+q*(1.68*sin(a)+.4)*(1-k)
        return np.array([x,.8+q*(.64+.09*sin(i+t*4))+.22*k,z])
    for i,c in enumerate(colors):
        b=2.34+i*.158
        life=smooth(b,b+.32,t)
        pos=orb(i,t)
        put(pos,c,1.45,life*.36)
        put(pos,c,.65,life*(1-collapse),i+2)
        put(pos,c,.54,life*(collapse*.34+1-smooth(b+.23,b+.61,t)),1)
        for j in range(134):
            delay=j/210
            q=orb(i,t-delay)
            r=delay*.12
            q+=r*np.array([sin(i+delay*28),cos(i+delay*36),sin(delay*32)])
            amp=smooth(b,b+.2,t-delay)*(1-delay*1.48)
            put(q,c,.047,amp*(.078+collapse*.15))
            if j%2==0:put(q+rng.normal(size=3)*(.08+delay*.32),c,.027+.03*rng.random(),amp*.91,1)
    # Celestial dial and seven rays traced in air.
    bright=smooth(3.18,4.19,t)*(1-smooth(4.8,5.3,t))
    radius=2.26*(1-.84*collapse)
    for j in range(768):
        a=j*2*pi/768+t*.22
        put((radius*cos(a),1.22,.39+radius*.91*sin(a)),gold,.038,bright*.63)
        if j%6==0:
            for r in [1.026,1.036,1.046]:
                put((r*radius*cos(a),1.22,.39+r*radius*.91*sin(a)),gold,.024,bright*.93)
        if j%12==0:put((radius*cos(a),1.22,.39+radius*.91*sin(a)),gold,.15,bright*.6,1)
    for i in range(7):
        a=orb(i,t);b=orb((i+3)%7,t)
        for v in np.linspace(0,1,115):
            put(a+(b-a)*v,gold,.032,bright*.86)
    center=(0,1.64,0)
    put(center,white,1.2,bright,1)
    put(center,gold,1.8+collapse*4,collapse**4*.56)
    put(center,white,1.+collapse*5,collapse**6*1.21,1)
    data=np.array(dots,dtype='f4')
    buf.write(data)
    sprites.render(gl.POINTS,vertices=len(data))

def render(t):
    vp,eye=camera(t)
    scene.use();scene.clear()
    ctx.enable_only(0)
    bg['t']=t;bgmesh.render(vertices=3)
    ctx.enable_only(gl.DEPTH_TEST|gl.BLEND)
    ctx.blend_func=gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA
    vertices.clear()
    drawbook(t)
    vb.write(np.array(vertices,dtype='f4'))
    mat['vp'].write(vp);mat['t']=t;mat['eye'].value=tuple(eye)
    vao.render(vertices=len(vertices))
    ctx.enable_only(gl.BLEND|gl.PROGRAM_POINT_SIZE|gl.DEPTH_TEST)
    scene.depth_mask=False
    ctx.blend_func=gl.ONE,gl.ONE
    fx['vp'].write(vp)
    effects(t)
    scene.depth_mask=True
    final.use();ctx.enable_only(0)
    hdr.use(3);hdr.build_mipmaps()
    post['t']=t;postmesh.render(vertices=3)
    return Image.frombytes('RGB',(W,H),final.read(components=3),'raw','RGB',0,-1)

vertices=[]
Path('build/film').mkdir(exist_ok=True,parents=True)
if len(sys.argv)>1:
    for sec in sys.argv[1:]:
        render(float(sec)).save('build/check'+sec+'.jpg',quality=93)
else:
    with open('build/film/intro.bin','wb') as f:
        for i in range(180):
            jpg=io.BytesIO()
            render(i/30).save(jpg,format='JPEG',quality=90,subsampling=2)
            f.write(struct.pack('>I',jpg.tell()))
            f.write(jpg.getvalue())
