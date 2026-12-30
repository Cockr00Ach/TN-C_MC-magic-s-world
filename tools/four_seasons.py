from pathlib import Path
import json,csv,base64,re
base=Path('questbook/dawn')
out=base/'four'
out.mkdir(exist_ok=True)
_,I,B=json.JSONDecoder().raw_decode((base/'lifebook/index.html').read_text(encoding='utf8').split('const [pages,items,bio]=')[1])[0]
I['memory_bloom']=['留影花','绒球葱 + 紫水晶碎片 + 望远镜','候选版。朝目标种下，左上角显示前方 18 格，每秒 8 帧。空手右击开关，潜行右击调整朝向。距离上限 64 格，量子怪物留待以后。',base64.b64encode(Path('lensflower/src/main/resources/assets/tnclens/textures/block/memory_bloom.png').read_bytes()).decode(),[0,0]]
I['core'][2]='第一批建议留两枚给拘束笼和魔物熔核，余下一枚可任选一件装备。复做一批能再开三项用途。'
I['charge'][2]='史莱姆与烈焰人任选，池间转移不计产量。两枚分别装入下界和末地的根锚。'
I['life_tree'][2]='种在灌溉魔法土上，接浅魔池。右击树干沿用维度网络终端的搜索、排序、格子与合成操作，只加树纹和供魔条。断供锁定全部取出渠道，已有物品保留。'
from dawn_start import expand,links
expand(I,None,None,None)
P=[]
def page(name,desc,line,up,down):
 n=[]
 for sign,row in [(0,line),(-1,up),(1,down)]:
  assert len(row.split('|'))==9
  for x,group in enumerate(row.split('|')):
   for j,t in enumerate(group.split(),1):
    y=j*sign
    assert -3<=y<=2 and t in I
    n.append([t,x,y,x if y else x-1,y-sign])
 assert len(n)==len(set(a[0] for a in n))
 P.append([name,desc,n])
page('炉火与初杖','四种供魔任选。白天采露，夜里磨料，余热做饭。做出首杖后，在家中试一试咒式。',
'iron_ingot|forge_firebrick|magic_forge|spirit_iron|thread|blank|mana_sawmill|arcwood_rod|wand',
'dew morning brush|mill dirty|forge_core amethyst_shard|blood limit|copper_ingot|oak_log lamp|iron_axe|test chime|rank',
'furnace hand|cobblestone brick|forge_exhaust kiln|tile clay_ball|presswax sealwax|jar|idol heal|focus|crystal')
page('生根的工坊','从第一株绿脉枝开始持续供能。凝胶交给牧场，也能长出仓库、炼药器和活体机器。',
'verdant_vein_seed|dew_collector|mana_thread|mana_basin|mana_extractor|amber_varnish|pattern_scroll|vat|gel',
'fern shears|magic_soil_source|mana_meter|gut relic|verdant_branch|life_tree leafkey forest|rune_vellum mana_pulp_press|pot tonic|culture vine bank',
'memory_bloom|mana_bottle mana_infuser|mana_mirror|bath|jaw sample|jawpress grit|heatpot pure|alloy|gatehouse')
page('兽息与守卫','让牧场承担大功率锻压。先造一枚能改变战斗的脉核，再决定把下一枚用于保命、掘进或跨界。',
'pasture_staff|pasture_cage|breath_collector|radiant_gold|radiant_thread|radiant_basin|beast_resonance_pedestal|press|core',
'|meterleaf relief bed|empty_breath_jar|gold_ingot|foldleaf_film|lotus petal rescue|accessory_charger brace|carved_mana_platter meal|pack rootdrill oreseek',
'thorn host|queen heart|corebed nut|cannon pierce|trap loot|chime_bobbin|||gatehouse offer')
page('无魔之地','以魔物供能撑起跨界绿洲。在下界和末地各自养出能独立运转的地脉，让两界重获自然魔力。',
'star_marrow|ecology_restraint_cage|charge|reserve|abyss_mana_tower|dimensional_mana_prism|anchor|proof|world',
'sky_mana_launch_ring sky_mana_relay_ring marker|mana_spray_provoker living_mana_hood|star_thread star_basin|mana_relief_valve|tower_warning beast collapsed_mana_singularity|nether mech aegis|satellite field|end garden|bloom',
'diamond star_mirror|storm_crown_tip cycle_sandgrain|stellar_pinion|abyss_tower_brick|arcane_observatory eclipse_lens|gun rail|junction|relay|aurora_wings')
extra=dict(life_tree='buds branchs crown forest leafkey pollen rootport tree_seal desk',jawpress='winch sample mod',heatpot='acid safe slag',alloy='goldleaf corebed',pattern_scroll='dewgrass_thread',gut='stomach ash relic',magic_soil_source='bucket flowing_mana_bucket',lotus='vow buffer petal rescue',rootdrill='battery rubble tunnel mouth',cannon='seed barrel snare venom',corebed='shieldwall drill',host='spore fuse',gatehouse='offer dwarf reef treaty',beast='collapsed_mana_singularity singularity_mana_core',mech='aegis zero',sky_mana_launch_ring='stop home',arcane_observatory='corona_focusing_mirror',garden='moon_tide_basin mist_loom spirit_nurture_altar')
# Keep the living processing branch after gel, trade after animal cores.
P[1][2]=[n for n in P[1][2] if n[0]!='gatehouse']
P[1][2].append(['dewgrass_thread',6,-3,6,-2])
# A separate production path below the botanical main line.
for node in P[1][2]:
 if node[0] in ('jaw','sample','jawpress','grit','heatpot','pure','alloy'):
  i='jaw sample jawpress grit heatpot pure alloy'.split().index(node[0])
  node[1:]=[(4,1,4,0),(4,2,4,1),(5,2,4,2),(5,1,5,2),(6,1,5,1),(6,2,6,1),(7,2,6,2)][i]
