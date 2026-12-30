# 魔力科技现场记录
实际开发工作树 team-release-1214，基线 3364eb90。本地未发布，不要用团队发行覆盖。游戏目录 D:/垃圾桶/PCL 正式版 2.9.3/.minecraft/versions/元素觉醒1.4.3-魔改版-20260915
第一阶段本地增量安装 87015F1671E65D469405FAC8587AC304145F6BC7D45FAA07BEE299F0EFB3F5FB。工具 hearth_models.py、hearth_preview.py、hearth_quests.py，任务表 hearth.json。build/hearth-install.py 针对旧基线一次性安装，含旧法师任务单点迁移，不可重跑。保留实例独有自由魔法类。Forge 75 项通过，未含 FTB、KubeJS 和假人联测。下一次冷启动核对炉体、手摇、锯台、制杖、假人计伤和 40 节点。禁止热重载。
第二阶段按 routes.csv 核对 RootWorks、TreeME 和藤轨。待补消化池误投保护、母体档案、守卫、留影花、FTB 以及多人树仓联测。保留直连叶片，无需外接 AE 设备。三四阶段待续。
二阶段源码进展：RootWorks 消化池已内置九格暂存、十秒撤回、轮转处理与陶釉上限保护。见 build/digest-test.log。尚未同步 PCL。tools/root_bindings.py 输出 root-bindings.csv，候选资源须核对实际注册及获取方式，不能直接作为任务。
二阶段已增加遗骸消化室（消化池菜单长按升级）。详见 digest-check.md、build/star-test.log、RelicChamber.java。尚未安装。下轮继续母株保种匣及真实杂交接口。
母株保种匣 mother_case 已接入 VineCulture、BloomVat、BloomBreed。保留原有繁育成本，直接取用随身匣内已认主母株储魔，非复制。当前改动仅开发树，未安装。见 build/mother-test.log、questbook/dawn/vineway/mother.html。下一步推进生命之树物流入库口、树心封印等。
根须入库口已实现生命之树与藤轨单向接入、样本筛选、余量预检。79项测试通过，后加拆卸返还及藤轨末端渲染，另行编译通过。未安装。说明见 root-port.md。下一轮树心封印与授权，注意 TreeLedger、TreeME 及 fallback Window 均须验证。
二阶段树心封印、树仓队伍档位和迁移已接入，说明 tree-seal.md，预览 ../vineway/tree_seal.png，测试 build/seal-test.log。未安装。下轮继续树下合成、换颚、守卫母巢、留影花，补 FTB 前逐个核对资源。
二阶段换颚绞盘、异变棘刺调和途径与硬软颚动作已接入，说明 jaw-winch.md，预览 ../vineway/jaw_winch.png，测试 build/jaw-test.log。未安装。下轮继续树下合成、守卫母巢、留影花，二阶任务书待接入。
留影花已并入主包 Gradle 源集与发行指纹，保留 tnclens 命名空间。完整 processResources 和 Forge 测试见 build/bloom-test.log，tools/root_pack_check.py 校验通过。未安装，后续增量安装务必包含 tnc/lens/*.class、assets/tnclens、data/tnclens。下轮树下合成和守卫母巢，随后二阶任务书。
树下合成接入 AE2 CraftingTermMenu，个人九格持久化，权限不足使用普通终端，测试 build/desk-test.log，未装。实际满背包返桶、缺料提示和并发待验证，详见 tree-desk.md。二阶剩守卫母巢及任务书。
守卫母巢、荚炮幼芽、荆棘迫击炮初版已接入，见 guard-nest.md 和 ../vineway/guards.html，build/guard-test.log。未安装。三阶再接坚果、陷阱及泄漏怪优先。二阶段 root-bindings.csv 57行均有对应项但仅资源检查，下一步生成二阶段 FTB 并核对真实注册、可达性和配方。
二阶《根脉与生纹》已生成到仓库镜像，保留旧章。57 个规划位及 7 个分支，共 56 个物品检测、8 个手动自查。编辑 rootworks.txt 后运行 python -X utf8 tools/root_quests.py。build/rootquest-test.log 共85项必测通过，含真实注册表检查。尚未装到 PCL。下一步核对旧包与增量安装依赖、客户端显示和生存获取流程。
二阶首版已装入正式PCL，JAR b8cf33a41240f73f9cec93996a894b5a60fad9d0fe652ebbe0f5e592e438c2a8，增量 build/root-build.py 与 build/root-install.py（仅适用旧哈希）。青辉改魔法丝线，三种晶纤底材改封魔瓷板，更新在85项测试后。待冷启动、多人终端和生存实测。下一步三阶牧场与高耗魔应用。
用户明确饰品等全部设计完再统一做。暂不开发回响护腕或新增饰品。三阶段开发中，86 项测试在压机侧口调整前通过，按要求不复测。Blockbench 实际编辑文件 art/dawn-machines/pulse_assembly.bbmodel，工具 pulse_models.py 从总装拆分机身与压头，pulse_preview.py 生成预览。兽息来源由 ArcanaEnergy 传递，ArcanaTechnology 记录凝结校准。首批17个FTB节点由 tools/pasture_quests.py 生成。未安装未推送。后续先做魔膳与压力防线，注意保留本地改动。
用户明确魔膳已做完，暂不改动，饰品延后统一做。压力首版新增 WorkshopPressure、感压花、溢流阀、稳压花坛，Blockbench 源在 art/dawn-machines，tools/pressure_models.py 导出，三阶FTB现20项。build/pressure-compile.log 编译通过，按要求未复测。未安装。下步优先推进60和85压力的防线玩法，尚无自动生成。不要改魔膳与饰品。
魔化荆棘第一版已编译通过，build/briar-compile.log。压力首次过60在共鸣锻压机生成两根附着藤，Blockbench 实际制作 art/dawn-machines/pressure_briar.bbmodel，导出 tools/pressure_models.py。剪刀两次或打火石一次清除，前5秒剪完给异变棘刺；半速，60秒消退，180秒保护。三阶FTB21项。尚未装PCL。下一轮压力85寄生兽，母巢自动应对，优先针对防线设计。魔膳、饰品保持不改。
压力85孢子寄生兽、炮击破壳、守住工坊双路线、铁壳坚果首版已写入，Blockbench实建73/46组件，详见workshop-defense.md。build/nut-compile.log 成功，三阶23任务坐标不重叠。未实机未装未推。后续先完成诱捕猪笼草、穿刺种及母体；暂不动魔膳和饰品。
第三阶段守卫补入猪笼草、种胚、三种种弹和孢膜。Blockbench 六个工程，tools/pressure_models.py 导出。猪笼草使用母巢巡检和踩踏双触发，断开后消化到期仍可取物。三阶31个FTB任务，生成器检查ID、坐标、依赖可达性，build/trap-step.log 编译通过。未复测、未装、未推。母体与心核、命魂莲、掘进蔓、交易和防线扩展仍待完成。饰品魔膳暂缓。
断流种荚 flow_fuse 已完成首版，仅作用于安装它的共鸣锻压机。58%断流，30%以下含30手动复位，普通、兽息与手动输入均拦截，警报解锁配方。Blockbench 16件，build/fuse-check.log 编译通过，任务书32项。未实机未安装未推送。下一步推进合拢树墙与孢冠母体。
第三阶段首轮已装正式 PCL，3364eb90 加本地增量，JAR b96c8e4e0473712ceeabe771615f753776712c0004b144649d1859068971c3eb。build/garden-h.log 编译通过，build/garden-build.py 与 build/garden-install.py 仅用于这次旧签名向新签名过渡，勿重跑。54 个 FTB 节点及底图，见第三阶段试玩清单.md。未重跑游戏测试。未推送。魔膳沿用、饰品延后。下一步第四阶段。

## 第四阶段本地试玩
基线 3364eb90 加本地增量，正式 PCL 安装后 SHA256 为 e6f02fa630dd31f8d68a2c9ede7de171b4f739432f474a0bb20905696f4d6c18。以 realm-preview.html、realm-check.csv 和 om_realm.snbt 为准。49 项规划扩为 62 项。运行 python -X utf8 tools/realm_audit.py <实例目录> 做只读实例核对。Forge 必测 92 项通过。未做正式客户端画面及多人联机验收。

冷启动后先查笼、踏板、吸魔罩、阀轮的朝向与晶纤接头。测试跨界断供时绿洲撤销、双副锚独立供能、太阳不足额拒绝点燃。下界与末地分别点燃，确认第一处点燃不会提前解锁另一处。重进后查永久状态、余量、异界培育与信标安全落点。多人另测他人无法代点火和重复结算。不要对正式存档执行清进度指令。
