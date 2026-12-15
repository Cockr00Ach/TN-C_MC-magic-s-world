# Origin: Miracle

独立 Forge 1.20.1 客户端模块。只接管 TitleScreen，保留 Mojang 账号限制、多人警告、原版世界列表和资源包应用流程。不修改 TN-C 主包、世界或剧情。启动加载由 FancyMenu 3.9.8 与 Drippy Loading Screen 3.1.2 绘制，Forge 最早期 fmlearlywindow 保留原状。OpenLoader 中的 Elemental Awakening 和 TN-C 资源包都保留，运行实例这两包没有需要替换的 Minecraft 标题贴图。禁止用新菜单覆盖其他资源包。

## 构建与安装

在 menuclient 运行，需 JDK 17、Node、Python 3（Pillow、numpy、moderngl）和 OpenGL 3.3。游戏只需要构建后的 JAR 和下面的配置素材。已提交合成的 OGG 与徽记，若重做可用 python chime.py（需 ffmpeg）及 javac -encoding UTF-8 -d build Artwork.java 和 java -cp build Artwork（Windows STXINGKA.TTF）。

```powershell
../gradlew.bat -p . jar
./install.ps1 -GameDir '实际的 PCL 版本目录'
node preview.cjs
```

关闭游戏后安装。脚本按本次要求直接更新，无备份，不碰存档。重启生效。预览为 6 秒开场及 2 秒菜单，模拟版本标签，实际由 Minecraft、ForgeVersion 和 ModList 获取，随运行版本变化。首次显示时点击或按键跳过，Tab 或方向键切换，回车或空格确认。第三行可进入模组列表或资源包。首次播放结束后返回标题不重播。

## 随发行同步

- build/libs/tnc-menu-1.0.0.jar → mods/。由 book.py 以 library.png、cover.png、paper.png 渲染 180 帧 1920×1080 开场。内置 pack.mcmeta、opening.ogg、sounds.json、title.png、elements.png、realm.png、rows.png、glint.png 和对应纹理元数据。原 origin.webp 留作构图参考，不随包安装。浮空城菜单用 1672×941 银发少女背景，叠加星轨标题、地图星尘、瀑布水光、七元素印记和羊皮纸卷轴行楷按钮（Artwork.java 使用 art/scroll.png 生成 rows.png）。印记为装饰，按水火雷风土光暗顺序点亮。不要把构建中间文件、源图和预览 MP4 放进游戏。
- art 下 lake.jpg、forest.jpg、title.png、star16.png、star32.png → config/fancymenu/assets/tnc/。
- config/fancymenu/options.txt 只改窗口标题和两种 Windows 图标。customization/menu.txt 禁用旧 title_screen，备用标题同步为 164×82。存在 PCL/Setup.ini 时仅更新 Logo、LogoCustom 和 PCL/Logo.png（art/star256.png）。drippy_loading_overlay_layout.txt 与 level_loading_screen_layout.txt 使用 2:1 新标题并调整原进度条锚点。select_world_screen_layout.txt 和 join_multiplayer_screen_layout.txt 用湖景，create_world_screen_layout.txt 用雾林。其他配置原样保留。脚本以目标布局原文为基础逐项合并，遇到陌生布局停止。
- 队员 pull 后运行原有的 tools/sync-team-client.ps1 即可安装。它调用 menuclient/sync.ps1 校验并下载独立菜单 JAR，应用本目录的素材和配置。菜单发行独立于主包发行锁。
- 若需恢复原版入口，移出独立 JAR 即回到原版标题。旧 FancyMenu 标题布局仍在原文件中，恢复其 is_enabled 即可重新启用旧标题。

## 验证

本次通过 ForgeGradle reobfJar。Check.java 在已安装 JAR 和 PCL libraries/org/lwjgl 的 lwjgl、lwjgl-stb 3.3.1 及两者 natives-windows 上运行，检查开场帧、资源路径和 37 种布局。完整 PCL 实机还需观察日志 Origin: Miracle opening started、加载结束后的声音/画面、五个点击区和各子菜单返回行为。
