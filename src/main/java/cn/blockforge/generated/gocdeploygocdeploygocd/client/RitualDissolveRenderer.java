package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConfig;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualDissolve;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import org.joml.Quaternionf;

/** 与阵面共用世界变换和兼容批次，退场星点是固定槽位，无世界残留。 */
final class RitualDissolveRenderer {
    static Point circle(float radius, double phase) {
        double angle = phase * Math.PI * 2;
        return new Point((float) Math.cos(angle) * radius, 0, (float) Math.sin(angle) * radius);
    }

    static void draw(VertexConsumer out, PoseStack pose, Camera camera, float localRotation,
                     DoubleFunction<Point> outline, int segments, float radius, float progress, float alpha, int rgb,
                     float dropRoom) {
        if (progress <= 0 || progress >= 1 || alpha <= 0) return;
        float q = RitualDissolve.smooth(progress);
        float glow = RitualDissolve.pulse(progress) * alpha;
        // 只有一道收束边缘，不复制完整阵图，中心保持留白。
        Point previous = outline.apply(0).scale(1 - q * 0.10F);
        for (int i = 1; i <= segments; i++) {
            Point point = outline.apply(i / (double) segments).scale(1 - q * 0.10F);
            RitualRenderer.satelliteStroke(out, pose.last().pose(), previous, point,
                    -Math.min(dropRoom, 0.15F + q * 0.45F), Math.max(0.025F, radius * 0.0015F),
                    glow * 0.55F, rgb);
            previous = point;
        }
        if (!RitualConfig.PARTICLES.get()) return;
        ParticleStatus quality = Minecraft.getInstance().options.particles().get();
        if (quality == ParticleStatus.MINIMAL) return;
        int stride = quality == ParticleStatus.DECREASED ? 3 : 1;
        int count = RitualDissolve.moteCount(radius);
        // 抵消阵面局部自转后再朝向镜头，转动视角时不会压扁或锁在屏幕上。
        Quaternionf facing = new Quaternionf().rotationY(-localRotation).mul(camera.rotation());
        for (int slot = 0; slot < count; slot += stride) {
            float phase = RitualDissolve.motePhase(progress, slot, count);
            Point mote = RitualDissolve.mote(outline.apply(slot / (double) count), phase, radius, slot);
            mote = new Point(mote.x(), Math.max(-dropRoom, mote.y()), mote.z());
            float strength = RitualDissolve.pulse(phase) * alpha * 0.72F;
            float size = Math.min(0.65F, 0.09F + radius * 0.004F) * (1 - phase * 0.6F);
            RitualPreludeRenderer.spark(out, pose, facing, mote, size, strength, rgb);
        }
    }

    private RitualDissolveRenderer() { }
}
