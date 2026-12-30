from pathlib import Path
import re, json, tomllib, zipfile, sys, collections, html
g=Path(sys.argv[1])
out=Path(__file__).resolve().parent
log=(g/'logs/latest.log').read_bytes().decode(errors='replace')
m=re.search(r'Loading (\d+) mods:\r?\n((?:[ \t]+(?:-|[|\\]--) .+\n)+)',log)
mods={}
for line in m[2].splitlines():
    tag,key,v=line.split(maxsplit=2)
    if tag=='-': parent=key
    mods[key]=(v,parent)
print(m[1],len(mods))
files={};deps=collections.defaultdict(set);warn=[]
for path in sorted((g/'mods').glob('*.jar')):
    with zipfile.ZipFile(path) as z:
        names=z.namelist()
        ids=[]
        try:
            if 'META-INF/mods.toml' in names:
                meta=tomllib.loads(z.read('META-INF/mods.toml').decode('utf-8-sig'))
                ids=[a['modId'] for a in meta['mods']]
                for mod,reqs in meta.get('dependencies',{}).items():
                    for req in reqs:
                        if req.get('mandatory'):deps[req['modId']].add(mod)
            elif 'fabric.mod.json' in names:
                meta=json.loads(z.read('fabric.mod.json'))
                ids=[meta['id']]
                for req in meta.get('depends',{}):deps[req].add(ids[0])
        except Exception as e:warn.append([path.name,str(e)[:60]])
        files[path.name]=(ids,path.stat().st_size, sum(1 for n in names if re.match(r'data/[^/]+/recipes/.*\.json$',n)))
print(warn)
print('top',sum(k==v[1] for k,v in mods.items()))


def read(p):return p.read_text('utf-8-sig',errors='replace')
chapters=sorted((g/'config/ftbquests/quests/chapters').glob('*.snbt'))
def refs(paths):
    d=collections.defaultdict(set)
    for p in paths:
        for key in set(re.findall(r'(?<![\w.])([a-z][a-z0-9_-]*):[a-z0-9_./]+',read(p))):
            d[key].add(p.name)
    return d
ftb=refs(chapters)
js=refs([p for p in (g/'kubejs').rglob('*') if p.suffix in ('.js','.json','.snbt')])
rules={}
def group(t,msg,ids):
    for k in ids.split():rules[k]=(t,msg)
