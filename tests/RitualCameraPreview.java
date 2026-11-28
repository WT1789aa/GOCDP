import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** 导出真实运镜和阵纹用于离线取景校验，不模拟游戏材质。 */
public final class RitualCameraPreview {
    private static final StringBuilder OUT = new StringBuilder("{\"frames\":[");
    private static boolean comma;
    private static void line(Point a, Point b, int color) {
        if (comma) OUT.append(','); comma = true;
        OUT.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%.5f,%.5f,%d]",
                a.x(), a.y(), a.z(), b.x(), b.y(), b.z(), color));
    }
    public static void main(String[] args) throws Exception {
        boolean first = true;
        int[] ticks = args.length > 1 && args[1].equals("r45")
                ? new int[]{60, 350, 520, 900, 1100, 1500, 1660, 1870, 2055, 2210, 2450, 2830, 2895, 3036, 3060, 3100}
                : args.length > 1 && args[1].equals("r43")
                ? new int[]{60, 180, 240, 350, 520, 660, 760, 900, 1500, 1540, 1580, 1620,
                        1660, 1700, 1740, 1780, 2015, 2055, 2095, 2135, 2260, 2300, 2340, 2380}
                : args.length > 1 && args[1].equals("r42")
                ? new int[]{60, 195, 350, 520, 700, 900, 1100, 1300, 1500, 1660, 1870, 2050, 2210, 2450, 2660, 2830, 2895, 2980, 3036, 3060}
                : args.length > 1 && args[1].equals("r39")
                ? new int[]{80, 120, 160, 195, 200, 240, 280, 300, 700, 740, 770, 800, 1870, 1970, 2050, 2094, 2450, 2650, 2980, 3060}
                : args.length > 1 && args[1].equals("r38")
                ? new int[]{120, 240, 520, 740, 1120, 1310, 1500, 1660, 1870, 2050, 2210, 2450, 2650, 2880, 2980, 3060}
                : new int[]{300, 840, 1240, RitualSequence.SATELLITE_BUILD_TICKS,
                        RitualSequence.SUMMON_TICKS + 200, RitualSequence.BEAM_START_TICK - 40};
        for (int tick : ticks) {
            if (!first) OUT.append(','); first = false;
            var camera = RitualCameraPath.sample(tick, RitualOptions.AUTO_HEIGHT);
            OUT.append(String.format(Locale.ROOT, "{\"tick\":%d,\"camera\":[%.5f,%.5f,%.5f,%.5f,%.5f],\"lines\":[",
                    tick, camera.x(), camera.y(), camera.z(), camera.yaw(), camera.pitch()));
            comma = false;
            // 16格地面网格和2格高参照柱仅供离线量尺，不会添加到游戏世界。
            for (int grid = -352; grid <= 352; grid += 16) {
                line(new Point(grid, 0, -352), new Point(grid, 0, 352), 0x354745);
                line(new Point(-352, 0, grid), new Point(352, 0, grid), 0x354745);
            }
            for (int x = -32; x <= 32; x += 16) for (int z = -32; z <= 32; z += 16)
                line(new Point(x, 0, z), new Point(x, 2, z), 0x94A78E);
            if (tick < RitualSequence.PRELUDE_TICKS) {
                for (var seal : RitualPrelude.seals(tick)) {
                    if (seal.alpha() <= 0) continue;
                    for (var stroke : seal.strokes()) {
                        float p = stroke.reveal(seal.progress());
                        if (p <= 0) continue;
                        line(preludePoint(stroke.ax(), stroke.ay(), seal),
                                preludePoint(stroke.ax() + (stroke.bx() - stroke.ax()) * p,
                                        stroke.ay() + (stroke.by() - stroke.ay()) * p, seal), seal.color());
                    }
                }
            } else if (tick < RitualSequence.GRAND_COMPLETE_TICK) {
                float age = RitualSequence.originalAge(tick);
                for (int index = 0; index < 8; index++) {
                    for (var path : RitualSatelliteStyle.paths(index)) {
                        for (int i = 0; i < 48; i++) {
                            line(satellite(path.sample(i / 48F), index, age),
                                    satellite(path.sample((i + 1) / 48F), index, age), RitualSatelliteStyle.color(index));
                        }
                    }
                }
                if (tick >= RitualSequence.SUMMON_TICKS) {
                    for (int i = 0; i < 180; i++) {
                        double a = i * Math.PI / 90, b = (i + 1) * Math.PI / 90;
                        line(new Point((float) Math.cos(a) * 35, 130, (float) Math.sin(a) * 35),
                                new Point((float) Math.cos(b) * 35, 130, (float) Math.sin(b) * 35), 0x50ACFF);
                    }
                }
            }
            if (tick >= RitualSequence.GRAND_START_TICK) {
                float age = RitualSequence.originalAge(tick);
                for (var layer : RitualGrandSeal.layers()) {
                    for (var trace : RitualGrandUnfold.traces(layer)) {
                        float reveal = trace.reveal(RitualTimeline.grandProgress(age));
                        if (reveal <= 0) continue;
                        Point a = RitualGrandSeal.position(layer, trace.stroke().a(), age);
                        Point b = RitualGrandSeal.position(layer, trace.stroke().b(), age);
                        // position已包含展开缩放，预览不能再次缩放阵面。
                        line(new Point(a.x(), 150, a.z()),
                                new Point(a.x() + (b.x() - a.x()) * reveal, 150,
                                        a.z() + (b.z() - a.z()) * reveal), 0xD6A0FF);
                    }
                }
            }
            OUT.append("]}");
        }
        OUT.append("]}");
        Files.writeString(Path.of(args[0]), OUT.toString());
    }
    private static Point preludePoint(float x, float z, RitualPrelude.Seal seal) {
        double c = Math.cos(seal.rotation()), s = Math.sin(seal.rotation());
        return new Point((float) (x * c - z * s) * seal.radius(), seal.height(), (float) (x * s + z * c) * seal.radius());
    }
    private static Point satellite(Point p, int index, float age) {
        double c = Math.cos(RitualSatelliteStyle.rotation(age, index)), s = Math.sin(RitualSatelliteStyle.rotation(age, index));
        float r = RitualSatelliteStyle.radius(index);
        return new Point(RitualTimeline.satelliteX(age, index) + (float) (p.x() * c + p.z() * s) * r,
                RitualTimeline.satelliteHeight(age, index, 130, 194),
                RitualTimeline.satelliteZ(age, index) + (float) (-p.x() * s + p.z() * c) * r);
    }
}
