package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualFinale;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** 无贴图封闭柱体；柱身与紫辉分批，退场缩径而不是透明渐隐。 */
final class RitualBeamRenderer {
    static final int SEGMENTS = 96;

    static void solid(VertexConsumer out, Matrix4f matrix, float bottom, float top, float radius) {
        if (radius <= 0 || top <= bottom) return;
        for (int i = 0; i < SEGMENTS; i++) {
            double a = i * Math.PI * 2 / SEGMENTS, b = (i + 1) * Math.PI * 2 / SEGMENTS;
            float ax = (float) Math.cos(a) * radius, az = (float) Math.sin(a) * radius;
            float bx = (float) Math.cos(b) * radius, bz = (float) Math.sin(b) * radius;
            vertex(out, matrix, ax, bottom, az, 1);
            vertex(out, matrix, bx, bottom, bz, 1);
            vertex(out, matrix, bx, top, bz, 1);
            vertex(out, matrix, ax, top, az, 1);
            // 两端封口；从下方、上方和柱内均不透出背景或十字薄片。
            cap(out, matrix, ax, az, bx, bz, bottom);
            cap(out, matrix, ax, az, bx, bz, top);
        }
    }

    private static void cap(VertexConsumer out, Matrix4f matrix, float ax, float az, float bx, float bz, float y) {
        vertex(out, matrix, 0, y, 0, 1);
        vertex(out, matrix, ax, y, az, 1);
        vertex(out, matrix, bx, y, bz, 1);
        vertex(out, matrix, 0, y, 0, 1);
    }

    static void glow(VertexConsumer out, Matrix4f matrix, float bottom, float top, float radius, float alpha) {
        if (radius <= 0 || top <= bottom || alpha <= 0) return;
        // 有限四层近邻光晕；大小随真实柱径收束，避免退场后悬留透明柱壳。
        for (int shell = 0; shell < 4; shell++) {
            float r = radius * (1.025F + shell * 0.12F);
            float strength = alpha * (shell == 0 ? 0.20F : 0.10F / shell);
            for (int i = 0; i < SEGMENTS; i++) {
                double a = i * Math.PI * 2 / SEGMENTS, b = (i + 1) * Math.PI * 2 / SEGMENTS;
                float ax = (float) Math.cos(a) * r, az = (float) Math.sin(a) * r;
                float bx = (float) Math.cos(b) * r, bz = (float) Math.sin(b) * r;
                vertex(out, matrix, ax, bottom, az, strength);
                vertex(out, matrix, bx, bottom, bz, strength);
                vertex(out, matrix, bx, top, bz, strength);
                vertex(out, matrix, ax, top, az, strength);
            }
        }
        // 发射口与下降前沿的径向紫辉，从实心边界平滑衰减到零，不能留下硬边圆盘。
        for (int i = 0; i < SEGMENTS; i++) {
            double a = i * Math.PI * 2 / SEGMENTS, b = (i + 1) * Math.PI * 2 / SEGMENTS;
            for (float y : new float[]{bottom - 0.015F, top + 0.015F}) {
                vertex(out, matrix, (float) Math.cos(a) * radius, y, (float) Math.sin(a) * radius, alpha * 0.48F);
                vertex(out, matrix, (float) Math.cos(a) * radius * 1.8F, y, (float) Math.sin(a) * radius * 1.8F, 0);
                vertex(out, matrix, (float) Math.cos(b) * radius * 1.8F, y, (float) Math.sin(b) * radius * 1.8F, 0);
                vertex(out, matrix, (float) Math.cos(b) * radius, y, (float) Math.sin(b) * radius, alpha * 0.48F);
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, float x, float y, float z, float alpha) {
        int color = RitualFinale.BEAM_COLOR;
        out.vertex(matrix, x, y, z).color((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F,
                (color & 255) / 255F, alpha).endVertex();
    }
    private RitualBeamRenderer() { }
}
