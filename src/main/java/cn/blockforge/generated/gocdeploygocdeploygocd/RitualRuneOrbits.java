package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** 固定槽位的符文轨迹；不生成遗留粒子，不改变任何仪式阶段长度。 */
public final class RitualRuneOrbits {
    public static final int SATELLITE_RUNES = 12;
    public static final int EARTH_RUNES = 2160;
    public static final int OUTER_RUNES = 4320;
    public static final int TOTAL_EARTH_RUNES = EARTH_RUNES + OUTER_RUNES;
    public static final int OUTER_PURPLE_RUNES = OUTER_RUNES / 8;
    public static final int OUTER_COLOR = 0x7030B4;
    public static final float OUTER_RADIUS_SCALE = 2.0F;
    public static final double OUTER_ANGULAR_SPEED = 0.072;
    public static final int OUTER_END = RitualSequence.PRELUDE_TICKS;
    public static final int EARTH_LANES = 9;
    public static final float EARTH_CORE_WIDTH = 0.16F;
    public static final double EARTH_SPEED = 2.0;
    public static final double EARTH_ANGULAR_SPEED = 0.025 * EARTH_SPEED;
    public static final int EARTH_START = RitualPrelude.UNFOLD_START;
    public static final int RETURN_START = RitualPrelude.SEALS_END;
    public static final int RETURN_END = RETURN_START + 80;
    private static final double TAU = Math.PI * 2;
    public static final class Rune {
        private final Point point;
        private final float size;
        private final float alpha;
        private final int glyph;
        public Rune(Point point, float size, float alpha, int glyph) {
            this.point = point;
            this.size = size;
            this.alpha = alpha;
            this.glyph = glyph;
        }
        public Point point() { return point; }
        public float size() { return size; }
        public float alpha() { return alpha; }
        public int glyph() { return glyph; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Rune other = (Rune) value; return java.util.Objects.equals(point, other.point) && java.util.Objects.equals(size, other.size) && java.util.Objects.equals(alpha, other.alpha) && java.util.Objects.equals(glyph, other.glyph);
        }
        @Override public int hashCode() { return java.util.Objects.hash(point, size, alpha, glyph); }
 }

    private static float smooth(float p) { return RitualPrelude.smooth(p); }
    private static float mix(float a, float b, float p) { return a + (b - a) * p; }
    private static float seed(int slot) { return RitualConstruction.fraction(slot * 0.618034F + 0.17F); }

    /** 小阵周围上下交错的两组符文，位置只取当帧中心，不产生旋转拖尾。 */
    public static Rune satellite(float age, int index, int slot, float height, float ceiling) {
        float radius = RitualSatelliteStyle.radius(index);
        float born = index * RitualTimeline.SATELLITE_STAGGER_TICKS + 25 + slot * 4;
        float alpha = smooth((age - born) / 32) * RitualTimeline.previousSealsAlpha(age)
                * (1 - smooth(RitualDissolve.previous(age, index)));
        double angle = slot * TAU / SATELLITE_RUNES + age * (slot % 2 == 0 ? 0.017 : -0.012) + index;
        float orbit = radius + 0.9F + (slot % 2) * 0.7F;
        float y = Math.max(0.2F, Math.min(ceiling - 0.1F,
                height + (float) Math.sin(angle * 2 + index) * (0.45F + radius * 0.12F)));
        return new Rune(new Point(RitualTimeline.satelliteX(age, index) + (float) Math.cos(angle) * orbit,
                y, RitualTimeline.satelliteZ(age, index) + (float) Math.sin(angle) * orbit),
                0.24F + radius * 0.024F, alpha * (0.65F + 0.2F * (float) Math.sin(age * 0.04 + slot)),
                (slot + index) % 8);
    }

    /** 每枚黑符文固定对应一处地面出生/归宿点，供客户端缓存真实地表高度。 */
    public static Point earthAnchor(int slot) {
        double angle = slot * 2.399963229728653;
        float radius = 19F + seed(slot + 31) * 8;
        return new Point((float) Math.cos(angle) * radius, 0, (float) Math.sin(angle) * radius);
    }

