package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.util.ArrayList;
import java.util.List;

/** 八种独立的小阵线稿；路径只生成一次，渲染、刻写粒子和预览共用同一份几何。 */
public final class RitualSatelliteStyle {
    private static final double TAU = Math.PI * 2;
    private static final float[] RADII = {8.0F, 5.4F, 7.2F, 4.4F, 6.4F, 4.8F, 5.9F, 7.8F};
    private static final int[] COLORS = {0xFF344B, 0xFF8A24, 0xFFE83D, 0x40EF78,
            0x24EBEF, 0x387CFF, 0xB958FF, 0xFFFFFF};
    private static final String[] NAMES = {"红色三角阵", "橙色菱形阵", "黄色日轮阵", "绿色蜂巢阵",
            "青色月牙阵", "蓝色方形阵", "紫色五芒星阵", "白色八芒星阵"};

    public static final class Path {
        private final List<Point> points;
        private final float start;
        private final float end;
        private final float width;
        public Path(List<Point> points, float start, float end, float width) {
            this.points = LegacyCollections.copyOf(points);
            this.start = start;
            this.end = end;
            this.width = width;
        }
        public List<Point> points() { return points; }
        public float start() { return start; }
        public float end() { return end; }
        public float width() { return width; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Path other = (Path) value; return java.util.Objects.equals(points, other.points) && java.util.Objects.equals(start, other.start) && java.util.Objects.equals(end, other.end) && java.util.Objects.equals(width, other.width);
        }
        @Override public int hashCode() { return java.util.Objects.hash(points, start, end, width); }

        
        public float reveal(float progress) {
            return RitualTimeline.clamp((progress - start) / (end - start));
        }
        public Point sample(float phase) {
            float position = RitualTimeline.clamp(phase) * (points.size() - 1);
            int segment = Math.min(points.size() - 2, (int) position);
            return mix(points.get(segment), points.get(segment + 1), position - segment);
        }
    }

    private static final List<List<Path>> STYLES = createStyles();
    public static float radius(int index) { return RADII[index]; }
    public static int color(int index) { return COLORS[index]; }
    public static String name(int index) { return NAMES[index]; }
    public static List<Path> paths(int index) { return STYLES.get(index); }
    public static float rotation(float age, int index) { return -age * 0.025F + index; }

    /** 外轮廓始终是最后一条，最后22%的进度才描绘，不能提前闭合。 */
    public static Path outline(int index) {
        List<Path> paths = paths(index);
        return paths.get(paths.size() - 1);
    }

    public static Point localTip(float progress, int index, int lane) {
        List<Path> paths = paths(index);
        int active = 0;
        for (Path path : paths) if (progress >= path.start && progress < path.end) active++;
        if (active == 0) return outline(index).sample(progress >= 1 ? lane / 24.0F : 0).scale(radius(index));
        int selected = Math.floorMod(lane, active);
        for (Path path : paths) {
            if (progress >= path.start && progress < path.end && selected-- == 0) {
                return path.sample(path.reveal(progress)).scale(radius(index));
            }
        }
        throw new IllegalStateException("缺少活动刻写路径");
    }

    public static Point rotate(Point local, float age, int index) {
        double angle = rotation(age, index);
        return new Point((float) (local.x() * Math.cos(angle) + local.z() * Math.sin(angle)), local.y(),
                (float) (-local.x() * Math.sin(angle) + local.z() * Math.cos(angle)));
    }

    public static Point edge(float age, int index, float phase) {
        return rotate(outline(index).sample(phase).scale(radius(index)), age, index);
    }

    private static List<List<Path>> createStyles() {
        List<List<Path>> styles = new ArrayList<>();
        for (int index = 0; index < 8; index++) styles.add(create(index));
        return LegacyCollections.copyOf(styles);
    }

