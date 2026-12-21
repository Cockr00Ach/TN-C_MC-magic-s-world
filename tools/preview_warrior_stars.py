from pathlib import Path
import json,re,ast
from PIL import Image,ImageDraw,ImageFont
root=Path(__file__).resolve().parents[1]
k=root/'modpack/元素觉醒1.4.3-魔改版-20260915/kubejs'
def read(name):return (k/('startup_scripts/warrior_'+name+'.js')).read_text(encoding='utf8')
rows=[]
for name in ['wear','legends']:
 for line in read(name).splitlines():
  if not line.startswith("  ['"):continue
  a=ast.literal_eval(line.rstrip(','))
  if name=='wear':rows.append((a[2],a[1],'war_special_'+a[0],'合成'))
  else:rows.append((4,a[2],'war_legend_'+a[0].split(':')[1],a[1]))
for r in json.loads(read('trophies').split(' = ',1)[1].split('StartupEvents')[0]):
 rows.append(({6:1,15:2,25:3}[r['chance']],r['name'],r['id'].split(':')[1],r['source']))
im=Image.new('RGB',(1200,1430),'#111922');d=ImageDraw.Draw(im)
def text(x,y,t,size,c):d.text((x,y),t,fill=c,font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',size))
text(36,20,'战士饰品    /    穿戴门槛',32,'#fff1d3')
y=87
for n,points in enumerate([200,1000,3000,10000],1):
 group=[r for r in rows if r[0]==n]
 text(36,y,'★'*n+'     磨砺 ≥ '+str(points)+'     ·     '+str(len(group))+' 件',23,'#ffd076')
 y+=50
 for i,(_,name,key,src) in enumerate(group):
  x=36+i%5*228;yy=y+i//5*98
  d.rounded_rectangle((x,yy,x+217,yy+88),7,fill='#243240')
  v=Image.open(k/('assets/kubejs/textures/item/'+key+'.png')).convert('RGBA')
  assert v.size==(16,16)
  v=v.resize((64,64),0);im.paste(v,(x+8,yy+12),v)
  text(x+81,yy+12,name,21,'#fff1d3');text(x+81,yy+48,src,16,'#abc3ce')
 y+=((len(group)+4)//5)*98+12
im.crop((0,0,1200,y+10)).save(root/'docs/previews/warrior-stars.png')
