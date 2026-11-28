import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandSeal;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandUnfold;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSequence;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** 展开亮锋、视效预算、裁剪范围、消散边界，以及供仰视预览使用的真实动画采样。 */
public final class RitualGrandUnfoldTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    private static void close(float a, float b, String message) {
        check(Math.abs(a - b) < 0.0001F, message + "：" + a + " / " + b);
    }
    private static final class Probe implements RitualGrandUnfold.Sink {
        int lines, stars, curtains;
        private void point(Point p, float margin) {
            check(Float.isFinite(p.x()) && Float.isFinite(p.y()) && Float.isFinite(p.z()), "视效不能产生非有限坐标");
            check(Math.hypot(p.x(), p.z()) + margin < RitualTimeline.SCENE_RADIUS, "原包围盒完全覆盖展开装饰");
            check(p.y() - margin > -20 && p.y() + margin < 8, "装饰不触地、不越出垂直裁剪范围");
        }
        private void alpha(float alpha) { check(alpha > 0 && alpha <= 1, "透明度有限且在有效区间"); }
        public void line(Point a, Point b, float width, float alpha, int color) {
            lines++; alpha(alpha); point(a, width * 3.6F); point(b, width * 3.6F);
            check(width > 0 && width < 1, "固定光线预算");
        }
        public void curtain(Point a, Point b, float drop, float alpha, int color) {
            curtains++; alpha(alpha); point(a, 0); point(b, 0);
            point(new Point(a.x(), a.y() - drop, a.z()), 0);
            check(drop > 0 && drop < 14, "光幕只是短垂帘而非发射光柱");
            check(alpha < 0.08F, "光幕保持低透明度，不遮蔽符文");
        }
        public void star(Point p, float size, float alpha, int color) {
            stars++; alpha(alpha); point(p, size * 2);
        }
    }

    public static void main(String[] args) throws Exception {
        check(RitualSequence.PRELUDE_TICKS == 1740, "前奏固定87秒");
        check(RitualSequence.BEAM_START_TICK == 3060 && RitualSequence.IMPACT_TICK == 3066, "153秒发射、153.3秒触地不变");
        check(RitualTimeline.GRAND_FORM_TICKS == 100, "巨阵展开严格5秒");
        check(RitualGrandUnfold.END_TICK < RitualTimeline.BEAM_START_TICK, "所有新增装饰在发射前结束");
        int traces = 0;
        for (var layer : RitualGrandSeal.layers()) {
            var cached = RitualGrandUnfold.traces(layer);
            check(cached == RitualGrandUnfold.traces(layer), "笔画时序仅创建一次");
            check(cached.size() == layer.strokes().size(), "既有图案笔画完整保留");
            for (int i = 0; i < cached.size(); i++) {
                var trace = cached.get(i);
                check(trace.stroke() == layer.strokes().get(i), "直接复用原几何，不重做概念图");
                close(trace.reveal(0), 0, "笔画不提前出现");
                close(trace.reveal(1), 1, "5秒末所有笔画完整");
                close(trace.flare(1), 0, "成品亮度回到原值");
                check(trace.start() >= layer.appear() && trace.start() + 0.1F <= 1, "按原有层次依序展开");
                float previous = 0;
                for (int step = 0; step <= 100; step++) {
                    float p = step / 100.0F, reveal = trace.reveal(p), flare = trace.flare(p);
                    check(reveal >= previous && reveal <= 1, "刻写连续向前，不倒退或越出笔画");
                    check(flare >= 0 && flare <= 1, "扫光无负值或爆亮");
                    previous = reveal;
                }
                traces++;
            }
        }
        int maxLines = 0, maxStars = 0, maxCurtains = 0;
        for (float age = 1048; age <= 1180; age += 0.25F) {
            float value = RitualGrandUnfold.envelope(age);
            check(value >= 0 && value <= 1, "强度有限");
            check(Math.abs(value - RitualGrandUnfold.envelope(age - 0.01F)) < 0.002, "端点无硬切");
            int previousStars = -1, previousLines = -1;
            for (int quality = 0; quality <= 3; quality++) {
                Probe probe = new Probe();
                RitualGrandUnfold.emit(age, quality, probe);
                check(probe.lines < 1100 && probe.stars <= 180 && probe.curtains <= 72, "每帧固定上限，不随持续时长累计");
                check(probe.stars >= previousStars && probe.lines >= previousLines, "低粒子档不增加绘制成本");
                previousStars = probe.stars; previousLines = probe.lines;
                if (quality == 0) check(probe.stars == 0 && probe.curtains == 0, "关闭装饰时保留核心波前、不画光幕星屑");
                if (age <= RitualTimeline.GRAND_START_TICK || age >= RitualGrandUnfold.END_TICK)
                    check(probe.lines + probe.stars + probe.curtains == 0, "阶段以外完全不生成装饰");
                maxLines = Math.max(maxLines, probe.lines);
                maxStars = Math.max(maxStars, probe.stars);
                maxCurtains = Math.max(maxCurtains, probe.curtains);
            }
        }
        for (float age : new float[] {-1, 0, 1049, 1178, 1320, 1326, 1416, 5000}) {
            close(RitualGrandUnfold.envelope(age), 0, "前奏、发射、冲击、清理均无新增残影");
        }
        if (args.length > 0) export(Path.of(args[0]));
        System.out.println("巨阵展开检查通过：" + checks + " 项断言，" + traces + " 条原笔画；装饰峰值 "
                + maxLines + " 条线、" + maxStars + " 颗星、" + maxCurtains + " 片光幕。");
    }

    private static void export(Path file) throws Exception {
        StringBuilder text = new StringBuilder("{\"frames\":[");
        boolean firstFrame = true;
        for (int age = RitualTimeline.GRAND_START_TICK; age <= RitualGrandUnfold.END_TICK + 2; age += 2) {
            if (!firstFrame) text.append(','); firstFrame = false;
            float progress = RitualTimeline.grandProgress(age), scale = RitualTimeline.grandScale(age);
            float echo = RitualGrandUnfold.envelope(age);
            text.append(String.format(Locale.ROOT, "{\"age\":%d,\"seconds\":%.2f,\"lines\":[", age,
                    (age + RitualSequence.PRELUDE_TICKS) / 20.0));
            boolean first = true;
            for (var layer : RitualGrandSeal.layers()) {
                float strength = RitualTimeline.grandAlpha(age) * layer.alpha(progress);
                for (var trace : RitualGrandUnfold.traces(layer)) {
                    float reveal = trace.reveal(progress);
                    if (strength <= 0 || reveal <= 0) continue;
                    var st = trace.stroke();
                    Point a = RitualGrandSeal.position(layer, st.a(), age);
                    Point end = new Point(st.a().x() + (st.b().x() - st.a().x()) * reveal, 0,
                            st.a().z() + (st.b().z() - st.a().z()) * reveal);
                    Point b = RitualGrandSeal.position(layer, end, age);
                    if (!first) text.append(','); first = false;
                    // 前三通道为原渲染器的三层实际线宽、透明度与颜色，而非预览虚构光晕。
                    appendLine(text, a, b, st.width() * scale * (4.5F + trace.flare(progress) * 2),
                            strength * (0.075F + trace.flare(progress) * 0.14F), RitualGrandSeal.GLOW_COLOR);
                    text.append(','); appendLine(text, a, b, st.width() * scale * 2.4F,
                            strength * (0.19F + trace.flare(progress) * 0.12F), RitualGrandSeal.GLOW_COLOR);
                    text.append(','); appendLine(text, a, b, st.width() * scale,
                            strength * (0.9F + trace.flare(progress) * 0.1F), RitualGrandSeal.CORE_COLOR);
                    if (echo > 0 && st.width() >= 0.28F) {
                        text.append(','); appendLine(text, new Point(a.x(), -5 * echo, a.z()), new Point(b.x(), -5 * echo, b.z()),
                                st.width() * scale * 1.5F, strength * echo * 0.22F, RitualGrandSeal.GLOW_COLOR);
                    }
                }
            }
            StringBuilder lines = new StringBuilder(), curtains = new StringBuilder(), stars = new StringBuilder();
            RitualGrandUnfold.emit(age, 3, new RitualGrandUnfold.Sink() {
                public void line(Point a, Point b, float width, float alpha, int color) {
                    if (lines.length() > 0) lines.append(',');
                    appendLine(lines, a, b, width * 3.6F, alpha * 0.14F, color);
                    lines.append(','); appendLine(lines, a, b, width, alpha, color);
                }
                public void curtain(Point a, Point b, float drop, float alpha, int color) {
                    if (curtains.length() > 0) curtains.append(',');
                    curtains.append(String.format(Locale.ROOT, "[%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.5f,%d]",
                            a.x(), a.y(), a.z(), b.x(), b.y(), b.z(), drop, alpha, color));
                }
                public void star(Point p, float size, float alpha, int color) {
                    if (stars.length() > 0) stars.append(',');
                    stars.append(String.format(Locale.ROOT, "[%.4f,%.4f,%.4f,%.4f,%.5f,%d]", p.x(), p.y(), p.z(), size, alpha, color));
                }
            });
            if (lines.length() > 0) { if (!first) text.append(','); text.append(lines); }
            text.append("],\"curtains\":[").append(curtains).append("],\"stars\":[").append(stars).append("]}");
        }
        Files.createDirectories(file.getParent());
        Files.writeString(file, text.append("]}").toString());
    }
    private static void appendLine(StringBuilder text, Point a, Point b, float width, float alpha, int color) {
        text.append(String.format(Locale.ROOT, "[%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.5f,%d]",
                a.x(), a.y(), a.z(), b.x(), b.y(), b.z(), width, alpha, color));
    }
}
