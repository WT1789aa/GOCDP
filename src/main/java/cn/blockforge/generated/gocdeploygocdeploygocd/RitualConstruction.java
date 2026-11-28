package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 图集分层对应的刻写轨迹，以及无需实体的确定性符文飞行路径。 */
public final class RitualConstruction {
    private static final double TAU = Math.PI * 2;
    public static final int TRACE_COUNT = 24;
    public static final int RUNES_PER_SATELLITE = 18;
    public static final float SATELLITE_FLIGHT_TICKS = 90;

    public static final class Point {
        private final float x;
        private final float y;
        private final float z;
        public Point(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
        public float x() { return x; }
        public float y() { return y; }
        public float z() { return z; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Point other = (Point) value; return java.util.Objects.equals(x, other.x) && java.util.Objects.equals(y, other.y) && java.util.Objects.equals(z, other.z);
        }
        @Override public int hashCode() { return java.util.Objects.hash(x, y, z); }

        public Point scale(float scale) { return new Point(x * scale, y * scale, z * scale); }
    }

    public static float fraction(float value) { return value - (float) Math.floor(value); }

    public static int layer(float progress) {
        return Math.min(15, (int) (RitualTimeline.clamp(progress) * 15) + 1);
    }

    public static float tracePhase(float progress, int lane) {
        return fraction(RitualTimeline.clamp(progress) * 15 + lane / (float) TRACE_COUNT);
    }

    /** 返回图集局部坐标，除以247.5后乘阵面半径即可与UV精确对齐。 */
    public static Point stroke(float progress, int lane, float trace) {
        float p = fraction(trace);
        Point point;
switch (layer(progress)) {
case 1: { point = circle(new float[] {46, 49, 64}[lane % 3], p); break; }
case 2: { point = lane % 3 == 0 ? rune(57, 18, 7, 0, lane, p)
                    : polygon(76, 3, lane % 3 == 1 ? -90 : 90, p); break; }
case 3: { point = circle(new float[] {86, 90, 111}[lane % 3], p); break; }
case 4: { point = rune(101, 36, 12, 0, lane, p); break; }
case 5: { point = polygon(lane % 2 == 0 ? 199 : 190, 3, -90, p); break; }
case 6: { point = polygon(lane % 2 == 0 ? 199 : 190, 3, 90, p); break; }
case 7: { point = circle(new float[] {156, 160, 175}[lane % 3], p); break; }
case 8: { point = rune(168, 60, 8, 2, lane, p); break; }
case 9: { double angle = Math.toRadians(15 + (lane % 12) * 30);
                Point center = polar(138, angle);
                Point diamond = polygon(7, 4, (float) Math.toDegrees(angle), p);
                point = lane < 12 ? add(center, diamond) : polar(117 + 34 * p, angle); break; }
case 10: case 11: { Point center = polar(200, Math.toRadians(-90 + (lane % 4) * 90));
                float radius = layer(progress) == 10 ? (lane % 2 == 0 ? 31 : 35) : 20;
                point = add(center, circle(radius, p)); break; }
case 12: { point = circle(new float[] {232, 238, 244}[lane % 3], p); break; }
case 13: { double angle = Math.toRadians((lane * 3 % 72) * 5);
                Point a = polar(232, angle), b = polar(238, angle + Math.toRadians(2.5));
                Point c = polar(244, angle);
                point = p < 0.5F ? mix(a, b, p * 2) : mix(b, c, p * 2 - 1); break; }
case 14: { point = rune(219, 72, 5, 0, lane, p); break; }
default: { point = lane % 3 == 0 ? circle(37, p)
                    : add(polar(184, lane * TAU / TRACE_COUNT), polygon(3.5F, 4, lane * 15, p)); break; }
}
        return point.scale(1 / 247.5F);
    }

    public static Point tip(float progress, int lane, float radius) {
        return stroke(progress, lane, tracePhase(progress, lane)).scale(radius);
    }

    /** 粒子与八种小阵各自的实际刻写路径、尺寸及旋转完全一致。 */
    public static Point satelliteTip(float age, int index, int lane) {
        Point local = RitualSatelliteStyle.localTip(RitualTimeline.satelliteProgress(age, index), index, lane);
        return RitualSatelliteStyle.rotate(local, age, index);
    }

    public static float constructionAlpha(float age) {
        return RitualTimeline.clamp((age - RitualTimeline.SUMMON_TICKS) / 16)
                * RitualTimeline.clamp((RitualTimeline.BUILD_TICKS - age) / 16);
    }

    public static float flightPhase(float age, int slot, float period) {
        return fraction((age - RitualTimeline.SUMMON_TICKS) / period + slot * 0.618034F);
    }

    /** 启动时不在路径中段突然刷出符文；循环端点淡入淡出。 */
    public static float runeAlpha(float age, int slot, float period) {
        float p = flightPhase(age, slot, period);
        if (age - p * period < RitualTimeline.SUMMON_TICKS - 0.01F) return 0;
        return constructionAlpha(age) * RitualTimeline.clamp(p * 12)
                * RitualTimeline.clamp((1 - p) * 12);
    }

