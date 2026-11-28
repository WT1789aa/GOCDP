package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 演出结束后的独立回位轨道；位置走直线，起止缓动，不再绕法阵或添加分镜。 */
public final class RitualCameraReturn {
    public static final int START_TICK = Math.max(RitualSequence.TOTAL_TICKS,
            RitualSequence.IMPACT_TICK + RitualTimeline.FLASH_TICKS);
    public static final int MIN_TICKS = 10;
    public static final int MAX_TICKS = 50;
    public static final double MAX_DISTANCE = 512;

    /** 绝对眼睛坐标，不能与玩家脚底坐标混用。 */
    public static final class Frame {
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;
        public Frame(double x, double y, double z, float yaw, float pitch) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }
        public double x() { return x; }
        public double y() { return y; }
        public double z() { return z; }
        public float yaw() { return yaw; }
        public float pitch() { return pitch; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Frame other = (Frame) value; return java.util.Objects.equals(x, other.x) && java.util.Objects.equals(y, other.y) && java.util.Objects.equals(z, other.z) && java.util.Objects.equals(yaw, other.yaw) && java.util.Objects.equals(pitch, other.pitch);
        }
        @Override public int hashCode() { return java.util.Objects.hash(x, y, z, yaw, pitch); }

        public boolean valid() {
            return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
                    && Math.abs(x) <= 30001000 && Math.abs(z) <= 30001000 && Math.abs(y) <= 20001000
                    && Float.isFinite(yaw) && Float.isFinite(pitch) && Math.abs(pitch) <= 90;
        }
    }
    public static final class Trip {
        private final Frame from;
        private final Frame to;
        private final int duration;
        public Trip(Frame from, Frame to, int duration) {
            this.from = from;
            this.to = to;
            this.duration = duration;
        }
        public Frame from() { return from; }
        public Frame to() { return to; }
        public int duration() { return duration; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Trip other = (Trip) value; return java.util.Objects.equals(from, other.from) && java.util.Objects.equals(to, other.to) && java.util.Objects.equals(duration, other.duration);
        }
        @Override public int hashCode() { return java.util.Objects.hash(from, to, duration); }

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
