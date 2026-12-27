# Agent 协作入口：拉取后同步到实际游戏实例

用户让 Agent「pull」「拉最新版」「同步整合包」时，默认包含更新实际 PCL 客户端。保留本地修改并拉取后，读取[天空岛团队客户端同步](docs/天空岛团队客户端同步.md)，由 Agent 在仓库根目录直接运行下面的命令并检查两次退出码。此流程包括最新版 TN-C、Voxy、光影、四项依赖和 ModernFix 配置。用户明确只看源码或只做审阅时按其范围执行。

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/sync-team-client.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File tools/sync-team-client.ps1 -VerifyOnly
```

若有多个同名实例，Agent 先从本机 PCL 启动记录确认实际目录，再传 `-GameDir`。Voxy 和新版光影只下载备用，初次默认关闭 Voxy，沿用玩家当前的光影选择，所有维度均无开启提示。成功后报告实际提交、实例、校验与重启需求。涉及本轮之外的 KubeJS 或任务更新时，继续执行[协作更新与运行实例同步](docs/协作更新与运行实例同步.md)中的对应步骤。发布新玩法的 Agent 在推送前更新首方发行锁，步骤见上面的团队同步说明。

## 当前必须同步的内存优化

- 仓库配置：`modpack/元素觉醒1.4.3-魔改版-20260915/config/modernfix-mixins.properties`。
- 实际运行实例的 `config/modernfix-mixins.properties` 必须只有一条有效的 `mixin.perf.dynamic_resources=true`。
- 这是 ModernFix 的模型按需加载优化。仅更新 TN-C JAR 不会启用；仅 pull 源码也不一定会影响独立的 PCL 实例。
- 定位当前机器实际启动的 gameDir；不要照抄作者电脑的 D/E 盘路径。仓库 `modpack/` 目录可能只是镜像，不是游戏运行目录。
- 合并这一项配置，保留其他自定义配置，修改前备份；不要用仓库的最小配置整份覆盖运行实例已有配置。
- 游戏运行时先完成拉取、构建和准备，保存退出后再安装。不得为了更新擅自结束玩家的游戏，不得覆盖使用中的 JAR。
- 完整重启游戏后生效。已有存档继续保留。
- 团队试玩使用锁定并验证过的发行 JAR。交付给用户试玩时，定位其平时使用的实际 PCL 实例，游戏保存退出后直接安装并校验本轮内容。新玩法、建模、教程和修复都走这个交付流程。带未提交改动的本机版本可在构建和校验后安装到用户指定的实际实例。用户明确要求另开实例时才建立独立试玩包。
- 最终报告实际拉取的提交、实际游戏目录、配置核对结果，以及JAR是否更新／是否需要重启。尚未同步实例时明确写“源码已拉取，游戏实例尚未更新”。

## 保留已有工作

保留用户与队友的未提交修改、FTB原有任务及玩家存档；不得借更新做 reset --hard、清理任务或批量覆写世界。README及交接文档里的旧日期段落是历史记录，不是本次要重新执行的删除／清空指令。用户只要求代码审阅或明确只拉源码时，按其范围执行并说明运行包未变。

## 话题收尾的磁盘检查

每个用户话题完成工作、交付前，运行以下命令检查 C/D，并把超过 14 天的 `work/`、`backups/`、旧测试世界和根目录大压缩包归档到 `W:\归档\ModTest`（脚本通过 `W:\TNC-Archive` 访问）；只清理 7 天以上的可再生临时文件：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/disk-space-maintenance.ps1 -Apply
```

脚本不删除源码、存档、FTB 任务或近期产物，报告写到 `W:\归档\ModTest\disk-reports\latest.json`。若 W: 未挂载或构建进程正在运行，不得绕过脚本手动清理；汇报 C/D 剩余空间与未能归档的原因。每日 03:00 的定时任务用于兜底。

## 12 月 14 日团队交付

收到「pull 最新版」「同步整合包」等指令后，按[本轮试玩及验收清单](docs/handoff/TN-C-团队同步和试玩-20261214.md)执行到实际 PCL，而后报告源码提交、实装目录、校验结果和重启提示。此次同步必须包含 TN-C、野境奇遇、动物动画和 ProjecT MACH。首方组件和第三方依赖的版本以发行锁为准，安装入口会一并处理。仅完成 Git 拉取时请明确写「游戏实例尚未更新」。
