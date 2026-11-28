package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** 旧阵从真实纹路脱落为符文，单次沿柔曲线汇入巨阵心；不创建世界粒子。 */
public final class RitualConvergence {
    public static final int START = RitualFocus.OMEN_START;
    public static final int END = RitualTimeline.PREVIOUS_SEALS_END_TICK;
    public static final int SATELLITE_RUNES = 128;
    public static final int MAIN_RUNES = 256;
    public static final int MAIN = RitualTimeline.SATELLITE_COUNT;
    private static final double TAU = Math.PI * 2;
    private static final Point[][] SOURCES = sources();
    private static final Point[][] PIVOTS = pivots();

    public static final class Mote {
        private final Point point;
        private final float size;
        private final float alpha;
        private final int color;
        private final int glyph;
        public Mote(Point point, float size, float alpha, int color, int glyph) {
            this.point = point;
            this.size = size;
            this.alpha = alpha;
            this.color = color;
            this.glyph = glyph;
        }
        public Point point() { return point; }
        public float size() { return size; }
        public float alpha() { return alpha; }
        public int color() { return color; }
        public int glyph() { return glyph; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Mote other = (Mote) value; return java.util.Objects.equals(point, other.point) && java.util.Objects.equals(size, other.size) && java.util.Objects.equals(alpha, other.alpha) && java.util.Objects.equals(color, other.color) && java.util.Objects.equals(glyph, other.glyph);
        }
        @Override public int hashCode() { return java.util.Objects.hash(point, size, alpha, color, glyph); }
 }
    public static int count(int source) { return source == MAIN ? MAIN_RUNES : SATELLITE_RUNES; }
    public static int color(int source) { return source == MAIN ? 0x38A1FF : RitualSatelliteStyle.color(source); }
    private static float smooth(float p) { return RitualDissolve.smooth(p); }
    private static float seed(int slot) {
        int n = slot * 0x45d9f3b;
        n = (n ^ (n >>> 16)) * 0x45d9f3b;
        return ((n ^ (n >>> 16)) & 0xFFFFFF) / 16777216F;
    }
    public static float duration(int source, int slot) {
        return (source == MAIN ? 48 : 66) + seed(source * 409 + slot) * 18;
    }
    public static float birth(int source, int slot) {
        // 每个阵第一枚立即开始剥离；最后一批恰在原退场边界抵达，不循环重生。
        return START + slot / (float) (count(source) - 1) * (END - START - duration(source, slot));
    }
    private static Point[][] sources() {
        Point[][] points = new Point[MAIN + 1][];
        for (int source = 0; source <= MAIN; source++) {
            points[source] = new Point[count(source)];
            for (int slot = 0; slot < count(source); slot++) {
                float phase = seed(slot * 31 + source * 271);
                if (source == MAIN) {
                    // 逐一采样主阵已有的16层刻线，而非在空白圆盘上凭空生成。
                    points[source][slot] = RitualConstruction.stroke((slot % 16) / 15F,
                            slot % RitualConstruction.TRACE_COUNT, phase).scale(RitualTimeline.RADIUS);
                } else {
                    java.util.List<RitualSatelliteStyle.Path> paths = RitualSatelliteStyle.paths(source);
                    points[source][slot] = paths.get(slot % paths.size()).sample(phase)
                            .scale(RitualSatelliteStyle.radius(source));
                }
            }
        }
        return points;
    }
    private static Point[][] pivots() {
        Point[][] pivots = new Point[MAIN + 1][];
        for (int source = 0; source <= MAIN; source++) {
            pivots[source] = new Point[count(source)];
            for (int slot = 0; slot < count(source); slot++) {
                if (source == MAIN) pivots[source][slot] = RitualDisintegration.mainPivot(SOURCES[source][slot]);
                else {
                    java.util.List<RitualSatelliteStyle.Path> paths = RitualSatelliteStyle.paths(source);
                    RitualSatelliteStyle.Path path = paths.get(slot % paths.size());
                    int segments = path.points().size() - 1;
                    int segment = Math.min(segments - 1, (int) (seed(slot * 31 + source * 271) * segments));
                    Point a = path.points().get(segment), b = path.points().get(segment + 1);
                    pivots[source][slot] = new Point((a.x() + b.x()) * 0.5F, 0,
                            (a.z() + b.z()) * 0.5F).scale(RitualSatelliteStyle.radius(source));
                }
            }
        }
        return pivots;
    }
    public static Point source(int source, int slot, float height, float ceiling) {
        Point local = SOURCES[source][slot], pivot = PIVOTS[source][slot];
        float age = birth(source, slot);
        float radius = source == MAIN ? RitualTimeline.RADIUS : RitualSatelliteStyle.radius(source);
        Point offset = RitualDisintegration.offset(RitualDissolve.previous(age, source), pivot.x(), pivot.z(), radius);
        local = new Point(local.x() + offset.x(), offset.y(), local.z() + offset.z());
        if (source == MAIN) return new Point(local.x(), height + local.y(), local.z());
        Point rotated = RitualSatelliteStyle.rotate(local, age, source);
        return new Point(RitualTimeline.satelliteX(age, source) + rotated.x(),
                RitualTimeline.satelliteHeight(age, source, height, ceiling) + local.y(),
                RitualTimeline.satelliteZ(age, source) + rotated.z());
    }
    public static Mote mote(float age, int source, int slot, float height, float ceiling) {
        float p = RitualTimeline.clamp((age - birth(source, slot)) / duration(source, slot));
        Point from = source(source, slot, height, ceiling);
        // 五次缓动让离阵和入核速度均为零；旋转与轻盈抬升随行程起落，绝不折线拐弯。
        float q = p * p * p * (10 + p * (-15 + 6 * p));
        float lift = (float) Math.pow(Math.sin(p * Math.PI), 2);
        float radius = (float) Math.hypot(from.x(), from.z()) * (1 - q);
        double angle = Math.atan2(from.z(), from.x()) + (0.6 + seed(slot + source * 97) * 0.85) * q;
        float y = from.y() + (RitualTimeline.grandHeight(height) - from.y()) * q
                + lift * (5 + seed(slot + 17) * 9)
                + lift * (float) Math.sin(p * TAU + slot) * 0.9F;
        Point point = new Point((float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius);
        float alpha = smooth(p / 0.09F) * smooth((1 - p) / 0.13F)
                * smooth((END - age) / 14);
        return new Mote(point, (0.55F + seed(slot + 91) * 0.42F) * (1 - q * 0.28F),
                alpha, color(source), (slot + source * 3) % 8);
    }
    public static float envelope(float age) {
        return smooth((age - START) / 18) * smooth((END - age) / 28);
    }
    /** 多轴星环、八色汇流冠和三次低频扩张光波；无实心光盘、无提前落地光柱。 */
    public static void emitCenter(float age, float height, int quality, RitualGrandUnfold.Sink out) {
        float strength = envelope(age);
        if (strength <= 0) return;
        float elapsed = age - START, top = RitualTimeline.grandHeight(height);
        float charge = smooth(elapsed / (RitualTimeline.GRAND_START_TICK - START));
        int segments = quality >= 2 ? 96 : 48;
        for (int ring = 0; ring < 4; ring++) {
            float radius = (4.0F + ring * 3.2F) * (0.55F + charge * 0.45F);
            double spin = elapsed * (ring % 2 == 0 ? 0.025 : -0.019) + ring * 0.9;
            double tilt = 0.45 + ring * 0.43;
            Point last = orbit(radius, 0, spin, tilt, top);
            for (int step = 1; step <= segments; step++) {
                double phase = step * TAU / segments;
                Point point = orbit(radius, phase, spin, tilt, top);
                float light = strength * (0.34F + 0.18F * (float) Math.pow(Math.cos(phase - elapsed * 0.04), 2));
                out.line(last, point, ring == 0 ? 0.12F : 0.085F, light,
                        ring % 2 == 0 ? 0xD2A1FF : 0x8050DE);
                last = point;
            }
            if (quality > 0) for (int i = 0; i < 4; i++) {
                Point tip = orbit(radius, spin + i * TAU / 4, spin, tilt, top);
                out.star(tip, 0.46F + ring * 0.1F, strength * 0.8F, 0xD8B8FF);
            }
        }
        for (int i = 0; i < 8; i++) {
            double angle = i * TAU / 8 + elapsed * 0.009;
            float radius = 17 + 2 * (float) Math.sin(elapsed * 0.035 + i);
            Point tip = polar(radius, angle, top + (float) Math.sin(angle * 2) * 4);
            Point inner = polar(4, angle + 0.3, top);
            out.line(inner, tip, 0.09F, strength * 0.30F, color(i));
            if (quality > 0) out.star(tip, 0.8F, strength * 0.7F, color(i));
        }
        for (int wave = 0; wave < 3; wave++) {
            float p = (elapsed - 28 - wave * 42) / 44;
            float alpha = RitualDissolve.pulse(p) * strength * 0.55F;
            if (alpha <= 0) continue;
            float radius = 4 + smooth(p) * (28 + wave * 7);
            Point last = polar(radius, 0, top - 1 - wave * 0.8F);
            for (int j = 1; j <= segments; j++) {
                Point next = polar(radius, j * TAU / segments, last.y());
                out.line(last, next, 0.15F, alpha, 0xCDA3FF);
                last = next;
            }
        }
        out.star(new Point(0, top, 0), 1.8F + charge * 1.4F,
                strength * (0.78F + 0.12F * (float) Math.sin(elapsed * 0.08)), 0xE4CEFF);
    }
    private static Point orbit(float radius, double phase, double spin, double tilt, float top) {
        double x = Math.cos(phase) * radius, z = Math.sin(phase) * radius * Math.cos(tilt);
        return new Point((float) (x * Math.cos(spin) - z * Math.sin(spin)),
                top + (float) (Math.sin(phase) * radius * Math.sin(tilt)),
                (float) (z * Math.cos(spin) + x * Math.sin(spin)));
    }
    private static Point polar(float radius, double angle, float y) {
        return new Point((float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius);
    }
    private RitualConvergence() { }
}
