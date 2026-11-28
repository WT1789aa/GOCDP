package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.util.ArrayList;
import java.util.List;

/** 概念图对应的紫白巨型阵：缓存矢量笔画，无贴图拉伸、无实体、无每帧重建。 */
public final class RitualGrandSeal {
    public static final int CORE_COLOR = 0xF3DCFF;
    public static final int GLOW_COLOR = 0xA348F5;
    public static final int BEAM_COLOR = RitualFinale.BEAM_COLOR;
    public static final int BEAM_CORE_COLOR = BEAM_COLOR;
    private static final double TAU = Math.PI * 2;

    /** 坐标和线宽均为展开完成后的格数；各内部圆阵绕自己的中心旋转。 */
    public static final class Stroke {
        private final Point a;
        private final Point b;
        private final float width;
        public Stroke(Point a, Point b, float width) {
            this.a = a;
            this.b = b;
            this.width = width;
        }
        public Point a() { return a; }
        public Point b() { return b; }
        public float width() { return width; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Stroke other = (Stroke) value; return java.util.Objects.equals(a, other.a) && java.util.Objects.equals(b, other.b) && java.util.Objects.equals(width, other.width);
        }
        @Override public int hashCode() { return java.util.Objects.hash(a, b, width); }
 }
    public static final class Layer {
        private final String name;
        private final float x;
        private final float z;
        private final boolean rotating;
        private final float appear;
        private final List<Stroke> strokes;
        public Layer(String name, float x, float z, boolean rotating, float appear,
                        List<Stroke> strokes) {
            this.name = name;
            this.x = x;
            this.z = z;
            this.rotating = rotating;
            this.appear = appear;
            this.strokes = strokes;
        }
        public String name() { return name; }
        public float x() { return x; }
        public float z() { return z; }
        public boolean rotating() { return rotating; }
        public float appear() { return appear; }
        public List<Stroke> strokes() { return strokes; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Layer other = (Layer) value; return java.util.Objects.equals(name, other.name) && java.util.Objects.equals(x, other.x) && java.util.Objects.equals(z, other.z) && java.util.Objects.equals(rotating, other.rotating) && java.util.Objects.equals(appear, other.appear) && java.util.Objects.equals(strokes, other.strokes);
        }
        @Override public int hashCode() { return java.util.Objects.hash(name, x, z, rotating, appear, strokes); }

        public float alpha(float progress) {
            return RitualTimeline.clamp((progress - appear) / 0.22F);
        }
    }

    private static final class Cache {
        private static final List<Layer> LAYERS = build();
    }
    public static List<Layer> layers() { return Cache.LAYERS; }

    /** 与PoseStack的正Y轴旋转一致，离线预览和数值测试共用。 */
    public static Point position(Layer layer, Point point, float age) {
        double angle = Math.toRadians(layer.rotating ? RitualTimeline.grandRotationDegrees(age) : 0);
        float scale = RitualTimeline.grandScale(age);
        return new Point((layer.x + (float) (point.x() * Math.cos(angle) + point.z() * Math.sin(angle))) * scale,
                0, (layer.z + (float) (-point.x() * Math.sin(angle) + point.z() * Math.cos(angle))) * scale);
    }

