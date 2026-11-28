"""检查资源格式、图集帧布局及禁止的世界修改调用。"""
from pathlib import Path
import json
import re
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/gocdeploy_gocdeploy_gocd"
image = Image.open(ASSETS / "textures/effect/ritual_atlas.png")
assert image.mode == "RGBA", "图集必须有透明通道"
assert image.size == (2048, 2048), "图集尺寸错误"
assert len(image.tobytes()) == 16 * 1024 * 1024, "RGBA原始内存不是16MiB"
previous = 0
for i in range(16):
    x, y = i % 4 * 512, i // 4 * 512
    cell = image.crop((x + 8, y + 8, x + 504, y + 504))
    alpha = cell.getchannel("A")
    histogram = alpha.histogram()
    visible = sum(histogram[16:])
    assert visible >= previous, f"第{i}帧发生非预期符文丢失"
    assert histogram[0] > 0.45 * 496 * 496, f"第{i}帧没有足够透明背景"
    assert visible > 0, f"第{i}帧为空"
    assert alpha.getpixel((0, 0)) == 0, "帧角落必须透明"
    previous = visible
assert image.getpixel((31, 3))[3] > 240, "图集中缺少光柱高亮核心"
assert image.getpixel((0, 3))[3] < 10, "光柱边缘缺少柔和渐变"
for path in (ROOT / "src/main/resources").rglob("*"):
    if path.suffix in {".json", ".mcmeta"}:
        json.loads(path.read_text(encoding="utf-8"))
for path in (ROOT / "src/main/java").rglob("*.java"):
    text = path.read_text(encoding="utf-8")
    forbidden = re.compile(r"\.(explode|hurt|setBlock|setBlockAndUpdate|destroyBlock|removeBlock|addFreshEntity|setSecondsOnFire|setDeltaMovement|setChunkForced)\s*\(")
    # 双格方块只准在放置和拆除自身时写方块；仪式可调整昼夜/天气，但禁止实体伤害或方块修改。
    if path.name == "NukeBlock.java":
        assert text.count("level.setBlock(") == 2, "核弹方块仅可放置上半部和拆除下半部"
        assert "level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER)" in text
        assert "level.setBlock(base, Blocks.AIR.defaultBlockState()" in text
        assert not forbidden.search(text.replace("level.setBlock(", "允许的双格写入(")), "存在额外世界修改"
    elif path.name in {"RitualCameraServer.java", "RitualCameraClient.java"}:
        # r36授权运镜锁定玩家速度；仅豁免Vec3.ZERO，其他伤害/世界修改仍禁止。
        checked = text.replace(".setDeltaMovement(Vec3.ZERO)", ".允许的运镜静止()")
        assert not forbidden.search(checked), f"运镜出现额外世界修改：{path.name}"
    else:
        assert not forbidden.search(text), f"发现不允许的世界修改调用：{path.name}"
    if "client" not in path.parts:
        assert not re.search(r"^import net\.minecraft\.client\.", text, re.M), f"公共类错误引用客户端：{path.name}"
metadata = json.loads((ASSETS / "textures/effect/ritual_atlas.png.mcmeta").read_text())
assert "animation" not in metadata, "应手动切换UV，不能创建动态纹理帧"
# 主阵白色仅用于飞行符文，不能修改主阵图集或通用纹理着色；白色小阵独立几何着色。
client = ROOT / "src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd/client"
renderer = (client / "RitualRenderer.java").read_text(encoding="utf-8")
render_types = (client / "RitualRenderTypes.java").read_text(encoding="utf-8")
assert renderer.count("BUFFERS.getBuffer(RitualRenderTypes.FLYING_RUNES)") == 1
assert "drawRuneStreams(flyingRunes, pose, visual, age, farFade);" in renderer
assert "BUFFERS.endBatch(RitualRenderTypes.FLYING_RUNES);" in renderer
assert "drawRuneStreams(texture," not in renderer
assert "drawSeal(texture, pose, visual, age, farFade);" in renderer
texture_type = render_types.split("static final RenderType TEXTURE =", 1)[1].split("private static ShaderInstance", 1)[0]
assert ".setShaderState(POSITION_COLOR_TEX_SHADER)" in texture_type
assert "RegisterShadersEvent event" in render_types, "白色着色器需要随资源重载重新注册"
shader_dir = ASSETS / "shaders/core"
shader = json.loads((shader_dir / "flying_rune.json").read_text(encoding="utf-8"))
for stage, extension in (("vertex", ".vsh"), ("fragment", ".fsh")):
    namespace, name = shader[stage].split(":")
    assert namespace == ASSETS.name
    assert (shader_dir / (name + extension)).is_file(), "着色器阶段资源不存在"
