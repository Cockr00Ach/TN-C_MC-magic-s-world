# TN-C 动物客户端

Forge 1.20.1 / 47.4.22，Java 17。独立客户端扩展，检查 38 个 tnc 和 19 个 tncwonders 实体的渲染器。彩虹独角兽、山羊和雪狼使用 TN-C 自带的 GeckoLib 渲染器，保留专用步态、座位和第一人称视角。其余 54 种动物使用本组件的渲染器。保留原实体、存档、服务器逻辑和行为。没有野境模组时跳过它的物种。安装到版本隔离目录 mods 下，保留 TN-C 和野境原包。停用时移走 tncanimals-1.0.0.jar 并重启。

从仓库根目录执行以下命令可使用随源码提供的运行时资源构建。

```powershell
.\gradlew.bat -p animalclient build verifyRigs
```

修改模型后，重新导出相应 Blockbench MCP 网格与动画取样，再使用 Python、NumPy、Pillow 编译。编译器输入为 TN-C-Animals 下的 models 和 work/*.sample，以及同级 TN-C-Mirage/work/sample.json。完整的逐帧测试使用独立的编辑器参考点。

```powershell
python -X utf8 animalclient/compile_rigs.py <TN-C-Animals目录>
.\gradlew.bat -p animalclient build verifyRigs "-Psamples=$PWD/animalclient/build/samples"
```

游戏启动后可在日志搜索 TN-C animated animal renderers active，完整实例应为 57/57。图鉴中的模型按各自画面归一，野境以 Fauna 体长缩放，其他物种以客户端尺寸表匹配体型和坐骑。鱼群保留数量和散开系数，个体分布由新渲染器计算。没有同步专属状态的动物由移动、跳跃或定时动作触发。运行时检查还需覆盖坐骑座位、行走绿洲、群鱼开销、幻影、剪毛、资源重载以及光影兼容性。
