"""Export the installed commission catalog as a portable, offline playtest workbook."""

import argparse
import hashlib
import json
import re
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
from base64 import b64encode

from PIL import Image


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
PREFIX = "data/tnc/commissions/"
BASELINE = set("""
aether_moa alpha_yeti animalia_croc animalia_hippo astral_survey azazel bog_iron bone_rattle crag_gardens
creature_mockingbird creeper_watch crypt_survey deep_one_helpful deep_one_trade desert_survey dragon
ender_guardian expedition_record forsaken frostmaw goblin_patrol hadean_blaster hadean_enforcer
hadean_smasher howling_peaks hullbreaker hydra ignis knight_phantom leviathan lich magnetic_caves
maledictus minoshroom monstrosity mudsnout_boar ogre_audience ogre_favor ogre_king ogre_tribute
prehistoric_watch primordial_caves rainbow_beach red_rock_ride remnant road_watch shattered_glacier
slider snow_queen stream sun_spirit tide_survey toxic_caves twilight_ruler umvuthi ur_ghast
valkyrie_queen village_guard web_watch wild_fox wild_horse wither
""".split())

KINDS = {
    "boss": "首领讨伐", "advancement": "原生／专用记录", "structure": "遗迹勘察",
    "observe": "生物观察", "biome": "生境踏查", "ride": "骑乘远行", "floor": "地宫下层",
    "kill": "野外狩猎", "breed": "生态繁育", "stream": "溪流勘察", "item": "物品查验", "delivery": "提交实物",
}
MODULES = {
    "aether": "天境", "alexscaves": "亚历克斯的洞穴", "animalia": "Animalia Exotica",
    "aquamirae": "深海迷航", "biomeswevegone": "Oh The Biomes We've Gone",
    "block_factorys_bosses": "Block Factory’s Bosses", "bosses_of_mass_destruction": "Bosses of Mass Destruction",
    "cataclysm": "灾变", "creaturefeature": "Creature Feature", "deep_aether": "深度天境",
    "dog": "Devourer of Gods", "dwarfs_tyranny": "Dwarf’s Tyranny", "ec_ad": "Archie’s Dinosaurs",
    "eeeabsmobs": "EEEAB’s Mobs", "fromtheshadows": "From the Shadows", "goety": "Goety",
    "hadean_breathe": "Hadean Breathe", "iceandfire": "冰火传说", "illageandspillage": "Illage and Spillage",
    "kingsandmonsters": "Kings & Monsters", "lost_aether_content": "天境遗失内容",
    "mebahelcreaturesdraugr": "Mebahel 亡灵", "mebahelrpgrquest": "Mebahel’s RPG",
    "minecraft": "原版", "mowziesmobs": "Mowzie’s Mobs", "netherman": "Cult of Azazel",
    "skarrier_mobs": "Skarrier Mobs", "smop": "Peligoro", "streamsreflowing": "Streams Reflowing",
    "tnc": "起源奇迹", "torchesbecomesunlight": "Torches Become Sunlight",
    "twilight_endgame": "Twilight Endgame", "twilightforest": "暮色森林", "ydtwo": "Yazz’s Dungeons",
}
SPECIAL_MODULE = {
    "sealed_echo_vault": "Yazz’s Dungeons", "deep_dark_city": "More Warden Plus",
    "ender_warden_awakening": "More Warden Plus", "windward_isles": "Big Globe",
    "family_shared_bed": "Room For Two / 凡家物语", "wither": "Wither Reincarnated",
    "rocklamp": "野境植物", "moonlamp": "野境植物",
}
TIERS = ((41, "SSS"), (36, "SS"), (30, "S"), (23, "A"), (16, "B"),
         (10, "C"), (5, "D"), (3, "E"), (1, "F"))
END = {"dog_slayer", "dragon", "goety_final_terminal", "archie_ender"}
NETHER = {"azazel_chariot", "goety_black_assembly", "archie_obsidian", "infernal_dragon"}

