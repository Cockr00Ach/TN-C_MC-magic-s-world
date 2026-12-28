from pathlib import Path
exec(Path('tools/hearth_models.py').read_text().split('feet();disk')[0])
# Basalt seat, four curled sepals, central germinating heart
disk(4,1,2,14);disk(6,2.35,.7,13);disk(1,3.55,1.7,12);disk(8,4.7,.6,13)
b(8,8,6,8,6,2,6,'root')
b(9,8,8,8,4,3,4,'heart',45)
b(9,8,10,8,3.6,4,3.6,'heart')
b(15,8,12.5,8,1.8,1.8,1.8,'bud',45)
for d in (-1,1):
 for f in (-1,1):
  x=8+4*d;z=8+4*f
  b(10,x,7.1,z,3.2,5,3.2,'sepal',d*22.5)
  b(11,x-d*1.6,10,z,2,3.8,2,'tip',d*22.5)
  b(7,x-d*2.3,11.9,z,1.2,1.2,1.2,'seed',45)
  b(5,x,5.3,z,3.6,.8,3.6,'clasp')
  b(9,x,3.5,8+6*f,1.2,1.2,.5,'marker',45)
 for axis in (0,1):
  for off,span,r,i in [(1.35,2.7,2,8),(2.95,.5,2.45,6),(4.1,1.8,1.5,5)]:
   v=8+d*(8-off)
   b(i,v if axis else 8,8,8 if axis else v,span if axis else r,r,r if axis else span,'jack')
b(5,8,.5,8,2,1,2,'jack')
export('guard_nest','守卫母巢','tnc:living_alloy tnc:resonance_gel tnc:spirit_iron*2')
disk(1,1,2,11);disk(10,2.5,1,12)
for d in (-1,1):
 for f in (-1,1):
  b(11,8+d*4,3.8,8+f*3,4,1.4,2.5,'frond',d*22.5)
  b(5,8+d*3.25,6.1,8+f*2,1.25,5,1.6,'support',-d*22.5)
b(10,8,5,8,4,4,4,'stem')
disk(5,8,1.5,9,1);disk(11,9.5,1.5,10,1)
for d in (-1,1):
 for a in (0,1):
  b(10,8+d*3 if a else 8,11.5,8 if a else 8+d*3,2 if a else 4,3,4 if a else 2,'tube')
  b(6,8+d*3 if a else 8,13,8 if a else 8+d*3,2 if a else 4,.75,4 if a else 2,'lip')
 for f in (-1,1):
  b(12,8+d*3,11.6,8+f*3,1.5,3.3,1.5,'thorn',-d*22.5)
  b(14,8+d*3.9,13.45,8+f*3,.8,1.4,.8,'tip',-d*22.5)
b(0,8,10.5,8,4,.5,4,'bore')
b(9,8,11,8,2.6,1.3,2.6,'seed')
export('thorn_mortar','荆棘迫击炮','tnc:pod_bud tnc:living_alloy*2 tnc:vine_sinew')
b(10,8,6,8,6,6,5,'bud',45)
b(11,8,9,8,5,5,4,'bud')
for d in (-1,1):
 b(12,8+d*3,9,8,1.5,4,2,'thorn',-d*22.5)
 b(14,8+d*4,11,8,1,1.5,1,'tip',-d*22.5)
b(6,8,7.75,5.7,5.5,1,.75,'band')
b(9,8,9.6,5.7,1.5,1.5,.75,'seed',45)
export('pod_bud','荚炮幼芽','tnc:rainproof_pod arrow*4 tnc:jaw_sample',False)
exec("for loc in "+Path("tools/hearth_models.py").read_text().split("for loc in ")[-1])