    public static Point satelliteRune(float age, int satellite, int slot, float phase,
                                       float mainHeight, float ceiling) {
        float period = SATELLITE_FLIGHT_TICKS;
        float arrival = age + (1 - phase) * period;
        Point target = tip(RitualTimeline.mainProgress(arrival),
                (satellite * 3 + slot) % TRACE_COUNT, RitualTimeline.RADIUS);
        // 每次飞行锁定起飞位置，不能随小阵公转拖弯已经离阵的符文。
        float departure = age - phase * period;
        Point source = new Point(RitualTimeline.satelliteX(departure, satellite),
                RitualTimeline.satelliteHeight(departure, satellite, mainHeight, ceiling),
                RitualTimeline.satelliteZ(departure, satellite));
        return fly(source, new Point(target.x, mainHeight, target.z), phase, ceiling);
    }

    /** 引导中心八股螺旋共用路径，供光带与蓝紫星屑采样；终点正是阵心。 */
    public static Point channelSpiral(float age, int arm, float phase, float mainHeight, float ceiling) {
        float p = RitualTimeline.clamp(phase);
        float radius = (1 - p) * (12 + 2 * RitualTimeline.channelProgress(age));
        double angle = arm * TAU / RitualTimeline.SATELLITE_COUNT + age * 0.025 + p * TAU * 1.25;
        float rise = Math.min(5, Math.max(0, ceiling - mainHeight));
        return new Point((float) Math.cos(angle) * radius,
                boundedHeight(mainHeight + (float) Math.sin(p * Math.PI) * rise, ceiling),
                (float) Math.sin(angle) * radius);
    }

    /** 阵心立体旋转光环，在调用方提供的场景空间内连续调整垂直幅度。 */
    public static Point channelOrbit(float age, int layer, float phase, float mainHeight, float ceiling) {
        double angle = phase * TAU + age * (layer % 2 == 0 ? 0.035 : -0.028);
        double rotation = layer * TAU / 3 + age * 0.012;
        float radius = 1.6F + layer * 0.7F + 0.2F * (float) Math.sin(age * 0.06);
        float x = (float) Math.cos(angle) * radius;
        float z = (float) Math.sin(angle) * radius * 0.45F;
        float room = Math.max(0, Math.min(radius, Math.min(mainHeight - 0.25F, ceiling - mainHeight)));
        return new Point((float) (x * Math.cos(rotation) - z * Math.sin(rotation)),
                boundedHeight(mainHeight + (float) Math.sin(angle) * room, ceiling),
                (float) (x * Math.sin(rotation) + z * Math.cos(rotation)));
    }

    /** 近直线加速汇入，取消横向盘旋，仅保留最多0.75格的柔和抬升。 */
    private static Point fly(Point source, Point target, float phase, float ceiling) {
        float p = RitualTimeline.clamp(phase);
        float travel = p * (0.8F + 0.2F * p);
        Point base = mix(source, target, travel);
        float arch = Math.min(0.75F, Math.max(0, ceiling - Math.max(source.y, target.y)));
        return new Point(base.x, boundedHeight(base.y + arch * (float) Math.sin(p * Math.PI), ceiling), base.z);
    }

    private static float boundedHeight(float y, float ceiling) {
        return Math.max(Math.min(0.25F, ceiling), Math.min(ceiling, y));
    }

    private static Point circle(float radius, float phase) { return polar(radius, phase * TAU); }

    private static Point polar(float radius, double angle) {
        return new Point((float) Math.cos(angle) * radius, 0, (float) Math.sin(angle) * radius);
    }

    private static Point polygon(float radius, int sides, float rotation, float phase) {
        float position = phase * sides;
        int edge = (int) position;
        double angle = Math.toRadians(rotation) + edge * TAU / sides;
        return mix(polar(radius, angle), polar(radius, angle + TAU / sides), position - edge);
    }

    private static Point rune(float radius, int count, float height, float rotation, int lane, float phase) {
        double angle = Math.toRadians(rotation + (lane * 7 % count) * 360.0 / count);
        float segment = phase * 4;
        int part = Math.min(3, (int) segment);
        float[] offsets = {-1.3F, -1.3F, 1.3F, -1.3F, 1.3F};
        float[] heights = {-height / 2, height / 2, height / 4, 0, -height / 2};
        return mix(polar(radius + heights[part], angle + Math.toRadians(offsets[part])),
                polar(radius + heights[part + 1], angle + Math.toRadians(offsets[part + 1])), segment - part);
    }

    private static Point add(Point a, Point b) { return new Point(a.x + b.x, a.y + b.y, a.z + b.z); }

    private static Point mix(Point a, Point b, float p) {
        return new Point(a.x + (b.x - a.x) * p, a.y + (b.y - a.y) * p, a.z + (b.z - a.z) * p);
    }

    private RitualConstruction() { }
}
