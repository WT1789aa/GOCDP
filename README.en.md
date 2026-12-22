# GOCDP · GOC Thaumaturgic Strike

[中文](README.md) · [Published builds](https://github.com/WT1789aa/GOCDP/releases) · [Permission requests](AUTHORIZATION.md)

**Minecraft Java 1.20.1 · Forge 47.4.0 or a compatible 47.x update · Java 17 · No additional mods required**

Eight rings of colored runes feed a seal 400 blocks across. About 153.3 seconds into the ritual, a violet beam strikes your chosen coordinates. By default, the sky fractures and folds back into place over the next 15 seconds. With terrain destruction enabled, a painted sea of stars fills your view while the world changes. When it recedes, you may find charred forests, a tideless sea, glowing fragments of the seal and a lethal rift.

| Eight rings | The grand seal |
| --- | --- |
| ![Colored rings](art/satellites_preview.png) | ![The seal from below](art/grand_unfold_below.png) |

**Source on main · 1.3.64-alpha.3.5** reduces rapid shader flicker on existing seal remnants. Check the version and loader on the release page. Older builds may lack these features. Experimental ports are maintained separately for [Forge 1.12.2](https://github.com/WT1789aa/GOCDP/tree/1.12.2) and [NeoForge 1.21.11](https://github.com/WT1789aa/GOCDP/tree/1.21.11).

## First viewing

> Bright flashes, camera shake and loud sounds. Warn other players first. Client `restMode` offers full effects (0), reduced flashes (1) and comfort mode (2). Avoid viewing if sensitive to flashes.

Replace the old JAR in `mods`. Match client and server versions. Use a test world with cheats or permission level 2. Run the first command and check that it returns **false** before running the second.

```mcfunction
/gamerule gocdpterraindestruction
/gocdeploy ~ ~ ~20 auto {[camera:true],[weather:false]}
```

The target is 20 blocks along positive Z in a loaded chunk. The seal forms 130 blocks above it. Set `camera:false` for free viewing instead of the server-wide camera. Disabling ritual weather still allows time to advance to midnight.

- Use `/gocdeploy help` for syntax and scheduling with `/goctimedeploy`.
- `/gocdeploy status` lists active and scheduled rituals. `/gocdeploy clear` cancels them in the current dimension.
- `/gocdeploytest ~ ~ ~20 auto {[camera:false],[weather:false]}` skips to the grand seal. **Destruction still applies if enabled.**

## Permanent impact zones

**Use a backup copy.** At impact, the mod checks the destruction rule. Players and pets can die. Buildings, containers and biomes can be permanently changed. The star field may stay visible for an extended period. Switching the rule off cannot undo an impact.

| Game rule (all default to false) | Effect when enabled |
| --- | --- |
| `gocdpterraindestruction` | Terrain radius of 2,600 blocks and biome radius of 3,200 |
| `gocdpterrainultradestruction` | With destruction enabled, increases those radii to 5,200 and 6,400 |
| `gocdpterrainaggressiveprocessing` | Faster processing with higher resource use and a risk of stalls or crashes. Can be disabled during processing |

Use `/gamerule <name> true` to enable or `false` to disable. The central zone restricts max health and respawn points. The core and rift can kill players.

| Command | Action |
| --- | --- |
| `/gocdp anomaly list`, `/gocdp anomaly progress` | Inspect zone IDs and progress |
| `/gocdp anomaly repairwater <id>` | Repair settled water. May alter artificial pools |
| `/gocdp anomaly clear <id>`, `/gocdp anomaly clear all` | Stop ongoing effects and pending work. **Restore a backup to recover terrain and mobs** |

## The GOC nuke block

```mcfunction
/give @p gocdeploy_gocdeploy_gocd:goc_nuke
```

A 1×1, 2-block-tall block using the original `.bbmodel` (224 meshes / 3206 faces / four textures). Right-click either half to open the terminal.

| Input | Effect |
| --- | --- |
| `GOC_NUKE_START` / `GOC_NUKE_STOP` | Receive an arming / disarming puzzle; solving it runs the configured command |
| `EDIT` / `EDIT_STOP` | Edit the arming / disarming command (creative mode + permission 2) |
| `CANCEL` / `CLEAR_COMMAND` / `STATUS` / `HELP` / `CLEAR` | Cancel, clear command, show status, help, clear log |

- The puzzles are **Caesar ciphers** (30 of them, shift +1/+2/+3, 10 each) with Chinese hints; answers are ordinary English words of 5–9 letters. Case-insensitive, leading/trailing spaces ignored, retry allowed.
- All 30 puzzles **and their answers** are documented in [`docs/凯撒密码题库.md`](docs/凯撒密码题库.md) (Chinese, spoiler warning inside).
- Commands run at permission level 2; `@s` is the solving player and `~ ~ ~` is the block's lower half.
- Each block stores its own commands and state across chunk unloads and world restarts.
- Breaking the block in survival drops one item; it does **not** run the disarm command automatically.

## Config

`config/gocdeploy_gocdeploy_gocd-common.toml`

- `maxActiveRituals` — rituals + scheduled deployments combined, default 3, range 1–16.

`config/gocdeploy_gocdeploy_gocd-client.toml`

- `maxRenderDistance` — default 256, range 64–512.
- `particles`, `sound` — default on.
- `soundVolume` — default 0.6, range 0–1.

## Build and licensing

Use JDK 17 and Gradle 8.x. Run `gradle build` in the repository root and look in `build/libs/` for the output.

An unofficial Minecraft mod, unaffiliated with and unendorsed by Mojang or Microsoft. The [custom license](LICENSE) allows official links and credited videos or streams. See the [English translation](LICENSE.en.md), [permission requests](AUTHORIZATION.md) and [third-party notices](THIRD-PARTY-NOTICES.md) before redistributing a JAR, bundling it in a modpack or reusing assets.
