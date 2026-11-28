package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.util.ArrayList;
import java.util.List;

/** 前奏的纯数值动画和缓存矢量图案；阵面始终平行于地面（XZ平面），不修改后续八阵的高度或轨迹。 */
public final class RitualPrelude {
    public static final int SEED_COMPLETE = 15 * 20;
    public static final int RISE_START = SEED_COMPLETE + 5 * 20;
    public static final int LARGE_COMPLETE = RISE_START + 22 * 20;
    public static final int UNFOLD_START = LARGE_COMPLETE + 10 * 20;
    public static final int UNFOLD_COMPLETE = UNFOLD_START + 2 * 20;
    public static final int SEALS_FADE_START = 1600;
    public static final int SEALS_END = 1640;
    public static final int RISE_RUNES = 768;
    public static final int OUTBOUND_RUNES = 1536;
    public static final float SEED_HEIGHT = 10;
    public static final float SEED_RADIUS = 4;
    public static final float LARGE_HEIGHT = 40;
    public static final float LARGE_RADIUS = 12;
    public static final int SEED_COLOR = 0xB7EFFF;
    public static final int PURPLE = 0xBD70FF;
    public static final int PURPLE_GLOW = 0x8534E8;
    private static final double TAU = Math.PI * 2;
    private static final float[] HEIGHTS = {20, 35, 51, 73, 94, 109, 122, 132};
    private static final float[] RADII = {8, 4.5F, 9, 11, 7, 5.5F, 4, 3};
    private static final int[] COLORS = {0xFF404F, 0xFF952F, 0xFFE35B, 0x61FF83,
            0x58F6FF, 0x528BFF, 0xC775FF, 0xFFFFFF};

    public static final class Stroke {
        private final float ax;
        private final float ay;
        private final float bx;
        private final float by;
        private final float width;
        private final float start;
        private final float end;
        public Stroke(float ax, float ay, float bx, float by, float width, float start, float end) {
            this.ax = ax;
            this.ay = ay;
            this.bx = bx;
            this.by = by;
            this.width = width;
            this.start = start;
            this.end = end;
        }
        public float ax() { return ax; }
        public float ay() { return ay; }
        public float bx() { return bx; }
        public float by() { return by; }
        public float width() { return width; }
        public float start() { return start; }
        public float end() { return end; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Stroke other = (Stroke) value; return java.util.Objects.equals(ax, other.ax) && java.util.Objects.equals(ay, other.ay) && java.util.Objects.equals(bx, other.bx) && java.util.Objects.equals(by, other.by) && java.util.Objects.equals(width, other.width) && java.util.Objects.equals(start, other.start) && java.util.Objects.equals(end, other.end);
        }
        @Override public int hashCode() { return java.util.Objects.hash(ax, ay, bx, by, width, start, end); }

        public float reveal(float progress) { return clamp((progress - start) / (end - start)); }
    }
    public static final class Seal {
        private final float height;
        private final float radius;
        private final float rotation;
        private final float progress;
        private final float alpha;
        private final int color;
        private final List<Stroke> strokes;
        public Seal(float height, float radius, float rotation, float progress, float alpha,
                       int color, List<Stroke> strokes) {
            this.height = height;
            this.radius = radius;
            this.rotation = rotation;
            this.progress = progress;
            this.alpha = alpha;
            this.color = color;
            this.strokes = strokes;
        }
        public float height() { return height; }
        public float radius() { return radius; }
        public float rotation() { return rotation; }
        public float progress() { return progress; }
        public float alpha() { return alpha; }
        public int color() { return color; }
        public List<Stroke> strokes() { return strokes; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Seal other = (Seal) value; return java.util.Objects.equals(height, other.height) && java.util.Objects.equals(radius, other.radius) && java.util.Objects.equals(rotation, other.rotation) && java.util.Objects.equals(progress, other.progress) && java.util.Objects.equals(alpha, other.alpha) && java.util.Objects.equals(color, other.color) && java.util.Objects.equals(strokes, other.strokes);
        }
        @Override public int hashCode() { return java.util.Objects.hash(height, radius, rotation, progress, alpha, color, strokes); }
 }
    public static final class Rune {
        private final Point point;
        private final float alpha;
        private final float size;
        private final int color;
        private final int glyph;
        private final boolean arrived;
        public Rune(Point point, float alpha, float size, int color, int glyph, boolean arrived) {
            this.point = point;
            this.alpha = alpha;
            this.size = size;
            this.color = color;
            this.glyph = glyph;
            this.arrived = arrived;
        }
        public Point point() { return point; }
        public float alpha() { return alpha; }
        public float size() { return size; }
        public int color() { return color; }
        public int glyph() { return glyph; }
        public boolean arrived() { return arrived; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Rune other = (Rune) value; return java.util.Objects.equals(point, other.point) && java.util.Objects.equals(alpha, other.alpha) && java.util.Objects.equals(size, other.size) && java.util.Objects.equals(color, other.color) && java.util.Objects.equals(glyph, other.glyph) && java.util.Objects.equals(arrived, other.arrived);
        }
        @Override public int hashCode() { return java.util.Objects.hash(point, alpha, size, color, glyph, arrived); }
 }

