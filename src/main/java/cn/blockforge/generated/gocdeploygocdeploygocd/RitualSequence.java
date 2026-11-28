package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 完整仪式时钟。旧时间线仍从零起算，仅在边界统一加前奏，保持后续逐帧效果不变。 */
public final class RitualSequence {
    public static final int PRELUDE_TICKS = 1740;
    public static final int SATELLITE_BUILD_TICKS = PRELUDE_TICKS + RitualTimeline.SATELLITE_BUILD_TICKS;
    public static final int CHANNEL_START_TICK = PRELUDE_TICKS + RitualTimeline.CHANNEL_START_TICK;
    public static final int SUMMON_TICKS = PRELUDE_TICKS + RitualTimeline.SUMMON_TICKS;
    public static final int BUILD_TICKS = PRELUDE_TICKS + RitualTimeline.BUILD_TICKS;
    public static final int GRAND_START_TICK = PRELUDE_TICKS + RitualTimeline.GRAND_START_TICK;
    public static final int GRAND_COMPLETE_TICK = PRELUDE_TICKS + RitualTimeline.GRAND_COMPLETE_TICK;
    public static final int BEAM_START_TICK = PRELUDE_TICKS + RitualTimeline.BEAM_START_TICK;
    public static final int IMPACT_TICK = PRELUDE_TICKS + RitualTimeline.IMPACT_TICK;
    public static final int TOTAL_TICKS = PRELUDE_TICKS + RitualTimeline.TOTAL_TICKS;

    public static float originalAge(float sceneAge) { return sceneAge - PRELUDE_TICKS; }
    public static boolean alive(long age) { return age >= 0 && age < TOTAL_TICKS; }
    public static float sceneTop(float height) {
        // 前奏上层符文先抬升再向外飞，包围盒也要覆盖拱顶而非只覆盖静态阵面。
        return Math.max(180, height + RitualTimeline.SCENE_VERTICAL_MARGIN);
    }
    public static double sceneDistanceSquared(double dx, double dy, double dz, float height) {
        double x = Math.max(0, Math.abs(dx) - RitualTimeline.SCENE_RADIUS);
        double z = Math.max(0, Math.abs(dz) - RitualTimeline.SCENE_RADIUS);
        double y = Math.max(0, Math.max(-dy, dy - sceneTop(height)));
        return x * x + y * y + z * z;
    }
    private RitualSequence() { }
}