    private static Point airborne(float age, int slot, float ground) {
        float birth = EARTH_START + seed(slot + 5) * 36;
        float rise = smooth((age - birth) / (float) ((90 + seed(slot + 73) * 70) / EARTH_SPEED));
        float band = (slot / EARTH_LANES + 0.2F + seed(slot + 47) * 0.6F) / (EARTH_RUNES / EARTH_LANES);
        // 沿九股螺旋向上传递收束波，避免每枚独立乱抖；波幅受限，不遮阵心、不扩大镜头包围范围。
        double wave = (age - EARTH_START) * 0.011 * EARTH_SPEED - band * TAU * 1.5
                + (slot % EARTH_LANES) * TAU / EARTH_LANES;
        float tension = (float) Math.sin(wave);
        float y = Math.max(ground + 2, 4 + band * 148
                + (float) Math.sin(age * 0.016 * EARTH_SPEED + slot) * 1.2F
                + (float) Math.cos(wave) * 1.4F);
        Point anchor = earthAnchor(slot);
        double from = Math.atan2(anchor.z(), anchor.x());
        double birthAngle = (slot % EARTH_LANES) * TAU / EARTH_LANES + (birth - EARTH_START) * EARTH_ANGULAR_SPEED
                + band * TAU * 2.1 + seed(slot) * 0.16;
        double offset = (birthAngle - from) % TAU;
        if (offset < 0) offset += TAU;
        // 极坐标插值保持在阵外；稳态角速度严格为旧版两倍，不靠抖动或反转伪造加速。
        double angle = from + (offset + (age - birth) * EARTH_ANGULAR_SPEED) * rise;
        // 下部收紧、顶部外张；相位一致的径向拉扯让密集螺旋像整体受力，而不是静态圆筒。
        float funnel = 20 + 8 * band + 29 * band * band;
        float pull = tension * (0.9F + band * 0.8F);
        float radius = mix((float) Math.hypot(anchor.x(), anchor.z()),
                funnel + (seed(slot + 181) - 0.5F) * 2 + pull, rise);
        return new Point((float) Math.cos(angle) * radius, mix(ground - 0.35F, y, rise),
                (float) Math.sin(angle) * radius);
    }

