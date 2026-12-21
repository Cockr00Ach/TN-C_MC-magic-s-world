"""16px hand-authored charm sprites. No source textures are embedded."""
from pathlib import Path
from PIL import Image
root=Path(__file__).resolve().parents[1]
out=root/'docs/previews/boss-relics/native'
out.mkdir(exist_ok=True,parents=True)
colors=dict(zip('kdsbwhgm', '1b1723 35313e 565465 9495a1 e7f4ef ffe491 d49440 794229'.split()))
sprites=[
('ignis','4f1322 94241d dc4215 ff891c fff043',"""
.....ddddd
...dsbbbbbsd
..dsd.....dsd
.dsd.......dsd
.bd..m...m..bd
.sd.mhgmghm.sd
..d.mghhhgm.d
..kd.mgmgm.dk
...kkm121mkk
....m12321m
...m1234321m
...m1245421m
....m13431m
....mgggggm
.....mhhgm
......mmm"""),
('the_leviathan','0c303b 11566b 128f9a 41d9c2 b6fff0',"""
.......mmmmmm
.....mmggggggm
....mgm.....mgm
...mgm.......mg
..mgm........mg
..mm...1111.mgm
...m.1123441gm
....125554321
...1543222431
..15421441431
..14312351431
..1321222231
.1432233331
.252311111
.131
.11"""),
('ender_dragon','241634 40265c 67378c a55acc eda2ff',"""
......dssd
.....ds..sd
.....db..sd
.k...kdsbdk...k
.kdk..kddk..kdk
.kbdkk.kk.kkdbk
.kssbskkkksbssk
.kd234dbbd432dk
.k1323s55s3231k
.k1212d54d2121k
.k1k12k43k21k1k
.k..k1k32k1k..k
.....kk21kk
......k3k
.......1"""),
('frostmaw','203454 316491 509fce 8adff7 e0ffff',"""
.....dddddd
...dsbbbbbbd
..dsd......sd
..bd........sd
..sd........bd
...d..1221..s
...kdd2552ddk
..dsb135541bsd
..dbw124431wbd
..dssb1221bssd
..dbwsd11dswbd
..dbws....swbd
...dbw....wbd
....dbs..sbd
.....dd..dd"""),
('wither','103535 126554 1aa679 61edab d6fff1',"""
......dssd
.....ds..sd
.....db..sd
......dssd
.....ksbbsk
....ksddddsk
...kbsbssbssk
...kkdk11kdkk
....ks1241sk
....ks1452sk
....kd3543dk
....kd2452dk
...kss1221ssk
...kddssssddk
....kkkkkkkk
.......kk"""),
('scylla','23264e 3b468b 416bc3 66b7ee ccfbff',"""
...........mm
..........mhgm
......1111mgm
....11234411
...1245554321
..124532235321
..135324413421
..143145513421
..14321422331m
..1233223341gm
.m112344411gm
mgm111111mgm
mhggmmmgggm
.mghhhggmm
..mmmmmm""")]
sheet=Image.new('RGB',(768,188),'#8b8b8b')
for i,(name,pal,grid) in enumerate(sprites):
 cmap={**colors,**dict(zip('12345',pal.split()))}
 im=Image.new('RGBA',(16,16));lines=grid.strip().splitlines()
 assert len(lines)<=16 and max(map(len,lines))<=16
 for y,line in enumerate(lines):
  for x,c in enumerate(line):
   if c!='.':im.putpixel((x,y),tuple(bytes.fromhex(cmap[c]))+(255,))
 im.save(out/('war_legend_'+name+'.png'))
 for sz,y in [(112,8),(32,140)]:
  v=im.resize((sz,sz),0);sheet.paste(v,(128*i+(128-sz)//2,y),v)
sheet.save(out.parent/'native.png')
