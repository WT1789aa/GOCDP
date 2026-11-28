package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConfig;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualNetwork;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandSeal;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSequence;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualPrelude;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualFocus;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualRuneOrbits;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualFinale;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class RitualClient {
    static final Map<UUID, Visual> SCENES = new HashMap<>();
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.15F, 0.55F, 1.0F), 0.8F);
    private static final DustParticleOptions CHANNEL_PURPLE = new DustParticleOptions(new Vector3f(0.58F, 0.2F, 1.0F), 0.8F);
    private static final DustParticleOptions BEAM_DUST = new DustParticleOptions(new Vector3f(
            ((RitualGrandSeal.BEAM_COLOR >> 16) & 255) / 255.0F,
            ((RitualGrandSeal.BEAM_COLOR >> 8) & 255) / 255.0F,
            (RitualGrandSeal.BEAM_COLOR & 255) / 255.0F), 0.8F);
    private static ClientLevel world;
    private static long ticks;
    private static long shockStarted = -1000;
    private static final Map<UUID, Long> RECENT_IMPACTS = new HashMap<>();
    private static final List<SoundInstance> IMPACT_SOUNDS = new ArrayList<>();
    private record TremorClock(int age, long received) {
        float age(float partial) { return age + Math.min(25, ticks - received + partial); }
    }
    private static final Map<UUID, TremorClock> TREMORS = new HashMap<>();

    private static void tremors(RitualNetwork.Tremors packet) {
        TREMORS.clear();
        for (RitualNetwork.Tremor scene : packet.scenes())
            TREMORS.put(scene.id(), new TremorClock(scene.age(), ticks));
    }

    @Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                RitualNetwork.clientReceiver = RitualClient::accept;
                RitualNetwork.impactReceiver = RitualClient::impact;
                RitualNetwork.tremorReceiver = RitualClient::tremors;
                RitualNetwork.cameraReceiver = RitualCameraClient::accept;
            });
        }
    }

    static final class Visual {
        final UUID id;
        final Vec3 origin;
        final boolean ground;
        final float clearHeight;
        final float sealHeight;
        final float ceiling;
        final AABB bounds;
        final List<SoundInstance> accents = new ArrayList<>();
        final List<Particle> previousSealParticles = new ArrayList<>();
        final Float[] earthGround = new Float[RitualRuneOrbits.EARTH_RUNES];

        float earthGround(int slot) {
            if (earthGround[slot] != null) return earthGround[slot];
            ClientLevel level = Minecraft.getInstance().level;
            Point anchor = RitualRuneOrbits.earthAnchor(slot);
            double x = origin.x + anchor.x(), z = origin.z + anchor.z();
            if (level == null || !level.hasChunkAt(BlockPos.containing(x, origin.y, z))) return Float.NaN;
            Vec3 from = new Vec3(x, Math.min(level.getMaxBuildHeight() - 0.01, origin.y + 12), z);
            Vec3 to = new Vec3(x, level.getMinBuildHeight(), z);
            var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, null));
            float height = hit.getType() == HitResult.Type.MISS ? Float.NaN : (float) (hit.getLocation().y - origin.y);
            earthGround[slot] = height;
            return height;
        }
        long received;
        int baseAge;
        float previousAge;
        float previousSceneAge;
        Ambient ambient;

        Visual(RitualNetwork.Scene scene) {
            id = scene.id();
            origin = new Vec3(scene.x(), scene.y(), scene.z());
            ground = scene.ground();
            clearHeight = scene.clearHeight();
            sealHeight = scene.sealHeight();
            // 仅用场景自身的保守上界留足特效空间，不再读取维度顶部压缩阵面和轨迹。
            ceiling = RitualSequence.sceneTop(sealHeight);
            float radius = RitualTimeline.SCENE_RADIUS;
            bounds = new AABB(origin.x - radius, Minecraft.getInstance().level.getMinBuildHeight(), origin.z - radius,
                    origin.x + radius, origin.y + RitualSequence.sceneTop(sealHeight),
                    origin.z + radius);
            update(scene);
            previousSceneAge = scene.age();
            previousAge = RitualSequence.originalAge(scene.age());
        }

        double distanceSquared(Vec3 point) {
            return RitualTimeline.axisDistanceSquared(point.x - origin.x, point.y - origin.y,
                    point.z - origin.z, sealHeight);
        }

        double sceneDistanceSquared(Vec3 point) {
            return RitualSequence.sceneDistanceSquared(point.x - origin.x, point.y - origin.y,
                    point.z - origin.z, sealHeight);
        }

        float satelliteHeight(float age, int index) {
            return RitualTimeline.satelliteHeight(age, index, sealHeight, ceiling);
        }

        void update(RitualNetwork.Scene scene) {
            baseAge = scene.age();
            received = ticks;
        }

        float age(float partial) {
            return RitualSequence.originalAge(sceneAge(partial));
        }

        float sceneAge(float partial) {
            // 心跳每秒校时，遇到服务器卡顿最多向前外推25刻，不在客户端提前播完整场事件。
            return baseAge + Math.min(25.0F, ticks - received + partial);
        }

        void close() {
            Minecraft mc = Minecraft.getInstance();
            if (ambient != null) {
                ambient.finish();
                mc.getSoundManager().stop(ambient);
                ambient = null;
            }
            for (SoundInstance sound : accents) mc.getSoundManager().stop(sound);
            accents.clear();
            for (Particle particle : previousSealParticles) particle.remove();
            previousSealParticles.clear();
        }
    }

    private static void accept(RitualNetwork.Snapshot snapshot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().location().equals(snapshot.dimension())) return;
        if (world != mc.level) {
            clear();
            world = mc.level;
        }
        Set<UUID> retained = new HashSet<>();
        for (RitualNetwork.Scene scene : snapshot.scenes()) {
            retained.add(scene.id());
            Visual visual = SCENES.get(scene.id());
            if (visual == null) SCENES.put(scene.id(), new Visual(scene));
            else visual.update(scene);
        }
        Iterator<Visual> iterator = SCENES.values().iterator();
        while (iterator.hasNext()) {
            Visual visual = iterator.next();
            if (!retained.contains(visual.id)) {
                visual.close();
                iterator.remove();
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world || mc.player == null) {
            clear();
            world = mc.level;
            return;
        }
        if (mc.isPaused()) return;
        ticks++;
        TREMORS.entrySet().removeIf(entry -> ticks - entry.getValue().received() > 100
                || entry.getValue().age(0) >= RitualFinale.SHAKE_END);
        RECENT_IMPACTS.entrySet().removeIf(entry -> ticks - entry.getValue() > 200);
        IMPACT_SOUNDS.removeIf(sound -> !mc.getSoundManager().isActive(sound));
        Iterator<Visual> iterator = SCENES.values().iterator();
        while (iterator.hasNext()) {
            Visual visual = iterator.next();
            float age = visual.age(0);
            if (age >= RitualTimeline.TOTAL_TICKS || ticks - visual.received > 100) {
                visual.close();
                iterator.remove();
                continue;
            }
            double distanceSquared = visual.distanceSquared(mc.player.position());
            boolean near = distanceSquared <= 64 * 64;
            if (near && RitualConfig.SOUND.get() && distanceVolume(visual) > 0.001F
                    && age < RitualTimeline.BEAM_START_TICK) {
                if (visual.ambient == null || visual.ambient.isStopped()) {
                    visual.ambient = new Ambient(visual);
                    mc.getSoundManager().play(visual.ambient);
                }
            } else if (visual.ambient != null) {
                visual.ambient.finish();
                mc.getSoundManager().stop(visual.ambient);
                visual.ambient = null;
            }
            if (near && RitualConfig.SOUND.get()) {
                float sceneAge = visual.sceneAge(0);
                for (int boundary : new int[]{RitualPrelude.SEED_COMPLETE, RitualPrelude.RISE_START,
                        RitualPrelude.LARGE_COMPLETE, RitualPrelude.UNFOLD_START, RitualPrelude.UNFOLD_COMPLETE}) {
                    if (visual.previousSceneAge < boundary && sceneAge >= boundary) {
                        accent(visual, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, boundary >= RitualPrelude.UNFOLD_START ? 0.5F : 0.8F);
                        if (boundary == RitualPrelude.UNFOLD_START) accent(visual, SoundEvents.BEACON_ACTIVATE, 0.8F, 0.5F);
                    }
                }
                if (visual.previousAge < RitualTimeline.SUMMON_TICKS && age >= RitualTimeline.SUMMON_TICKS) {
                    accent(visual, SoundEvents.BEACON_ACTIVATE, 1.0F, 0.55F);
                    accent(visual, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 0.6F);
                }
                if (visual.previousAge < RitualTimeline.BUILD_TICKS && age >= RitualTimeline.BUILD_TICKS) {
                    accent(visual, SoundEvents.BEACON_POWER_SELECT, 0.75F, 0.7F);
                }
                if (visual.previousAge < RitualTimeline.IMPACT_TICK && age >= RitualTimeline.IMPACT_TICK) {
                    accent(visual, SoundEvents.BEACON_ACTIVATE, 0.9F, 0.7F);
                    accent(visual, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 0.6F);
                }
            }
            // 不依赖距离或粒子设置执行清理；处理校时跨过消散边界及中途关闭粒子的情况。
            visual.previousSealParticles.removeIf(particle -> {
                if (age >= RitualTimeline.PREVIOUS_SEALS_END_TICK) particle.remove();
                return !particle.isAlive();
            });
            boolean particleRange = visual.sceneDistanceSquared(mc.player.position()) <= 128 * 128;
            if (particleRange && RitualConfig.PARTICLES.get()
                    && mc.options.particles().get() != ParticleStatus.MINIMAL) {
                boolean reduced = mc.options.particles().get() == ParticleStatus.DECREASED;
                int count = reduced ? 40 : 160;
                if (age >= 0) particles(mc, visual, age, count);
                if (visual.previousAge < RitualTimeline.IMPACT_TICK && age >= RitualTimeline.IMPACT_TICK) {
                    impactParticles(mc, visual, reduced ? 160 : 480);
                }
            }
            visual.previousAge = Math.max(visual.previousAge, age);
            visual.previousSceneAge = Math.max(visual.previousSceneAge, visual.sceneAge(0));
        }
    }

    private static void particles(Minecraft mc, Visual visual, float age, int count) {
        RandomSource random = mc.level.random;
        if (age >= RitualTimeline.IMPACT_TICK + 40) return;
        float build = RitualTimeline.mainProgress(age);
        boolean beam = age >= RitualTimeline.BEAM_START_TICK;
        float previous = RitualTimeline.previousSealsAlpha(age);
        // 交接消散由有界轮廓星点接管，停止持续喷出构建星屑，避免两套效果叠成雾。
        if (!beam && (previous <= 0 || age >= RitualTimeline.GRAND_COMPLETE_TICK)) return;
        if (!beam) {
            satelliteParticles(mc, visual, age, count);
            channelCenterParticles(mc, visual, age, count);
        }
        if (age < RitualTimeline.SUMMON_TICKS) return;
        if (!beam) constructionParticles(mc, visual, age, count);
        for (int i = 0; i < count; i++) {
            if (!beam && random.nextFloat() >= previous) continue;
            double angle = i * Math.PI * 2 / count + age * 0.045;
            double radius = beam ? RitualTimeline.BEAM_RADIUS - 0.2 : 37 + 5 * random.nextDouble();
            double x = visual.origin.x + Math.cos(angle) * radius;
            double z = visual.origin.z + Math.sin(angle) * radius;
            float beamTop = RitualTimeline.grandHeight(visual.sealHeight);
            double bottom = RitualTimeline.beamBottom(age, beamTop);
            double y = visual.origin.y + 0.08 + (beam
                    ? bottom + random.nextDouble() * (beamTop - bottom)
                    : visual.sealHeight - random.nextDouble() * Math.min(1.5, visual.sealHeight));
            if (beam) {
                // 随柱星屑从出生到淡出均为紫色；不改变早期蓝色构建或触地爆散。
                purpleBeamParticle(mc, i % 3 == 0 ? ParticleTypes.END_ROD : BEAM_DUST,
                        x, y, z, -Math.sin(angle) * 0.08, -1.4, Math.cos(angle) * 0.08);
            } else {
                blueConstructionParticle(mc, visual, age, i % 3 == 0 ? ParticleTypes.END_ROD : DUST,
                        x, y, z, -Math.sin(angle) * 0.08, 0.015, Math.cos(angle) * 0.08);
            }
            if (!beam && i % 2 == 0) {
                // 切向流星留在外围，避免飞过主阵中心形成蓝色雾团。
                double speed = build > 0.8 ? 0.22 : 0.14;
                blueConstructionParticle(mc, visual, age, ParticleTypes.ELECTRIC_SPARK, x, y, z,
                        -Math.sin(angle) * speed, -0.01, Math.cos(angle) * speed);
            }
            if (!beam && i % 4 == 0) {
                double phase = (age * 0.013 + i / (double) count) % 1;
                double spiral = phase * Math.PI * 4 + age * 0.04;
                double spiralRadius = 39 + (1 - phase) * 5;
                double rise = Math.min(12, Math.max(0, visual.ceiling - visual.sealHeight));
                blueConstructionParticle(mc, visual, age, ParticleTypes.END_ROD,
                        visual.origin.x + Math.cos(spiral) * spiralRadius,
                        visual.origin.y + visual.sealHeight + Math.sin(phase * Math.PI) * rise + 0.08,
                        visual.origin.z + Math.sin(spiral) * spiralRadius,
                        -Math.sin(spiral) * 0.12, -0.025, Math.cos(spiral) * 0.12);
            }
        }
    }

    /** 光柱粒子独立配色，不受已消散旧阵的寿命跟踪影响。 */
    private static void purpleBeamParticle(Minecraft mc, ParticleOptions type,
                                            double x, double y, double z, double dx, double dy, double dz) {
        Particle particle = mc.particleEngine.createParticle(type, x, y, z, dx, dy, dz);
        if (particle == null) return;
        int rgb = RitualGrandSeal.BEAM_COLOR;
        particle.setColor(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
        if (particle instanceof SimpleAnimatedParticle animated) animated.setFadeColor(rgb);
    }

    /** 仅缩短交接附近旧阵星屑的余寿，其他阶段保留原有寿命。 */
    private static void trackPreviousSealParticle(Visual visual, Particle particle, float age) {
        int lifetime = RitualTimeline.previousParticleLifetime(age, particle.getLifetime());
        if (lifetime <= 0) {
            particle.remove();
            return;
        }
        particle.setLifetime(lifetime);
        visual.previousSealParticles.add(particle);
    }

    /** 构建星屑沿用蓝色；飞行符文由独立着色器绘制。 */
    private static void blueConstructionParticle(Minecraft mc, Visual visual, float age, ParticleOptions type,
                                                  double x, double y, double z,
                                                  double dx, double dy, double dz) {
        // 调用方已统一按模组开关、粒子质量及场景距离限流。
        Particle particle = mc.particleEngine.createParticle(type, x, y, z, dx, dy, dz);
        if (particle == null) return;
        trackPreviousSealParticle(visual, particle, age);
        if (age >= RitualTimeline.SUMMON_TICKS) particle.setLifetime(Math.min(particle.getLifetime(), 16));
        particle.setColor(0.15F, 0.55F, 1.0F);
        if (particle instanceof SimpleAnimatedParticle animated) {
            // END_ROD 后半寿命会向淡出色插值，必须同步染蓝，避免再次变成灰白色。
            animated.setFadeColor(0x268CFF);
        }
    }

    /** 小阵局部星屑和飞行符文伴随星火全寿命沿用来源阵色；符文本体仍白色。 */
    private static void satelliteConstructionParticle(Minecraft mc, Visual visual, float age, int index, ParticleOptions type,
                                                       double x, double y, double z,
                                                       double dx, double dy, double dz) {
        int rgb = RitualSatelliteStyle.color(index);
        Particle particle = mc.particleEngine.createParticle(type, x, y, z, dx, dy, dz);
        if (particle == null) return;
        trackPreviousSealParticle(visual, particle, age);
        // 飞行符文伴火也短寿，不能在旋转小阵经过的位置堆成星尘墙。
        particle.setLifetime(Math.min(particle.getLifetime(), 8));
        particle.setColor(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
        if (particle instanceof SimpleAnimatedParticle animated) animated.setFadeColor(rgb);
    }

    private static void channelCenterParticles(Minecraft mc, Visual visual, float age, int count) {
        float alpha = RitualTimeline.channelCenterAlpha(age);
        if (alpha <= 0) return;
        // 每组十颗固定九蓝一紫，与光带共用采样轨迹，不在构建小阵期间提前出现。
        int groups = Math.round((count < 100 ? 2 : 8) * alpha * RitualFocus.spiralStrength(age));
        for (int group = 0; group < groups; group++) {
            for (int j = 0; j < 10; j++) {
                int slot = group * 10 + j;
                float phase = RitualConstruction.fraction((age - RitualTimeline.CHANNEL_START_TICK) / 64
                        + slot * 0.618034F);
                Point point = j < 7
                        ? RitualConstruction.channelSpiral(age, slot % RitualTimeline.SATELLITE_COUNT,
                                phase, visual.sealHeight, visual.ceiling)
                        : RitualConstruction.channelOrbit(age, slot % 3, phase, visual.sealHeight, visual.ceiling);
                mc.level.addParticle(j == 9 ? CHANNEL_PURPLE : DUST, true,
                        visual.origin.x + point.x(), visual.origin.y + point.y() + 0.08,
                        visual.origin.z + point.z(), 0, 0, 0);
            }
        }
    }

    private static void constructionParticles(Minecraft mc, Visual visual, float age, int count) {
        float strength = RitualConstruction.constructionAlpha(age);
        if (strength <= 0) return;
        float build = RitualTimeline.mainProgress(age);
        int stride = count < 100 ? 3 : 1;
        for (int lane = 0; lane < RitualConstruction.TRACE_COUNT; lane += stride) {
            Point point = RitualConstruction.tip(build, lane, RitualTimeline.RADIUS);
            double x = visual.origin.x + point.x(), z = visual.origin.z + point.z();
            double y = visual.origin.y + visual.sealHeight + 0.08;
            if (mc.level.random.nextFloat() > strength) continue;
            // 刻写位置的星火与法阵上的光笔尖共用采样点。
            blueConstructionParticle(mc, visual, age, ParticleTypes.END_ROD, x, y, z,
                    (mc.level.random.nextDouble() - 0.5) * 0.1,
                    visual.ceiling - visual.sealHeight < 1 ? -0.04 : 0.04,
                    (mc.level.random.nextDouble() - 0.5) * 0.1);
            blueConstructionParticle(mc, visual, age, ParticleTypes.ELECTRIC_SPARK, x, y, z,
                    (mc.level.random.nextDouble() - 0.5) * 0.28, -0.015,
                    (mc.level.random.nextDouble() - 0.5) * 0.28);
        }
        // 飞行符印由渲染器确定性绘制；真实粒子仅负责细碎星屑，不决定汇入路径。
        for (int satellite = 0; satellite < RitualTimeline.SATELLITE_COUNT; satellite++) {
            for (int slot = 0; slot < RitualConstruction.RUNES_PER_SATELLITE; slot += stride * 2) {
                int seed = satellite * RitualConstruction.RUNES_PER_SATELLITE + slot;
                float phase = RitualConstruction.flightPhase(age, seed, RitualConstruction.SATELLITE_FLIGHT_TICKS);
                if (mc.level.random.nextFloat() > RitualConstruction.runeAlpha(age, seed,
                        RitualConstruction.SATELLITE_FLIGHT_TICKS)) continue;
                float step = Math.min(1 - phase, 0.004F);
                Point point = RitualConstruction.satelliteRune(age, satellite, slot, phase,
                        visual.sealHeight, visual.ceiling);
                Point next = RitualConstruction.satelliteRune(age + step * RitualConstruction.SATELLITE_FLIGHT_TICKS,
                        satellite, slot, phase + step, visual.sealHeight, visual.ceiling);
                runeSpark(mc, visual, age, satellite, point, next);
            }
        }
    }

    private static void runeSpark(Minecraft mc, Visual visual, float age, int satellite, Point point, Point next) {
        if (mc.level.random.nextFloat() > RitualFocus.runeClarity((float) Math.hypot(point.x(), point.z()))) return;
        satelliteConstructionParticle(mc, visual, age, satellite, ParticleTypes.ELECTRIC_SPARK, visual.origin.x + point.x(),
                visual.origin.y + point.y() + 0.08, visual.origin.z + point.z(),
                next.x() - point.x(), next.y() - point.y(), next.z() - point.z());
    }

    private static void satelliteParticles(Minecraft mc, Visual visual, float age, int count) {
        // 局部碎屑已换成跟随阵面的固定光点；这里只保留引导连线上的少量短寿星火。
        if (age >= RitualTimeline.GRAND_COMPLETE_TICK) return;
        int packets = count < 100 ? 1 : 3;
        for (int i = 0; i < RitualTimeline.SATELLITE_COUNT; i++) {
            if (RitualTimeline.satelliteAlpha(age, i) <= 0 || RitualTimeline.linkReach(age) <= 0) continue;
            double sx = RitualTimeline.satelliteX(age, i), sz = RitualTimeline.satelliteZ(age, i);
            float sy = visual.satelliteHeight(age, i);
            for (int j = 0; j < packets; j++) {
                if (mc.level.random.nextFloat() >= RitualTimeline.channelAlpha(age) * RitualFocus.linkClarity(age)) continue;
                float phase = RitualTimeline.linkPhase(age, i, j / (float) packets) * RitualTimeline.linkReach(age);
                float py = RitualTimeline.linkHeight(phase, sy, visual.sealHeight, visual.ceiling);
                float nextPhase = Math.min(1, phase + 0.008F);
                float nextY = RitualTimeline.linkHeight(nextPhase, sy, visual.sealHeight, visual.ceiling);
                blueConstructionParticle(mc, visual, age, ParticleTypes.ELECTRIC_SPARK,
                        visual.origin.x + sx * (1 - phase), visual.origin.y + py + 0.08,
                        visual.origin.z + sz * (1 - phase),
                        -sx * (nextPhase - phase), nextY - py, -sz * (nextPhase - phase));
            }
        }
    }

    private static void impactParticles(Minecraft mc, Visual visual, int count) {
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            double speed = 0.15 + mc.level.random.nextDouble() * 0.7;
            mc.level.addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, true,
                    visual.origin.x + Math.cos(angle) * 3, visual.origin.y + 0.2,
                    visual.origin.z + Math.sin(angle) * 3, Math.cos(angle) * speed,
                    0.05 + mc.level.random.nextDouble() * 0.35, Math.sin(angle) * speed);
        }
        mc.level.addParticle(ParticleTypes.FLASH, true, visual.origin.x, visual.origin.y + 0.3,
                visual.origin.z, 0, 0, 0);
    }

    private static void impact(RitualNetwork.Impact packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (world != mc.level) {
            clear();
            world = mc.level;
        }
        if (RECENT_IMPACTS.putIfAbsent(packet.id(), ticks) != null) return;
        shockStarted = ticks;
        if (!RitualConfig.SOUND.get()) return;
        // 相对听者播放且不按距离衰减，所有维度的在线玩家都能听见。
        for (SoundInstance sound : IMPACT_SOUNDS) mc.getSoundManager().stop(sound);
        IMPACT_SOUNDS.clear();
        impactSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 4.0F, 0.65F);
        impactSound(SoundEvents.GENERIC_EXPLODE, 2.0F, 0.6F);
        impactSound(SoundEvents.WARDEN_SONIC_BOOM, 1.5F, 0.75F);
    }

    private static void impactSound(SoundEvent event, float volume, float pitch) {
        SoundInstance sound = new SimpleSoundInstance(event.getLocation(), SoundSource.AMBIENT,
                volume * RitualConfig.SOUND_VOLUME.get().floatValue(), pitch, RandomSource.create(), false, 0,
                SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        IMPACT_SOUNDS.add(sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    @SubscribeEvent
    public static void flash(TickEvent.RenderTickEvent event) {
        // 帧末事件不受F1影响，并且每帧只画一次，避免开关界面时白屏消失或叠加。
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.noRender) return;
        float elapsed = ticks - shockStarted + (mc.isPaused() ? 0 : event.renderTickTime);
        int alpha = Math.round(255 * RitualTimeline.flashAlpha(elapsed));
        if (alpha <= 0) return;

        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        // 不依赖界面是否绘制过：自行建立全屏正交投影，绘制后恢复矩阵与颜色。
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        float[] color = RenderSystem.getShaderColor().clone();
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        try {
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, graphics.guiWidth(),
                    graphics.guiHeight(), 0, 1000, 21000), VertexSorting.ORTHOGRAPHIC_Z);
            modelView.setIdentity();
            modelView.translate(0, 0, -2000);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (alpha << 24) | 0xFFFFFF);
            graphics.flush();
        } finally {
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
        }
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles event) {
        // 镜头事件独立于GUI，不读取hideGui，F1不会禁用或重置震荡。
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        float partial = mc.isPaused() ? 0 : (float) event.getPartialTick();
        float gentle = 0;
        // 多场仪式只取最大强度，不能叠成剧烈晃动；纯相机角度，不更改玩家朝向。
        for (TremorClock clock : TREMORS.values()) {
            if (ticks - clock.received() <= 100)
                gentle = Math.max(gentle, RitualFinale.shakeStrength(clock.age(partial)));
        }
        float phase = ticks + partial;
        event.setYaw(event.getYaw() + (float) Math.sin(phase * 0.71) * 0.12F * gentle);
        event.setPitch(event.getPitch() + (float) Math.sin(phase * 0.93) * 0.18F * gentle);
        event.setRoll(event.getRoll() + (float) Math.sin(phase * 0.57) * 0.22F * gentle);
        float elapsed = ticks - shockStarted + partial;
        float strength = RitualTimeline.shockStrength(elapsed);
        if (strength <= 0) return;
        event.setYaw(event.getYaw() + (float) Math.sin(elapsed * 2.7) * 1.2F * strength);
        event.setPitch(event.getPitch() + (float) Math.sin(elapsed * 3.9) * 1.8F * strength);
        event.setRoll(event.getRoll() + (float) Math.sin(elapsed * 2.1) * 2.2F * strength);
    }

    private static float distanceVolume(Visual visual) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        return RitualTimeline.clamp(1.0F - (float) Math.sqrt(visual.distanceSquared(mc.player.position())) / 64.0F)
                * RitualConfig.SOUND_VOLUME.get().floatValue();
    }

    private static void accent(Visual visual, SoundEvent event, float volume, float pitch) {
        SoundInstance sound = new SimpleSoundInstance(event.getLocation(), SoundSource.AMBIENT,
                volume * distanceVolume(visual), pitch, RandomSource.create(), false, 0,
                SoundInstance.Attenuation.NONE, visual.origin.x, visual.origin.y, visual.origin.z, false);
        visual.accents.add(sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    private static final class Ambient extends AbstractTickableSoundInstance {
        private final Visual visual;

        Ambient(Visual visual) {
            super(SoundEvents.BEACON_AMBIENT, SoundSource.AMBIENT, RandomSource.create());
            this.visual = visual;
            x = visual.origin.x;
            y = visual.origin.y;
            z = visual.origin.z;
            looping = true;
            delay = 0;
            pitch = 0.7F;
            attenuation = Attenuation.NONE;
            volume = 0.15F * distanceVolume(visual);
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != world || !RitualConfig.SOUND.get() || !SCENES.containsKey(visual.id)
                    || visual.age(0) >= RitualTimeline.BEAM_START_TICK || distanceVolume(visual) <= 0.001F) {
                stop();
                return;
            }
            volume = (0.12F + 0.16F * RitualTimeline.clamp(visual.age(0) / RitualTimeline.BUILD_TICKS)) * distanceVolume(visual);
            pitch = 0.6F + 0.5F * RitualTimeline.clamp(visual.age(0) / RitualTimeline.BUILD_TICKS);
        }

        void finish() { stop(); }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        TREMORS.clear();
        clear();
        world = null;
    }

    private static void clear() {
        for (Visual visual : SCENES.values()) visual.close();
        SCENES.clear();
        shockStarted = -1000;
        RECENT_IMPACTS.clear();
        Minecraft mc = Minecraft.getInstance();
        for (SoundInstance sound : IMPACT_SOUNDS) mc.getSoundManager().stop(sound);
        IMPACT_SOUNDS.clear();
    }

    private RitualClient() { }
}
