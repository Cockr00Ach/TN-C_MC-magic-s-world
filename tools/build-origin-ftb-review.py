"""Build the grouped Origin Miracle FTB progression and install its owned chapters."""
from pathlib import Path
import argparse
import hashlib
import json
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]
BOOK = ROOT / "questbook/ftbquests"
DEST = BOOK / "chapters"
ADV = ROOT / "src/main/resources/data/tnc/advancements/ftb_origin"
ELEMENTS = "water fire lightning wind earth light dark".split()
RANKS = ("初级", "精锐", "勇者", "王级", "圣级", "神级", "传奇")
LEVELS = (1, 10, 16, 23, 30, 36, 41)
REPUTATION = (0, 100, 180, 300, 450, 650, 900)

# Sidebar groups use the real FTB group IDs and color styling.
GROUPS = {
    "start": ("启程", "6"),
    "mage": ("魔法师", "d"),
    "warrior": ("战士", "c"),
    "workshop": ("魔法科技", "b"),
    "living": ("家庭", "a"),
    "food": ("饮食", "e"),
    "alchemy": ("魔药", "5"),
}

def key(name):
    return "0" + hashlib.sha256(("tnc:origin-review:" + name).encode()).hexdigest()[:15].upper()

def json_bytes(data):
    return (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode()

def node(slug, title, icon, description, *dependencies, task=None, optional=False):
    if ":" not in icon:
        icon = "tnc:" + icon
    return dict(slug=slug, title=title, icon=icon, description=description,
                dependencies=dependencies, task=task, optional=optional)

def wand(tier, icon, *dependencies):
    levels = (1, 10, 25, 50, 85)
    recipes = (
        "带 4 根木棍和 2 枚铜锭到潮生制杖屋，向莉娅选一个元素。领到成品后用 V 学法术，法杖承载你已学的法术。",
        "带基础杖料与 4 份该元素素材找莉娅下单。元素材料和加工费以制杖界面为准。",
        "备 6 份该元素素材、2 颗钻石与基础杖料。三阶能承载已学的前三阶法术。",
        "备 8 份该元素素材、3 颗钻石与 1 枚下界合金锭，加上基础杖料，带去向莉娅下单。",
        "备 10 份该元素素材、4 颗钻石、2 枚下界合金锭、1 颗下界之星与基础杖料。领到神杖之后，仍要去学对应的高阶法术。",
    )
    titles = ("第一把元素杖", "精良法杖", "王级法杖", "传说法杖", "元素神杖")
    return node(f"wand{tier}", titles[tier-1], icon,
                f"持有任一元素的同阶法杖。当前制杖需要冒险 Lv.{levels[tier-1]}。{recipes[tier-1]}",
                *dependencies, task=f"tnc:ftb_origin/wand_{tier}")

def seal(profession, rank, icon, *dependencies):
    detail = ("在云溪酒馆找艾琳登记。登记完成后，冒险手册里就能接初级委托。"
              if rank == 0 else
              f"达到冒险 Lv.{LEVELS[rank]} 和 {REPUTATION[rank]} 声望后，到酒馆找艾琳审核晋升。此处读取协会登记。")
    return node(f"{profession}_seal_{rank}", RANKS[rank]+" · 协会记载", icon, detail,
                *dependencies, task=f"tnc:ftb_origin/guild_rank_{rank}")

# Physical layout for each page: heading, offset side branches, a larger placed landmark,
# then the stage's final record, where present. Slot pairs are deliberately staggered.
POSITIONS = {
    "cover": (2.2, "hexagon"),
    "west": (1.07, "circle"),
    "east": (1.07, "circle"),
    "crown": (1.83, "diamond"),
    "seal": (1.44, "hexagon"),
}
# Alternate page silhouettes while preserving a single approach to the stage milestone.
COMPOSITION = {
    "start": ((0, -1.25), (-3.6, 1.25), (3.6, 1.25), (0, 3.1), (0, 5.1)),
    "mage": ((0, -1.4), (-3.6, 0.9), (3.8, 1.25), (-0.8, 3.35), (2.2, 3.7)),
    "warrior": ((-3.8, 0.0), (-0.3, -2.0), (-0.4, 2.4), (3.4, -0.3), (6.2, -0.3)),
    "workshop": ((-4.3, -0.5), (0, -0.5), (-1.9, 2.1), (4.3, -0.5), (0, 4.2)),
    "living": ((-1.5, -1.4), (-4.0, 1.7), (3.9, .9), (.2, 4.0), (0, 6.2)),
    "food": ((0, -1.25), (-3.4, 1.5), (3.4, 1.5), (0, 4.0), (0, 6.2)),
    "alchemy": ((0, -.9), (-4.1, 1.9), (4.1, 1.9), (0, 4.2), (0, 6.4)),
}
ART_SIZE = {
    "seasons-banner": (6.2, 2.19),
    "alchemy_banner": (4.0, 2.25),
}
pages = []

def page(group, ident, title, art, cover, west, east, crown, final=None):
    quests = {"cover": cover, "west": west, "east": east, "crown": crown}
    if final is not None:
        quests["seal"] = final
    pages.append((group, ident, title, art, quests))

page("start", "welcome", "云溪界 · 启程", "seasons-banner",
     node("welcome", "睁开眼，云溪到了", "homeward_ribbon",
          "领取初次远行的火把、口粮和镐。按 J 在 Whisper 查看剧情和委托。这里记录每条路线值得做出来、带回来的东西。", task="tnc:adventure_handbook"),
     node("travel_pouch", "把口粮装好", "food_pouch", "准备食物袋，把远行需要的吃食整理在一起。", "welcome"),
     node("welcome_guide", "曙光下的花园", "mana_root_seed",
          "带上魔植花园图鉴，翻开种植章节，在生活和魔导之间选你的第一站。", "welcome", task="tnc:magic_garden_book", optional=True),
     seal("welcome", 0, "dungeon_handbook", "welcome"))

page("mage", "mage", "初级 · 第一缕魔力", "water_staff_2",
     node("mage_intro", "向莉娅询问制杖", "adventure_handbook",
          "带冒险手册去潮生制杖屋。首杖从铜锭和木棍开始，先选最想玩的元素。", "welcome"),
     node("mage_copper", "杖胚的第一抹铜", "mana_copper_coil",
          "准备两枚铜锭，用于莉娅的一阶制杖单。制杖台还要四根木棍。", "mage_intro", task="minecraft:copper_ingot"),
     node("starter_charm", "花圃护符", "dew_ward_charm",
          "采集归巢花的花瓣和魔植原料，从 JEI 查看守露护符的完整配方。", "mage_intro", optional=True),
     wand(1, "water_wand_1", "mage_copper"),
     seal("mage", 0, "dew_ward_charm", "wand1"))
page("mage", "mage_expert", "精锐 · 共鸣的学徒", "water_staff_2",
     node("mage_expert_start", "同源法术练习", "water_wand_1",
          "在 V 中学习已解锁的元素法术。杖与法术同属一个元素时能获得伤害共鸣。",
          "mage_seal_0", task="tnc:ftb_origin/wand_1"),
     node("amber", "陨坑里的琥珀", "ec_ad:amber", "在主世界的陨坑和化石遗址寻找琥珀。可以先接协会的考古委托。", "mage_expert_start", optional=True),
     node("ore_earring", "矿语随身", "ore_whisper_earring", "沿 JEI 配方制一枚矿语耳饰，探索路线可以顺手推进这条支线。", "mage_expert_start", optional=True),
     wand(2, "fire_wand_2", "mage_expert_start"),
     seal("mage", 1, "lightning_wand_2", "wand2"))
page("mage", "mage_hero", "勇者 · 从遗迹带回的火种", "water_staff_3",
     node("mage_hero_start", "带精良杖进遗迹", "fire_wand_2",
          "带上精良法杖和补给，用 J 从协会委托确认门口、危险程度与原生进入条件。",
          "mage_seal_1", task="tnc:ftb_origin/wand_2"),
     node("faith", "教团迷宫的信仰精华", "netherman:faith_essence",
          "在教团迷宫搜集九枚信仰碎片并合成精华。可同时做教团的材料交付委托。",
          "mage_hero_start"),
     node("crystal", "风暴里的晶体", "goety:resonance_crystal",
          "在 Goety 的研究手册查看天系仪式。寻找烈风神龛，收集或加工共振晶体。", "mage_hero_start", optional=True),
     node("hero_amulet", "为深入遗迹备下净化护符", "purity_amulet",
          "在 JEI 查看净世护符的材料和佩戴槽位，下一次深入遗迹前把它备好。", "mage_hero_start", optional=True),
     seal("mage", 2, "wind_wand_2", "mage_hero_start"))
page("mage", "mage_king", "王级 · 铸一根能够长大的杖", "water_staff_3",
     node("mage_royal_survey", "带回遗迹的共鸣", "netherman:faith_essence",
          "将教团信仰精华收进进阶素材栏。这一章并列记录遗迹探索和高阶制杖。",
          "mage_seal_2"),
     node("royal_shards", "准备王级订单", "star_dream_shard",
          "莉娅的三阶订单使用该元素素材和钻石。带两颗钻石来审查材料。", "mage_royal_survey", task="minecraft:diamond"),
     node("temper_altar_magic", "开始温养法器", "spirit_nurture_altar",
          "制作魔力温养祭坛，按祭坛界面准备魔力和待温养法器。", "mage_royal_survey", optional=True),
     wand(3, "wind_wand_3", "royal_shards"),
     seal("mage", 3, "light_wand_3", "wand3"))
page("mage", "mage_saint", "圣级 · 仪轨与星界", "water_staff_4",
     node("saint_focus", "王杖行过长夜", "wind_wand_3", "把王级杖带在身上，准备从法器调养迈向星界仪轨。",
          "mage_seal_3", task="tnc:ftb_origin/wand_3"),
     node("saint_rune", "元素试场的纹石", "water_boss_runestone_1", "沿水渊试场来源寻找蓝金鳞纹石。具体来源可用 JEI 查阅。", "saint_focus", optional=True),
     node("saint_prism", "异维间的棱面", "dimensional_mana_prism", "获得次元魔力棱镜。向星界灵体查看交换，或沿魔导配方寻找材料。", "saint_focus", optional=True),
     node("astral_core", "星界杖心", "astral_wand_core", "星界杖心可由部分地脉奖励或星界灵体交换取得。把它带回来登记星界研究。", "saint_focus"),
     seal("mage", 4, "dark_wand_4", "astral_core"))
page("mage", "mage_god", "神级 · 传说法器", "water_staff_4",
     node("mage_god_start", "传说订单的第一份材料", "astral_wand_core",
          "准备迈入四阶制杖。协会神级审核和制杖的等级各自独立，先查看两边进度。", "mage_seal_4"),
     node("four_mats", "经得住烈火的杖材", "shadow_mana_crystal",
          "四阶订单需要一枚下界合金锭，用作莉娅认可的强化材料。", "mage_god_start", task="minecraft:netherite_ingot"),
     node("god_gloom", "暗色法器研究", "forbidden_scroll",
          "查看本包深层魔导手记。禁忌卷轴来自星界交换等旁线，可以留给暗艺研究。", "mage_god_start", optional=True),
     wand(4, "dark_wand_4", "four_mats"),
     seal("mage", 5, "fire_wand_4", "wand4"))
page("mage", "mage_legend", "传奇 · 凡人持神杖", "water_staff_5",
     node("mage_legend_start", "传说杖的下一步", "dark_wand_4",
          "带上一根四阶法杖，确定要走的神杖元素，再筹集最后的远征材料。",
          "mage_seal_5", task="tnc:ftb_origin/wand_4"),
     node("legend_star", "下界之星", "light_wand_5", "击败凋灵获得下界之星；神杖订单需要一颗。", "mage_legend_start", task="minecraft:nether_star"),
     node("legend_wings", "极光双翼", "aurora_wings", "在 JEI 展开星穹锻造的极光之翼配方条件。适合和魔法科技并行发展。", "mage_legend_start", optional=True),
     wand(5, "lightning_wand_5", "legend_star"),
     seal("mage", 6, "water_wand_5", "wand5"))

warrior = [
 ("warrior", "炉边的第一柄剑", "forge_guide",
  ("hammer", "把铁锤握稳", "warrior_forge_hammer", "在铁匠铺学取火、锤打、淬火与装配，准备自己的锻锤。"),
  ("anvil", "第一座百锻砧", "warrior_anvil", "对照 JEI 制作百锻砧，腾出锤打台面。"),
  ("forge_quench", "冷水与热铁", "warrior_quench_bath", "在砧边准备淬锋槽，等待刚敲好的铁坯。"),
  ("warrior_bronze", "第一柄古铜大剑", "bronze_greatsword", "在铁匠铺选择古铜大剑，做完加热、锤打、淬火和装配后领取。")),
 ("warrior_expert", "工位与代工", "dwarf_workbench",
  ("warrior_assembly", "为兵器装柄", "forge_assembly_stand", "装配座用来处理最后一道工序，查看配方里对应的手柄。"),
  ("worker", "给矮人留一处工位", "dwarf_workbench", "在矮人工作台绑定受雇工匠，正面留一格，备齐材料再下单。"),
  ("warrior_bellows", "照看炉火", "forge_bellows", "魔导工坊的风箱可作为独立分支。查看对应的炉组结构。"),
  ("warrior_spear", "伸向近战之外", "coiled_dragon_spear", "在铁匠铺选长柄兵器，备好长柄订单需要的材料后做一柄盘龙枪。")),
 ("warrior_hero", "出门寻找新矿", "frost_katana",
  ("warrior_fieldgear", "为远征带上短兵", "bronze_greatsword", "用已打好的兵器接远征类委托。"),
  ("bog", "王堡准许的沼铁", "kingsandmonsters:bog_iron", "用协会委托找到王堡，按贡品和交涉条件解封，再去采矿炼铁。"),
  ("deep", "洞里炼出的深层合金", "skarrier_mobs:deep_alloy_ingot", "在 JEI 查深层合金的原生配方。协会可交样品，也可以先留下试锻。"),
  ("warrior_frost", "寒锋出鞘", "frost_katana", "选寒霜类刀具，按铁匠铺界面备料并打造。")),
 ("warrior_king", "前线的重兵", "crimson_warblade",
  ("warrior_king_forge", "在热炉前重整工序", "warrior_hearth", "做一座加热炉，和淬锋槽、百锻砧、装配座连成完整工位。"),
  ("warrior_guild_gem", "让盟镇研磨一块宝石", "dwarfs_tyranny:mythril_ingot", "到盟镇打听矿料与交易，带回一枚秘银锭作为工坊藏样。"),
  ("warrior_dungeonkit", "为遗迹留一手远程", "rune_crossbow", "取得符文弩，让遗迹中难近身的敌人有可用的应对手段。"),
  ("warrior_crimson", "赤霄斩马刀", "crimson_warblade", "在实战前准备一柄重型长兵。位置狭窄时仍可换回短兵。")),
 ("warrior_saint", "远征的锻样", "dragon_sword",
  ("warrior_saint_field", "从王堡回火炉", "kingsandmonsters:bog_iron", "带回沼铁样品记录对外远征材料。"),
  ("warrior_saint_catalyst", "深入地脉的晶体", "star_dream_shard", "从地脉与探险的原生入口追踪眠星碎片。"),
  ("warrior_saint_guard", "净化装备备选", "purity_amulet", "沿饰品配方做净世护符，放进配装路线。"),
  ("warrior_dragon", "一柄龙剑", "dragon_sword", "在铁匠铺的自制兵器名单选择龙剑，按订单备齐材料。")),
 ("warrior_god", "名匠的作业台", "fine_forge_hammer",
  ("warrior_finish", "把每一步做稳", "forge_assembly_stand", "从坯料的火候开始练习，准备好末段的装柄工位。"),
  ("warrior_hammer_master", "换一柄趁手的工匠锤", "fine_forge_hammer", "从 JEI 查询精制锻锤的取得方式，整理你的工匠装备。"),
  ("warrior_ring", "试一柄环首刀", "ring_pommel_dao", "在铁匠铺选环首刀，通过原有工序完成一柄。"),
  ("warrior_mace", "试一柄重锤", "ring_flange_hammer", "领一柄不同攻势的重锤，与刀、剑的出手节奏对照练习。")),
 ("warrior_legend", "兵器与誓约", "rune_crossbow",
  ("warrior_oath", "名匠随行", "fine_forge_hammer", "将精制锻锤和远征兵器整备齐全。"),
  ("warrior_legend_pole", "长兵应对开阔战场", "coiled_dragon_spear", "备足结实的长柄和修复材料，制作一柄盘龙枪。"),
  ("warrior_legend_bow", "备一把符文弩", "rune_crossbow", "出发前补好远程，核对原有的符文弩配方和使用要求。"),
  ("warrior_legend_weapon", "把龙剑带回协会", "dragon_sword", "将成品带回，协会按冒险等级和声望处理传奇职称。")),
]
for rank, (ident, title, icon, intro, left, right, result) in enumerate(warrior):
    before = "welcome" if rank == 0 else f"warrior_seal_{rank-1}"
    page("warrior", ident, RANKS[rank]+" · "+title, None,
         node(*intro, before), node(*left, intro[0], optional=rank>=2),
         node(*right, intro[0], optional=rank>=1),
         node(*result, left[0] if rank==0 else intro[0]),
         seal("warrior", rank, icon, result[0]))

page("workshop", "workshop", "入门 · 从一缕魔力起步", None,
     node("dew", "接住第一缕魔力", "dew_collector", "给产能植物放集露盏，作为魔力网的第一个输出端。", "welcome"),
     node("thread", "拉出一条晶纤", "mana_thread", "做青辉导魔晶纤，把集露盏和储池连在一起。", "dew"),
     node("lamp", "用一盏灯检查输出", "mana_lantern", "把储池接到魔导灯，开启 F8 魔力视野查看流向。", "dew", optional=True),
     node("basin", "浅魔池", "mana_basin", "让集露盏输出接入浅魔池。检查魔力有没有顺着晶纤抵达。", "thread"))
page("workshop", "workshop_storage", "进阶 · 星髓与储能", None,
     node("meter", "量清楚剩余魔力", "mana_meter", "用检流尺接触工坊设备，学会看产出、储量与消耗。", "basin"),
     node("marrow", "星髓的储量", "star_marrow", "在 JEI 查看熔炉加工星髓晶需要的魔力与材料。", "meter"),
     node("mythril", "盟镇的秘银", "dwarfs_tyranny:mythril_ingot", "找地下盟镇取得秘银，供后续气动旁路研究。", "meter", optional=True),
     node("star", "星髓储池", "star_basin", "用星髓升级储量，再用检流尺确认储能网上的用量。", "marrow"))
page("workshop", "workshop_arcana", "高阶 · 工坊与天穹铠", None,
     node("workshop_forge", "向工坊引入高通量魔力", "forge_mana_injector", "制作魔力注入端，把星髓储池接入需要高供能的设备。", "star"),
     node("magic_forge", "搭起魔法熔炉", "magic_forge", "对照 JEI 和工坊手记搭建熔炉多方块，核对炉心、燃料与出料端。", "workshop_forge"),
     node("workshop_prism", "次元棱镜", "dimensional_mana_prism", "沿原有星界交换与更高阶的魔导配方寻找棱镜。", "workshop_forge", optional=True),
     node("workshop_armor", "天穹铠", "mana_mech", "按现行原配方获取普通天穹铠，先充能再练习悬停和飞行。", "magic_forge"))
page("living", "living", "起居 · 在云溪留下门牌", "seasons-banner",
     node("living_fund", "先攒一笔安家钱", "copper_coin", "在冒险委托栏交第一份任务，攒出买房的第一笔铜币。", "welcome"),
     node("living_estate", "挑一处真正想住的房子", "adventure_handbook",
          "到米洛处看房、确认房价，再办理购买。这里记录已完成的购房手续。", "living_fund", task="tnc:onboarding/home_bought"),
     node("living_lamp", "归家先见灯火", "homeward_lamp", "做一盏归巢灯，用在属于自己的住处。", "living_fund", optional=True),
     node("living_tea", "一盏迎归茶", "homecoming_tea", "查询迎归茶配方，收获归巢花一类的居家魔植。", "living_estate"))
page("living", "living_garden", "进阶 · 家里的花园", "seasons-banner",
     node("garden_book", "翻开魔植图鉴", "magic_garden_book", "按魔植图鉴安排种子和水源，给第一片花圃留空间。", "living_tea"),
     node("garden_seed", "给归巢花留一片地", "homeward_flower_seed", "沿本包配方取得归巢花种，收获后可以做护符和药水。", "garden_book"),
     node("garden_sorter", "把多余花种分开", "seed_sorter", "查看魔导工坊的种源分拣器配方，管理花田种子。", "garden_book", optional=True),
     node("garden_roots", "给下个季节留一份蓄魔根", "mana_root_seed", "查蓄魔根种的取得方式，给花园补一条可持续的产能线。", "garden_seed"))
page("food", "food", "开灶 · 酒馆的第一顿热汤", "seasons-banner",
     node("food_cookpot", "在家开一口锅", "farmersdelight:cooking_pot", "摆好锅灶，查询该锅在 JEI 支持的食谱。", "welcome"),
     node("food_tide", "用潮香草煮汤", "tide_herb_soup", "在 JEI 对照潮香草汤的实际原料与加工工位。", "food_cookpot"),
     node("food_pepper", "去雪地准备暖锅", "hearth_pepper_soup", "为寒冷旅程备一份暖食，先看食谱的种植来源。", "food_cookpot", optional=True),
     node("food_meal", "把饭装进旅行袋", "food_pouch", "带一只食物袋，让新路线都有可以带走的补给。", "food_tide"))
page("food", "food_feast", "进阶 · 从远行餐到魔力餐盘", "seasons-banner",
     node("food_roll", "远征便当", "packed_meal", "用本包的旅行补给做法打包一份远行餐。可在生活手记查询来源。", "food_meal"),
     node("food_skewer", "从牧场到火炉", "frostwarm_skewer", "按 JEI 的本包烹饪配方准备霜暖肉串，食材可从对应牧场动物取得。", "food_roll"),
     node("food_pasture", "给牧场准备储粮", "mana_feed_plate", "在养殖旁路准备魔力饲喂器，配合牧场图鉴看动物需求。", "food_roll", optional=True),
     node("food_mana_plate", "雕花魔力餐盘", "carved_mana_platter", "制作能进魔导生活网的魔力餐盘，从手记查看它需要的魔力供给。", "food_skewer"))
page("alchemy", "alchemy", "炼制 · 第一锅魔焰", "alchemy_banner",
     node("pot", "锅里有四种火", "spellflame_cauldron", "制作四方魔焰锅。用魔焰锅界面核对每一锅的投料、火候和温度。", "welcome"),
     node("night", "给夜路带一瓶蓝", "elixir_night", "影时花瓣、金胡萝卜和棕色蘑菇可炼夜航蓝酊，带它去下洞。", "pot", optional=True),
     node("clean", "净秽清酿", "elixir_cleanse", "按锅内配方准备净秽用的药材，试一次有代价的失温回调。", "pot", optional=True),
     node("bloom", "炼一瓶回春露", "elixir_bloom", "用闪烁西瓜片、归巢花瓣和小麦炼制初级治疗药。", "pot"))
page("alchemy", "alchemy_advanced", "精炼 · 补魔与复苏", "alchemy_banner",
     node("alchemy_fumigator", "把药雾送入工坊", "elixir_fumigator", "搭起药雾装置，查看支持的药剂与供能方式。", "bloom"),
     node("alchemy_awaken", "醒神星露", "elixir_awaken", "用星露果、棱冠花瓣和蜂蜜补魔。查看药锅里的投料与温度。", "alchemy_fumigator"),
     node("alchemy_focus", "把好药留给下一战", "elixir_focus", "核对药锅中的专注类药剂原料，出发前把药配进快捷栏。", "alchemy_fumigator", optional=True),
     node("alchemy_revive", "复苏晨曦", "elixir_revive", "用星露果、金苹果和归巢花瓣，配一瓶结合治疗与吸收的远征药。", "alchemy_awaken"))

def write_advancements():
    ADV.mkdir(parents=True, exist_ok=True)
    for tier in range(1, 6):
        condition = {"items": [f"tnc:{element}_wand_{tier}" for element in ELEMENTS]}
        criteria = {"obtain": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [condition]}}}
        (ADV / f"wand_{tier}.json").write_bytes(json_bytes({"criteria": criteria}))
    for rank in range(len(RANKS)):
        (ADV / f"guild_rank_{rank}.json").write_bytes(json_bytes({
            "criteria": {"confirmed_rank": {"trigger": "minecraft:impossible"}}
        }))

