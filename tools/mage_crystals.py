from pathlib import Path as P
import sys,json,re,subprocess as sp
g=P(sys.argv[1]);m=P('modpack')/g.name;q=P('config/ftbquests/quests/chapters')
from pathlib import Path as P
import re,ast,base64,json,zipfile,sys,html,csv
g=P(sys.argv[1]);o=P('questbook/dawn/mage')
m=g/'kubejs';z=zipfile.ZipFile(g/'mods/tnc-1.0.0.jar')
t=(m/'startup_scripts/warrior_boss_materials.js').read_text('utf8')
drops=ast.literal_eval(t.split('global.tncBossSalvage = ')[1].split('.map(')[0])
boss=ast.literal_eval(t.split('global.tncPrismBosses = ')[1].split('global.tncWarStocks')[0].strip())
comm={}
for k in z.namelist():
 if k.startswith('data/tnc/commissions/') and k.endswith('.json'):
  v=json.loads(z.read(k))
  if v.get('kind')=='boss':comm[v['target']]=[v['level'],v['title'],v['story']]
special={'mowziesmobs:ferrous_wroughtnaut':[15,'炉门里的人','特别委托 · 锻铁密室。先确认铁甲巨人的攻击间隙，绕到背面。'],'twilightforest:naga':[20,'庭院里的蜕皮','特别委托 · 暮色森林纳迦庭院，击败纳迦后继续巫妖塔。'],'cataclysm:the_harbinger':[35,'没有下班的工厂','特别委托 · 远古工厂。先核实本包唤醒条件，再放进必经路径。']}
ranks='初级 精锐 勇者 王级 圣级 神级 传奇'.split()
levels=[1,10,16,23,30,36,41]
def grade(level):return max([i for i,n in enumerate(levels) if level>=n] or [0])
# chapter index, not a change to in-game access levels
groups=['','','极寒臼齿 九首活髓 翠庭鳞甲 暮光王冠 菌王犄角 雪岭霜皮 混沌笼栓 戏法面甲 夜巫命匣 日祭金面 不朽铆心 刻山石楔','紫晶螯尖 诡术咒印 招魂灯芯 石凝蛇瞳 焦沼颈甲 终末龙脊 沉船罗盘 高塔泪核 极光冰冠 冻原兽骨 空寂花蕊 鸣沙颚片 冥星残冠 狱铸指节 侦察镜片 猎行齿轴 荒冢盔钉 歼灭残轴 织惧毒钩','海渊吸盘 熔炉脊板 沙皇骨玺 赤焰逆鳞 永冻逆鳞 震霆逆鳞 受咒残剑 墨渊鳞笺 玄翎飞白 脉冲机核 日轮半玺 月轮半玺 嵌合胸骨 归誓护手 渊蚀骨刺 幽匿心鼓','焚天烙心 白霜源晶 断誓翎骨 黑曜碑心 虚空拳枢 狱火龙角 熔岩龟甲 星渊胃石 逐风缨羽 翠岚武印 黯铁獠牙 慈悲轮芯 双极王徽 裁决锋片 霜巨人指骨 猩红刃羽','星海浮珠 深渊潮珠 风暴螺心 百战盾骨 乱世冠冕 月魄骑印 白昼焰羽 永夜翼骨 不朽战冠 裂卷虎牙 天龙墨宝 山河笔锋 蚀月牙轮 熔核背棘']
allocation={drop:i for i,line in enumerate(groups) for drop in line.split()}
def png(b):return '<img alt="" src="data:image/png;base64,'+base64.b64encode(b).decode()+'">'
rows=[];icons={}
for key,name,d,*_ in drops+[[k,v,'魔·棱晶'] for k,v in boss.items()]:
 item='war_magic_prism' if key in boss else 'war_drop_'+key.replace(':','_')
 pic=png((m/f'assets/kubejs/textures/item/{item}.png').read_bytes());icons[d]=pic
 lv,title,note=comm.get(key,special.get(key,[0,'未匹配','先核对生成、召唤与重复挑战条件。']))
 i=6 if key in boss else max(allocation[d],grade(lv))
 origin='特别委托' if key in special else '酒馆委托' if key in comm else '未匹配'
 rows.append([i,name,d,key,'kubejs:'+item,origin,lv,title,note])