    private static final List<Stroke> SEED = seedPattern();
    private static final List<List<Stroke>> EXPANDED = expandedPatterns();
    private static final List<List<Stroke>> GLYPHS = glyphPatterns();
    public static List<Stroke> seedStrokes() { return SEED; }
    public static List<Stroke> glyph(int index) { return GLYPHS.get(Math.floorMod(index, GLYPHS.size())); }
    public static int layerCount() { return HEIGHTS.length; }
    public static int color(int index) { return COLORS[Math.floorMod(index, COLORS.length)]; }
    public static float clamp(float value) { return RitualTimeline.clamp(value); }
    public static float smooth(float value) { float p = clamp(value); return p * p * (3 - 2 * p); }
    private static float hash(int seed) {
        // 非线性混合避免只加不同常数的序列相互相关，停驻符文应覆盖体积而非排成细线。
        int value = seed * 0x45d9f3b;
        value = (value ^ (value >>> 16)) * 0x45d9f3b;
        value ^= value >>> 16;
        return (value & 0x00FFFFFF) / 16777216.0F;
    }
    private static float mix(float a, float b, float p) { return a + (b - a) * p; }

    public static boolean active(float age) { return age >= 0 && age < RitualSequence.PRELUDE_TICKS; }
    public static float seedAlpha(float age) {
        return clamp(age / 8) * clamp((UNFOLD_START + 16 - age) / 16);
    }
    public static float expandedAlpha(float age) { return clamp((SEALS_END - age) / 40); }
    public static float handoffAlpha(float age) { return clamp((RitualSequence.PRELUDE_TICKS - age) / 20); }

    /** 所有阵的中心只使用height，X/Z均隐式为0；自转发生在水平阵面内。 */
    public static List<Seal> seals(float age) {
        if (!active(age)) return LegacyCollections.of();
        List<Seal> result = new ArrayList<>(10);
        float seedAlpha = seedAlpha(age);
        if (seedAlpha > 0) result.add(new Seal(SEED_HEIGHT, SEED_RADIUS, age * 0.0018F,
                clamp(age / SEED_COMPLETE), seedAlpha, SEED_COLOR, SEED));
        float progress = clamp((age - RISE_START) / (LARGE_COMPLETE - RISE_START));
        if (progress <= 0 || age >= SEALS_END) return result;
        if (age < UNFOLD_START) {
            result.add(new Seal(LARGE_HEIGHT, LARGE_RADIUS, 0, progress,
                    clamp((age - RISE_START) / 20), PURPLE, SEED));
        } else {
            float unfold = smooth((age - UNFOLD_START) / (UNFOLD_COMPLETE - UNFOLD_START));
            float alpha = expandedAlpha(age);
            // 原大阵交接给中央层，其余层从同一位置向上下舒展，圆心不侧移。
            if (unfold < 1) result.add(new Seal(LARGE_HEIGHT, LARGE_RADIUS, 0, 1,
                    (1 - unfold) * alpha, PURPLE, SEED));
            for (int i = 0; i < HEIGHTS.length; i++) {
                float rotation = Math.max(0, age - UNFOLD_COMPLETE) * (i % 2 == 0 ? 0.0022F : -0.003F);
                result.add(new Seal(mix(LARGE_HEIGHT, HEIGHTS[i], unfold),
                        mix(LARGE_RADIUS, RADII[i], unfold), rotation, 1,
                        unfold * alpha, PURPLE, EXPANDED.get(i)));
            }
        }
        return result;
    }

