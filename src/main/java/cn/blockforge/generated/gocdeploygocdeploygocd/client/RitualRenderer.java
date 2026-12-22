package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConfig;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualRelief;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConvergence;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSequence;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandSeal;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandUnfold;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualFocus;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualDissolve;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualFinale;
import net.minecraft.client.Camera;
import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.Impact;
import net.minecraft.client.ParticleStatus;
import org.joml.Quaternionf;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteDynamics;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** 复用顶点缓冲；主阵使用图集，光柱为独立实心几何，构建符印独立贴图，八色小阵为缓存几何。 */
@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class RitualRenderer {
    private static final RitualBuffers BUFFERS = new RitualBuffers();
    private static final RitualWorldFrame WORLD_FRAME = new RitualWorldFrame();
    private static final double TAU = Math.PI * 2;
    private static final int RING_SEGMENTS = 96;
    private static final float[] COS = new float[RING_SEGMENTS + 1];
    private static final float[] SIN = new float[RING_SEGMENTS + 1];

    static {
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            COS[i] = (float) Math.cos(i * TAU / RING_SEGMENTS);
            SIN[i] = (float) Math.sin(i * TAU / RING_SEGMENTS);
        }
    }

    @SubscribeEvent
    public static void resetFrame(TickEvent.RenderTickEvent event) {
        // renderTick 是游戏刻而非渲染帧；同一游戏刻的下一帧也不能复用旧相机。
        WORLD_FRAME.clear();
        if (event.phase == TickEvent.Phase.START) {
            RitualRefraction.beginFrame();
            RitualBloom.beginFrame();
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (ScarCover.blocksWorld() && !StarSea.awaitingCapture()) return;
        boolean compatible = RitualConfig.SHADER_COMPATIBLE_RENDERING.get();
        if (compatible && event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            Minecraft mc = Minecraft.getInstance();
            WORLD_FRAME.clear();
            if (mc.level != null && mc.player != null && (!RitualClient.SCENES.isEmpty() || ScarView.visible())) {
                // 此阶段才是含相机转向的世界视图；只复制，不提前绘制。
                WORLD_FRAME.capture(event.getPoseStack(), event.getProjectionMatrix(),
                        RenderSystem.getModelViewStack(), RenderSystem.getVertexSorting(),
                        mc.level, event.getCamera(), event.getRenderTick());
            }
            return;
        }
        // 方块实体回调结束不等于光影的延迟批次已绘制；箱子等仍可能晚于法阵覆盖颜色。
        // 兼容路径等世界绘制和透明合成结束再混合，此时世界深度仍保留，手部尚未绘制。
        RenderLevelStageEvent.Stage stage = compatible ? RenderLevelStageEvent.Stage.AFTER_LEVEL
                : RenderLevelStageEvent.Stage.AFTER_PARTICLES;
        if (event.getStage() != stage || RitualClient.SCENES.isEmpty() && !ScarView.visible()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!compatible) {
            renderScenes(event, mc, event.getPoseStack(), false);
            return;
        }
        // Forge 1.20.1 的 AFTER_LEVEL 传入投影栈，不是世界视图栈；直接使用会重复投影、丢失转向。
        // 缺少本帧快照宁可跳过，绝不能回退到该投影栈或使用上一帧矩阵。
        if (!WORLD_FRAME.matches(mc.level, event.getCamera(), event.getRenderTick())) return;
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        try {
            RenderSystem.setProjectionMatrix(WORLD_FRAME.projection(), WORLD_FRAME.sorting());
            WORLD_FRAME.restoreModelView(modelView);
            RenderSystem.applyModelViewMatrix();
            renderScenes(event, mc, WORLD_FRAME.pose(), true);
        } finally {
            // 包含前奏的 continue 与所有早退：恢复后不影响手部、界面和其他末尾渲染器。
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            WORLD_FRAME.clear();
        }
    }

    private static void renderScenes(RenderLevelStageEvent event, Minecraft mc, PoseStack pose, boolean compatible) {
        BUFFERS.begin(compatible);
        boolean worldBuffersFlushed = !compatible;
        Vec3 camera = event.getCamera().getPosition();
        double range = Math.min(RitualConfig.MAX_RENDER_DISTANCE.get(), mc.options.getEffectiveRenderDistance() * 16.0);
        boolean processed=false;
        for (var scene:RitualClient.SCENES.values()) {
            if (scene.age(event.getPartialTick())<RitualTimeline.IMPACT_TICK) continue;
            if (!worldBuffersFlushed) {
                mc.renderBuffers().bufferSource().endBatch();
                worldBuffersFlushed=true;
            }
            processed=RestEffects.background(BUFFERS,pose,event.getCamera(),event.getPartialTick(),range);
            break;
        }
        for (RitualClient.Visual visual : RitualClient.SCENES.values()) {
            double distance = Math.sqrt(visual.sceneDistanceSquared(camera));
            boolean cinematic = RitualCameraClient.watching(visual.id);
            if ((!cinematic && distance > range) || !event.getFrustum().isVisible(visual.bounds)) continue;
            float sceneAge = visual.sceneAge(event.getPartialTick());
            if (sceneAge < 0 || sceneAge >= RitualSequence.TOTAL_TICKS) continue;
            // 保留文字等剩余批次的单次提交，但不再用提前 endBatch 代替世界渲染完成。
            // 箱子与告示牌先画，法阵仅混合颜色；已有世界深度仍负责前方物体的正常遮挡。
            // 无可见仪式或使用旧粒子路径时不触碰世界缓冲，多场仪式同帧也只提交一次。
            if (!worldBuffersFlushed) {
                mc.renderBuffers().bufferSource().endBatch();
                worldBuffersFlushed = true;
            }
            float age = RitualSequence.originalAge(sceneAge);
            float farFade = cinematic ? 1 : RitualTimeline.clamp((float) ((range - distance) / 20.0));
            pose.pushPose();
            pose.translate(visual.origin.x - camera.x, visual.origin.y - camera.y, visual.origin.z - camera.z);
            try {
                if (age < 0) {
                    VertexConsumer prelude = BUFFERS.getBuffer(RitualRenderTypes.COLOR);
                    RitualPreludeRenderer.draw(prelude, pose, visual, sceneAge, farFade, event.getCamera());
                    BUFFERS.endBatch(RitualRenderTypes.COLOR);
                    VertexConsumer earth = BUFFERS.getBuffer(RitualRenderTypes.EARTH_RUNES);
                    RitualRuneOrbitRenderer.earth(earth, pose, visual, sceneAge, farFade, event.getCamera());
                    BUFFERS.endBatch(RitualRenderTypes.EARTH_RUNES);
                    VertexConsumer outerGlow = BUFFERS.getBuffer(RitualRenderTypes.COLOR);
                    RitualRuneOrbitRenderer.outerGlow(outerGlow, pose, visual, sceneAge, farFade, event.getCamera());
                    BUFFERS.endBatch(RitualRenderTypes.COLOR);
                    continue;
                }
                // 后续完整保留旧相对年龄和0.08格绘制偏移。
                pose.translate(0, 0.08, 0);
                if (age>=RitualTimeline.IMPACT_TICK) {
                    float t=age-RitualTimeline.IMPACT_TICK;
                    Impact.Frame f=RestEffects.sample(t);
                    float top=RitualTimeline.grandHeight(visual.sealHeight);
                    float pinch=RitualDissolve.smooth((t-73)/3)*(1-RitualDissolve.smooth((t-79)/3));
                    float radius=RitualFinale.beamRadius(age)*(1-.24F*pinch);
                    if(radius>0) {
                        RitualRenderTypes.beamProfile(pose.last().pose(),0,top,radius,(float)f.motionTick());
                        VertexConsumer beam=BUFFERS.getBuffer(RitualRenderTypes.PURPLE_BEAM);
                        RitualBeamRenderer.solid(beam,pose.last().pose(),0,top,radius,processed?1-(float)f.ink():1);
                        BUFFERS.endBatch(RitualRenderTypes.PURPLE_BEAM);
                        VertexConsumer glow=BUFFERS.getBuffer(RitualRenderTypes.BEAM_GLOW);
                        RitualBeamRenderer.glow(glow,pose.last().pose(),0,top,radius,farFade*(float)f.halo());
                        BUFFERS.endBatch(RitualRenderTypes.BEAM_GLOW);
                    }
                    drawLuminousSeals(pose,visual,age,farFade,compatible);
                    if(visual.rest==null) visual.rest=new RestEffects(visual.origin);
                    visual.rest.draw(BUFFERS,pose,event.getCamera(),t,top,farFade,f,processed);
                    continue;
                }
                if (compatible) RitualRefraction.draw(BUFFERS, pose, visual, age, farFade);
                // 实心光柱先写入场景深度，后续法阵不能透过柱身叠到前面。
                if (age >= RitualTimeline.BEAM_START_TICK) {
                    VertexConsumer beam = BUFFERS.getBuffer(RitualRenderTypes.PURPLE_BEAM);
                    float top=RitualTimeline.grandHeight(visual.sealHeight);
                    RitualRenderTypes.beamProfile(pose.last().pose(),RitualTimeline.beamBottom(age,top),top,
                            RitualFinale.beamRadius(age),age-RitualTimeline.IMPACT_TICK);
                    drawBeam(beam, pose, visual, age, farFade);
                    BUFFERS.endBatch(RitualRenderTypes.PURPLE_BEAM);
                }
                VertexConsumer etchingRunes = BUFFERS.getBuffer(RitualRenderTypes.ETCHING_RUNES);
                drawSatelliteGlyphs(etchingRunes, pose, visual, age, farFade);
                if (RitualConstruction.constructionAlpha(age) > 0) {
                    pose.pushPose();
                    pose.translate(0, visual.sealHeight, 0);
                    drawEtchingGlyphs(etchingRunes, pose, RitualTimeline.mainProgress(age), RitualTimeline.RADIUS,
                            age, farFade * RitualConstruction.constructionAlpha(age), 0.62F);
                    pose.popPose();
                }
                BUFFERS.endBatch(RitualRenderTypes.ETCHING_RUNES);
                if (RitualConstruction.constructionAlpha(age) > 0) {
                    VertexConsumer flyingRunes = BUFFERS.getBuffer(RitualRenderTypes.FLYING_RUNES);
                    drawRuneStreams(flyingRunes, pose, visual, age, farFade);
                    BUFFERS.endBatch(RitualRenderTypes.FLYING_RUNES);
                }
                if (age >= RitualTimeline.SUMMON_TICKS && (age < RitualConvergence.END || RitualDissolve.grand(age) < 1))
                    drawLuminousSeals(pose, visual, age, farFade, compatible);
                VertexConsumer color = BUFFERS.getBuffer(RitualRenderTypes.COLOR);
                drawChargeRings(color, pose, visual, age, farFade);
                RitualGrandUnfoldRenderer.drawFocus(color, pose, visual, age, farFade, event.getCamera());
                drawDissolves(color, pose, visual, age, farFade, event.getCamera());
                drawSatelliteMotes(color, pose, visual, age, farFade, event.getCamera());
                RitualRuneOrbitRenderer.satellites(color, pose, visual, age, farFade, event.getCamera());
                RitualGrandUnfoldRenderer.draw(color, pose, visual, age, farFade, event.getCamera());
                drawBeamRings(color, pose, visual, age, farFade);
                BUFFERS.endBatch(RitualRenderTypes.COLOR);
                if (RitualFinale.beamRadius(age) > 0) {
                    VertexConsumer beamGlow = BUFFERS.getBuffer(RitualRenderTypes.BEAM_GLOW);
                    float beamTop = RitualTimeline.grandHeight(visual.sealHeight);
                    RitualBeamRenderer.glow(beamGlow, pose.last().pose(), RitualTimeline.beamBottom(age, beamTop),
                            beamTop, RitualFinale.beamRadius(age), farFade);
                    BUFFERS.endBatch(RitualRenderTypes.BEAM_GLOW);
                }
            } finally {
                pose.popPose();
            }
        }
        if(processed) RitualRefraction.finishFracture(BUFFERS);
        if(!processed && !ScarCover.blocksWorld() && ScarView.visible()) ScarView.draw(BUFFERS,pose,camera,event.getPartialTick());
    }

    private static void drawLuminousSeals(PoseStack pose, RitualClient.Visual visual, float age,
                                            float farFade, boolean compatible) {
        float glow = RitualConfig.SEAL_GLOW.get().floatValue();
        boolean bloom = compatible && glow > 0 && RitualBloom.begin();
        try {
            VertexConsumer color = BUFFERS.getBuffer(RitualRenderTypes.COLOR);
            if (age < RitualConvergence.END) {
                pose.pushPose();
                try {
                    pose.translate(0, visual.sealHeight, 0);
                    float alpha = farFade * RitualTimeline.previousSealsAlpha(age) * RitualTimeline.fade(age);
                    RitualDisintegrationRenderer.main(color, pose.last().pose(), alpha,
                            RitualDissolve.previous(age,0), age, glow);
                } finally {
                    pose.popPose();
                }
            }
            drawGrandSeal(color, pose, visual, age, farFade);
            BUFFERS.endBatch(RitualRenderTypes.COLOR);
        } finally {
            if (bloom) RitualBloom.restore();
        }
        if (bloom) {
            float peak = Math.min(Math.abs(age - RitualTimeline.BUILD_TICKS - 5),
                    Math.abs(age - RitualTimeline.GRAND_COMPLETE_TICK - 5));
            RitualBloom.composite(BUFFERS,glow * (1 + 0.34F * RitualDissolve.smooth(1 - peak/27)));
        }
    }

    /** 紫白巨型阵独立于蓝色主阵；只旋转内部层，外环不转，展开阶段不提前转动。 */
    private static void drawGrandSeal(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                      float age, float farFade) {
        float progress = RitualTimeline.grandProgress(age);
        float t=age-RitualTimeline.IMPACT_TICK;
        Impact.Frame frame=t>=0?RestEffects.sample(t):null;
        float alpha = t>=0?farFade:RitualTimeline.grandAlpha(age)*farFade;
        if (progress <= 0 || alpha <= 0) return;
        float scale = RitualTimeline.grandScale(age);
        pose.pushPose();
        pose.translate(0, RitualTimeline.grandHeight(visual.sealHeight), 0);
        pose.scale(scale, 1, scale);
        float dissolve = RitualDissolve.grand(Math.min(age,RitualTimeline.IMPACT_TICK));
        RitualRelief relief = new RitualRelief(age, RitualConfig.SEAL_WAVES.get());
        Matrix4f base = pose.last().pose();
        float glow = RitualConfig.SEAL_GLOW.get().floatValue();
        if(t<200 && (frame==null || frame.ink()<.5)) relief.rim((a, b, depth, energy, notch) -> {
            float ink = alpha * energy * RitualDissolve.ink(dissolve, 1);
            edge(out, base, a, b, depth, ink, notch, RitualGrandSeal.GLOW_COLOR);
        });
        for (RitualGrandSeal.Layer layer : RitualGrandSeal.layers()) {
            int part = layer.part();
            float strength = alpha * layer.alpha(progress);
            if (strength <= 0) continue;
            pose.pushPose();
            Impact.Seal piece=switch(part) {
                case RitualRelief.OUTER -> Impact.Seal.RING;
                case RitualRelief.BANDS -> Impact.Seal.ARCS;
                case RitualRelief.TRIANGLE -> Impact.Seal.TRIANGLE;
                case RitualRelief.QUARTERS -> Impact.Seal.LEFT;
                case RitualRelief.STAR -> Impact.Seal.RIGHT;
                case RitualRelief.TRIAD -> Impact.Seal.LOWER;
                default -> Impact.Seal.SUN;
            };
            float stop=switch(piece) {
                case LEFT -> 218; case RIGHT -> 224; case LOWER -> 230; default -> 200;
            };
            var placement = layer.placement(frame==null ? age :
                    RitualTimeline.IMPACT_TICK+(float)Math.min(stop-5,frame.motionTick()));
            pose.translate(placement.x(), 0, placement.z());
            if (placement.degrees() != 0) pose.mulPose(Axis.YP.rotationDegrees(placement.degrees()));
            Matrix4f matrix = pose.last().pose();
            for (RitualGrandUnfold.Trace trace : RitualGrandUnfold.traces(layer)) {
                float reveal = trace.reveal(progress);
                if (reveal <= 0) continue;
                RitualGrandSeal.Stroke stroke = trace.stroke();
                Point a = stroke.a(), b = stroke.b();
                if (reveal < 1) b = new Point(a.x() + (b.x() - a.x()) * reveal, 0,
                        a.z() + (b.z() - a.z()) * reveal);
                float flare = trace.flare(progress);
                float y = relief.strokeHeight(part,stroke);
                a = new Point(a.x(),y,a.z());
                b = new Point(b.x(),y,b.z());
                float mx = (a.x()+b.x())*0.5F, mz = (a.z()+b.z())*0.5F;
                float radius = placement.radius(mx,mz);
                float crest = RitualTimeline.clamp(1-Math.abs((age-RitualTimeline.GRAND_START_TICK
                        -RitualTimeline.GRAND_FORM_TICKS+14-radius*0.10F)/12));
                flare = Math.max(crest,flare);
                float ink = strength;
                if(frame!=null){
                    if(piece!=Impact.Seal.SUN) ink*=1-(float)frame.ink();
                    if(t>=200){
                        double order=piece==Impact.Seal.TRIANGLE ? 1-Math.min(1,Math.max(0,(radius-82)/89)) :
                                piece==Impact.Seal.SUN?1-radius/77.:(Math.atan2(mz,mx)+Math.PI)/(2*Math.PI);
                        if(piece==Impact.Seal.TRIANGLE && stroke.width()>=.36F &&
                                Math.hypot(a.x()-b.x(),a.z()-b.z())>100) {
                            // These six edges are individual long strokes. Retract both ends
                            // toward the midpoint before the remaining span breaks loose.
                            float keep=1-RitualDissolve.smooth((t-212)/10);
                            a=new Point(mx+(a.x()-mx)*keep,y,mz+(a.z()-mz)*keep);
                            b=new Point(mx+(b.x()-mx)*keep,y,mz+(b.z()-mz)*keep);
                        }
                        float opacity=(float)Impact.opacity(t,piece,order);
                        ink*=opacity;
                        if(ink<=.001F) continue;
                        if(piece==Impact.Seal.SUN) ink*=1-.65F*RitualDissolve.smooth((t-230)/36);
                        else if(opacity<1) {
                            float drift=1-opacity;
                            float dx=mx*drift*.19F,dz=mz*drift*.19F;
                            float dy=drift*(float)Math.sin(order*32)*9;
                            a=new Point(a.x()+dx,y+dy,a.z()+dz);
                            b=new Point(b.x()+dx,y+dy,b.z()+dz);
                        }
                    }
                }
                if (dissolve > 0) ink *= RitualDissolve.ink(dissolve, radius / RitualTimeline.GRAND_RADIUS);
                satelliteStroke(out, matrix, a, b, 0, stroke.width() * 8,
                        ink * glow * (0.074F+flare*0.06F), RitualGrandSeal.GLOW_COLOR);
                satelliteStroke(out, matrix, a, b, 0, stroke.width() * (4.5F + flare * 2),
                        ink * glow * (0.12F + flare * 0.15F), RitualGrandSeal.GLOW_COLOR);
                satelliteStroke(out, matrix, a, b, 0, stroke.width() * 2.4F,
                        ink * glow * (0.29F + flare * 0.15F), RitualGrandSeal.GLOW_COLOR);
                satelliteStroke(out, matrix, a, b, 0, stroke.width(),
                        ink * (0.9F + flare * 0.1F), RitualGrandSeal.CORE_COLOR);
                if (part == RitualRelief.TRIANGLE && stroke.width() > 0.45F)
                    edge(out, matrix, a, b, 1.5F, ink * 0.65F, false, RitualGrandSeal.GLOW_COLOR);
            }
            pose.popPose();
        }
        pose.popPose();
    }


    private static void drawDissolves(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                       float age, float alpha, Camera camera) {
        // 旧阵不再向下落成星点：从预展开起按各阵颜色化为符文，汇入巨型阵中心。
        RitualRuneOrbitRenderer.convergence(out, pose, visual, age, alpha, camera);
        float grand = RitualDissolve.grand(age);
        if (grand <= 0 || grand >= 1) return;
        // 主外环及四个内部圆阵各自收束；符文带和三角纹路通过原笔画透明度退场。
        RitualRelief relief = new RitualRelief(age, false);
        for (RitualGrandSeal.Layer layer : RitualGrandSeal.layers()) {
            int layerIndex = layer.part();
            if (layerIndex == RitualRelief.BANDS || layerIndex == RitualRelief.TRIANGLE) continue;
            float radius = switch (layerIndex) {
                case RitualRelief.OUTER -> RitualTimeline.GRAND_RADIUS;
                case RitualRelief.SUN -> RitualGrandSeal.SUN_RADIUS;
                default -> RitualGrandSeal.SEAL_RADIUS;
            };
            var placement = layer.placement(age);
            float rotation = (float)Math.toRadians(placement.degrees());
            pose.pushPose();
            pose.translate(placement.x(), RitualTimeline.grandHeight(visual.sealHeight)
                    + relief.height(layerIndex, radius, 0), placement.z());
            pose.mulPose(Axis.YP.rotation(rotation));
            float stagger = layerIndex * 0.018F;
            float progress = RitualTimeline.clamp((grand - stagger) / (1 - stagger));
            RitualDissolveRenderer.draw(out, pose, camera, rotation,
                    phase -> RitualDissolveRenderer.circle(radius, phase), 128, radius, progress,
                    alpha * 0.8F, RitualGrandSeal.GLOW_COLOR,
                    Math.max(0, RitualTimeline.grandHeight(visual.sealHeight) - 0.15F));
            pose.popPose();
        }
    }

    /** 常驻星点绑定当帧小阵局部轮廓，绝不采样旧的世界位置。 */
    private static void drawSatelliteMotes(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                            float age, float alpha, Camera camera) {
        if (!RitualConfig.PARTICLES.get()) return;
        ParticleStatus quality = Minecraft.getInstance().options.particles().get();
        if (quality == ParticleStatus.MINIMAL) return;
        int count = quality == ParticleStatus.DECREASED ? 2 : 6;
        for (int index = 0; index < RitualTimeline.SATELLITE_COUNT; index++) {
            float strength = alpha * RitualTimeline.satelliteAlpha(age, index)
                    * (1 - RitualDissolve.smooth(RitualDissolve.previous(age, index)));
            if (strength <= 0) continue;
            float rotation = RitualSatelliteStyle.rotation(age, index);
            float y = visual.satelliteHeight(age, index);
            float radius = RitualSatelliteStyle.radius(index);
            float build = RitualTimeline.satelliteProgress(age, index);
            pose.pushPose();
            pose.translate(RitualTimeline.satelliteX(age, index), y, RitualTimeline.satelliteZ(age, index));
            pose.mulPose(Axis.YP.rotation(rotation));
            Quaternionf facing = new Quaternionf().rotationY(-rotation).mul(camera.rotation());
            for (int slot = 0; slot < count; slot++) {
                float phase = RitualConstruction.fraction(age / 96 + slot / (float) count + index * 0.11F);
                RitualSatelliteStyle.Path path = build < 1
                        ? RitualSatelliteStyle.paths(index).get(slot % RitualSatelliteStyle.paths(index).size())
                        : RitualSatelliteStyle.outline(index);
                float reveal = path.reveal(build);
                if (reveal <= 0) continue;
                Point point = path.sample(build < 1 ? reveal : phase).scale(radius);
                point = new Point(point.x(), Math.min(Math.max(0, visual.ceiling - y - 0.08F), 0.12F + RitualRelief.smallY(age, index, path)), point.z());
                RitualPreludeRenderer.spark(out, pose, facing, point, 0.08F + radius * 0.012F,
                        strength * RitualDissolve.pulse(phase) * 0.65F, RitualSatelliteStyle.color(index));
            }
            pose.popPose();
        }
    }

    /** 独立尖角符印使用完整UV，不再从主阵图集中裁剪微型法阵。 */
    private static void glyph(VertexConsumer out, Matrix4f matrix, float radius, float alpha) {
        glyph(out, matrix, radius, alpha, 0x38A1FF);
    }

    private static void glyph(VertexConsumer out, Matrix4f matrix, float radius, float alpha, int rgb) {
        runeVertex(out, matrix, -radius, -radius, 0, 0, alpha, rgb);
        runeVertex(out, matrix, -radius, radius, 0, 1, alpha, rgb);
        runeVertex(out, matrix, radius, radius, 1, 1, alpha, rgb);
        runeVertex(out, matrix, radius, -radius, 1, 0, alpha, rgb);
    }

    private static void runeVertex(VertexConsumer out, Matrix4f matrix, float x, float z,
                                   float u, float v, float alpha, int rgb) {
        // 刻写批次遵循阵色；飞行批次独立输出纯白，不受此处配色影响。
        out.vertex(matrix, x, 0, z).color(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F,
                (rgb & 255) / 255.0F, RitualTimeline.clamp(alpha)).uv(u, v).endVertex();
    }

    private static void drawSatelliteGlyphs(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                             float age, float farFade) {
        for (int index = 0; index < RitualTimeline.SATELLITE_COUNT; index++) {
            float alpha = RitualTimeline.satelliteAlpha(age, index) * farFade;
            float progress = RitualTimeline.satelliteProgress(age, index);
            if (alpha <= 0 || progress <= 0) continue;
            float radius = RitualSatelliteStyle.radius(index);
            int rgb = RitualSatelliteStyle.color(index);
            float y = visual.satelliteHeight(age, index);
            float room = Math.max(0, visual.ceiling - y - 0.08F);
            pose.pushPose();
            pose.translate(RitualTimeline.satelliteX(age, index), y, RitualTimeline.satelliteZ(age, index));
            pose.mulPose(Axis.YP.rotation(RitualSatelliteStyle.rotation(age, index)));
            int lane = 0;
            for (RitualSatelliteStyle.Path path : RitualSatelliteStyle.paths(index)) {
                float strength = alpha * RitualSatelliteDynamics.etchingAlpha(age, index, path);
                if (strength > 0) {
                    Point tip = path.sample(path.reveal(progress)).scale(radius);
                    pose.pushPose();
                    pose.translate(tip.x(), Math.min(room, 0.09F + RitualRelief.smallY(age, index, path)), tip.z());
                    pose.mulPose(Axis.YP.rotation(age * 0.04F + lane));
                    glyph(out, pose.last().pose(), 0.19F + radius * 0.024F, strength * 0.75F, rgb);
                    pose.popPose();
                }
                lane++;
            }
            float ready = RitualSatelliteDynamics.readyAlpha(age, index);
            for (int slot = 0; slot < RitualSatelliteDynamics.ORBIT_GLYPHS && ready > 0; slot++) {
                Point point = RitualSatelliteDynamics.orbitGlyph(age, index, slot, room);
                pose.pushPose();
                pose.translate(point.x(), point.y(), point.z());
                pose.mulPose(Axis.YP.rotation(-age * 0.032F + slot));
                glyph(out, pose.last().pose(), 0.22F + radius * 0.026F,
                        alpha * ready * (0.4F + 0.12F * (float) Math.sin(age * 0.045 + slot)), rgb);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private static void drawEtchingGlyphs(VertexConsumer out, PoseStack pose, float progress,
                                          float radius, float age, float alpha, float size) {
        for (int lane = 0; lane < RitualConstruction.TRACE_COUNT; lane++) {
            Point point = RitualConstruction.tip(progress, lane, radius);
            pose.pushPose();
            pose.translate(point.x(), 0.045 + point.y(), point.z());
            pose.mulPose(Axis.YP.rotation(age * 0.07F + lane));
            glyph(out, pose.last().pose(), size * (1 + 0.2F * (float) Math.sin(age * 0.13 + lane)), alpha);
            pose.popPose();
        }
    }

    private static void drawRuneStreams(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                         float age, float farFade) {
        if (RitualConstruction.constructionAlpha(age) <= 0) return;
        for (int satellite = 0; satellite < RitualTimeline.SATELLITE_COUNT; satellite++) {
            for (int slot = 0; slot < RitualConstruction.RUNES_PER_SATELLITE; slot++) {
                int seed = satellite * RitualConstruction.RUNES_PER_SATELLITE + slot;
                float phase = RitualConstruction.flightPhase(age, seed, RitualConstruction.SATELLITE_FLIGHT_TICKS);
                float alpha = farFade * RitualConstruction.runeAlpha(age, seed, RitualConstruction.SATELLITE_FLIGHT_TICKS);
                if (alpha <= 0) continue;
                Point point = RitualConstruction.satelliteRune(age, satellite, slot, phase, visual.sealHeight, visual.ceiling);
                alpha *= RitualFocus.runeClarity((float) Math.hypot(point.x(), point.z()));
                flyingGlyph(out, pose, point, age, seed, 0.46F + phase * 0.16F, alpha);
            }
        }
    }

    private static void flyingGlyph(VertexConsumer out, PoseStack pose, Point point, float age,
                                     int seed, float size, float alpha) {
        pose.pushPose();
        pose.translate(point.x(), point.y(), point.z());
        pose.mulPose(Axis.YP.rotation(age * 0.045F + seed));
        pose.mulPose(Axis.XP.rotationDegrees(65));
        glyph(out, pose.last().pose(), size, alpha);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        glyph(out, pose.last().pose(), size, alpha * 0.65F);
        pose.popPose();
    }

    private static void seal(VertexConsumer out, Matrix4f matrix, int frame, float radius, float y, float alpha) {
        seal(out, matrix, frame, radius, y, alpha, 0xFFFFFF);
    }

    private static void seal(VertexConsumer out, Matrix4f matrix, int frame, float radius, float y,
                             float alpha, int rgb) {
        float u0 = ((frame % 4) * 512 + 8.5F) / 2048;
        float v0 = ((frame / 4) * 512 + 8.5F) / 2048;
        float u1 = ((frame % 4) * 512 + 503.5F) / 2048;
        float v1 = ((frame / 4) * 512 + 503.5F) / 2048;
        tex(out, matrix, -radius, y, -radius, u0, v0, alpha, rgb);
        tex(out, matrix, -radius, y, radius, u0, v1, alpha, rgb);
        tex(out, matrix, radius, y, radius, u1, v1, alpha, rgb);
        tex(out, matrix, radius, y, -radius, u1, v0, alpha, rgb);
    }

    private static void drawBeam(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                 float age, float farFade) {
        float top = RitualTimeline.grandHeight(visual.sealHeight);
        float bottom = RitualTimeline.beamBottom(age, top);
        float radius = RitualFinale.beamRadius(age);
        if (top <= bottom || radius <= 0 || farFade <= 0) return;
        RitualBeamRenderer.solid(out, pose.last().pose(), bottom, top, radius);
    }

    private static void drawChargeRings(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                        float age, float farFade) {
        float previous = RitualTimeline.previousSealsAlpha(age);
        if (previous <= 0) return;
        float alpha = RitualTimeline.fade(age) * farFade * previous;
        float build = RitualTimeline.mainProgress(age);
        Matrix4f matrix = pose.last().pose();
        float charge = RitualTimeline.channelProgress(age);
        float linkFade = RitualTimeline.channelAlpha(age)
                * (1 - RitualDissolve.smooth(RitualDissolve.previous(age, 0)));
        float clarity = RitualFocus.linkClarity(age);
        for (int i = 0; i < RitualTimeline.SATELLITE_COUNT; i++) {
            float x = RitualTimeline.satelliteX(age, i);
            float z = RitualTimeline.satelliteZ(age, i);
            float y = visual.satelliteHeight(age, i);
            float strength = RitualTimeline.satelliteAlpha(age, i) * farFade;
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotation(RitualSatelliteStyle.rotation(age, i)));
            if (RitualConfig.SEAL_WAVES.get()) {
                float pulse = RitualRelief.smallWave(age, i);
                if (pulse > 0) {
                    float r = RitualSatelliteStyle.radius(i);
                    Point last = null;
                    for (int k=0; k<=64; k++) {
                        double angle = TAU*k/64;
                        float ray = r*(1.035F + 0.07F*pulse*RitualRelief.ripple(angle,age));
                        Point pt = new Point((float)Math.cos(angle)*ray,
                                r*0.09F*pulse*RitualRelief.ripple(angle+0.2,age), (float)Math.sin(angle)*ray);
                        if (last != null) satelliteStroke(out,pose.last().pose(),last,pt,0,
                                r*0.012F,strength*pulse*0.46F,RitualSatelliteStyle.color(i));
                        last = pt;
                    }
                }
            }
            drawSatellite(out, pose.last().pose(), i, age, strength,
                    Math.max(0, visual.ceiling - y - 0.08F));
            pose.popPose();
            if (linkFade > 0 && strength > 0) {
                float reach = RitualTimeline.linkReach(age);
                // 八路保持近直线，但分别使用单束、双丝、三丝、断续脉冲四种节奏。
                float lane = RitualFocus.lanePulse(age, i);
                int strands = i % 4 == 0 ? 0 : 1;
                for (int strand = -strands; strand <= strands; strand++) {
                    if (i % 4 == 1 && strand == 0) continue;
                    drawLink(out, matrix, visual, age, i, strand, 0, reach,
                            strand == 0 ? 0.11F + charge * 0.07F : 0.045F,
                            strength * linkFade * clarity * lane * (strand == 0 ? 0.55F : 0.30F));
                }
                int packets = RitualFocus.lanePackets(i);
                for (int j = 0; j < packets; j++) {
                    float phase = RitualTimeline.linkPhase(age, i, j / (float) packets) * reach;
                    drawLink(out, matrix, visual, age, i, 0, Math.max(0, phase - (0.035F + i % 3 * 0.018F)), phase,
                            0.23F, strength * linkFade * reach * clarity * lane);
                    float py = RitualTimeline.linkHeight(phase, y, visual.sealHeight, visual.ceiling);
                    pose.pushPose();
                    pose.translate(x * (1 - phase), py, z * (1 - phase));
                    ring(out, pose.last().pose(), 0.28F + charge * 0.25F, 0.10F, 0,
                            strength * linkFade * reach * clarity * lane * 0.70F, RitualSatelliteStyle.color(i));
                    pose.popPose();
                }
                // 八阵之间形成错层星形连接，亮度缓慢呼吸，避免全屏高频闪烁。
                int next = (i + 3) % RitualTimeline.SATELLITE_COUNT;
                float lattice = RitualTimeline.clamp((age - RitualTimeline.CHANNEL_START_TICK) / 80) * linkFade
                        * Math.min(strength, RitualTimeline.satelliteAlpha(age, next) * farFade);
                glowLine(out, matrix, x, y, z, RitualTimeline.satelliteX(age, next),
                        visual.satelliteHeight(age, next), RitualTimeline.satelliteZ(age, next),
                        0.04F, lattice * clarity * (0.10F + 0.04F * (float) Math.sin(age * 0.035 + i)));
            }
        }
        drawChannelCenter(out, matrix, visual, age, farFade);
        drawRuneTrails(out, matrix, visual, age, farFade);
        // 引导中心仅是局部蓄能特效，不提前绘制主阵阵面或主阵大小的环。
        if (age >= RitualTimeline.SUMMON_TICKS) {
            if (age < RitualTimeline.BUILD_TICKS) {
                pose.pushPose();
                pose.translate(0, visual.sealHeight, 0);
                drawEtchingTraces(out, pose, build, RitualTimeline.RADIUS, age,
                        farFade * RitualConstruction.constructionAlpha(age), 0.12F);
                pose.popPose();
            }
            // 两道光波仅在主阵外沿扩散，不再让六道环和双螺旋反复扫过中央纹路。
            for (int i = 0; i < 2; i++) {
                float cycle = RitualConstruction.fraction((age - RitualTimeline.SUMMON_TICKS + i * 42) / 84);
                ring(out, matrix, 35.8F + cycle * 8, 0.12F + cycle * 0.10F,
                        visual.sealHeight - 1.2F - i * 1.5F,
                        alpha * RitualFocus.pulse(cycle) * RitualFocus.smooth(build * 5) * 0.42F);
            }
            // 末段只围绕外缘缓慢收束；新增上行接力由独立铺垫效果负责。
            float finalCharge = RitualFocus.smooth((build - 0.8F) * 5) * linkFade;
            for (int i = 0; i < 2; i++) {
                float cycle = RitualConstruction.fraction((age + i * 28) / 56);
                ring(out, matrix, 35.5F + (1 - cycle) * 5, 0.16F,
                        visual.sealHeight - 0.6F, alpha * finalCharge * RitualFocus.pulse(cycle) * 0.48F);
            }
        }
    }

    /** 光柱流环独立于已消散的主阵，始终沿巨型阵心至落点的同一根轴线下降。 */
    private static void drawBeamRings(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                       float age, float farFade) {
        if (age >= RitualTimeline.BEAM_START_TICK && age < RitualTimeline.IMPACT_TICK + 40) {
            Matrix4f matrix = pose.last().pose();
            float alpha = RitualTimeline.fade(age) * farFade;
            float beamTop = RitualTimeline.grandHeight(visual.sealHeight);
            float bottom = RitualTimeline.beamBottom(age, beamTop);
            float beamFade = RitualTimeline.clamp((RitualTimeline.IMPACT_TICK + 40 - age) / 25);
            for (int i = 0; i < 9; i++) {
                float cycle = ((age * 0.16F + i / 9.0F) % 1);
                float y = beamTop * (1 - cycle);
                if (y >= bottom) ring(out, matrix, RitualTimeline.BEAM_RADIUS - 0.3F, 0.3F,
                        y, alpha * beamFade * 0.65F, RitualGrandSeal.BEAM_COLOR);
            }
        }
    }

    /** 八阵不套相同圆环：每条路径按自己的时间窗刻写，尺寸和颜色也独立。 */
    private static void drawSatellite(VertexConsumer out, Matrix4f matrix, int index, float age,
                                       float alpha, float room) {
        float progress = RitualTimeline.satelliteProgress(age, index);
        if (progress <= 0 || alpha <= 0) return;
        float radius = RitualSatelliteStyle.radius(index);
        int rgb = RitualSatelliteStyle.color(index);
        float breath = alpha * (0.75F + 0.1F * (float) Math.sin(age * 0.07 + index));
        for (RitualSatelliteStyle.Path path : RitualSatelliteStyle.paths(index)) {
            float reveal = path.reveal(progress);
            float lift = RitualRelief.smallY(age, index, path);
            satellitePath(out, matrix, path, reveal, radius, Math.min(room, lift + 0.015F), breath, rgb,
                    RitualDissolve.previous(age, index));
            float etching = alpha * RitualSatelliteDynamics.etchingAlpha(age, index, path);
            if (etching > 0) {
                Point head = path.sample(reveal).scale(radius);
                // 多段光尾贴合折角，不能跨过未刻写纹路，也不再使用统一蓝色光笔。
                satelliteWindow(out, matrix, path, Math.max(0, reveal - 0.1F), reveal,
                        radius, Math.min(room, lift + 0.055F), 0.04F, etching * 0.8F, rgb);
                float flare = 0.085F + 0.025F * (float) Math.sin(age * 0.08 + index);
                satelliteStroke(out, matrix, new Point(head.x() - flare, 0, head.z()),
                        new Point(head.x() + flare, 0, head.z()), Math.min(room, lift + 0.06F), 0.022F, etching, rgb);
                satelliteStroke(out, matrix, new Point(head.x(), 0, head.z() - flare),
                        new Point(head.x(), 0, head.z() + flare), Math.min(room, lift + 0.06F), 0.022F, etching, rgb);
            }
        }
        float ready = RitualSatelliteDynamics.readyAlpha(age, index)
                * (1 - RitualDissolve.smooth(RitualDissolve.previous(age, index)));
        RitualSatelliteStyle.Path outline = RitualSatelliteStyle.outline(index);
        if (ready > 0) {
            // 只留一道贴近阵面的柔光回声，轮廓不再堆叠成多层旋转碎影。
            float pulse = RitualSatelliteDynamics.echoPhase(age, index, 0);
            satellitePath(out, matrix, outline, 1, radius * (0.98F + pulse * 0.04F),
                    Math.min(room, 0.10F + pulse * 0.22F),
                    breath * ready * RitualSatelliteDynamics.pulseEnvelope(pulse) * 0.18F, rgb);
            // 三颗轮廓流星具有渐亮的分段拖尾，沿真实折线行走，不在凹角抄近路。
            for (int slot = 0; slot < RitualSatelliteDynamics.COMETS; slot++) {
                float phase = RitualSatelliteDynamics.flowPhase(age, index, slot);
                for (int step = 0; step < 8; step++) {
                    float from = RitualConstruction.fraction(phase - (8 - step) * 0.007F);
                    float to = from + 0.007F;
                    float glow = alpha * ready * (step + 1) / 10;
                    satelliteWindow(out, matrix, outline, from, Math.min(1, to), radius,
                            Math.min(room, 0.065F), 0.035F + step * 0.002F, glow, rgb);
                    if (to > 1) satelliteWindow(out, matrix, outline, 0, to - 1, radius,
                            Math.min(room, 0.065F), 0.035F + step * 0.002F, glow, rgb);
                }
            }
        }
        // 每个小阵完成时只播一次1.6秒扩散脉冲，不提前触发中心引导或主阵。
        float completion = RitualSatelliteDynamics.completionAlpha(age, index);
        if (completion > 0) {
            float phase = RitualSatelliteDynamics.completionPhase(age, index);
            satellitePath(out, matrix, outline, 1, radius * (1 + phase * 0.18F),
                    Math.min(room, 0.08F + phase * 0.65F), alpha * completion, rgb);
        }
    }

    /** 只绘制路径的一个窗口，按真实顶点分段，因此月牙、齿轮、星形拐角也不会穿线。 */
    private static void satelliteWindow(VertexConsumer out, Matrix4f matrix, RitualSatelliteStyle.Path path,
                                         float from, float to, float scale, float y,
                                         float width, float alpha, int rgb) {
        if (to <= from || alpha <= 0) return;
        int segments = path.points().size() - 1;
        float end = Math.min(1, to) * segments;
        for (int segment = Math.max(0, (int) (from * segments)); segment < segments && segment < end; segment++) {
            Point a = path.sample(Math.max(from, segment / (float) segments)).scale(scale);
            Point b = path.sample(Math.min(to, (segment + 1) / (float) segments)).scale(scale);
            satelliteStroke(out, matrix, a, b, y, width * 2.6F, alpha * 0.12F, rgb);
            satelliteStroke(out, matrix, a, b, y + 0.002F, width, alpha, rgb);
        }
    }

    private static void satellitePath(VertexConsumer out, Matrix4f matrix, RitualSatelliteStyle.Path path,
                                       float reveal, float scale, float y, float alpha, int rgb) {
        satellitePath(out, matrix, path, reveal, scale, y, alpha, rgb, 0);
    }

    private static void satellitePath(VertexConsumer out, Matrix4f matrix, RitualSatelliteStyle.Path path,
                                       float reveal, float scale, float y, float alpha, int rgb, float dissolve) {
        RitualDisintegrationRenderer.satellite(out, matrix, path, reveal, scale, y, alpha, rgb, dissolve);
    }

    // Broken light well: a faint vertical face with a bright lower lip and spaced dividers.
    private static void edge(VertexConsumer out, Matrix4f m, Point a, Point b, float depth,
                             float ink, boolean notch, int color) {
        if (ink <= 0) return;
        float alpha = ink * (notch ? 0.26F : 0.085F);
        tinted(out, m, a.x(), a.y(), a.z(), alpha, color);
        tinted(out, m, b.x(), b.y(), b.z(), alpha, color);
        tinted(out, m, b.x(), b.y()-depth, b.z(), alpha*0.25F, color);
        tinted(out, m, a.x(), a.y()-depth, a.z(), alpha*0.25F, color);
        satelliteStroke(out, m, a, b, -depth, depth*0.085F, ink*(notch ? 0.88F : 0.48F), color);
    }

    static void satelliteStroke(VertexConsumer out, Matrix4f m, Point a, Point b,
                                         float y, float width, float alpha, int rgb) {
        float dx = b.x() - a.x(), dz = b.z() - a.z();
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.00001F) return;
        float nx = -dz / length * width, nz = dx / length * width;
        tinted(out, m, a.x() - nx, a.y() + y, a.z() - nz, alpha, rgb);
        tinted(out, m, a.x() + nx, a.y() + y, a.z() + nz, alpha, rgb);
        tinted(out, m, b.x() + nx, b.y() + y, b.z() + nz, alpha, rgb);
        tinted(out, m, b.x() - nx, b.y() + y, b.z() - nz, alpha, rgb);
        // 保留侧视厚度，但不引入新的实体或全屏叠色。
        tinted(out, m, a.x(), a.y() + y - width * 0.5F, a.z(), alpha * 0.55F, rgb);
        tinted(out, m, a.x(), a.y() + y + width * 0.5F, a.z(), alpha * 0.55F, rgb);
        tinted(out, m, b.x(), b.y() + y + width * 0.5F, b.z(), alpha * 0.55F, rgb);
        tinted(out, m, b.x(), b.y() + y - width * 0.5F, b.z(), alpha * 0.55F, rgb);
    }

    static void tinted(VertexConsumer out, Matrix4f m, float x, float y, float z, float alpha, int rgb) {
        out.vertex(m, x, y, z).color(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F,
                (rgb & 255) / 255.0F, RitualTimeline.clamp(alpha)).endVertex();
    }

    /** 八阵待机结束后在剩余引导时间内中心蓄能，最低粒子设置下仍完整可见。 */
    private static void drawChannelCenter(VertexConsumer out, Matrix4f matrix, RitualClient.Visual visual,
                                           float age, float farFade) {
        float alpha = RitualTimeline.channelCenterAlpha(age) * farFade;
        if (alpha <= 0) return;
        float charge = RitualTimeline.channelProgress(age);
        float elapsed = age - RitualTimeline.CHANNEL_START_TICK;
        // 收缩环先出现，轨道锁环居中接力，螺旋只在最后蓄能时增强。
        for (int i = 0; i < 3; i++) {
            float phase = RitualConstruction.fraction(elapsed / 64 + i / 6.0F);
            float envelope = (float) Math.sin(phase * Math.PI);
            ring(out, matrix, 0.8F + (1 - phase) * (10 + charge * 3), 0.18F + phase * 0.2F,
                    visual.sealHeight, alpha * envelope * (0.4F + charge * 0.35F));
        }
        // 八股弯曲光流旋入同一个中心，粒子沿相同路径运动。
        for (int arm = 0; arm < RitualTimeline.SATELLITE_COUNT; arm++) {
            Point previous = RitualConstruction.channelSpiral(age, arm, 0, visual.sealHeight, visual.ceiling);
            for (int step = 1; step <= 48; step++) {
                float phase = step / 48.0F;
                Point point = RitualConstruction.channelSpiral(age, arm, phase, visual.sealHeight, visual.ceiling);
                float flow = 0.55F + 0.25F * (float) Math.sin(phase * 18 - elapsed * 0.14 + arm);
                glowLine(out, matrix, previous.x(), previous.y(), previous.z(), point.x(), point.y(), point.z(),
                        0.055F + phase * 0.08F, alpha * flow * RitualFocus.spiralStrength(age) * (0.45F + charge * 0.35F));
                previous = point;
            }
        }
        // 三个反向旋转的立体光环围绕核心，避免中心只剩一个平面亮点。
        for (int layer = 0; layer < 3; layer++) {
            Point previous = RitualConstruction.channelOrbit(age, layer, 0, visual.sealHeight, visual.ceiling);
            for (int step = 1; step <= 64; step++) {
                Point point = RitualConstruction.channelOrbit(age, layer, step / 64.0F,
                        visual.sealHeight, visual.ceiling);
                glowLine(out, matrix, previous.x(), previous.y(), previous.z(), point.x(), point.y(), point.z(),
                        0.1F + charge * 0.06F, alpha * RitualFocus.orbitStrength(age) * (0.45F + charge * 0.3F));
                previous = point;
            }
        }
        float core = 0.6F + charge * 0.45F + 0.08F * (float) Math.sin(elapsed * 0.1);
        ring(out, matrix, core, 0.35F, visual.sealHeight, alpha * 0.95F);
        glowLine(out, matrix, -core, visual.sealHeight, 0, core, visual.sealHeight, 0, 0.12F, alpha);
        glowLine(out, matrix, 0, visual.sealHeight, -core, 0, visual.sealHeight, core, 0.12F, alpha);
    }

    private static void drawEtchingTraces(VertexConsumer out, PoseStack pose, float progress,
                                           float radius, float age, float alpha, float width) {
        if (alpha <= 0) return;
        Matrix4f matrix = pose.last().pose();
        for (int lane = 0; lane < RitualConstruction.TRACE_COUNT; lane++) {
            float phase = RitualConstruction.tracePhase(progress, lane);
            Point head = RitualConstruction.tip(progress, lane, radius);
            float headY = head.y();
            Point previous = null;
            // 轨迹只追随当前新增的图层，不用整圈光环代替构建位置。
            for (int step = 0; step <= 8; step++) {
                float p = phase - (8 - step) * 0.006F;
                if (p < 0) continue;
                Point point = RitualConstruction.stroke(progress, lane, p).scale(radius);
                if (previous != null && Math.hypot(point.x()-previous.x(),point.z()-previous.z()) < 0.85) glowLine(out, matrix, previous.x(), previous.y()+0.04F, previous.z(),
                        point.x(), point.y()+0.04F, point.z(), width, alpha * (0.2F + step * 0.1F));
                previous = point;
            }
            float flare = width * (3.5F + 1.2F * (float) Math.sin(age * 0.1 + lane));
            glowLine(out, matrix, head.x() - flare, headY + 0.055F, head.z(),
                    head.x() + flare, headY + 0.055F, head.z(), width * 0.65F, alpha);
            glowLine(out, matrix, head.x(), headY + 0.055F, head.z() - flare,
                    head.x(), headY + 0.055F, head.z() + flare, width * 0.65F, alpha);
            pose.pushPose();
            pose.translate(head.x(), headY + 0.06, head.z());
            float pulse = RitualConstruction.fraction(age / 24 + lane * 0.137F);
            ring(out, pose.last().pose(), width * (2 + pulse * 9), width, 0,
                    alpha * (1 - pulse) * 0.7F);
            pose.popPose();
        }
    }

    private static void drawRuneTrails(VertexConsumer out, Matrix4f matrix, RitualClient.Visual visual,
                                        float age, float farFade) {
        if (RitualConstruction.constructionAlpha(age) <= 0) return;
        for (int satellite = 0; satellite < RitualTimeline.SATELLITE_COUNT; satellite++) {
            for (int slot = 0; slot < RitualConstruction.RUNES_PER_SATELLITE; slot++) {
                runeTrail(out, matrix, visual, age, farFade, satellite, slot);
            }
        }
    }

    private static void runeTrail(VertexConsumer out, Matrix4f matrix, RitualClient.Visual visual,
                                   float age, float farFade, int satellite, int slot) {
        float period = RitualConstruction.SATELLITE_FLIGHT_TICKS;
        int seed = satellite * RitualConstruction.RUNES_PER_SATELLITE + slot;
        int rgb = RitualSatelliteStyle.color(satellite);
        float phase = RitualConstruction.flightPhase(age, seed, period);
        float alpha = farFade * RitualConstruction.runeAlpha(age, seed, period);
        Point head = RitualConstruction.satelliteRune(age, satellite, slot, phase, visual.sealHeight, visual.ceiling);
        alpha *= RitualFocus.runeClarity((float) Math.hypot(head.x(), head.z()));
        if (alpha <= 0) return;
        Point previous = null;
        for (int step = 0; step <= 6; step++) {
            float lag = (6 - step) * 0.55F;
            float p = phase - lag / period;
            if (p < 0) continue;
            Point point = RitualConstruction.satelliteRune(age - lag, satellite, slot, p, visual.sealHeight, visual.ceiling);
            if (previous != null) glowLine(out, matrix, previous.x(), previous.y(), previous.z(),
                    point.x(), point.y(), point.z(), 0.085F, alpha * step / 9, rgb);
            previous = point;
        }
    }

    private static void drawLink(VertexConsumer out, Matrix4f m, RitualClient.Visual visual,
                                 float age, int index, int strand, float from, float to,
                                 float width, float alpha) {
        if (to <= from || alpha <= 0) return;
        float x = RitualTimeline.satelliteX(age, index), z = RitualTimeline.satelliteZ(age, index);
        float y = visual.satelliteHeight(age, index), orbit = RitualTimeline.satelliteOrbit(index);
        int segments = Math.max(2, (int) Math.ceil((to - from) * 48));
        float lastX = 0, lastY = 0, lastZ = 0;
        for (int step = 0; step <= segments; step++) {
            float p = from + (to - from) * step / segments;
            float envelope = (float) Math.sin(p * Math.PI);
            double twist = p * TAU * 3 - age * 0.09 + index;
            float side = strand * envelope * 1.7F * (float) Math.cos(twist);
            float px = x * (1 - p) - z / orbit * side;
            float pz = z * (1 - p) + x / orbit * side;
            float py = RitualTimeline.linkHeight(p, y, visual.sealHeight, visual.ceiling);
            float room = Math.max(0, Math.min(1.7F, Math.min(py - 0.2F, visual.ceiling - py)));
            py += strand * envelope * room * (float) Math.sin(twist);
            if (step > 0) glowLine(out, m, lastX, lastY, lastZ, px, py, pz, width, alpha,
                    RitualSatelliteStyle.color(index));
            lastX = px;
            lastY = py;
            lastZ = pz;
        }
    }

    /** 两个正交截面保证光流从地面、侧面与高空观看均有厚度。 */
    static void glowLine(VertexConsumer out, Matrix4f m, float x0, float y0, float z0,
                                 float x1, float y1, float z1, float width, float alpha) {
        glowLine(out, m, x0, y0, z0, x1, y1, z1, width, alpha, 0x38A1FF);
    }

    static void glowLine(VertexConsumer out, Matrix4f m, float x0, float y0, float z0,
                                 float x1, float y1, float z1, float width, float alpha, int rgb) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float horizontal = (float) Math.sqrt(dx * dx + dz * dz);
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.0001F || alpha <= 0) return;
        float nx = horizontal < 0.0001F ? 1 : -dz / horizontal;
        float nz = horizontal < 0.0001F ? 0 : dx / horizontal;
        lineQuad(out, m, x0, y0, z0, x1, y1, z1, nx * width, 0, nz * width, alpha, rgb);
        lineQuad(out, m, x0, y0, z0, x1, y1, z1,
                -dy * nz / length * width, (dz * nx - dx * nz) / length * width,
                dy * nx / length * width, alpha * 0.8F, rgb);
    }

    private static void lineQuad(VertexConsumer out, Matrix4f m, float x0, float y0, float z0,
                                 float x1, float y1, float z1, float nx, float ny, float nz, float alpha, int rgb) {
        tinted(out, m, x0 - nx, y0 - ny, z0 - nz, alpha, rgb);
        tinted(out, m, x0 + nx, y0 + ny, z0 + nz, alpha, rgb);
        tinted(out, m, x1 + nx, y1 + ny, z1 + nz, alpha, rgb);
        tinted(out, m, x1 - nx, y1 - ny, z1 - nz, alpha, rgb);
    }

    private static void arc(VertexConsumer out, Matrix4f m, float radius, float width, float y,
                            float start, float sweep, float alpha) {
        for (int i = 0; i < 40; i++) {
            double a = start + sweep * i / 40, b = start + sweep * (i + 1) / 40;
            float fade = alpha * (float) Math.sin((i + 0.5) / 40 * Math.PI);
            color(out, m, (float) Math.cos(a) * radius, y, (float) Math.sin(a) * radius, fade);
            color(out, m, (float) Math.cos(b) * radius, y, (float) Math.sin(b) * radius, fade);
            color(out, m, (float) Math.cos(b) * (radius + width), y, (float) Math.sin(b) * (radius + width), 0);
            color(out, m, (float) Math.cos(a) * (radius + width), y, (float) Math.sin(a) * (radius + width), 0);
        }
    }

    private static void ring(VertexConsumer out, Matrix4f m, float radius, float width, float y, float alpha) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            color(out, m, COS[i] * radius, y, SIN[i] * radius, alpha);
            color(out, m, COS[i + 1] * radius, y, SIN[i + 1] * radius, alpha);
            color(out, m, COS[i + 1] * (radius + width), y, SIN[i + 1] * (radius + width), 0);
            color(out, m, COS[i] * (radius + width), y, SIN[i] * (radius + width), 0);
        }
    }

    private static void ring(VertexConsumer out, Matrix4f m, float radius, float width, float y,
                             float alpha, int rgb) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            tinted(out, m, COS[i] * radius, y, SIN[i] * radius, alpha, rgb);
            tinted(out, m, COS[i + 1] * radius, y, SIN[i + 1] * radius, alpha, rgb);
            tinted(out, m, COS[i + 1] * (radius + width), y, SIN[i + 1] * (radius + width), 0, rgb);
            tinted(out, m, COS[i] * (radius + width), y, SIN[i] * (radius + width), 0, rgb);
        }
    }

    private static void tex(VertexConsumer out, Matrix4f m, float x, float y, float z,
                            float u, float v, float alpha, int rgb) {
        out.vertex(m, x, y, z).color(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F,
                (rgb & 255) / 255.0F, RitualTimeline.clamp(alpha)).uv(u, v).endVertex();
    }

    private static void color(VertexConsumer out, Matrix4f m, float x, float y, float z, float alpha) {
        out.vertex(m, x, y, z).color(0.22F, 0.63F, 1.0F, RitualTimeline.clamp(alpha)).endVertex();
    }

    private RitualRenderer() { }
}