    private static List<Path> create(int index) {
        List<Path> paths = new ArrayList<>();
        // 小型核心不再复用蓝色主阵贴图，白阵以外也不会被白色底图冲淡。
        add(paths, polygon(0.16F, index == 0 ? 3 : 4, -Math.PI / 2, 1), 0, 0.17F, 0.012F);
        switch (index) {
case 0: { add(paths, polygon(0.56F, 3, -Math.PI / 2, 1), 0.1F, 0.48F, 0.012F);
                add(paths, polygon(0.82F, 3, -Math.PI / 2, 1), 0.25F, 0.72F, 0.006F);
                for (int i = 0; i < 3; i++) {
                    double angle = -Math.PI / 2 + i * TAU / 3;
                    add(paths, LegacyCollections.of(polar(0.19F, angle), polar(0.56F, angle)), 0.2F, 0.5F, 0.008F);
                    add(paths, shifted(polygon(0.095F, 3, angle, 1), polar(0.62F, angle)), 0.45F, 0.8F, 0.008F);
                } break; }
case 1: { add(paths, diamond(0.72F), 0.12F, 0.56F, 0.011F);
                add(paths, diamond(0.86F), 0.34F, 0.76F, 0.005F);
                for (int i = 0; i < 4; i++) {
                    double angle = i * TAU / 4;
                    Point end = new Point((float) Math.cos(angle) * 0.49F, 0, (float) Math.sin(angle) * 0.72F);
                    add(paths, LegacyCollections.of(polar(0.19F, angle), end), 0.2F, 0.52F, 0.008F);
                } break; }
case 2: { add(paths, circle(0.36F), 0.08F, 0.35F, 0.009F);
                add(paths, circle(0.58F), 0.2F, 0.58F, 0.006F);
                add(paths, circle(0.7F), 0.38F, 0.73F, 0.009F);
                for (int i = 0; i < 12; i++) {
                    double angle = i * TAU / 12;
                    add(paths, LegacyCollections.of(polar(0.73F, angle - 0.055), polar(0.95F, angle),
                            polar(0.73F, angle + 0.055)), 0.42F, 0.84F, 0.009F);
                } break; }
case 3: { add(paths, polygon(0.3F, 6, 0, 1), 0.09F, 0.4F, 0.01F);
                for (int i = 0; i < 6; i++) {
                    add(paths, shifted(polygon(0.21F, 6, 0, 1), polar(0.47F, i * TAU / 6)),
                            0.2F + i * 0.035F, 0.58F + i * 0.035F, 0.008F);
                }
                add(paths, polygon(0.84F, 6, 0, 1), 0.46F, 0.81F, 0.006F); break; }
case 4: { add(paths, crescent(0.79F), 0.12F, 0.68F, 0.009F);
                // 新月的空缺中保留小型星核，避免被同心圆填回满月。
                add(paths, shifted(star(0.19F, 0.055F, 4), new Point(0.36F, 0, 0)), 0.3F, 0.72F, 0.009F);
                for (int i = 0; i < 5; i++) {
                    double angle = Math.PI * (0.65 + i * 0.175);
                    add(paths, shifted(polygon(0.045F, 4, 0, 1), polar(0.64F, angle)),
                            0.35F, 0.79F, 0.009F);
                } break; }
case 5: { add(paths, polygon(0.49F, 4, 0, 1), 0.1F, 0.47F, 0.011F);
                add(paths, polygon(0.82F, 4, Math.PI / 4, 1), 0.27F, 0.72F, 0.007F);
                for (int i = 0; i < 4; i++) {
                    double angle = Math.PI / 4 + i * TAU / 4;
                    add(paths, LegacyCollections.of(polar(0.2F, angle), polar(0.82F, angle)), 0.22F, 0.62F, 0.007F);
                    add(paths, shifted(polygon(0.105F, 4, Math.PI / 4, 1), polar(0.63F, angle)),
                            0.4F, 0.8F, 0.008F);
                } break; }
case 6: { add(paths, polygon(0.78F, 5, -Math.PI / 2, 2), 0.1F, 0.66F, 0.011F);
                add(paths, polygon(0.29F, 5, -Math.PI / 2, 1), 0.2F, 0.52F, 0.007F);
                for (int i = 0; i < 5; i++) {
                    add(paths, shifted(polygon(0.065F, 4, 0, 1), polar(0.76F, -Math.PI / 2 + i * TAU / 5)),
                            0.44F, 0.81F, 0.008F);
                } break; }
default: { add(paths, star(0.63F, 0.29F, 8), 0.12F, 0.6F, 0.008F);
                add(paths, polygon(0.45F, 8, 0, 1), 0.2F, 0.55F, 0.005F);
                for (int i = 0; i < 8; i++) {
                    double angle = -Math.PI / 2 + i * TAU / 8;
                    add(paths, LegacyCollections.of(polar(0.64F, angle), polar(0.92F, angle)), 0.38F, 0.78F, 0.008F);
                    add(paths, shifted(polygon(0.045F, 4, angle, 1), polar(0.74F, angle)),
                            0.46F, 0.83F, 0.006F);
                } break; }
}
        List<Point> outer;
switch (index) {
case 0: { outer = polygon(1, 3, -Math.PI / 2, 1); break; }
case 1: { outer = diamond(1); break; }
case 2: { outer = star(1, 0.78F, 12); break; }
case 3: { outer = polygon(1, 6, 0, 1); break; }
case 4: { outer = crescent(1); break; }
case 5: { outer = polygon(1, 4, Math.PI / 4, 1); break; }
case 6: { outer = star(1, 0.4F, 5); break; }
default: { outer = star(1, 0.52F, 8); break; }
}
        // 围绕各自轮廓而非统一圆周布置短符记。
        Path guide = new Path(outer, 0, 1, 1);
        int count = index == 4 ? 8 : 12;
        for (int i = 0; i < count; i++) {
            Point center = guide.sample((i + 0.5F) / count).scale(0.89F);
            if (index == 4 && center.x() > -0.12F) continue;
            float s = 0.025F;
            add(paths, LegacyCollections.of(new Point(center.x() - s, 0, center.z() - s),
                    new Point(center.x() - s, 0, center.z() + s),
                    new Point(center.x() + s, 0, center.z()),
                    new Point(center.x() + s, 0, center.z() - s)), 0.52F, 0.9F, 0.005F);
        }
        add(paths, outer, 0.78F, 1, 0.013F);
        return LegacyCollections.copyOf(paths);
    }

