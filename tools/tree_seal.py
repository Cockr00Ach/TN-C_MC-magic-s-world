from pathlib import Path
exec(Path("tools/hearth_models.py").read_text().split("feet();disk")[0])
# Twin leaves supporting a faceted emerald over a gold signet
b(5,8,7.5,8,8.4,8.4,2,'seal',45)
b(7,8,7.5,6.9,7.9,7.9,.45,'gilt',45)
b(4,8,7.5,6.55,6.9,6.9,.35,'enamel',45)
b(8,8,7.5,6.25,4.8,4.8,.35,'jade',45)
b(9,8,7.5,5.95,3.3,3.3,.5,'jade',45)
b(15,7.55,8,5.6,1,1,.25,'glint',45)
for d in [-1,1]:
 b(6,8+3.4*d,7.5,6.1,1,1,.65,'inlay',45)
 b(10,8+3.6*d,4.6,7,1.5,4.8,1.4,'frond',-45*d)
 b(11,8+5.65*d,6.6,7,1.25,3.3,1.4,'frond',-22.5*d)
 b(7,8+6*d,8.3,7,.85,1.1,1,'frond',22.5*d)
 b(6,8+d*1.25,13.35,8,.65,2.7,1,'bail')
for h in [12,14.7]:b(7,8,h,8,3.15,.65,1,'bail')
b(7,8,2.25,6.5,1.6,1.6,1.5,'tip',45)
export('tree_seal','树心封印','tnc:singing_foil tnc:resonance_gel tnc:rune_vellum',False)
exec("for loc in "+Path("tools/hearth_models.py").read_text().split("for loc in ")[-1])