assert shader["attributes"] == ["Position", "Color", "UV0"]
assert shader["samplers"] == [{"name": "Sampler0"}]
for uniform in shader["uniforms"]:
    assert len(uniform["values"]) == uniform["count"]
fragment = (shader_dir / "flying_rune.fsh").read_text(encoding="utf-8")
assert "texture(Sampler0, texCoord0).a * vertexColor.a * ColorModulator.a" in fragment
assert "fragColor = vec4(vec3(1.0), alpha);" in fragment, "飞行符文应为白色且保留透明度"
# 原图集中央符文仍为蓝色；新增构建符印用独立贴图，不改成品主阵阵面。
central_glyph = image.crop((225, 225, 287, 287))
visible_pixels = [(r, g, b) for r, g, b, a in central_glyph.getdata() if a > 128]
assert visible_pixels and sum(b - r for r, g, b in visible_pixels) / len(visible_pixels) > 30
# 引导中心使用原有蓝色几何批次，不能误走白色飞行符文批次。
assert "drawChannelCenter(out, matrix, visual, age, farFade);" in renderer
center = renderer.split("private static void drawChannelCenter(", 1)[1].split("private static void drawEtchingTraces(", 1)[0]
assert "RitualTimeline.channelCenterAlpha(age)" in center
assert "RitualConstruction.channelSpiral(" in center and "RitualConstruction.channelOrbit(" in center
assert "FLYING_RUNES" not in center and "seal(" not in center
assert "float linkFade = RitualTimeline.channelAlpha(age)\n                * (1 - RitualDissolve.smooth(RitualDissolve.previous(age, 0)));" in renderer, "旧输能连线随r50旧阵解离平滑淡出"
client_source = (client / "RitualClient.java").read_text(encoding="utf-8")
assert client_source.index("channelCenterParticles(mc, visual, age, count);") < client_source.index("if (age < RitualTimeline.SUMMON_TICKS) return;")
assert "j == 9 ? CHANNEL_PURPLE : DUST" in client_source, "新增中心粒子保持九蓝一紫"
assert "RitualTimeline.linkReach(age) <= 0) continue;" in client_source, "粒子光流同样等待八阵成型后8秒"
# 主阵构建星屑保持蓝色；小阵拥有独立配色入口，两者均同步设置淡出色。
blue_particle = client_source.split("private static void blueConstructionParticle(", 1)[1].split("private static void satelliteConstructionParticle(", 1)[0]
assert "mc.particleEngine.createParticle(type, x, y, z, dx, dy, dz)" in blue_particle
assert "particle.setColor(0.15F, 0.55F, 1.0F);" in blue_particle
assert "animated.setFadeColor(0x268CFF);" in blue_particle, "星屑淡出阶段也必须保持蓝色"
assert "FLYING_RUNES" not in blue_particle
construction_particles = client_source.split("private static void constructionParticles(", 1)[1].split("private static void impactParticles(", 1)[0]
assert "mc.level.addParticle(" not in construction_particles, "构建星屑必须统一经带淡出配色的入口"
assert construction_particles.count("blueConstructionParticle(mc,") == 3
assert construction_particles.count("satelliteConstructionParticle(mc,") == 1, "只保留飞行符文伴火，不持续喷出小阵碎屑"
# 只从小阵吸收白色符文：伴随火花及几何拖尾均沿用来源色，空气分支彻底移除。
construction = (client.parent / "RitualConstruction.java").read_text(encoding="utf-8")
assert "airRune" not in construction + renderer + client_source
assert "AIR_RUNE_COUNT" not in construction + renderer + client_source
assert "AIR_FLIGHT_TICKS" not in construction + renderer + client_source
assert "runeSpark(mc, visual, age, satellite, point, next);" in client_source
rune_spark = client_source.split("private static void runeSpark(", 1)[1].split("private static void satelliteParticles(", 1)[0]
assert "satelliteConstructionParticle(mc, visual, age, satellite, ParticleTypes.ELECTRIC_SPARK" in rune_spark
assert "blueConstructionParticle" not in rune_spark
trail = renderer.split("private static void runeTrail(", 1)[1].split("private static void drawLink(", 1)[0]
assert "int rgb = RitualSatelliteStyle.color(satellite);" in trail
assert "alpha * step / 9, rgb)" in trail
line_quad = renderer.split("private static void lineQuad(", 1)[1].split("private static void arc(", 1)[0]
assert line_quad.count("tinted(out, m,") == 4 and line_quad.count("alpha, rgb);") == 4
# 连线、阵心与星形连接共用新的注能边界，不沿用旧的构建结束时间。
assert "SATELLITE_BUILD_TICKS" not in renderer + client_source
assert "RitualTimeline.CHANNEL_START_TICK" in renderer and "RitualTimeline.CHANNEL_START_TICK" in client_source
satellite_particle = client_source.split("private static void satelliteConstructionParticle(", 1)[1].split("private static void channelCenterParticles(", 1)[0]
assert "int rgb = RitualSatelliteStyle.color(index);" in satellite_particle
assert "mc.particleEngine.createParticle(type, x, y, z, dx, dy, dz)" in satellite_particle
assert "particle.setColor(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);" in satellite_particle
assert "animated.setFadeColor(rgb)" in satellite_particle, "小阵星屑淡出不能回蓝或变白"
assert "SATELLITE_DUST" not in client_source
assert "Math.min(particle.getLifetime(), 8)" in satellite_particle, "飞行伴火限制寿命，小阵同色光点走独立几何"
particles = client_source.split("private static void particles(", 1)[1].split("private static void blueConstructionParticle(", 1)[0]
beam_particles = particles.split("if (beam) {", 1)[1].split("} else {", 1)[0]
assert "purpleBeamParticle(mc, i % 3 == 0 ? ParticleTypes.END_ROD : BEAM_DUST," in beam_particles
assert "mc.level.addParticle(" not in particles, "光柱与旧阵分别经过独立配色入口"
purple_particle = client_source.split("private static void purpleBeamParticle(", 1)[1].split("private static void trackPreviousSealParticle(", 1)[0]
assert "int rgb = RitualGrandSeal.BEAM_COLOR;" in purple_particle
assert "particle.setColor(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);" in purple_particle
assert "animated.setFadeColor(rgb)" in purple_particle, "光柱星屑淡出必须保持紫色"
assert "trackPreviousSealParticle(visual," not in purple_particle
beam_dust = client_source.split("DustParticleOptions BEAM_DUST =", 1)[1].split("private static ClientLevel world", 1)[0]
assert beam_dust.count("RitualGrandSeal.BEAM_COLOR") == 3
assert particles.count("blueConstructionParticle(mc,") == 3
impact_particles = client_source.split("private static void impactParticles(", 1)[1].split("private static void impact(", 1)[0]
assert "blueConstructionParticle(" not in impact_particles, "爆炸粒子不改色"
assert "ParticleTypes.FLASH" in impact_particles
# 白屏只在帧末绘制一次，不能依赖受F1控制的GUI事件；震荡仍在独立镜头事件中执行。
assert "RenderGuiEvent" not in client_source and "RenderGuiOverlayEvent" not in client_source
flash_source = client_source.split("public static void flash(TickEvent.RenderTickEvent event)", 1)[1].split("@SubscribeEvent", 1)[0]
assert "event.phase != TickEvent.Phase.END" in flash_source
assert "mc.level == null || mc.player == null || mc.noRender" in flash_source
assert "mc.isPaused() ? 0 : event.renderTickTime" in flash_source
assert "RitualTimeline.flashAlpha(elapsed)" in flash_source
assert "hideGui" not in flash_source and "SCENES" not in flash_source
assert "RenderSystem.getProjectionMatrix()" in flash_source
assert "VertexSorting.ORTHOGRAPHIC_Z" in flash_source
assert "modelView.setIdentity();" in flash_source
assert "RenderSystem.setShaderColor(1, 1, 1, 1);" in flash_source
assert flash_source.count("graphics.fill(") == 1 and "graphics.flush();" in flash_source
assert "finally" in flash_source and "modelView.popPose();" in flash_source
assert "RenderSystem.setProjectionMatrix(projection, sorting);" in flash_source
shake_source = client_source.split("public static void shake(ViewportEvent.ComputeCameraAngles event)", 1)[1].split("private static float distanceVolume(", 1)[0]
assert "mc.options.hideGui" not in shake_source and "SCENES" not in shake_source
assert "RitualTimeline.shockStrength(elapsed)" in shake_source
assert all(f"event.set{angle}(" in shake_source for angle in ("Yaw", "Pitch", "Roll"))
# F1切换和场景清理均不得重置冲击时钟，只有新冲击、退出及切换世界会更新它。
assert client_source.count("shockStarted =") == 3
assert "shockStarted = ticks;" in client_source
assert "shockStarted = -1000;" in client_source.split("private static void clear()", 1)[1]
# 服务器、几何光柱、环流和粒子必须共同使用独立发射边界，不挪动构建完成时间。
assert "boolean beam = age >= RitualTimeline.BEAM_START_TICK;" in particles
assert "age >= RitualTimeline.BUILD_TICKS" not in renderer
assert "float radius = RitualFinale.beamRadius(age);" in renderer
assert "age < RitualTimeline.BUILD_TICKS" in renderer
# 后续服务器边界已统一顺延1740刻；下面旧接线断言按相同名称检查。
server_source = (client.parent / "RitualServer.java").read_text(encoding="utf-8").replace("RitualSequence.", "RitualTimeline.")
assert "age == RitualTimeline.BEAM_START_TICK" in server_source
assert "age == RitualTimeline.CHANNEL_START_TICK" in server_source
assert 'now - scene.started < RitualTimeline.CHANNEL_START_TICK ? "八阵待机"' in server_source
assert 'now - scene.started < RitualTimeline.GRAND_START_TICK ? "主阵蓄能"' in server_source
assert 'now - scene.started < RitualTimeline.GRAND_COMPLETE_TICK ? "巨型阵展开"' in server_source
assert 'now - scene.started < RitualTimeline.BEAM_START_TICK ? "巨型阵旋转待击"' in server_source
assert "age == RitualTimeline.GRAND_START_TICK" in server_source
assert "age == RitualTimeline.GRAND_COMPLETE_TICK" in server_source
assert "drawGrandSeal(color, pose, visual, age, farFade);" in renderer
grand_source = renderer.split("private static void drawGrandSeal(", 1)[1].split("private static void glyph(", 1)[0]
assert "RitualGrandSeal.layers()" in grand_source
assert "RitualTimeline.grandHeight(visual.sealHeight)" in grand_source
assert "RitualTimeline.grandScale(age)" in grand_source
assert "if (layer.rotating())" in grand_source and "RitualTimeline.grandRotationDegrees(age)" in grand_source
assert "RitualGrandSeal.CORE_COLOR" in grand_source and "RitualGrandSeal.GLOW_COLOR" in grand_source
assert "seal(" not in grand_source and "FLYING_RUNES" not in grand_source
# 光柱几何、流环与粒子共用巨型阵高度；触地与全服冲击仍用旧的绝对时刻。
assert "float top = RitualTimeline.grandHeight(visual.sealHeight);" in renderer
assert "float beamTop = RitualTimeline.grandHeight(visual.sealHeight);" in renderer
assert "float beamTop = RitualTimeline.grandHeight(visual.sealHeight);" in client_source
assert "age >= RitualTimeline.IMPACT_TICK && IMPACT_SENT.add(scene.id)" in server_source
# 旧阵渐隐覆盖主阵、八阵、连线及星屑；光柱环流独立，不能随旧阵一同消失。
main_seal = renderer.split("private static void drawSeal(", 1)[1].split("private static void drawGrandSeal(", 1)[0]
charge_rings = renderer.split("private static void drawChargeRings(", 1)[1].split("private static void drawBeamRings(", 1)[0]
beam_rings = renderer.split("private static void drawBeamRings(", 1)[1].split("private static void drawSatellite(", 1)[0]
beam_geometry = renderer.split("private static void drawBeam(", 1)[1].split("private static void drawFragments(", 1)[0]
for old_effect in (main_seal, charge_rings):
    assert "RitualTimeline.previousSealsAlpha(age)" in old_effect
    assert "previous <= 0" in old_effect