group('底层','运行库或兼容桥，随上游联测。不要按任务引用量删库。','accessories aeroblender architectury attributeslib azurelib azurelibarmor balm bookshelf cardinal_components_base cardinal_components_entity carrasconlib cerbons_api citadel cloth_config connectormod corgilib coroutil cupboard curios customportalapi fabric_api fdlib forge fragmentum gazebo geckolib iceberg integrated_api kambrik kiwi konkrete kotlinforforge kyrptconfig library_of_exile lionfishapi lithostitched mafglib mebahels_api melody minecraft moonlight obscure_api owo placebo playeranimator polylib prism puzzleslib resourcefulconfig rhino searchables sophisticatedcore structure_gel structure_pool_api tclayer terrablender txnilib yet_another_config_lib_v3 yungsapi zfastnoise sdm_ui_lib ftblibrary shield_api ranged_weapon_api')
group('性能','保留基线，分别测冷启动、转区帧时与服务器耗时。','acceleratedrendering alltheleaks asynclocator atomsweep attributefix byepregen chloride createbetterfps efficient_hashing embeddium entityculling fastali fastipping ferritecore flerovium gpu_tape iaf_memory_fix icterine immediatelyfast immersive_optimization letmedespawn modernfix neruina oculus packetfixer randomoptimization servercore spark structure_layout_optimizer voxy ftbqoptimizer ftbquestsfreezefix')
group('运营','任务、组队、保护或数据驱动。用双人离队重进和回档用例验收。','ftbbackups2 ftbessentials ftbquests ftbquestsentityvis ftbteams ftbxmodcompat incontrol kubejs lanserverproperties lootjs openloader openpartiesandclaims whispering whisperingquests whisperingstatusbar ysjxteams hotai vaultpatcher opack2reload')
group('体验','只在需要时提示按键，检查和魔力视野、菜单、配方页的冲突。','ali controlling drippyloadingscreen emi emphasize_armor enchdesc enhanced_boss_bars explosiveenhancement fancymenu fancytoasts find_me imblocker inventorysorter itemborders jade jadeaddons jecharacters jeed kevs_attributes_panel leawind_third_person modernui mousetweaks obscure_tooltips patchouli polymorph skinlayers3d structurecredits tnc_arsenal_icons tncmenu toomanyrecipeviewers tslatentitystatus yeetusexperimentus')
group('01 初行','在酒馆领单，记录返程与首次报酬。统一铜价，封堵多次结算。','bountiful sdmeconomy sdmshop waystones xaerominimap xaeroworldmap explorerscompass sophisticatedbackpacks lootr ftbultimine')
group('02 修习','训练场做一次对应流派实战，旁路装备只给横向选择，避免叠乘。','additional_rpg_jewelry archers armordamagelimit armoroftheages artifacts berserker_rpg bettercombat combatroll dummmmmmy editenchanting elemental_wizards_rpg extraspellattributes jewelry lne_archers lne_paladins lne_rogues lne_wizards loot_n_explore more_rpg_classes morehitboxes paladins projectile_damage puffish_attributes puffish_skills rogues rune_pocket runes soulsweapons spell_engine spell_power spellanvil spellbladenext wizards ysjx_weapons ysjxmodel ysjxspells')
group('03 营地','在不同地区取材，把料理带回旅店或送进边城。首尝收录，限制属性累加。','bosses_delight farmersdelight fruitsdelight kaleidoscope_cookery kaleidoscope_end kaleidoscope_nether kaleidoscope_tavern pineapple_delight salwayseat solcarrot twilightdelight')
group('03 家园','以修缮、招待、布置为订单。归家提供便利，购房不锁出城。','bbb building_blueprint conquest forgematica immersive_furniture immersive_paintings mca prefab supplementaries touhou_little_maid')
group('04 野境','不同地貌提供调查目标，稀有目击只给收藏，地图未生成时可换单。','alex_caves_dimensions alexscaves aquamirae biomeswevegone bookofdragons dodosmobs iceandfire integrated_villages jerotes jerotesvillage jungle_treehouse_village mebahelcreaturesdwarven ohthetreesyoullgrow reterraforged tncanimals tncwonders')
group('05 遗迹','在现有结构入口布置探索委托，走到深处带回调查记录。','betterendisland betterfortresses dungeon_realm dungeonnowloading dungeons_arise dungeons_arise_seven_seas moogs_structures mr_ati_structuresfabricforge mr_epic_structureswitchhuts mr_lukis_woodlandmansions mtr skyarena')
group('06 强敌','按区域编入悬赏，首胜开纪念展品，重复奖励改修理或食材。','abyssal_corrupter block_factorys_bosses bosses_of_mass_destruction bossesunleashed cataclysm champions cinematiccataclysm eeeabsmobs fdbosses fromtheshadows illageandspillage infinitygolem legendary_monsters mebahelcreaturesdraugr monsterexpansion mowziesmobs mutantmore raidcraft raidsenhanced royalvariations rpg_style_more_bosses summon_bench torchesbecomesunlight witherreincarnated')
group('07 异界','沿原有区域解锁顺序走，返程带回独特资源。允许换线。','aether aether_no_nerf aether_redux deep_aether endrem lost_aether_content twilight_treehouses twilightforest ysjx_dimension')
group('08 工造','用机械处理原料，魔力负责转化，物流与飞行作为远征回报。','beyonddimensions beyondstorage create elainabroom projectmach')
group('核心','四幕故事、实操课、五阶成长和魔导生产统一在个人进度下。','tnc')
for name,(ids,size,n) in files.items():
    if name.startswith('Connector-'):ids.append('connectormod')
    if name.startswith('kotlinforforge-'):ids.append('kotlinforforge')
    ids[:]=[i.replace('-','_') for i in ids]


