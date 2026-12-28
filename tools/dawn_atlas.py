from pathlib import Path as P
import sys,re,json,zipfile,nbtlib,graphlib,math,itertools
g=P(sys.argv[1]);z=zipfile.ZipFile(g/'mods/tnc-1.0.0.jar')
q=g/'config/ftbquests/quests/chapters'
out=P('questbook/dawn')
src=(q/'om_mage_atlas.snbt').read_text('utf8')
def read(s):return nbtlib.parse_nbt(re.sub(r'(?<=[}\]"ebdLf0-9])\n(?=\s*[^}\]\s])',',\n',s))
head,t=src.split('\tquests: [\n')
body,tail=t.rsplit('\n\t]\n',1)
rows=re.findall(r'(?ms)^\t\t\{\n.*?^\t\t\}',body)
assert len(rows)==22
def uid(i):return re.search(r'\n\t\t\tid: "(.*?)"',rows[i])[1]
def change(i,root,title,desc,icon,goal,x,y):
 if i<len(rows):
  id_=uid(i);taskid=re.search(r'\n\t\t\t\tid: "(.*?)"',rows[i])[1]
 else:id_='0DAB000000000033';taskid='0DAB000000000034'
 task=('advancement: "tnc:'+goal+'"\n\t\t\t\tcriterion: ""\n\t\t\t\ttype: "advancement"') if '/' in goal else ('consume_items: false\n\t\t\t\titem: "tnc:'+goal+'"\n\t\t\t\ttype: "item"')
 row=f'''		{{
			dependencies: ["{uid(root)}"]
			description: ["{desc}"]
			entity_vis_size: 1.0f
			hide_dependency_lines: true
			icon: "tnc:{icon}"
			id: "{id_}"
			shape: "circle"
			size: 1.13d
			tasks: [{{
				id: "{taskid}"
				{task}
			}}]
			title: "{title}"
			x: {(x-960)/80}d
			y: {(y-540)/80}d
		}}'''
 if i==len(rows):rows.append(row)
 else:rows[i]=row
for i in range(7):rows[i]=re.sub('icon: ".*?"',f'icon: "tnc:mana_crystal_{i+1}"',rows[i])
change(7,0,'第一份委托','在云溪酒馆向艾琳登记，挑一张力所能及的委托。达成目标后回委托栏结算，收下第一笔酬金。','commission_board','onboarding/first_contract',155,335)
change(8,7,'第一把元素杖','带四根木棍、两枚铁锭和一枚初级魔力水晶去潮生制杖屋。向莉娅选定元素，领取任一系的一阶杖。','water_wand_1','ftb_origin/wand_1',325,175)
change(9,0,'第一块田','翻开魔植花园图鉴，按生长条件挑一株产魔植物。播种前先留出一格，给收集魔力的集露盏。','magic_garden_book','magic_garden_book',248,778)
change(10,9,'接住第一缕魔力','备好集露盏，把它放到产魔植物旁。打开魔力视野，观察花朵把魔力送进盏中的时刻。','dew_collector','dew_collector',415,933)
change(13,1,'牧场里的魔力','备好集息器，安置一只产魔异兽，按牧场图鉴喂它喜爱的食物，再用牧务杖绑定集息器。储魔鲸只能储存魔力。','breath_collector','breath_collector',543,713)
change(14,2,'雕花魔力餐盘','在餐盘的九个位置试放不同食材。手持食材点格子，空手潜行点错放的那一格就能取回。','carved_mana_platter','carved_mana_platter',700,330)
change(22,14,'第一道五行料理','放入至少两份食材，按 F8 查五行生克。若盘上提示相克，先调整相邻食材，再空手右键装盘。收下任一道没有相冲的成品。','concord_banquet','ftb_origin/atlas_meal',858,119)
meals=re.search(r'IDS=\{(.*?)\}',P('src/main/java/com/tnc/tnc/arcana/ArcanaMealItem.java').read_text('utf8'))[1]
meals=['tnc:'+n for n in re.findall('"([a-z_]+)"',meals) if n!='discord_mash']
assert len(meals)==7
p=out/'tech/data/tnc/advancements/ftb_origin/atlas_meal.json';p.parent.mkdir(parents=True,exist_ok=True)
p.write_text(json.dumps(dict(criteria=dict(obtain=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items=meals)])))),indent=2))
result=head.replace('origin_miracle_review/mage_atlas.png','dawn/atlas.png')+'\tquests: [\n'+'\n'.join(rows)+'\n\t]\n'+tail
qq=read(result)['quests']
assert len(qq)==23
for j in [11,12,*range(15,22)]:assert qq[j]==read(src)['quests'][j]
def xy(q):return round(q['x']*80+960),round(q['y']*80+540)
points={str(q['id']):xy(q) for q in qq}
assert len(list(graphlib.TopologicalSorter({str(q['id']):list(map(str,q.get('dependencies',[]))) for q in qq}).static_order()))==23
for u,v in itertools.combinations(qq,2):assert math.dist(xy(u),xy(v))>40*(u['size']+v['size'])+30
for node in qq:
 for ic in [node['icon'],node['tasks'][0].get('item'),*meals]:
  if ic:assert 'assets/tnc/models/item/'+ic[4:]+'.json' in z.NameToInfo,ic
 adv=node['tasks'][0].get('advancement')
 if adv:assert 'data/tnc/advancements/'+adv[4:]+'.json' in z.NameToInfo or adv.endswith('atlas_meal'),adv
(out/'om_mage_atlas.snbt').write_text(result,'utf8')
s=P('docs/playthrough-1215/法师七章/成长星图/mage_atlas.svg').read_text('utf8')
base=s[:s.index('<path d="M180 565C')]
for i,node in enumerate(qq):
 x,y=xy(node)
 for dep in node.get('dependencies',[]):
  u,v=points[str(dep)];k=(x+u)/2
  style='stroke="#efc276" stroke-width="3"' if i<7 else 'stroke="#8ce6ef" stroke-width="1.7" stroke-dasharray="4 9"'
  base+=f'<path d="M{u} {v}C{k} {v} {k} {y} {x} {y}" {style} fill="none" opacity=".72"/>'
for i,node in enumerate(qq):
 x,y=xy(node);sx,sy=xy(read(src)['quests'][i if i<22 else 7])
 start=s.index(f'<circle cx="{sx}" cy="{sy}" r="',s.index('<circle cx="180" cy="565"'))
 end=s.index('</g>',s.index(f'translate({sx} {sy}) rotate(270)',start))+4
 base+=f'<g transform="translate({x-sx} {y-sy})">'+s[start:end]+'</g>'
base+='<path d="M543 713Q623 900 718 875" stroke="#8ce6ef" fill="none" opacity=".45" stroke-dasharray="4 9"/><path d="M718 852l4 19 16 4-16 4-4 19-4-19-16-4 16-4Z" fill="#84d2e1"/></svg>'
(out/'atlas.svg').write_text(base,'utf8')
print('OK',len(qq))
