package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualPrelude;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualRuneOrbits;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;

/** 捕获真实字形绘制的每个顶点：黑符文没有白边，彩色符文仍保留原发光层。 */
public final class RitualRuneInkTest {
    private static final class Capture implements VertexConsumer {
        final int rgb;
        int vertices, alpha, red, green, blue;
        double x, y, z;
        Capture(int rgb) { this.rgb = rgb; }
        public VertexConsumer vertex(double x, double y, double z) { this.x = x; this.y = y; this.z = z; return this; }
        public VertexConsumer color(int r, int g, int b, int a) { red = r; green = g; blue = b; alpha = a; return this; }
        public VertexConsumer uv(float u, float v) { return this; }
        public VertexConsumer overlayCoords(int u, int v) { return this; }
        public VertexConsumer uv2(int u, int v) { return this; }
        public VertexConsumer normal(float x, float y, float z) { return this; }
        public void defaultColor(int r, int g, int b, int a) { color(r, g, b, a); }
        public void unsetDefaultColor() { }
        public void endVertex() {
            check(Double.isFinite(x + y + z), "加速与摆动不产生非法顶点");
            check(red == (rgb >> 16 & 255) && green == (rgb >> 8 & 255) && blue == (rgb & 255),
                    "所有笔画必须只使用传入颜色，黑符文不能出现白色轮廓");
            check(alpha >= 0 && alpha <= 255, "淡入淡出透明度合法");
            vertices++;
        }
    }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        var glyph = RitualRuneOrbitRenderer.class.getDeclaredMethod("glyph", VertexConsumer.class, PoseStack.class,
                Camera.class, RitualRuneOrbits.Rune.class, float.class, float.class, int.class, boolean.class);
        glyph.setAccessible(true);
        Camera camera = new Camera();
        int frames = 0;
        for (float age : new float[]{1039, 1050, 1080, 1160, 1400, 1640, 1680, 1719.99F, 1720}) {
            for (int slot = 0; slot < RitualRuneOrbits.EARTH_RUNES; slot++) {
                var rune = RitualRuneOrbits.earth(age, slot, -8);
                PoseStack pose = new PoseStack();
                pose.translate(-20, 30, 10);
                Matrix4f before = new Matrix4f(pose.last().pose());
                Capture ink = new Capture(0);
                glyph.invoke(null, ink, pose, camera, rune, age, 1F, 0, false);
                int expected = rune.alpha() <= 0 ? 0 : RitualPrelude.glyph(rune.glyph()).size() * 4;
                check(ink.vertices == expected, "黑符文每笔仅一个四边形，不留轮廓、光晕或残影");
                check(before.equals(pose.last().pose()), "绘制完成必须还原矩阵");
                frames++;
            }
        }
        for (int slot = 0; slot < RitualRuneOrbits.SATELLITE_RUNES; slot++) {
            var rune = RitualRuneOrbits.satellite(500, 0, slot, 130, 200);
            Capture color = new Capture(0xAB57DF);
            glyph.invoke(null, color, new PoseStack(), camera, rune, 500F, 1F, 0xAB57DF, true);
            check(color.vertices == RitualPrelude.glyph(rune.glyph()).size() * 8,
                    "彩色小阵符文仍保留原笔画与发光双层");
        }
        for (float age : new float[]{1039, 1080, 1450, 1640, 1652, 1710, 1739.9F, 1740}) {
            for (int slot = 0; slot < RitualRuneOrbits.OUTER_RUNES; slot++) {
                boolean purple = RitualRuneOrbits.outerPurple(slot);
                int rgb = purple ? RitualRuneOrbits.OUTER_COLOR : 0;
                var rune = RitualRuneOrbits.outer(age, slot, -8);
                Capture ink = new Capture(rgb);
                PoseStack pose = new PoseStack();
                Matrix4f before = new Matrix4f(pose.last().pose());
                glyph.invoke(null, ink, pose, camera, rune, age, 1F, rgb, purple);
                int expected = rune.alpha() <= 0 ? 0 : RitualPrelude.glyph(rune.glyph()).size() * (purple ? 8 : 4);
                check(ink.vertices == expected, "外层黑符文无白边，暗紫有独立柔光且不重复实体");
                check(before.equals(pose.last().pose()), "外层字形绘制还原矩阵");
                frames++;
            }
        }
        System.out.println("双层符文实际顶点回归通过：" + frames + "组，黑色无白边、暗紫双层发光、退场零残留，原小阵发光不变。");
    }
}
