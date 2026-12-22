package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualFinale;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** 无贴图封闭柱体；柱身与紫辉分批，退场缩径而不是透明渐隐。 */
final class RitualBeamRenderer {
    static final int SEGMENTS = 96;

    static void solid(VertexConsumer out, Matrix4f matrix, float bottom, float top, float radius) {
        solid(out,matrix,bottom,top,radius,1);
    }
    static void solid(VertexConsumer out, Matrix4f matrix, float bottom, float top, float radius,float brightness) {
        if (radius <= 0 || top <= bottom) return;
        for (int i = 0; i < SEGMENTS; i++) {
            double a = i * Math.PI * 2 / SEGMENTS, b = (i + 1) * Math.PI * 2 / SEGMENTS;
            float ax = (float) Math.cos(a) * radius, az = (float) Math.sin(a) * radius;
            float bx = (float) Math.cos(b) * radius, bz = (float) Math.sin(b) * radius;
            vertex(out, matrix, ax, bottom, az, 1, brightness);
            vertex(out, matrix, bx, bottom, bz, 1, brightness);
            vertex(out, matrix, bx, top, bz, 1, brightness);
            vertex(out, matrix, ax, top, az, 1, brightness);
            // 两端封口；从下方、上方和柱内均不透出背景或十字薄片。
            cap(out, matrix, ax, az, bx, bz, bottom, brightness);
            cap(out, matrix, ax, az, bx, bz, top, brightness);
        }
    }

    private static void cap(VertexConsumer out, Matrix4f matrix, float ax, float az, float bx, float bz, float y,float brightness) {
        vertex(out, matrix, 0, y, 0, 1, brightness);
        vertex(out, matrix, ax, y, az, 1, brightness);
        vertex(out, matrix, bx, y, bz, 1, brightness);
        vertex(out, matrix, 0, y, 0, 1, brightness);
    }

    static void glow(VertexConsumer out, Matrix4f matrix, float bottom, float top, float radius, float alpha) {
        if (radius <= 0 || top <= bottom || alpha <= 0) return;
        // One bounding cylinder. Pixel falloff is continuous and follows the eye ray.
        {
            float r=radius*3.1F;
            float strength=Math.min(.96F,alpha*.94F);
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
                vertex(out, matrix, (float) Math.cos(a) * radius * 3.1F, y, (float) Math.sin(a) * radius * 3.1F, 0);
                vertex(out, matrix, (float) Math.cos(b) * radius * 3.1F, y, (float) Math.sin(b) * radius * 3.1F, 0);
                vertex(out, matrix, (float) Math.cos(b) * radius, y, (float) Math.sin(b) * radius, alpha * 0.48F);
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, float x, float y, float z, float alpha) {
        vertex(out,matrix,x,y,z,alpha,1);
    }
    private static void vertex(VertexConsumer out, Matrix4f matrix, float x,float y,float z,float alpha,float brightness) {
        int color = RitualFinale.BEAM_COLOR;
        out.vertex(matrix, x, y, z).color((color >> 16 & 255) *brightness / 255F, (color >> 8 & 255) *brightness / 255F,
                (color & 255) *brightness / 255F, alpha).endVertex();
    }
    private RitualBeamRenderer() { }
}
