package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.util.List;

/** 两条弧形符文带的真实缓存几何回归；同时覆盖描边、等距边界、镜像和展开。 */
public final class RitualGrandBandTest {
    private static int checks;

    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }

    private static void close(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < 0.00015, message + "：" + actual + " / " + expected);
    }

    private static void same(Point actual, Point expected, String message) {
        close(actual.x(), expected.x(), message + "X");
        close(actual.y(), expected.y(), message + "Y");
        close(actual.z(), expected.z(), message + "Z");
    }

    private static double distance(Point a, Point b) {
        return Math.hypot(a.x() - b.x(), a.z() - b.z());
    }

    private static Point center(int sign, float t) {
        float u = 1 - t;
        return new Point(sign * (u * u * u * 91 + 3 * u * u * t * 40
                + 3 * u * t * t * 65 + t * t * t * 174 + 3.5F), 0,
                u * u * u * -155 + 3 * u * u * t * -45 + 3 * u * t * t * 90 + t * t * t * 50);
    }

    private static void pair(Point inner, Point outer, int sign, float t) {
        close(distance(inner, outer), 7, "整段弧带的法向宽度固定为7格");
        Point center = center(sign, t);
        close((inner.x() + outer.x()) * 0.5, center.x(), "保留原符文中心线X");
        close((inner.z() + outer.z()) * 0.5, center.z(), "保留原符文中心线Z");
        float u = 1 - t;
        double dx = sign * (3 * u * u * -51 + 6 * u * t * 25 + 3 * t * t * 109);
        double dz = 3 * u * u * 110 + 6 * u * t * 135 - 3 * t * t * 40;
        close(((outer.x() - inner.x()) * dx + (outer.z() - inner.z()) * dz) / Math.hypot(dx, dz),
                0, "边界必须沿法线偏移而非只平移X");
        close(inner.y(), 0, "内边留在原阵面");
        close(outer.y(), 0, "外边留在原阵面");
        check(Math.hypot(inner.x(), inner.z()) < 188 && Math.hypot(outer.x(), outer.z()) < 188,
                "弧带保留与内环的原有交汇，端点不超出旧图案约188格的包络");
    }

    public static void main(String[] args) {
        var band = RitualGrandSeal.layers().stream().filter(layer -> layer.name().equals("内弯符文带"))
                .findFirst().orElseThrow();
        check(!band.rotating() && band.x() == 0 && band.z() == 0, "弧带位置及静止状态不变");
        close(band.appear(), 0.12, "弧带出现时机不变");
        List<RitualGrandSeal.Stroke> outlines = band.strokes().stream()
                .filter(stroke -> stroke.width() > 0.2F).toList();
        check(outlines.size() == 4 * 96, "左右各两条边，采样数量不变");
        check(band.strokes().stream().filter(stroke -> stroke.width() == 0.13F).count()
                == band.strokes().size() - outlines.size(), "符文仍使用独立的原有细笔画");
        for (var stroke : outlines) {
            close(stroke.width(), 0.28, "四条描边统一宽度");
            check(stroke.width() >= 0.28F, "四条边均进入现有展开错层光效，不能漏掉一边");
            check(distance(stroke.a(), stroke.b()) > 0.001, "描边没有零长度段");
        }
        for (int side = 0; side < 2; side++) {
            int sign = side == 0 ? -1 : 1;
            double[] lengths = new double[2];
            for (int i = 0; i < 96; i++) {
                var inner = outlines.get(side * 192 + i);
                var outer = outlines.get(side * 192 + 96 + i);
                pair(inner.a(), outer.a(), sign, i / 96.0F);
                pair(inner.b(), outer.b(), sign, (i + 1) / 96.0F);
                for (int edge = 0; edge < 2; edge++) {
                    var stroke = outlines.get(side * 192 + edge * 96 + i);
                    var mirror = outlines.get((1 - side) * 192 + edge * 96 + i);
                    same(mirror.a(), new Point(-stroke.a().x(), 0, stroke.a().z()), "左右镜像起点一致");
                    same(mirror.b(), new Point(-stroke.b().x(), 0, stroke.b().z()), "左右镜像终点一致");
                    close(mirror.width(), stroke.width(), "左右镜像线宽一致");
                    lengths[edge] += distance(stroke.a(), stroke.b());
                    if (i > 0) same(outlines.get(side * 192 + edge * 96 + i - 1).b(), stroke.a(),
                            "相邻描边连续，无断口或重复尾段");
                    for (float multiplier : new float[] {1, 1.5F, 2.4F, 4.5F, 6.5F, 8}) {
                        close(stroke.width() * multiplier, 0.28 * multiplier, "亮芯和各层光晕均等宽");
                    }
                }
                for (float age : new float[] {1050, 1050.5F, 1080, 1100, 1149.5F, 1150, 1178, 1320, 1350}) {
                    Point a = RitualGrandSeal.position(band, inner.a(), age);
                    Point b = RitualGrandSeal.position(band, outer.a(), age);
                    close(distance(a, b), 7 * RitualTimeline.grandScale(age), "展开缩放不破坏弧带等距");
                }
            }
            // 平行曲线内外弧长本就不同；只要求左右对应边一致，不能强行拉伸内弧。
            for (int edge = 0; edge < 2; edge++) {
                double mirrorLength = 0;
                for (int i = 0; i < 96; i++) {
                    var mirror = outlines.get((1 - side) * 192 + edge * 96 + i);
                    mirrorLength += distance(mirror.a(), mirror.b());
                }
                close(lengths[edge], mirrorLength, "左右对应描边的总长度一致");
            }
        }
        for (var trace : RitualGrandUnfold.traces(band)) {
            close(trace.reveal(1), 1, "完成展开时不能遗留短边");
            close(trace.flare(1), 0, "待击期不能因残留扫光看起来一边更粗");
        }
        System.out.println("巨型阵弧带回归通过：" + checks + " 项断言，等宽描边、法向等距、左右镜像和展开边界均正常。");
    }
}
