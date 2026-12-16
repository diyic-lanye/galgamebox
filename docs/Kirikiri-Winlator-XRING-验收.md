# Kirikiri (Winlator) 与 XRING O1 适配：设备验收记录

- 日期：2026-12-16
- 目的：验证 `.xp3.sig` 新一代 Kirikiri 打包的 `KIRIKIRI_WINLATOR` 识别、Winlator 启动、文件选择与 XRING O1 设备默认。

## 设备与运行库

- 设备：小米平板 7S Pro 12.5（`25053RP5CC`，代号 `violin`）
- SoC：玄戒 XRING O1；`ro.soc.manufacturer=XRing`、`ro.soc.model=O1`、`ro.board.platform=O1_asic`
- 系统：Android 15（API 35）；fingerprint `Xiaomi/violin/violin:15/AP3A.240905.015.A2/OS2.0.203.0.VOTCNXM:user/release-keys`
- Winlator：`com.winlator` 11.3.cn.01（versionCode 3401；项目内 `galgamebox-winlator-20261215-191549.apk` 构建）
- Tyranor Next 测试包：`com.tyranor.next.krwinlatortest`，1.80（versionCode 1080000），debug；由本仓库 `:app:assembleDebug` 构建并安装。最终 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`，大小 149,651,847 B，SHA-256 `E234D724DF1A050EEDBA6BB86A2D9BA579990171DFCE860139AC4FDDD7044345`；构建留档在项目根 `builds/tyranor-next-krwinlator-1.80-test.apk`。
- 测试目录：`/sdcard/galgame`（测试副本）；D: 原目录只读，未修改。

## 设备步骤与结果

1. 新包首次启动、跳过引导，通过系统文件夹选择器把 `/sdcard/galgame` 加为扫描根并授予访问。
2. 扫描完成后搜索 `CafeStella` 与 `TenshiReboot`；两者卡片引擎均显示 **Kirikiri (Winlator)**。
3. `CafeStella`：游戏详情中启动文件保持「自动」；点「启动游戏」→ Winlator → 先出现启动 splash，随后到日文标题「喫茶ステラと死神の蝶」。标题画面截图：
   - `../../../reports/shots/krwinlator_cafestella_launch2.png`（splash，视觉模型读到「M2 CheeseWare」）
   - `../../../reports/shots/krwinlator_cafestella_launch3.png`（标题与菜单）
4. `TenshiReboot`：同路由启动 → 进入中文正文；视觉/OCR 读到「天音」和对白「你看，那边可没有卖什么高露出度的服装吧？」。截图：
   - `../../../reports/shots/krwinlator_tenshi_launch2.png`
5. 观察到 Winlator 首次由 App 拉起时的系统提示「Tyranor Next 想要打开 Winlator CN」，选择「始终允许」后正常启动。
6. 完成评审修正后重新构建并覆盖安装最终 APK，再次从 App 启动 `CafeStella`，仍到达标题画面（最终构建截图 `../../../reports/shots/final_cafestella_title.png`）；最终改动把设备默认从启动处移到设置解析器，新增默认值与模式优先级由 `EngineSettingsResolverWinlatorTest` 覆盖。

本轮设备测试使用测试副本（目录名 `CafeStella`、`TenshiReboot`），真实 D: 的中文目录名由单元测试覆盖：
- `YurisLaunchFilesTest` 覆盖「文件夹名是中文、目录内有中文包装 exe 与 ASCII 主程序」时优先 ASCII 文件名 exe；
- 覆盖 BootStrap/BootMenu 这类 ASCII 辅助启动器排在中文主程序之后；识别规则仍只是启发式，用户可在启动文件弹窗中手动选择。
- 新一轮测试包的旧库中，旧测试包 `com.tyranor.next.galgameboxtest` 的既有扫描记录需重新扫描才会从 `KIRIKIRI` 变成 `KIRIKIRI_WINLATOR`。

## 自动化验证

- 新增/更新的 JVM 回归：`EngineScannerKirikiriWinlatorTest`、`XringOptimizationTest`、`EngineSettingsResolverWinlatorTest`、`YurisLaunchFilesTest`、`ExternalEmulatorRegistryTest`、`GraphicsSettingsCodecTest`、`EngineTypeAbbrTest`、`YurisSettingsKindTest`、`GameCardItemKeyTest`。
- `tools/check-hardcoded-ui-strings.py`：通过。
- 最终修订后的定向回归与 `:app:assembleDebug` 通过；此前在本机 Windows 上执行的完整 `:app:testDebugUnitTest` 仍有既有的 26 项环境失败，集中在 Ethornell 文件/符号链接权限、Ruffle/EasyRPG 的 Unix 路径假设与 Windows 临时目录 ACL，与本改动无关。
- 说明：本记录只覆盖上述两个样本与上述设备；不构成对所有 `.xp3.sig` 游戏、所有 Winlator 或所有 XRING O1 衍生设备的兼容性承诺。

## 已知边界

- CafeStella 的**中文** exe 是 Enigma Virtual Box 包装，仍卡在 Enigma loader；本记录验证的是日文原版 `CafeStella.exe` 标题。
- TenshiReboot 只验证到中文正文，标题/新游戏路径未单独验证。
- Gray Paradise FHD 的另一类问题（Scenario Select 的 FES 卡片事件，见项目记录 `galgamebox/docs/engine-tests.md` 2.45）不在本记录范围内。
- 本机验证中 Vortek+DXVK 对这两个新包不可用；这不能推广为所有设备、容器或 Winlator 版本的固定结论，因此设备默认只是默认值，非空用户配置仍优先。
