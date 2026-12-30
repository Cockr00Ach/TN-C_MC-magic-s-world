from pathlib import Path
s=Path('tools/livingworks.py').read_text(encoding='utf8')
exec(s.split("items={t:I[t]")[0].replace("out=base/'livingworks'","out=base/'lifebook'"))
node('life_tree','生命之树','flower0','橡树树苗 1 + 导魔枝 2 + 琥珀灵漆 1 + 共鸣凝胶 1','将树苗栽在灌溉的魔法土上，根部接浅魔池。供魔后树苗扎根，右键树干打开维度网络式存储终端。初始 54 格，每格按物品真实堆叠上限折算，装备单件一格。无需磁盘。')
node('buds','幼树','plate0','稳定供给 2 M/s · 54 格','供能连续稳定 30 秒后长叶，按实际分配给根系的净功率计算。优先保留两份凝胶给兽场。断电仍能查阅和向剩余开放空间存物。')
node('branchs','繁茂树冠','flower1','8 M/s · 216 格','替换原档耗魔，不叠加。每个有名字、附魔、耐久或容器内容的物品按完整数据分别存放。禁止嵌套树心或绑定叶。')
node('crown','生命古树','tower0','32 M/s · 864 格','储量超过降档容量时只允许取出，绝不删除。掉电后最后供能档为写入上限，所有取出、合成、远端与管道出口同时锁住。')
node('forest','世界树','tower2','128 M/s · 3456 格','独立配电支路，优先扣命魂莲保命预存。容量只是访问配额，存档按实际物品稀疏存储，客户端只拉当前页。')
node('leafkey','随身树叶','flower4','铭纹纸 1 + 露丝 2 + 生命之树的落叶','在树旁绑定，一叶只指向一棵树。默认同维已加载范围内访问，每次远程转移 2 M。叶片遗失可在树旁注销。')
node('pollen','寄宿孢子','orb2','共鸣凝胶 1 + 兽鸣脉核 1 + 折叶膜 1','把树叶升级为同维远端入口。区块卸载时服务端账本仅允许使用已预存的树心魔力，不模拟区块产魔。断供只看缓存，不承诺自动加载。')
node('desk','树下合成','mill0','铁木绞盘 1 + 术式卷轴 1 + 工作台 1','终端内摆配方，缺料红边，光标可取成品。先锁材料、预留产物和返桶空间，再整体提交。断电立即中止。')
node('rootport','根须入库口','spool0','封魔瓷板 1 + 藤筋 2 + 露丝 1','只接受白名单的本人物流。可与裂颚机出料箱相邻，或收破岩蔓吐回的粗矿。满仓保留在原槽，永不抛到地上。')
node('tree_seal','树心封印','shield4','树主签名 · 查看、存入、取出、管理分别授权','服务器按永久树号管理唯一库存。移树先封存，旧叶暂停，新址验证所有权后恢复。复制的种子不会复制库存，损毁须由树主复植找回。')
node('lotus','命魂莲','flower2','纯铁晶 2 + 兽鸣脉核 1 + 共鸣凝胶 1 + 莲花母株','在家中安全地面旁的魔法水池培养，手持个人树叶签名或直接滴血绑定。每人一朵，一朵一人。只绑定本人，不需要先建仓库。')
node('petal','命瓣','shield2','每次一瓣 · 预存 12000 M · 维持 2 M/s','储能与生长分账。花瓣从零生长至少 60 分钟在线有效时间，另需稳定 4 M/s 生长能量。首瓣同规则。先把 12000 M 存入花心才显示可救援。')
node('rescue','莲华归魂','sun0','致命伤触发 · 震碎唯一成熟花瓣，消耗预存 12000 M','绿光包裹玩家，撤离到家中预留落点，回满生命，保留原背包与装备，无死亡掉落。不是复制快照。地牢退出算撤退，不能拿通关奖励。')
node('vow','生死契约','plate2','常规生存与允许撤离的副本 · 可手动关闭','不死图腾优先。命莲先于倒地、圣所重试和地牢失败处理。排除虚空管理指令、强制清场、竞技和禁止撤离的剧情。无可用莲时原流程继续。')
node('buffer','守命莲池','tank2','独立供电 · 额外缓存 1200 M，够维持十分钟','花区卸载时由世界账本按在线时间扣维持费，停止生长，不强加载。缓存用尽变灰。先核实落点和维度，再一次性锁瓣、占能、撤离。落点失败退回预扣，走原救援流程。')
node('rootdrill','破岩蔓','flower3','生纹合金 2 + 铁木绞盘 1 + 藤筋 2 + 带颚芽培养片 1','贴矿面种下，根口相邻箱子和远征蓄能匣。用检流尺选择方向与长度，虚线预览，第二次确认才开工。')
node('oreseek','循脉','orb3','手指已露出的矿石 · 每矿 24 M，限 48 个同种连通方块','只追六面相邻同矿，最远 16 格，不能穿石找隐藏矿。工具槽放合格镐，按真实掉落、采掘等级和耐久结算，不叠加额外倍矿。')
node('tunnel','开山','mill3','面朝前方 · 3×3，最远 16 格 · 每普通石 4 M','上限 144 格，纯石耗 576 M。遇真正矿脉停下提醒切到循脉。液体、箱子、结构保护、不同领地和未加载区域停机，撤回余量。')
node('rubble','废石根囊','tank4','每 16 个许可的天然石块 → 1 份稀薄营养液','循脉只取矿不挖围岩。开山可选石料装箱或根内消化，四份液折一份营养泥，不可回灌消化池。人造放置块不产营养。')
node('mouth','吐矿根口','gate0','先预留整批掉落所需空间，再破一格','优先放相邻箱子，树叶绑定后可经根须入库口转存。禁止远程拉空树库。满箱、缺电、权限改变都暂停，不掉物、不越界，不破坏未结算的方块。')
node('battery','携行根座','plate4','远征蓄能匣 1 + 封魔瓷板 2','沿用上版 2000 M 便携电池。拔走即暂停。以每秒两块计算，一段纯石隧道需 72 秒。主世界可用，下界及末地需绿洲或已复魔。')
page('生命之树','点终端试放物品、调供能或断电。三条线可单独开，不以建仓为保命前置。','life_tree buds branchs crown forest leafkey pollen rootport mouth','0 tree_seal','2 desk','4 lotus petal buffer','5 rescue vow','7 battery rootdrill','8 oreseek','-6 rubble','-7 tunnel')
items={t:I[t] for _,_,ns in pages for t,*_ in ns}
html=(base/'livingworks/index.html').read_text(encoding='utf8')
diff={k:old.get(k,'') for k in items if k not in old or old[k]!=items[k][1]}
html=html[:html.index('const [pages,items,bio]=')]+'const [pages,items,bio]='+json.dumps([pages,items,B],ensure_ascii=False)+';'+html[html.index('const pic='):]
html=html[:html.index('const diff=')]+'const diff='+json.dumps(diff,ensure_ascii=False)+';'+html[html.index('function choose(t)'):]
html=html.replace("'nether','world']","'nether','world','life_tree']").replace('Number(location.hash.slice(1)):2','Number(location.hash.slice(1)):8')
html=html.replace('<div id=wrap>',Path('tools/leaf-local.html').read_text(encoding='utf8')+'<div id=wrap>').replace('function draw(k){','function draw(k){document.getElementById("tree").hidden=k!==8;document.getElementById("sim").hidden=k===8;').replace('魔力科技 · 活体工坊','生命之树')
(out/'index.html').write_text(html,encoding='utf8')
with (out/'routes.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f);w.writerow(['章节','代号','列','行','起列','起行','名称','要求','说明'])
 for title,_,ns in pages:
  for t,*co in ns:w.writerow([title,t,*co,*items[t][:3]])
print(len(items),len(pages[-1][2]))