assert len(rows)==84 and len(allocation)==77
print('匹配',sum(x[5]=='酒馆委托' for x in rows),sum(x[5]=='特别委托' for x in rows))
for x in rows:
 if x[2] in ['极寒臼齿','紫晶螯尖','诡术咒印','海渊吸盘','熔炉脊板','焚天烙心','白霜源晶','星海浮珠']:print(x[:3])
pages=[
('凝出第一枚晶体','登记与首杖 · 法强 10','工作台无序合成','紫水晶碎片 ×4 ＋ 魔法丝线 ×2 ＋ 封魔瓷板 ×1','铜锭与紫水晶碎片各一，载魔炉用 40 M 炼八束丝。炉砖一块和两颗黏土球用 30 M 烧六块瓷板。合计采五枚碎片，八束丝分成凝晶两束、浸木一束、交单两束，余三束。','不设首领门槛。Self 赠晶保留，重制节点允许直接持有成品。',''),
('给晶体定下元素','精良杖 · 法强 25','纸皮压机 → 载魔炉','铭纹纸 ×1 ＋ 灵纹铁 ×1 ＋ 同系素材 ×4','纸皮配旋页丝，压出四张铭纹纸。用一张承载元素，其余留作练习。铁锭注魔 60 M 得灵纹铁。水用海晶碎片，火用烈焰粉，雷用紫水晶碎片，风用羽毛，土用下界石英，光用荧石粉，暗用末影珍珠。','主线不设首领。Lv.15 可提前挑战钢铁守护者，保留不朽铆心，到勇者再使用。',''),
('让二阶术稳定成形','精良杖不换 · 开二阶术','灵质调和釜 → 载魔炉','铭纹纸 ×1 ＋ 共鸣凝胶 ×1 ＋ 下列战利品各一件','琥珀灵漆和草木魔力丝各二，集露盏直供 240 M 制凝胶。让凝胶包裹晶核，带成品回书库完成二阶术研习。','锻铁密室 → 钢铁守护者。再循雪原寻找沉睡的霜喉。再进入暮色森林 → 纳迦庭院。纳迦战绩为下一章开塔。','不朽铆心 极寒臼齿 翠庭鳞甲'),
('铸成承压晶核','王级杖 · 法强 45','裂颚粉碎机 → 地热猪笼草 → 载魔炉','纯铁晶 ×3 ＋ 信仰精华 ×1 ＋ 下列战利品各一件','粗铁两份粉碎成三份湿铁砂。用暖椒、蜜粉和水瓶调蚀矿蜜露。猪笼草下垫岩浆块，侧有清水，三砂一露洗成三晶。','主世界紫水晶巢穴 → 紫水晶巨蟹。再纳迦庭院 → 巫妖塔 → 反弹弹体破盾。后者可在勇者时提前备料。','紫晶螯尖 暮光王冠'),
('把兽息压进晶格','王级杖不换 · 开四阶术','牧场供魔 → 共鸣锻压机','兽鸣脉核 ×1 ＋ 折叶膜 ×1 ＋ 下列战利品各一件','温差折叶产膜。牧场供给至少 600 M 兽息，锻压共需 2400 M，六次落锤出三枚脉核。余下两枚留给科技，晶体用于四阶术研习。','下界魂黑熔炉 → 下界合金巨兽。再主世界深海 → 巨怪船 → 操作甲板火炮。两处都要完成。','熔炉脊板 海渊吸盘'),
('折射昼夜之光','传说杖 · 法强 70','昼夜砂穗 → 载魔炉','昼夜透镜 ×1 ＋ 星髓晶 ×1 ＋ 下列战利品各一件','昼夜砂穗各经历白昼、黑夜 60 秒。昼夜砂、折叶膜、琥珀灵漆、曜纹金各一炼两面透镜。钻石注入 600 M 得一枚星髓晶。','下界燃烧竞技场 → 燃烧余烬 → 火之祭坛。再走霜星雪原剧情。最后在独立深渊试验塔持续超过 320 M/s 引发过载，讨伐魔力吞噬者，保留坍缩奇点用于复魔。','焚天烙心 白霜源晶 星渊胃石'),
('让晶体成为杖心','神杖 · 法强 100','星界锻造 → 终局凝晶','星界杖心 ×1 ＋ 镜鳞 ×4 ＋ 星海浮珠 ×1 ＋ 魔·棱晶 ×1 ＋ 七战全胜','锻造路线用八枚星髓晶、四枚暗影魔力结晶、一颗下界之星和 1000 M。备用杖心可另向维度精灵交一瓶品质 2、融合 100 的元素共鸣酊。镜鳞取自镜瓣夜蛾。','火焰巨人、蓝金水渊兽、黑魔法师、阿波罗、公孙衍（迷失）、磐岳与苍岚战将全部击败。每次合格击杀给两枚魔·棱晶，制杖只用一枚。再挑战天界水母，浮珠和镜鳞都要。末地高地虫洞 → 进入后击中小水母 → 真身。','魔·棱晶 星海浮珠')]
allocation['暮光王冠']=3
rows=[([3]+a[1:]) if a[2]=='暮光王冠' else a for a in rows]
for b,(lv,title,note) in comm.items():
 if b not in {a[3] for a in rows}:rows.append([grade(lv),b.split(':')[1],'无专属掉落映射',b,'','酒馆委托',lv,title,note])
