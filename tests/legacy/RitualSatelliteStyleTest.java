import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle.Path;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;

/** 新小阵的颜色、尺寸、路径闭合、构建连续性及预览数据导出。 */
public final class RitualSatelliteStyleTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        int[] colors = {0xFF344B, 0xFF8A24, 0xFFE83D, 0x40EF78, 0x24EBEF, 0x387CFF, 0xB958FF, 0xFFFFFF};
        HashSet<Float> radii = new HashSet<>();
        HashSet<String> shapes = new HashSet<>();
        for (int index = 0; index < 8; index++) {
            check(RitualSatelliteStyle.color(index) == colors[index], "固定红橙黄绿青蓝紫白顺序");
            check(radii.add(RitualSatelliteStyle.radius(index)), "八个尺寸各不相同");
            check(shapes.add(RitualSatelliteStyle.outline(index).points().toString()), "八个外轮廓各不相同");
            Path outline = RitualSatelliteStyle.outline(index);
            check(outline.start() >= 0.75F && outline.end() == 1, "外轮廓只在构建末段闭合");
            check(distance(outline.sample(0), outline.sample(1)) < 0.00001, "轮廓首尾闭合");
            for (Path path : RitualSatelliteStyle.paths(index)) {
                check(path.points().size() >= 2, "路径包含至少两个顶点");
                check(path.start() >= 0 && path.end() > path.start() && path.end() <= 1, "时间窗有效");
                check(path.reveal(0) == 0 && path.reveal(1) == 1, "初始无完整线条、结束无缺失");
                for (Point p : path.points()) {
                    check(Float.isFinite(p.x()) && Float.isFinite(p.z()) && p.y() == 0, "有限水平几何");
                    check(Math.hypot(p.x(), p.z()) <= 1.001, "纹路位于自身外接半径内");
                }
                float before = 0;
                for (int tick = 0; tick <= 160; tick++) {
                    float reveal = path.reveal(tick / 160.0F);
                    check(reveal >= before && reveal <= 1, "每条纹路单调构建");
                    before = reveal;
                }
            }
            for (int tick = 1; tick < 160; tick++) {
                float progress = tick / 160.0F;
                boolean active = false;
                for (Path p : RitualSatelliteStyle.paths(index)) {
                    if (progress >= p.start() && progress < p.end()) active = true;
                }
                check(active, "8秒构建持续有活动路径，不出现长时间空档");
                for (int lane = 0; lane < 24; lane++) {
                    Point head = RitualSatelliteStyle.localTip(progress, index, lane);
                    boolean matched = false;
                    for (Path p : RitualSatelliteStyle.paths(index)) {
                        if (progress >= p.start() && progress < p.end()
                                && distance(head, p.sample(p.reveal(progress)).scale(RitualSatelliteStyle.radius(index))) < 0.0001) {
                            matched = true;
                        }
                    }
                    check(matched, "刻写粒子精确匹配当前可见路径的笔尖");
                }
            }
        }
        check(RitualSatelliteStyle.radius(0) == 8, "三角阵半径精确为8格");
        for (Point vertex : RitualSatelliteStyle.outline(0).points()) {
            check(Math.abs(Math.hypot(vertex.x(), vertex.z()) * RitualSatelliteStyle.radius(0) - 8) < 0.0001,
                    "三角阵三个顶点到阵心均为8格");
        }
        float[] unchanged = {5.4F, 7.2F, 4.4F, 6.4F, 4.8F, 5.9F, 7.8F};
        for (int i = 1; i < 8; i++) check(RitualSatelliteStyle.radius(i) == unchanged[i - 1], "其余七阵尺寸保持不变");
        if (args.length > 0) export(args[0]);
        System.out.println("八色小阵几何回归通过，共 " + checks + " 项断言。");
    }
    private static double distance(Point a, Point b) { return Math.hypot(a.x() - b.x(), a.z() - b.z()); }

    private static void export(String file) throws Exception {
        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8)) {
            out.println("[");
            for (int i = 0; i < 8; i++) {
                if (i > 0) out.println(",");
                out.printf(Locale.ROOT, "{\"name\":\"%s\",\"radius\":%.3f,\"color\":%d,\"paths\":[",
                        RitualSatelliteStyle.name(i), RitualSatelliteStyle.radius(i), RitualSatelliteStyle.color(i));
                int pathIndex = 0;
                for (Path p : RitualSatelliteStyle.paths(i)) {
                    if (pathIndex++ > 0) out.print(",");
                    out.printf(Locale.ROOT, "{\"start\":%.5f,\"end\":%.5f,\"width\":%.5f,\"points\":[", p.start(), p.end(), p.width());
                    int pointIndex = 0;
                    for (Point point : p.points()) {
                        if (pointIndex++ > 0) out.print(",");
                        out.printf(Locale.ROOT, "[%.6f,%.6f]", point.x(), point.z());
                    }
                    out.print("]}");
                }
                out.print("]}");
            }
            out.println("\n]");
        }
    }
}