for _,_,nodes in P:
 assert len(set((x,y) for t,x,y,*_ in nodes))==len(nodes)
 assert all(I[t][3] for t,x,y,*_ in nodes)
notes=[
'首炉预算约 282 M。炉身、炉口与排烟顶共用 39 块炉砖，做十批留一块。三锭灵纹铁 180 M，丝线 40 M，瓷板 30 M，木坯 20 M，锯台 12 M。多出的木坯可以做假人，比较同一咒式加词前后的耗魔与伤害。初晶首赠，补领方式待定。',
'首批 240 M 植物魔力出四份凝胶。集息器、灵兽共鸣台各留一份，另两份可先试魔药和魔藤。复做后再建树和合金线。树按持续供给 2 / 8 / 32 / 128 M/s 开放 54 / 216 / 864 / 3456 格，降档保留旧物。下排加工沿食人花颚的折线读，2 粗铁变 3 纯铁晶，取 2 晶加凝胶炼 2 锭生纹合金。',
'锻压一批 2400 M，至少 600 M 由动物提供。三枚脉核留两枚跨界，一枚自选。命魂莲单独蓄满 12000 M，碎瓣救命后回家满血，约一小时再生。工坊压力 40 预警、60 荆棘、85 寄生兽、100 停机。母体须主动引出，守卫按需供魔，平稳运行也能通关。',
'喷射环兼顾载人与物品传送。两枚熔核各供一界。先用棱镜建立临时绿洲，每界建一主锚与两副锚，分别断开外援 180 秒，本地持续产出 16 M/s。失败恢复供能即可重试。聚能塔过载首领独立于工坊压力，挑战和装备强化可选。']
links(extra,notes)
P[0][2]=[[t,x,y,6,1] if t=='focus' else [t,x,y,u,v] for t,x,y,u,v in P[0][2]]
h=Path('tools/workshop.template.html').read_text(encoding='utf8')
h=h[:h.index('<details')]+'''<div id=more></div><p id=note></p><details><summary>本章材料与支线工序</summary><table id=rows></table></details><p>四阶段设计稿　·　点击图标查看配方与用途。金线为主线，点线归类选修和备料，不代表合成前置。含未实装设计和示意图标。　<a href="routes.csv">下载对照表</a></p></main>
<style>a,#more button{color:#97d6c6}#note{padding:12px 18px;background:#171e29;border-left:2px solid #c19860;color:#ded5c4}.node span{font-size:clamp(10px,.89vw,14px)}#sky{min-width:1140px}#rows td:first-child{cursor:pointer}</style>'''+h[h.index('<script>'):h.index('function show()')]
h=h.replace('/*DATA*/',json.dumps([P,I,[]],ensure_ascii=False)).replace("['magic_forge','breath_collector','star_basin']","['dew','life_tree','lotus','world']").replace('function draw(k){','''function draw(k){location.hash=k;note.textContent=notes[k];sky.style.background='radial-gradient(ellipse at 50% 45%,'+['#653524','#14534c','#3c396c','#612043'][k]+',#0c1020 90%)';rows.innerHTML=ids[k].map(t=>'<tr><td onclick="choose(\\''+t+'\\');info.scrollIntoView()">'+items[t][0]+'</td><td>'+items[t][1]+'</td><td>'+items[t][2]+'</td></tr>').join('');''').replace('function choose(t){',r'''function choose(t){more.innerHTML=(extra[t]||'').split(' ').filter(Boolean).map(a=>'<button onclick="choose(\''+a+'\')">◇ '+items[a][0]+'</button>').join('');''')
h=h.replace('<details>', '''<div id=budget><b>首杖试算　·　282 M</b>　每项按实际采集次数计算，手动补齐余量。<p>
<label>晨露 <input type=number min=0 value=10></label>
<label>微光露 <input type=number min=0 value=5></label>
<label>腐肉 <input type=number min=0 value=8></label>
<label>取血点数 <input type=number min=0 max=6 value=0></label></p><p id=result></p></div>
<style>#budget{background:#101924;padding:16px}#budget input{width:70px;color:#ffd185;margin-right:15px}</style><details>''').replace('location.hash=k;', 'budget.hidden=k!==0;location.hash=k;').replace('function draw(k)', '''function calc(){let [a,b,c,d]=[...budget.querySelectorAll('input')].map(e=>Math.min(+e.max||9999,Math.max(0,Math.floor(+e.value))));let z=a*6+b*12+c*4+d*8,j=Math.max(0,282-z);result.textContent='采露 '+(a*6+b*12)+' M　·　手摇 '+c*2+' 秒得 '+c*4+' M　·　血契 '+d*8+' M　｜　还需掌心注魔 '+j+' M，约 '+Math.ceil(j/25)+' 次。余量 '+Math.max(0,z-282)+' M'}budget.oninput=calc;calc();function draw(k)''')
ids=[]
with (out/'routes.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f);w.writerow(['阶段','显示','代号','列','行','名称','材料与条件提案','用途'])
 for name,desc,n in P:
  d={t:(x,y) for t,x,y,*_ in n}
  for t in list(d):
   for a in extra.get(t,'').split():d.setdefault(a,('',''))
  ids.append(list(d))
  for t,(x,y) in d.items():w.writerow([name,'工序' if y=='' else '支线' if y else '主线',t,x,y,*I[t][:3]])
print(list(map(len,ids)),len(set(sum(ids,[]))))
(out/'index.html').write_text(h+'const [extra,notes,ids]='+json.dumps([extra,notes,ids],ensure_ascii=False)+';draw(+location.hash.slice(1)||0)</script>',encoding='utf8')