assert "IMPACT_TICK" not in main_seal, "触地时不得闪回已消散的主阵"
assert "drawBeamRings(color, pose, visual, age, farFade);" in renderer
assert "previousSealsAlpha" not in beam_rings + beam_geometry + grand_source
assert "RitualTimeline.BEAM_RADIUS - 0.3F" in beam_rings
assert "float radius = RitualFinale.beamRadius(age);" in beam_geometry
beam_mesh = (client / 'RitualBeamRenderer.java').read_text()
solid_mesh = beam_mesh.split('static void solid(', 1)[1].split('static void glow(', 1)[0]
assert 'RitualBeamRenderer.solid(out, pose.last().pose(), bottom, top, radius)' in beam_geometry
assert 'cap(out, matrix, ax, az, bx, bz, bottom)' in solid_mesh and 'cap(out, matrix, ax, az, bx, bz, top)' in solid_mesh
assert 'int color = RitualFinale.BEAM_COLOR;' in beam_mesh
assert "RitualGrandSeal.BEAM_CORE_COLOR" not in beam_geometry + beam_mesh, "不保留浅色十字芯"
assert solid_mesh.count(', 1);') == 8, '柱身和两端的每个顶点必须完全不透明'
assert "tex(" not in beam_geometry and "alpha" not in beam_geometry, "柱身每个顶点都完全不透明"
assert "RitualGrandSeal.BEAM_COLOR" in beam_rings
# r35柱体为无纹理纯紫实体，不再复用旧半透明图集；蓝色主阵与冲击碎片独立。
assert "drawBeam(texture," not in renderer
assert "drawBeam(beam, pose, visual, age, farFade);" in renderer
assert "BUFFERS.getBuffer(RitualRenderTypes.PURPLE_BEAM)" in renderer
assert "BUFFERS.endBatch(RitualRenderTypes.PURPLE_BEAM);" in renderer
assert "drawFragments(texture, pose, visual, age, farFade);" in renderer
beam_type = render_types.split("private static RenderType solidBeam(", 1)[1].split("static final RenderType EARTH_RUNES", 1)[0]
assert 'new ShaderStateShard(() -> opaqueBeamShader)' in beam_type
opaque_fragment = (shader_dir / 'opaque_beam.fsh').read_text()
assert 'fragColor = vec4(beamColor, 1.0)' in opaque_fragment
assert '"blend"' not in (shader_dir / 'opaque_beam.json').read_text(), '不透明着色器不得重新开启透明混合'
assert "NO_TRANSPARENCY" in beam_type and "COLOR_DEPTH_WRITE" in beam_type
assert "TextureStateShard" not in beam_type
assert "setDepthTestState(LEQUAL_DEPTH_TEST)" in beam_type
assert "seal(out, matrix, frame, radius, y, alpha, 0xFFFFFF);" in renderer
assert "pose.translate(" not in beam_geometry + beam_rings, "光柱不能偏离巨型阵总圆心"
assert "if (!beam && (previous <= 0 || age >= RitualTimeline.GRAND_COMPLETE_TICK)) return;" in particles
assert "RitualTimeline.BEAM_RADIUS - 0.2" in particles
assert client_source.count("trackPreviousSealParticle(visual, particle, age);") == 2
assert "RitualTimeline.previousParticleLifetime(age, particle.getLifetime())" in client_source
assert "visual.previousSealParticles.removeIf" in client_source
assert "if (age >= RitualTimeline.PREVIOUS_SEALS_END_TICK) particle.remove();" in client_source
assert client_source.index("visual.previousSealParticles.removeIf") < client_source.index("boolean particleRange")
assert "for (Particle particle : previousSealParticles) particle.remove();" in client_source
# r47取消光柱落点净空，服务端不再按柱体截面扫描地形或边缘区块。
assert "clearance(" not in server_source
assert "getCollisionShape(" not in server_source
assert "RitualTimeline.BEAM_RADIUS" not in server_source
assert "六格" not in server_source + renderer
# 预约只存在服务端队列；不能同步负年龄、提前播放环境音或触发全服冲击。
assert 'Commands.literal("goctimedeploy")' in server_source
command = server_source.split('Commands.literal("goctimedeploy")', 1)[1].split("private static RequiredArgumentBuilder", 1)[0]
assert '.requires(source -> source.hasPermission(2))' in command
assert 'IntegerArgumentType.integer(0)' in command
assert 'coordinates(false, true)' in command and 'coordinates(true, true)' in command
assert 'Commands.literal("status")' in command and 'Commands.literal("clear")' in command
submit = server_source.split('private static int deploy(', 1)[1].split('private static void checkCooldown(', 1)[0]
assert 'Vec3Argument.getVec3(context, "position")' in submit, "相对与局部坐标必须在预约时锁定"
assert 'ACTIVE.size() + PENDING.size() >= RitualConfig.MAX_ACTIVE.get()' in submit
assert 'PENDING.contains(key)' in submit, "同一落点的即时部署不能抢占预约"
waiting = submit.split('if (delay > 0) {', 1)[1].split('} else {', 1)[0]
assert 'PENDING.schedule(' in waiting
assert 'start(' not in waiting and 'syncAll(' not in waiting and 'ACTIVE.add(' not in waiting
startup = server_source.split('private static boolean startPending(', 1)[1].split('private static void notifyRequester(', 1)[0]
assert 'PENDING.pollDue(now)' in startup
assert 'prepare(level, pending.position, pending.mode, pending.height, pending.options)' in startup
assert 'start(level, pending.position, prepared, now)' in startup, "到期后从年龄0完整启动"
assert 'catch (CommandSyntaxException exception)' in startup, "失效预约不能打断服务器 tick"
assert 'server.getLevel(key.dimension)' in startup and 'checkCooldown(key, now)' in startup
assert 'PENDING.removeIf(key -> key.dimension.equals(source.getLevel().dimension()))' in server_source
assert 'PENDING.clear();' in server_source.split('public static void stopped(', 1)[1]
sync_source = server_source.split('private static void sync(ServerPlayer player)', 1)[1].split('@SubscribeEvent', 1)[0]
assert 'PENDING' not in sync_source, "倒计时不能被发送成活动场景"
assert 'if (started || expired || impact || phaseChanged || now % 20 == 0) syncAll(server);' in server_source
# 构建专用贴图必须透明、有效且实际接入两个独立渲染批次。
rune = Image.open(ASSETS / "textures/effect/construction_rune.png")
assert rune.mode == "RGBA" and rune.size == (32, 32)
rune_alpha = rune.getchannel("A")
assert rune_alpha.getpixel((0, 0)) == 0 and rune_alpha.getpixel((31, 31)) == 0
assert sum(rune_alpha.histogram()[128:]) > 40, "新符印不能是空白"
assert rune_alpha.histogram()[0] > 32 * 32 * 0.5, "独立符印应有足够透明留白"
assert '"textures/effect/construction_rune.png"' in render_types
assert render_types.count("new TextureStateShard(CONSTRUCTION_RUNE, false, false)") == 2
assert "BUFFERS.getBuffer(RitualRenderTypes.ETCHING_RUNES)" in renderer
assert "BUFFERS.endBatch(RitualRenderTypes.ETCHING_RUNES)" in renderer
assert "225.5F / 2048" not in renderer, "构建符文不能继续裁剪原图集"
# 小阵固定线条使用八色独立几何，不能再叠上同一个蓝色主阵贴图或统一圆环。
seal_source = renderer.split("private static void drawSeal(", 1)[1].split("private static void drawGrandSeal(", 1)[0]
assert "satelliteProgress" not in seal_source and "progressiveSeal" not in renderer
satellite_source = renderer.split("private static void drawSatellite(", 1)[1].split("private static void drawChannelCenter(", 1)[0]
assert "RitualSatelliteStyle.color(index)" in satellite_source
assert "RitualSatelliteStyle.paths(index)" in satellite_source
assert "RitualSatelliteStyle.radius(index)" in satellite_source
assert "path.reveal(progress)" in satellite_source and "path.sample(reveal)" in satellite_source
assert "seal(" not in satellite_source and "ring(" not in satellite_source
assert "RitualTimeline.SATELLITE_RADIUS" not in renderer + client_source
satellite_particles = client_source.split("private static void satelliteParticles(", 1)[1].split("private static void impactParticles(", 1)[0]
local_motes = renderer.split("private static void drawSatelliteMotes(", 1)[1].split("private static void glyph(", 1)[0]
assert "RitualSatelliteStyle.outline(index)" in local_motes and "path.sample(build < 1 ? reveal : phase)" in local_motes
assert "RitualSatelliteStyle.color(index)" in local_motes, "局部固定光点仍沿真实阵纹且保持来源色"
assert satellite_particles.count("blueConstructionParticle(mc,") == 1, "仅通往主阵的输能光流保留蓝色"
assert "satelliteConstructionParticle(mc, visual, age, i," not in satellite_particles
assert "ParticleTypes.END_ROD : SATELLITE_DUST[i]" not in satellite_particles
# 小阵刻写符印在自己的构建期绘制，而非受30秒后主阵构建开关控制。
assert renderer.index("drawSatelliteGlyphs(etchingRunes, pose, visual, age, farFade);") < renderer.index("if (RitualConstruction.constructionAlpha(age) > 0)")
glyphs = renderer.split("private static void drawSatelliteGlyphs(", 1)[1].split("private static void drawEtchingGlyphs(", 1)[0]
assert "int rgb = RitualSatelliteStyle.color(index);" in glyphs
assert "RitualSatelliteDynamics.etchingAlpha(age, index, path)" in glyphs
assert "RitualSatelliteDynamics.orbitGlyph(age, index, slot, room)" in glyphs
assert "strength * 0.75F, rgb)" in glyphs
assert "FLYING_RUNES" not in glyphs
assert "glowLine(" not in satellite_source, "小阵光笔不能回退到蓝色通用光线"
for method in ("readyAlpha", "flowPhase", "echoPhase", "completionAlpha", "completionPhase", "pulseEnvelope"):
    assert f"RitualSatelliteDynamics.{method}(" in satellite_source
