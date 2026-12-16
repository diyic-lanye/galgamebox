# Unity（Winlator）与 XRING O1：设备验收记录

- 日期：2026-12-16
- 目的：验证 Unity PC 构建的 `UNITY` 识别、Winlator 启动、UnityCrashHandler 排序与 XRING O1 默认值。

## 设备与运行库

- 设备：小米平板 7S Pro 12.5（`25053RP5CC`，代号 `violin`）
- SoC：玄戒 XRING O1；`ro.soc.manufacturer=XRing`、`ro.soc.model=O1`、`ro.board.platform=O1_asic`
- 系统：Android 15（API 35）；fingerprint `Xiaomi/violin/violin:15/AP3A.240905.015.A2/OS2.0.203.0.VOTCNXM:user/release-keys`
- Winlator：`com.winlator` 11.3.cn.01（versionCode 3401）
- Tyranor Next 测试包：`com.tyranor.next.krwinlatortest`，1.80（versionCode 1080000），debug；最终 APK SHA-256 `D5D52FB6AA51802EB6DF0FB319021B3A63BA7B240A6E003938FD59B7F3BFDB3E`，大小 147,409,419 B，归档在项目根 `builds/tyranor-next-winlator-1.80-test.apk`。
- 测试目录：`/sdcard/galgame`；D: 原目录只读，未修改。样本为《苍之彼方的四重奏》完整版，约 9.58 GB，根目录可见 `Aokana.exe`、`UnityPlayer.dll`、`UnityCrashHandler32.exe`、`Aokana_Data/`、`Mono/`。

## 设备步骤与结果

1. 用新的 App 构建（包含 Unity 识别）覆盖安装测试包，保留扫描根 `/sdcard/galgame`；重新扫描后搜索 `Aokana`，卡片引擎显示 **Unity**（截图 `../../../reports/shots/unity_search_aokana.png`）。
2. 在上一构建的 App 路由中启动后到达中文主标题「苍之彼方的四重奏 / Beyond the sky, into the firmament.」，菜单「开始游戏 / 载入 / 系统设置 / 鉴赏 / 退出」（截图 `../../../reports/shots/unity_aokana_launch.png`）。
3. 最终修正构建的 App 路由：logcat `I/ExternalLaunch` 记录 `container=1 exe=/storage/emulated/0/galgame/Aokana/Aokana.exe overrides={"graphicsDriver":"vortek,zink","dxwrapper":"dxvk",...}`，证实 XRING O1 上实际下发了默认 Vortek+Zink 与 DXVK；随后画面进入「潮風の行方 / 向海风的方向」（截图 `../../../reports/shots/unity_aokana_final2.png`）。`save` 未在 `ExternalLaunch` 日志中显示；默认注入时 resolver 置 `save=false`，由 JVM 测试覆盖。
4. 独立对照：直接经 Winlator 外部启动 `Aokana.exe`（Vortek+Zink + DXVK）同样到达中文标题（截图 `../../../reports/shots/aokana_vortek_launch.png`）。
5. 首次由 App 拉起 Winlator 时如果系统询问是否允许打开 Winlator CN，选择「始终允许」；之后启动不再弹。

## 自动化验证

- `EngineScannerUnityTest`：验证 Mono 的 `*_Data`、IL2CPP 的 `GameAssembly.dll` 两种 Unity 识别；缺少运行时载荷、只有崩溃处理程序、根目录带 `index.html` 时均按预期处理。
- 映射/启动文件回归：`ExternalEmulatorRegistryTest`、`EngineSettingsResolverWinlatorTest`、`XringOptimizationTest`、`YurisLaunchFilesTest`、`EngineTypeAbbrTest`、`YurisSettingsKindTest`、`GameCardItemKeyTest`、`GraphicsSettingsCodecTest`。
- 最终定向测试与 `:app:assembleDebug` 通过（本地 Gradle 9.9.3，`--no-daemon --offline`；命令形如 `:app:testDebugUnitTest --tests com.tyranor.next.core.game.scan.EngineScannerUnityTest ...` 后接 `:app:assembleDebug`）。完整 `:app:testDebugUnitTest` 在本机 Windows 仍有既有的 Ethornell/文件权限、Ruffle/EasyRPG 路径假设等环境失败，不属于本功能。
- `tools/check-hardcoded-ui-strings.py` 通过；`git diff --check` 通过。
- 说明：此记录只验证该样本到主标题/开头画面与 Unity 自动路由；不构成对所有 Unity 版本、Unity 6、Winlator 版本或设备上的兼容性承诺。界面卡片按 `EngineType.displayName` 显示「Unity」；文档标题的「Unity (Winlator)」指其承载路线，不是另一个引擎类型。

## 已知边界

- 默认只识别 Windows PC 版 Unity 游戏（`UnityPlayer.dll` + 根 exe + `GameAssembly.dll`/`*_Data`）；不是 Unity WebGL/Android 包。
- 本机实测驱动组合为 Vortek+Zink + DXVK；用户已有非空 Winlator 设置仍然优先，跟随容器/自定义显式空值保持不下发。
- 《苍之彼方的四重奏》只验证到主标题与开头画面，尚未验证读档、完整路线和长时间稳定性；Unity 6 的 `manosaba` 未测。
- 其他引擎路线：Kirikiri (Winlator) 见 [Kirikiri-Winlator-XRING-验收.md](Kirikiri-Winlator-XRING-验收.md)；CatSystem2 / 手动 PC 的 Winlator 协议与模式语义见 [外置主机模拟器跳转接入方案.md](外置主机模拟器跳转接入方案.md)。