group('底层','运行支持，查反向依赖与脚本后再动。','almanac necronomicon p1nero_dl')
group('性能','基准测试前保留，计入资源加载和多人网络回归。','gbf kreno quick_pack smsn')
group('05 遗迹','下界巡边，找猪灵建筑并带回一件当地装备。','legionary')
group('体验','做按键轮盘，避免与 F8、F9、G 抢输入。','ezactions')
group('待审','未核清运行职责，先查配置、类引用和注册表。','ascensio blackgoldalliance hadean_breathe paramagic vzling')
group('候选','jewelry.js 移除两种传送珠配方。先核战利品与现存物品，再决定是否移除。','cflt')
special={'aevum':'时间主题解谜可先试局部回放，隔离容器和掉落，防复制。','projectmach':'天穹铠远征。只用生存供能版，创造铠排除出任务奖励。','bountiful':'首单按交付记录结算，不能把接单当完单。','sdmshop':'对照归航银行、NPC 与任务商店，核对买卖套利。','solcarrot':'审首尝加血和装备生命上限叠加，优先给外观。','mebahelcreaturesdwarven':'野外矮人与石砧居民区分，只有受雇居民能操作工作台。','voxy':'备用远景，维持默认关闭且无提示。','tncwonders':'将洞光、溪流等生态线索留给探索，罕见个体不设硬门槛。','ftbbackups2':'按实际保留量限制历史，不能因空间压力直接撤掉恢复能力。','hotai':'启动日志有补丁执行，涉及首领与法术，禁随意移除。','vaultpatcher':'有启动日志，检查补丁作用后再决定。','fancymenu':'保留至自有菜单完全接管并验证所有覆盖项。','drippyloadingscreen':'核查自有开场是否仍依赖该过渡页，单独禁用对照。','forgematica':'建筑投影留给制作端，玩家版评估可选安装。','prefab':'测试免费建筑是否绕过购房和资源成本，优先改配方。','skyarena':'核对是否与瀑布竞技场功能重复，不能因同名直接删除。','emi':'对照配方桥和 JEI 插件验收，不单删。','toomanyrecipeviewers':'日志含内嵌 JEI，移除前先测配方插件。','create':'批量磨粉和分拣。魔导炉、淬火、神铸保留原流程。','aether':'高空远征与失落遗迹，和出生的云溪界独立。','twilightforest':'按原进度突破区域，在暮色野餐后回城交付。','alexscaves':'洞穴研究与发光植物目击分开，允许在普通矿洞完成首单。','cataclysm':'放入可重复首领远征，首胜解锁战利品陈列。','endrem':'核查末地之眼需求，提前分散到远征路线。','ysjxspells':'对照七系技能和旧卷轴，查学会、装配、释放三步。'}
group('待审',special['aevum'],'aevum')
special.update({'blackgoldalliance':'任务与六份脚本有引用，保留并校准强敌掉落与职业收益。','hadean_breathe':'已有首领任务及掉落脚本，放入高阶挑战，保留。','paramagic':'ysjxspells 声明依赖，保留。','vzling':'hadean_breathe 声明依赖，保留。','prefab':'原城镇购房页使用房屋图标，先换图标再核查建筑来源。','skyarena':'有独立奖励箱规则。先查是否可覆盖已有箱子，避免重复发奖。'})
group('底层','保留依赖。','paramagic vzling')
group('06 强敌','首领悬赏','blackgoldalliance hadean_breathe')
rows=[]
for name,(ids,size,n) in files.items():
    k=next((i for i in ids if i in rules),ids[0])
    cat,note=rules[k]
    if k in ('drippyloadingscreen','forgematica','prefab','skyarena'):cat='候选'
    def match(d):return '、'.join(sorted(set().union(*(d[i] for i in ids)))) or '—'
    rows.append([cat,', '.join(ids),', '.join(mods.get(i,['补丁日志'])[0] for i in ids),special.get(k,note),match(deps),match(ftb),match(js),n,round(size/1048576,2),name])
