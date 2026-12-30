from pathlib import Path
exec(Path("tools/hearth_models.py").read_text().split("feet();disk")[0])
b(1,8,8,8,8,8,3,'hub',45)
b(5,8,8,6.2,7.5,7.5,.8,'bronze',45)
b(4,8,8,5.6,6.5,6.5,.6,'face',45)
for i in range(8):
 import math
 a=i*math.pi/4
 x=math.sin(a);y=math.cos(a)
 radius=4.8 if i%2 else 5.8
 b(6,8+x*radius,8+y*radius,8,2,2,3,'teeth',45 if i%2 else 0)
 b(7,8+x*(3.45 if i%2 else 4.5),8+y*(3.45 if i%2 else 4.5),5.4,.8,.8,.8,'pin',45)
for d in (-1,1):
 b(12,8+d*2.4,7.7,4.9,1.4,4,.9,'jaw',-22.5*d)
 b(14,8+d*2.8,9.6,4.9,.8,1.5,.9,'fang',22.5*d)
b(6,8,8,4.1,3,3,1.8,'axle',45)
b(9,8,8,3.1,1.9,1.9,.5,'axle',45)
b(5,10,6,3.9,1.3,5.7,1,'arm',45)
b(2,12,4,2.7,1.7,1.7,3,'handle')
b(7,12,4,1,1.85,1.85,.6,'handle')
export('jaw_winch','换颚绞盘','tnc:ironwood_winch tnc:mutant_thorn*2 tnc:singing_foil',False)
b(10,6,4.8,8,5.5,4,2,'calyx',45)
b(11,4,5.6,8,1.5,5,1.7,'calyx',22.5)
b(11,7.8,3.6,8,4.7,1.5,1.7,'calyx',22.5)
b(12,8,7.6,8,4.1,6,2.7,'barb',-45)
b(13,10.7,10.4,8,2.6,4.5,2.1,'barb',-45)
b(14,12.7,12.8,8,1.25,3.6,1.2,'tip',-22.5)
b(13,8.8,8.1,6.5,1.3,4,.6,'vein',-45)
b(14,6.5,6.5,6.2,1.1,1.1,.5,'vein',45)
export('mutant_thorn','异变棘刺','',False)
exec("for loc in "+Path("tools/hearth_models.py").read_text().split("for loc in ")[-1])
