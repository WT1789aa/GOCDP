# GOCDP — GOC Thaumaturgic Strike · The Azure Rite

> 🌐 [中文](README.md) · **English (this page)**
>
> **Unofficial fan project.** Not affiliated with, sponsored by, or endorsed by Mojang Studios, Microsoft, SCP Wiki, SCP:5K or RXSEND.
>
> ⚠️ The **1.12.2** and **1.21.11** ports are pre-release builds, not yet verified in a graphical client. They may contain severe bugs — back up your world first.

One command summons a **153.3-second** ritual: eight colored satellite seals are etched one by one, energy lines link them to a central seal, the seal unfolds into a **200-block-radius grand array**, and a **10-block-thick purple beam** fires at **153 s**, hitting the ground at **153.3 s** with a server-wide white flash, camera shake and a boom.

It is purely visual — **no block damage, no entity damage, no real explosion**. A separate **GOC thaumaturgic nuke** block lets admins gate their own commands behind 30 Caesar-cipher puzzles.

## Version matrix

| Minecraft | Loader | Java | File | Release tag |
| --- | --- | --- | --- | --- |
| **1.20.1** | Forge 47.4.0+ | 17 | `gocdp-forge-1.20.1-1.3.51.jar` | `v1.3.51-forge-1.20.1` |
| 1.12.2 | Forge 14.23.5.2847 | 8 | `gocdp-forge-1.12.2-1.3.53.jar` | `v1.3.53-forge-1.12.2` (pre-release) |
| 1.21.11 | NeoForge 21.11.45 | 21 | `gocdp-neoforge-1.21.11-1.3.52.jar` | `v1.3.52-neoforge-1.21.11` (pre-release) |

No additional dependencies. Multiplayer requires the **same version on both client and server**.

## Install

1. Install the matching Minecraft + loader version, launch with the required Java version.
2. Drop the jar into `mods` (do not extract it).
3. Single player only needs the client; for servers install the same jar on both sides.
4. Recommended: render distance ≥ 16 chunks, particles set to All.

## Commands

Requires permission level 2 (enable cheats in single player, or be an operator).

```mcfunction
/gocdeploy help
/gocdeploy <x> <y> <z> [auto|height] [{[camera:true|false],[weather:true|false]}]
/gocdeploy status
/gocdeploy clear
/goctimedeploy <ticks> <x> <y> <z> [auto|height] [{[camera:...],[weather:...]}]
```

- The coordinates are the **beam impact point**.
- `auto` floats the main seal **130 blocks above** the impact point; a custom height of **110–256** is also accepted (decimals allowed).
- `camera:true` starts a server-wide spectator camera sequence (18 shots) that returns you afterwards. It is forced off when a custom height is used.
- `weather:true` (default) starts real rain/thunder and fast-forwards the day/night cycle to midnight with an 80× multiplier; rules are restored after impact.

```mcfunction
/gocdeploy ~ ~ ~ 80
/gocdeploy 100 64 200 auto {[camera:true]}
/goctimedeploy 200 ~ ~ ~ 120 {[weather:false]}
```

## Timeline (20 ticks/s)

| Time | Stage |
| --- | --- |
| 0–15 s | Thunderstorm; a horizontal seal (radius 4) is etched 10 blocks above the target |
| 20–52 s | 768 colored runes rise and build a larger seal 40 blocks up |
| 52–82 s | The seal unfolds into eight purple layers; 1536 runes fly to eight target positions and recolor |
| 87–96.75 s | Eight colored satellite seals (red/orange/yellow/green/cyan/blue/purple/white) are etched |
| 96.75–104.75 s | Satellites hold |
| 104.75–117 s | Energy lines link the satellites to the center |
| 117–137 s | Main seal builds (~70 blocks across) |
| 137–144.5 s | Main seal charges; grand array unfolds to radius 200 |
| 144.5–153 s | Grand array rotates, awaiting impact |
| **153 s** | The purple beam fires |
| **153.3 s** | Impact: shockwave, server-wide white flash, camera shake, boom; weather restored |
| 153.3–161.3 s | 4.5 s pure white + 3.5 s fade-out |

> ⚠️ The sequence contains intense white flashes, camera shake and loud sound. Warn other players on your server beforehand.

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

## Performance notes

- The ritual reuses a single 2048×2048 atlas; no entities are spawned. The 200-radius grand array is drawn from 4008 cached vector strokes, which costs client GPU time.
- Server and client share the timeline; joining mid-ritual resumes at the current stage.
- Terrain is **never cleared** — seals and the beam can be occluded by builds or mountains. This is intentional.
- 1.12.2 uses the legacy render pipeline; its spark particles use the old fire texture, so brightness and particle detail differ from 1.20.1.

## Building from source

| Version | Toolchain |
| --- | --- |
| 1.20.1 | JDK 17, ForgeGradle 6 |
| 1.12.2 | JDK 8, ForgeGradle 2.3 |
| 1.21.11 | JDK 21, ModDevGradle 2.0.143 |

```bash
gradle build
```

Note: `gradle.properties` in the port branches contains Linux JDK paths (`/opt/jdks/...`) — replace them with your own on Windows. The 1.21.11 branch downloads NeoForge 21.11.45 on first build.

## License & compliance

- **Code and assets: All Rights Reserved.** See [LICENSE](https://github.com/WT1789aa/GOCDP/blob/main/LICENSE) (an [English version](https://github.com/WT1789aa/GOCDP/blob/main/LICENSE.en.md) is provided as an **AI translation, unreviewed**; the Chinese text prevails). Playing and sharing the official release links is allowed; **redistributing jars, repacking or commercial use is not**.
- **No third-party libraries** are bundled. Asset and concept-reference notes: [THIRD-PARTY-NOTICES.md](https://github.com/WT1789aa/GOCDP/blob/main/THIRD-PARTY-NOTICES.md).
- **No Minecraft assets are redistributed.** Sound files bundled by early 1.12.2 builds (beacon / amethyst / warden) were removed in `1.3.53`; on 1.12.2 the custom accent sounds and the warden sonic-boom layer are therefore silent, while the impact boom still uses vanilla thunder and explosion.
- **About the "GOC" name**: it is only a shorthand used in SCP-themed communities, not a reference to any real organization or fictional body. See §4 of [LICENSE](https://github.com/WT1789aa/GOCDP/blob/main/LICENSE).
- **No warranty.** Provided "as is"; back up your world.
- **Takedown:** rights holders can open an Issue and the content will be removed.
- **Contact & authorization**: GitHub Issues are kept for the record only (the author **may not see them for a long time**); if there is no reply, email <a17881789aa@163.com> or add QQ 2966994693. For redistribution / modpack / commercial licenses see [AUTHORIZATION.md](https://github.com/WT1789aa/GOCDP/blob/main/AUTHORIZATION.md).

## Credits

Made with AI assistance by the author. Visual and mechanical inspiration: the "South Gate Ghost" MRG from *SCP:5K*, and the thaumaturgic strike / nuke from RXSEND. The ritual geometry, shaders, camera work and timeline are original implementations — no assets or code from those projects are used.