    private static List<Layer> build() {
        List<Layer> layers = new ArrayList<>();
        Pen outer = new Pen();
        outer.circle(200, 256, 0.48F);
        outer.circle(183, 256, 0.40F);
        outer.runeRing(191.5F, 144, 2.9F, 0.17F);
        layers.add(outer.layer("外侧双环与符文带", 0, 0, false, 0));

        Pen bands = new Pen();
        // 图中两侧内弯的符文带，保持外环与内阵之间的留白。
        for (int sign : new int[] {-1, 1}) {
            bands.curve(sign, 0, 0.28F);
            bands.curve(sign, 7, 0.28F);
            for (int i = 1; i < 35; i++) {
                float t = i / 35.0F;
                Point p = curvePoint(sign, 3.5F, t);
                Point next = curvePoint(sign, 3.5F, Math.min(1, t + 0.002F));
                bands.rune(p.x(), p.z(), Math.atan2(next.z() - p.z(), next.x() - p.x()),
                        1.7F, i + sign + 5, 0.13F);
            }
        }
        layers.add(bands.layer("内弯符文带", 0, 0, false, 0.12F));

        Pen triangle = new Pen();
        triangle.polygon(180, 3, 1, -Math.PI / 2, 0.57F);
        triangle.polygon(164, 3, 1, -Math.PI / 2, 0.34F);
        for (int side = 0; side < 3; side++) {
            Point a = polar(172, -Math.PI / 2 + side * TAU / 3);
            Point b = polar(172, -Math.PI / 2 + (side + 1) * TAU / 3);
            double direction = Math.atan2(b.z() - a.z(), b.x() - a.x());
            for (int i = 2; i < 39; i++) {
                float t = i / 40.0F;
                triangle.rune(a.x() + (b.x() - a.x()) * t, a.z() + (b.z() - a.z()) * t,
                        direction, 2.0F, i + side * 7, 0.14F);
            }
        }
        layers.add(triangle.layer("双线大三角", 0, 0, true, 0.20F));

        Pen left = medallion(43, 35, 52);
        left.line(-25, -25, 25, 25, 0.28F);
        left.line(-25, 25, 25, -25, 0.28F);
        // 四象限的独立术式符号，不将内部圆阵做成相同图案。
        left.rune(0, -20, 0, 7, 1, 0.38F);
        left.rune(-20, 0, Math.PI / 2, 7, 4, 0.38F);
        left.rune(20, 0, 0, 7, 6, 0.38F);
        left.rune(0, 20, 0, 7, 7, 0.38F);
        layers.add(left.layer("四象符号圆阵", -130, -40, true, 0.34F));

        Pen right = medallion(43, 35, 52);
        right.polygon(35, 7, 3, -Math.PI / 2, 0.30F);
        right.polygon(35, 7, 1, -Math.PI / 2, 0.22F);
        right.circle(2, 16, 0.22F);
        layers.add(right.layer("七芒星圆阵", 130, -40, true, 0.40F));

        Pen sun = medallion(56, 46, 72);
        sun.circle(21, 96, 0.28F);
        sun.circle(1, 12, 0.45F);
        for (int i = 0; i < 12; i++) {
            double angle = -Math.PI / 2 + i * TAU / 12;
            Point a = polar(22, angle - 0.12);
            Point b = polar(46, angle + 0.13);
            Point c = polar(31, angle + 0.31);
            Point d = polar(22, angle + 0.40);
            sun.line(a, b, 0.32F);
            sun.line(b, c, 0.32F);
            sun.line(c, d, 0.32F);
            sun.line(d, a, 0.20F);
        }
        // 日轮中心点即巨型阵总圆心和光柱轴线；圆环、符文及太阳整层围绕此点自转。
        layers.add(sun.layer("十二焰日轮", 0, 0, true, 0.46F));

        Pen foot = medallion(26, 21, 32);
        foot.polygon(18, 3, 1, -Math.PI / 2, 0.32F);
        foot.polygon(18, 3, 1, Math.PI / 2, 0.32F);
        foot.circle(2, 16, 0.22F);
        layers.add(foot.layer("下缘六芒星印", 0, 153, true, 0.54F));
        return LegacyCollections.copyOf(layers);
    }

    private static Pen medallion(float outer, float inner, int runes) {
        Pen pen = new Pen();
        pen.circle(outer, 128, 0.32F);
        pen.circle(inner, 128, 0.30F);
        pen.runeRing((outer + inner) / 2, runes, (outer - inner) * 0.27F, 0.13F);
        return pen;
    }

    private static Point polar(float radius, double angle) {
        return new Point((float) Math.cos(angle) * radius, 0, (float) Math.sin(angle) * radius);
    }

