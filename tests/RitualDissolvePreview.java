import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** 从真实阵纹与退场函数导出离线检查数据，不模拟光影或世界背景。 */
public final class RitualDissolvePreview {
    private static PrintWriter out;
    private static boolean first;
    private static void row(String kind, int frame, float[] data) {
        if (!first) out.print(',');
        first = false;
        out.printf(Locale.ROOT, "{\"kind\":\"%s\",\"frame\":%d,\"data\":[", kind, frame);
        for (int i = 0; i < data.length; i++) {
            if (i > 0) out.print(',');
            out.printf(Locale.ROOT, "%.6f", data[i]);
        }
        out.print("]}");
    }
    private static void line(int frame, Point a, Point b, float width, float alpha, int rgb) {
        row("line", frame, new float[]{a.x(), a.y(), a.z(), b.x(), b.y(), b.z(), width, alpha, rgb});
    }
    public static void main(String[] args) throws Exception {
        try (PrintWriter writer = new PrintWriter(args[0], StandardCharsets.UTF_8)) {
            out = writer; first = true; out.print('[');
            for (int frame = 0; frame < 5; frame++) {
                float age = RitualTimeline.GRAND_COMPLETE_TICK + frame * 5;
                for (int index = 0; index < 8; index++) {
                    float radius = RitualSatelliteStyle.radius(index), p = RitualDissolve.previous(age, index);
                    int rgb = RitualSatelliteStyle.color(index);
                    float offsetX = (index % 4 - 1.5F) * 21, offsetZ = (index / 4 - 0.5F) * 24;
                    float alpha = RitualTimeline.satelliteAlpha(age, index) * (0.75F + 0.1F * (float) Math.sin(age * 0.07 + index));
                    for (RitualSatelliteStyle.Path path : RitualSatelliteStyle.paths(index)) {
                        for (int j = 1; j < path.points().size(); j++) {
                            Point a = path.points().get(j - 1).scale(radius), b = path.points().get(j).scale(radius);
                            float ink = alpha * RitualDissolve.ink(p, (float) Math.hypot((a.x() + b.x()) * 0.5F, (a.z() + b.z()) * 0.5F) / radius);
                            a = offset(RitualSatelliteStyle.rotate(a, age, index), offsetX, offsetZ);
                            b = offset(RitualSatelliteStyle.rotate(b, age, index), offsetX, offsetZ);
                            float width = Math.max(0.021F, path.width() * radius * 0.5F);
                            line(frame, a, b, width * 2.8F, ink * 0.15F, rgb);
                            line(frame, a, b, width, ink, rgb);
                        }
                    }
                    RitualSatelliteStyle.Path outline = RitualSatelliteStyle.outline(index);
                    for (int j = 1; j < outline.points().size(); j++) {
                        float scale = radius * (1 - RitualDissolve.smooth(p) * 0.1F);
                        Point a = offset(RitualSatelliteStyle.rotate(outline.points().get(j - 1).scale(scale), age, index), offsetX, offsetZ);
                        Point b = offset(RitualSatelliteStyle.rotate(outline.points().get(j).scale(scale), age, index), offsetX, offsetZ);
                        line(frame, a, b, 0.025F, RitualDissolve.pulse(p) * 0.55F, rgb);
                    }
                    int count = RitualDissolve.moteCount(radius);
                    for (int slot = 0; slot < count; slot++) {
                        float phase = RitualDissolve.motePhase(p, slot, count);
                        Point point = RitualDissolve.mote(outline.sample(slot / (float) count).scale(radius), phase, radius, slot);
                        point = offset(RitualSatelliteStyle.rotate(point, age, index), offsetX, offsetZ);
                        row("star", frame, new float[]{point.x(), point.y(), point.z(),
                                Math.min(0.65F, 0.09F + radius * 0.004F) * (1 - phase * 0.6F),
                                RitualDissolve.pulse(phase) * 0.72F, rgb});
                    }
                }
            }
            out.print(']');
        }
        System.out.println("已导出八阵退场真实几何采样，供离线预览检查。");
    }
    private static Point offset(Point point, float x, float z) {
        return new Point(point.x() + x, point.y(), point.z() + z);
    }
}