# Gentle shortcuts prepare or locate the real objective. Granting an advancement
# deliberately lives in a separate diagnostic lane inside the rendered workbook.
SCENARIOS = {
    "mirror_final": ("用真实镜殿流程击败两阶段镜像，再亲手击碎 1 HP 真镜。单人房主或服务端 OP 可直达；多人先组同一支队。",
                     "/dungeon mirror", "确认只在真镜碎裂时涨进度，镜像倒下不提前结案。"),
    "yazz_twisted": ("先定位并进入密窟，再在强化深板岩前潜行，主手持回响碎片右键。留出首领空间。",
                    "/locate structure tnc:sealed_echo_vault", "普通监守者击杀不计；用真实互动召唤并击败后计一次。"),
    "ender_warden_awakening": ("去普通远古城市，主手持末影珍珠对原生监守者使用。完成变体战并观察两段音波。",
                               "/locate structure minecraft:ancient_city", "普通监守者不计；检查原生变体的击败凭证。"),
    "marsh_flag_watch": ("先接单，在主世界沼泽或红树林开阔地立白旗。主手拿山羊角，潜行右键旗帜。",
                         "/locate biome minecraft:swamp", "撑过三波后结案；另测倒地、离开、第二位玩家附近开战和残敌清理。"),
    "mireheart": ("进入主世界沼泽或红树林，搜索异常大的泥沼沉响，留意黄绿预警圆环。",
                  "/locate biome minecraft:swamp", "实际击败精英才计；普通史莱姆、分裂小怪不计。"),
    "family_shared_bed": ("登记房屋并结婚，放可用的双人床，到晚上确认伴侣已经入睡，再睡同一张床。",
                          "/time set night", "不同床、不同房屋不能完成；重登及两人同时操作另记。"),
    "windward_isles": ("按配方做归岚罗盘，主手右键前往群岛。抵达后分别测试罗盘和磁石返程。",
                      "/recipe give @s tnc:windward_compass", "返回原出发地；堵住落台时留在出发处；普通指南针不传送。"),
    "dog_slayer": ("击败末影龙，按配方制作宇宙蠕虫，在末地外岛的开阔空域使用。",
                  "/execute in minecraft:the_end run give @s dog:cosmic_worm", "从原生召唤打到终相，确认分段显示、掉落及酒馆记录。"),
    "rocklamp": ("从主世界洞穴步行搜索普通照岩花，靠近并等它展开。保持你常用的光影。",
                 "", "从休眠转盛开才有证明；检查照明范围与熄灭。"),
    "moonlamp": ("到大型洞厅找稀有月髓照岩花，靠近后等扩散。用和普通花相同的光影对照。",
                 "", "单独记录稀有花亮起与退场，不用普通花代替。"),
    "stream": ("在保留 ReTerraForged 预设的新世界，沿坡谷寻找自然溪流并踏进浅水。再以普通原版水做反例。",
               "", "自然溪流计一次，普通水不计；留意溪岸植物、源头、汇流和新区块。"),
}

PREPARATION = {
    "mirror_final": ["/dungeon guide"],
    "yazz_twisted": ["/give @s minecraft:echo_shard 1"],
    "ender_warden_awakening": ["/give @s minecraft:ender_pearl 1"],
    "marsh_flag_watch": ["/give @s minecraft:white_banner 1", "/give @s minecraft:goat_horn{instrument:\"minecraft:ponder_goat_horn\"} 1"],
    "red_rock_ride": ["/summon minecraft:horse ~ ~ ~ {Tame:1b,SaddleItem:{id:\"minecraft:saddle\",Count:1b}}"],
    "windward_isles": ["/give @s minecraft:compass{TncWindwardCompass:1b} 1"],
}

CHEST_REFERENCES = {
    "azazel_maze_visit": ("netherman:chests/maze_loot",),
    "goety_blighted_shack": ("goety:chests/shack_book", "goety:chests/shack_loot"),
    "goety_crypt": ("goety:chests/crypt_book", "goety:chests/crypt_tomb"),
    "goety_wind_shrine": ("goety:chests/shrine_loot", "goety:chests/shrine_treasure"),
    "goety_sorcerous_keep": ("goety:chests/sorcerous_keep_loot", "goety:chests/sorcerous_keep_treasure"),
    "ogre_fort_visit": ("kingsandmonsters:chests/ogre_kings_fort",),
    "ogre_outpost_visit": ("kingsandmonsters:chests/ogre_outpost_common",),
}

