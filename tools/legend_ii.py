from pathlib import Path
import ast
from PIL import Image,ImageDraw,ImageFont
root=Path(__file__).resolve().parents[1]
k=root/'modpack/元素觉醒1.4.3-魔改版-20260915/kubejs'
rows=ast.literal_eval((k/'startup_scripts/warrior_legends.js').read_text(encoding='utf8').split(' = ',1)[1].split('.map(')[0])[6:]
art=[
('591b23 a13220 f1611e ffa42b fff791','.....kkkk/....dsbbsd/...kdddssdk/.kksbsssbsbkk/ksbdk1111kdbsk/kbd13244231dbk/ksd12455421dsk/kdd12344321ddk/.kds123321sdk/.kbsd1221dsbk/..kbsd11dsbk/...kbsddsbd/....kbsdbk/.....kddk/......kk'),
('261539 482563 803bc4 c774f8 f5cbff','......11/.....1541/....154331/...15433221/..1543311221/.15331244121/1433124554121/1321245543121/.12134543121/..121343121/...1211121/....12221/.....121/......1'),
('572526 8a3630 b75632 e29650 ffda85','....mmmmmmm/..mmhhhhhhgmm/.mhggggggggggm/.mhhhhhhhhhhgm/.mgm333333mgm/.m2h222222h2m/.m23h2112h32m/.m22gh11hg22m/.mg33ghhg33gm/.mghgggggghgm/..mmhhhhhgmm/...gmmmmmmg/..mg......gm/..h........h'),
('132738 15495c 13888c 4ad8bd bfffdc','.....kkkkk/...kkbbsbbsk/..kbwwbbssddk/.kbbsddkdbsdk/kwsdk..kgkdsk/kbd....mhm.dk/kd....mggm..k/k....mgm1431/....mgm.1541/...mgm..131/..mgm....1/.mgm/khm/km'),
('24381c 386425 69a936 b4e447 f5ffc7','....1....1/.11.31..13.11/14311311311431/121..1441..121/.1mmm1551mmm1/.mhggghhggghm/..m13455431m/..mg134431gm/...mg1221gm/....mmggmm/.....mhm/.....mgm/...mmghgmm/...mhhhhhm/....mmmmm'),
('402628 764433 ae6e38 e2ab5e fff0ba','.........mmm/........mhhgm/.......mgbbsgm/......mswwbbsgm/.....mswbsddmgm/.....mbsdmm.mg/....msbsm/...msbsm/..msbbsm/.mswbsm/.mbbsm/.mgsd...mm/.mggmmmmhm/..mhhhhgm/...mmmmm')]
sheet=Image.new('RGB',(1020,505),'#141c26');d=ImageDraw.Draw(sheet)
def txt(x,y,t,size,c):d.text((x,y),t,font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',size),fill=c)
txt(26,18,'★★★★    传说护符  ·  第二辑',25,'#ffda87')
txt(620,23,'磨砺 ≥ 10000     /     独立掉率 5%',19,'#c1d1df')
assert len(rows)==len(art)
for i,((boss,src,name,skill,desc,cd),(pal,grid)) in enumerate(zip(rows,art)):
 colors=dict(zip('kdsbwhgm12345',('1b1723 35313e 565465 9495a1 e7f4ef ffe491 d49440 794229 '+pal).split()))
 im=Image.new('RGBA',(16,16))
 for y,row in enumerate(grid.split('/')):
  for x,v in enumerate(row):
   if v!='.':im.putpixel((x+1,y),tuple(bytes.fromhex(colors[v]))+(255,))
 im.save(k/('assets/kubejs/textures/item/war_legend_'+boss.split(':')[1]+'.png'))
 x=24+i%3*330;y=74+i//3*212
 d.rounded_rectangle((x,y,x+312,y+195),8,fill='#263343')
 v=im.resize((112,112),0);sheet.paste(v,(x+4,y+14),v)
 txt(x+126,y+20,name,24,'#ffedcb');txt(x+126,y+63,src,18,'#bfccda');txt(x+126,y+94,skill+'  ·  '+str(cd)+' 秒',17,'#ffcd79')
 for j,line in enumerate(desc.replace('每名敌怪提供','每敌 +').replace(' 秒力量 II，最多 8 秒',' 秒力量 II（上限 8 秒）').replace('玩家获得','玩家，获得').split('，')):txt(x+14,y+135+j*26,line,15,'#e2e9ee')
sheet.save(root/'docs/previews/legend-ii.png')
