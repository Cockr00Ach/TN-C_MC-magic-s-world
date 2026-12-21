"""Native pixel sprites, drop definitions and gallery for boss trophies."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont,ImageFilter
import json
root=Path(__file__).resolve().parents[1]
k=root/'modpack/元素觉醒1.4.3-魔改版-20260915/kubejs'
out=root/'docs/previews/boss-relics'
out.mkdir(parents=True,exist_ok=True)
tiers=json.loads((k/'data/tnc/boss_tiers.json').read_text())
spec="""ignis 焰魔 烬冠戒 ff6733 hit strength 3 0 14 力量
the_leviathan 利维坦 沉渊之锚 36cccd hurt water_breathing 25 0 30 水下呼吸
maledictus 咒翼灵骸 咒翼双羽 bb85ff hit wither 4 1 12 凋零
ender_guardian 末影守卫 裂隙指环 df75fc hurt slow_falling 6 0 15 缓降
netherite_monstrosity 下界合金巨兽 熔炉之心 ff9733 hurt fire_resistance 9 0 18 抗火
ancient_remnant 远古遗魂 砂王残角 ffc458 hit weakness 6 1 14 虚弱
the_harbinger 先驱者 红瞳锁戒 ff475f hit glowing 10 0 12 发光
the_prowler 徘徊者 猎机齿轮 57bdff hit speed 4 1 12 速度
aptrgangr 冥行武弁 冥卫面甲 8ee4ca hurt resistance 3 0 18 抗性提升
iceandfire:gorgon 蛇发女妖 蛇眼石戒 87d844 hit slowness 2 3 14 缓慢
iceandfire:hydra 九头蛇 三首毒牙 b6e93c hit poison 5 1 12 中毒
scylla 斯库拉 风暴罗盘 6cc4ff hurt speed 4 2 16 速度
mowziesmobs:frostmaw 霜冻巨兽 冰核之戒 a5efff hurt slowness 4 2 12 缓慢
mowziesmobs:ferrous_wroughtnaut 钢铁守护者 不屈铁砧 ffbe62 hurt absorption 8 0 25 伤害吸收
alexscaves:luxtructosaurus 暝煌龙 熔脊化石 ff5533 hit blindness 3 0 16 失明
minecraft:ender_dragon 末影龙 龙息之环 b47eff hit levitation 1 0 18 飘浮
minecraft:wither 凋灵 三骸之契 90a1c6 hurt regeneration 5 1 22 生命恢复
amethyst_crab 紫水晶巨蟹 紫晶蟹钳 e587ff hit mining_fatigue 5 1 12 挖掘疲劳"""
rows=[]
slots=['ring','necklace','charm']
sheet=Image.new('RGB',(1440,1510),'#10161e');d=ImageDraw.Draw(sheet)
def txt(x,y,t,n,c,b=False):
 f=ImageFont.truetype('C:/Windows/Fonts/msyh'+('bd' if b else '')+'.ttc',n)
 d.text((x,y),t,font=f,fill=c)
txt(38,23,'战士藏品录   /   首领遗珍',38,'#ffe2aa',1)
txt(39,88,'击杀独立判定    ·    战士佩戴生效    ·    每件单独冷却    ·    同款不叠加',20,'#b7c6d4')
for i,t in enumerate(['指环','项链','护符']):txt(40+461*i,141,'0'+str(i+1)+'    '+t,21,'#dbb477',1)
for i,line in enumerate(spec.splitlines()):
 boss,source,name,col,tr,fx,dur,amp,cd,effect=line.split()
 if ':' not in boss:boss='cataclysm:'+boss
 tier=next(t for t in tiers if boss in tiers[t])
 chance=dict(s=25,a=15,b=6)[tier]
 target=fx in 'wither weakness glowing slowness poison blindness levitation mining_fatigue'.split()
 trigger='命中' if tr=='hit' else '受击'
 desc=trigger+'时'+('使对手' if target else '自身获得')+effect+[' I',' II',' III',' IV'][int(amp)]
 id='war_trophy_'+boss.split(':')[1]
 rows.append(dict(id='kubejs:'+id,boss=boss,source=source,name=name,slot=slots[i%3],chance=chance,trigger=tr,target=target,effect='minecraft:'+fx,ticks=int(dur)*20,amp=int(amp),cooldown=int(cd)*20,text=desc+'，持续 '+dur+' 秒'))
 im=Image.new('RGBA',(32,32));g=ImageDraw.Draw(im)
 a='#'+col;u=tuple(v//2 for v in bytes.fromhex(col));h='#ffdc8c';m='#b47739';s='#536079';b='#a3b2c6';w='#fff9df';z='#19182a'
 def p(c,*v):g.polygon(v,c)
 def l(c,n,*v):g.line(v,c,n)
 def ring(x,y,r,c):
  g.ellipse((x-r,y-r,x+r,y+r),outline=c,width=3);g.arc((x-r,y-r,x+r,y+r),188,295,w,1)
 def gem(x,y,r):
  p(u,x,y-r,x+r,y,x,y+r,x-r,y);p(a,x,y-r,x+r-1,y,x,y+1,x-r,y);l(w,1,x-r+1,y,x,y-r+1)
 def pair(c,*v):
  for f in [-1,1]:p(c,*[15+f*t if j%2==0 else t for j,t in enumerate(v)])
 if i%3==0:
  ring(15,19,10,m if i in [0,9] else s);ring(15,17,10,h if i in [0,9] else b)
  pair(u,6,10,12,11,10,19,6,15)
 if i%3==1:
  for x,y in [(3,3),(5,7),(8,10),(12,12),(18,12),(22,10),(25,7),(27,3)]:ring(x,y,2,m)
 if i==0:
  pair(m,0,15,9,13,12,3,5,8,0,2);l(h,2,7,12,15,15,23,12);gem(15,9,6)
 elif i==1:
  ring(15,12,4,h);l(b,3,15,15,15,27);pair(a,0,28,10,23,12,16,5,20,8,21,0,24);l(w,1,8,17,22,17)
 elif i==2:
  for j in range(3):
   pair(u,1,13+j*3,14-j*2,3+j*6,10-j*2,15+j*6,2,22);pair(a,2,14+j*3,13-j*2,5+j*6,7-j,14+j*5)
  gem(15,18,6);l(h,2,15,22,15,28)
 elif i==3:
  pair(s,0,3,9,5,8,14,0,17);pair(z,0,5,7,7,6,13,0,15);l(a,2,16,3,12,9,18,9,14,16);l(w,1,9,6,14,4)
 elif i==4:
  p(s,6,11,24,11,25,22,15,29,5,22);l(b,2,5,20,7,11,23,11);p(z,9,15,21,15,21,21,15,26,9,21)
  for x in [11,15,19]:l(a,2,x,17,x,24-abs(x-15))
 elif i==5:
  p(m,3,27,12,17,12,6,27,3,25,16,17,24);p(h,3,27,16,16,15,8,24,6,20,18);l(u,3,12,12,24,9);l(w,1,6,25,18,15);gem(21,9,4)
 elif i==6:
  pair(s,5,6,13,3,10,12,4,16);ring(15,10,7,b);ring(15,10,5,u);gem(15,10,4)
 elif i==7:
  for x,y in [(15,10),(15,26),(7,18),(23,18),(9,12),(21,12),(9,24),(21,24)]:g.rectangle((x-2,y-2,x+2,y+2),b)
  ring(15,18,8,s);ring(15,18,5,a);gem(15,18,2)
 elif i==8:
  pair(s,0,5,9,9,13,2,12,17,6,26,0,29);pair(b,1,8,11,5,8,14,1,17);pair(z,1,16,10,12,7,19,2,20);pair(a,2,17,8,15,5,18);l(h,2,15,5,15,24);gem(15,8,4)
 elif i==9:
  pair(u,0,2,10,8,0,16);pair(a,0,4,9,8,0,14);l(z,3,15,5,15,12);l(w,2,11,7,13,7)
 elif i==10:
  for x in [7,23,15]:
   y=11 if x!=15 else 15
   p(b,x-4,y,x+4,y,x+3,y+7,x-2,y+14);p(w,x-3,y,x+1,y,x,y+8,x-2,y+14);l(m,3,x-4,y+1,x+4,y+1);gem(x,y+2,3)
 elif i==11:
  ring(15,15,11,m);ring(15,15,9,s);l(h,1,2,15,28,15);p(a,4,26,12,12,26,4,18,18);p(w,4,26,12,12,18,18);gem(15,15,3)
 elif i==12:
  pair(a,1,12,11,4,8,13,3,16);gem(15,9,8);l(w,1,15,3,15,14);l(w,1,10,9,20,9)
 elif i==13:
  p(s,2,12,28,12,24,18,19,19,19,23,25,27,7,27,12,23,12,18,6,17);l(b,3,3,12,28,12);l(h,2,8,26,24,26);gem(16,17,4)
 elif i==14:
  for j in range(4):
   x=5+5*j;y=23-4*j
   p(s,x-2,y+4,x,y-7,x+7,y-10,x+4,y,x+8,y+4);l(a,2,x,y,x+1,y-6,x+6,y-9);l(h,1,x,y+2,x+5,y)
 elif i==15:
  pair(z,0,6,6,8,12,2,10,12,3,17,0,16);pair(u,0,8,6,10,10,6,8,13,0,15);pair(a,2,12,8,10,5,14);gem(15,6,3)
 elif i==16:
  for x,y in [(6,16),(24,16),(15,21)]:
   g.rectangle((x-4,y-4,x+4,y+3),s);g.rectangle((x-3,y+3,x+3,y+5),b);l(b,1,x-4,y-4,x+4,y-4)
   for q in [-2,2]:l(a,2,x+q-1,y,x+q,y)
 else:
  p(u,3,11,12,3,11,13,17,16,25,4,28,18,17,28,7,23);p(a,4,11,10,5,8,15,16,20,25,8,23,19,13,24);gem(12,21,5);l(w,1,18,17,25,7)
 edge=Image.new('RGBA',im.size,z);edge.putalpha(im.getchannel('A').filter(ImageFilter.MaxFilter(3)));edge.alpha_composite(im)
 path=k/'assets/kubejs/textures/item'/(id+'.png');path.parent.mkdir(exist_ok=True,parents=True);native=root/'docs/previews/warrior-native'/path.name
 if native.exists(): edge=Image.open(native).convert('RGBA')
 edge.save(path)
 x=36+i%3*461;y=190+i//3*214
 d.rounded_rectangle((x,y,x+444,y+198),10,'#202b38',outline='#3a4655')
 icon=edge.resize((128,128),Image.Resampling.NEAREST);sheet.paste(icon,(x+6,y+31),icon)
 txt(x+146,y+18,name,26,'#fff0d1',1);txt(x+146,y+61,source+'   ·   '+tier.upper()+'   '+str(chance)+'%',19,a,1)
 txt(x+146,y+105,desc,18,'#d7e3ea');txt(x+146,y+143,'持续 '+dur+' 秒    /    冷却 '+cd+' 秒',17,'#9baebe')
sheet.save(out/'gallery.png')
(out/'items.json').write_text(json.dumps(rows,ensure_ascii=False,indent=2),encoding='utf8')
for slot in slots:
 path=k/'data/accessories/tags/items'/(slot+'.json');path.parent.mkdir(exist_ok=True,parents=True)
 old=json.loads(path.read_text(encoding='utf8')) if path.exists() else dict(replace=False,values=[])
 for r in rows:
  if r['slot']==slot and r['id'] not in old['values']:old['values'].append(r['id'])
 path.write_text(json.dumps(old,indent=2),encoding='utf8')
(k/'startup_scripts/warrior_trophies.js').write_text("""// Generated by tools/warrior_trophies.py
global.tncTrophies = """+json.dumps(rows,ensure_ascii=False,indent=2)+"""
StartupEvents.registry('item', function(event) {
  global.tncTrophies.forEach(function(r) {
    event.create(r.id).displayName(r.name).maxStackSize(1).fireResistant()
      .texture(r.id.replace(':', ':item/'))
      .tooltip(global.tncWearLabel(r.id,r.chance===25?3:r.chance===15?2:1)).rarity(r.chance === 25 ? 'epic' : 'rare')
      .tooltip('§6战士专属 · ' + r.source + '掉落 ' + r.chance + '%')
      .tooltip('§b' + r.text).tooltip('§7冷却 ' + r.cooldown / 20 + ' 秒 · 同款不叠加')
  })
})
""",encoding='utf8')
