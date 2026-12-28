from pathlib import Path as P
import re,ast,base64
o=P('questbook/dawn/mage')
m=P('modpack/元素觉醒1.4.3-魔改版-20260915/kubejs')
t=(m/'startup_scripts/warrior_boss_materials.js').read_text('utf8')
drops=ast.literal_eval(t.split('global.tncBossSalvage = ')[1].split('.map(')[0])
boss=ast.literal_eval(t.split('global.tncPrismBosses = ')[1].split('global.tncWarStocks')[0].strip())
assert len(drops)==77 and len(boss)==7
s="""<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>魔法师 · 材料编排</title><style>body{background:#0a1322;color:#d3deed;font:16px/1.75 system-ui;max-width:1120px;margin:auto;padding:4vw}h1,h2,b{font-family:serif;color:#f5d69f}small,a,summary{color:#8fdbda}table{border-collapse:collapse;width:100%}td,th{padding:14px 10px;text-align:left;border-bottom:1px solid #28384c;vertical-align:top}th{color:#e0bb88}td:first-child{width:16%;color:#f5d69f}td:nth-child(2){width:40%}details{margin:1em 0}summary{cursor:pointer}img{width:36px;vertical-align:middle;margin-right:10px;image-rendering:pixelated}input{background:#132638;border:1px solid #51707a;padding:12px;color:white;width:90%}article{display:grid;grid-template-columns:repeat(auto-fit,minmax(245px,1fr));gap:12px;margin:20px 0}section{padding:9px;background:#122134}span{display:block;font-size:12px;overflow-wrap:anywhere;color:#97abba}</style>
<small>ORIGIN MIRACLE　 /　6901ceef　 /　编排草案</small><h1>一座工坊，七个职称</h1><a href="M1.html">打开初级法师试排图 →</a>
<p>七个职称对应五档制杖订单。勇者与圣级各留一章练习新法术。下表中间列来自现有订单与任务书，右列只用于讨论。保留职称门槛，所有加工支线都可以直接携成品回来。</p>"""
def table(h,lines):
 global s
 s+='<table><tr>'+''.join('<th>'+x+'</th>' for x in h.split('|'))+'</tr>'
 for line in lines.splitlines():s+='<tr>'+''.join('<td>'+x+'</td>' for x in line.split('|'))+'</tr>'
 s+='</table>'
