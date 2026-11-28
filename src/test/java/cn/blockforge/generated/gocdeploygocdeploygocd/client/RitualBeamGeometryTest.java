package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualFinale;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** 使用实际柱体顶点提交验证不透明封口及光晕隔离，不以源码包含关键字代替几何断言。 */
public final class RitualBeamGeometryTest {
    private static final class Capture implements VertexConsumer {
        final float bottom, top, radius;
        final boolean solid;
        int vertices, bottomVertices, topVertices, centers;
        double x, y, z;
        int alpha, red, green, blue;
        Capture(float bottom, float top, float radius, boolean solid) {
            this.bottom = bottom; this.top = top; this.radius = radius; this.solid = solid;
        }
        public VertexConsumer vertex(double x, double y, double z) { this.x = x; this.y = y; this.z = z; return this; }
        public VertexConsumer color(int r, int g, int b, int a) { red = r; green = g; blue = b; alpha = a; return this; }
        public VertexConsumer uv(float u, float v) { return this; }
        public VertexConsumer overlayCoords(int u, int v) { return this; }
        public VertexConsumer uv2(int u, int v) { return this; }
        public VertexConsumer normal(float x, float y, float z) { return this; }
        public void defaultColor(int r, int g, int b, int a) { color(r, g, b, a); }
        public void unsetDefaultColor() { }
        public void endVertex() {
            vertices++;
            check(Double.isFinite(x + y + z), "顶点有限");
            check(red == 221 && green == 173 && blue == 255 && RitualFinale.BEAM_COLOR == 0xDDADFF,
                    "柱身和外辉保持高亮淡紫色");
            double r = Math.hypot(x, z);
            if (solid) {
                check(alpha == 255, "不允许任何柱身顶点半透明");
                check(Math.abs(r - radius) < 0.0001 || r < 0.0001, "柱体轮廓与两端共用十格半径");
                check(y == bottom || y == top, "只有上下边界顶点");
                if (y == bottom) bottomVertices++;
                if (y == top) topVertices++;
                if (r < 0.0001) centers++;
            } else {
                check(alpha >= 0 && alpha < 255, "光晕独立半透明，不能混入柱身批次");
                check(r >= radius - 0.0001 && r <= radius * 1.801, "柔光只在柱外，不生成另一个浅色核心");
            }
        }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) {
        int frames = 0;
        for (float age = RitualTimeline.BEAM_START_TICK + 0.25F; age < RitualFinale.BEAM_END; age += 0.25F) {
            float radius = RitualFinale.beamRadius(age), top = 150, bottom = RitualTimeline.beamBottom(age, top);
            Capture solid = new Capture(bottom, top, radius, true);
            RitualBeamRenderer.solid(solid, new Matrix4f(), bottom, top, radius);
            check(solid.vertices == RitualBeamRenderer.SEGMENTS * 12, "封闭柱体每段一个侧面与两个封口");
            check(solid.bottomVertices == RitualBeamRenderer.SEGMENTS * 6 && solid.topVertices == solid.bottomVertices, "上下封口顶点完整");
            check(solid.centers == RitualBeamRenderer.SEGMENTS * 4, "从柱内也不能看穿两端");
            Capture glow = new Capture(bottom, top, radius, false);
            RitualBeamRenderer.glow(glow, new Matrix4f(), bottom, top, radius, 1);
            check(glow.vertices == RitualBeamRenderer.SEGMENTS * 24, "四层柱辉与两端环形柔光预算固定");
            frames++;
        }
        Capture empty = new Capture(0, 150, 0, true);
        RitualBeamRenderer.solid(empty, new Matrix4f(), 0, 150, 0);
        RitualBeamRenderer.glow(empty, new Matrix4f(), 0, 150, 0, 1);
        check(empty.vertices == 0, "收束后没有遗留柱身或光晕");
        System.out.println("光柱实际顶点回归通过：" + frames + "帧，不透明淡紫封闭柱、缩径退场、独立外辉。");
    }
}
