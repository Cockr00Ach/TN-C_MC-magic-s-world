from collections import defaultdict
flows={}
for l in (D/'双线.txt').read_text('utf8').splitlines():
 if '|' in l:
  key,motif,hub,end=l.split('|');flows[key]=(motif,hub,end,[],[])
 else:flows[key][4 if l.startswith(':') else 3].append(l.lstrip(':').split('>'))
for p in rows:
 k=p['id']
 if k not in flows:continue
 motif,hub,end,paths,rank=flows[k];p.update(motif=motif,reel=False)
 ns=p['nodes'];original={n[0]:n for n in ns};pos={};edges=[];new=[];alts=[]
 if k=='M2':
  paths[:]=[paths[i] for i in [0,1,2,6,7,3,4,5,8]]
  for a in paths[2:]:a.append('主2')
 if k=='M3':
  for a in paths[:2]:a.append('主3')
  for a in rank:a.insert(-1,'主4')
 if k=='M6':
  for a in rank:a.append('主5')
 def add(t,x,y):
  if t in pos:return
  pos[t]=[x,y]
  if t not in original:
   new.append([t,t,'路线提示','建议路径 · 已有成品可跳过',tips.get(t,'沿图中来路取得或完成。前置用于引导，不重复扣除材料。')])
 def wire(x,y):
  if [x,y] not in edges:edges.append([x,y])
 tips={'空手取木':'先徒手敲一块原木，才能制作第一把木斧。','圆石×11':'留三块做石镐、八块围一圈做熔炉。','点燃传送门':'用铁锭和燧石做打火石，空出门框四角只需十块黑曜石。也可使用已有传送门。','信仰碎片×9':'netherman:faith_part 九片填满工作台，合成 netherman:faith_essence。','回看七系源头':'返回 M2 看七条获取路线，按本页数量备齐同一种。','终试资格':'本人神级印、冒险等级与神杖齐备后申请。','灵魂沙×4':'四块灵魂沙摆成 T 形，顶上放三枚凋灵骷髅头。','魔力炉':'八块炉砖围一座熔炉，星髓晶每枚消耗一颗钻石和600魔力。'}
 N=max(map(len,paths));R=max(map(len,rank));mid=len(paths)-1
 for i,a in enumerate(paths):
  for j,t in enumerate(a):
   if t in pos:continue
   x=j*2.4
   if j:x=max(x,pos[a[j-1]][0]+2.4)
   if t in ['主2','主3'] and (k,t) in [('M2','主2'),('M3','主3')]:x=(N-1)*2.4
   add(t,round(x,2),i*2.1)
  for x,y in zip(a,a[1:]):wire(x,y)
  if k=='M6' and i==6:continue
  if k=='W3' and i>1:continue
  wire(a[-1],hub)
 H=max(x for x,y in pos.values())+2.6
 add(hub,H,mid*1.05)
 for i,a in enumerate(rank):
  for j,t in enumerate(a):add(t,H+5.2+i*2.5,mid*1.05-(len(a)-j)*2.1)
  for x,y in zip(a,a[1:]):wire(x,y)
  wire(a[-1],end)
 add(end,H+5.2,mid*1.05);wire(hub,end)
 if k=='M7':wire(hub,'终试资格')
 if k in ['M1','M2']:wire(hub,'主5')
 if k=='M3':p['gate']+=' 地牢二选一，信仰精华和共振晶体任选一件作为拟议研究样品，未接入前仅展示。'
 if k=='M5':p['gate']+=' 纹石入场和星界杖心研究为两条不同用途的路线，杖心自选。'
 if k=='M6':p['gate']+=' 禁书至使徒为旁路，不消耗方舟制杖。'
 p['logic']={'W3':'沼铁或深层合金任选一种样品 + 远征兵器与守关战绩 → 勇者战士仪式','M1':'首杖 + 本人同系施法 → 初级仪式','M2':'木铜 + 七系任选一支 → 精良杖 ｜ 初级印 + Lv.10 + 连续施法 → 精锐仪式','M3':'遗庭或地牢 + 任选研究样品（拟议） ｜ 精锐印 + 任一战绩 + 移动施法 → 勇者仪式','M4':'王杖 + 勇者印 + Lv.25 + 真镜战绩 → 王级仪式','M5':'王杖 + 试场凭据 ｜ 王印 + 三选一战绩 + 元素见证 → 圣级仪式','M6':'传说杖 + 圣印 + Lv.50 + 两战任选其一 → 神级仪式','M7':'神杖 + 神印 + Lv.85 → 终试 → 圣堂战绩 → 传奇仪式'}[k]
 if k=='M2':
  pos['主2']=[21.6,10.5]
  for a in paths[5:]:
   for j,t in enumerate(a[:-1]):pos[t][0]=round(19.2-2.4*(len(a)-2-j),2)
  pos[hub][1]=pos[end][1]=10.5
 if k=='M1':
  pos['主2'][0]=pos['主3'][0]=4.8
 if k=='W3':
  pos['四料合成']=[7.2,5.25];pos['旁5']=[12,5.25]
  original['旁5'][4]=original['旁5'][4].replace('锁在同一炉里','放在同一张工作台上').replace('每炉出两锭','无序合成一次得两锭')
 if k=='M5':
  edges.remove(['旁3',hub])
  pos['旁4']=[9.6,6.3];pos['旁6']=[14.4,4.2]
 if k=='M2':
  add('琥珀矿',0,18.9);add('旁1',2.4,18.9);add('琥珀灯',4.8,18.9)
  wire('琥珀矿','旁1');wire('旁1','琥珀灯')
 if k in ['M2','M4','M6','M7']:
  pos['材1'][0]=round(H-5,2);pos['材2'][0]=round(H-5,2)
 for t in pos:pos[t]=[round(v,2) for v in pos[t]]
 for t,n in original.items():
  if t not in pos and not t.startswith("材"):alts.append(t)
 p.update(pos=pos,edges=edges,extras=alts,hub=hub,end=end)
 ns.extend(new)
 assert len(set(map(tuple,pos.values())))==len(pos),k
 assert all(x in pos and y in pos for x,y in edges)