# Material records are design proposals. Association attaches reading links, not rewards.
MATERIALS = [
    ("琥珀", "ec_ad:amber", "入门饰品", "消耗候选", "陨坑与化石路线，实机记首次取得与复采间隔。", "饰品或探测器的早期旁路。",
     "archie_amber archie_fossil"),
    ("沼铁", "kingsandmonsters:bog_iron", "勇者锻造", "消耗候选", "食人魔交涉解封后，采集沼铁矿并冶炼。", "用于锻造胚料，核对联机解封与个人好感。",
     "bog_iron bog_iron_sample ogre_audience ogre_favor ogre_tribute"),
    ("沼蟾毒液", "kingsandmonsters:bog_toad_venom", "魔药旁路", "待核掉落", "食人魔生境的沼蟾，核对实际掉落率。", "药剂试剂，先核对可再生性。","ogre_outpost_visit"),
    ("共振晶体", "goety:resonance_crystal", "勇者／仪式", "消耗候选", "烈风研究与天系仪式，原生祭坛使用对应翡翠储存块。", "独立的仪式焦点旁路。",
     "goety_wind_shrine goety_forbidden_study"),
    ("黑晶", "goety:black_crystal", "暗系研究", "待核来源", "按 Goety 原生 JEI 与黑魔法研究查看。", "暗系可选小材料。",
     "goety_black_assembly"),
    ("灵魂方舟", "goety:arca", "暗系研究", "持有核验", "完成原生方舟制作。", "适合检查持有的阶段凭证。",
     "goety_arca"),
    ("邪秽之血", "goety:unholy_blood", "暗系研究", "待核掉落", "由使徒战路线重点核对。", "可选高阶研究素材。",
     "goety_apostle"),
    ("信仰碎片", "netherman:faith_part", "中后期法杖", "消耗候选", "阿撒泻勒教团迷宫原生宝箱。", "九枚用于合成信仰精华。",
     "azazel_maze_visit azazel faith_recovery"),
    ("信仰精华", "netherman:faith_essence", "中后期法杖", "消耗候选", "九枚信仰碎片合成一份。", "法杖升级的材料候选，领杖后仍需晋升仪式。",
     "azazel_maze_visit azazel"),
    ("阿撒泻勒面具", "netherman:azazel_trophy", "高阶挑战", "持有核验", "教团首领路线的战利品。", "可交验持有，保留首件收藏。",
     "azazel azazel_chariot"),
    ("深层合金锭", "skarrier_mobs:deep_alloy_ingot", "魔导工业", "消耗候选", "抗性钢、监守者脉络、回响碎片和酸性胆汁，原生合成产两枚。", "魔导外壳与战士护具的备选。",
     "scarrier_tunnel_visit tunnel_gore skarrier_wretch deep_alloy_sample"),
    ("震骨", "skarrier_mobs:quake_bone", "魔导工业", "待核掉落", "核对 Quake 的原生掉落。", "振动材料试配方。",
     "scarrier_tunnel_visit"),
    ("统治者战利品", "twilight_endgame:ruler_trophy", "王级凭证", "持有核验", "按暮色终章原生路线打到最后。", "晋升前显示持有，交验保留。",
     "twilight_ruler"),
    ("龙魂碎片", "dog:draconic_soul_fragment", "高阶挑战", "保留原用途", "末影龙产物，用于合成宇宙蠕虫。", "适合首胜／持有记录，优先保留召唤材料。",
     "dragon dog_slayer"),
    ("黑曜角", "ec_ad:obsidian_horn", "药剂与护具", "待核掉落", "黑曜角龙路线，核对掉落条件。", "防护附着候选。",
     "archie_obsidian"),
    ("幽匿毒素", "ec_ad:sculk_toxin", "药剂与护具", "待核掉落", "深暗古生物路线，核对回收方式与再生。", "药剂旁路候选。",
     "archie_sculk"),
    ("Tango 羽毛", "smop:tango_feather", "旅行工艺", "待核掉落", "Peligoro 动物原生来源，先查 JEI 并核对获取。", "滑翔、缓落或布艺的可选羽材。",
     "peligoro_sandy_shore"),
    ("绒羽", "creaturefeature:down_feather", "旅行工艺", "待核掉落", "Creature Feature 羽材，先查 JEI 并核对获取。", "和 Tango 羽毛分别核对后再决定能否互换。",
     "creature_mockingbird"),
    ("秘银锭", "dwarfs_tyranny:mythril_ingot", "魔导工业", "消耗候选", "外地矮人盟镇路线，粗秘银或秘银矿冶炼。", "导能部件与气动设备，先跑完原生供气流程。",
     "dwarfs_tyranny_colony dwarfs_tyranny_trade dwarfs_tyranny_gas dwarfs_tyranny_tank"),
]

