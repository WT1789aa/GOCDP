package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * 链式顶点写入接口。
 * <p>1.21.x 的 {@link VertexConsumer} 改成 {@code addVertex}/{@code setXxx} 且没有 {@code endVertex()}；
 * 这里保留原有写法，让全部仪式几何代码不必改写。
 */
interface RitualMesh {
    RitualMesh vertex(float x, float y, float z);

    RitualMesh vertex(Matrix4f matrix, float x, float y, float z);

    RitualMesh color(int r, int g, int b, int a);

    RitualMesh color(float r, float g, float b, float a);

    RitualMesh uv(float u, float v);

    RitualMesh overlayCoords(int u, int v);

    RitualMesh uv2(int u, int v);

    RitualMesh normal(float x, float y, float z);

    void endVertex();

    void defaultColor(int r, int g, int b, int a);

    void unsetDefaultColor();

    /** 直接对接新的顶点缓冲；每个 addVertex 立即提交一个顶点。 */
    final class Direct implements RitualMesh {
        private final VertexConsumer target;
        private int[] fallback;

        Direct(VertexConsumer target) { this.target = target; }

        @Override public RitualMesh vertex(float x, float y, float z) {
            target.addVertex(x, y, z);
            applyFallback();
            return this;
        }

        @Override public RitualMesh vertex(Matrix4f matrix, float x, float y, float z) {
            target.addVertex(matrix, x, y, z);
            applyFallback();
            return this;
        }

        private void applyFallback() {
            if (fallback != null) target.setColor(fallback[0], fallback[1], fallback[2], fallback[3]);
        }

        @Override public RitualMesh color(int r, int g, int b, int a) { target.setColor(r, g, b, a); return this; }
        @Override public RitualMesh color(float r, float g, float b, float a) { target.setColor(r, g, b, a); return this; }
        @Override public RitualMesh uv(float u, float v) { target.setUv(u, v); return this; }
        @Override public RitualMesh overlayCoords(int u, int v) { target.setUv1(u, v); return this; }
        @Override public RitualMesh uv2(int u, int v) { target.setUv2(u, v); return this; }
        @Override public RitualMesh normal(float x, float y, float z) { target.setNormal(x, y, z); return this; }
        @Override public void endVertex() { }
        @Override public void defaultColor(int r, int g, int b, int a) { fallback = new int[]{r, g, b, a}; }
        @Override public void unsetDefaultColor() { fallback = null; }
    }
}