for glob,i,k,n,item,why in [
 ('legendarymonsters*',1,'legendary_monsters:mossy_golem','苔藓傀儡','totem_of_moss','备选 · 图腾拓印铭纹纸。'),
 ('legendarymonsters*',2,'legendary_monsters:beheaded_knight','断首骑士','somber_key_blade','备选 · 作为凝胶定形模具，不消耗钥匙。'),
 ('L_Enders*',3,'cataclysm:coral_golem','珊瑚傀儡','crystallized_coral_fragments','备选 · 海洋路线的晶格材料。'),
 ('L_Enders*',4,'cataclysm:ender_golem','末影傀儡','void_core','备选 · 空间压缩用的稳定核心。'),
 ('legendarymonsters*',5,'legendary_monsters:annihilation_pursuer','湮灭追猎者','eye_crystal','备选 · 透镜的另一种聚焦介质。')]:
 mod=k.split(':')[0];jar=zipfile.ZipFile(next((g/'mods').glob(glob+'.jar')))
 loot='data/'+mod+'/loot_tables/entities/'+k.split(':')[1]+'.json'
 assert (mod+':'+item).encode() in jar.read(loot)
 assert k not in {a[3] for a in rows}
 rows.append([i,n,item,k,mod+':'+item,'模组原生',0,'候选精英 / 守卫',why+'已找到掉落表，名称暂译，生成与掉率待实测。 '+loot])