counts=[]
for p in chapters:
    s=read(p)
    if s.startswith('{\n  "'):
        a=json.loads(s);num=len(a['quests']);title=a['title'];links=len(a.get('quest_links',[]))
    else:
        title=re.search(r'^\ttitle: "(.*)"',s,re.M)[1]
        num=len(re.findall(r'^\t\t\tid:',s.split('\n\tquests:')[1].split('\n\t]')[0],re.M))
        links=s.count('linked_quest:')
    counts.append([p.stem,re.sub('&[a-z0-9]','',title),num,links,len(re.findall(r'"?type"?: "checkmark"',s))])
extra=[[k,v,('随 '+p if p!=k else '顶层列名'),next((f for f,(ids,*_) in files.items() if p in ids),'平台或转换库，未直配')]for k,(v,p) in mods.items()]
print(len(rows),len(extra),len(counts),sum(a[2]for a in counts),sum(a[4] for a in counts),collections.Counter(a[0] for a in rows))
def table(title,head,rr):
    def tr(c,items):return '<tr>'+''.join(f'<{c}>{html.escape(str(i))}</{c}>' for i in items)+'</tr>'
    return f'<h2>{title} · {len(rr)}</h2><table><thead>'+tr('th',head.split())+'</thead><tbody>'+''.join(tr('td',a) for a in rr)+'</tbody></table>'
page="""<!doctype html><meta charset=utf-8><title>起源奇迹 · 客户端普查</title><style>body{margin:3%;background:#101c29;color:#edeadf;font:15px/1.6 system-ui}h1,h2,th{color:#9be1d2}header{position:sticky;top:0;background:#101c29;padding:8px 0;z-index:2}input,button{padding:10px;border:0;border-radius:6px;margin:3px}table{width:100%;border-collapse:collapse;table-layout:fixed;font-size:13px}td,th{overflow-wrap:anywhere;text-align:left;vertical-align:top;padding:8px;border-bottom:1px solid #365066}tr:nth-child(2n){background:#182b40}th{position:sticky;top:60px;background:#213c49}tr:hover{background:#2a4352}td:nth-child(4){color:#ffd590}a{color:#aaf}</style><h1>Origin Miracle　/　正式实例普查</h1>
<p>2026-12-15 · 读取 mods 根目录、启动日志、FTB 与 KubeJS。按行搜索，如“候选”“法术”“create”。建议栏是规划。反向依赖只统计顶层元数据中的强依赖，引用只统计命名空间，空白不证明可以移除。配方数是包内 JSON 数，不代表最终可合成数。</p>
<p>日志标题报告 """+m[1]+"""，下表逐行保留实际列出的 ID，含平台、别名与内嵌库。Hotai、VaultPatcher 另有启动日志。非加载文件另见页底。</p>
<header><input placeholder="筛选任意列" oninput="filter(this.value)" id=q><button onclick="q.value='';filter('')">全部</button><button onclick="q.value='候选';filter(q.value)">候选</button><span id=n></span></header>"""
page+=table('发行文件','方向 ID 版本 接入与核查建议 被谁强依赖 FTB命中 KubeJS命中 配方 MiB 文件',sorted(rows))+table('任务基线','文件 章节 任务 链接 手勾任务项',counts)+table('启动日志','ID 版本 层次 文件或来源',extra)
page+=table('非 JAR 文件','文件 MiB',[[p.name,round(p.stat().st_size/1048576,2)] for p in (g/'mods').iterdir() if p.is_file() and p.suffix!='.jar'])
page+="""<script>function filter(s){let a=[];for(let b of document.querySelectorAll('tbody')){let k=0;for(let r of b.rows){r.hidden=!r.innerText.toLowerCase().includes(s.toLowerCase())&&!r.textContent.toLowerCase().includes(s.toLowerCase());if(!r.hidden)k++}a.push(k)}document.getElementById('n').textContent='  文件 / 章节 / 日志 / 其他　'+a.join(' · ')}filter('')</script>"""
(out/'普查.html').write_text(page,encoding='utf8')

