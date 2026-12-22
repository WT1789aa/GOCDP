import cn.blockforge.generated.gocdeploygocdeploygocd.*;

/** r45：各个远景都收近，默认70度、16:9下完整阵面留有边缘余量。 */
public final class RitualCameraFramingTest {
    private static final float HEIGHT = RitualOptions.AUTO_HEIGHT;
    private static final double[] MAX = new double[RitualCameraPath.shotCount()];
    private static float time;
    private static RitualCameraPath.Pose pose;
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static void point(double x, double y, double z) {
        double yaw = Math.toRadians(pose.yaw()), pitch = Math.toRadians(pose.pitch());
        double dx = x - pose.x(), dy = y - pose.y(), dz = z - pose.z();
        double depth = -dx * Math.sin(yaw) * Math.cos(pitch) - dy * Math.sin(pitch) + dz * Math.cos(yaw) * Math.cos(pitch);
        double right = dx * Math.cos(yaw) + dz * Math.sin(yaw);
        double up = -dx * Math.sin(yaw) * Math.sin(pitch) + dy * Math.cos(pitch) + dz * Math.cos(yaw) * Math.sin(pitch);
        double occupancy = Math.max(Math.abs(right / depth) / (Math.tan(Math.toRadians(35)) * 16 / 9),
                Math.abs(up / depth) / Math.tan(Math.toRadians(35)));
        int shot = RitualCameraPath.shotIndex(time);
        MAX[shot] = Math.max(MAX[shot], occupancy);
        check(depth > 0, "全景物体必须位于相机前方：" + time);
    }
    private static void ring(double cx, double cz, double radius, double y) {
        for (int angle = 0; angle < 360; angle += 2) {
            double a = Math.toRadians(angle);
            point(cx + radius * Math.cos(a), y, cz + radius * Math.sin(a));
        }
    }
    public static void main(String[] args) {
        int[] wide = {0, 2, 3, 5, 6, 9, 10, 11, 12, 13, 15, 17, 19};
        // 双层包络基准不变；r51只继续收近可见漩涡的三个全景。
        double[] oldRadius = {17, 17, 48, 64, 248, 236, 240, 222, 232, 220, 300, 300, 300};
        for (int i = 0; i < wide.length; i++) {
            var p = RitualCameraPath.sample(RitualCameraPath.shotStart(wide[i]), HEIGHT);
            double ratio = Math.hypot(p.x(), p.z()) / oldRadius[i];
            check(ratio >= 0.84 && ratio <= 0.941, "全部12个远景都需适当收近：镜头=" + wide[i] + " 比例=" + ratio);
        }
        int[] detail = {1, 4, 7, 8, 14, 16};
        double[] detailRadius = {10, 22, 44, 86, 44, 116};
        for (int i = 0; i < detail.length; i++) {
            var p = RitualCameraPath.sample(RitualCameraPath.shotStart(detail[i]), HEIGHT);
            check(Math.abs(Math.hypot(p.x(), p.z()) - detailRadius[i]) < 1e-7, "特写距离符合r51分镜，非漩涡特写保持原距离");
        }
        for (time = 0; time <= RitualSequence.TOTAL_TICKS; time += 0.25F) {
            if (!RitualCameraPath.overview(time)) continue;
            pose = RitualCameraPath.sample(time, HEIGHT);
            point(0, 0, 0);
            if (time < RitualSequence.PRELUDE_TICKS) {
                for (var seal : RitualPrelude.seals(time)) if (seal.alpha() > 0)
                    ring(0, 0, seal.radius(), seal.height());
            }
            if (time >= 1040 && time < 1200) {
                ring(0, 0, 60, 152);
                ring(0, 0, 28, 0);
            }
            if (time >= 1420 && time < RitualSequence.GRAND_COMPLETE_TICK + 20) {
                float age = RitualSequence.originalAge(time);
                for (int i = 0; i < RitualTimeline.SATELLITE_COUNT; i++) {
                    ring(RitualTimeline.satelliteX(age, i), RitualTimeline.satelliteZ(age, i),
                            RitualSatelliteStyle.radius(i) + 2,
                            RitualTimeline.satelliteHeight(age, i, HEIGHT, HEIGHT + 64));
                }
                if (time >= RitualSequence.SUMMON_TICKS) ring(0, 0, RitualTimeline.RADIUS + 1, HEIGHT);
            }
            if (time >= RitualSequence.BUILD_TICKS - 20) {
                // 包含巨阵外圈的线宽/光晕，以及整根光柱，不仅验证中心点。
                ring(0, 0, RitualTimeline.SCENE_RADIUS, RitualTimeline.grandHeight(HEIGHT));
                ring(0, 0, RitualTimeline.BEAM_RADIUS + 2, 0);
            }
        }
        for (int shot : wide)
            System.out.printf("全景镜头%d最大半画幅占比：%.4f%n", shot, MAX[shot]);
        for (int shot : wide)
            check(MAX[shot] < 0.99, "全景边界至少保留1%半画幅余量：镜头=" + shot + " 占比=" + MAX[shot]);
        System.out.println("r45全景回归通过：12个远景收近、6个特写机位核对、逐四分之一刻检查整阵及外圈光晕、地面和光柱边界。");
    }
}
