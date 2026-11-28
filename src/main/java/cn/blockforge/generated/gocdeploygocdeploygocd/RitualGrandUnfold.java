package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** 巨阵展开的确定性光效；只读原笔画，不改变成品图案、五秒展开及后续时间线。 */
public final class RitualGrandUnfold {
    public static final int AFTERGLOW_TICKS = 28;
    public static final int END_TICK = RitualTimeline.GRAND_COMPLETE_TICK + AFTERGLOW_TICKS;
    public static final int SPARKS = 168;
    private static final double TAU = Math.PI * 2;

    /** 三路扫光按极角依次刻亮原纹路，最后一笔在展开结束前完成。 */
    public static final class Trace {
        private final RitualGrandSeal.Stroke stroke;
        private final float start;
        public Trace(RitualGrandSeal.Stroke stroke, float start) {
            this.stroke = stroke;
            this.start = start;
        }
        public RitualGrandSeal.Stroke stroke() { return stroke; }
        public float start() { return start; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Trace other = (Trace) value; return java.util.Objects.equals(stroke, other.stroke) && java.util.Objects.equals(start, other.start);
        }
        @Override public int hashCode() { return java.util.Objects.hash(stroke, start); }

        public float reveal(float progress) { return smooth((progress - start) / 0.10F); }
        public float flare(float progress) { return pulse((progress - start) / 0.17F); }
    }

    private static final class Cache {
        private static final Map<RitualGrandSeal.Layer, List<Trace>> TRACES = buildTraces();
    }

    private static Map<RitualGrandSeal.Layer, List<Trace>> buildTraces() {
        Map<RitualGrandSeal.Layer, List<Trace>> result = new IdentityHashMap<>();
        for (RitualGrandSeal.Layer layer : RitualGrandSeal.layers()) {
            List<Trace> traces = new ArrayList<>();
            for (RitualGrandSeal.Stroke stroke : layer.strokes()) {
                double angle = Math.atan2(stroke.a().z() + stroke.b().z(), stroke.a().x() + stroke.b().x());
                float sweep = fraction((float) (angle * 3 / TAU) + 0.25F);
                traces.add(new Trace(stroke, layer.appear() + sweep * 0.29F));
            }
            result.put(layer, LegacyCollections.copyOf(traces));
        }
        return result;
    }

    public static List<Trace> traces(RitualGrandSeal.Layer layer) { return Cache.TRACES.get(layer); }

    public interface Sink {
        void line(Point a, Point b, float width, float alpha, int color);
        void curtain(Point a, Point b, float drop, float alpha, int color);
        void star(Point point, float size, float alpha, int color);
    }

    /** 只在展开及其1.4秒收尾内出现；客户端中途加入直接采样，不积累粒子状态。 */
    public static float envelope(float age) {
        return smooth((age - RitualTimeline.GRAND_START_TICK) / 10)
                * smooth((END_TICK - age) / AFTERGLOW_TICKS);
    }