COMPATIBILITY = [
    ("运行与开场", "已实测", "Forge 47.4.28 的临时加载窗曾出现配置空指针。仅关闭 earlyWindowControl，保留正常游戏窗口与 Origin: Miracle 开场。",
     "同一正式实例实进主菜单，声音和方块图集加载。18 个新玩法模组和 4 个附加依赖均与联调目录 SHA-256 一致。", "启动到主菜单后再进试玩新世界，确认落地后 HUD、光影和声音。",
     "forge-client-pcl-expedition-176-safewindow-console.log"),
    ("新世界创建与存档", "已实测", "修正 TN-C 成品中冒险存档和虚镜的 Forge 继承成员映射。只替换两份类文件。",
     "用正式 PCL 和 Java 21 走原版新建单人世界流程。生存玩家成功加入，冒险存档计时到 322 刻，正常保存退出。同类未映射引用从 22 条降到 0 条。",
     "新建生存世界，完成入场后保存并重进。虚镜可用 /dungeon mirror 单独测完整阶段。",
     "forge-client-pcl-new-world-final-console.log · linkage-after-20261217.txt"),
    ("Yazz × More Warden Plus", "已实测", "Yazz 的全局监守者改写已隔离，专属封印密窟使用自有召唤，普通古城保留独立入口。",
     "服务器定位到封印密窟，测得普通监守者 500 生命，普通与扭曲监守者都能生成。", "先杀普通监守者做反例，再各跑一次珍珠唤醒和密窟碎片唤醒。",
     "combined-expedition-176-natural.log · combined-expedition-176-vault.log"),
    ("矮人盟镇 × 石砧王国", "已实测", "外地盟镇和废村调整结构间距并避让本包矮人村。",
     "同一联调世界能找到三种聚落，原生矮人王可生成。", "新世界分别看生成边界，跑交易、声望和气动供给。",
     "combined-dwarf-fresh-server.log"),
    ("Mebahel × 矮人任务 × 剧情 NPC", "已实测", "两个加载器各读各自的 quests/；保护剧情村民的首次派单与重抽路径。",
     "误读归零，Mebahel 仍读 11 种任务簿。对照检查中普通村民标记为 1b，受保护村民为 0b。",
     "双人分别体验护送、放弃、重连及剧情 NPC 原右键。", "combined-dwarf-parser-server.log · combined-mebahel-scope.log"),
    ("ReTerraForged × Streams Reflowing", "已实测", "保留主世界预设，溪流并入水体标签，检测实地流体并排除含水的实心格。",
     "服务器实测溪流生成；野境繁育与植被的所有物种尚待沿溪逐项检查。",
     "找一段源头和汇流，在溪水与普通水中分别测试进度，留意邻近遗迹。", "combined-server.log"),
    ("ReTerraForged × Big Globe", "已实测", "Big Globe 用独立迎风群岛，主世界使用原世界预设。",
     "服务端实生成并保存群岛区块，主世界矮人村仍能定位。",
     "走归岚罗盘往返与磁石返程，另测落台被堵。", "combined-bigglobe-server.log · combined-expedition-176-qa.log"),
    ("Luxium × Oculus", "替代接入", "Luxium 的光照渲染与现行光影方案冲突，正式包沿用 Oculus，光照奇遇由野境植物实现。",
     "照岩花与月髓照岩花的凭证已注册，保持当前光影选择。", "同一光影分别测试两种花的亮起、范围与熄灭。",
     "combined-expedition-176-qa.log"),
    ("高阶 Boss、生活与联机", "待实玩", "神明吞噬者调整末地召唤与分段渲染白名单，凡家物语与双人床已一起通过加载。",
     "服务端生成过神明吞噬者；同床和守旗凭证注册通过。",
     "真实跑完神明吞噬者、暮色终章全阶段，检查掉落；双人跑护送、同床、守旗和重登。",
     "combined-second-server.log · combined-expedition-176-qa.log"),
    ("原包剩余兼容警告", "仍有警告", "JECharacters 在 TooManyRecipeViewers 中因缺少 JEI 搜索接口未能初始化。另有元素觉醒咒术对歼灭者的一处 Mixin 失败，以及渲染模组对 Embeddium 的修改警告。",
     "正式客户端依然进菜单并正常退出，受警告影响的具体功能需要单测。",
     "分别检查 JEI 搜索、歼灭者战和启用当前光影时的进世界与切维度。", "forge-client-pcl-expedition-176-safewindow-console.log"),
]


