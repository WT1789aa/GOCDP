import cn.blockforge.generated.gocdeploygocdeploygocd.*;

/** r43：两段远近远的俯视收束，以及第二阶段开头的全景外弧衔接。 */
public final class RitualCameraTransitionsTest {
    private static final float HEIGHT = RitualOptions.AUTO_HEIGHT;
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static RitualCameraPath.Pose pose(float age) { return RitualCameraPath.sample(age, HEIGHT); }
    private static double radius(RitualCameraPath.Pose p) { return Math.hypot(p.x(), p.z()); }
    private static double speedChange(RitualCameraPath.Pose a, RitualCameraPath.Pose b, RitualCameraPath.Pose c) {
        return Math.sqrt(Math.pow(c.x() - 2 * b.x() + a.x(), 2)
                + Math.pow(c.y() - 2 * b.y() + a.y(), 2) + Math.pow(c.z() - 2 * b.z() + a.z(), 2)) / 0.25;
    }
    public static void main(String[] args) {
        int[] expectedStarts = {0, 160, 280, 400, 620, 800, 1040, 1180, 1300, 1420, 1580,
                1740, 2095, 2340, 2520, 2720, 2916, 3036, 3068, 3116};
        check(RitualCameraPath.shotCount() == expectedStarts.length, "触地后增加地表近景与天空全景");
        for (int i = 0; i < expectedStarts.length; i++)
            check(RitualCameraPath.shotStart(i) == expectedStarts[i], "保留原分镜时间：" + i);
        for (int[] sequence : new int[][]{{0, 1, 2}, {3, 4, 5}}) {
            int wide = RitualCameraPath.shotStart(sequence[0]);
            int close = RitualCameraPath.shotStart(sequence[1]);
            int third = RitualCameraPath.shotStart(sequence[2]);
            int end = RitualCameraPath.shotEnd(sequence[2]);
            check(RitualCameraPath.overview(wide) && pose(wide).pitch() < 0, "起手保持仰视全景");
            check(!RitualCameraPath.overview(close) && pose(close).pitch() < 0, "第二镜保持仰视近景");
            check(RitualCameraPath.transitionInto(sequence[2]), "近景到第三镜继续使用安全过渡");
            for (float t = third; t < end; t += 0.25F) {
                check(RitualCameraPath.overview(t) && pose(t).pitch() > 35, "第三镜必须持续明确俯视：" + t);
                check(radius(pose(t)) > radius(pose(close)) + 1, "收近后的第三镜仍比近景更远而非原地低头");
                check(pose(t).y() > (third < 400 ? RitualPrelude.SEED_HEIGHT : RitualPrelude.LARGE_HEIGHT) + 3,
                        "第三镜机位必须在阵面上方");
            }
        }
        // 包含第二阶段之前最后一处俯视衔接，以及小阵、注能和主阵三个阶段起手。
        for (int boundary : new int[]{1580, RitualSequence.PRELUDE_TICKS,
                RitualSequence.CHANNEL_START_TICK, RitualSequence.SUMMON_TICKS}) {
            int shot = RitualCameraPath.shotIndex(boundary);
            check(RitualCameraPath.transitionInto(shot), "俯视全景边界不能再硬切：" + boundary);
            float begin = boundary - RitualCameraPath.TRANSITION_TICKS;
            check(!RitualCameraPath.transitioning(begin - 0.25F), "过渡不能提前侵占更多镜头时间");
            check(RitualCameraPath.transitioning(begin), "提前四秒开始衔接");
            check(!RitualCameraPath.transitioning(boundary), "阶段起手已完成衔接");
            for (float t = begin; t <= boundary; t += 0.25F) {
                var p = pose(t);
                check(RitualCameraPath.overview(t), "跨阶段过渡全程必须为全景：" + t);
                check(p.pitch() > 30 && p.pitch() < 55, "保持俯视，不插入仰视反打：" + t);
                check(radius(p) > 170, "收近后的全景过渡仍沿阵外弧线：" + t);
                float original = Math.max(0, RitualSequence.originalAge(t));
                for (int i = 0; i < RitualTimeline.SATELLITE_COUNT; i++) {
                    double dx = p.x() - RitualTimeline.satelliteX(original, i);
                    double dz = p.z() - RitualTimeline.satelliteZ(original, i);
                    double y = RitualTimeline.satelliteHeight(original, i, HEIGHT, HEIGHT + 64);
                    check(Math.abs(p.y() - y) > 3 || Math.hypot(dx, dz) > RitualSatelliteStyle.radius(i) + 3,
                            "不得穿过八阵中的任意阵面：" + t);
                }
            }
            for (float seam : new float[]{begin, boundary}) {
                var a = pose(seam - 0.25F);
                var b = pose(seam);
                var c = pose(seam + 0.25F);
                check(speedChange(a, b, c) < 0.01, "接缝三维速度向量连续：" + seam);
                check(Math.abs(c.yaw() - 2 * b.yaw() + a.yaw()) < 0.002,
                        "接缝水平角速度连续：" + seam);
                check(Math.abs(c.pitch() - 2 * b.pitch() + a.pitch()) < 0.002,
                        "接缝俯仰角速度连续：" + seam);
            }
        }
        for (int boundary : new int[]{RitualPrelude.RISE_START, RitualPrelude.UNFOLD_START,
                RitualSequence.BEAM_START_TICK - 24})
            check(!RitualCameraPath.transitionInto(RitualCameraPath.shotIndex(boundary)),
                    "保留其他阶段的原全景切入：" + boundary);
        check(!RitualCameraPath.overview(RitualSequence.SUMMON_TICKS + 181)
                && pose(RitualSequence.SUMMON_TICKS + 181).pitch() < 0, "主阵起手后才切仰视近景");
        System.out.println("r43镜头专项通过：两段远近远俯视收束、四处俯视全景连续、接缝速度与角速度连续、八阵避让和原分镜时序。");
    }
}
