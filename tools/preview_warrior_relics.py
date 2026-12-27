"""Build the warrior accessory concept sheet from native 32px sprite primitives."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont,ImageFilter
import json
out=Path(__file__).resolve().parents[1]/'docs/previews/warrior-relics'
out.mkdir(exist_ok=True,parents=True)
rows="""双燕剑穗|长剑|闪避后接横斩，补一道反向剑气。|4cdad2|扎根
断岳肩扣|重剑|满蓄力命中后，下一击免疫击退。|f68d47|坚韧
震炉腕甲|战锤|连续两次重击同一目标，震退周围小怪。|ff5c41|百炼
穿云枪缨|长枪|以枪尖命中，下一次突刺多进一格。|e94962|坚韧
隼眼扳指|长弓|满弓命中远敌，短暂勾出目标轮廓。|91da78|扎根
偃月龙佩|长柄刀|横扫命中三敌，收刀时龙影回斩。|24ce97|百炼
玄垒胸针|盾反|精准格挡后，反击打断普通敌人蓄力。|679df5|扎根
踏雪踝铃|闪避|刚好避开攻击时，留下冰霜减速带。|9aeaff|坚韧
余烬心匣|保命|首次受到致命伤时留一颗心，回城重置。|ff6046|久战
狼牙战链|追猎|击倒敌人后，朝下个目标奔跑时加速。|f4cd8a|扎根
同袍战旗|援护|替近旁队友格挡后，两人各获临时护盾。|498df6|坚韧
夜枭面饰|伏击|脱战后首次背击，使目标短暂失明。|b084f5|百炼
青龙逆鳞|幻兽|青龙命中后，枪刺可引出一次贯穿水浪。|36e0b0|百炼
朱雀尾翎|幻兽|朱雀点燃目标后，翻滚可拖出一道火线。|ff7434|百炼
白虎兵符|幻兽|白虎扑击后，重击可撕开目标部分护甲。|d9ecff|久战
玄武龟印|幻兽|玄武现身时，举盾为身后队友分担伤害。|5bbbd5|久战""".splitlines()
sheet=Image.new('RGB',(1380,1120),'#11171f')
d=ImageDraw.Draw(sheet)
def label(x,y,t,size,c,b=False):
 d.text((x,y),t,font=ImageFont.truetype('C:/Windows/Fonts/msyh'+('bd' if b else '')+'.ttc',size),fill=c)
label(44,28,'炉石铁匠铺   /   战士专属饰品',36,'#ffe2a4',True)
label(46,91,'第一辑     16 件试作     ·     战士专用，暂定可佩戴两件，同名效果不叠加。',19,'#b5c3ce')
label(1130,53,'TN-C    /    01 — 16',20,'#daae71',True)
data=[]
for i,row in enumerate(rows):
 name,role,desc,color,rank=row.split('|')
 a='#'+color
 im=Image.new('RGBA',(32,32));g=ImageDraw.Draw(im)
 k='#171626';m='#bb7839';h='#ffdc82';w='#fff6cf';s='#465274';b='#899bbb'
 def tint(f):return tuple(int(v*f) for v in bytes.fromhex(color))
 u=tint(.46)
 def p(c,*v):g.polygon(v,c)
 def l(c,n,*v):g.line(v,c,n)
 def ring(x,y,r,c):
  g.ellipse((x-r,y-r,x+r,y+r),outline=c,width=3);g.arc((x-r,y-r,x+r,y+r),185,295,w,1)
 def gem(x,y,r):
  p(u,x,y-r,x+r,y,x,y+r,x-r,y);p(a,x,y-r,x+r-1,y,x,y+2,x-r,y);l(w,1,x-r+1,y,x,y-r+1)
 def silk(x,y,z):
  p(u,x-2,y,x+2,y,z+4,26,z,24,z-3,29);l(a,2,x,y,z-1,25);l(h,2,x-2,y,x+2,y)
 if i==0:
  ring(16,6,4,m);silk(13,14,6);silk(19,14,23);gem(16,12,5)
 elif i==1:
  for y in [13,8,3]:
   p(s,3,y+6,13,y,22,y+1,29,y+9,24,y+13,12,y+8,3,y+10);l(b,2,4,y+6,13,y,22,y+1);l(h,1,4,y+9,13,y+6,24,y+11,28,y+9)
  gem(16,11,5)
 elif i==2:
  p(s,3,9,20,3,28,22,11,28);p(k,8,10,18,6,24,21,14,25)
  for x,y in [(4,9),(10,25)]:l(m,5,x,y,x+16,y-6);l(h,2,x-1,y-1,x+15,y-7)
  l(a,2,11,12,17,13,15,17,21,18)
 elif i==3:
  silk(14,12,5);silk(17,13,14);silk(20,12,24);p(b,16,2,21,10,16,14,12,10);l(w,1,16,2,14,10);l(h,3,11,12,22,12)
 elif i==4:
  ring(14,18,10,m);ring(14,16,10,h);p(u,11,10,15,3,27,6,28,14,20,19);gem(20,10,7);l(k,2,20,7,20,13)
 elif i==5:
  ring(15,15,12,m);ring(15,15,10,a);p(u,7,10,5,20,17,26,23,20,12,20);p(a,9,14,13,3,15,8,24,4,21,11,26,15,15,16);l(w,2,16,11,19,11);gem(22,23,4)
 elif i==6:
  for r,c in [(0,m),(2,h),(4,s)]:
   p(c,4+r,7+r,16,2+r,28-r,7+r,25-r,20,16,29-r,7+r,20)
  gem(16,15,8);l(w,1,16,7,16,21)
 elif i==7:
  g.arc((3,1,27,17),0,355,m,4);g.arc((3,1,27,17),160,310,h,2)
  for x,y in [(9,18),(22,21)]:
   p(a,x-3,y-3,x+3,y-3,x+5,y+4,x-5,y+4);l(h,2,x-5,y+4,x+5,y+4);gem(x,y+6,2);l(w,1,x-2,y-2,x-3,y+2)
 elif i==8:
  for x in (10,21):ring(x,12,7,m)
  p(m,3,13,28,13,16,29);p(u,5,12,10,7,16,12,22,7,26,13,16,25);p(a,10,17,17,4,17,13,23,12,16,23);gem(16,17,4);l(w,2,15,18,17,15)
 elif i==9:
  for x,y in [(5,5),(9,10),(15,13),(21,10),(26,5)]:ring(x,y,3,m)
  p(m,11,14,22,14,21,21,10,29,14,21);p(w,12,16,19,16,17,22,10,29,14,21);l(h,3,11,15,21,15)
 elif i==10:
  l(m,3,6,4,6,28);l(w,1,5,4,5,28);p(u,8,5,27,8,23,15,28,23,8,20);p(a,8,5,25,8,20,14,24,19,8,17);gem(6,5,3);l(h,2,12,10,16,15,21,10)
 elif i in [11,14]:
  for f in (1,-1):
   def side(c,*v):p(c,*[15+f*t if j%2==0 else t for j,t in enumerate(v)])
   side(s if i==11 else m,0,7,7,9,13,3,12,18,5,26,0,23)
   side(b if i==11 else a,1,10,12,6,9,17,4,23,1,18)
   side(k,2,16,10,12,7,18,3,19);side(a if i==11 else h,3,16,8,15,5,17)
   if i==14:side(k,1,9,8,9,1,12);side(w,4,21,7,20,5,27)
  gem(15,10,4);p(h,12,19,18,19,15,26)
 elif i==12:
  for x,y in [(15,13),(9,8),(21,8),(15,3)]:
   p(u,x-7,y+4,x,y,x+7,y+4,x+5,y+10,x,y+16,x-5,y+10);l(a,2,x-6,y+4,x,y+1,x+6,y+4);l(h,1,x-5,y+10,x,y+15,x+5,y+10)
  gem(15,10,4)
 elif i==13:
  p(u,5,26,7,13,14,5,14,11,25,2,24,13,18,16,24,15,18,22);p(a,6,25,10,13,13,11,12,17,23,5,19,14,13,19,20,18);l(h,2,3,29,21,9);l(w,1,10,21,17,14)
 else:
  for x in (6,24):
   for y in (8,23):gem(x,y,4)
  ring(15,15,12,h)
  for x,y in [(10,10),(20,10),(10,20),(20,20),(15,15)]:gem(x,y,5)
  ring(15,15,6,m)
 mask=im.getchannel('A').filter(ImageFilter.MaxFilter(3));edge=Image.new('RGBA',im.size,k);edge.putalpha(mask);edge.alpha_composite(im)
 file=f'{i+1:02}_{name}.png';edge.save(out/file)
 data.append(dict(name=name,style=role,rank=rank,effect=desc,icon=file))
 x=44+i%4*326;y=146+i//4*238
 d.rounded_rectangle((x,y,x+310,y+221),9,'#202b38',outline='#394654')
 d.rectangle((x+17,y+15,x+40,y+17),a)
 label(x+268,y+12,f'{i+1:02}',15,'#9caebf')
 sheet.paste(edge.resize((112,112),Image.Resampling.NEAREST),(x+20,y+26),edge.resize((112,112),Image.Resampling.NEAREST))
 label(x+140,y+46,name,24,'#fff0d4',True);label(x+141,y+86,rank+'  /  '+role,17,a)
 d.line((x+18,y+143,x+292,y+143),'#394654')
 for j,t in enumerate(desc.split('，')):label(x+18,y+153+28*j,t+('，' if not j else ''),17,'#cfdae6')
sheet.save(out/'overview.png')
(out/'items.json').write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf8')