    /** 第一波768枚符文从初始阵内部出发，整个22秒均有上涌；第840刻全部抵达真实纹路。 */
    public static Rune risingRune(float age, int slot) {
        // 将原先8秒的分批起飞和飞行时间一起伸展，不能只延长刻写而让符文提早停完。
        float timeScale = (LARGE_COMPLETE - RISE_START) / 160.0F;
        float birth = RISE_START + hash(slot + 1) * 112 * timeScale;
        float duration = (34 + hash(slot + 411) * 14) * timeScale;
        float p = clamp((age - birth) / duration);
        float envelope = clamp((age - birth) / 5) * clamp((UNFOLD_START + 12 - age) / 20);
        Stroke stroke = SEED.get(Math.floorMod(slot * 37, SEED.size()));
        float along = hash(slot + 983);
        float tx = mix(stroke.ax, stroke.bx, along) * LARGE_RADIUS;
        float tz = mix(stroke.ay, stroke.by, along) * LARGE_RADIUS;
        double a = slot * 2.399963;
        float r = (float) Math.sqrt(hash(slot + 71)) * SEED_RADIUS * 0.88F;
        float sx = (float) Math.cos(a) * r;
        float sz = (float) Math.sin(a) * r;
        float travel = smooth(p);
        float wave = (float) Math.sin(p * Math.PI);
        Point point = new Point(mix(sx, tx, travel) + wave * (float) Math.sin(a + p * 7) * 1.6F,
                mix(SEED_HEIGHT, LARGE_HEIGHT, travel),
                mix(sz, tz, travel) + wave * (float) Math.cos(a + p * 7) * 2.4F);
        return new Rune(point, envelope * (p >= 1 ? 0.38F : 0.85F),
                0.13F + hash(slot + 79) * 0.14F, color(slot), slot % 8, p >= 1);
    }

    /** 目标固定为后续第0刻八阵的真实中心；符文抵达后在小范围星座中停驻而非穿过。 */
    public static Point destination(int slot, float mainHeight, float ceiling) {
        int index = slot % RitualTimeline.SATELLITE_COUNT;
        double a = hash(slot + 213) * TAU;
        float r = (float) Math.sqrt(hash(slot + 37)) * RitualSatelliteStyle.radius(index) * 0.65F;
        float y = RitualTimeline.satelliteHeight(0, index, mainHeight, ceiling);
        return new Point(RitualTimeline.satelliteX(0, index) + (float) Math.cos(a) * r,
                Math.max(0.3F, y + (hash(slot + 817) - 0.5F) * Math.min(6, y)),
                RitualTimeline.satelliteZ(0, index) + (float) Math.sin(a) * r);
    }

