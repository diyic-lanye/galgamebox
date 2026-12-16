# Unity（Winlator）与 XRING O1：设备验收记录

- 日期：2026-12-16
- 目的：验证 Unity PC 构建的 `UNITY` 识别、Winlator 启动、UnityCrashHandler 排序与 XRING O1 默认值。

## 设备与运行库

- 设备：小米平板 7S Pro 12.5（`25053RP5CC`，代号 `violin`）
- SoC：玄戒 XRING O1；`ro.soc.manufacturer=XRing`、`ro.soc.model=O1`、`ro.board.platform=O1_asic`
- 系统：Android 15（API 35）；fingerprint `Xiaomi/violin/violin:15/AP3A.240905.015.A2/OS2.0.203.0.VOTCNXM:user/release-keys`
- Winlator：`com.winlator` 11.3.cn.01（versionCode 3401）
- Tyranor Next 测试包：`com.tyranor.next.krwinlatortest`，1.80（versionCode 1080000），debug；最终 APK SHA-256 `55BFC859DE2F1C951DB5DE548C2DCBBAE46F47FC2E71B3F6E7E27F41CFFCEA37`，大小 147,409,055 B，归档在项目根 `builds/tyranor-next-winlator-1.80-test.apk`。
- 测试目录：`/sdcard/galgame`；D: 原目录只读，未修改。样本为《苍之彼方的四重奏》完整版，约 9.58 GB，根目录可见 `Aokana.exe`、`UnityPlayer.dll`、`UnityCrashHandler32.exe`、`Aokana_Data/`、`Mono/`。

## 设备步骤与结果

1. 用新的 App 构建（包含 Unity 识别）覆盖安装测试包，保留扫描根 `/sdcard/galgame`；重新扫描后搜索 `Aokana`，卡片引擎显示 **Unity**（截图 `../../../reports/shots/unity_search_aokana.png`）。
2. 在游戏详情点击「启动游戏」→ Winlator 启动 → 中文标题「苍之彼方的四重奏 / Beyond the sky, into the firmament.」，菜单「开始游戏 / 载入 / 系统设置 / 鉴赏 / 退出」（截图 `../../../reports/shots/unity_aokana_launch.png`）。
3. 独立对照：直接经 Winlator 外部启动 `Aokana.exe`（Vortek+Zink + DXVK）同样到达中文标题（截图 `../../../reports/shots/aokana_vortek_launch.png`）。App 在 XRING O1 上按 resolver 的默认配置走同一有效组合。
4. 首次由 App 拉起 Winlator 时如果系统询问是否允许打开 Winlator CN，选择「始终允许」；之后启动不再弹。

## 自动化验证

- `EngineScannerUnityTest`：验证 Mono 的 `*_Data`、IL2CPP 的 `GameAssembly.dll` 两种 Unity 识别；缺少运行时载荷时不会误判。
- 映射/启动文件回归：`ExternalEmulatorRegistryTest`、`EngineSettingsResolverWinlatorTest`、`XringOptimizationTest`、`YurisLaunchFilesTest`、`EngineTypeAbbrTest`、`YurisSettingsKindTest`、`GameCardItemKeyTest`、`GraphicsSettingsCodecTest`。
- 最终定向测试与 `:app:assembleDebug` 通过。完整 `:app:testDebugUnitTest` 在本机 Windows 仍有既有的 Ethornell/文件权限、Ruffle/EasyRPG 路径假设等环境失败，不属于本功能。
- 说明：此记录只验证该样本到标题与 Unity 自动路由；不构成对所有 Unity 版本、Unity 6、Winlator 版本或设备上的兼容性承诺。

## 已知边界

- 默认只识别 Windows PC 版 Unity 游戏（`UnityPlayer.dll` + 根 exe + `GameAssembly.dll`/`*_Data`）；不是 Unity WebGL/Android 包。
- 本机实测驱动组合为 Vortek+Zink + DXVK；用户已有非空 Winlator 设置仍然优先，跟随容器/自定义显式空值保持不下发。
- 《苍之彼方的四重奏》只验证到标题，尚未验证读档、进入路线和长时间稳定性；Unity 6 的 `manosaba` 未测。
- 其他引擎（Kirikiri (Winlator)、CatSystem2、手动 PC）的路线见对应记录。
