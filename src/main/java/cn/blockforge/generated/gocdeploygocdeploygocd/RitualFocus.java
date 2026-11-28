package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** 纯视觉编排：所有时间均取既有时间线，不挪动构建、发射或触地边界。 */
public final class RitualFocus {
    private static final double TAU = Math.PI * 2;
    public static final int OMEN_START = RitualTimeline.BUILD_TICKS;
    public static final int OMEN_END = RitualTimeline.GRAND_START_TICK + 44;
    public static float smooth(float value) {
        float p = RitualTimeline.clamp(value);
        return p * p * (3 - 2 * p);
    }
    public static float pulse(float value) {
        if (value <= 0 || value >= 1) return 0;
        float s = (float) Math.sin(Math.PI * value);
        return s * s;
    }
    /** 主阵出现后收敛穿心光带，外围特效不降亮。 */
    public static float linkClarity(float age) { return 1 - 0.80F * smooth(RitualTimeline.mainProgress(age) * 4); }
    public static float runeClarity(float radius) { return 0.24F + 0.76F * smooth((radius - 24) / 18); }
    public static float lanePulse(float age, int index) {
        float time = Math.max(0, age - RitualTimeline.CHANNEL_START_TICK);
        return 0.55F + 0.45F * pulse(RitualConstruction.fraction(time / (44 + index * 5) + index * 0.125F));
    }
    public static int lanePackets(int index) { return 3 + index % 4; }
    public static float orbitStrength(float age) {
        return smooth((age - RitualTimeline.CHANNEL_START_TICK - 55) / 70);
    }
    public static float spiralStrength(float age) {
        float p = RitualTimeline.channelProgress(age);
        return 0.18F + 0.82F * smooth((p - 0.45F) / 0.30F);
    }
    public static float omenAlpha(float age) {
        return smooth((age - OMEN_START) / 22) * smooth((OMEN_END - age) / 44);
    }

    public static void emit(float age, float mainHeight, float ceiling, int quality, RitualGrandUnfold.Sink out) {
        anticipation(age, mainHeight, quality, out);
        float previous = RitualTimeline.previousSealsAlpha(age);
        if (previous <= 0 || age < 0) return;
        // 最后四秒待机：八个小阵各自亮起四角定位标，不越过八秒禁注能边界。
        float ready = smooth((age - (RitualTimeline.CHANNEL_START_TICK - 80)) / 60)
                * (1 - smooth((age - RitualTimeline.CHANNEL_START_TICK) / 35));
        for (int i = 0; i < 8 && ready > 0; i++) {
            float x = RitualTimeline.satelliteX(age, i), z = RitualTimeline.satelliteZ(age, i);
            float y = RitualTimeline.satelliteHeight(age, i, mainHeight, ceiling);
            float radius = RitualSatelliteStyle.radius(i) + 1.5F;
            int rgb = RitualSatelliteStyle.color(i);
            for (int j = 0; j < 4; j++) {
                double a = j * TAU / 4 + i * 0.3;
                Point p = new Point(x + (float) Math.cos(a) * radius, y - 0.4F, z + (float) Math.sin(a) * radius);
                diamond(out, p, 0.65F, 0.07F, ready * 0.62F, rgb);
            }
        }
        float channel = RitualTimeline.channelCenterAlpha(age);
        if (channel > 0) {
            float p = RitualTimeline.channelProgress(age);
            // 八色接收座各有三至六边轮廓、不同呼吸周期；保持中心留白。
            for (int i = 0; i < 8; i++) {
                double a = i * TAU / 8 + age * 0.006;
                float radius = 15 + 2 * (float) Math.sin(age * 0.025 + i);
                Point center = polar(radius, a, mainHeight - 0.6F);
                float alpha = channel * lanePulse(age, i) * smooth((p - i * 0.018F) * 6);
                polygon(out, center, 1.1F + (i % 3) * 0.25F, 3 + i % 4,
                        age * (i % 2 == 0 ? 0.018F : -0.016F), alpha, RitualSatelliteStyle.color(i));
                if (quality > 0 && alpha > 0) out.star(center, 0.32F, alpha * 0.75F, RitualSatelliteStyle.color(i));
            }
            // 先缓慢校准，继而反向锁环，最后从外围向核心依次闭合，不同时堆亮。
            float lock = smooth((p - 0.18F) / 0.20F) * (1 - smooth((p - 0.68F) / 0.24F));
            for (int i = 0; i < 3; i++) {
                float radius = 6 + i * 2.2F;
                for (int j = 0; j < 4; j++) arc(out, radius, mainHeight - 0.9F - i * 0.45F,
                        age * (i % 2 == 0 ? 0.014 : -0.018) + j * TAU / 4, 0.65 + p * 0.45,
                        0.10F, channel * lock * 0.65F, 0x46AFFF);
            }
            float finalPhase = (p - 0.65F) / 0.35F;
            float finalAlpha = channel * pulse(finalPhase);
            if (finalAlpha > 0) arc(out, 2 + 14 * (1 - smooth(finalPhase)), mainHeight - 1.8F,
                    0, TAU, 0.16F, finalAlpha * 0.8F, 0xAF86FF);
        }
        float build = RitualTimeline.mainProgress(age);
        float frame = previous * smooth(build * 6)
                * (1 - smooth(RitualDissolve.previous(age, 0)));
        if (frame <= 0) return;
        // 主阵35格外的悬浮边框与细瀑，把华丽效果挪出阵面可读区域。
        for (int i = 0; i < 8; i++) {
            double angle = i * TAU / 8 + age * (i % 2 == 0 ? 0.0015 : -0.0015);
            float radius = 38 + (i % 2) * 3;
            arc(out, radius, mainHeight - 1.8F - (i % 2) * 1.2F, angle, 0.48,
                    0.10F, frame * 0.70F, 0x399EFF);
            Point p = polar(radius, angle + 0.24, mainHeight - 2.1F);
            diamond(out, p, 0.60F, 0.06F, frame * 0.80F, 0x65BDFF);
            if (quality > 0) {
                float cycle = RitualConstruction.fraction(age / (54.0F + i * 3) + i * 0.125F);
                float spark = frame * pulse(cycle) * 0.65F;
                if (spark > 0) out.star(new Point(p.x(), Math.max(0.3F, p.y() - 0.5F - cycle * 4), p.z()),
                        0.24F, spark, 0x38A1FF);
            }
        }
    }