table('职称|当前主目标|建议编排与使用场景','''初级|协会登记 → 魔法木棍×2、丝线×2、铁锭×2、水晶×1 → 首杖 10 法强|炉火引出炼丝，八束分流。留两束交单，用一束制坯。持杖进书库，练习固有术、吟唱和附加词。晨露与雾布护符仅作旁路。
精锐|Lv.10 / 100 声望。二阶杖 25 法强，灵纹铁×1、同系素材×4|初次引入铭纹纸。用纸皮和旋页丝压纸，做一张元素练习页。普通纸作试写，魔法笔记依旧免费记录。
勇者|Lv.16 / 180。主修二阶，沿用二阶杖|调和釜一机两用。蚀矿蜜露用来洗矿，共鸣凝胶做训练用的定形墨。将定形墨与铭纹纸合成可选练习卷，配合风铃比较单发和齐发。
王级|Lv.23 / 300。三阶杖 45 法强，信仰精华×1、钻石×2、同系素材×6|湿铁砂洗成纯铁晶，做杖箍。保留讨伐所得的信仰精华。纯金晶留给下一章，不强制同一工序做两遍。
圣级|Lv.30 / 450。主修四阶，准备星髓和杖心|以纯金晶制刻印座，使用已有元素首领战利品二选一做饰品支线。允许从伙伴处交换成品，主线不消耗战士精炼库存。
神级|Lv.36 / 650。四阶杖 70 法强，星髓×1、下界合金锭×1、钻石×3、同系素材×8|用星髓与昼夜透镜校准杖心。引向跨界供能，永久复魔留作科技终局，避免法师和科技互相锁死。
传奇|Lv.41 / 900。五阶杖 100 法强，魔·棱晶×1、星界杖心×1、镜鳞×4、下界合金锭×2、钻石×4、同系素材×10|七个终局首领任选一个。获得两枚棱晶，一枚交莉娅，另一枚留给同伴或第二系。神杖不再索要下界之星。''')
s+='<p>二至五阶当前还各需木棍×4、铜锭×2。同系素材按水、火、雷、风、土、光、暗依次为海晶碎片、烈焰粉、紫水晶碎片、羽毛、下界石英、荧石粉、末影珍珠。后续优先替换重复的木棍和铜锭，控制每章新工序数量。</p><h2>两条杖心路线</h2><p>现有星界杖心可用星髓晶×8、暗影魔力结晶×4、下界之星×1 在载魔锻造炉消耗 1000 M 制作。另一条路线是以元素共鸣酊向维度精灵交换，要求 RitualQuality=2、Fusion=100。建议只检查杖心成品。旧传奇章仍把下界之星写成订单材料，后续应改为魔·棱晶，把下界之星移入可选锻造支线。</p><h2>现有机器 · 换料复用</h2>'
table('设备|投入 → 产出|操作提示','''魔导锯台|原木 → 对应木板×6。浸魔木坯 → 魔法木棍×4。巨型魔力果实 → 对应植物产物×8|前两条 12 M，果实 40 M。保留果实的来源数据。
苇纸压纹机|甘蔗或听潮苇茎×2 → 纸×3。纸皮＋旋页丝 → 铭纹纸×4|相邻清水，16 M。纸皮放首槽，旋页丝放第二槽。
雾纱织机|帆纤维、雾棉纤维、草木魔力丝任一种×2 → 雾布|30 M。三种来源并列，任选其一。
裂颚粉碎机|粗铁或粗金×2 → 对应湿矿砂×3|普通 24 M。硬颚 36 M 加速，软颚附带温渣。
地热猪笼草|铁或金湿矿砂×3＋蚀矿蜜露 → 对应纯晶×3，另出温渣|下垫岩浆块，侧面清水。常规 48 M，闭路酸囊循环触发时 64 M。
灵质调和釜|暖椒＋蜜粉＋水瓶 → 蚀矿蜜露×4。灵漆与草木魔力丝各两份 → 共鸣凝胶×4。折叶膜×2＋蚀矿蜜露 → 孢膜|凝胶须集露盏直供 240 M。另有暖椒×2＋腐肉×4 → 带颚芽培养片，接魔植培育支线。''')
s+='<h2>本机任务书对照</h2>《勇者之章》咒法 189 项，将八种精魂放进同一个主题节点，旁接祭坛与基座。这里借鉴材料分组。《落幕曲》我是个法师 56 项，铭刻台、卷轴制作机、升级宝珠和法师职业同页，借鉴工具与能力并排。《愚者》序章 64 项，仪式与伪装展示能力变化，借鉴勇者与圣级的练习目标。<h2>首领战利品 · 84 个来源</h2>仅统计队友新增脚本。测试请用生存模式。创造、旁观、关闭生物掉落、黑魔法师分身与序章演员均不结算。七位终局首领共用魔·棱晶，其余 77 项保留战士用途。<p><input placeholder="搜索首领、材料、模组或物品 ID" oninput="for(let e of document.querySelectorAll(\'section\'))e.hidden=!e.textContent.toLowerCase().includes(this.value.toLowerCase())"></p><article>'
for id,n,drop,grade,*_ in [[k,v,'魔·棱晶 ×2',0] for k,v in boss.items()]+drops:
 key='war_drop_'+id.replace(':','_') if grade else 'war_magic_prism'
 b=base64.b64encode((m/f'assets/kubejs/textures/item/{key}.png').read_bytes()).decode()
 s+=f'<section><img src="data:image/png;base64,{b}"><b>{drop}</b><br>{n} · {["神杖","精英","史诗","霸主"][grade]}<span>{id}<br>kubejs:{key}</span></section>'
(o/'materials.html').write_text(s+'</article>','utf8')
