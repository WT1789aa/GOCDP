import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandSeal;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** 巨型阵时序、静态轮廓、展开与自转回归，并导出真实几何用于预览。 */
public final class RitualGrandSealTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    private static void close(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < 0.0005, message + "：" + actual + " / " + expected);
    }

    public static void main(String[] args) throws Exception {
        check(RitualTimeline.MAIN_FORM_TICKS == 400, "主阵构建加快10秒");
        check(RitualTimeline.BUILD_TICKS == 1000, "第50秒主阵完成");
        check(RitualTimeline.GRAND_START_TICK == 1050, "主阵蓄能2.5秒，第52.5秒展开巨型阵");
        check(RitualTimeline.GRAND_COMPLETE_TICK == 1150, "巨型阵5秒完成展开，第57.5秒开始旋转");
        check(RitualTimeline.BEAM_START_TICK - RitualTimeline.GRAND_COMPLETE_TICK == 170, "全展开后旋转等待8.5秒");
        check(RitualTimeline.POST_BUILD_WAIT_TICKS + RitualTimeline.POST_GRAND_WAIT_TICKS == 220,
                "主阵减少70刻，巨型阵增加70刻，等量转移");
        check(RitualTimeline.BEAM_START_TICK == 1320 && RitualTimeline.IMPACT_TICK == 1326,
                "原发射时刻与触地时刻均不能挪动");
        check(RitualTimeline.TOTAL_TICKS == 1626, "恢复完成后清理");
        close(RitualTimeline.GRAND_RADIUS, 200, "外环半径200格而非直径");
        for (float height : new float[] {1, 12, 80, 256, 319}) {
            float top = RitualTimeline.grandHeight(height);
            close(top - height, 20, "低空及顶部均不压缩20格高度差");
            close(RitualTimeline.beamBottom(1320, top), top, "光柱从上方巨型阵心下降");
            close(RitualTimeline.beamBottom(1323, top), top / 2, "任意高度下降中点");
            close(RitualTimeline.beamBottom(1326, top), 0, "触地仍精确为66.3秒");
        }
        close(RitualTimeline.grandProgress(1049.99F), 0, "不提前显现");
        close(RitualTimeline.grandProgress(1100), 0.5, "展开中点");
        close(RitualTimeline.grandScale(1100), 0.5, "中点半径100格");
        close(RitualTimeline.grandScale(1150), 1, "完整展开半径200格");
        close(RitualTimeline.grandRotationDegrees(1150), 0, "展开完成前不自转");
        close(RitualTimeline.grandRotationDegrees(1170), 10, "完整展开后每秒10度");
        close(RitualTimeline.grandRotationDegrees(1320), 85, "发射时内部图案转过85度");
        close(RitualTimeline.grandAlpha(1626), 0, "结束无残留");
        float previous = 0;
        for (float age = 0; age <= 1500; age += 0.125F) {
            float scale = RitualTimeline.grandScale(age);
            check(scale >= previous && scale <= 1, "展开不回缩不越界");
            check(scale - previous < 0.002, "展开支持连续帧间插值");
            if (age <= 1050) close(RitualTimeline.grandAlpha(age), 0, "先完成主阵并蓄能再显现巨型阵");
            if (age <= 1150) close(RitualTimeline.grandRotationDegrees(age), 0, "展开期间静止");
            if (age >= 1150 && age <= 1320) close(RitualTimeline.grandAlpha(age), 1, "8.5秒待击完整保持");
            previous = scale;
        }
        var sun = RitualGrandSeal.layers().stream().filter(layer -> layer.name().equals("十二焰日轮"))
                .findFirst().orElseThrow();
        close(sun.x(), 0, "太阳圆形必须与巨型阵总圆心同X");
        close(sun.z(), 0, "太阳圆形必须与巨型阵总圆心同Z，不能残留23格偏移");
        check(sun.rotating(), "太阳、圆环和符文带必须整层自转");
        int centerDotStrokes = 0;
        double centerX = 0, centerZ = 0;
        for (var stroke : sun.strokes()) {
            if (Math.abs(Math.hypot(stroke.a().x(), stroke.a().z()) - 1) < 0.0005
                    && Math.abs(Math.hypot(stroke.b().x(), stroke.b().z()) - 1) < 0.0005) {
                centerDotStrokes++;
                centerX += stroke.a().x();
                centerZ += stroke.a().z();
            }
        }
        check(centerDotStrokes == 12, "太阳最中间的点保留完整12段轮廓");
        close(centerX / centerDotStrokes, 0, "实际中心点轮廓X居中");
        close(centerZ / centerDotStrokes, 0, "实际中心点轮廓Z居中");
        for (float age = RitualTimeline.GRAND_START_TICK; age < RitualTimeline.TOTAL_TICKS; age += 0.25F) {
            Point pivot = RitualGrandSeal.position(sun, new Point(0, 0, 0), age);
            close(pivot.x(), 0, "展开、自转及消散中太阳中心不漂移，始终位于光柱轴线X");
            close(pivot.z(), 0, "展开、自转及消散中太阳中心不漂移，始终位于光柱轴线Z");
        }
        Point sunRay = sun.strokes().get(sun.strokes().size() - 1).a();
        Point rotatedRay = RitualGrandSeal.position(sun, sunRay, RitualTimeline.GRAND_COMPLETE_TICK + 20);
        double angle = Math.toRadians(8);
        close(rotatedRay.x(), sunRay.x() * Math.cos(angle) + sunRay.z() * Math.sin(angle), "日轮每秒反向旋转8度X");
        close(rotatedRay.z(), -sunRay.x() * Math.sin(angle) + sunRay.z() * Math.cos(angle), "日轮每秒反向旋转8度Z");
        check(Math.hypot(rotatedRay.x() - sunRay.x(), rotatedRay.z() - sunRay.z()) > 1, "焰纹确实转动而非仅中心标记");
        for (int rgb : new int[] {RitualGrandSeal.BEAM_COLOR, RitualGrandSeal.BEAM_CORE_COLOR}) {
            int red = (rgb >> 16) & 255, green = (rgb >> 8) & 255, blue = rgb & 255;
            check(blue > red && red > green + 45, "柱体和亮芯均具有可辨认的紫色而非蓝色或纯白");
        }
        int strokeCount = 0;
        check(RitualGrandSeal.layers().size() == 7, "外环、弯带、三角及四个异形内圆阵");
        for (var layer : RitualGrandSeal.layers()) {
            check(!layer.strokes().isEmpty(), "图层必须具有真实笔画");
            close(layer.alpha(1), 1, "展开末尾所有图层必须完整");
            strokeCount += layer.strokes().size();
            for (var stroke : layer.strokes()) {
                check(stroke.width() > 0, "有效线宽");
                check(Math.hypot(stroke.a().x() - stroke.b().x(), stroke.a().z() - stroke.b().z()) > 0.00001,
                        "无零长度笔画");
                for (float age : new float[] {1050, 1050.5F, 1070, 1100, 1149.99F, 1150, 1170, 1280, 1320, 1415}) {
                    for (Point point : new Point[] {stroke.a(), stroke.b()}) {
                        Point p = RitualGrandSeal.position(layer, point, age);
                        check(Float.isFinite(p.x()) && Float.isFinite(p.z()), "动画坐标有效");
                        check(Math.hypot(p.x(), p.z()) <= 200.001, "内部旋转不越出半径200格外环");
                        check(Math.abs(p.x()) + stroke.width() * 4.5 < RitualTimeline.SCENE_RADIUS
                                && Math.abs(p.z()) + stroke.width() * 4.5 < RitualTimeline.SCENE_RADIUS,
                                "裁剪包围盒包含旋转后笔画及光晕");
                        close(RitualTimeline.sceneDistanceSquared(p.x(), 100, p.z(), 80), 0,
                                "边缘观察者同步范围包含整个巨型阵");
                    }
                }
            }
            Point probe = new Point(10, 0, 0);
            Point a = RitualGrandSeal.position(layer, probe, 1150);
            Point b = RitualGrandSeal.position(layer, probe, 1170);
            Point center = RitualGrandSeal.position(layer,new Point(0,0,0),1170);
            close(Math.hypot(b.x()-center.x(), b.z()-center.z()),10,"局部旋转保持半径");
            double spin = Math.toRadians(10*layer.spin());
            close(b.x()-center.x(),10*Math.cos(spin),"自转横坐标");
            close(b.z()-center.z(),-10*Math.sin(spin),"自转纵坐标");
            close(a.x(), layer.x() + 10, "展开完成时旋转无跳变");
        }
        check(strokeCount > 2000 && strokeCount < 6500, "几何复杂度保持有界");
        if (args.length > 0) export(Path.of(args[0]));
        System.out.println("巨型阵检查通过：" + checks + " 项断言，" + strokeCount + " 条缓存笔画。");
    }

    private static void export(Path path) throws Exception {
        StringBuilder json = new StringBuilder(String.format(Locale.ROOT,
                "{\"radius\":200,\"heightOffset\":20,\"start\":%d,\"complete\":%d,\"beam\":%d,"
                        + "\"impact\":%d,\"end\":%d,\"oldEnd\":%d,\"beamRadius\":%.1f,"
                        + "\"beamColor\":%d,\"beamCoreColor\":%d,\"layers\":[",
                RitualTimeline.GRAND_START_TICK, RitualTimeline.GRAND_COMPLETE_TICK,
                RitualTimeline.BEAM_START_TICK, RitualTimeline.IMPACT_TICK, RitualTimeline.TOTAL_TICKS,
                RitualTimeline.PREVIOUS_SEALS_END_TICK, RitualTimeline.BEAM_RADIUS,
                RitualGrandSeal.BEAM_COLOR, RitualGrandSeal.BEAM_CORE_COLOR));
        boolean firstLayer = true;
        for (var layer : RitualGrandSeal.layers()) {
            if (!firstLayer) json.append(',');
            firstLayer = false;
            json.append(String.format(Locale.ROOT,
                    "{\"name\":\"%s\",\"x\":%.5f,\"z\":%.5f,\"rotating\":%b,\"appear\":%.5f,\"strokes\":[",
                    layer.name(), layer.x(), layer.z(), layer.rotating(), layer.appear()));
            boolean firstStroke = true;
            for (var stroke : layer.strokes()) {
                if (!firstStroke) json.append(',');
                firstStroke = false;
                json.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%.5f]",
                        stroke.a().x(), stroke.a().z(), stroke.b().x(), stroke.b().z(), stroke.width()));
            }
            json.append("]}");
        }
        json.append("]}");
        Files.writeString(path, json.toString());
    }
}
