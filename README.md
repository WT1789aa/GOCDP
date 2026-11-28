# GOC奇术打击 · 苍蓝仪式：巨型魔法阵

> 🌐 **中文（本页）** · [English](README.en.md)

> **移植版（均缺乏测试，可能存在恶性 BUG）**
>
> - 1.12.2 Forge：[源码](https://github.com/WT1789aa/GOCDP/tree/1.12.2) · [下载 v1.3.53-forge-1.12.2](https://github.com/WT1789aa/GOCDP/releases/tag/v1.3.53-forge-1.12.2)
> - 1.21.11 NeoForge：[源码](https://github.com/WT1789aa/GOCDP/tree/1.21.11) · [下载 v1.3.52-neoforge-1.21.11](https://github.com/WT1789aa/GOCDP/releases/tag/v1.3.52-neoforge-1.21.11)

一条指令，在地图上召唤一场 **153.3 秒**的巨型魔法阵仪式：八色小阵逐层刻写 → 连线注能 → 主阵展开 → 半径 **200 格**的巨型阵 → **10 格粗的紫色光柱**触地，全服白屏、镜头震荡与巨响。

纯视觉演出，**不炸方块、不造成伤害、不生成实体**；另外附带一个可交互的 **GOC 奇术核弹**方块，用 30 道凯撒密码题来启停你自定义的命令。

- **加载器**：Forge（`javafml`）
- **游戏版本**：Minecraft **1.20.1**
- **Forge**：**47.4.0** 或同系列兼容更新版
- **Java**：**17**
- **前置**：无

| 前奏：水平初始阵 | 巨型阵与紫色光柱 |
| --- | --- |
| ![前奏](art/prelude_preview.png) | ![巨型阵](art/grand_seal_preview.png) |

| 八色小阵 | 奇术核弹模型 |
| --- | --- |
| ![八阵](art/satellites_preview.png) | ![核弹](art/nuke_model_preview.png) |

> 以上预览来自模组实际几何与轨迹采样导出，**不是游戏截图**，不模拟光影、地形遮挡与帧率。

## 下载

到 [Releases](../../releases/latest) 下载最新 jar。

当前发布版本：**1.3.51**（文件 `gocdp-forge-1.20.1-1.3.51.jar`）

## 安装

1. Minecraft 1.20.1 + Forge 47.4.0（或更高兼容版），Java 17。
2. jar 放进 `mods`。
3. 单人只需客户端；**多人游戏请让客户端与服务器装同一版本**。

## 指令

需要**权限等级 2**（单人开作弊，多人由管理员执行）。

```mcfunction
/gocdeploy <x> <y> <z> [auto|高度] [{[camera:true|false],[weather:true|false]}]
/gocdeploy status
/gocdeploy clear
/gocdeploy help
/goctimedeploy <tick> <x> <y> <z> [auto|高度] [{[camera:true|false],[weather:true|false]}]
```

- 坐标是**光柱落点**。`auto` 表示主阵悬浮在落点上方 **130 格**；也可以自己给 **110–256** 的高度（支持小数）。
- `camera` 默认 `false`：设为 `true` 会开启全服旁观运镜（自选高度时强制为 `false`）。
- `weather` 默认 `true`：开始召唤时真实降雨/雷暴，并把昼夜以 **80 倍速度**推到下一次午夜；光柱触地后恢复正常昼夜与天气规则。
- `/goctimedeploy <tick> ...`：等指定 tick 后自动开始整场仪式（`0` 即立即）。
- `/gocdeploy status`：查看进行中的仪式、剩余时间与当前阶段。
- `/gocdeploy clear`：立刻清除当前维度的仪式。

示例：

```mcfunction
/gocdeploy ~ ~ ~ 80
/gocdeploy 100 64 200 auto {[camera:true]}
/goctimedeploy 200 ~ ~ ~ 120 {[weather:false]}
/gocdeploy in minecraft:overworld 100 64 200 120
```

## 时间线

从执行指令算起，正常 20 tick/秒：

| 时间 | 阶段 |
| --- | --- |
| 0–15 秒 | 雷雨开场，落点上方 10 格刻写半径 4 格的水平青白法阵 |
| 20–52 秒 | 768 枚八色符文上涌，在上方 40 格构建较大紫阵 |
| 52–82 秒 | 展开为八层紫色水平异形法阵，1536 枚符文飞向八处目标并变色停驻 |
| 87–96.75 秒 | 八个彩色小阵（红橙黄绿青蓝紫白）逐层刻写 |
| 96.75–104.75 秒 | 八阵待机 |
| 104.75–117 秒 | 连线注能 |
| 117–137 秒 | 主阵构建（约 70 格直径） |
| 137–144.5 秒 | 主阵蓄能，巨型阵展开至半径 **200 格** |
| 144.5–153 秒 | 巨型阵旋转待击 |
| **153 秒** | 紫色光柱发射 |
| **153.3 秒** | 触地：冲击环、全服白屏、镜头震荡与巨响，天气恢复 |
| 153.3–161.3 秒 | 4.5 秒纯白 + 3.5 秒渐出 |

> **警告**：演出包含强烈白闪、镜头震荡与巨响，可能引起不适，请提前告知同服玩家。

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

## 性能与注意事项

- 仪式复用一张 2048×2048 主阵图集，不新增实体与真实爆炸；半径 200 格的巨型阵由 **4008 条缓存矢量笔画**组成，几何绘制会增加客户端开销，低配机器建议调低粒子与渲染距离。
- 服务器与客户端共用时间线，中途加入会接上当前进度而不重播。
- 法阵与光柱**不清理地形**，可能被建筑或山体遮挡（这是刻意的，不做净空检测）。
- 多人时所有参数以服务器为准；预约在提交时锁定维度与落点。

更完整的技术说明与历代更新记录见 [docs/开发说明.md](docs/开发说明.md) 与 [docs/dev-notes](docs/dev-notes)。

## 从源码构建

需要 **JDK 17** 与 **Gradle 8.x**，`forge-1.20.1-47.4.0` 由 ForgeGradle 自动下载：

```bash
gradle build        # 会先跑一轮无窗口回归
```

产物在 `build/libs/`。`tests/` 下是数值与资源回归脚本（部分需要 Python 3 + Pillow）。

## 已知限制

- `mods.toml` 内部版本号仍是 `1.0.0-r51`，与发布文件名 `1.3.51` 不一致，游戏内模组列表以内部号为准。
- 演出为纯视觉，不产生真实爆炸、伤害或方块变化；天气是**真实的**世界级天气，会自然生成原版闪电。
- 完整流程主要验证于单人环境，多人服务器建议先在测试存档里跑一遍。

## 许可与合规

- **代码与素材**：**All Rights Reserved**，完整条款见 [LICENSE](https://github.com/WT1789aa/GOCDP/blob/main/LICENSE)（[English 版](https://github.com/WT1789aa/GOCDP/blob/main/LICENSE.en.md) 为 **AI 翻译、未经审查**，以中文版为准）。允许游玩、分享官方发布页；**禁止**转载 jar、二次打包、商业使用。
- **第三方组件**：**无内嵌第三方代码库**；素材与概念参考说明见 [THIRD-PARTY-NOTICES.md](https://github.com/WT1789aa/GOCDP/blob/main/THIRD-PARTY-NOTICES.md)。
- **非官方声明**：个人同人作品，与 Mojang Studios / Microsoft、SCP Wiki、SCP:5K、RXSEND 均无隶属或授权关系；**不含 Minecraft 原版资源**。
- **概念参考**：演出几何、着色器、时间轴均为原创实现，仅在概念上参考公开的 SCP 同人作品，不复制其美术、音频或文本。
- **名称说明**：名称中的「GOC」仅借用 SCP 主题社群的常用缩写，不代表任何现实组织或虚构机构，详见 [LICENSE](https://github.com/WT1789aa/GOCDP/blob/main/LICENSE) 第 4 条。
- **无担保**：按"现状"提供；演出含强白闪、镜头震荡与巨响，请提前告知同服玩家。
- **下架**：权利人如有异议，开 Issue 联系，确认后立即移除。
- **联系与授权**：GitHub Issue 仅作记录（作者**可能长期看不到**）；长时间无回应请发邮箱 <a17881789aa@163.com> 或加 QQ 2966994693。转载、整合包、商用等授权见 [AUTHORIZATION.md](https://github.com/WT1789aa/GOCDP/blob/main/AUTHORIZATION.md)。

## 致谢

- 本模组由作者借助 AI 制作，视觉与机制参考了《SCP:5K》中"南门鬼影"的 MRG、RXSEND 中的奇术打击与奇术核弹。
- 作者并不认为本模组与相关设定中的"奇术打击"存在直接联系，仅为视觉效果所作。
