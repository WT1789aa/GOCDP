# GOC奇术打击 —— Minecraft 1.21.11 NeoForge 移植版

> 🌐 **中文（本页）** · [English](README.en.md)

> ⚠️ **客户端未经实测，可能含恶性 BUG**
>
> 本版本从 1.20.1 Forge 移植到 1.21.11 NeoForge。**类型检查、构建、专用服务器带模组启动都已通过**，但**还没在图形客户端里跑过一场完整演出**。1.21.11 的渲染管线是重写的，界面、粒子、自定义着色器、光柱深度的实际画面都还没人看过，可能出现法阵不显示、光柱错位、运镜卡住、客户端崩溃。
>
> 请**先备份存档**并在测试档里跑一遍；出问题请附 `logs/latest.log` 与复现步骤开 Issue。

- **加载器**：NeoForge（`javafml`，`neoforge.mods.toml`）
- **游戏版本**：Minecraft **1.21.11**
- **NeoForge**：**21.11.45**（同系列 21.11.x 一般也可用）
- **Java**：**21**
- **前置**：无

| 前奏：水平初始阵 | 巨型阵与紫色光柱 |
| --- | --- |
| ![前奏](https://github.com/WT1789aa/GOCDP/raw/main/art/prelude_preview.png) | ![巨型阵](https://github.com/WT1789aa/GOCDP/raw/main/art/grand_seal_preview.png) |

> 预览图取自 1.20.1 分支的几何导出，**不是 1.21.11 的游戏截图**；新渲染管线下的实际效果仍需进游戏确认。

## 下载

到 [Releases](../../releases) 找 **`v1.3.52-neoforge-1.21.11`**（会标注 Pre-release）。

| 版本 | 位置 |
| --- | --- |
| 1.21.11 NeoForge | 本分支 + `v1.3.52-neoforge-1.21.11` Release |
| 1.20.1 Forge | [`main` 分支](../../tree/main) · [v1.3.51-forge-1.20.1](../../releases/tag/v1.3.51-forge-1.20.1) |
| 1.12.2 Forge | [`1.12.2` 分支](../../tree/1.12.2) · [v1.3.53-forge-1.12.2](../../releases/tag/v1.3.53-forge-1.12.2) |

## 安装

1. Minecraft 1.21.11 + NeoForge 21.11.45，用 **Java 21** 启动。
2. 把 `gocdp-neoforge-1.21.11-1.3.52.jar` 放进 `mods`。
3. 单人只需客户端；**多人请让客户端与服务器装同一版本**。
4. 建议视距 ≥16 区块、粒子全开。

## 指令

需要权限等级 2（单人开作弊，多人由管理员执行）。

```mcfunction
/gocdeploy help
/gocdeploy ~ ~ ~ auto
/gocdeploy ~ ~ ~ auto {[camera:true],[weather:true]}
/gocdeploy status
/gocdeploy clear
/goctimedeploy 200 ~ ~ ~ auto
/give @p gocdeploy_gocdeploy_gocd:goc_nuke
```

坐标是**光柱落点**；`auto` 表示主阵悬浮在落点上方 130 格，也可自选 110–256 格。`camera:true` 开启全服旁观运镜，`weather:true` 触发真实降雨并快进昼夜到午夜。

## 时序

与原版一致：87 秒前奏（初始阵 → 彩色符文大阵 → 八层紫色阵）→ 八色小阵 → 连线注能 → 主阵 → 半径 200 格巨型阵 → 约 153 秒发射、**153.3 秒触地**（全服白屏 + 震荡 + 巨响）。

## 奇术核弹

```mcfunction
/give @p gocdeploy_gocdeploy_gocd:goc_nuke
```

双格方块，右键打开终端：`GOC_NUKE_START` / `GOC_NUKE_STOP` 领取凯撒密码谜题，`EDIT` / `EDIT_STOP` 配置启停命令（创造模式 + 权限 2），命令状态随世界保存。原工程没有合成配方。


> 全部 **30 道题目、答案与解密说明**见 [`docs/凯撒密码题库.md`](docs/凯撒密码题库.md)（含剧透警告）。

## 1.21.11 上必须改写的地方

完整清单见 [移植说明-r52.md](移植说明-r52.md)，要点：

| 旧（1.20.1 Forge） | 新（1.21.11 NeoForge） |
| --- | --- |
| `SimpleChannel` + `NetworkEvent` | `CustomPacketPayload` + `StreamCodec` + `PayloadRegistrar` |
| `ResourceLocation` | `Identifier` |
| `IGeometryLoader` / `IUnbakedGeometry` | `UnbakedModelLoader` / `UnbakedGeometry.bake(...)` |
| 模型 `render_type` 字段 | `ItemBlockRenderTypes.setRenderLayer(CUTOUT)` |
| `RenderType.CompositeState` + `.json` 着色器 | `RenderPipeline` + `RenderSetup`，只留 `.vsh/.fsh` |
| 遮罩贴图做光影兼容 | 自定义管线直接输出符印透明轮廓 |

纯逻辑类（`RitualTimeline`、`RitualConstruction`、`RitualRuneOrbits`、`RitualCameraPath` 等）一字未改；几何数学代码通过 `RitualMesh` 适配层复用。

### 打包结构变化

- `assets/<ns>/items/goc_nuke.json`：1.21.4 起物品必须有物品定义文件。
- `data/<ns>/loot_table/blocks/`、`data/minecraft/tags/block/mineable/`：目录名改单数。
- 配置项 `shaderCompatibleRendering` 含义变了：开（默认）在透明方块之后绘制，关则退到粒子阶段之后。

## 验证到什么程度

**已通过**

- `mc_check`：51 个 Java 文件，无类型/资源链错误。
- `mc_build`：构建出 jar。
- **专用服务器带着本模组完整启动**（约 20 秒）。

**未做**

- 客户端界面、渲染、按键、创造物品栏。
- 自定义着色器与光柱深度在新管线下的实际表现。
- 法阵几何、颜色、粒子、运镜的实际画面。
- 多人联机、OptiFine/第三方光影兼容。

## 从源码构建

需要 **JDK 21** 与 Gradle（`net.neoforged.moddev` 2.0.143）：

```bash
gradle build
```

> ⚠️ `gradle.properties` 里的 `org.gradle.java.installations.paths` 还是 Linux 路径（`/opt/jdks/...`），在 Windows 上构建需要改成自己的 JDK 路径或删掉这一行。`neo_version=21.11.45` 会在首次构建时联网下载。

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

本模组由作者借助 AI 制作并移植，视觉与机制参考《SCP:5K》的南门鬼影 MRG、RXSEND 的奇术打击与奇术核弹。
