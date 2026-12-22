package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 蓝阵部件对应的刻写轨迹，以及无需实体的确定性符文飞行路径。 */
public final class RitualConstruction {
    private static final double TAU = Math.PI * 2;
    public static final int TRACE_COUNT = 24;
    public static final int RUNES_PER_SATELLITE = 18;
    public static final float SATELLITE_FLIGHT_TICKS = 90;

    public record Point(float x, float y, float z) {
        public Point scale(float scale) { return new Point(x * scale, y * scale, z * scale); }
    }

    public static float fraction(float value) { return value - (float) Math.floor(value); }

    public static int layer(float progress) {
        return Math.min(15, (int) (RitualTimeline.clamp(progress) * 15) + 1);
    }

    public static float tracePhase(float progress, int lane) {
        return RitualTimeline.clamp(progress * 15 - layer(progress) + 1);
    }

    public static Point stroke(float progress, int lane, float trace) {
        return RitualBlueSeal.tip(progress, lane, trace).scale(1F/RitualTimeline.RADIUS);
    }

    public static Point tip(float progress, int lane, float radius) {
        return RitualBlueSeal.tip(progress,lane,tracePhase(progress,lane)).scale(radius/RitualTimeline.RADIUS);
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
        return fly(source, new Point(target.x, boundedHeight(mainHeight + target.y, ceiling), target.z), phase, ceiling);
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

    private static Point mix(Point a, Point b, float p) {
        return new Point(a.x + (b.x - a.x) * p, a.y + (b.y - a.y) * p, a.z + (b.z - a.z) * p);
    }

    private RitualConstruction() { }
}