    /** quality：0关闭装饰、1最少、2减少、3全部；关键错层光环在所有档位可见。 */
    public static void emit(float age, int quality, Sink out) {
        float strength = envelope(age);
        if (strength <= 0) return;
        float elapsed = age - RitualTimeline.GRAND_START_TICK;
        float scale = RitualTimeline.grandScale(age);
        int segments = quality >= 2 ? 128 : 64;
        // 位于阵面下方的三重波前，不把整个阵面涂成不透明光盘。
        for (int wave = 0; wave < 3; wave++) {
            float phase = (elapsed - wave * 16) / 94;
            float alpha = pulse(phase) * strength * (0.42F - wave * 0.065F);
            if (alpha <= 0) continue;
            float radius = 8 + 190 * smooth(phase);
            float y = -(1.6F + wave * 2.8F) * (1 - clamp(phase) * 0.25F);
            circle(out, radius, y, 0.22F + 0.2F * phase, alpha, RitualGrandSeal.GLOW_COLOR, segments);
        }
        // 两圈外缘冠冕给200格扩张提供清晰轮廓；不改变原外环本身。
        if (scale > 0.005F) {
            circle(out, 199 * scale, -0.65F, 0.38F, strength * 0.48F, RitualGrandSeal.CORE_COLOR, segments);
            circle(out, 193 * scale, -3.4F, 0.24F, strength * 0.36F, RitualGrandSeal.GLOW_COLOR, segments);
        }
        // 最后0.8秒起从日轮轴心推出一次闭合光波，1.4秒内柔和收束，不闪白。
        float closure = (elapsed - 84) / 44;
        float closureAlpha = pulse(closure) * strength;
        if (closureAlpha > 0) {
            float radius = 6 + 192 * smooth(closure);
            circle(out, radius, -2.8F - 3 * clamp(closure), 0.46F,
                    closureAlpha * 0.72F, RitualGrandSeal.CORE_COLOR, segments);
        }
        if (quality <= 0) return;
        // 下垂的薄光幕有间隔、下缘全透明，不延伸到落点或伪装成提前发射的光柱。
        int curtains = quality >= 2 ? 96 : 48;
        for (int i = 0; i < curtains; i++) {
            if (i % 4 == 3) continue;
            double a = i * TAU / curtains;
            double b = (i + 0.78) * TAU / curtains;
            float alpha = strength * smooth(scale * 5) * (0.055F + 0.02F * (float) Math.sin(elapsed * 0.045 + i));
            float drop = 4 + 7 * smooth(scale) + 1.5F * (float) Math.sin(i * 1.7 + elapsed * 0.04);
            out.curtain(polar(197 * scale, a, -0.8F), polar(197 * scale, b, -0.8F),
                    drop, alpha, RitualGrandSeal.GLOW_COLOR);
        }
        // 十二束平面向外光流，略有高度弧度，从下方能读出向外展开的方向。
        for (int arm = 0; arm < 12; arm++) {
            float phase = (elapsed - (arm % 3) * 8) / 92;
            float alpha = strength * pulse(phase) * 0.76F;
            if (alpha <= 0) continue;
            double angle = arm * TAU / 12;
            float head = Math.min(195 * scale, 10 + 185 * smooth(phase));
            float tail = Math.max(2, head - 64 * pulse(phase));
            int steps = quality >= 2 ? 12 : 6;
            Point previous = wake(tail, angle, 0);
            for (int step = 1; step <= steps; step++) {
                float p = step / (float) steps;
                Point point = wake(tail + (head - tail) * p, angle, p);
                out.line(previous, point, 0.16F + 0.30F * p, alpha * p,
                        step == steps ? RitualGrandSeal.CORE_COLOR : RitualGrandSeal.GLOW_COLOR);
                previous = point;
            }
            out.star(previous, 0.75F + scale * 0.6F, alpha, RitualGrandSeal.CORE_COLOR);
        }
        // 外缘的菱形星冠和短垂穗强调尺度，但始终留在原裁剪包围盒内。
        int crowns = quality >= 2 ? 24 : 12;
        float crownAlpha = strength * smooth((scale - 0.12F) / 0.4F);
        for (int i = 0; i < crowns && crownAlpha > 0; i++) {
            double angle = i * TAU / crowns;
            float radius = 194 * scale;
            float size = 1.1F + scale * 0.8F;
            Point center = polar(radius, angle, -1.0F);
            Point a = new Point(center.x(), -1.0F - size * 2, center.z());
            Point b = new Point(center.x() + (float) Math.sin(angle) * size, -1.0F, center.z() - (float) Math.cos(angle) * size);
            Point c = new Point(center.x(), -1.0F + size, center.z());
            Point d = new Point(center.x() - (float) Math.sin(angle) * size, -1.0F, center.z() + (float) Math.cos(angle) * size);
            out.line(a, b, 0.15F, crownAlpha * 0.55F, RitualGrandSeal.CORE_COLOR);
            out.line(b, c, 0.15F, crownAlpha * 0.55F, RitualGrandSeal.CORE_COLOR);
            out.line(c, d, 0.15F, crownAlpha * 0.55F, RitualGrandSeal.CORE_COLOR);
            out.line(d, a, 0.15F, crownAlpha * 0.55F, RitualGrandSeal.CORE_COLOR);
            out.line(a, new Point(a.x(), -6 - (i % 3) * 2, a.z()), 0.09F,
                    crownAlpha * 0.3F, RitualGrandSeal.GLOW_COLOR);
        }
        int stride = quality >= 3 ? 1 : quality == 2 ? 3 : 9;
        for (int i = 0; i < SPARKS; i += stride) {
            float phase = (elapsed - (i * 37 % 78)) / 42;
            float alpha = strength * pulse(phase) * 0.8F;
            if (alpha <= 0) continue;
            double angle = i * 2.39996323 + phase * 0.06;
            float radius = (16 + i * 73 % 177) * scale;
            Point point = polar(radius, angle, -2 - clamp(phase) * (3 + i % 7));
            out.star(point, 0.26F + (i % 5) * 0.11F, alpha,
                    i % 4 == 0 ? RitualGrandSeal.CORE_COLOR : 0xCE91FF);
        }
    }

    private static Point wake(float radius, double angle, float p) {
        return polar(radius, angle + 0.14 * (1 - p), -1.2F - 7 * pulse(p));
    }

    private static void circle(Sink out, float radius, float y, float width, float alpha, int color, int segments) {
        Point previous = polar(radius, 0, y);
        for (int i = 1; i <= segments; i++) {
            Point point = polar(radius, i * TAU / segments, y);
            out.line(previous, point, width, alpha, color);
            previous = point;
        }
    }

    private static Point polar(float radius, double angle, float y) {
        return new Point((float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius);
    }
    private static float fraction(float value) { return value - (float) Math.floor(value); }
    private static float clamp(float value) { return RitualTimeline.clamp(value); }
    private static float smooth(float value) { float p = clamp(value); return p * p * (3 - 2 * p); }
    private static float pulse(float value) {
        if (value <= 0 || value >= 1) return 0;
        float s = (float) Math.sin(value * Math.PI);
        return s * s;
    }
    private RitualGrandUnfold() { }
}
