import numpy as np
import random
from PIL import Image,ImageDraw
def sky(pack,name):
    amber=name=='pasture'
    # Seamless midnight canopy, no baked slots
    r=random.Random(421 if amber else 183)
    w,h=1600,1000
    y,x=np.mgrid[:h,:w]/h
    z=np.exp(-((x-.74)**2*2+(y-.54)**2*6))
    a=np.zeros((h,w,3))+[6,12,27]+z[:,:,None]*([71,34,10] if amber else [13,50,47])
    for j in range(4):
        curve=.29+.11*np.sin(x*5+j*.3)+.04*np.sin(x*11+j*.6)
        a+=np.exp(-abs(y-curve)*15)[:,:,None]*([8,4,1] if amber else [1,6,4])
    if name=='realm':
        dx=x-1.18
        dy=y-.28
        radius=np.hypot(dx,dy)
        theta=np.arctan2(dy,dx)
        arc=radius-.139
        rays=.74+.12*np.cos(theta*23)+.09*np.cos(theta*41+radius*45)
        a=a[:,:,[2,0,1]]*.65+[3,3,11]
        a+=np.exp(-radius*3)[:,:,None]*[97,31,38]
        a+=(np.exp(-np.abs(arc)*19)*rays)[:,:,None]*[168,86,20]
        a[radius<.139]*=.17
        a+=np.exp(-abs(arc)*380)[:,:,None]*[230,180,83]
        a=np.clip(a,0,255)
    im=Image.fromarray(a.astype('uint8'))
    dr=ImageDraw.Draw(im,'RGBA')
    for i in range(1150):
        u,v=r.randrange(w),r.randrange(h)
        dr.point((u,v),(206,255,211,r.randrange(40,180)))
        if not i%35:
            for axis in (0,1):
                dr.line((u-axis*4,v-(1-axis)*4,u+axis*4,v+(1-axis)*4),(255,214,132,170))
    for j,c in enumerate(['#392231','#21182a','#100f1e'] if amber else ['#102836','#0a1b28','#06101e']):
        for u in range(-30,w+30,9):
            v=int(h-65-j*-31-(abs(u-800)/800)**3*170-r.uniform(0,95))
            dr.rectangle((u,v,u+3,h),c)
            for i in range(6):
                b=v+18*i
                m=7+i*4
                dr.polygon([(u,b),(u-m,b+42),(u+m,b+42)],c)
    for u in (17,w-18):
        for v in (17,h-18):
            dx=1 if u<800 else -1
            dy=1 if v<500 else -1
            dr.line([(u,v+dy*90),(u,v),(u+dx*145,v)],'#c49455',2)
            for i in range(4):
                b=u+dx*(10+13*i);e=v+dy*(10+8*i)
                dr.polygon([(b,e),(b+dx*19,e+dy*2),(b+dx*25,e+dy*12),(b+dx*8,e+dy*10)],'#699b88')
    im.save(pack/f'kubejs/assets/tnc/textures/quest/{name}.png')