def render():
    ids = {}
    for _, _, _, _, quests in pages:
        for q in quests.values():
            if q["slug"] in ids:
                raise ValueError("Repeated quest " + q["slug"])
            ids[q["slug"]] = key(q["slug"])
    for order, (group, chapter, title, art, quests) in enumerate(pages):
        out = []
        for slot, q in quests.items():
            slug = q["slug"]
            task = {"id": key(slug+":task")}
            target = q["task"]
            if target and (target.startswith("tnc:ftb_origin/") or target.startswith("tnc:onboarding/")):
                task.update(type="advancement", advancement=target, criterion="")
            else:
                task.update(type="item", item=target or q["icon"], count=2 if slug=="mage_copper" else 1, consume_items=False)
            rewards = []
            if slug == "welcome":
                for entry, count in [("minecraft:torch", 12), ("minecraft:bread", 4), ("minecraft:stone_pickaxe", 1)]:
                    rewards.append(dict(id=key(slug+entry), type="item", item=entry, count=count))
            x, y = COMPOSITION[group][list(POSITIONS).index(slot)]
            flipped = group=="mage" and chapter in {"mage_expert", "mage_king", "mage_god"}
            if flipped:
                x = -x
            size, shape = POSITIONS[slot]
            description = [q["description"]] + (["", "&7可选支线"] if q["optional"] else [])
            out.append(dict(id=ids[slug], title=q["title"], icon=q["icon"], x=x, y=y, size=size, shape=shape,
                            dependencies=[ids[dep] for dep in q["dependencies"]], tasks=[task],
                            rewards=rewards, description=description))
        filename = "om_review_" + chapter
        group_id = key("group:"+group)
        group_color = GROUPS[group][1]
        images = []
        if art:
            width, height = ART_SIZE.get(art, (2.0, 2.0))
            images.append(dict(image=f"tnc:textures/guide/{art}.png", x=0., y=-3.65,
                               width=width, height=height, rotation=0.))
        yield filename, dict(id=key(chapter+":chapter"), filename=filename, group=group_id, title=f"&{group_color}&l{title}",
                             icon=quests.get("seal",quests["crown"])["icon"], order_index=order,
                             default_hide_dependency_lines=False, disable_toast=False, images=images, quest_links=[], quests=out)

