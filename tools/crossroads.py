from pathlib import Path
src=Path('tools/renewal.py').read_text(encoding='utf8')
a,b=src.split('I={t:I[t] for _,_,nodes in pages')
exec(a.replace("out=base/'renewal'","out=base/'crossroads'"))
extra={}
def branch(k,name,form,r,note):
 add(k,name,form,r,note)
 extra[k]=name
def extend(i,x,y,*keys):
 for j,k in enumerate(keys):
  sign=1 if y>0 else -1
  v=y+sign*j
  pages[i][2].append([k,x,v,x,v-sign])
branch('bead','余火珠','orb3','炉炼 · 红砖 1 + 紫晶碎片 1 → 3 颗 ｜ 15 M','每颗从炉内另存最多 30 M。出门带走余量，装回设备归还剩余值。空珠可复用，拆卸不复制。')
branch('reservepin','应急杖扣','shield1','余火珠 1 + 魔法丝线 1 + 灵纹铁 1','只在下一发法术差 1–30 M 时补足差额，优先用角色自身魔力。失败不扣珠内余额。可换空珠，不加施法上限。')
branch('warm','余热蓄座','still3','炉砖 4 + 封魔瓷板 1 + 铜锭 2','贴炉放置，三颗珠共存 90 M。只有工序完结后才接收炉内剩余魔力。下次炉炼先抵扣余量，拆除保留珠内余额。')
branch('batch','连炉模具','plate4','封魔瓷板 2 + 铁锭 1','同类材料可一次放一组。逐件扣魔，不足就停，不吞原料。首批三枚灵纹铁只需设一次，整批仍花 180 M。')
branch('recast','退火钳','wand3','灵纹铁 2 + 魔法丝线 1','仅回收本工坊新做的错版零件。预览返还整份原料的六成向下取整，不返魔力、催化剂和赠礼。没有可返材料时禁用。')
branch('repair','补缀炉模','mill4','封魔瓷板 1 + 灵纹铁 2','按工具本身的维修材料修补。每次消耗一份维修材料和 40 M，恢复四分之一耐久，保留附魔。只支持有耐久且允许修复的白名单工具。')
branch('seal','行囊封签','shield4','魔法丝线 1 + 纸 1 → 4 张','在行囊指定一格贴签，预留给采样或战利品。被签物品不会进入批量消化和退火。')
branch('mark','快拆杖环','spool0','魔法丝线 2 + 余火珠 1','在魔法石页保存两套已有槽位。非战斗时一键在日常和讨伐间切换，装备、亲和、冷却重新校验，不能借换页重置技能。')
branch('test','练习假人','tower4','浸魔木坯 1 + 铜锭 1 + 羊毛 2','训练用，显示最近十秒伤害、耗魔、命中和每百魔伤害。可对照附加词的实际收益。不掉物、不计击杀和熟练。')
extend(0,0,-1,'repair');extend(0,3,-1,'bead','warm','reservepin');extend(0,4,-1,'batch','recast');extend(0,5,1,'seal');extend(0,7,1,'test');extend(0,8,2,'mark')
branch('gut','魔力消化池','tank0','浅魔池 1 + 封魔瓷板 2 + 导魔枝 1 ｜ 容量 2000 M','池口默认关闭。先看名单与回收预览，再开十秒投料窗。圆石 1 M、腐肉 3 M、骨头 4 M。每秒最多处理八件、释放 8 M，池满暂停。只收本人主动投出的白名单物品。')
branch('stomach','反刍囊','orb0','共鸣凝胶 1 + 雾布 1 ｜ 九格暂存','物品先在囊中停留十秒，可撤销。锁定、改名、附魔、带容器或任务标记的一律退回。意外掉落、死亡散落和陌生人的物品不吸入。')
branch('relic','遗骸消化室','tank3','反刍囊 1 + 曜纹金 2 + 折叶膜 1','手动放重复战利品，展示保留用途与收益，再长按确认。提案例为凋灵之星 1200 M，150 秒缓释。每类每天首件满额，后续四分之一，始终保留背包最后一件。')
branch('ash','余烬陶釉','ingot3','累计消化 256 M 普通杂物得 1 份釉料','每份只能选一种用途。给储池上釉一次，满池时额外暂存 100 M，或送去林庭换照明树脂。消化产物、合成品、换回物和能源容器不进池。')
branch('fernbox','行商种匣','plate0','铭纹纸 1 + 纸皮 2 + 导魔枝 1','放一粒亲手采回的魔植种子作为样本，盖上采集地印记。向林庭寄样可得对应季节报价，不消耗最后的种子。')
branch('mail','林庭信箱','still0','行商种匣 1 + 术式卷轴 1 ｜ 40 M / 信','把一份纸皮与一份露丝寄出，取得第一张回信。提前看可换物，不需要耗费开启大门的魔力。')
branch('lens','隔溪引光','sun1','两面折光镜 + 检流尺','将一侧设在溪岸，另一侧接远端的压机。用检流尺核对两边余量，模拟不铺跨溪导线的小工坊。')
branch('bath','回魔温泉','tank1','琥珀灵漆 1 + 封魔瓷板 2 + 水桶 1','围一方三乘三水池，接入储池。每秒从池里取 4 M，给水中的一人回复 3 M，多人轮流。无魔区需先有绿洲。')
branch('bank','母株保种匣','tank0','魔法丝线 2 + 共鸣凝胶 1 + 玻璃 2','将母株锁入专用槽。试育只取样、消耗养分，失败损失试剂，保留母株。取出即终止授权，不能复制种子。')
I['mana_mirror'][2]='现有折光镜隔空输能。检流尺潜行右键依次选两端，普通十二格，远折二十四格，取较短一端且无遮挡。'
extend(1,2,-2,'mana_mirror','lens');extend(1,3,1,'gut','stomach');extend(1,3,-1,'ash');extend(1,4,1,'relic');extend(1,5,1,'bath');extend(1,6,1,'fernbox','mail');extend(1,7,1,'bank')
branch('station','一键整备台','mill1','霞金晶纤 2 + 术式卷轴 1 + 曜纹金 2','外出前从相邻储池给身上可充能饰品依序充能，储池保留 25%。从指定箱补齐玩家设置的药水和食物数量，不生成物品。缺货会列清单。')
branch('ticket','回城印','plate2','术式卷轴 1 + 共鸣凝胶 1 ｜ 回城 400 M','仅回本维度绑定营地，原地引导八秒，受击取消。战斗、首领场、禁传区和无魔荒漠内禁用，无法携带乘客。')
branch('gatehouse','林庭互市门','gate0','折光镜 2 + 兽鸣脉核 1 + 术式卷轴 1 ｜ 200 M 开门','用回信确定商路。打开 60 秒，每笔另需 40 M。物品只在确认报价和出口可用后扣除。详见互市页。')
branch('bell','牧兽召回铃','orb4','响绒线轴 1 + 曜纹金 1','把同维已加载、未战斗且属于自己的走失牧兽召回圈栏，每只 80 M。先检查空位，不强加载或复制异兽。')
branch('trail','配装衣架','tower1','雾布 2 + 灵纹铁 3 + 术式卷轴 1','把战士装备和法师装备分别存上。城内一次交换穿戴并同步槽位方案。背包不足、绑定冲突时整套不动。')
branch('duet','共鸣二重奏','spool2','两台集息器，同一共鸣台 ｜ 120 M','亲喂两种异兽，在九十秒内接到两次不同个体的有效产魔，制得一枚和声印。未奏成功不消耗脉核。')
branch('ward','同调耳坠','shield2','和声印 1 + 响绒线轴 1 + 曜纹金 1','充能台充 480 M。在十格内主动为同伴分摊一次受击的 20%，花 60 M。禁止互相触发，不能使承担者死亡。')
branch('feast','旅人长桌','flower4','雕花魔力餐盘 1 + 铭纹纸 2','两名玩家各放一道不同的魔膳，花 100 M 合办宴席。单人可用第二道餐代替同伴。各得一份便当，效果不与同名餐叠加。')
I['mana_cart_track'][2]='实际代码沿铁轨推动已在行驶的非空箱子矿车，按每十格 1 M 扣费。重货走地面，跨峡谷换喷射环。'
extend(2,0,-1,'bell');extend(2,1,1,'ticket');extend(2,2,-2,'duet','ward');extend(2,4,-1,'station','trail');extend(2,5,1,'gatehouse');extend(2,6,-1,'feast')
def task(k,n,f,r,a):branch(k,n,f,r,a)
I['sky_mana_launch_ring'][2]='已有。星路标记杖依次右键本环和下一环。每段不超过 20 格，同维、区块已加载、无遮挡。最多 16 段，每段耗 8 M/s，主人正常进入可乘行，潜行不搭乘。'
I['sky_mana_relay_ring'][2]='已有。按顺序继续点选下一环。潜行点环重选起点。拐角避开墙壁，沿途先用自己的掉落物试线，终点留缓冲。'
task('marker','星路标记杖','wand2','木棍 1 + 紫晶碎片 1 + 星髓晶 1','现有配方。按顺序点选环来连接。')
old['marker']=I['marker'][1]
task('stop','逆风刹车环','gate3','中继环 1 + 露丝 2 ｜ 每次 12 M','出站减速，落点上方保留两格净空。目的地未加载、受阻或余量不足时阻止发车。')
task('home','归程航线','gate2','另做一座喷射环，反向连一组中继环','两条单向路线错开高度。去程可载人或运自己的掉落物，回程可绕过原拐角。两条三段线路同时通电需 48 M/s。')
task('order','林庭回信','plate0','交纸皮 1 + 露丝 1 ｜ 40 M','收到带三张报价的回信。交易是双向交换，门不传人。关门保留已确认的订单，未确认的原料可取回。')
task('offer','林庭换物','flower0','余烬陶釉 2 + 雾布 1 → 月光树脂 2','月光树脂可制滑帆，或给应急杖扣扩容一次，额外容纳一颗珠。')
task('dwarf','石砧订货','mill4','封魔瓷板 4 + 魔法丝线 2 → 回弹簧片 1','与矮人建立第二条商路。簧片装入补缀炉模后，同样一份耗材可恢复三分之一耐久。')
task('reef','潮庭订单','orb1','回流露 1 + 铭纹纸 2 → 潮息珠 1','将潮息珠嵌入护腕，水下花 40 M 延长呼吸二十秒。与回响防御使用同一能量槽。')
task('sail','月光滑帆','shield0','月光树脂 2 + 雾布 2 + 响绒线轴 1','离开喷射环后按住跳跃滑翔五秒，最多消耗 50 M。不能原地起飞，未接通时也可安全降落一次。')
task('treaty','三城盟约','sun4','三个商路各完成一笔不同订单','解锁自选下一轮访客和装饰旗帜。报价按玩家每日每条三笔，退件不扣次数。单人可完成，复魔主线不要求。')
task('bosschoice','战利品抉择','orb3','保留、展出、献给互市或消化，四选一','先显示当前主线用途。凋灵之星可建塔，有富余再交易，展示品只解锁陈列效果，不重复领奖。')
task('curator','遗物陈列台','tower4','曜纹金 2 + 铭纹纸 1 + 玻璃 3','放入首领战利品投射击杀地点的星图，物品可取回。只认个人讨伐记录，借来的藏品不解锁委托。')
task('exchange','远客悬赏','orb2','额外凋灵之星 1 → 指定商路凭证 2 张','每周一次。凭证可换指定商路的一种非关键产物，不能换回首领掉落或能量。至少保留一颗星。')
task('book','委托换赏','plate0','三城盟约解锁 ｜ 同级同类每轮一次','在家中冒险委托栏把一个未接的重复目标换成同级候选。已接、已结算和首领唯一委托不可刷新，不能刷高奖励。')
page('互市','商路三选一即可获益。天路保留给自由搭建，不设置送货任务。','mail order gatehouse offer dwarf reef treaty book sail','1 fernbox','3 ash gut','4 bosschoice curator','5 tonic','-4 exchange','-3 relic','-6 sky_mana_launch_ring marker','-7 sky_mana_relay_ring','-8 stop home')
pages.insert(3,pages.pop())
for i in [0,1,2]:
 for n in pages[i][2]:
  if n[0]=='relic':n[3:]=[3,1]
  if n[0]=='ash':n[3:]=[3,0]
