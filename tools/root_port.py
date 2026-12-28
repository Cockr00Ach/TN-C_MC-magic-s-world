from pathlib import Path
exec(Path("tools/hearth_models.py").read_text().split("feet();disk")[0])
# Fluted brass intake with twin gripping roots and a recessed throat
b(1,8,8,11,11,10,3,'plate')
b(8,8,8,9,10,9,1,'ceramic')
b(0,8,8,8,7,6,1,'throat')
for side in [-1,1]:
 b(5,8+side*4,8,7,1,6,3,'rim')
 b(6,8,8+side*3.5,7,7,1,3,'rim')
 for v in [-1,1]:
  b(7,8+side*3.55,8+v*3.05,6,1.2,1.2,1.2,'rivets',45)
  b(9,8+side*4.6,8+v*4,9.1,1,1,1,'dew',45)
 b(10,8+side*5.5,8,8,1.6,6,3,'root')
 b(11,8+side*4.9,4,7,1.5,3.5,2,'root',-side*22.5)
 b(10,8+side*3.35,2.3,7,1.3,3,1.5,'root',-side*45)
 b(11,8+side*4.65,12.35,8,1.5,4,2,'leaf',side*22.5)
 b(9,8+side*3.9,14,8,.8,1,1,'dew')
 b(8,8+side*1,8,6.9,1,2.8,.65,'chevron',-side*45)
 b(9,8+side*1,8,6.5,.65,2.6,.2,'chevron',-side*45)
export('root_port','根须入库口','tnc:sealed_tile tnc:vine_sinew*2 tnc:dewgrass_thread',False)
exec("for loc in "+Path("tools/hearth_models.py").read_text().split("for loc in ")[-1])
