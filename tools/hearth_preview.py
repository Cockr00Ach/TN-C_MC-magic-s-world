from pathlib import Path
s=Path('tools/root_preview.py').read_text().split("(O/'roots.html')")[0]
s=s.replace('jaw_crusher thermal_pitcher root_vat sap_still digest_pool mana_spring life_tree','hand_mill blood_font spring_idol heat_rack wax_press night_ward trial_chime hand_mill_rotor').replace("names+['jaw_crusher_head','thermal_pitcher_lid']","names").replace("生根的工坊 · 第二阶段","炉火与初杖 · 第一阶段").replace("['裂颚粉碎机','地热猪笼草','灵质调和釜','药性分馏器','魔力消化池','回魔温泉']","['手摇榨魔磨','血契池','归泉雕像','余热烘架','封蜡压印台','逐夜灯台','试法风铃']").replace('slice(0,6)','slice(0,7)').replace('(i%3-1)*40,i<3?17:-18','i<3?(i-1)*39:(i-4.5)*29,i<3?17:-18').replace('((i%3+.5)*100/3)','(i<3?(i+.5)*100/3:(i-2.5)*25)')
s=s[:s.index("let jaw=")]+"""let wheel=new T.Group();roots[0].add(wheel);build(wheel,'hand_mill_rotor',[0,0,0])
"""+s[s.index("rx=.29"):]
s=s[:s.index(' const time=')]+' wheel.rotation.y=clock*Math.PI\n'+s[s.index(' draw();request'):]
exec(s)
(O/'hearth.html').write_text(doc,encoding='utf8')