pages[2][1]='兽场供能后，可整备装备、开互市、办宴席或制作同调饰品。'
# Separate article, existing proposal data remains unchanged.
exec('I={t:I[t] for _,_,nodes in pages'+b.split("html=Path(")[0])
template=(base/'renewal/index.html').read_text(encoding='utf8')
left,rest=template.split('const [pages,items,bio]=')
_,ix=json.JSONDecoder().raw_decode(rest);rest=rest[ix:]
tail=rest.split('function choose(t)')[1]
html=left+'const [pages,items,bio]='+json.dumps([pages,I,B],ensure_ascii=False)+';'+rest[rest.index('const pic='):rest.index('const diff=')]+'const diff='+json.dumps(diff,ensure_ascii=False)+';function choose(t)'+tail
html=html.replace("['wand','gel','core','nether','world']","['reservepin','gut','station','offer','nether','world']").replace('复魔计划','工坊与互市').replace('魔力科技</h1>','魔力科技 · 工坊与互市</h1>').replace('draw(Number(location.hash.slice(1))||0)','draw(Number(location.hash.slice(1))||0)').replace('function draw(k){','function draw(k){location.hash=k;')
html=html.replace('</style>','nav{gap:0}nav button{font-size:14px}#actions button{color:#f2c27d}#sim{padding:12px 18px;background:#191d29;border:1px solid #665236}input{width:130px;vertical-align:middle}#sim output{color:#86e3df}#sim label{margin-right:24px}</style>').replace('<details open>',"""<nav id=actions><button onclick="draw(1);choose('gut')">消化池</button><button onclick="draw(3);choose('sky_mana_launch_ring')">喷射环</button><button onclick="draw(3)">林庭互市</button><button onclick="draw(3);choose('bosschoice')">首领战利品</button></nav>
<div id=sim><b>天路试算　</b><label>段数 <input id=legs type=range min=1 max=16 value=3></label><label>线路 <select id=ways><option value=1>单程</option><option value=2>双向</option></select></label><label>储池 <select id=pool><option value=1000>浅魔池</option><option value=8000>曜纹储池</option><option value=32000>星髓储池</option></select></label><output id=answer></output>
<br><b>回收试算　</b><label>投料 <select id=food><option value=1>圆石</option><option value=3>腐肉</option><option value=4>骨头</option></select></label><input type=range min=1 max=64 value=64 id=qty>　<output id=result></output><p>天路按持续开机、满池无补给计算，未计传输瓶颈。消化收益仅作普通魔力，不计入植物、动物、魔物或复魔试炼。两个试算独立。</p></div>
<details open>""",1)
html=html.replace('</script>',"""function calc(){let n=+legs.value,c=8*n*ways.value,m=food.value*qty.value;answer.textContent=n+' 段 · 单向最多 '+n*20+' 格 · '+c+' M/s · 理论 '+Math.floor(pool.value/c)+' 秒';result.textContent=qty.value+' 件 → '+m+' M · 缓释 '+Math.ceil(m/8)+' 秒 · 可供当前线路 '+Math.floor(m/c)+' 秒'}document.getElementById('sim').oninput=calc;calc()</script>""")
html=html.replace('</main>','''<p>参考机制　<a href="https://botaniamod.net/lexicon.html">Botania · 精灵贸易</a>　<a href="https://moddedmc.wiki/en/project/biomancy/latest/content/decomposer">Biomancy · 分解</a>　<a href="https://tbe.gg/create/items/create-package-frogport">Create · 包裹分站</a></p></main>''').replace('</style>','a{color:#90d8db}</style>')
(out/'index.html').write_text(html,encoding='utf8')
print(len(I),len(extra),[len(n) for _,_,n in pages])