s="""<!doctype html><html lang=zh-CN><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>七阶凝晶 · 魔法师路线</title><style>*{box-sizing:border-box}body{margin:auto;max-width:1180px;padding:4%;background:radial-gradient(ellipse at 12% 0,#1b3945,transparent 660px),#09121e;color:#d6e3e8;font:16px/1.8 system-ui}h1,h2,h3,b{font-family:serif;color:#ffdd9d}h1{font-size:40px;margin:12px 0}h2{margin:0;font-size:25px}small,a,summary{color:#89d9cc}a{margin-right:1em}section{display:grid;grid-template-columns:110px 1fr;gap:15px;border-top:1px solid #52616a;padding:26px 0}section>img{width:96px;filter:drop-shadow(0 0 16px #6ad6ff44)}img{width:44px;vertical-align:middle;image-rendering:pixelated}article{display:grid;grid-template-columns:1fr 1fr;gap:24px}p{margin:8px 0}nav{padding:17px 0}strong{display:block;color:#fff0c9;padding:10px 0}label{margin-right:14px;display:inline-block}summary{cursor:pointer;padding:8px}details{border-bottom:1px solid #263a4c;overflow-wrap:anywhere}input,select{background:#16283a;border:1px solid #466575;color:white;padding:10px;margin:5px 6px 8px 0}input{width:min(350px,98%)}@media(max-width:700px){section{grid-template-columns:1fr}article{display:block}section>img{width:56px}}</style><small>ORIGIN MIRACLE　 /　法师主线　·　编排草案</small><h1>七阶凝晶</h1><a href="index.html">查看六章阵图 ↗</a><a href="M1.html">查看首杖法阵 ↗</a><a href="#pool">查看首领与战利品 ↓</a><p>材料和职称并行。可提前收集和交易，持有水晶后再核对协会职称。初级保留赠晶；精锐起拟将本阶材料封入水晶，交单时只扣一次。勇者和圣级以水晶研习新阶术，不换杖。水晶各自独立，不拆旧杖，也不消耗上阶水晶。</p><p>初级配方、首领掉落与委托取自本机。其余六阶凝晶、替代用途及研习消耗均为提案。早期不强制挑战首领。二阶以上拟以水晶替换重复的铜锭、普通木棍及已封入的素材；杖身改用两根魔法木棍，三阶与四阶的额外同系原料、钻石与合金留作旧订单对照，暂不叠加。首领战利品可先打后用，接单只影响额外收益。委托等级沿用配置，实际展示受职称与轮换影响。</p><nav>"""
for i,n in enumerate(ranks):s+=f'<a href="#m{i}">{n}</a>'
s+='</nav>'
for i,(title,benefit,machine,recipe,tech,hunt,options) in enumerate(pages):
 s+=f'<section id="m{i}">'+png(z.read(f'assets/tnc/textures/item/mana_crystal_{i+1}.png'))+f'<div><small>0{i+1}　{ranks[i]}　·　Lv.{levels[i]}　/　声望 {[0,100,180,300,450,650,900][i]}　·　{benefit}</small><h2>{title}</h2><strong>{"现有" if not i else "提案"}　{recipe}</strong><article><div><b>{machine}</b><p>{tech}</p></div><div><b>讨伐与探索</b><p>{hunt}</p></div></article>'
 for drop in options.split():
  a=next(a for a in rows if a[2]==drop)
  s+='<label>'+icons[drop]+drop+' · '+('七战全胜' if drop=='魔·棱晶' else (a[1]+(' Lv.'+str(a[6]) if a[6] else ' · 科技事件')))+'</label>'
 s+='</div></section>'
s+='<h2 id="pool">首领与战利品核对表</h2><p>星海浮珠、镜鳞和魔·棱晶都要收齐。苍岚战将对应「风暴后的第二把长枪」，需击破最终一相。其他终局战的开启方式待单独核实。已接单的玩家先留存制杖材料，避免将唯一一件战利品精炼。</p><p>队友的 84 个掉落来源中，45 个匹配酒馆首领任务，3 个匹配特别委托，36 个未匹配这两处。另列 50 个已有首领委托目标，以及 5 个原生掉落候选。未匹配不代表全包没有使用。配方所列首领全部必打，库中其他候选留作扩展。仅按实体 ID 对照，未逐只实测。创造模式不结算队友脚本掉落。</p><input placeholder="查首领、委托、材料、实体 ID" oninput="pick()"><select onchange="pick()"><option value="">全部职称</option>'+''.join('<option>'+r+'</option>' for r in ranks)+'</select><select onchange="pick()"><option value="">所有来源</option>'+''.join('<option>'+r+'</option>' for r in ['酒馆委托','特别委托','未匹配','模组原生'])+'</select><small id="count"></small>'
with (o/'crystals.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f);w.writerow('建议职称 首领 产物 实体ID 物品ID 匹配范围 配置等级 委托 说明'.split())
 for i,name,d,k,item,source,lv,title,story in sorted(rows):
  w.writerow([ranks[i],name,d,k,item,source,lv or '',title,story])
  s+=f'<details data-r="{ranks[i]}" data-s="{source}"><summary>{icons.get(d,"")} {ranks[i]}　{html.escape(name)}　·　{d}　 /　{source}　{("Lv."+str(lv)) if lv else ""} {html.escape(title)}</summary><p>{html.escape(story)}</p><small>{k}　{item}</small></details>'
s+="""<script>function pick(){let [a,b,c]=Array.from(document.querySelectorAll('input,select'),e=>e.value.toLowerCase()),n=0;for(let e of document.querySelectorAll('details')){e.hidden=!!((b&&e.dataset.r!=b)||(c&&e.dataset.s!=c)||!e.textContent.toLowerCase().includes(a));if(!e.hidden)n++}document.getElementById('count').textContent=n+' 项'}pick()</script></html>"""
(o/'crystals.html').write_text(s,'utf8')
print(len(rows))
