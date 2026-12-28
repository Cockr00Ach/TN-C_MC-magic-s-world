from PIL import Image,ImageDraw,ImageFont
from pathlib import Path as P
import numpy as np,random,math,json,re,sys
A=P('src/main/resources/assets/tnc')
out=A/'textures/quest/dawn'
out.mkdir(parents=True,exist_ok=True)
sheet=Image.new('RGB',(1120,180),'#101827')
for i,h in enumerate([177,212,265,38,195,325,12],1):
 import colorsys
 def tint(v,s=.8,t=0):return tuple(round(255*x) for x in colorsys.hsv_to_rgb(((h+t)%360)/360,s,v))
 im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
 def gem(x,y,w,r):
  a,b,c,e,f,g=(x,y-r),(x+w,y-r//3),(x+w-2,y+r//2),(x,y+r),(x-w+2,y+r//2),(x-w,y-r//3)
  l,m,n=(x-w//2,y-r//3),(x+2,y+r//3),(x+w//2,y-r//3)
  d.polygon([a,b,c,e,f,g],tint(.25))
  for pts,col in [([a,g,l],tint(1,.35)),([a,l,n],tint(.93)),([a,n,b],tint(.58,.9,23)),([g,l,f],tint(.8)),([l,m,f],tint(.55,.98,25)),([l,n,m],tint(1,.58)),([n,b,c,m],tint(.72,.93,18)),([f,m,e],tint(.93)),([m,c,e],tint(.39,.88,33))]:d.polygon(pts,col)
  d.line([g,a,b,c,e,f,g],tint(.29,.72,30),2);d.line([f,l,a,n,m,e],tint(1,.18));d.line([g,l,n,b],tint(1,.27))
 gold='#ffcf65';iv='#fffad7'
 if i>=4:d.ellipse((7,9,57,59),outline=gold,width=2)
 for k in [-1,1]:
  if i>=2:gem(32+k*17,32,7,9+i)
  if i>=5:gem(32+k*24,24,5,11)
  if i>=6:d.line([(32,10),(32+k*19,5),(32+k*14,18)],iv,2)
 gem(32,31,14+i//2,27)
 for k in [-1,1]:
  for j in range(min(i,4)):
   x=32+k*(16+3*j);y=47-5*j
   d.polygon([(32,58),(x,y),(x+k*4,y-7),(x+k*3,y+2),(32,62)],'#85491f')
   d.line([(32,57),(x,y),(x+k*4,y-7)],gold,2)
   d.line([(32,56),(x,y-1)],iv)
 for x,y,r in [(26,19,7),(36,36,4),(51,10,3),(11,45,3)]:
  d.polygon([(x-r,y),(x-1,y-1),(x,y-r),(x+1,y-1),(x+r,y),(x+1,y+1),(x,y+r),(x-1,y+1)],'white')
 name=f'mana_crystal_{i}'
 im.save(A/f'textures/item/{name}.png')
 (A/f'models/item/{name}.json').write_text(json.dumps(dict(parent='minecraft:item/generated',textures=dict(layer0='tnc:item/'+name))))
 sheet.paste(im.resize((128,128),0),((i-1)*160+16,24),im.resize((128,128),0))
sheet.save('build/crystals.png')
for lang,names in [('zh_cn','初级 精锐 勇者 王级 圣级 神级 传奇'),('en_us','Novice Elite Hero Royal Saint Divine Legendary')]:
 p=A/f'lang/{lang}.json';obj=json.loads(p.read_text('utf8'))
 for i,name in enumerate(names.split(),1):obj[f'item.tnc.mana_crystal_{i}']=name+('魔力水晶' if lang=='zh_cn' else ' Mana Crystal')
 p.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n','utf8')
for welcome in [True,False]:
 random.seed(938+welcome)
 W,H=1792,1008
 y,x=np.mgrid[-1:1:complex(H),-1:1:complex(W)]
 noise=sum(np.array(Image.fromarray(np.random.default_rng(j).random((j,j*2)).astype('f')).resize((W,H),3))*(4/j)**.55 for j in [4,8,16,32,64,128,256,512])-1.4
 w=np.exp(-((y+.18-.35*np.sin(x*4)+noise*.52)**2)*6)*np.maximum(.12,.8+noise)
 col=np.array([26,103,145])*(1-x[:,:,None])/2+np.array([173,64,61] if welcome else [98,53,151])*(1+x[:,:,None])/2
 im=Image.fromarray(np.clip([7,12,32]+w[:,:,None]*col+np.exp(-7*(x*x+(y-.34)**2))[:,:,None]*[60,36,48],0,255).astype('uint8'))
 d=ImageDraw.Draw(im,'RGBA')
 for _ in range(3300):
  a=random.randrange(W);b=random.randrange(H);r=random.choices([0,1,2,5],[65,30,4,1])[0];c=(255,241,193,random.randrange(65,230))
  d.line((a-r,b,a+r,b),c);d.line((a,b-r,a,b+r),c)
 for j in range(3):
  d.polygon([(0,H)]+[(a,int(815+j*55-130*abs(a/W*2-1)+random.randrange(60)+32*math.sin(a*.023+j))) for a in range(0,W+20,18)]+[(W,H)],(7,13,29,110+j*55))
 if welcome:
  f=ImageFont.truetype('C:/Windows/Fonts/georgia.ttf',95)
  for dy,c in [(6,'#432642'),(3,'#a57841'),(0,'#fff0b9')]:d.text((896,132+dy),'O R I G I N   ✦   M I R A C L E'.replace('✦','·'),c,font=f,anchor='mm')
  d.line((400,208,1392,208),(250,209,140,170),2)
  for a in [448,1344]:
   for r in [116,123,260]:d.arc((a-r,352-r,a+r,352+r),10,170,(255,226,152,148),2)
 else:
  a,b=896,504
  for r in [107,291,309,326]:
   d.ellipse((a-r,b-r,a+r,b+r),outline=(255,223,147,178),width=3 if r==309 else 2)
  def pt(t,r):return (a+r*math.cos(t),b+r*math.sin(t))
  for j in range(96):
   t=j*math.pi/48;d.line([pt(t,292),pt(t,306 if j%4==0 else 298)],(255,240,167,190),2)
  for j in range(8):
   t=j*math.pi/4;d.polygon([pt(t,360),pt(t+.045,315),pt(t,278),pt(t-.045,315)],outline='#ffdc91',width=2)
  d.line([pt(j*math.pi/2,288) for j in range(5)],(255,233,181,105),2)
 im.save(out/('welcome.png' if welcome else 'forge.png'))
