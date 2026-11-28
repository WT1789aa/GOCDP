import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteDynamics;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle.Path;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** 验证配色共用的动态几何及阶段边界，并导出直接来自运行时代码的预览采样。 */
public final class RitualSatelliteDynamicsTest {
    private static int checks;
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
    private static double distance(Point a, Point b) {
        return Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2) + Math.pow(a.z() - b.z(), 2));
    }
    public static void main(String[] args) throws Exception {
        for (int index = 0; index < 8; index++) {
            float start = index * RitualTimeline.SATELLITE_STAGGER_TICKS;
            float complete = start + RitualTimeline.SATELLITE_FORM_TICKS;
            check(RitualSatelliteDynamics.completedAge(complete, index) == 0, "完成时间保持原有8秒");
            check(complete <= 195, "八阵仍在9.75秒完成");
            check(RitualSatelliteDynamics.readyAlpha(complete, index) == 0, "完成前无完整轮廓装饰");
            check(RitualSatelliteDynamics.completionAlpha(complete, index) == 0, "完成脉冲从透明开始");
            check(RitualSatelliteDynamics.completionAlpha(complete + 16, index) > 0.5F, "成阵时有单次扩散波");
            check(RitualSatelliteDynamics.completionAlpha(complete + 32, index) == 0, "扩散波1.6秒后归零");
            for (Path path : RitualSatelliteStyle.paths(index)) {
                float a = start + path.start() * 160, b = start + path.end() * 160;
                check(RitualSatelliteDynamics.etchingAlpha(a, index, path) == 0, "符印不会提前显露路径");
                check(RitualSatelliteDynamics.etchingAlpha(b, index, path) == 0, "刻写结束即退出，停止重复刻写");
                check(RitualSatelliteDynamics.etchingAlpha((a + b) / 2, index, path) > 0, "每条纹路刻写时都有符印");
            }
            for (float age = -20; age <= RitualTimeline.TOTAL_TICKS + 20; age += 0.75F) {
                float ready = RitualSatelliteDynamics.readyAlpha(age, index);
                float pulse = RitualSatelliteDynamics.completionAlpha(age, index);
                check(Float.isFinite(ready) && ready >= 0 && ready <= 1, "就绪亮度有界");
                check(Float.isFinite(pulse) && pulse >= 0 && pulse <= 0.55F, "脉冲亮度有界");
                if (age < complete) check(ready == 0 && pulse == 0, "不提前绘制完整轮廓");
                if (age > complete + 32) check(pulse == 0, "中途加入不重播成阵脉冲");
                for (int slot = 0; slot < RitualSatelliteDynamics.COMETS; slot++) {
                    float phase = RitualSatelliteDynamics.flowPhase(age, index, slot);
                    check(Float.isFinite(phase) && phase >= 0 && phase < 1, "流星相位有界");
                }
                for (int layer = 0; layer < 2; layer++) {
                    float phase = RitualSatelliteDynamics.echoPhase(age, index, layer);
                    check(phase >= 0 && phase < 1, "回声相位有界");
                    float envelope = RitualSatelliteDynamics.pulseEnvelope(phase);
                    check(envelope >= 0 && envelope <= 1, "回声不高频闪烁");
                }
                for (int slot = 0; slot < RitualSatelliteDynamics.ORBIT_GLYPHS; slot++) {
                    for (float room : new float[] {0, 0.04F, 0.25F, 80}) {
                        Point p = RitualSatelliteDynamics.orbitGlyph(age, index, slot, room);
                        check(Float.isFinite(p.x()) && Float.isFinite(p.y()) && Float.isFinite(p.z()), "环绕点有限");
                        check(p.y() >= 0 && p.y() <= room, "低空及维度顶部压缩浮动");
                        check(Math.hypot(p.x(), p.z()) <= RitualSatelliteStyle.radius(index), "环绕符印不改小阵剪影");
                        check(distance(p, RitualSatelliteDynamics.orbitGlyph(age, index, slot, room)) == 0,
                                "仅由年龄驱动，中途加入和暂停恢复无需重播");
                    }
                }
            }
            float wrap = complete + 132 + index * 5;
            check(distance(RitualSatelliteDynamics.orbitGlyph(wrap - 0.001F, index, 0, 10),
                    RitualSatelliteDynamics.orbitGlyph(wrap + 0.001F, index, 0, 10)) < 0.01, "环绕首尾连续");
            check(distance(RitualSatelliteDynamics.orbitGlyph(complete + 20, index, 0, 10),
                    RitualSatelliteDynamics.orbitGlyph(complete + 40, index, 0, 10)) > 0.05, "符印确实沿轮廓移动");
            check(RitualTimeline.satelliteOrbit(index) + RitualSatelliteStyle.radius(index) * 1.18F + 0.4F
                    < RitualTimeline.SCENE_RADIUS, "扩散波仍在原有同步及裁剪范围内");
        }
        check(RitualSatelliteDynamics.pulseEnvelope(0) == 0
                && RitualSatelliteDynamics.pulseEnvelope(1) < 0.00001F, "回声回绕完全消隐");
        check(RitualSatelliteDynamics.pulseEnvelope(0.001F) < 0.00002F
                && RitualSatelliteDynamics.pulseEnvelope(0.999F) < 0.00002F, "回绕无亮度跳变");
        if (args.length > 0) export(args[0]);
        System.out.println("小阵动态回归通过，共 " + checks + " 项断言。");
    }

    private static void export(String file) throws Exception {
        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8)) {
            out.print("{\"frames\":[");
            for (int frame = 0; frame < 100; frame++) {
                if (frame > 0) out.print(",");
                float age = frame * 3;
                out.printf(Locale.ROOT, "{\"age\":%.2f,\"styles\":[", age);
                for (int index = 0; index < 8; index++) {
                    if (index > 0) out.print(",");
                    float progress = RitualTimeline.satelliteProgress(age, index);
                    out.printf(Locale.ROOT,
                            "{\"progress\":%.5f,\"alpha\":%.5f,\"rotation\":%.5f,\"ready\":%.5f,\"completion\":%.5f,\"completionPhase\":%.5f,\"echo\":[%.5f,%.5f],\"comets\":[",
                            progress, RitualTimeline.satelliteAlpha(age, index), RitualSatelliteStyle.rotation(age, index),
                            RitualSatelliteDynamics.readyAlpha(age, index), RitualSatelliteDynamics.completionAlpha(age, index),
                            RitualSatelliteDynamics.completionPhase(age, index),
                            RitualSatelliteDynamics.echoPhase(age, index, 0), RitualSatelliteDynamics.echoPhase(age, index, 1));
                    for (int slot = 0; slot < RitualSatelliteDynamics.COMETS; slot++) {
                        if (slot > 0) out.print(",");
                        out.printf(Locale.ROOT, "%.6f", RitualSatelliteDynamics.flowPhase(age, index, slot));
                    }
                    out.print("],\"glyphs\":[");
                    boolean first = true;
                    int lane = 0;
                    for (Path path : RitualSatelliteStyle.paths(index)) {
                        float alpha = RitualSatelliteDynamics.etchingAlpha(age, index, path) * 0.75F;
                        if (alpha > 0) {
                            if (!first) out.print(",");
                            Point p = path.sample(path.reveal(progress)).scale(RitualSatelliteStyle.radius(index));
                            glyph(out, p.x(), 0.09F, p.z(), alpha, 0.19F + RitualSatelliteStyle.radius(index) * 0.024F,
                                    age * 0.04F + lane);
                            first = false;
                        }
                        lane++;
                    }
                    float ready = RitualSatelliteDynamics.readyAlpha(age, index);
                    for (int slot = 0; slot < RitualSatelliteDynamics.ORBIT_GLYPHS && ready > 0; slot++) {
                        if (!first) out.print(",");
                        Point p = RitualSatelliteDynamics.orbitGlyph(age, index, slot, 10);
                        glyph(out, p.x(), p.y(), p.z(), ready * (0.4F + 0.12F * (float) Math.sin(age * 0.045 + slot)),
                                0.22F + RitualSatelliteStyle.radius(index) * 0.026F, -age * 0.032F + slot);
                        first = false;
                    }
                    out.print("]}");
                }
                out.print("]}");
            }
            out.println("]}");
        }
    }
    private static void glyph(PrintWriter out, float x, float y, float z, float alpha, float size, float rotation) {
        out.printf(Locale.ROOT, "{\"point\":[%.6f,%.6f,%.6f],\"alpha\":%.5f,\"size\":%.5f,\"rotation\":%.5f}",
                x, y, z, alpha, size, rotation);
    }
}