assert "satelliteWindow(" in satellite_source, "轮廓流星必须沿真实折线路径"
assert "Math.max(0, visual.ceiling - y - 0.08F)" in renderer, "小阵浮升效果限制在顶部余量内"
# 彩色刻写和白色飞行分别着色，复用原透明符印，不改主阵图集。
etching = json.loads((shader_dir / "etching_rune.json").read_text(encoding="utf-8"))
for stage, extension in (("vertex", ".vsh"), ("fragment", ".fsh")):
    namespace, name = etching[stage].split(":")
    assert namespace == ASSETS.name and (shader_dir / (name + extension)).is_file()
assert etching["attributes"] == shader["attributes"] and etching["samplers"] == shader["samplers"]
for uniform in etching["uniforms"]:
    assert len(uniform["values"]) == uniform["count"]
etching_fragment = (shader_dir / "etching_rune.fsh").read_text(encoding="utf-8")
assert "texture(Sampler0, texCoord0).a * vertexColor.a * ColorModulator.a" in etching_fragment
assert "fragColor = vec4(vertexColor.rgb * ColorModulator.rgb, alpha);" in etching_fragment
assert "shader -> etchingRuneShader = shader" in render_types
etching_type = render_types.split("static final RenderType ETCHING_RUNES =", 1)[1].split("private static ShaderInstance flyingRuneShader", 1)[0]
assert "new ShaderStateShard(() -> etchingRuneShader)" in etching_type
assert "new ShaderStateShard(() -> flyingRuneShader)" not in etching_type
print("资源与接线检查通过：移除空气符文、小阵来源彩色星火及拖尾、延后注能、八色刻写动态、白色飞行符文隔离、主阵蓝色、F1白屏震荡及延迟预约。")
