import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** r46：测试实际坐标而非只检查速度常量。 */
public final class RitualRuneVortexTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    private static double angle(Point p) { return Math.atan2(p.z(), p.x()); }
    private static double advance(Point a, Point b) {
        double delta = angle(b) - angle(a);
        return Math.atan2(Math.sin(delta), Math.cos(delta));
    }
    public static void main(String[] args) {
        check(RitualRuneOrbits.EARTH_START == 1040, "仍在第52秒启动");
        check(RitualRuneOrbits.RETURN_START == 1640 && RitualRuneOrbits.RETURN_END == 1720,
                "不缩短仪式或归地时段");
        for (int stride : new int[]{1, 3}) {
            int count = 0;
            for (int slot = 0; slot < RitualRuneOrbits.EARTH_RUNES; slot += stride) {
                if (RitualRuneOrbits.earth(1400, slot, 0).alpha() > 0.99F) count++;
            }
            check(count == 2 * (1080 / stride), "全部与减少粒子档的可见数量均翻倍");
        }
        for (int slot = 0; slot < RitualRuneOrbits.EARTH_RUNES; slot++) {
            double minRadius = 100, maxRadius = 0;
            for (int age = 1160; age < 1640; age += 13) {
                Point a = RitualRuneOrbits.earth(age, slot, 0).point();
                Point b = RitualRuneOrbits.earth(age + 1, slot, 0).point();
                check(Math.abs(advance(a, b) - 0.05) < 0.000002,
                        "实际稳态角速度须为0.05弧度每刻，不能反转或随机变速");
                double radius = Math.hypot(a.x(), a.z());
                minRadius = Math.min(minRadius, radius);
                maxRadius = Math.max(maxRadius, radius);
                check(radius > 18 && radius < 60 && a.y() > 0 && a.y() < 155,
                        "收束波保持阵心留白和原空间范围");
            }
            check(maxRadius - minRadius > 1.65 && maxRadius - minRadius < 3.5,
                    "真实坐标存在有界的径向拉扯，不是僵硬圆筒");
            double travel = 0;
            Point previous = RitualRuneOrbits.earth(1640, slot, 0).point();
            for (float age = 1640.5F; age < 1720; age += 0.5F) {
                Point point = RitualRuneOrbits.earth(age, slot, 0).point();
                double step = advance(previous, point);
                check(step > 0 && step < 0.19, "收尾同向连续旋降，不反转或跳圈");
                travel += step;
                previous = point;
            }
            check(travel > Math.PI * 4 - 0.01 && travel < Math.PI * 6,
                    "归地整圈从一圈增为两圈，另保留原地落点的角度校正");
        }
        System.out.println("r46旋流专项通过：" + checks + "项，双倍密度与角速度、有界收束波、同向加圈归地。");
    }
}