    /** 有限槽位循环，保留抵达停驻段；最后一批提前收束，最后5秒只留下八团符文星云。 */
    public static Rune outboundRune(float age, int slot, float mainHeight, float ceiling) {
        float firstBirth = UNFOLD_COMPLETE + hash(slot + 19) * 200;
        float latestCycle = (float) Math.floor((SEALS_FADE_START - firstBirth) / 200);
        float cycle = Math.min(latestCycle, Math.max(0, (float) Math.floor((age - firstBirth) / 200)));
        float birth = firstBirth + cycle * 200;
        float duration = Math.min(120, SEALS_END - birth);
        float p = clamp((age - birth) / duration);
        float alpha = clamp((age - birth) / 8) * handoffAlpha(age)
                * (cycle < latestCycle ? clamp((birth + 200 - age) / 12) : 1);
        int layer = Math.floorMod(slot / 8, HEIGHTS.length);
        double angle = hash(slot + 103) * TAU;
        float radius = RADII[layer] * (0.2F + 0.7F * hash(slot + 751));
        Point target = destination(slot, mainHeight, ceiling);
        float q = smooth(p);
        float wave = (float) Math.sin(p * Math.PI);
        float sx = (float) Math.cos(angle) * radius;
        float sz = (float) Math.sin(angle) * radius;
        // 从各层水平阵面内部起飞；低空目标保持原高度，绝不为了前奏挪动后续八阵。
        float arch = Math.max(12, mainHeight * 0.25F) * wave;
        float sideways = wave * (float) Math.sin(angle + p * 8) * 3;
        Point point = new Point(mix(sx, target.x(), q) + sideways,
                mix(HEIGHTS[layer], target.y(), q) + arch,
                mix(sz, target.z(), q) + wave * (float) Math.cos(angle + p * 8) * 3);
        return new Rune(point, alpha * (p >= 1 ? 0.5F + 0.15F * (float) Math.sin(age * 0.05 + slot) : 0.88F),
                0.24F + hash(slot + 359) * 0.26F,
                p >= 1 ? RitualSatelliteStyle.color(slot % RitualTimeline.SATELLITE_COUNT) : color(slot / 8),
                (slot / 8 + slot) % 8, p >= 1);
    }

    public static final int SPARKS = 384;
    public static final int SEED_MOTES = 96;
    public static final class Spark {
        private final Point point;
        private final float size;
        private final float alpha;
        private final int color;
        public Spark(Point point, float size, float alpha, int color) {
            this.point = point;
            this.size = size;
            this.alpha = alpha;
            this.color = color;
        }
        public Point point() { return point; }
        public float size() { return size; }
        public float alpha() { return alpha; }
        public int color() { return color; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Spark other = (Spark) value; return java.util.Objects.equals(point, other.point) && java.util.Objects.equals(size, other.size) && java.util.Objects.equals(alpha, other.alpha) && java.util.Objects.equals(color, other.color);
        }
        @Override public int hashCode() { return java.util.Objects.hash(point, size, alpha, color); }
 }
    public static final class Halo {
        private final float height;
        private final float radius;
        private final float width;
        private final float alpha;
        private final int color;
        public Halo(float height, float radius, float width, float alpha, int color) {
            this.height = height;
            this.radius = radius;
            this.width = width;
            this.alpha = alpha;
            this.color = color;
        }
        public float height() { return height; }
        public float radius() { return radius; }
        public float width() { return width; }
        public float alpha() { return alpha; }
        public int color() { return color; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Halo other = (Halo) value; return java.util.Objects.equals(height, other.height) && java.util.Objects.equals(radius, other.radius) && java.util.Objects.equals(width, other.width) && java.util.Objects.equals(alpha, other.alpha) && java.util.Objects.equals(color, other.color);
        }
        @Override public int hashCode() { return java.util.Objects.hash(height, radius, width, alpha, color); }
 }

    /** 有限星屑槽位：刻写/待机、上涌、分层三段连续衔接，没有持续累积的粒子对象。 */
    public static Spark spark(float age, int slot) {
        if (!active(age)) return new Spark(new Point(0, SEED_HEIGHT, 0), 0, 0, SEED_COLOR);
        if (slot < SEED_MOTES) {
            float p = (age / 90 + hash(slot + 293)) % 1;
            double angle = slot * 2.399963 + age * 0.018;
            float radius = SEED_RADIUS * (0.25F + 0.75F * (float) Math.sqrt(hash(slot + 331)));
            float strength = seedAlpha(age) * (float) Math.sin(p * Math.PI);
            return new Spark(new Point((float) Math.cos(angle) * radius, SEED_HEIGHT - 1 + p * 3,
                    (float) Math.sin(angle) * radius), 0.05F + hash(slot + 97) * 0.04F,
                    strength * 0.7F, slot % 3 == 0 ? 0xFFFFFF : SEED_COLOR);
        }
        float p = (age / 150 + hash(slot + 537)) % 1;
        double angle = slot * 2.399963 + age * 0.024 + p * TAU * 1.5;
        float unfold = smooth((age - UNFOLD_START) / (UNFOLD_COMPLETE - UNFOLD_START));
        float height = mix(LARGE_HEIGHT, HEIGHTS[HEIGHTS.length - 1], unfold);
        float radius = (2 + hash(slot + 663) * 9) * (0.45F + 0.55F * (float) Math.sin(p * Math.PI));
        // 刚开始上涌时光点前沿也从下方推进，不能在起飞一刻铺满整个30格高空间。
        float front = clamp(((age - RISE_START) / 80 - p) * 10);
        float strength = clamp((age - RISE_START) / 20) * expandedAlpha(age)
                * (float) Math.sin(p * Math.PI) * front;
        return new Spark(new Point((float) Math.cos(angle) * radius, mix(SEED_HEIGHT, height, p),
                (float) Math.sin(angle) * radius), 0.05F + hash(slot + 149) * 0.07F,
                strength * 0.6F, age < UNFOLD_START ? color(slot) : PURPLE);
    }