    private static void add(List<Path> paths, List<Point> points, float start, float end, float width) {
        paths.add(new Path(points, start, end, width));
    }
    private static Point polar(float radius, double angle) {
        return new Point((float) Math.cos(angle) * radius, 0, (float) Math.sin(angle) * radius);
    }
    private static Point mix(Point a, Point b, float p) {
        return new Point(a.x() + (b.x() - a.x()) * p, 0, a.z() + (b.z() - a.z()) * p);
    }
    private static List<Point> polygon(float radius, int sides, double rotation, int step) {
        List<Point> points = new ArrayList<>();
        for (int i = 0; i <= sides; i++) points.add(polar(radius, rotation + (i * step % sides) * TAU / sides));
        return points;
    }
    private static List<Point> circle(float radius) { return polygon(radius, 64, 0, 1); }
    private static List<Point> diamond(float scale) {
        return LegacyCollections.of(new Point(0, 0, -scale), new Point(0.62F * scale, 0, 0),
                new Point(0, 0, scale), new Point(-0.62F * scale, 0, 0), new Point(0, 0, -scale));
    }
    private static List<Point> star(float outer, float inner, int tips) {
        List<Point> points = new ArrayList<>();
        for (int i = 0; i <= tips * 2; i++) points.add(polar(i % 2 == 0 ? outer : inner, -Math.PI / 2 + i * Math.PI / tips));
        return points;
    }
    private static List<Point> crescent(float scale) {
        List<Point> points = new ArrayList<>();
        // 外侧240度大弧，内侧贝塞尔曲线从下尖端沿左侧返回，形成宽阔月牙。
        for (int i = 0; i <= 48; i++) points.add(polar(scale, Math.PI / 3 + i * (TAU * 2 / 3) / 48));
        Point a = points.get(points.size() - 1), b = points.get(0);
        Point control = new Point(-1.08F * scale, 0, 0);
        for (int i = 1; i <= 32; i++) {
            float t = i / 32.0F;
            points.add(mix(mix(a, control, t), mix(control, b, t), t));
        }
        return points;
    }
    private static List<Point> shifted(List<Point> points, Point center) {
        List<Point> shifted = new ArrayList<>();
        for (Point p : points) shifted.add(new Point(p.x() + center.x(), 0, p.z() + center.z()));
        return shifted;
    }
    private RitualSatelliteStyle() { }
}
