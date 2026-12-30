from pathlib import Path
s=Path('tools/root_preview.py').read_text('utf8').split("(O/'roots.html')")[0]
s=s[:s.index("names=")]+"""names=['chime_bobbin','pulse_press','pulse_core','pulse_ram']
for k in names:
 folder='item' if k in ('chime_bobbin','pulse_core') else 'block'
"""+s[s.index(' m=json.loads'):]
s=s.replace("A/'models/block'","A/'models'/folder").replace('生根的工坊 · 第二阶段','兽息与守卫 · 共鸣锻压').replace('slice(0,6)','slice(0,3)').replace('i<3?17:-18','0').replace('setScalar(1.38)','setScalar(i===1?2.65:1.6)').replace('i<3?46:95','91')
s=s[:s.index('let labels=')]+"""let labels=['响绒线轴','共鸣锻压机','兽鸣脉核']
"""+s[s.index('Object.keys(parts).slice'):]
s=s[:s.index('let jaw=')]+"""let ram=new T.Group()
roots[1].add(ram);build(ram,'pulse_ram',[0,0,0])
"""+s[s.index('rx=.29'):]
s=s[:s.index(' const time=')]+""" ram.position.y=clock%8<6?-4.5*Math.pow(Math.sin(clock*Math.PI),4):0
"""+s[s.index(' draw();request'):]
exec(s)
(O/'pulse.html').write_text(doc,encoding='utf8')
