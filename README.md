# GOCDP · GOC 奇术打击

[English](README.en.md) · [下载已发布版本](https://github.com/WT1789aa/GOCDP/releases) · [授权申请](AUTHORIZATION.md)

**Minecraft Java 1.20.1 · Forge 47.4.0 或同系列兼容版本 · Java 17 · 无额外前置**

从地面升起的符文分成八色，在高空汇成半径 200 格的巨阵。约 153.3 秒后，紫色光柱击中你指定的坐标。默认模式下，天穹折落，画面逆流，约 15 秒后回到原来的世界。开启地形破坏后，碎裂的画面会把你带入油画般的星海。等星海退去，落点附近会留下焦林、无潮海、发光的法阵残骸和致命的空间裂隙。

| 八阵展开 | 巨阵成形 |
| --- | --- |
| ![八色小阵的构建过程](art/satellites_preview.png) | ![从下方仰望巨阵](art/grand_unfold_below.png) |

**主分支源码为 1.3.64-alpha.3.5**，本次修复了光影下法阵残骸的高频闪烁，已有残骸无需重新生成。下载时请核对 Releases 中的版本和加载器，旧版可能没有以下功能。[1.12.2 Forge](https://github.com/WT1789aa/GOCDP/tree/1.12.2) 和 [1.21.11 NeoForge](https://github.com/WT1789aa/GOCDP/tree/1.21.11) 是独立的实验移植分支。

## 第一次观看

> 演出含强闪光、镜头震动和巨响。请提前告知同服玩家。客户端配置 `restMode` 可选 0 完整、1 减弱闪光、2 舒适。对闪光敏感者请避免观看。

将对应版本的模组 JAR 放入 `mods` 并移除旧版。多人游戏需要两端版本一致。建议先在测试世界中开启作弊，或使用权限等级 2 的账号。第一条指令只查询规则，确认返回 **false** 后再执行第二条。

```mcfunction
/gamerule gocdpterraindestruction
/gocdeploy ~ ~ ~20 auto {[camera:true],[weather:false]}
```

落点在当前位置沿 Z 轴正方向 20 格，所在区块须已加载。`auto` 将主阵放在落点上方 130 格。`camera:true` 开启全服运镜，改为 `false` 可自由观察。`weather:false` 关闭仪式雷暴，昼夜仍会加速至午夜。

- `/gocdeploy help` 查看完整语法和延迟部署指令 `/goctimedeploy`。
- `/gocdeploy status` 查看活动与预约，`/gocdeploy clear` 取消当前维度的活动与预约。
- `/gocdeploytest ~ ~ ~20 auto {[camera:false],[weather:false]}` 从紫色巨阵开始。**同样会触发已开启的地形破坏。**

## 休止符与永久灾区

**仅建议在存档副本上测试。** 触地时读取破坏开关。打击可杀死玩家和宠物，摧毁建筑与容器，永久改写地形和群系。处理时间取决于地形与设备，星海可能持续很久。关闭开关不会撤销已经触发的打击。

| 游戏规则（默认均为 false） | 设为 true 后的效果 |
| --- | --- |
| `gocdpterraindestruction` | 开启破坏，地形半径 2,600 格，群系半径 3,200 格 |
| `gocdpterrainultradestruction` | 主开关开启时，半径分别增至 5,200 和 6,400 格 |
| `gocdpterrainaggressiveprocessing` | 提高处理速度和资源负载，可随时关闭。可能卡顿或崩溃 |

使用 `/gamerule <规则名> true` 开启，改用 `false` 关闭。中央区域限制生命上限和重生点，靠近核心或接触裂隙可能致命。

| 管理指令 | 用途 |
| --- | --- |
| `/gocdp anomaly list`、`/gocdp anomaly progress` | 查看灾区编号和结算进度 |
| `/gocdp anomaly repairwater <编号>` | 修复已结算水体，可能影响人工水景 |
| `/gocdp anomaly clear <编号>`、`/gocdp anomaly clear all` | 停止指定或全部灾区的持续效果和待处理任务。**恢复地形和生物需要还原备份** |

## 奇术核弹

```mcfunction
/give @s gocdeploy_gocdeploy_gocd:goc_nuke
```

方块占 1×1、高 2 格，使用原版 `.bbmodel` 网格（224 网格 / 3206 面 / 四张原贴图）。右键任意一半打开黑底绿字终端：

| 输入 | 作用 |
| --- | --- |
| `GOC_NUKE_START` | 领取启用谜题，答对后执行 `EDIT` 保存的命令 |
| `GOC_NUKE_STOP` | 领取停用谜题，答对后执行 `EDIT_STOP` 保存的命令 |
| `EDIT` / `EDIT_STOP` | 编辑启/停命令（需要创造模式 + 权限等级 2） |
| `CANCEL` / `CLEAR_COMMAND` / `STATUS` / `HELP` / `CLEAR` | 取消答题、清空命令、查看状态、帮助、清屏 |

- 谜题是**凯撒密码**，共 30 道，答案为不超过 10 个字母的英文单词，附中文提示；答错可重试。
- 命令以权限等级 2 执行，`@s` 指向答题玩家，`~ ~ ~` 基于方块下半部中心。
- 每台核弹独立保存自己的命令与状态，区块卸载、退出、重启后保留。
- 生存破坏只掉一个物品；拆卸**不会**自动执行停用命令。


> 全部 **30 道题目、答案与解密说明**见 [`docs/凯撒密码题库.md`](docs/凯撒密码题库.md)（含剧透警告）。

## 配置

首次启动后生成：

- `config/gocdeploy_gocdeploy_gocd-common.toml`
  - `maxActiveRituals`：同时存在的仪式与预约上限，默认 3，范围 1–16
- `config/gocdeploy_gocdeploy_gocd-client.toml`
  - `maxRenderDistance`：最大渲染距离，默认 256，范围 64–512
  - `particles` / `sound`：粒子与音效开关，默认开启
  - `soundVolume`：音量，默认 0.6，范围 0–1

## 源码与许可

使用 JDK 17 和 Gradle 8.x，在仓库根目录执行 `gradle build`，构建输出位于 `build/libs/`。旧版设计记录见 [开发说明](docs/开发说明.md)。

这是非官方 Minecraft 模组，与 Mojang 和 Microsoft 无关联，未获其认可。项目采用[自定义许可](LICENSE)。可分享官方链接，注明出处后可录制和直播。转载 JAR、随整合包分发或复用素材前请查阅[授权说明](AUTHORIZATION.md)。第三方内容按[各自条款](THIRD-PARTY-NOTICES.md)处理。
