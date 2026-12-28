from pathlib import Path
exec(Path("tools/hearth_models.py").read_text().split("feet();disk")[0])
b(1,8,6.5,8,13,2,11,'slab')
b(6,8,7.65,8,13.5,.45,11.5,'gilt')
b(8,8,8,8,13,.25,11,'felt')
for x in [3,13]:
 for z in [4,12]:
  b(2,x,4,z,2.5,3,2.5,'legs')
  b(5,x,2.15,z,3,.7,3,'legs')
  b(6,x,4.95,z,2.8,.65,2.8,'legs')
for x in [5,8,11]:
 for z in [5,8,11]:
  b(9 if x==z==8 else 4,x,8.35,z,2.65,.45,2.65,'runes')
for d in [-1,1]:
 b(10,8+d*4.6,9.45,12.7,1.6,4,1.3,'leaf',d*22.5)
 b(11,8+d*3.2,10.35,12.7,1.25,3,1.35,'leaf',d*45)
b(7,8,6.8,2.15,2,2,1,'heart',45)
b(9,8,6.8,1.55,1.35,1.35,.25,'heart',45)
export('tree_desk','树下合成台','tnc:ironwood_winch tnc:pattern_scroll crafting_table',False)
exec("for loc in "+Path("tools/hearth_models.py").read_text().split("for loc in ")[-1])
