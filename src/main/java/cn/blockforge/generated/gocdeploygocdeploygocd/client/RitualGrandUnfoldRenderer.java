package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConfig;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConvergence;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualDisintegration;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandUnfold;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualFocus;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import org.joml.Matrix4f;

/** 共享双面加色批次；光幕向下渐隐，星芒面向相机，阵面本身绝不朝向相机。 */
final class RitualGrandUnfoldRenderer {
    static void draw(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                     float age, float alpha, Camera camera) {
        drawEffects(out, pose, visual, age, alpha, camera, false);
    }

    static void drawFocus(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                          float age, float alpha, Camera camera) {
        drawEffects(out, pose, visual, age, alpha, camera, true);
    }

    private static void drawEffects(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                                    float age, float alpha, Camera camera, boolean focus) {
        if (!focus && RitualGrandUnfold.envelope(age) <= 0) return;
        boolean enabled = RitualConfig.PARTICLES.get();
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        int quality = !enabled ? 0 : status == ParticleStatus.MINIMAL ? 1 : status == ParticleStatus.DECREASED ? 2 : 3;
        pose.pushPose();
        try {
            if (!focus) pose.translate(0, RitualTimeline.grandHeight(visual.sealHeight), 0);
            // emit已在世界格数中求值，这里不能再乘grandScale，避免二次缩放。
            Matrix4f matrix = pose.last().pose();
            RitualGrandUnfold.Sink sink = new RitualGrandUnfold.Sink() {
                @Override
                public void line(Point a, Point b, float width, float strength, int color) {
                    ribbon(out, matrix, camera, a, b, width * 3.6F, strength * alpha * 0.14F, color);
                    ribbon(out, matrix, camera, a, b, width, strength * alpha, color);
                }
                @Override
                public void curtain(Point a, Point b, float drop, float strength, int color) {
                    // 顶边明亮，下缘为零透明度，深度测试仍由原COLOR批次负责。
                    vertex(out, matrix, a.x(), a.y(), a.z(), strength * alpha, color);
                    vertex(out, matrix, b.x(), b.y(), b.z(), strength * alpha, color);
                    vertex(out, matrix, b.x(), b.y() - drop, b.z(), 0, color);
                    vertex(out, matrix, a.x(), a.y() - drop, a.z(), 0, color);
                }
                @Override
                public void star(Point point, float size, float strength, int color) {
                    pose.pushPose();
                    pose.translate(point.x(), point.y(), point.z());
                    pose.mulPose(camera.rotation());
                    Matrix4f local = pose.last().pose();
                    diamond(out, local, size * 2, size * 2, strength * alpha * 0.12F, color);
                    diamond(out, local, size, size * 0.20F, strength * alpha, color);
                    diamond(out, local, size * 0.17F, size * 1.5F, strength * alpha, color);
                    pose.popPose();
                }
            };
            if (focus) {
                RitualFocus.emit(age, visual.sealHeight, visual.ceiling, quality, sink);
                RitualConvergence.emitCenter(age, visual.sealHeight, quality, sink);
                RitualDisintegration.emitOnset(age, visual.sealHeight, visual.ceiling, sink);
            } else RitualGrandUnfold.emit(age, quality, sink);
        } finally {
            pose.popPose();
        }
    }

    /** 用相机方向展宽，仰视和近乎平视都不会退化成不可见的细线。 */
    private static void ribbon(VertexConsumer out, Matrix4f matrix, Camera camera, Point a, Point b,
                               float width, float alpha, int color) {
        float dx = b.x() - a.x(), dy = b.y() - a.y(), dz = b.z() - a.z();
        if (dx * dx + dy * dy + dz * dz < 0.000001F || alpha <= 0) return;
        var look = camera.getLookVector();
        float nx = dy * look.z() - dz * look.y();
        float ny = dz * look.x() - dx * look.z();
        float nz = dx * look.y() - dy * look.x();
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 0.00001F) {
            var left = camera.getLeftVector();
            nx = left.x(); ny = left.y(); nz = left.z(); length = 1;
        }
        nx *= width / length; ny *= width / length; nz *= width / length;
        vertex(out, matrix, a.x() - nx, a.y() - ny, a.z() - nz, alpha, color);
        vertex(out, matrix, a.x() + nx, a.y() + ny, a.z() + nz, alpha, color);
        vertex(out, matrix, b.x() + nx, b.y() + ny, b.z() + nz, alpha, color);
        vertex(out, matrix, b.x() - nx, b.y() - ny, b.z() - nz, alpha, color);
    }
    private static void diamond(VertexConsumer out, Matrix4f matrix, float x, float y, float alpha, int color) {
        vertex(out, matrix, -x, 0, 0, alpha, color);
        vertex(out, matrix, 0, -y, 0, alpha, color);
        vertex(out, matrix, x, 0, 0, alpha, color);
        vertex(out, matrix, 0, y, 0, alpha, color);
    }
    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, float alpha, int color) {
        out.vertex(m, x, y, z).color(((color >> 16) & 255) / 255.0F, ((color >> 8) & 255) / 255.0F,
                (color & 255) / 255.0F, RitualTimeline.clamp(alpha)).endVertex();
    }
    private RitualGrandUnfoldRenderer() { }
}
