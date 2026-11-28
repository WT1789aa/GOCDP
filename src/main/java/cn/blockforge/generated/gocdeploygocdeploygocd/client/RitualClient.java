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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleSimpleAnimated;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.ISound;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraft.util.SoundEvent;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import cn.blockforge.generated.gocdeploygocdeploygocd.LegacySounds;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class RitualClient {
    static final Map<UUID, Visual> SCENES = new HashMap<>();
    private static final ParticleSpec DUST = new ParticleSpec(0x268CFF, 0.8F);
    private static final ParticleSpec CHANNEL_PURPLE = new ParticleSpec(0x9433FF, 0.8F);
    private static final ParticleSpec BEAM_DUST = new ParticleSpec(RitualGrandSeal.BEAM_COLOR, 0.8F);
    private static WorldClient world;
    private static long ticks;
    private static long shockStarted = -1000;
    private static final Map<UUID, Long> RECENT_IMPACTS = new HashMap<>();
    private static final List<ISound> IMPACT_SOUNDS = new ArrayList<>();
    private static final class TremorClock {
        private final int age;
        private final long received;
        public TremorClock(int age, long received) {
            this.age = age;
            this.received = received;
        }
        public int age() { return age; }
        public long received() { return received; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            TremorClock other = (TremorClock) value; return java.util.Objects.equals(age, other.age) && java.util.Objects.equals(received, other.received);
        }
        @Override public int hashCode() { return java.util.Objects.hash(age, received); }

        float age(float partial) { return age + Math.min(25, ticks - received + partial); }
    }
    private static final Map<UUID, TremorClock> TREMORS = new HashMap<>();

    private static void tremors(RitualNetwork.Tremors packet) {
        TREMORS.clear();
        for (RitualNetwork.Tremor scene : packet.scenes())
            TREMORS.put(scene.id(), new TremorClock(scene.age(), ticks));
    }

    public static void setup() {
        RitualNetwork.clientReceiver = RitualClient::accept;
        RitualNetwork.impactReceiver = RitualClient::impact;
        RitualNetwork.tremorReceiver = RitualClient::tremors;
        RitualNetwork.cameraReceiver = RitualCameraClient::accept;
    }

    static final class Visual {
        final UUID id;
        final Vec3d origin;
        final boolean ground;
        final float clearHeight;
        final float sealHeight;
        final float ceiling;
        final AxisAlignedBB bounds;
        final List<ISound> accents = new ArrayList<>();
        final List<Particle> previousSealParticles = new ArrayList<>();
        final Float[] earthGround = new Float[RitualRuneOrbits.EARTH_RUNES];

        float earthGround(int slot) {
            if (earthGround[slot] != null) return earthGround[slot];
            WorldClient level = Minecraft.getMinecraft().world;
            Point anchor = RitualRuneOrbits.earthAnchor(slot);
            double x = origin.x + anchor.x(), z = origin.z + anchor.z();
            if (level == null || !level.isBlockLoaded(new BlockPos(x, origin.y, z))) return Float.NaN;
            Vec3d from = new Vec3d(x, Math.min(level.getHeight() - 0.01, origin.y + 12), z);
            Vec3d to = new Vec3d(x, 0, z);
            RayTraceResult hit = level.rayTraceBlocks(from, to, true, true, false);
            float height = hit == null || hit.typeOfHit == RayTraceResult.Type.MISS ? Float.NaN : (float) (hit.hitVec.y - origin.y);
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
            origin = new Vec3d(scene.x(), scene.y(), scene.z());
            ground = scene.ground();
            clearHeight = scene.clearHeight();
            sealHeight = scene.sealHeight();
            // 仅用场景自身的保守上界留足特效空间，不再读取维度顶部压缩阵面和轨迹。
            ceiling = RitualSequence.sceneTop(sealHeight);
            float radius = RitualTimeline.SCENE_RADIUS;
            bounds = new AxisAlignedBB(origin.x - radius, 0, origin.z - radius,
                    origin.x + radius, origin.y + RitualSequence.sceneTop(sealHeight),
                    origin.z + radius);
            update(scene);
            previousSceneAge = scene.age();
            previousAge = RitualSequence.originalAge(scene.age());
        }

        double distanceSquared(Vec3d point) {
            return RitualTimeline.axisDistanceSquared(point.x - origin.x, point.y - origin.y,
                    point.z - origin.z, sealHeight);
        }

        double sceneDistanceSquared(Vec3d point) {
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
            Minecraft mc = Minecraft.getMinecraft();
            if (ambient != null) {
                ambient.finish();
                mc.getSoundHandler().stopSound(ambient);
                ambient = null;
            }
            for (ISound sound : accents) mc.getSoundHandler().stopSound(sound);
            accents.clear();
            for (Particle particle : previousSealParticles) particle.setExpired();
            previousSealParticles.clear();
        }
    }

    private static void accept(RitualNetwork.Snapshot snapshot) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || !cn.blockforge.generated.gocdeploygocdeploygocd.LegacyDimensions.location(mc.world.provider.getDimension()).equals(snapshot.dimension())) return;
        if (world != mc.world) {
            clear();
            world = mc.world;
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
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world != world || mc.player == null) {
            clear();
            world = mc.world;
            return;
        }
        if (mc.isGamePaused()) return;
        ticks++;
        TREMORS.entrySet().removeIf(entry -> ticks - entry.getValue().received() > 100
                || entry.getValue().age(0) >= RitualFinale.SHAKE_END);
        RECENT_IMPACTS.entrySet().removeIf(entry -> ticks - entry.getValue() > 200);
        IMPACT_SOUNDS.removeIf(sound -> !mc.getSoundHandler().isSoundPlaying(sound));
        Iterator<Visual> iterator = SCENES.values().iterator();
        while (iterator.hasNext()) {
            Visual visual = iterator.next();
            float age = visual.age(0);
            if (age >= RitualTimeline.TOTAL_TICKS || ticks - visual.received > 100) {
                visual.close();
                iterator.remove();
                continue;
            }
            double distanceSquared = visual.distanceSquared(mc.player.getPositionVector());
            boolean near = distanceSquared <= 64 * 64;
            if (near && RitualConfig.SOUND.get() && distanceVolume(visual) > 0.001F
                    && age < RitualTimeline.BEAM_START_TICK) {
                if (visual.ambient == null || visual.ambient.isDonePlaying()) {
                    visual.ambient = new Ambient(visual);
                    mc.getSoundHandler().playSound(visual.ambient);
                }
            } else if (visual.ambient != null) {
                visual.ambient.finish();
                mc.getSoundHandler().stopSound(visual.ambient);
                visual.ambient = null;
            }
            if (near && RitualConfig.SOUND.get()) {
                float sceneAge = visual.sceneAge(0);
                for (int boundary : new int[]{RitualPrelude.SEED_COMPLETE, RitualPrelude.RISE_START,
                        RitualPrelude.LARGE_COMPLETE, RitualPrelude.UNFOLD_START, RitualPrelude.UNFOLD_COMPLETE}) {
                    if (visual.previousSceneAge < boundary && sceneAge >= boundary) {
                        accent(visual, LegacySounds.AMETHYST_BLOCK_CHIME, 0.7F, boundary >= RitualPrelude.UNFOLD_START ? 0.5F : 0.8F);
                        if (boundary == RitualPrelude.UNFOLD_START) accent(visual, LegacySounds.BEACON_ACTIVATE, 0.8F, 0.5F);
                    }
                }
                if (visual.previousAge < RitualTimeline.SUMMON_TICKS && age >= RitualTimeline.SUMMON_TICKS) {
                    accent(visual, LegacySounds.BEACON_ACTIVATE, 1.0F, 0.55F);
                    accent(visual, LegacySounds.AMETHYST_BLOCK_CHIME, 0.9F, 0.6F);
                }
                if (visual.previousAge < RitualTimeline.BUILD_TICKS && age >= RitualTimeline.BUILD_TICKS) {
                    accent(visual, LegacySounds.BEACON_POWER_SELECT, 0.75F, 0.7F);
                }
                if (visual.previousAge < RitualTimeline.IMPACT_TICK && age >= RitualTimeline.IMPACT_TICK) {
                    accent(visual, LegacySounds.BEACON_ACTIVATE, 0.9F, 0.7F);
                    accent(visual, LegacySounds.AMETHYST_BLOCK_CHIME, 0.7F, 0.6F);
                }
            }
            // 不依赖距离或粒子设置执行清理；处理校时跨过消散边界及中途关闭粒子的情况。
            visual.previousSealParticles.removeIf(particle -> {
                if (age >= RitualTimeline.PREVIOUS_SEALS_END_TICK) particle.setExpired();
                return !particle.isAlive();
            });
            boolean particleRange = visual.sceneDistanceSquared(mc.player.getPositionVector()) <= 128 * 128;
            if (particleRange && RitualConfig.PARTICLES.get()
                    && mc.gameSettings.particleSetting != ParticleStatus.MINIMAL) {
                boolean reduced = mc.gameSettings.particleSetting == ParticleStatus.DECREASED;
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
        java.util.Random random = mc.world.rand;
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
                purpleBeamParticle(mc, i % 3 == 0 ? ParticleSpec.END_ROD : BEAM_DUST,
                        x, y, z, -Math.sin(angle) * 0.08, -1.4, Math.cos(angle) * 0.08);
            } else {
                blueConstructionParticle(mc, visual, age, i % 3 == 0 ? ParticleSpec.END_ROD : DUST,
                        x, y, z, -Math.sin(angle) * 0.08, 0.015, Math.cos(angle) * 0.08);
            }
            if (!beam && i % 2 == 0) {
                // 切向流星留在外围，避免飞过主阵中心形成蓝色雾团。
                double speed = build > 0.8 ? 0.22 : 0.14;
                blueConstructionParticle(mc, visual, age, ParticleSpec.ELECTRIC_SPARK, x, y, z,
                        -Math.sin(angle) * speed, -0.01, Math.cos(angle) * speed);
            }
            if (!beam && i % 4 == 0) {
                double phase = (age * 0.013 + i / (double) count) % 1;
                double spiral = phase * Math.PI * 4 + age * 0.04;
                double spiralRadius = 39 + (1 - phase) * 5;
                double rise = Math.min(12, Math.max(0, visual.ceiling - visual.sealHeight));
                blueConstructionParticle(mc, visual, age, ParticleSpec.END_ROD,
                        visual.origin.x + Math.cos(spiral) * spiralRadius,
                        visual.origin.y + visual.sealHeight + Math.sin(phase * Math.PI) * rise + 0.08,
                        visual.origin.z + Math.sin(spiral) * spiralRadius,
                        -Math.sin(spiral) * 0.12, -0.025, Math.cos(spiral) * 0.12);
            }
        }
    }

    /** 光柱粒子独立配色，不受已消散旧阵的寿命跟踪影响。 */
    private static void purpleBeamParticle(Minecraft mc, ParticleSpec type,
                                            double x, double y, double z, double dx, double dy, double dz) {
        Particle particle = ParticleSpec.spawn(mc, type, x, y, z, dx, dy, dz);
        if (particle == null) return;
        int rgb = RitualGrandSeal.BEAM_COLOR;
        particle.setRBGColorF(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
        if (particle instanceof ParticleSimpleAnimated) ((ParticleSimpleAnimated)particle).setColorFade(rgb);
    }

    /** 仅缩短交接附近旧阵星屑的余寿，其他阶段保留原有寿命。 */
    private static void trackPreviousSealParticle(Visual visual, Particle particle, float age) {
        int lifetime = RitualTimeline.previousParticleLifetime(age, ParticleSpec.lifetime(particle));
        if (lifetime <= 0) {
            particle.setExpired();
            return;
        }
        particle.setMaxAge(lifetime);
        visual.previousSealParticles.add(particle);
    }

    /** 构建星屑沿用蓝色；飞行符文由独立着色器绘制。 */
    private static void blueConstructionParticle(Minecraft mc, Visual visual, float age, ParticleSpec type,
                                                  double x, double y, double z,
                                                  double dx, double dy, double dz) {
        // 调用方已统一按模组开关、粒子质量及场景距离限流。
        Particle particle = ParticleSpec.spawn(mc, type, x, y, z, dx, dy, dz);
        if (particle == null) return;
        trackPreviousSealParticle(visual, particle, age);
        if (age >= RitualTimeline.SUMMON_TICKS) particle.setMaxAge(Math.min(ParticleSpec.lifetime(particle), 16));
        particle.setRBGColorF(0.15F, 0.55F, 1.0F);
        if (particle instanceof ParticleSimpleAnimated) {
            // END_ROD 后半寿命会向淡出色插值，必须同步染蓝，避免再次变成灰白色。
            ((ParticleSimpleAnimated)particle).setColorFade(0x268CFF);
        }
    }

    /** 小阵局部星屑和飞行符文伴随星火全寿命沿用来源阵色；符文本体仍白色。 */
    private static void satelliteConstructionParticle(Minecraft mc, Visual visual, float age, int index, ParticleSpec type,
                                                       double x, double y, double z,
                                                       double dx, double dy, double dz) {
        int rgb = RitualSatelliteStyle.color(index);
        Particle particle = ParticleSpec.spawn(mc, type, x, y, z, dx, dy, dz);
        if (particle == null) return;
        trackPreviousSealParticle(visual, particle, age);
        // 飞行符文伴火也短寿，不能在旋转小阵经过的位置堆成星尘墙。
        particle.setMaxAge(Math.min(ParticleSpec.lifetime(particle), 8));
        particle.setRBGColorF(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
        if (particle instanceof ParticleSimpleAnimated) ((ParticleSimpleAnimated)particle).setColorFade(rgb);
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
                ParticleSpec.emit(mc, j == 9 ? CHANNEL_PURPLE : DUST, true,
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
            if (mc.world.rand.nextFloat() > strength) continue;
            // 刻写位置的星火与法阵上的光笔尖共用采样点。
            blueConstructionParticle(mc, visual, age, ParticleSpec.END_ROD, x, y, z,
                    (mc.world.rand.nextDouble() - 0.5) * 0.1,
                    visual.ceiling - visual.sealHeight < 1 ? -0.04 : 0.04,
                    (mc.world.rand.nextDouble() - 0.5) * 0.1);
            blueConstructionParticle(mc, visual, age, ParticleSpec.ELECTRIC_SPARK, x, y, z,
                    (mc.world.rand.nextDouble() - 0.5) * 0.28, -0.015,
                    (mc.world.rand.nextDouble() - 0.5) * 0.28);
        }
        // 飞行符印由渲染器确定性绘制；真实粒子仅负责细碎星屑，不决定汇入路径。
        for (int satellite = 0; satellite < RitualTimeline.SATELLITE_COUNT; satellite++) {
            for (int slot = 0; slot < RitualConstruction.RUNES_PER_SATELLITE; slot += stride * 2) {
                int seed = satellite * RitualConstruction.RUNES_PER_SATELLITE + slot;
                float phase = RitualConstruction.flightPhase(age, seed, RitualConstruction.SATELLITE_FLIGHT_TICKS);
                if (mc.world.rand.nextFloat() > RitualConstruction.runeAlpha(age, seed,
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
        if (mc.world.rand.nextFloat() > RitualFocus.runeClarity((float) Math.hypot(point.x(), point.z()))) return;
        satelliteConstructionParticle(mc, visual, age, satellite, ParticleSpec.ELECTRIC_SPARK, visual.origin.x + point.x(),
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
                if (mc.world.rand.nextFloat() >= RitualTimeline.channelAlpha(age) * RitualFocus.linkClarity(age)) continue;
                float phase = RitualTimeline.linkPhase(age, i, j / (float) packets) * RitualTimeline.linkReach(age);
                float py = RitualTimeline.linkHeight(phase, sy, visual.sealHeight, visual.ceiling);
                float nextPhase = Math.min(1, phase + 0.008F);
                float nextY = RitualTimeline.linkHeight(nextPhase, sy, visual.sealHeight, visual.ceiling);
                blueConstructionParticle(mc, visual, age, ParticleSpec.ELECTRIC_SPARK,
                        visual.origin.x + sx * (1 - phase), visual.origin.y + py + 0.08,
                        visual.origin.z + sz * (1 - phase),
                        -sx * (nextPhase - phase), nextY - py, -sz * (nextPhase - phase));
            }
        }
    }

    private static void impactParticles(Minecraft mc, Visual visual, int count) {
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            double speed = 0.15 + mc.world.rand.nextDouble() * 0.7;
            ParticleSpec.emit(mc, i % 2 == 0 ? ParticleSpec.END_ROD : ParticleSpec.ELECTRIC_SPARK, true,
                    visual.origin.x + Math.cos(angle) * 3, visual.origin.y + 0.2,
                    visual.origin.z + Math.sin(angle) * 3, Math.cos(angle) * speed,
                    0.05 + mc.world.rand.nextDouble() * 0.35, Math.sin(angle) * speed);
        }
        ParticleSpec.emit(mc, ParticleSpec.FLASH, true, visual.origin.x, visual.origin.y + 0.3,
                visual.origin.z, 0, 0, 0);
    }

    private static void impact(RitualNetwork.Impact packet) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) return;
        if (world != mc.world) {
            clear();
            world = mc.world;
        }
        if (RECENT_IMPACTS.putIfAbsent(packet.id(), ticks) != null) return;
        shockStarted = ticks;
        if (!RitualConfig.SOUND.get()) return;
        // 相对听者播放且不按距离衰减，所有维度的在线玩家都能听见。
        for (ISound sound : IMPACT_SOUNDS) mc.getSoundHandler().stopSound(sound);
        IMPACT_SOUNDS.clear();
        impactSound(SoundEvents.ENTITY_LIGHTNING_THUNDER, 4.0F, 0.65F);
        impactSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0F, 0.6F);
        impactSound(LegacySounds.WARDEN_SONIC_BOOM, 1.5F, 0.75F);
    }

    private static void impactSound(SoundEvent event, float volume, float pitch) {
        ISound sound = new PositionedSoundRecord(event.getSoundName(), SoundCategory.AMBIENT,
                volume * RitualConfig.SOUND_VOLUME.get().floatValue(), pitch, false, 0,
                ISound.AttenuationType.NONE, 0, 0, 0);
        IMPACT_SOUNDS.add(sound);
        Minecraft.getMinecraft().getSoundHandler().playSound(sound);
    }

    @SubscribeEvent
    public static void flash(TickEvent.RenderTickEvent event) {
        // 帧末事件不受F1影响，并且每帧只画一次，避免开关界面时白屏消失或叠加。
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.skipRenderWorld) return;
        float elapsed = ticks - shockStarted + (mc.isGamePaused() ? 0 : event.renderTickTime);
        int alpha = Math.round(255 * RitualTimeline.flashAlpha(elapsed));
        if (alpha <= 0) return;

        net.minecraft.client.gui.ScaledResolution size = new net.minecraft.client.gui.ScaledResolution(mc);
        LegacyRenderState saved = new LegacyRenderState();
        org.lwjgl.opengl.GL11.glMatrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION);
        org.lwjgl.opengl.GL11.glPushMatrix();
        org.lwjgl.opengl.GL11.glLoadIdentity();
        org.lwjgl.opengl.GL11.glOrtho(0, size.getScaledWidth(), size.getScaledHeight(), 0, 1000, 21000);
        org.lwjgl.opengl.GL11.glMatrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
        org.lwjgl.opengl.GL11.glPushMatrix();
        org.lwjgl.opengl.GL11.glLoadIdentity();
        org.lwjgl.opengl.GL11.glTranslatef(0, 0, -2000);
        try {
            net.minecraft.client.renderer.GlStateManager.disableDepth();
            net.minecraft.client.renderer.GlStateManager.depthMask(false);
            net.minecraft.client.renderer.GlStateManager.disableAlpha();
            net.minecraft.client.gui.Gui.drawRect(0, 0, size.getScaledWidth(), size.getScaledHeight(), (alpha << 24) | 0xFFFFFF);
        }
        finally {
            org.lwjgl.opengl.GL11.glPopMatrix();
            org.lwjgl.opengl.GL11.glMatrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION);
            org.lwjgl.opengl.GL11.glPopMatrix();
            org.lwjgl.opengl.GL11.glMatrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
            saved.close();
        }
    }

    @SubscribeEvent
    public static void shake(EntityViewRenderEvent.CameraSetup event) {
        // 镜头事件独立于GUI，不读取hideGui，F1不会禁用或重置震荡。
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) return;
        float partial = mc.isGamePaused() ? 0 : (float) event.getRenderPartialTicks();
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
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return 0;
        return RitualTimeline.clamp(1.0F - (float) Math.sqrt(visual.distanceSquared(mc.player.getPositionVector())) / 64.0F)
                * RitualConfig.SOUND_VOLUME.get().floatValue();
    }

    private static void accent(Visual visual, SoundEvent event, float volume, float pitch) {
        ISound sound = new PositionedSoundRecord(event.getSoundName(), SoundCategory.AMBIENT,
                volume * distanceVolume(visual), pitch, false, 0,
                ISound.AttenuationType.NONE, (float)visual.origin.x, (float)visual.origin.y, (float)visual.origin.z);
        visual.accents.add(sound);
        Minecraft.getMinecraft().getSoundHandler().playSound(sound);
    }

    private static final class Ambient extends MovingSound {
        private final Visual visual;

        Ambient(Visual visual) {
            super(LegacySounds.BEACON_AMBIENT, SoundCategory.AMBIENT);
            this.visual = visual;
            xPosF = (float)visual.origin.x;
            yPosF = (float)visual.origin.y;
            zPosF = (float)visual.origin.z;
            repeat = true;
            repeatDelay = 0;
            pitch = 0.7F;
            attenuationType = ISound.AttenuationType.NONE;
            volume = 0.15F * distanceVolume(visual);
        }

        @Override
        public void update() {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world != world || !RitualConfig.SOUND.get() || !SCENES.containsKey(visual.id)
                    || visual.age(0) >= RitualTimeline.BEAM_START_TICK || distanceVolume(visual) <= 0.001F) {
                donePlaying = true;
                return;
            }
            volume = (0.12F + 0.16F * RitualTimeline.clamp(visual.age(0) / RitualTimeline.BUILD_TICKS)) * distanceVolume(visual);
            pitch = 0.6F + 0.5F * RitualTimeline.clamp(visual.age(0) / RitualTimeline.BUILD_TICKS);
        }

        void finish() { donePlaying = true; }
    }

    @SubscribeEvent
    public static void logout(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> { TREMORS.clear(); clear(); world = null; });
    }

    private static void clear() {
        for (Visual visual : SCENES.values()) visual.close();
        SCENES.clear();
        shockStarted = -1000;
        RECENT_IMPACTS.clear();
        Minecraft mc = Minecraft.getMinecraft();
        for (ISound sound : IMPACT_SOUNDS) mc.getSoundHandler().stopSound(sound);
        IMPACT_SOUNDS.clear();
    }

    private RitualClient() { }
}