    private static Point curvePoint(int sign, float offset, float t) {
        float u = 1 - t;
        // 保留原符文中心线；边界沿单位法线各偏移3.5格，不能只平移X导致弯头夹窄。
        float x = u * u * u * 91 + 3 * u * u * t * 40
                + 3 * u * t * t * 65 + t * t * t * 174 + 3.5F;
        float z = u * u * u * -155 + 3 * u * u * t * -45
                + 3 * u * t * t * 90 + t * t * t * 50;
        float dx = 3 * u * u * (40 - 91) + 6 * u * t * (65 - 40) + 3 * t * t * (174 - 65);
        float dz = 3 * u * u * (-45 + 155) + 6 * u * t * (90 + 45) + 3 * t * t * (50 - 90);
        float length = (float) Math.hypot(dx, dz);
        float distance = offset - 3.5F;
        return new Point(sign * (x + dz / length * distance), 0, z - dx / length * distance);
    }

    /** 八种直笔符号循环变化；符文由线段构成，400格直径下仍清晰。 */
    private static final float[][] RUNES = {
            {-0.6F, 0.8F, -0.6F, -0.8F, 0.6F, -0.8F, 0.6F, 0.8F},
            {-0.6F, 0.8F, 0.6F, -0.8F, -0.5F, -0.8F, 0.2F, 0, -0.6F, 0.8F},
            {-0.6F, -0.8F, 0.1F, -0.8F, -0.3F, 0, 0.6F, 0, -0.1F, 0.8F},
            {0, -0.8F, 0, 0.8F, -0.6F, 0.8F, 0.6F, 0.8F},
            {-0.6F, -0.8F, 0, -0.2F, 0.6F, -0.8F, 0, -0.2F, 0, 0.8F},
            {-0.6F, 0.8F, -0.6F, 0, 0.6F, 0, 0.6F, -0.8F},
            {0, -0.8F, 0, 0.8F, 0, 0, -0.6F, 0, 0.6F, 0},
            {-0.6F, -0.6F, 0.6F, -0.6F, -0.6F, 0.6F, 0.6F, 0.6F}
    };

    private static final class Pen {
        private final List<Stroke> strokes = new ArrayList<>();
        void line(Point a, Point b, float width) { strokes.add(new Stroke(a, b, width)); }
        void line(float x0, float z0, float x1, float z1, float width) {
            line(new Point(x0, 0, z0), new Point(x1, 0, z1), width);
        }
        void circle(float radius, int count, float width) {
            for (int i = 0; i < count; i++) line(polar(radius, i * TAU / count),
                    polar(radius, (i + 1) * TAU / count), width);
        }
        void polygon(float radius, int sides, int step, double angle, float width) {
            for (int i = 0; i < sides; i++) line(polar(radius, angle + i * TAU / sides),
                    polar(radius, angle + (i + step) * TAU / sides), width);
        }
        void curve(int sign, float offset, float width) {
            for (int i = 0; i < 96; i++) line(curvePoint(sign, offset, i / 96.0F),
                    curvePoint(sign, offset, (i + 1) / 96.0F), width);
        }
        void runeRing(float radius, int count, float size, float width) {
            for (int i = 0; i < count; i++) {
                double angle = i * TAU / count;
                Point p = polar(radius, angle);
                rune(p.x(), p.z(), angle + Math.PI / 2, size, i * 5 + i / 8, width);
            }
        }
        void rune(float x, float z, double angle, float size, int seed, float width) {
            float[] points = RUNES[Math.floorMod(seed, RUNES.length)];
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            for (int i = 0; i < points.length - 2; i += 2) {
                float ax = points[i] * size, az = points[i + 1] * size;
                float bx = points[i + 2] * size, bz = points[i + 3] * size;
                line(x + ax * cos - az * sin, z + ax * sin + az * cos,
                        x + bx * cos - bz * sin, z + bx * sin + bz * cos, width);
            }
        }
        Layer layer(String name, float x, float z, boolean rotating, float appear) {
            return new Layer(name, x, z, rotating, appear, LegacyCollections.copyOf(strokes));
        }
    }

    private RitualGrandSeal() { }
}