    /** 原2.5秒蓄能窗内铺垫：主阵收束、八束上升、上空预兆；仅短光丝，不提前发射光柱。 */
    private static void anticipation(float age, float height, int quality, RitualGrandUnfold.Sink out) {
        float alpha = omenAlpha(age);
        if (alpha <= 0) return;
        float p = smooth((age - OMEN_START) / (RitualTimeline.GRAND_START_TICK - OMEN_START));
        float top = RitualTimeline.grandHeight(height);
        float transfer = alpha * (1 - smooth((age - RitualTimeline.GRAND_START_TICK) / 24));
        for (int i = 0; i < 8; i++) {
            double a = i * TAU / 8;
            float head = RitualTimeline.clamp((age - OMEN_START - i * 2) / 34);
            if (transfer > 0 && head > 0 && head < 1) {
                float tail = Math.max(0, head - 0.22F);
                Point from = polar(16 * (1 - tail) + 2, a + tail * 0.12, height + tail * 20);
                Point to = polar(16 * (1 - head) + 2, a + head * 0.12, height + head * 20);
                float light = transfer * pulse(head);
                if (light > 0) {
                    out.line(from, to, 0.15F, light, 0xB999FF);
                    if (quality > 0) out.star(to, 0.65F, light, 0xEBD9FF);
                }
            }
            // 稀疏八枚远缘星标先交代巨阵尺度，不提前显出成品阵面。
            float marker = alpha * smooth((p - 0.35F) / 0.5F) * 0.42F;
            if (marker > 0) {
                Point mark = polar(110 + (i % 3) * 36, a, top - 1.0F);
                diamond(out, mark, 0.65F + p * 0.5F, 0.10F, marker, 0xBA8AFF);
                if (quality > 0) out.star(mark, 0.6F, marker, 0xEBD9FF);
            }
        }
        // 连续向外传播的八段预兆弧先勾出尺度，留出大面积空隙，随后让位于真正刻写的阵面。
        float sweep = smooth((age - OMEN_START - 10) / 65);
        float outline = alpha * smooth((age - OMEN_START - 10) / 22);
        for (int i = 0; i < 8 && outline > 0; i++) {
            double angle = i * TAU / 8;
            float radius = 18 + 175 * sweep;
            arc(out, radius, top - 2.5F, angle - 0.15, 0.30, 0.22F,
                    outline * 0.60F, 0xC99BFF);
            if (quality > 0) {
                Point from = polar(Math.max(12, radius - 15), angle, top - 3.5F);
                Point to = polar(radius, angle, top - 2.5F);
                out.line(from, to, 0.11F, outline * 0.50F, 0xB982FF);
                out.star(to, 0.75F, outline * 0.72F, 0xEAD7FF);
            }
        }
        float radius = 2 + 11 * p;
        for (int i = 0; i < 3; i++) {
            arc(out, radius + i * 1.8F, top - 0.3F - i * 1.3F,
                    age * (i % 2 == 0 ? 0.018 : -0.018), TAU,
                    0.12F, alpha * (0.6F - i * 0.12F), 0xC395FF);
        }
    }
    private static Point polar(float radius, double angle, float y) {
        return new Point((float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius);
    }
    private static void arc(RitualGrandUnfold.Sink out, float radius, float y, double start, double sweep,
                            float width, float alpha, int rgb) {
        if (alpha <= 0) return;
        int steps = Math.max(10, (int) Math.ceil(sweep * 18));
        Point previous = polar(radius, start, y);
        for (int j = 1; j <= steps; j++) {
            Point next = polar(radius, start + sweep * j / steps, y);
            out.line(previous, next, width, alpha, rgb); previous = next;
        }
    }
    private static void polygon(RitualGrandUnfold.Sink out, Point center, float radius, int sides,
                                double rotation, float alpha, int rgb) {
        if (alpha <= 0) return;
        for (int j = 0; j < sides; j++) {
            Point a = polar(radius, rotation + j * TAU / sides, center.y());
            Point b = polar(radius, rotation + (j + 1) * TAU / sides, center.y());
            out.line(new Point(a.x() + center.x(), a.y(), a.z() + center.z()),
                    new Point(b.x() + center.x(), b.y(), b.z() + center.z()), 0.075F, alpha, rgb);
        }
    }
    private static void diamond(RitualGrandUnfold.Sink out, Point p, float size, float width, float alpha, int rgb) {
        if (alpha <= 0) return;
        Point a = new Point(p.x() - size, p.y(), p.z()), b = new Point(p.x(), p.y(), p.z() + size);
        Point c = new Point(p.x() + size, p.y(), p.z()), d = new Point(p.x(), p.y(), p.z() - size);
        out.line(a, b, width, alpha, rgb); out.line(b, c, width, alpha, rgb);
        out.line(c, d, width, alpha, rgb); out.line(d, a, width, alpha, rgb);
    }
    private RitualFocus() { }
}
