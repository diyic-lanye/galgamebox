> **GalgameBox**（[项目主页](https://github.com/DIYIC-lanye/galgamebox)）是基于 [SIRENA-Core/Tyranor-Next](https://github.com/SIRENA-Core/Tyranor-Next) 修改的非官方分支（基线 beta-1.80 / `4a61328`，GPL-2.0）；保留上游多引擎模拟内核，增强 Windows Galgame 支持与中文乱码修复。相关仓库：[Winlator 分支](https://github.com/DIYIC-lanye/galgamebox-winlator) · [环境包源码](https://github.com/DIYIC-lanye/galgamebox-environment)。安装包见 [Releases](https://github.com/DIYIC-lanye/galgamebox/releases)。许可见 [LICENSE](LICENSE) 与 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

<p align="center">
  <img src="screenshots/index1.png" alt="Tyranor Next" width="900" />
</p>

<p align="center">
  一款安卓原生的多内核模拟器 - 具体功能与兼容边界见 <a href="SPEC.md">SPEC.md</a>。
</p>


<p align="center">
  <img src="https://img.shields.io/badge/QQ%E7%BE%A4-364439133-1EBAFC" alt="QQ群">
  <a href="https://t.me/tyranornext"><img src="https://img.shields.io/badge/%E9%A3%9E%E6%9C%BA%E9%A2%91%E9%81%93-@tyranornext-26A5E4?logo=telegram&logoColor=white" alt="飞机频道"></a>
  <a href="https://github.com/SIRENA-Core/Tyranor-Next/releases"><img src="https://img.shields.io/github/v/release/SIRENA-Core/Tyranor-Next?color=blue" alt="release"></a>
  <a href="https://github.com/SIRENA-Core/Tyranor-Next/blob/main/LICENSE"><img src="https://img.shields.io/github/license/SIRENA-Core/Tyranor-Next?color=blue" alt="license"></a>
</p>


默认主题界面（浅色）
<p align="center">
  <img src="screenshots/index2.png" alt="Tyranor Next" width="900" />
</p>

三种不同风格主题（不包含深浅色模式对比）
<p align="center">
  <img src="screenshots/index3.png" alt="Tyranor Next" width="900" />
</p>

多种个性化设置（部分展示）

应用弹窗与书页二级弹窗使用纵向通栏按钮，取消或关闭位于最下方。

<p align="center">
  <img src="screenshots/index4.png" alt="Tyranor Next" width="900" />
</p>

更多拓展功能（部分展示，第三方插件支持见 [docs/第三方APK运行时模块接入指南.md](docs/第三方APK运行时模块接入指南.md)）
<p align="center">
  <img src="screenshots/index5.png" alt="Tyranor Next" width="900" />
</p>

画面超分（共用画质滤镜链，历史配置截图；原理、接入范围与验证边界见 [画质滤镜说明](docs/graphics-filters.md)）
<p align="center">
  <img src="screenshots/index6.png" alt="Tyranor Next" width="900" />
</p>

## 感谢各位贡献者们！一起成为光吧！

<a href="https://github.com/SIRENA-Core/Tyranor-Next/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=SIRENA-Core/Tyranor-Next" />
</a>

## GalgameBox 相对上游的改动与优势

- **Winlator 外置环境定制**：环境包内置 13 个运行时（Winlator-CN、MAGES/Impacto、Minori、Ren'Py 7.7.1/8.6、AGE、EasyRPG、ShiinaRio、YU-RIS、Godot 3/4、RPG Maker、Ruffle），一键安装缺失组件；Winlator 分支默认 35 FPS 限帧、1080p force-fit，修复触摸落点与 force-fit 聚焦/命中。
- **PC 游戏自动收录与兜底**：未知 Windows 游戏自动收录为 PC 并优先中文补丁 exe；CMVS / BGI / Artemis / Kirikiri 可在设置中开启 Winlator 兜底；新一代 Kirikiri（`.xp3.sig`）自动走 Winlator。
- **文字乱码通解**：自动识别中/英/日/韩文本环境并匹配 Winlator locale 与内置引擎编码；单游戏「文字乱码修复」窗口可覆盖语言、编码、字体并显示生效配置与冲突；软件内「乱码原因与修复表」列出 8 类常见乱码与处理方法；Winlator 下 BGI 汉化补丁钩子失效可用「兼容启动器」（`gb_launcher.exe` + `shim.dll`）解决，不改原文件、可随时卸载。
- **Kirikiri 原生兼容**：修复游戏 `fonts/` 目录字体枚举导致的 `Not supported media type ""`；补齐缺失 `krkrsteam.dll` 时的 Steam 桩；Kirikiri 可切换 Winlator 强制兜底。
- **天玑 / Mali 优化**：抽屉景深改用颜色矩阵修复 Mali GPU 上条目变黑；内置帧循环与 Kirikiri 默认 35 FPS 上限。
- **诊断与启动体验**：启动失败原因分类与解决方法、异常退出报告、单游戏切换引擎、环境依赖检查与诊断日志导出。

## 支持范围

### 引擎与游戏类型

| 游戏类型                 | 典型识别特征                                                              | 运行环境                         |
| -------------------- | ------------------------------------------------------------------- | ---------------------------- |
| Kirikiri / Kirikiri2 | `.xp3`、`startup.tjs`                                                | Kirikiroid2 / krkrsdl3 原生运行时 |
| Kirikiri (Winlator) | 同时存在 `.xp3.sig` 与根目录 exe | 外置 Winlator（winlator-cn）；启动文件优先 ASCII 文件名的 exe（不保证识别原版，降低误选包装的概率），XRING O1 默认带 Vortek+Zink + WineD3D |
| Unity | 根目录 `UnityPlayer.dll` + 可启动 exe，并有 `GameAssembly.dll` 或根目录 `*_Data` | 外置 Winlator（winlator-cn）；XRING O1 默认带 Vortek+Zink + DXVK |
| ONScripter           | `nscript.dat`、`.nsa`                                                | ONScripter 原生运行时             |
| Artemis              | `system.ini`、`.pfs`                                                 | Artemis 原生运行时                |
| SiglusEngine         | `Gameexe.dat`/`Gameexe.ini`、`Scene.pck`（根或 `Data/`）                | Siglus 原生运行时（siglus_rs）      |
| RealLive             | 有效的 `SEEN.TXT`（检查全部 10,000 个目录项），或 `Gameexe.ini` + 非空 `SEEN####.TXT` | 内置视觉小说运行时（game_launcher）  |
| AVG32                | `Gameexe.ini` + `SEEN.TXT`（`PACL`）或 `SEEN###.TXT`（`TPC32`）          | 内置视觉小说运行时（game_launcher）  |
| UK2（PC-98）          | `UK2.CFG`、`*.MES`（`<< UK2 TEXT Ver1.00 >>` 头）                       | 内置视觉小说运行时（game_launcher）  |
| FVP                  | `*.hcb`/`*.bch` 脚本、`graph.bin`/`voice.bin` 等资源包                   | 内置 FVP 原生运行时（rfvp）          |
| CMVS                 | `data/pack/script.cpz` + `start.ps3/ps2/pss`，可在单游戏引擎设置指定启动配置 | 内置 CMVS 原生运行时（cmvs-rs，支持游戏内存档备注输入） |
| System35             | `*.ALD`（`SA.ALD` 等；根目录或 `GAMEDATA/`）、`System39.ain`/`System39.ini`/`*.wai`/`*.bgi`/`*.alk` | 内置 System3.x 运行时（xsystem35） |
| System4              | `System40.ini` 或 `AliceStart.ini`（根目录；`*.ain` 为辅助特征）                    | 内置 System4 运行时（xsystem4）      |
| SystemNNN            | 游戏目录下的 `spt/sys.spt`（不区分大小写）                            | 内置 [SystemNNN-Emberfall 0.8.1](https://github.com/PorisRora/SystemNNN-Emberfall)（ARM64） |
| Ethornell / BGI      | 根目录的 `system.arc` 或 `system.<语言>.arc` 含 BGI 启动脚本 `ipl._bp` | 内置 Ethornell / BGI 运行时（`libethornell.so`） |
| SoftPAL              | `data/archive.dat`；根 `archive.dat`/`Script.src`；根 `data.pac`/`csv.pac` + 根 `koikake.exe`、根 `PAL.dll` 或根下 `dll/Pal.dll`；`File/Text/Mem/Point.dat` 至少三类。已有引擎的判据优先 | 内置 sena-rs 运行时（`libsena.so`，实验接入，支持游玩时长，连续两次返回退出） |
| YU-RIS               | `yscfg.dat`、`pac/*.ypf`、`YS*.DLL`、`.ymv`                          | 外置宿主 APK（[Tyranor-Next-YU-RIS](https://github.com/SIRENA-Core/Tyranor-Next-YU-RIS)，0.2.0 起支持强制字体/兼容模式；字体保存共享存储原始路径） |
| CatSystem2           | `config/startup.xml`、`*.int`、`*.cst`、`*.hg3`、`*.kcs` 等组合         | 外置 Winlator（winlator-cn）        |
| PC（手动添加/未知 Windows） | 游戏页顶栏「添加 PC 游戏」选择目录并指定启动 exe；或扫描未命中已知引擎但根目录有主 exe + 至少 64 MB 根文件、含文件的根 `obb` 目录或 `onscripter-ru.exe` 时自动收录为 PC，先避开 `启动游戏.exe`/`开始游戏.exe`/`Launcher.exe` 等壳，再优先 `*_chs`/`*_cn`/`*_zh` 主程序；Leaf PAK（`INSTALL.INF` + ≥2 个根 `.pak`）或 Silky's PLUS（`FileInfo.xml` + `Script.arc`）在未显式覆盖时默认 XRING Vortek+Zink + WineD3D；HuneX 超大根 `Witch.gdb` 启动前自动改名备份 | 外置 Winlator（winlator-cn）        |
| TyranoBuilder        | `index.html`、`tyrano/`                                              | 内置 Tyrano Web 运行环境           |
| EasyRPG              | RPG Maker 2000／2003 的 `RPG_RT.ldb` + `RPG_RT.lmt`，或 EasyRPG 格式的 `Easy_RT.edb` + `Easy_RT.emt`（同一根目录，文件名不区分大小写） | 外置 [EasyRPG 宿主 APK](https://github.com/SIRENA-Core/Tyranor-Next-EasyRPG/releases)（从引擎页下载） |
| RPG Maker XP         | `.rgssad`、`Game.ini` + `Data/*.rxdata`                              | 外置 RPGM APK 模块               |
| RPG Maker VX         | `.rgss2a`、`Game.ini` + `Data/*.rvdata`                              | 外置 RPGM APK 模块               |
| RPG Maker VX Ace     | `.rgss3a`、`Game.ini` + `Data/*.rvdata2`                             | 外置 RPGM APK 模块               |
| mkxp-z               | 用户选择/内部别名 `internal.mkxp-z`                                         | 外置 RPGM APK 模块               |
| RPG Maker MV         | `www/`、`js/rpg_core.js`                                             | 内置 Web 运行环境（Tyranor-2.3.4 / TynMV-0.1 / TynMV-0.2） |
| RPG Maker MZ         | `www/`、`js/rmmz_core.js`                                            | 内置 Web 运行环境（Tyranor-2.3.4 / TynMZ-0.2） |
| VN                   | `globalData.vndata`                                                 | 内置 Web 运行环境                  |
| WebOther             | 通用 `index.html` 网页游戏                                                | 内置 Web 运行环境                  |
| Ren'Py               | `.rpa`、`game/script.rpy`、`game/options.rpy`、`renpy/` + `.rpy/.rpyc` | 外置 RenPy APK 模块（8.5.0 / 8.5.3 / 7.7.1；8.5.0 与 8.5.3 同包名，按所选版本下载安装），或 [Ren'Py 8.6 运行时 APK](https://github.com/t-satoru-Studio/renpy-android-runtime/releases/latest)（自动模式在游戏为 8.6 及以上时选用） |
| Ruffle / Flash       | 顶层 `.swf`；根 `index.html/index.htm` + 唯一 SWF 的叶子目录                   | 外置 Ruffle APK 模块              |
| Godot 3 / 4          | 共享存储中每个游戏目录放一个小写 `.pck` 游戏包，按文件头区分大版本 | 外置 APK 引擎模块（[Godot 3](https://github.com/Weiss-UltimateSavior/RinneMobile/releases/download/test/Godot3-Plugin-1.00.60.apk) / [Godot 4](https://github.com/Weiss-UltimateSavior/RinneMobile/releases/download/test/Godot4-Plugin-1.01.00.apk)），也可从引擎页「主机」分类获取 |
| MAGES.（impacto）    | 按精确大小写识别 profile，规则优先取自已安装的宿主：上游 profile 看根目录条目（如 `mo6tw` 的 `SYSTEM.CPK`、`SCRIPT.cls`），Windows／Steam 版《秋之回忆6》看根目录 `game.exe` 与 `data/` 里的 `script.cpk`、`mes00.cpk`，Steam 版 STEINS;GATE 看 `Game.exe` 与 `USRDIR/` 里的 `script.mpk`、`system.mpk`；像 MAGES. 但没有 profile 的目录列为「暂不支持」，可尝试运行 | 外置 [Impacto 宿主 APK](https://github.com/SIRENA-Core/Tyranor-Next-MAGES/releases)（引擎页点击跳转下载；Windows／Steam 版需宿主 0.2.0、STEINS;GATE 需 0.3.0 及以上） |
| ShiinaRio            | 根目录同时有 `RIO.INI` 和 WARC 1.0–1.7 的 `.war` 封包（文件名不区分大小写） | 外置 [ShiinaRio 宿主 APK](https://github.com/SIRENA-Core/Tyranor-Next-ShiinaRio/releases)（Android 11+、宿主 0.1.1+，从引擎页下载） |
| AGE                  | 根目录存在 `S4IC` 头的 `SYS4INI.BIN`（排除 `XSYS4`）；匹配宿主 `tyn/profiles.json`（回退内置 13 作品）或同目录含 `.alf` 封包 | 外置 [OpenMaidEngine 宿主 APK](https://github.com/SIRENA-Core/Tyranor-Next-AGE/releases)（从引擎页下载与检查更新） |
| Minori               | 根目录存在 `scr.paz` 与至少 2 个伴生核心 `.paz`（`bg/sys/bgm/voice/se/mov/st.paz`，忽略大小写），且全部通过 PAZ（v1+ 36 字节 / v0 4 字节）XOR 与 8 字节对齐头部校验 | 外置 [Minori 宿主 APK](https://github.com/SIRENA-Core/Tyranor-Next-Minori/releases)（Android 11+，需宿主 `versionCode` ≥ 2，语言以外的设置需 ≥ 3；不按作品限制启动，能否运行由宿主判定；有汉化默认进中文版；全局与单游戏引擎设置可调语言、速度、音量等，见[启动协议](docs/Minori宿主启动协议.md)） |
| PSP                  | `.pbp`、`.cso`、`.iso`、`.chd`                                         | 外置 PPSSPP 模拟器                 |
| Nintendo Switch      | `.nsp`、`.xci`、`.nca`、`.nro`                                         | 外置 Eden 模拟器                   |

### 平台与文件要求

- Android 8.0（API 26）及以上。
- 当前原生引擎库仅提供 `arm64-v8a`，设备需为 64 位 ARM 架构。
- 游戏目录需位于 Android 可访问的本地存储，并通过系统文件选择器（SAF）授权。需要直接读取共享存储的引擎会在权限不足时引导授权：Android 8–10 使用系统的应用存储权限，Android 11 及以上使用「所有文件访问」。Android 10 的「下载」入口可通过 MediaStore 解析已索引的本地游戏目录。
- 实际兼容性取决于游戏使用的引擎版本、封包/加密方式和脚本特性；特殊修改版可能需要调整引擎设置或补丁。
- Artemis 官方内核遇到黑屏、提示缺少 brandlogo 或没有标题画面时，可在单游戏设置里执行「引擎设置 → 添加基础补丁」；补丁会解出启动脚本和 `pc/` 下的常见图片（png/jpg/jpeg/bmp/webp），并保留已有的松散脚本与图片。也可以把该游戏的自动补丁设为自动，启动时自动补齐；旧版补丁目录升级后会再自动补一次。
- CMVS / Ethornell (BGI) / Artemis 若原生宿主启动失败，可在 Winlator 全局引擎设置中开启对应的 Winlator 强制兜底；默认关闭；XRING O1 上 CMVS 默认开启，其他设备默认关闭。开启后直接由 Winlator 启动，不先尝试原生宿主；未安装 Winlator 时自动保留原生宿主。BGI 中文补丁包会按根 exe 名或 ENIGMA 标记自动识别并兜底；BGI 开关的作用是强制所有 BGI（含日文原版）走 Winlator。兜底解析使用 Winlator 全局设置（带外置模块的引擎也不会跳过），不使用逐游戏 Winlator 覆盖；XRING O1 上 CMVS/Artemis 兜底默认 Vortek+Zink + DXVK。兜底会优先选择中文 exe（CMVS 的 `cmvs32_CHS.exe`，BGI 的 `chs` / `cn` / `zh` 后缀），Artemis 默认使用 `ja_JP.UTF-8`；兜底会话的存档由 Winlator 容器管理，App 的存档管理与 WebDAV 不同步该容器内存档。
- 内置宿主 FVP、Siglus、Ethornell / BGI、Sena / SoftPAL 与 Framebuffer（RealLive / AVG32 / UK2）的帧循环按平均约 35 FPS 上限节流；KiriKiri（仅 Kirikiroid2 内核）默认 FPS 限制为 35，可选 60 / 45 / 30 / 15；EasyRPG 与 YU-RIS 默认帧率上限也设为 35，但仍可调高。其他内置宿主（ONS、XSystem35 / 4、SystemNNN、Tyrano / RPG Maker 网页宿主、Artemis、CMVS）、全部外置模块、模拟器与 Winlator 路径不在本上限内，需由各自宿主/运行库继续实现。

- 文字乱码：游戏详情 →「文字修复」可为单个游戏设置 Winlator 语言和引擎编码；「文字乱码修复」窗口内与设置页「文字乱码修复指引」提供「乱码原因与修复表」。若汉化补丁在电脑正常、Winlator 下菜单变英文或正文仍是日文/乱码，可在同一窗口安装「兼容启动器」：只新增启动器与注入文件，不改动游戏原文件和存档，可随时卸载还原；安装后需要重新启动游戏。

### 诊断日志

在「工具 → 日志诊断工具」可查看近期应用错误、内置引擎故障和可用的崩溃记录。列表支持按来源、级别和时间筛选，启动诊断 ID 可串联同一次启动的记录。日志仅保存在本机，最多保留 7 天，应用私有诊断文件总上限为 32 MiB。可手动导出脱敏 ZIP 或清空记录；并发轮转导致列表无法完整读取时可重试，不会将读取失败显示为空记录。诊断不包含全量原生日志，外置播放器的运行期错误仍需由对应应用提供。启动失败弹窗会显示原因、诊断信息和解决方法；在游戏详情页启动失败时可重试、切换引擎或查看诊断日志。内置引擎异常退出后返回应用会给出报告（Android 11+），Winlator/DroidDeck 等外部兼容层的退出原因不可读取。 [诊断范围](SPEC.md#诊断日志)

## 参与贡献

欢迎参与项目开发与维护！

在提交 Pull Request 前，请先阅读务必阅读遵守 [贡献指南](./CONTRIBUTING.md)。
如果不符合贡献指南的要求，可能会被拒绝合并。
代码务必符合项目整体风格，避免引入新的问题。
提交前请务必使用项目内AGENTS.md文件内的审核方式进行提交前审核。
如果代码一眼丁真，一定拒绝合并。

## 技术架构

设置中的「关于应用」和「应用设置」在主界面窗口内打开，沿用统一的二级页转场。
如果同窗口二级页打开或转场期间检查到更新，更新弹窗会等主界面恢复可操作后再显示。
二级页返回动画停稳前，连按返回只会关闭当前二级页。

开发与维护文档：[仓库规范](AGENTS.md) · [架构说明](ARCHITECTURE.md) · [功能规格与验收清单](SPEC.md) · [领域术语](CONTEXT.md) · [变更记录](CHANGELOG.md)。专题方案与 `.archify/` 图表保留其生成时的上下文；当前实现以源码及上述架构/规格说明为准。


## 可视化文档

`.archify/` 下随仓库提供一组基于当前代码生成、经自动化校验（schema 校验 + 真实浏览器渲染检查）的交互式图表：均为自包含 HTML，浏览器直接打开即可缩放、检索/聚焦节点、切换深浅主题并导出图片；每个目录内同时保留可编辑的 `candidate.json` 源数据与校验回执，可配合 archify skill 重新渲染。

| 图表 | 类型 | 覆盖内容 |
| --- | --- | --- |
| [系统总览](.archify/架构图-系统总览-20261006-022735/architecture-overview.html) | 架构图 | 三层架构、主进程 / 引擎进程族边界、外置模块与模拟器、在线服务集成 |
| [引擎运行时与原生插件体系](.archify/架构图-引擎运行时-20261006-022735/architecture-engine-runtime.html) | 架构图 | 插件供给链、宿主与 JNI 桥接、预编译运行库、Rust XP3 与 Web 壳 |
| [应用功能地图](.archify/功能图-应用功能地图-20261006-022735/architecture-feature-map.html) | 功能图 | 六大功能域 × 18 项能力及对应实现组件 |
| [游戏扫描与入库流程](.archify/流程图-游戏扫描入库-20261006-022735/workflow-scan-import.html) | 流程图 | SAF 授权、目录遍历、引擎识别优先链、差量合并与 Room 落库 |
| [游戏启动编排流程](.archify/流程图-游戏启动编排-20261006-022735/workflow-launch-orchestration.html) | 流程图 | 四级分流（安卓 / 模拟器 / 外置模块 / 内置引擎）与启动前确认 |
| [KiriKiri 启动请求时序](.archify/时序图-KiriKiri启动-20261006-022735/sequence-kirikiri-launch.html) | 时序图 | 插件保障 → SAF 镜像 → Intent → JNI 桥接 → TVP 就绪全链路 |
| [游戏库数据与封面管线](.archify/数据流图-游戏库与封面-20261006-022735/dataflow-library-covers.html) | 数据流图 | 采集、识别、Room 权威存储、prefs 镜像、封面缓存与消费方 |
| [RPG Maker MV/MZ 存档生命周期](.archify/生命周期图-存档互通-20261006-022735/lifecycle-save-interop.html) | 生命周期图 | 互通同步、格式转化、延迟回前台与中止等状态 |

## 构建

本地打包 APK 或运行 App lint 前，按 [Siglus 运行库说明](engine/patches/siglus/README.md) 准备运行库产物。Android CI 与 Beta 发版在构建时从上游 `main` 编译 Siglus 运行库。

```bash
# 编译 Debug APK
./gradlew assembleDebug --no-daemon
```

产物位于 `app/build/outputs/apk/debug/`。应用层和引擎层均使用 Android SDK 平台 `android-37.2`。

CI 使用 JDK 17。Gradle Wrapper 9.9.3 与 AGP 9.5.3 使用 Build Tools 37.0.0，JNI 桥使用 NDK 30.0.16248370 与 CMake 4.1.2。Windows 使用 `./gradlew.bat`。JVM 回归运行 `./gradlew testDebugUnitTest --no-daemon`。SDK 安装与锁定 NDK r28 的流程见[构建配置](docs/standards/build-and-release.md#android-sdk-与原生工具链)，设备验收边界见 [AGENTS.md](AGENTS.md#构建)。其余随包运行库使用仓库内的预编译文件。

## 目录结构

```
app/
├── src/main/java/com/tyranor/next/
│   ├── core/      功能抽象层：扫描、启动、引擎模块、封面、游玩状态、存档、补丁、拆封包、配置、授权、网络（各域共享 HTTP 层）、更新
│   ├── ui/        界面 UI 交互层：主界面、游戏页、设置页、弹窗、公共组件
│   └── theme/     Compose / Miuix 主题、色调、深浅色适配
├── src/main/assets/rtp/    App 自有 RTP 资源
├── src/main/nativeplugins/ 插件 manifest 与 app-only 插件源头
├── build/generated/assets/ 构建生成的 engine/ 共享脚本与 nativeplugins/ 插件资产（.zip.xz）
├── schemas/                Room schema（随代码提交）
└── src/{test,androidTest,releaseProbe}/ JVM、设备与 release probe 测试

engine/
├── src/main/java/          底层引擎宿主、桥接代码与运行时入口
├── src/main/cpp/           本地编译的 Native/JNI 与图形桥
├── src/main/assets/        底层引擎资源与共享引擎脚本源头
├── src/main/nativeplugins/ 共享 Native 插件 so 源头
├── src/main/jniLibs/       预编译原生运行库（arm64-v8a）
├── src/test/              JVM 回归与 Node Web 桥 harness
└── rust/                   XP3 解封包 Rust 源码（xp3 解析与 KSD mode-2 隐性解码；许可证见 LICENSE.usefulunpack）

buildSrc/、tools/、.github/workflows/  构建校验、工具与 CI
docs/、.archify/                     专题方案、审查记录与可视化
```

## 许可证

本项目基于 **GNU General Public License v2.0** 发布（GPL-2.0-only），详见 [LICENSE](LICENSE)。

`engine/` 引擎运行时基于 Tyranor 模拟器逆向重写，上游涉及 Kirikiroid2 / ONScripter 等 GPL-2.0 项目，因此整个项目以 GPL-2.0 分发；衍生作品须遵循 GPL-2.0 条款，并随发行物提供完整源码。Miuix 等第三方依赖按各自许可证引入；代码/资产级第三方声明汇总见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

| 运行库 | 上游 | 许可证 | 溯源与许可文本 |
| --- | --- | --- | --- |
| Siglus / RealLive / AVG32 / UK2 | [siglus_rs](https://github.com/xmoezzz/siglus_rs) | MPL-2.0 | [CI 构建来源与校验](engine/patches/siglus/README.md)、[许可文本](engine/src/main/assets/siglus-stage-size/LICENSE.MPL-2.0.txt) |
| FVP | [rfvp](https://github.com/xmoezzz/rfvp) | MPL-2.0 | [`1f0c279` 构建来源与校验值](engine/src/main/assets/licenses/fvp/upstream-source.txt)、[许可文本](engine/src/main/assets/licenses/fvp/MPL-2.0.txt) |
| Ethornell / BGI | [ethornell-rs](https://github.com/xmoezzz/ethornell-rs) | MPL-2.0 | [源码来源及许可](engine/src/main/assets/licenses/ethornell/upstream-source.txt)、[本地补丁](tools/ethornell/patches/README.md) |
| SoftPAL | [sena-rs](https://github.com/Weiss-UltimateSavior/sena-rs) | MPL-2.0 | [构建来源与校验值](engine/src/main/jniLibs/arm64-v8a/libsena.provenance.json)、[本地补丁](tools/sena/patches/0001-audio-master-mute.patch) |
| CMVS | [cmvs-rs](https://github.com/Weiss-UltimateSavior/cmvs-rs) | MIT OR Apache-2.0 | `tools/cmvs/` |
| SystemNNN | [SystemNNN-Emberfall](https://github.com/PorisRora/SystemNNN-Emberfall)（原版 SystemNNN 由 tinyan 开发） | GPL-2.0-only | [对应源码及构建记录](engine/src/main/assets/licenses/systemnnn/ffmpeg-source.txt)、[归属与许可](engine/src/main/assets/licenses/systemnnn/upstream-source.txt) |
| System35 | [xsystem35-sdl2](https://github.com/kichikuou/xsystem35-sdl2) | GPL-2.0-or-later | `engine/xsystem35/BUILD.md`、`engine/xsystem35/licenses/` |
| System4 | [xsystem4](https://github.com/nunuhara/xsystem4) / [libsys4](https://github.com/nunuhara/libsys4) | GPL-2.0-or-later | `engine/xsystem4/BUILD.md`、`engine/xsystem4/licenses/` |
| Anime4K 着色器 | [bloc97/Anime4K](https://github.com/bloc97/Anime4K) | MIT | `engine/src/main/assets/anime4k/` |
| VN-SR C08 / C12 / C16 | [AAAA1111-Lab/VN-SR](https://github.com/AAAA1111-Lab/VN-SR) | MIT | [VN-SR滤镜集](docs/vnsr-filters.md) |

System35 / System4 的源码取自对应 fork（固定 commit），构建剧本、补丁记录与静态依赖（SDL2、freetype、libwebp、libsndfile 等）的完整许可证文本见上述 BUILD.md 与 `licenses/` 目录。

System4 运行时包含 libjpeg-turbo；依 IJG 许可要求，随分发文档声明：**This software is based in part on the work of the Independent JPEG Group.**（原文见 `engine/xsystem4/licenses/README.ijg`，许可说明见 `engine/xsystem4/licenses/libjpeg-turbo-LICENSE.md`）

## 致谢
- [Kirikiroid2](https://github.com/zeas2/Kirikiroid2): Kirikiroid2引擎
- **Tyranor 模拟器**：本项目引擎运行时与核心架构的逆向重写基础
- [Artemis-Compat](https://github.com/Weiss-UltimateSavior/artemis-compat)：自研兼容内核
- [siglus_rs](https://github.com/xmoezzz/siglus_rs)（MPL-2.0）：SiglusEngine / RealLive / AVG32 / UK2 的 Rust 重写与多平台移植，四个引擎的运行时
- [rfvp](https://github.com/xmoezzz/rfvp)（MPL-2.0）：FVP 引擎的 Rust 重写与多平台移植，FVP 运行时
- [sena-rs](https://github.com/Weiss-UltimateSavior/sena-rs)（MPL-2.0）：SoftPAL 引擎的 Rust 重实现与 Android 移植，SoftPAL 运行时；内嵌 MS PGothic 字体来源自上游（版权归 RICOH / RYOBI IMAGIX），随运行库按上游产物现状再分发
- [xsystem35-sdl2](https://github.com/kichikuou/xsystem35-sdl2)（GPL-2.0-or-later）：AliceSoft System 3.x 引擎的开源重实现（SDL2 移植），System35 运行时；依赖 [SDL2](https://github.com/libsdl-org/SDL) / [SDL2_mixer](https://github.com/libsdl-org/SDL_mixer)（zlib）、[freetype](https://freetype.org/)（FTL/GPLv2）、[libwebp](https://chromium.googlesource.com/webm/libwebp)（BSD-3-Clause）
- [xsystem4](https://github.com/nunuhara/xsystem4) 与 [libsys4](https://github.com/nunuhara/libsys4)（GPL-2.0-or-later）：AliceSoft System 4 引擎的开源重实现及其底层库，System4 运行时；Android 构建参考 [xsystem4-android](https://github.com/kichikuou/xsystem4-android)（kichikuou），仅作事实参考。依赖 [libsndfile](https://github.com/kichikuou/libsndfile)（LGPL-2.1-or-later，`xsystem4` 分支）等，见「许可证」
- **RinneMobile**：游戏扫描识别/SAF路径映射逻辑/独立存档映射/krkrsdl3 等多个功能的参考与实现
- [Miuix](https://github.com/compose-miuix-ui/miuix)：设置界面组件库
- [Anime4K](https://github.com/bloc97/Anime4K):（bloc97，MIT）：KRKR 游戏画面实时超分（线条重建 CNN 着色器）
- [OnscripterYuri](https://github.com/YuriSizuku/OnscripterYuri): ONS引擎
- [UsefulUnpack](https://github.com/znso4pa/usefulunpack)（znso4pa，MIT）：XP3 / KSD 解封包 Rust 实现（`engine/rust` 的 `lib.rs` / `common.rs` / `ksd.rs` 来源，许可证见 `engine/rust/LICENSE.usefulunpack`）
- [corescript](https://github.com/rpgtkoolmv/corescript)（MIT）：RPG Maker MV引擎(TynMV-0.1)参考实现
- [@安音](https://www.pixiv.net/users/8182248) 感谢为本项目绘画的logo娘！