def group_entries():
    return [dict(id=key("group:"+group), title=f"&{color}&l{title}") for group, (title, color) in GROUPS.items()]

def atomic_write(path, data):
    pending = path.with_suffix(path.suffix+".pending")
    pending.write_bytes(data)
    pending.replace(path)

def merge_groups(path, entries):
    current = path.read_text("utf-8-sig") if path.exists() else "{\n\tchapter_groups: []\n}\n"
    pending = [entry for entry in entries if entry["id"] not in current]
    if not pending:
        return
    opening = re.search(r'"?chapter_groups"?\s*:\s*\[', current)
    close = re.search(r"\]\s*\}\s*$", current)
    if not opening or not close:
        raise ValueError("Unrecognized FTB chapter groups format")
    rows = ",\n".join("\t\t"+json.dumps(entry, ensure_ascii=False) for entry in pending)
    original = current[opening.end():close.start()]
    rows += "," if original.strip() else "\n\t"
    atomic_write(path, (current[:opening.end()]+"\n"+rows+original+current[close.start():]).encode())

def install(game_dir, output, groups):
    quests = game_dir.resolve(strict=True) / "config/ftbquests/quests"
    chapters = quests / "chapters"
    if not chapters.is_dir():
        raise ValueError("FTB quest folder missing")
    prior = []
    for index in range(1, 11):
        stem = f"om_travel_{index:02d}"
        path = chapters / (stem+".snbt")
        if not path.is_file():
            continue
        if not re.search(rf'filename\s*:\s*"{stem}"',path.read_text("utf-8-sig")):
            raise ValueError(f"Unexpected chapter content: {path.name}")
        prior.append(path)
    if prior:
        state = game_dir / ".tnc-client-sync"
        state.mkdir(exist_ok=True)
        archive_path = state / "origin-ftb-replaced-travel-chapters.zip"
        if archive_path.exists():
            with zipfile.ZipFile(archive_path) as archive:
                if any(archive.read(path.name) != path.read_bytes() for path in prior):
                    raise ValueError("Prior travel chapters differ from the preserved copy")
        else:
            with zipfile.ZipFile(archive_path,"x",zipfile.ZIP_DEFLATED) as archive:
                for path in prior:
                    archive.write(path,path.name)
    merge_groups(quests/"chapter_groups.snbt", groups)
    for filename, chapter in output:
        atomic_write(chapters/(filename+".snbt"), json_bytes(chapter))
    for path in prior:
        path.unlink()
    print(f"FTB: installed {len(groups)} groups, {len(output)} chapters; retired {len(prior)} known travel chapters.")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--game-dir", type=Path, help="Install into the stopped game's FTB quest directory")
    args = parser.parse_args()
    output = list(render())
    groups = group_entries()
    write_advancements()
    for filename, chapter in output:
        (DEST / (filename+".snbt")).write_bytes(json_bytes(chapter))
    (BOOK / "origin_groups.snbt").write_bytes(json_bytes({"chapter_groups":groups}))
    print(f"{len(groups)} groups, {len(output)} chapters, {sum(len(page['quests']) for _, page in output)} quests")
    if args.game_dir:
        install(args.game_dir, output, groups)