    /** 所有光晕仍为水平波纹；完成时扩散一次，待机呼吸，分层后各层交错脉动。 */
    public static List<Halo> halos(float age) {
        if (!active(age) || age >= SEALS_END) return LegacyCollections.of();
        List<Halo> result = new ArrayList<>(14);
        float breath = 0.65F + 0.35F * (float) Math.sin(age * 0.055);
        float seedStrength = seedAlpha(age) * clamp(age / SEED_COMPLETE);
        if (seedStrength > 0) result.add(new Halo(SEED_HEIGHT + 0.08F, SEED_RADIUS * 1.05F,
                0.025F, seedStrength * breath * 0.32F, SEED_COLOR));
        float largeStrength = clamp((age - RISE_START) / (LARGE_COMPLETE - RISE_START))
                * clamp((UNFOLD_COMPLETE - age) / (UNFOLD_COMPLETE - UNFOLD_START));
        if (largeStrength > 0) result.add(new Halo(LARGE_HEIGHT + 0.08F, LARGE_RADIUS * 1.035F,
                0.04F, largeStrength * breath * 0.28F, PURPLE));
        pulse(result, age, SEED_COMPLETE, SEED_HEIGHT, SEED_RADIUS, SEED_COLOR);
        pulse(result, age, LARGE_COMPLETE, LARGE_HEIGHT, LARGE_RADIUS, PURPLE);
        if (age >= UNFOLD_COMPLETE) {
            float envelope = clamp((age - UNFOLD_COMPLETE) / 20) * expandedAlpha(age);
            for (int i = 0; i < HEIGHTS.length; i++) {
                float p = ((age - UNFOLD_COMPLETE) / 80 + i / 8.0F) % 1;
                result.add(new Halo(HEIGHTS[i] + 0.12F + p * 0.7F, RADII[i] * (1 + p * 0.24F),
                        0.035F, envelope * (float) Math.sin(p * Math.PI) * 0.32F, PURPLE));
            }
        }
        return result;
    }

    private static void pulse(List<Halo> halos, float age, int start, float height, float radius, int color) {
        float p = (age - start) / 36;
        if (p >= 0 && p < 1) halos.add(new Halo(height + 0.16F, radius * (1 + p * 0.65F),
                0.07F * (1 - p) + 0.015F, (float) Math.sin(p * Math.PI) * 0.72F, color));
    }

    /** 停驻瞬间的短促同色星芒；不移动已抵达的符文，不跨越87秒交接。 */
    public static float arrivalGlow(float age, int slot, float mainHeight, float ceiling) {
        Rune now = outboundRune(age, slot, mainHeight, ceiling);
        if (!active(age) || !now.arrived() || now.alpha() <= 0
                || outboundRune(age - 12, slot, mainHeight, ceiling).arrived()) return 0;
        return now.alpha() * (0.55F + 0.45F * (float) Math.sin(age * 0.4 + slot));
    }