    /** 展开时从地表上涌，整组外包八层阵；阵面消失后螺旋收回出生处并没入地面。 */
    public static Rune earth(float age, int slot, float ground) {
        float birth = EARTH_START + seed(slot + 5) * 36;
        if (age <= birth || age >= RETURN_END) return new Rune(earthAnchor(slot), 0, 0, slot % 8);
        Point p = airborne(Math.min(age, RETURN_START), slot, ground);
        float returning = smooth((age - RETURN_START) / (RETURN_END - RETURN_START));
        if (returning > 0) {
            Point anchor = earthAnchor(slot);
            double from = Math.atan2(p.z(), p.x()), to = Math.atan2(anchor.z(), anchor.x());
            double delta = (to - from) % TAU;
            if (delta < 0) delta += TAU;
            // 归地时段仍为四秒；额外整圈翻倍，同时保留落回原锚点所必需的角度校正。
            double angle = from + (delta + TAU * EARTH_SPEED) * returning;
            float radius = mix((float) Math.hypot(p.x(), p.z()), (float) Math.hypot(anchor.x(), anchor.z()), returning);
            p = new Point((float) Math.cos(angle) * radius, mix(p.y(), ground - 0.6F, returning),
                    (float) Math.sin(angle) * radius);
        }
        float alpha = smooth((age - birth) / 12) * (1 - smooth((returning - 0.97F) / 0.03F));
        return new Rune(p, (0.3825F + seed(slot + 103) * 0.2475F) * (1 - returning * 0.25F), alpha, slot % 8);
    }
    /** 外层沿九条螺旋的六段羽状密集带分布；540枚紫符文精确分配，尖端更密。 */
    public static boolean outerPurple(int slot) {
        int row = (slot / EARTH_LANES) % 80;
        if (row < 64) return row % 16 == 0;
        switch (row - 64) {
case 0: case 3: case 5: case 8: case 10: case 13: { return true; }
default: { return false; }
}
    }
    public static boolean outerTip(int slot) { return (slot / EARTH_LANES) % 80 >= 64; }
    private static float outerSeed(int slot) {
        int n = slot * 0x45d9f3b;
        n = (n ^ (n >>> 16)) * 0x45d9f3b;
        return ((n ^ (n >>> 16)) & 0xFFFFFF) / 16777216F;
    }
    /** 密带外仍铺有背景符文；映射导数始终大于零，不切出空白扇区。 */
    public static float outerSpread(float u) {
        return u + 0.78F * (float) Math.sin(u * TAU) / (float) TAU;
    }
    public static Point outerAnchor(int slot) {
        // 共用已缓存的2160个出生锚点，新增符文不引入4320次地表射线。
        return earthAnchor(slot % EARTH_RUNES);
    }
    private static Point outerAirborne(float age, int slot, float ground) {
        float birth = EARTH_START + outerSeed(slot + 5) * 36;
        float riseTicks = 72 + outerSeed(slot + 73) * 32;
        float elapsed = Math.max(0, age - birth);
        float uRise = RitualTimeline.clamp(elapsed / riseTicks);
        float rise = smooth(uRise);
        float angularTravel = elapsed >= riseTicks ? elapsed - riseTicks * 0.5F
                : riseTicks * uRise * uRise * uRise * (1 - uRise * 0.5F);
        int row = slot / EARTH_LANES, lane = slot % EARTH_LANES;
        float band = (row + 0.2F + outerSeed(slot + 47) * 0.6F) / (OUTER_RUNES / EARTH_LANES);
        float feather = (row % 80 + 0.5F) / 80;
        float u = outerSeed(slot + 301);
        float bandWidth = 1 - 0.55F * smooth((feather - 0.65F) / 0.35F);
        float spread = slot % 4 == 0 ? u : 0.5F + (outerSpread(u) - 0.5F) * bandWidth;
        double wave = (age - EARTH_START) * 0.018 - band * TAU * 1.7 + lane * TAU / EARTH_LANES;
        double shape = lane * TAU / EARTH_LANES + band * TAU * 2.45
                + (spread - 0.5) * TAU / EARTH_LANES
                + 0.12 * Math.sin(feather * TAU);
        Point anchor = outerAnchor(slot);
        double from = Math.atan2(anchor.z(), anchor.x());
        double atBirth = shape + (birth - EARTH_START + riseTicks * 0.5F) * OUTER_ANGULAR_SPEED;
        double offset = (atBirth - from) % TAU;
        if (offset < 0) offset += TAU;
        // 角速度缓入取积分，不把累计角度整体乘rise，避免升起中段突然甩快。
        double angle = from + offset * rise + OUTER_ANGULAR_SPEED * angularTravel;
        // 半径包络严格取内层的两倍，额外羽尖拉伸与扭动只占小幅厚度。
        float funnel = OUTER_RADIUS_SCALE * (20 + 8 * band + 29 * band * band);
        float splay = (float) Math.sin(feather * Math.PI) * (1.2F + 2.3F * band);
        float radius = mix((float) Math.hypot(anchor.x(), anchor.z()),
                funnel + splay + (float) Math.sin(wave) * (1.5F + band) + (u - 0.5F) * 3, rise);
        // 上行漂移叠加低幅浮动；羽尖抬升，不用取模循环造成瞬移。
        float drift = 8 * RitualTimeline.clamp((age - EARTH_START) / (RETURN_START - EARTH_START));
        float y = Math.max(ground + 2, 4 + band * 140 + drift
                + (float) Math.sin(wave * 0.8 + slot) * 0.55F + feather * 1.2F);
        return new Point((float) Math.cos(angle) * radius, mix(ground - 0.35F, y, rise),
                (float) Math.sin(angle) * radius);
    }
    /** 内层归土不变；外层依次松开羽带，保留旋转惯性后向上舒散，第一阶段结束前归零。 */
    public static Rune outer(float age, int slot, float ground) {
        float birth = EARTH_START + outerSeed(slot + 5) * 36;
        if (age <= birth || age >= OUTER_END) return new Rune(outerAnchor(slot), 0, 0, slot % 8);
        float release = RETURN_START + outerSeed(slot + 409) * 12;
        float elapsed = Math.max(0, age - release);
        float duration = OUTER_END - release;
        float q = smooth(elapsed / duration);
        // 对减速曲线积分：接缝保留原角速度，末段仍缓慢飘旋，不冻结一帧再弹出。
        float slowTime = elapsed - (float) (0.68 * (Math.pow(elapsed, 3) / (duration * duration)
                - Math.pow(elapsed, 4) / (2 * duration * duration * duration)));
        Point base = outerAirborne(Math.min(age, release) + slowTime, slot, ground);
        float radius = (float) Math.hypot(base.x(), base.z());
        float drift = q * (5 + outerSeed(slot + 87) * 7);
        double angle = Math.atan2(base.z(), base.x()) + q * (outerSeed(slot + 201) - 0.5) * 0.20;
        Point point = new Point((float) Math.cos(angle) * (radius + drift),
                base.y() + q * (16 + outerSeed(slot + 177) * 8),
                (float) Math.sin(angle) * (radius + drift));
        float fade = 1 - smooth((elapsed / duration - 0.24F) / 0.76F);
        float alpha = smooth((age - birth) / 14) * fade;
        return new Rune(point, (0.37F + outerSeed(slot + 103) * 0.29F) * (1 - q * 0.22F), alpha, slot % 8);
    }
    private RitualRuneOrbits() { }
}