def locate(kind, target, quest_id):
    suffix = f"locate {kind} {target}"
    dimension = ("minecraft:the_end" if quest_id in END else "minecraft:the_nether" if quest_id in NETHER
                 else "twilightforest:twilight_forest" if target.startswith("twilightforest:")
                 else "aether:the_aether" if target.startswith(("aether:", "deep_aether:", "lost_aether_content:"))
                 else None)
    return f"/execute in {dimension} run {suffix}" if dimension else f"/{suffix}"


def testing(quest):
    ident, kind, target = (quest[key] for key in ("id", "kind", "target"))
    if ident in SCENARIOS:
        return SCENARIOS[ident]
    if kind in {"structure", "biome", "ride"}:
        cmd = locate("structure" if kind == "structure" else "biome", target, ident)
        if kind == "structure":
            return ("用定位结果缩短路程，走进原生结构内部，停留至少一秒。",
                    cmd, "结构内部记进度；站在外面拍照或只看到建筑不够。")
        if kind == "ride":
            return ("准备好驯服的马、驴或骡，骑着穿进目标生境。", cmd, "徒步不计；骑乘进入后应记进度。")
        return ("定位后实际进入目标生境，停留至少一秒。", cmd, "确认脚下区块属于目标生境。")
    if kind == "floor":
        theme = "astral" if target == "*" else target
        return ("寻找实际地宫界门，从前台进入并正常下层。通用勘察可任选主题。",
                f"/dungeon locate {theme}", f"每次真实下层记录一次，累计 {quest['count']} 次。")
    if kind == "observe":
        return ("按行程找活体。在约 12 格内无障碍直视目标一秒以上。",
                f"/summon {target} ~ ~ ~", "可用临时召唤检验观察判定，另用自然个体验证分布。隔墙应不计。")
    if kind == "breed":
        return ("按原生方式喂食两只父母，等幼体出生。由接单玩家促成繁育。",
                "", f"应记录实际出生的 {quest['count']} 个幼体；刷怪蛋和直接召唤幼体不计。")
    if kind in {"kill", "boss"}:
        cmd = f"/summon {target} ~ ~ ~" if kind == "kill" and target != "*" else ""
        return ("按行程找到野生目标，以生存模式参战，实际造成伤害并在目标死亡前留在附近。",
                cmd, f"期望记录 {quest['count']} 次。首领的召唤、阶段与掉落请用原生路线测试。")
    if kind == "advancement":
        return ("按行程做一次原生互动、合成或战斗。完成后在进度页核对相应凭证。",
                "", "接单后真实达成，回酒馆看到可交付；已有该进度的玩家接单也能被检测。")
    if kind == "item":
        return ("持有道具并放在主背包，停留至少一秒。", f"/give @s {target} {quest['count']}",
                f"达到 {quest['count']} 时记进度。")
    if kind == "delivery":
        return ("备齐本单的材料并带回酒馆冒险委托栏，当场提交。", f"/give @s {target} {quest['count']}",
                f"交付时重新核对背包，只扣 {quest['count']} 份。材料少一份时拒绝发奖，也不部分扣除。")
    raise ValueError(f"Unknown objective: {kind}")


def packaged_loot(game_dir, quests):
    """Read explicit table item entries. Java-generated drops and tag choices stay out."""
    requested = {}
    for quest in quests:
        ident, kind, target = quest["id"], quest["kind"], quest["target"]
        if ident in CHEST_REFERENCES:
            requested[ident] = CHEST_REFERENCES[ident]
        elif kind in {"boss", "kill"} and ":" in target:
            namespace, entity = target.split(":", 1)
            requested[ident] = (f"{namespace}:entities/{entity}",)
    targets = {table for tables in requested.values() for table in tables}
    paths = {f"data/{table.replace(':', '/loot_tables/', 1)}.json": table for table in targets}
    loaded = {}

    def explicit_items(value):
        entries = []
        if isinstance(value, dict):
            if value.get("type") in {"minecraft:item", "item"} and isinstance(value.get("name"), str):
                entries.append(value["name"])
            for child in value.values():
                entries.extend(explicit_items(child))
        elif isinstance(value, list):
            for child in value:
                entries.extend(explicit_items(child))
        return entries

    for jar in sorted((game_dir / "mods").glob("*.jar")):
        with ZipFile(jar) as bundle:
            for name in paths.keys() & set(bundle.namelist()):
                loaded[paths[name]] = explicit_items(json.loads(bundle.read(name)))
    for name, table in paths.items():
        override = game_dir / "kubejs" / name
        if override.is_file():
            loaded[table] = explicit_items(json.loads(override.read_bytes()))
    for quest in quests:
        quest["loot"] = [
            [table, sorted(set(loaded[table]))] for table in requested.get(quest["id"], ())
            if loaded.get(table)
        ]