    private static List<Stroke> seedPattern() {
        Pattern b = new Pattern();
        b.ring(0, 0, 1, 160, 0, 0.42F);
        b.ring(0, 0, 0.982F, 160, 0.03F, 0.44F);
        b.ring(0, 0, 0.884F, 144, 0.08F, 0.49F);
        b.rosette(0, 0, 0.937F, 0.038F, 24, 256, 0.1F, 0.65F);
        b.polygon(0, 0, 0.964F, 24, 3, 0, 0.14F, 0.68F);
        for (float r : new float[]{0.392F, 0.369F, 0.335F, 0.275F, 0.213F, 0.06F, 0.035F})
            b.ring(0, 0, r, 80, 0.15F, 0.64F);
        b.rosette(0, 0, 0.302F, 0.036F, 16, 160, 0.23F, 0.77F);
        b.rosette(0, 0, 0.16F, 0.021F, 3, 96, 0.32F, 0.8F);
        b.polygon(0, 0, 0.326F, 12, 5, 0, 0.28F, 0.75F);
        for (int i = 0; i < 8; i++) {
            double a = i * TAU / 8;
            float x = (float) Math.cos(a) * 0.637F, y = (float) Math.sin(a) * 0.637F;
            float start = 0.25F + i * 0.035F;
            b.ring(x, y, 0.222F, 64, start, 0.86F);
            b.ring(x, y, 0.208F, 64, start, 0.87F);
            b.ring(x, y, 0.178F, 56, start + 0.06F, 0.9F);
            if (i % 2 == 0) {
                for (int petal = 0; petal < 8; petal++) {
                    double pa = petal * TAU / 8;
                    b.ring(x + (float) Math.cos(pa) * 0.068F, y + (float) Math.sin(pa) * 0.068F,
                            0.082F, 32, start + 0.09F, 0.96F);
                }
                b.polygon(x, y, 0.17F, 8, 2, (float) a, start + 0.1F, 0.97F);
            } else {
                for (int j = 0; j < 5; j++) {
                    double angle = j * TAU / 5;
                    b.ring(x + (float) Math.cos(angle) * 0.044F, y + (float) Math.sin(angle) * 0.044F,
                            0.059F, 28, start + 0.09F, 0.96F);
                }
                b.polygon(x, y, 0.186F, 5, 1, (float) a, start + 0.08F, 0.94F);
            }
            double tiny = a + TAU / 16;
            float cx = (float) Math.cos(tiny) * 0.793F, cy = (float) Math.sin(tiny) * 0.793F;
            b.ring(cx, cy, 0.057F, 28, 0.6F, 1);
            b.polygon(cx, cy, 0.045F, 5, 2, 0, 0.65F, 1);
        }
        return LegacyCollections.copyOf(b.strokes);
    }

    private static List<List<Stroke>> expandedPatterns() {
        List<List<Stroke>> patterns = new ArrayList<>();
        for (int i = 0; i < HEIGHTS.length; i++) {
            Pattern b = new Pattern();
            int sides = new int[]{8, 12, 6, 16, 5, 7, 4, 9}[i];
            b.ring(0, 0, i == 0 ? 0.86F : 1, 120, 0, 1);
            b.ring(0, 0, 0.92F, 112, 0, 1);
            b.ring(0, 0, 0.63F, 96, 0, 1);
            b.polygon(0, 0, 1, sides, i == 1 ? 5 : i == 3 ? 7 : 2, 0, 0, 1);
            b.polygon(0, 0, 0.87F, sides, 1, (float) (Math.PI / sides), 0, 1);
            if (i % 3 == 0) b.rosette(0, 0, 0.35F, 0.17F, sides, 128, 0, 1);
            else b.polygon(0, 0, 0.51F, sides, 2, 0, 0, 1);
            for (int j = 0; j < 32; j++) {
                double a = j * TAU / 32;
                float x = (float) Math.cos(a) * 0.77F, y = (float) Math.sin(a) * 0.77F;
                b.segment(x - 0.018F, y - 0.035F, x + 0.018F, y + 0.035F, 0, 1);
                if ((j + i) % 2 == 0) b.segment(x - 0.024F, y + 0.01F, x + 0.024F, y - 0.01F, 0, 1);
            }
            patterns.add(LegacyCollections.copyOf(b.strokes));
        }
        return LegacyCollections.copyOf(patterns);
    }

