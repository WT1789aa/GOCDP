package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 服务端位置锁定与客户端逐帧镜头共用的确定性分镜。视野倍率始终沿用玩家设置。 */
public final class RitualCameraPath {
    public static final double BORDER_MARGIN = 360;
    public static final class Pose {
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;
        private final double targetX;
        private final double targetY;
        private final double targetZ;
        public Pose(double x, double y, double z, float yaw, float pitch,
                       double targetX, double targetY, double targetZ) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.targetX = targetX;
            this.targetY = targetY;
            this.targetZ = targetZ;
        }
        public double x() { return x; }
        public double y() { return y; }
        public double z() { return z; }
        public float yaw() { return yaw; }
        public float pitch() { return pitch; }
        public double targetX() { return targetX; }
        public double targetY() { return targetY; }
        public double targetZ() { return targetZ; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Pose other = (Pose) value; return java.util.Objects.equals(x, other.x) && java.util.Objects.equals(y, other.y) && java.util.Objects.equals(z, other.z) && java.util.Objects.equals(yaw, other.yaw) && java.util.Objects.equals(pitch, other.pitch) && java.util.Objects.equals(targetX, other.targetX) && java.util.Objects.equals(targetY, other.targetY) && java.util.Objects.equals(targetZ, other.targetZ);
        }
        @Override public int hashCode() { return java.util.Objects.hash(x, y, z, yaw, pitch, targetX, targetY, targetZ); }
 }
    private static final class Key {
        private final double radius;
        private final double y;
        private final double targetY;
        private final double angle;
        public Key(double radius, double y, double targetY, double angle) {
            this.radius = radius;
            this.y = y;
            this.targetY = targetY;
            this.angle = angle;
        }
        public double radius() { return radius; }
        public double y() { return y; }
        public double targetY() { return targetY; }
        public double angle() { return angle; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Key other = (Key) value; return java.util.Objects.equals(radius, other.radius) && java.util.Objects.equals(y, other.y) && java.util.Objects.equals(targetY, other.targetY) && java.util.Objects.equals(angle, other.angle);
        }
        @Override public int hashCode() { return java.util.Objects.hash(radius, y, targetY, angle); }
 }
    private static final class Shot {
        private final int start;
        private final int end;
        private final boolean overview;
        private final Key from;
        private final Key to;
        public Shot(int start, int end, boolean overview, Key from, Key to) {
            this.start = start;
            this.end = end;
            this.overview = overview;
            this.from = from;
            this.to = to;
        }
        public int start() { return start; }
        public int end() { return end; }
        public boolean overview() { return overview; }
        public Key from() { return from; }
        public Key to() { return to; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Shot other = (Shot) value; return java.util.Objects.equals(start, other.start) && java.util.Objects.equals(end, other.end) && java.util.Objects.equals(overview, other.overview) && java.util.Objects.equals(from, other.from) && java.util.Objects.equals(to, other.to);
        }
        @Override public int hashCode() { return java.util.Objects.hash(start, end, overview, from, to); }
 }
    public static final double NEAR_SHOT_DISTANCE = 85;
    public static final int TRANSITION_TICKS = 80;

    /** 高度相对于指令落点；保留近地机位，也允许俯看阵面和地面。 */
    public static double floor(float height) { return 3; }

    private static final Shot[] AUTO_SHOTS = shots(RitualOptions.AUTO_HEIGHT);

    /** 按阶段收近：前奏俯视15%，初始/上涌仰视/八阵10%，高纵深展开/巨阵6%。不修改玩家FOV。 */
    private static Shot wide(int start, int end, Key from, Key to) {
        boolean grand = start >= RitualSequence.BUILD_TICKS - 20;
        double scale = grand || start == RitualPrelude.UNFOLD_START ? 0.94
                : start == 0 || start >= 1420 || start == RitualPrelude.RISE_START ? 0.90 : 0.85;
        // 双层漩涡的全景沿视线小幅收近，仍留出顶部羽带与地面参照。
        if (start >= RitualRuneOrbits.EARTH_START && start < RitualRuneOrbits.OUTER_END)
            scale *= start == RitualPrelude.UNFOLD_START ? 0.975 : 0.96;
        if (grand) {
            // 巨阵近侧外圈占据画面上缘，焦点略抬高以同时容纳完整圆盘及地面落点。
            from = new Key(from.radius, from.y, from.targetY + 22, from.angle);
            to = new Key(to.radius, to.y, to.targetY + 22, to.angle);
        }
        return new Shot(start, end, true, closer(from, scale), closer(to, scale));
    }
    private static Key closer(Key key, double scale) {
        // 高空机位沿视线靠近焦点，保留俯视角；近地机位保留高度与地面参照。
        double y = key.y <= 4 ? key.y : key.targetY + (key.y - key.targetY) * scale;
        return new Key(key.radius * scale, y, key.targetY, key.angle);
    }
    private static Shot detail(int start, int end, Key from, Key to) {
        return new Shot(start, end, false, from, to);
    }

    private static Shot[] shots(float height) {
        double grand = RitualTimeline.grandHeight(height);
        return new Shot[]{
                // 相邻镜头承接环绕方位，只改变有构图意义的景别，不绕回法阵另一侧。
                wide(0, 160, new Key(17, 3, 8, -45), new Key(13, 3, 8, 11)),
                detail(160, 280, new Key(10, 3, 10, 11), new Key(6, 4, 10, 53)),
                // 两段“远→近→远”的第三镜升到阵面上方，保留地面与上下层的比例参照。
                wide(280, 400, new Key(17, 24, 8, 53), new Key(13, 22, 8, 89)),
                wide(400, 620, new Key(48, 4, 24, 89), new Key(40, 4, 24, 144)),
                detail(620, 800, new Key(22, 16, 40, 144), new Key(16, 21, 40, 207)),
                wide(800, 1040, new Key(64, 86, 24, 207), new Key(58, 80, 24, 267)),
                // 八层展开另起仰视全景，再看层间；保留原有分层展示。
                // 全景只收近2.5%，保留双层包络；提前一秒进入近景，给新增特写留足六秒。
                wide(1040, 1180, new Key(248, 4, 84, 267), new Key(236, 4, 84, 307)),
                detail(1180, 1300, closer(new Key(50, 30, 94, 307), 0.88),
                        closer(new Key(34, 38, 94, 345.5), 0.88)),
                // 新增上层羽状密集带仰视特写，同向外弧接入，不跟随单枚高速符文。
                detail(1300, 1420, new Key(86, 50, 125, 345.5), new Key(72, 58, 125, 384)),
                // 符文飞出到八阵、主阵起手连续俯视；相邻全景沿外弧平滑拉远。
                wide(1420, 1580, new Key(236, 290, 88, 384), new Key(218, 278, 88, 420)),
                wide(1580, RitualSequence.PRELUDE_TICKS,
                        new Key(240, 296, 86, 420), new Key(220, 282, 86, 456)),
                // 三角形小阵仍不单独特写，整个延长时段看八阵整体。
                wide(RitualSequence.PRELUDE_TICKS, RitualSequence.CHANNEL_START_TICK,
                        new Key(222, height + 186, height - 36, 456), new Key(196, height + 162, height - 36, 535.068)),
                wide(RitualSequence.CHANNEL_START_TICK, RitualSequence.SUMMON_TICKS,
                        new Key(232, height + 182, height - 32, 535.068), new Key(214, height + 168, height - 32, 590.068)),
                wide(RitualSequence.SUMMON_TICKS, RitualSequence.SUMMON_TICKS + 180,
                        new Key(220, height + 180, height - 30, 590.068), new Key(202, height + 166, height - 30, 635.068)),
                // 主阵近景之后维持仰视直到光柱结束，不再插入上下反打。
                detail(RitualSequence.SUMMON_TICKS + 180, RitualSequence.BUILD_TICKS - 20,
                        new Key(44, height - 60, height, 635.068), new Key(26, height - 44, height, 705.068)),
                wide(RitualSequence.BUILD_TICKS - 20, RitualSequence.GRAND_START_TICK + 126,
                        new Key(300, 4, grand - 10, 705.068), new Key(292, 4, grand - 10, 750.068)),
                detail(RitualSequence.GRAND_START_TICK + 126, RitualSequence.BEAM_START_TICK - 24,
                        new Key(116, 4, grand, 750.068), new Key(76, 4, grand, 802.068)),
                wide(RitualSequence.BEAM_START_TICK - 24, RitualSequence.TOTAL_TICKS,
                        new Key(300, 4, grand - 10, 802.068), new Key(292, 4, grand - 10, 831.068))
        };
    }

    private static Shot[] forHeight(float height) {
        return height == RitualOptions.AUTO_HEIGHT ? AUTO_SHOTS : shots(height);
    }
    private static float clampTime(float age) {
        return Math.max(0, Math.min(age, RitualSequence.TOTAL_TICKS));
    }
    private static int index(float time, Shot[] shots) {
        for (int i = 0; i < shots.length - 1; i++) {
            // 逻辑分镜边界不变；近机位在边界之前完成外弧过渡。
            if (time < shots[i].end) return i;
        }
        return shots.length - 1;
    }
    public static int shotCount() { return AUTO_SHOTS.length; }
    public static int shotStart(int shot) { return AUTO_SHOTS[shot].start; }
    public static int shotEnd(int shot) { return AUTO_SHOTS[shot].end; }
    public static int shotIndex(float age) { return index(clampTime(age), AUTO_SHOTS); }
    public static boolean overview(float age) {
        int shot = shotIndex(age);
        return AUTO_SHOTS[shot].overview && (!transitioning(age) || AUTO_SHOTS[shot + 1].overview);
    }

    /** 八阵与主阵起手都是俯视全景，可跨阶段提前过渡；不提前混入特写。 */
    private static boolean overviewBridge(Shot previous, Shot next) {
        int boundary = next.start;
        return (boundary == RitualSequence.PRELUDE_TICKS || boundary == RitualSequence.CHANNEL_START_TICK
                || boundary == RitualSequence.SUMMON_TICKS)
                && previous.overview && next.overview
                && previous.to.y > previous.to.targetY && next.from.y > next.from.targetY;
    }
    /** 相邻机位不超过85格时沿外弧过渡；其他阶段起手仍直接给全景。 */
    private static boolean blends(Shot[] shots, int next) {
        if (next <= 0 || next >= shots.length) return false;
        int boundary = shots[next].start;
        if (!overviewBridge(shots[next - 1], shots[next])
                && (boundary == RitualPrelude.RISE_START || boundary == RitualPrelude.UNFOLD_START
                || boundary == RitualSequence.PRELUDE_TICKS || boundary == RitualSequence.CHANNEL_START_TICK
                || boundary == RitualSequence.SUMMON_TICKS || boundary == RitualSequence.BEAM_START_TICK - 24))
            return false;
        Key a = shots[next - 1].to, b = shots[next].from;
        double angle = Math.toRadians(b.angle - a.angle);
        double distanceSquared = a.radius * a.radius + b.radius * b.radius
                - 2 * a.radius * b.radius * Math.cos(angle) + Math.pow(b.y - a.y, 2);
        return distanceSquared <= NEAR_SHOT_DISTANCE * NEAR_SHOT_DISTANCE;
    }
    public static boolean transitionInto(int shot) { return blends(AUTO_SHOTS, shot); }
    public static boolean transitioning(float age) {
        float time = clampTime(age);
        int shot = index(time, AUTO_SHOTS);
        return blends(AUTO_SHOTS, shot + 1) && time >= AUTO_SHOTS[shot].end - TRANSITION_TICKS;
    }
    private static Key key(Shot shot, double time) {
        // 过渡期间允许下一镜反向外推少量时间，以在接入时保持原镜头的移动速度。
        double p = (time - shot.start) / (shot.end - (double) shot.start);
        return new Key(mix(shot.from.radius, shot.to.radius, p), mix(shot.from.y, shot.to.y, p),
                mix(shot.from.targetY, shot.to.targetY, p), mix(shot.from.angle, shot.to.angle, p));
    }
    private static double shortestAngle(double angle) {
        return angle - 360 * Math.floor((angle + 180) / 360);
    }
    public static Pose sample(float age, float height) {
        Shot[] shots = forHeight(height);
        float time = clampTime(age);
        int current = index(time, shots);
        Shot shot = shots[current];
        Key value = key(shot, time);
        // 将后续整镜角度放到同一圈，避免过渡接缝出现360度数值跳变。
        double angleOffset = 0;
        for (int i = 1; i <= current; i++) {
            if (blends(shots, i)) {
                double from = shots[i - 1].to.angle + angleOffset;
                angleOffset = from + shortestAngle(shots[i].from.angle - from) - shots[i].from.angle;
            } else angleOffset = 0;
        }
        double angle = value.angle + angleOffset;
        if (blends(shots, current + 1) && time >= shot.end - TRANSITION_TICKS) {
            Shot next = shots[current + 1];
            Key incoming = key(next, time);
            double p = (time - (shot.end - TRANSITION_TICKS)) / TRANSITION_TICKS;
            double blend = p * p * p * (10 + p * (-15 + p * 6));
            double from = shot.to.angle + angleOffset;
            double nextOffset = from + shortestAngle(next.from.angle - from) - next.from.angle;
            // 在柱坐标中绕阵心移动，不沿两机位连线切穿阵面；半径不会缩向阵心。
            angle = mix(angle, incoming.angle + nextOffset, blend);
            double radius = mix(value.radius, incoming.radius, blend);
            double y = mix(value.y, incoming.y, blend);
            // 俯仰角独立平滑插值，避免跨过水平视线时焦点几何关系使转头突然加速。
            double pitch = mix(Math.atan2(value.targetY - value.y, value.radius),
                    Math.atan2(incoming.targetY - incoming.y, incoming.radius), blend);
            value = new Key(radius, y, y + Math.tan(pitch) * radius, angle);
        }
        double y = Math.max(floor(height), value.y);
        double radians = Math.toRadians(angle);
        return new Pose(Math.cos(radians) * value.radius, y, Math.sin(radians) * value.radius,
                (float) (angle + 90), (float) -Math.toDegrees(Math.atan2(value.targetY - y, value.radius)),
                0, value.targetY, 0);
    }
    private static double mix(double a, double b, double p) { return a + (b - a) * p; }
    private RitualCameraPath() { }
}
