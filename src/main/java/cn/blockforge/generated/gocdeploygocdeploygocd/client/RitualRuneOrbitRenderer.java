package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConfig;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConvergence;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualPrelude;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualRuneOrbits;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import org.joml.Matrix4f;

/** 符文字形复用现有八种矢量笔画；黑色走普通混合，不能走加色通道。 */
final class RitualRuneOrbitRenderer {
    private static int stride() {
        if (!RitualConfig.PARTICLES.get()) return 0;
        return switch (Minecraft.getInstance().options.particles().get()) {
            case MINIMAL -> 0;
            case DECREASED -> 3;
            default -> 1;
        };
    }

    static void satellites(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                           float age, float alpha, Camera camera) {
        int stride = stride();
        if (stride == 0) return;
        for (int index = 0; index < RitualTimeline.SATELLITE_COUNT; index++) {
            for (int slot = 0; slot < RitualRuneOrbits.SATELLITE_RUNES; slot += stride) {
                RitualRuneOrbits.Rune rune = RitualRuneOrbits.satellite(age, index, slot,
                        visual.satelliteHeight(age, index), visual.ceiling);
                glyph(out, pose, camera, rune, age, alpha, RitualSatelliteStyle.color(index), true);
            }
        }
    }

    static void earth(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                      float age, float alpha, Camera camera) {
        int stride = stride();
        if (stride == 0 || age <= RitualRuneOrbits.EARTH_START || age >= RitualRuneOrbits.OUTER_END) return;
        if (age < RitualRuneOrbits.RETURN_END) {
            for (int slot = 0; slot < RitualRuneOrbits.EARTH_RUNES; slot += stride) {
                float ground = visual.earthGround(slot);
                if (!Float.isFinite(ground)) continue;
                RitualRuneOrbits.Rune rune = RitualRuneOrbits.earth(age, slot, ground);
                glyph(out, pose, camera, rune, age, alpha, 0x000000, false);
            }
        }
        for (int slot = 0; slot < RitualRuneOrbits.OUTER_RUNES; slot += stride) {
            if (RitualRuneOrbits.outerPurple(slot)) continue;
            float ground = visual.earthGround(slot % RitualRuneOrbits.EARTH_RUNES);
            if (!Float.isFinite(ground)) continue;
            glyph(out, pose, camera, RitualRuneOrbits.outer(age, slot, ground),
                    age, alpha, 0x000000, false);
        }
    }

    /** 暗紫符文走独立加色批次，不给黑色笔画添白边，也不重复绘制紫色实体。 */
    static void outerGlow(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                          float age, float alpha, Camera camera) {
        int stride = stride();
        if (stride == 0 || age <= RitualRuneOrbits.EARTH_START || age >= RitualRuneOrbits.OUTER_END) return;
        for (int slot = 0; slot < RitualRuneOrbits.OUTER_RUNES; slot += stride) {
            if (!RitualRuneOrbits.outerPurple(slot)) continue;
            float ground = visual.earthGround(slot % RitualRuneOrbits.EARTH_RUNES);
            if (!Float.isFinite(ground)) continue;
            glyph(out, pose, camera, RitualRuneOrbits.outer(age, slot, ground),
                    age, alpha, RitualRuneOrbits.OUTER_COLOR, true);
        }
    }

    static void convergence(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                            float age, float alpha, Camera camera) {
        int stride = stride();
        if (stride == 0 || age <= RitualConvergence.START || age >= RitualConvergence.END) return;
        for (int source = 0; source <= RitualConvergence.MAIN; source++) {
            for (int slot = 0; slot < RitualConvergence.count(source); slot += stride) {
                RitualConvergence.Mote mote = RitualConvergence.mote(age, source, slot,
                        visual.sealHeight, visual.ceiling);
                if (mote.alpha() <= 0) continue;
                glyph(out, pose, camera, new RitualRuneOrbits.Rune(mote.point(), mote.size(), mote.alpha(), mote.glyph()),
                        age, alpha, mote.color(), true);
            }
        }
    }

    private static void glyph(VertexConsumer out, PoseStack pose, Camera camera, RitualRuneOrbits.Rune rune,
                              float age, float alpha, int rgb, boolean glow) {
        if (rune.alpha() <= 0) return;
        pose.pushPose();
        pose.translate(rune.point().x(), rune.point().y(), rune.point().z());
        pose.mulPose(camera.rotation());
        // 黑符文随高速旋流倾斜摆动；彩色小阵符文保持原有姿态。
        float tilt = glow && rgb != RitualRuneOrbits.OUTER_COLOR
                ? (float) Math.sin(age * 0.017 + rune.glyph()) * 0.25F
                : -0.30F + (float) Math.sin(age * 0.017 * RitualRuneOrbits.EARTH_SPEED + rune.glyph()) * 0.38F;
        pose.mulPose(Axis.ZP.rotation(tilt));
        pose.scale(rune.size(), rune.size(), rune.size());
        Matrix4f matrix = pose.last().pose();
        // 黑符文只绘制纯黑笔画，不绘制描边、光晕或残影。
        for (RitualPrelude.Stroke stroke : RitualPrelude.glyph(rune.glyph())) {
            if (glow) RitualPreludeRenderer.line(out, matrix, stroke.ax(), stroke.ay(), stroke.bx(), stroke.by(),
                    0.24F, alpha * rune.alpha() * 0.18F, rgb);
            RitualPreludeRenderer.line(out, matrix, stroke.ax(), stroke.ay(), stroke.bx(), stroke.by(),
                    glow ? 0.075F : RitualRuneOrbits.EARTH_CORE_WIDTH, alpha * rune.alpha(), rgb);
        }
        pose.popPose();
    }
    private RitualRuneOrbitRenderer() { }
}
