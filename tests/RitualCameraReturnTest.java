import cn.blockforge.generated.gocdeploygocdeploygocd.*;

public final class RitualCameraReturnTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void near(double a, double b, String message) { check(Math.abs(a - b) < 0.00001, message); }
    public static void main(String[] args) {
        check(RitualCameraReturn.START_TICK == 3366, "日轮熄灭后回位");
        check(RitualCameraReturn.START_TICK >= RitualSequence.TOTAL_TICKS, "返程不得打断原演出");
        check(RitualCameraReturn.inRange(512.0 * 512), "512格应允许");
        check(!RitualCameraReturn.inRange(512.0 * 512 + 1), "超过512格应拒绝");
        check(!RitualCameraReturn.inRange(Double.NaN), "非数值距离应拒绝");
        int previousDuration = 0;
        for (int d = 0; d <= 100000; d++) {
            int duration = RitualCameraReturn.duration(d);
            check(duration >= 10 && duration <= 50 && duration >= previousDuration, "时间有界且随距离单调增长");
            previousDuration = duration;
        }
        check(RitualCameraReturn.duration(0) == 10, "原地最短0.5秒");
        check(RitualCameraReturn.duration(256) == 30, "256格回位1.5秒");
        check(RitualCameraReturn.duration(512) == 50, "512格及更远回位2.5秒");
        var last = RitualCameraPath.sample(RitualSequence.TOTAL_TICKS, RitualOptions.AUTO_HEIGHT);
        var from = new RitualCameraReturn.Frame(100 + last.x(), 64 + last.y(), -50 + last.z(), last.yaw(), last.pitch());
        for (var to : new RitualCameraReturn.Frame[]{
                from, new RitualCameraReturn.Frame(100, 65.62, -50, 179, 10),
                new RitualCameraReturn.Frame(20000, -32, -50000, -179, -80),
                new RitualCameraReturn.Frame(0, 20000, 0, 45, 90)}) {
            var trip = RitualCameraReturn.between(from, to);
            check(trip.valid(), "合法目标和时长");
            check(trip.sample(-100).equals(from), "负时间保持最后镜头");
            near(trip.sample(trip.duration() + 100).x(), to.x(), "超时停在原位");
            check(!trip.finished(trip.duration() - 0.01) && trip.finished(trip.duration()), "仅抵达后允许恢复模式");
            var prev = from;
            for (double t = 0; t <= trip.duration(); t += 0.125) {
                var f = trip.sample(t);
                check(f.valid(), "逐帧坐标有限");
                // 每个轴共用同一缓动进度，必须在起点终点连线上，不能绕行或过冲。
                double ratio = Math.abs(to.x() - from.x()) > 0.001 ? (f.x() - from.x()) / (to.x() - from.x())
                        : Math.abs(to.y() - from.y()) > 0.001 ? (f.y() - from.y()) / (to.y() - from.y()) : 0;
                check(ratio >= -0.000001 && ratio <= 1.000001, "回位不得过冲");
                near(f.x(), from.x() + (to.x() - from.x()) * ratio, "X轴直线平移");
                near(f.y(), from.y() + (to.y() - from.y()) * ratio, "Y轴直线平移");
                near(f.z(), from.z() + (to.z() - from.z()) * ratio, "Z轴直线平移");
                check(Math.abs(f.yaw() - prev.yaw()) < 5, "回原朝向时不绕长圈或跳角度");
                prev = f;
            }
            var end = trip.sample(trip.duration());
            near(end.x(), to.x(), "X到位"); near(end.y(), to.y(), "Y到位"); near(end.z(), to.z(), "Z到位");
            near(Math.sin(Math.toRadians(end.yaw())), Math.sin(Math.toRadians(to.yaw())), "最终朝向等价");
            near(end.pitch(), to.pitch(), "最终俯仰一致");
        }
        var wrap = RitualCameraReturn.between(new RitualCameraReturn.Frame(0, 1, 2, 179, 0),
                new RitualCameraReturn.Frame(10, 1, 2, -179, 0));
        near(wrap.sample(wrap.duration() / 2.0).yaw(), 180, "跨正负180度只转两度");
        check(!new RitualCameraReturn.Trip(from, from, 9).valid(), "拒绝过短时长");
        check(!new RitualCameraReturn.Trip(from, from, 51).valid(), "拒绝过长时长");
        check(!new RitualCameraReturn.Frame(Double.NaN, 0, 0, 0, 0).valid(), "拒绝非有限坐标");
        System.out.println("回位轨道回归通过：白屏结束、距离时长、直线缓动、朝向最短路径、准确到位后恢复。");
    }
}
