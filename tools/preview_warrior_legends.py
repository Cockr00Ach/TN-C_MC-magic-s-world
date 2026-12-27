from pathlib import Path
from PIL import Image,ImageDraw,ImageFont,ImageFilter
import ast
root=Path(__file__).resolve().parents[1]
k=root/'modpack/元素觉醒1.4.3-魔改版-20260915/kubejs'
rows=ast.literal_eval((k/'startup_scripts/warrior_legends.js').read_text(encoding='utf8').split(' = ',1)[1].split('.map(')[0])
out=root/'docs/previews/boss-relics/legends.png'
sheet=Image.new('RGB',(1260,890),'#10151e');d=ImageDraw.Draw(sheet)
def text(x,y,t,n,c,b=False):
 d.text((x,y),t,font=ImageFont.truetype('C:/Windows/Fonts/msyh'+('bd' if b else '')+'.ttc',n),fill=c)
text(40,25,'首领遗珍   /   传说护符',38,'#ffe2ab',True)
text(42,91,'战士专属     ·     潜行近战命中敌怪时发动     ·     共用冷却     ·     每位首领独立掉落 5%',21,'#afbfcc')
for i,(boss,source,name,skill,desc,cd) in enumerate(rows[:6]):
 im=Image.new('RGBA',(32,32));g=ImageDraw.Draw(im)
 a=['#ff6731','#3bded5','#c184ff','#84ddff','#62d6ba','#91b5ff'][i]
 u=['#ad251c','#16618a','#6743a1','#3688c6','#267578','#4842b2'][i]
 h='#ffd27b';m='#ac682e';w='#fff9da';s='#45516c';b='#b5c5e1';z='#18162b'
 def p(c,*v):g.polygon(v,c)
 def l(c,n,*v):g.line(v,c,n)
 def pair(c,*v):
  for f in [-1,1]:p(c,*[15+f*t if j%2==0 else t for j,t in enumerate(v)])
 def gem(x,y,r):
  p(u,x,y-r,x+r,y,x,y+r,x-r,y);p(a,x,y-r,x+r-1,y,x,y+1,x-r,y);l(w,1,x-r+1,y,x,y-r+1)
 if i==0:
  pair(m,0,6,6,13,13,6,10,21,0,27);pair(h,0,10,6,16,12,8,8,20,0,23)
  pair(z,0,8,7,16,4,22,0,25);p(u,9,17,14,3,17,12,21,7,20,17,15,22);gem(15,15,5)
  l(h,3,5,25,25,25);l(w,1,6,24,20,24);l(m,2,4,28,26,28)
 elif i==1:
  p(u,2,25,7,15,12,14,15,6,24,3,29,9,27,19,20,24);p(a,2,25,9,17,14,17,13,10,21,5,26,9,25,17,19,21)
  l(w,2,3,24,12,18,17,20,24,17,26,10,21,7);l(u,2,20,20,15,15,17,11,22,11,21,15,19,14)
  l(h,3,11,14,17,24);l(m,2,6,19,10,26);gem(24,22,4)
 elif i==2:
  pair(u,0,15,8,5,14,2,11,12,14,23,8,18,6,25,2,21);pair(a,1,15,9,6,13,4,7,13,12,20,6,16,5,21)
  pair(z,1,16,8,9,4,15,5,20);pair(b,1,16,7,6,13,3,8,8);gem(15,18,5);l(h,1,15,22,15,28)
 elif i==3:
  pair(b,3,10,13,6,12,19,4,29,7,18);pair(w,6,10,12,7,10,17,5,26,8,15)
  pair(u,0,2,9,12,0,23);pair(a,0,2,6,12,0,18);l(w,1,15,3,15,17);l(h,2,3,10,8,14,15,19,22,14,27,10);gem(15,19,4)
 elif i==4:
  g.ellipse((11,2,19,10),outline=h,width=2);pair(s,0,5,11,12,8,25,0,29);pair(z,0,10,8,13,5,23,0,25)
  pair(b,0,7,10,12,0,10);pair(m,7,12,9,12,7,24,5,24);gem(15,17,6);l(h,2,7,24,23,24);l(w,2,15,15,15,19)
 else:
  g.ellipse((5,5,25,25),fill=u,outline=b,width=2);g.ellipse((9,9,21,21),fill=a);gem(15,15,5)
  for f in [1,-1]:
   pts=[(15+f*x,15+f*y) for x,y in [(-13,1),(-10,-8),(-3,-13),(9,-12),(2,-10),(6,-8),(-3,-9),(-10,-4)]]
   g.polygon(pts,h)
  l(w,2,3,21,10,18,21,12,28,8);l(a,2,4,25,11,23,26,15)
 edge=Image.new('RGBA',im.size,z);edge.putalpha(im.getchannel('A').filter(ImageFilter.MaxFilter(3)));edge.alpha_composite(im)
 edge.save(k/('assets/kubejs/textures/item/war_legend_'+boss.split(':')[1]+'.png'))
 x=38+i%2*600;y=155+i//2*237
 d.rounded_rectangle((x,y,x+580,y+216),12,'#202938',outline='#424e62')
 icon=edge.resize((160,160),Image.Resampling.NEAREST);sheet.paste(icon,(x+8,y+23),icon)
 text(x+181,y+24,name,29,'#fff0d6',True);text(x+181,y+76,source+'   /   '+skill+'   ·   '+str(cd)+' 秒',19,a,True)
 for j,t in enumerate(desc.split('，')):text(x+181,y+121+j*31,t,18,'#dae3ed')
sheet.save(out)
