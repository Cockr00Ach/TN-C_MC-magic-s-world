"""Native 16px sprite atlas. Each row is authored on the inventory grid."""
import json
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
root=Path(__file__).resolve().parents[1]
base=root/'docs/previews'
out=base/'warrior-native'
out.mkdir(exist_ok=True)
items=sum([json.loads((base/f/'items.json').read_text(encoding='utf8')) for f in ['boss-relics','warrior-relics']],[])
pal=['64192c aa2824 ec4924 ff902b fff58b','0c303b 11566b 128f9a 41d9c2 b6fff0','241634 40265c 67378c a55acc eda2ff','203454 316491 509fce 8adff7 e0ffff','333823 486025 709e32 b0dd43 edff9a','582234 8c253a cd3452 f36377 ffc1a6','553226 945031 cd8035 f9bb59 fff7bf']
ring='....mmmmmm/..mmhhggggmm/.mghmm..mmgm/.mhm......mgm/mgm.......mgm/mgm......mgm/mgm.....mgm/.mgm...mgm/..mggggmm/...mmmm'
chain='....ddddd/..dsbbbbbds/.dbd.....dbd/dbd.......dsd/dsd........sd/.dd.......dsd/..ds.....dsd/...dd...dd'
# palette, mount, x, y, motif
art=[
(0,'r',5,0,'m...m...m/hm.mhm.mg/mgmgmgmgm/.mhghghm/.mg343gm/..m252m/..mgggm/...mmm'),
(1,'n',2,5,'....dssd/....sbbs/....dssd/..dbbbbbbd/k...sbd....k/sd..sbd...ds/dbd.sbd..dbd/.sbdsbddbs/..d433334d/....1221'),
(2,'',0,1,'k.............k/dk...........kd/sdkk.......kkds/kbsdk..m..kdsbk/.k432kmhmk234k/.k3432mgm2343k/..k243151342k/..k123141321k/...k12d3d21k/...k1kd2dk1k/....k.d3d.k/......k2k/.......1'),
(2,'s',5,0,'..kkkkk/.kbsbbsk/ks11111sk/kb12431sk/ks14321dk/kd13241dk/.kd111dk/..kdddk'),
(0,'n',3,6,'..dsssd/.sbbbbbs/dskkkkksd/dk41414kd/sk42424ks/dk32323kd/.sk131ks/..d434d/...dkd'),
(6,'',1,1,'........mmm/......mmhhgm/.....mghhggm/.....mhggmmm/....mggmmgm/....mhhgggm/...mgggggm/...mhhggm/..mggggm/..mhggm/.mhggm/mhgm/mm'),
(5,'s',5,1,'..dsssd/.dbbbbsd/dskkkkksd/dk23332kd/sk35432ks/dk24321kd/.dk222kd/..dsssd'),
(3,'n',3,5,'...dssd/.dddbbdd/.sbbddbsd/.db1331bd/dds1551sdd/dbs1441sbd/.ds1221sd/.sbbdsbsd/..ddbbdd/....dd'),
(1,'',1,1,'d....mm....d/bd..mhhm..db/sbddsggsddbs/dsbbsggsbbsd/.dssbghbssd/.skkshhskks/.d43kggk34d/.dk1kmmk1kd/.dbdsbbsdbd/..sdsbbsds/..ddsbbsdd/...kddddk'),
(4,'r',5,1,'..11111/.1344431/143515431/145313421/.1321231/..13331/...111'),
(4,'n',1,6,'..11..11..11/.143114311431/.mhgmmhgmmhgm/.wbs.wbbs.wbs/.ws..wbs..ws/.b...wbs..b/.s...bs...s/.....bs/.....s'),
(3,'',1,1,'......m/....mmhmm/..mmgggggmm/.mhg11211ggm/.mg1234151gm/mhg13445112gm/mgg12555121gm/.mg1511231gm/.mg1123211gm/..mmgggggmm/....mmgmm/......m'),
(3,'s',5,0,'....1/...151/.1145411/154555451/.1345431/..13431/...131/....1'),
(6,'n',1,6,'..dsssssssssd/dbbbbbbbbbbbd/.dssbssggssd/..ddsddhgdd/....dsssd/....dbssd/...dbbbbsd/..dsssssssd'),
(0,'',1,1,'..........dm/.........dgm/.......dk3md/......dgmdsd/.....d3mdsssd/...dkdsssd/...gmdsssd/..3mdsssd/.ddsssd/.dsssd/dssd/dsd/dd'),
(2,'s',4,0,'k.......k/dk.....kd/ksk...ksk/kbdkkkdbk/.d35553d/.k21212k/..k434k/...kdk'),
(3,'n',1,6,'.ddd.....ddd/dbbsd...dbbsd/skkssdddsskkd/dssdbbbbdsbsd/.ddskssksddd/...d4114d/...dbssbd/....sdds/....kkkk'),
(2,'',1,1,'....11/..1131....1/.1351....14/13531...1541/14321..15431/123321134331/.1234434321/..12333321/...112221/....mgmm/....mhhm/.....mm'),
(1,'',1,0,'.....mmm/....mhgm/....mgmm/.....mgm/....1331/...134431/..mhg11ghm/..131..131/.1431..1431/.1431..1431/14321..12341/14321..12341/1321....1231/121......121/1..........1'),
(6,'',0,2,'.....dddddd/...dsbbbbbsd/..dbbsssssbsd/.dbssmgmgmssbd/dbssmhggghmssbd/dssmdsgggsdmssd/sdmdsbddd bsdmds/dmdsbd...dbsdmd/.dsbd.....dbsd/..dd.......dd'.replace(' ','')),
(0,'',2,1,'.......mmm/....mmmhhgm/.mmmhhgggm/mhhgggmmmd/mggmmmdssd/.mds33ksssd/.dsk43kkssd/.dsk2333ksd/..dskk34ksdm/..dssk32mmhm/..dssmmhhgm/...mmhhggm/...mggmm/....mm'),
(5,'',1,0,'......s/.....sbs/....sbwbs/.....sbs/....mhhgm/....mgggm/....1341/...134431/...143431/..14321331/.143211331/.1321.1231/1321...1231/121.....121/1........11'),
(4,'r',5,1,'...mmm/..mhggm/.mh454gm/mg34143gm/mg34143gm/.mg333gm/..mgggm/...mmm'),
(1,'n',2,5,'...11111/..1444431/.143113441/1431511341/1423441221/1421111111/.14212221/.13444431/..112331/.....11'),
(3,'',2,1,'....mmm/..mmghgmm/mghhhhhhggm/mg1111111gm/mg1455541gm/mg1345431gm/.mg13431gm/.mg12421gm/..mg131gm/...mg1gm/....mgm/.....m'),
(3,'',1,1,'...sssssss/.sbbwwbbbbs/sbs......sbs/ss........ss/.sbs....sbs/..dssbbssd/..mgm...mgm/.1451..1451/.1541..1541/145431145431/mhhggmmhhggm/..s.....s'),
(0,'',1,2,'..mmm....mmm/.mhhgm..mhhgm/mh433gmmg334gm/mg4533333343gm/mg3433445332gm/.mg32345532gm/..mg234532gm/...mg2332gm/....mg2gm/.....mgm/......m'),
(6,'n',4,6,'..mmm/mghhhgm/mgggggm/.swwbs/.swbbs/..swws/..swb/.sbb/.sb/.s'),
(3,'',1,1,'.m/.hmmmmmm/.g145544111/.m1344444431/.g134554431/.g13355331/.g12344331/.m122333331/.m1111222331/.g....111111/.g/.m/.m'),
(2,'',0,2,'d.............d/bd...........db/sbdd.......ddbs/dsbbdd...ddbbsd/.sbsbsdmdsb sbs/.dkkdsmhmsdkkd/.d451kmgmk154d/..k341dgd143k/...kkkmgmkkk/......mgm/.......m'.replace(' ','')),
(1,'',2,1,'....111/...14541/..1455431/.144344431/14331333431/14314341341/13134343131/.131343131/.123131321/..1233321/...12321/....121/.....1'),
(0,'',1,1,'...........11/.......1..141/......13.1441/.....14314531/....14324531/...143245321/..143245211/..13245231/.13245211/.124511/..451/..h1/.g/m'),
(6,'',1,1,'ss.........ss/sbs..mmm..sbs/swbsmhghmsbws/.bwbsgggsbwb/.sbswsssw sbs/.dbdwwwwwdbd/.s11dwbwd11s/.dw41dgd14wd/..sddmgmdds/..swbdsdbws/...wbsssbw/...s.....s'.replace(' ','')),
(1,'',1,1,'.....1331/.11.134431.11/1431mggggm1341/.13m334433m31/..m43111134m/..m31455413m/..m31433413m/..m43111134m/.13m334433m31/1431mggggm1341/.11..1221..11/......11')]
sheet=Image.new('RGB',(1080,1110),'#1b2029');d=ImageDraw.Draw(sheet)
font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',17)
for i,(pi,style,x,y,pattern) in enumerate(art):
 c=dict(zip('kdsbwhgm12345',('1b1723 35313e 565465 9495a1 e7f4ef ffe491 d49440 794229 '+pal[pi]).split()))
 im=Image.new('RGBA',(16,16))
 def paint(x,y,s):
  for j,row in enumerate(s.split('/')):
   for l,v in enumerate(row):
    if v!='.':im.putpixel((x+l,y+j),tuple(bytes.fromhex(c[v]))+(255,))
 if style=='n':paint(1,0,chain)
 if style in ('r','s'):paint(1,5,ring if style=='r' else ring.translate(str.maketrans('mhg','dbs')))
 paint(x,y,pattern)
 r=items[i];fn=r['id'].split(':')[1]+'.png' if i<18 else r['icon']
 im.save(out/fn)
 if i in [0,18]:d.text((24,10 if not i else 564),'首领遗珍    /    18' if not i else '战士试作    /    16',font=font,fill='#ffda96')
 xx=20+i%6*174;yy=48+i//6*166+(56 if i>=18 else 0)
 d.rectangle((xx,yy,xx+153,yy+115),'#858585')
 for size,off in [(96,7),(32,114)]:
  v=im.resize((size,size),0);sheet.paste(v,(xx+off,yy+106-size),v)
 d.text((xx+76,yy+134),r['name'],font=font,anchor='mm',fill='#eee9da')
assert len(art)==len(items)==34
sheet.save(base/'warrior-native.png')