notes={
'原木':'徒手取原木，木板、工作台和第一把木斧写在同一条提示里。木斧只提高效率。',
'石镐':'木镐先采圆石，三块做石镐，另备八块做熔炉。',
'熔炉':'用石镐采两块粗铜，加燃料烧成两锭。已有铜锭可直接交制杖师。',
'黑曜石×10':'以铁锭和燧石合成打火石点门。可借用现成传送门。',
'琥珀矿':'ec_ad:amber_ore 的掉落表含琥珀。此路为工坊照明支线。',
'琥珀灯':'ec_ad:amber_lamp ｜ 中央荧石粉，四向各放一枚琥珀。可作家居陈设，不替代魔力灯。',
'疾风研究':'共振晶体仪式要求 mistral 研究，进神龛不等于研究完成。',
'风核×2':'goety:wind_core ｜ 天系仪式以空白核心 goety:empty_focus 激活，羽毛、荧石粉、音符盒、甘蔗和草各一份。一次得两枚。',
'玉块启仪':'天系仪式用 forge:storage_blocks/jade 激活，海晶类宝石 forge:gems/prismarine、石英和一枚风核各一份，得到共振晶体。',
'暗影生物':'使用符合条件的暗影、幽灵等生物。按实体注册路径判定，外观不作依据。',
'约束装置':'约束装置保持供能，与同一玩家的集能罩相距不超过六格。',
'日照镜面':'罩旁的镜面白天须露天见光。每400刻检查空产物槽，记得逐次取走，攒齐四枚。',
'四料合成':'工作台无序放入抗性钢锭、监守者脉络、回响碎片、酸性胆汁各一，得两锭。交一留一。',
'冶炼沼铁':'粗沼铁可用熔炉或高炉加工，协会样品要求两锭。'}
for p in rows:
 if p['id']=='T2':
  p['nodes'].extend([['矿1','粗秘银','持有检查','dwarfs_tyranny:raw_mythril','也可以直接使用秘银矿石。'],['矿2','熔炉或高炉','路线提示','秘银支线','粗秘银或矿石任选其一。九粒秘银也可合成一锭。']])
  p['pos'].update({'矿1':[1,-2],'矿2':[4,-2]});p['edges'] += [['矿1','矿2'],['矿2','旁6']]
 for n in p['nodes']:
  if n[0] in notes:n[4]=notes[n[0]]
  if n[3].startswith('skarrier_mobs') or 'deep_alloy_sample' in n[3]:n[4]=n[4].replace('锁在同一炉里','放在同一张工作台上').replace('每炉出两锭','无序合成一次得两锭')
  if n[3]=='goety:resonance_crystal':n[4]=notes['玉块启仪']
table=table[:1]
for p in rows:
 for t,name,kind,code,tip in p['nodes']:
  table.append('\t'.join([p['id'],t,name,*map(str,p['pos'].get(t,['附页','附页'])),','.join(y for x,y in p['edges'] if x==t),kind,code]))
(D/'排版坐标与依赖.tsv').write_text('\n'.join(table),'utf-8-sig')
print('total',len(table)-1)
