import re,json,sys
from pathlib import Path as P
src=P(sys.argv[1])
out=P('questbook/dawn');out.mkdir(exist_ok=True)
for w in [True,False]:
 name='om_review_'+('welcome' if w else 'mage')
 path=src/(name+'.snbt')
 s=path.read_text('utf8')
 head,tail=s.split('\tquests: [\n')
 body,foot=tail.rsplit('\n\t]\n',1)
 rows=body.split('\n\t\t{\n')
 rows=['\t\t{\n'+r for r in rows[1:]] if not rows[0].strip() else [rows[0]]+['\t\t{\n'+r for r in rows[1:]]
 assert len(rows)==(4 if w else 16)
 head=re.sub(r'(?s)\timages: .*?\torder_index:', '\timages: [{\n\t\theight: 15.75d\n\t\twidth: 28.0d\n\t\tx: 0.0d\n\t\ty: 0.0d\n\t\trotation: 0.0d\n\t\timage: "tnc:textures/quest/dawn/'+('welcome' if w else 'forge')+'.png"\n\t}]\n\torder_index:',head)
 def uid(i):return re.search(r'\n\t\t\tid: "(.*?)"',rows[i])[1]
 def put(i,x,y,size=1.2):
  for key,val in [('x',x),('y',y),('size',size)]:rows[i]=re.sub(r'(\n\t\t\t'+key+r': )[-.\d]+d',lambda m:m[1]+str(float(val))+'d',rows[i])
 def deps(i,*args):
  r=re.sub(r'\n\t\t\tdependencies: \[[^]]*\]','',rows[i])
  rows[i]=r.replace('{\n','{\n\t\t\tdependencies: '+json.dumps([uid(j) for j in args])+'\n',1)
 def add(title,icon,desc,x,y,parents=[],task='type: "checkmark"',size=1.25):
  i=len(rows);base=0x0d0a000000000000+int(w)*1000+i*2
  rows.append(f'''		{{
			description: [{json.dumps(desc,ensure_ascii=False)}]
			icon: "{icon}"
			id: "{base:016X}"
			shape: "circle"
			size: 1.0d
			tasks: [{{
				id: "{base+1:016X}"
				{task}
			}}]
			title: "{title}"
			x: 0.0d
			y: 0.0d
		}}''')
  put(i,x,y,size)
  if parents:deps(i,*parents)
 if w:
  for i,p in enumerate([(0,-2.4,1.9),(0,3.8),(-4,4.2),(0,.7,1.5)]):put(i,*p)
  rows[0]=rows[0].replace('领取初次远行','云溪的浮岛上，塔楼藏着七系术卷，炉火旁的师傅正等人试刀。两条路都从酒馆开始。领取初次远行')
  for side,entries in enumerate([
   [('魔法师','astral_hat_2','拿到第一把元素杖后，去天空岛图书馆找庄鹊。书墙后的大书库收藏着七系术卷。先试一个单体法术，再决定主修哪一系。'),
    ('固有魔法','water_wand_1','按 V 打开魔法石。先看亲和与阶位，再花研习点解锁法术，装入槽位。持杖右键与 2–9 施放，1 翻页。'),
    ('元素塑形','lightning_wand_1','翻阅元素卷，按书中咏唱词施法。记录后可以在魔法笔记选择兼容的附加词，试试巨大与齐发。持杖用 Alt + 1–9 也能施放调配好的咒句。'),
    ('法强与共鸣','star_marrow','初杖提供 10 法强。每点法强为法术引擎伤害增加 1%，同系共鸣另乘 1.25。拿相同的法术换两把杖试试。'),
    ('随身饰品','dew_ward_charm','先从花圃护符认识饰品。查看物品说明中的佩戴部位，再把它放进对应饰品栏，比较佩戴前后的变化。')],
   [('战士','crimson_warblade','从莉娅的战士入门开始。拿起一把趁手的兵器，翻开战士图鉴，确认武器分支与招式。先学会接下一刀，再追求处决。'),
    ('磨砺','fine_forge_hammer','拥有战士天赋后，查看图鉴中的磨砺值和训练要求。达到条件便会开放招式，解锁不会花掉磨砺。'),
    ('振刀','bronze_dao','敌人的刀锋将至时按右键。起手前 0.3 秒可以完美反击，失手后有 5 秒冷却，先拉开距离。'),
    ('破振刀','earthshaker_hammer','对手摆出架势时，依次按 E、Q、左键。命中能打断架势，给下一段连招留出空隙。'),
    ('连招与处决','coiled_dragon_spear','持武器打开图鉴，按当前分支列出的次序出招。先练短连段，等敌人残血再尝试连招处决。'),
    ('双奥义','dragon_sword','持武器查看图鉴的专属奥义。四级及以上武器可以使用第二奥义，留意最后一键的区别。大招结束后有 7 秒闪避免冷却。')]]):
   for j,(t,ic,desc) in enumerate(entries):
    x,y=[(7,-2.4),(8.8,1),(5.2,1),(10,4.2),(7,4.2),(4,4.2)][j]
    add(t,'tnc:'+ic,desc,x if side else -x,y,[],size=2 if not j else 1.35)
  rows[2]=rows[2].replace('曙光下的花园','魔法植物 · 曙光花园')
  foot=foot.replace('云溪界 · 启程','Origin Miracle · 启程')
 else:
  for i,p in enumerate([(-7,-5.4),(-3.45,0),(-7.5,5.3),(0,0,1.9),(0,-3.45,1.5),(0,3.45),(-11,5.3),(-11,2.9),(-7.5,2.9),(-5.5,2.9),(6,0),(8.4,0),(11,-3.9),(11,-1.3),(11,1.3),(11,3.9)]):put(i,*p)
  rows[0]=rows[0].replace('首杖从铜锭和木棍开始','向 Self 领取首杖材料，再到艾琳处登记')
  rows[1]=rows[1].replace('copper_ingot','iron_ingot').replace('铜','铁').replace('杖胚的第一抹铁','锻出杖箍')
  rows[3]=rows[3].replace('4 根木棍和 2 枚铜锭','4 根木棍、2 枚铁锭和 1 枚初级魔力水晶')
  rows[4]=rows[4].replace('初级 · 协会记载','初级魔法师 · 协会登记').replace('tnc:dew_ward_charm','tnc:astral_hat_2')
  for t,ic,x,y,ps,desc in [
   ('第一块木板','oak_planks',-11,-2,[0],'任意原木拆成木板，留几块用来做工具。'),
   ('木镐','wooden_pickaxe',-12,1,[5],'三块木板和两根木棍做木镐，去露出石面的山脚采石。'),
   ('木斧','wooden_axe',-9.6,1,[5],'用木斧备好木材，烧成木炭可给熔炉供火。'),
   ('采集圆石','cobblestone',-8,-2,[16],'用镐采下圆石。八块能围出一座熔炉，另留三块做石镐。'),
   ('炉火','furnace',-5.7,-2,[19],'用石镐采集粗铁，放进熔炉，添入煤炭或木炭。'),
   ('初级魔力水晶','tnc:mana_crystal_1',3.45,0,[],'初次与酒馆的 Self 交谈，收下制杖材料。晶体嵌入杖首，决定杖胚能承载的力量。')]:
   if ':' not in ic:ic='minecraft:'+ic
   task='type: "item"\\n\\t\\t\\t\\tconsume_items: false\\n\\t\\t\\t\\titem: "'+ic+'"'
   if ic.endswith('planks'):task='type: "advancement"\\n\\t\\t\\t\\tadvancement: "tnc:ftb_origin/dawn_planks"\\n\\t\\t\\t\\tcriterion: ""'
   add(t,ic,desc,x,y,ps,task.replace('\\n','\n').replace('\\t','\t'))
  deps(1,20);deps(5,16);deps(3,1,4,5,21)
  put(5,-10.9,-.4)
  add('杖身 · 四根木棍','minecraft:stick','备齐四根木棍，在制杖屋交给莉娅。',0,3.45,[5],'type: "item"\n\t\t\t\titem: "minecraft:stick"\n\t\t\t\tcount: 4L\n\t\t\t\tconsume_items: false')
  deps(3,1,4,22,21)
  rows[5]=rows[5].replace('count: 4L','count: 1L').replace('任意木材加工成四根木棍，带给潮生制杖屋。','两块木板上下叠放，做出木棍。')
  put(10,5.8,-3);put(11,8.4,-3)
  put(17,-12,1.55);put(18,-10,1.65);put(7,-11,4);put(8,-8,4);put(2,-8,6);put(6,-11,6);put(9,-5.4,4);deps(2,8)
  deps(4,0)
  put(0,-11,-5.4)
  for i,ic in [(10,'dungeon_handbook'),(11,'magic_garden_book'),(13,'adventure_handbook')]:rows[i]=re.sub('icon: ".*?"','icon: "tnc:'+ic+'"',rows[i])
 result=head+'\tquests: [\n'+'\n'.join(rows)+'\n\t]\n'+foot
 assert '铜锭' not in result
 (out/path.name).write_text(result,'utf8')
 print(name,len(rows))