def read_commissions(bundle):
    result = []
    for name in bundle.namelist():
        if not (name.startswith(PREFIX) and name.endswith(".json")):
            continue
        ident = Path(name).stem
        entry = json.loads(bundle.read(name))
        if entry != json.loads((ROOT / "src/main/resources" / name).read_bytes()):
            raise ValueError(f"Installed commission differs from source: {ident}")
        level, kind, target = (entry[key] for key in ("level", "kind", "target"))
        namespace = target.partition(":")[0] if ":" in target else "tnc"
        entry.update(id=ident, new=ident not in BASELINE, label=KINDS[kind],
                     module=SPECIAL_MODULE.get(ident, MODULES[namespace]),
                     rank=next(rank for minimum, rank in TIERS if level >= minimum),
                     danger=3 if level >= 28 else 2 if level >= 13 or kind == "boss" else 1)
        entry["test"], entry["command"], entry["expect"] = testing(entry)
        entry["prep"] = PREPARATION.get(ident, ())
        result.append(entry)
    ids = {row["id"] for row in result}
    assert len(ids) == len(result) and BASELINE <= ids and len(BASELINE) == 62
    return sorted(result, key=lambda row: (row["level"], row["title"]))


def mod_review():
    rows = []
    for line in (HERE / "24项候选实装对账.md").read_text("utf-8").splitlines():
        if re.match(r"^\| \d+ \|", line):
            number, name, usage = [part.strip() for part in line.strip("|").split("|")]
            category = ("原包已有" if number in {"2", "8"} else "按要求排除" if number == "4"
                        else "替代接入" if number in {"14", "16", "18"} else "已装")
            rows.append({"name": name, "usage": usage, "category": category})
    assert len(rows) == 24
    return rows


def art(bundle):
    with Image.open(BytesIO(bundle.read("assets/tnc/textures/gui/commission/oak_board.png"))) as image:
        image.thumbnail((620, 380))
        output = BytesIO()
        image.convert("RGB").save(output, "WEBP", quality=77)
    return b64encode(output.getvalue()).decode("ascii")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("game_dir", type=Path)
    args = parser.parse_args()
    jar = args.game_dir / "mods" / "tnc-1.0.0.jar"
    with jar.open("rb") as stream:
        sha = hashlib.file_digest(stream, "sha256").hexdigest()
    profile = (args.game_dir / f"{args.game_dir.name}.json").read_text("utf-8-sig")
    forge = re.search(r"fmlloader:1\.20\.1-([0-9.]+)", profile).group(1)
    with ZipFile(jar) as bundle:
        quests = read_commissions(bundle)
        texture = art(bundle)
    packaged_loot(args.game_dir, quests)
    ids = {quest["id"] for quest in quests}
    assert all(set(material[-1].split()) <= ids for material in MATERIALS)
    data = dict(quests=quests, materials=MATERIALS, compatibility=COMPATIBILITY, modules=mod_review(),
                ranks=[rank for _, rank in reversed(TIERS)], sha=sha, forge=forge, snapshot="2026-12-17",
                review_schema="84143d8a6d06")
    content = (HERE / "expedition-workbook.template.html").read_text("utf-8")
    content = content.replace("/* EMBEDDED DATA */", json.dumps(data, ensure_ascii=False).replace("</", "<\\/"))
    output = HERE / "origin-miracle-expedition.html"
    output.write_text(content.replace("<!-- OAK ART -->", texture), "utf-8")
    print(f"Wrote {output.name}: {len(quests)} total / {sum(q['new'] for q in quests)} new / {len(MATERIALS)} materials")


if __name__ == "__main__":
    main()