    private static List<List<Stroke>> glyphPatterns() {
        List<List<Stroke>> result = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Pattern b = new Pattern();
            float[][] lines;
switch (i) {
case 0: { lines = new float[][]{{-.3F,-.8F,-.3F,.8F},{-.3F,.75F,.6F,.3F},{.6F,.3F,-.3F,-.1F},{-.3F,-.1F,.6F,-.7F}}; break; }
case 1: { lines = new float[][]{{0,-.8F,0,.8F},{-.65F,.5F,0,0},{0,0,.65F,.5F},{-.4F,-.35F,.4F,-.35F}}; break; }
case 2: { lines = new float[][]{{-.6F,0,0,.8F},{0,.8F,.6F,0},{.6F,0,0,-.8F},{0,-.8F,-.6F,0},{-.6F,0,.6F,0}}; break; }
case 3: { lines = new float[][]{{-.5F,.75F,.5F,.75F},{.5F,.75F,-.5F,-.75F},{-.5F,-.75F,.5F,-.75F},{-.5F,0,.5F,0}}; break; }
case 4: { lines = new float[][]{{-.6F,.8F,0,.25F},{.6F,.8F,0,.25F},{0,.25F,0,-.8F},{-.45F,-.1F,0,-.45F},{0,-.45F,.45F,-.1F}}; break; }
case 5: { lines = new float[][]{{-.5F,-.8F,-.5F,.8F},{.5F,-.8F,.5F,.8F},{-.5F,-.25F,.5F,.25F},{-.5F,.3F,.5F,.8F}}; break; }
case 6: { lines = new float[][]{{-.5F,.8F,.5F,.35F},{.5F,.35F,-.5F,-.3F},{-.5F,-.3F,.5F,-.8F},{0,-.8F,0,.8F}}; break; }
default: { lines = new float[][]{{-.55F,.7F,.55F,.7F},{.55F,.7F,.55F,-.2F},{.55F,-.2F,-.4F,-.2F},{-.4F,-.2F,-.4F,-.8F},{-.7F,.25F,.2F,.25F}}; break; }
}
            for (float[] line : lines) b.segment(line[0], line[1], line[2], line[3], 0, 1);
            result.add(LegacyCollections.copyOf(b.strokes));
        }
        return LegacyCollections.copyOf(result);
    }

    private static final class Pattern {
        final List<Stroke> strokes = new ArrayList<>();
        void segment(float ax, float ay, float bx, float by, float start, float end) {
            strokes.add(new Stroke(ax, ay, bx, by, 0.0024F, start, Math.max(start + 0.001F, end)));
        }
        void ring(float x, float y, float r, int segments, float start, float end) {
            for (int j = 0; j < segments; j++) {
                double a = j * TAU / segments, c = (j + 1) * TAU / segments;
                segment(x + r * (float) Math.cos(a), y + r * (float) Math.sin(a),
                        x + r * (float) Math.cos(c), y + r * (float) Math.sin(c),
                        mix(start, end, j / (float) segments), mix(start, end, (j + 1F) / segments));
            }
        }
        void polygon(float x, float y, float r, int sides, int step, float rotation, float start, float end) {
            for (int j = 0; j < sides; j++) {
                double a = rotation + j * TAU / sides, c = rotation + (j + step) * TAU / sides;
                segment(x + r * (float) Math.cos(a), y + r * (float) Math.sin(a),
                        x + r * (float) Math.cos(c), y + r * (float) Math.sin(c), start, end);
            }
        }
        void rosette(float x, float y, float r, float amplitude, int petals, int segments, float start, float end) {
            for (int j = 0; j < segments; j++) {
                double a = j * TAU / segments, c = (j + 1) * TAU / segments;
                float ra = r + amplitude * (float) Math.cos(a * petals), rb = r + amplitude * (float) Math.cos(c * petals);
                segment(x + ra * (float) Math.cos(a), y + ra * (float) Math.sin(a),
                        x + rb * (float) Math.cos(c), y + rb * (float) Math.sin(c),
                        mix(start, end, j / (float) segments), mix(start, end, (j + 1F) / segments));
            }
        }
    }
    private RitualPrelude() { }
}
