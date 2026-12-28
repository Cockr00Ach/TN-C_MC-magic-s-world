from pathlib import Path
s=Path('tools/root_preview.py').read_text().split("(O/'roots.html')")[0]
s=s[:s.index("names=")]+"""names=['guard_nest','thorn_mortar']
for k in names:
"""+s[s.index(' m=json.loads'):]
s=s.replace('(i%3-1)*40,i<3?17:-18','(i-.5)*54,0').replace('setScalar(1.38)','setScalar(2.87)').replace('((i%3+.5)*100/3)','((i+.5)*50)').replace('i<3?46:95','91').replace('生根的工坊 · 第二阶段','守卫母巢 · 植物防线').replace('裂颚粉碎机','守卫母巢').replace('地热猪笼草','荆棘迫击炮')
s=s[:s.index('let jaw=')]+s[s.index('rx=.29'):]
s=s[:s.index(' const time=')]+s[s.index(' draw();request'):]
s=s.replace("document.querySelector('header').append(button)","").replace('点击暂停动作','植物防线').replace('rx=.29','rx=.43')
exec(s)
(O/'guards.html').write_text(doc,encoding='utf8')
