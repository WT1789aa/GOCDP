package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 演出结束后的独立回位轨道；位置走直线，起止缓动，不再绕法阵或添加分镜。 */
public final class RitualCameraReturn {
    public static final int START_TICK = RitualSequence.TOTAL_TICKS;
    public static final int MIN_TICKS = 10;
    public static final int MAX_TICKS = 50;
    public static final double MAX_DISTANCE = 512;

    /** 绝对眼睛坐标，不能与玩家脚底坐标混用。 */
    public record Frame(double x, double y, double z, float yaw, float pitch) {
        public boolean valid() {
            return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
                    && Math.abs(x) <= 30001000 && Math.abs(z) <= 30001000 && Math.abs(y) <= 20001000
                    && Float.isFinite(yaw) && Float.isFinite(pitch) && Math.abs(pitch) <= 90;
        }
    }
    public record Trip(Frame from, Frame to, int duration) {
        public boolean valid() {
            return from != null && to != null && from.valid() && to.valid()
                    && duration >= MIN_TICKS && duration <= MAX_TICKS;
        }
        public boolean finished(double elapsed) { return elapsed >= duration; }
        public Frame sample(double elapsed) {
            double p = Math.max(0, Math.min(1, elapsed / duration));
            // 五次缓动在首尾速度、加速度都归零；空间路径仍是直线平移。
            double t = p * p * p * (10 + p * (-15 + p * 6));
            double yawDelta = to.yaw - from.yaw;
            yawDelta -= 360 * Math.floor((yawDelta + 180) / 360);
            return new Frame(mix(from.x, to.x, t), mix(from.y, to.y, t), mix(from.z, to.z, t),
                    (float) (from.yaw + yawDelta * t), (float) mix(from.pitch, to.pitch, t));
        }
    }
    public static boolean inRange(double distanceSquared) {
        return distanceSquared <= MAX_DISTANCE * MAX_DISTANCE;
    }
    public static int duration(double distance) {
        if (!Double.isFinite(distance)) return MAX_TICKS;
        return MIN_TICKS + (int) Math.round((MAX_TICKS - MIN_TICKS)
                * Math.max(0, Math.min(1, distance / MAX_DISTANCE)));
    }
    public static Trip between(Frame from, Frame to) {
        double distance = Math.hypot(Math.hypot(to.x - from.x, to.z - from.z), to.y - from.y);
        return new Trip(from, to, duration(distance));
    }
    private static double mix(double a, double b, double p) { return a + (b - a) * p; }
    private RitualCameraReturn() { }
}
