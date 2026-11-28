# GOC奇术打击 —— Minecraft 1.12.2 移植版

> 🌐 **中文（本页）** · [English](README.en.md)

> ⚠️ **未经实机测试的移植版，可能含恶性 BUG**
>
> 本版本由 1.20.1 版移植而来，目前通过了**离线数值回归与构建**，但**还没有在 1.12.2 图形客户端里完整跑过一场演出**，也没做过多人联机和光影兼容测试。可能出现：进入世界崩溃、法阵不显示或错位、光柱/白屏异常、运镜卡住不还镜头、多人不同步。
>
> 请**先备份存档**并在测试档里跑一遍；出问题请附 `logs/latest.log` 与复现步骤开 Issue。

- **加载器**：Forge（1.12.2 传统 `mcmod.info` 格式）
- **游戏版本**：Minecraft **1.12.2**
- **Forge**：**14.23.5.2847**（同系列 14.23.5.x 一般也可用）
- **Java**：**8**
- **前置**：无

| 前奏：水平初始阵 | 巨型阵与紫色光柱 |
| --- | --- |
| ![前奏](https://github.com/WT1789aa/GOCDP/raw/main/art/prelude_preview.png) | ![巨型阵](https://github.com/WT1789aa/GOCDP/raw/main/art/grand_seal_preview.png) |

> 预览图取自 1.20.1 分支的实际几何导出，**不是游戏截图**；1.12.2 使用旧渲染管线，实际亮度与粒子细节会有差异。

## 下载

到 [Releases](../../releases) 找 **`v1.3.53-forge-1.12.2`**（会标注 Pre-release）。**1.20.1 版在 [`main` 分支](../../tree/main)**。

## 安装

1. Minecraft 1.12.2 + Forge 14.23.5.2847，Java 8 启动。
2. `gocdp-forge-1.12.2-1.3.53.jar` 放进 `mods`。
3. 单人只需客户端；**多人请让客户端与服务器装同一版本**。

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

- 坐标是**光柱落点**；`auto` 表示主阵悬浮在落点上方 130 格，也可自选 110–256 格高度。
- `camera:true` 开启全服旁观运镜（18 段镜头，演完自动归位）。
- `weather:true` 会真实降雨并把昼夜快进到午夜，触地后恢复。
- 建议视距 **≥16 区块**、粒子设置为**全部**，否则部分效果会被裁掉。

## 时序

沿用 1.20.1 的编排：87 秒前奏（初始阵 → 彩色符文大阵 → 八层紫色阵）→ 八色小阵 → 连线注能 → 主阵 → 半径 200 格巨型阵 → 约 153 秒发射、**153.3 秒触地**（全服白屏 + 震荡 + 巨响）。

> 这个时序**没有在 1.12.2 上实测过**，请以游戏内 `/gocdeploy status` 显示的阶段为准。

## 奇术核弹

```mcfunction
/give @p gocdeploy_gocdeploy_gocd:goc_nuke
```

方块占 1×1、高 2 格，需要结实底座。右键打开终端：

| 输入 | 作用 |
| --- | --- |
| `GOC_NUKE_START` / `GOC_NUKE_STOP` | 领取启用 / 停用谜题，答对后执行对应命令 |
| `EDIT` / `EDIT_STOP` | 编辑启用 / 停用命令（创造模式 + 权限 2） |
| `CANCEL` / `CLEAR_COMMAND` / `STATUS` / `HELP` / `CLEAR` | 取消答题、清空命令、查看状态、帮助、清屏 |

命令与状态按方块存档保存。原工程没有合成配方。


> 全部 **30 道题目、答案与解密说明**见 [`docs/凯撒密码题库.md`](docs/凯撒密码题库.md)（含剧透警告）。

## 这个移植版做了什么

完整清单见 [PORTING_NOTES.md](PORTING_NOTES.md)，要点：

- 即时部署、跨维度、延迟预约、状态查询与取消全部接入。
- 天气/昼夜控制、全服运镜（18 段镜头）与演出后回位。
- 前奏、八色小阵、主阵、巨型法阵、实心紫色光柱、落地白屏与震荡。
- **2160 枚内层符文 + 4320 枚外层符文**，旧阵解离、彩色符文汇聚、中心聚能。
- 核弹双格方块、原版 `bbmodel` 网格与贴图、终端、谜题、启停命令与存档。
- 1.20.1 版使用的五组新版声音已作为模组资源补入。

### 与 1.20.1 版的差异

| 项目 | 1.20.1 版 | 本移植版 |
| --- | --- | --- |
| 渲染 | 新版渲染管线、自定义 shader | 旧版管线，星屑粒子改用**旧版火星纹理** |
| 元数据 | `mods.toml` | `mcmod.info`（`pack_format` 3） |
| Java | 17 | 8 |
| 构件 | ForgeGradle 6 | ForgeGradle 2.3 |

原 1.20.1 工程副本（`port-from/`）**没有放进本仓库**，需要对照请看 [`main` 分支](../../tree/main)。

> **合规说明**：本分支已删除原先随 jar 打包的 10 个 Minecraft 原版音效（信标 / 紫水晶 / 监守者），`sounds.json` 置空。这些属于 Mojang 的游戏资源，不应随模组再分发。副作用：1.12.2 上自定义强调音效与"监守者音爆"层静音，落地巨响仍由原版雷声与爆炸声承担。

## 验证到什么程度

**已做（离线）**

- 生产代码通过旧版依赖的类型检查与正式构建。
- 28 组原版数值回归通过：时间轴、镜头、旋流、消散、巨阵描边、高度、天气、预约、核弹状态机。
- 核弹网格 3206 个面 / 5280 个三角形通过裁切检查，上下半部面积与 UV 连续。
- 原始模型与贴图按文件内容核对；声音资源按官方索引摘要校验。

**未做**

- 图形客户端里的整场演出（粒子、光柱、白屏、震荡、运镜）。
- 多人联机、中途加入、跨维度。
- OptiFine / 第三方光影兼容。
- 长时间运行的内存与帧率表现。

## 从源码构建

需要 **JDK 8** 与支持 **ForgeGradle 2.3** 的 Gradle（建议 4.x）：

```bash
gradle build
```

`tests/legacy/` 是 1.20.1 时代的数值回归用例，保留作对照；它们依赖旧工程的部分类，**不参与 1.12.2 的编译与打包**。`PORTING_NOTES.md` 提到的 `tools/check_port.py` 未随源码包提供。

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
