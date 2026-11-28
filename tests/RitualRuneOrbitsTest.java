import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

public final class RitualRuneOrbitsTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    private static double distance(Point a, Point b) {
        return Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2) + Math.pow(a.z() - b.z(), 2));
    }
    public static void main(String[] args) {
        check(RitualRuneOrbits.RETURN_END < RitualSequence.PRELUDE_TICKS, "归地不能延长前奏或污染后续八阵");
        check(RitualRuneOrbits.EARTH_RUNES == 1080 * 2, "黑符文数量为r45的两倍");
        check(RitualRuneOrbits.EARTH_RUNES % RitualRuneOrbits.EARTH_LANES == 0, "九条螺旋各层均匀分布");
        check(RitualRuneOrbits.EARTH_ANGULAR_SPEED == 0.025 * 2, "稳态角速度为r45的两倍");
        check(RitualRuneOrbits.EARTH_CORE_WIDTH == 0.16F, "去白边不改黑笔画宽度");
        double lower = 0, upper = 0;
        for (int slot = 0; slot < RitualRuneOrbits.EARTH_RUNES; slot++) {
            var r = RitualRuneOrbits.earth(1500, slot, 0);
            double radius = Math.hypot(r.point().x(), r.point().z());
            check(r.size() >= 0.3825F && r.size() <= 0.63F, "黑符文缩至r38的75%，保持大小层次");
            check(radius > 18 && radius < 60 && r.point().y() < 155, "旋流扩展但不超出包围盒");
            if (slot < 90) lower += radius / 90;
            if (slot >= RitualRuneOrbits.EARTH_RUNES - 90) upper += radius / 90;
        }
        check(upper > lower * 2.2 && upper > 50, "龙卷风上宽下窄，顶部半径明显大于旧24格");
        for (int slot = 0; slot < RitualRuneOrbits.EARTH_RUNES; slot++) {
            for (float ground : new float[]{-128, -8, 0, 10}) {
                check(RitualRuneOrbits.earth(1039, slot, ground).alpha() == 0, "展开前不出现黑符文");
                check(RitualRuneOrbits.earth(1720, slot, ground).alpha() == 0, "归地结束无残留");
                var hold = RitualRuneOrbits.earth(1500, slot, ground);
                check(hold.alpha() > 0.99, "环绕期间黑色字形清晰完整");
                check(Math.hypot(hold.point().x(), hold.point().z()) >= 14, "围绕外围，不遮中央纹路");
                Point last = RitualRuneOrbits.earth(1719.99F, slot, ground).point();
                Point anchor = RitualRuneOrbits.earthAnchor(slot);
                check(Math.hypot(last.x() - anchor.x(), last.z() - anchor.z()) < 0.002, "归还原出生地");
                check(last.y() < ground - 0.5, "没入地面而非悬空消失");
                float oldY = RitualRuneOrbits.earth(1640, slot, ground).point().y();
                for (float age = 1640; age < 1720; age += 0.5F) {
                    var rune = RitualRuneOrbits.earth(age, slot, ground);
                    check(rune.point().y() <= oldY + 0.0001, "归地过程中高度单调下降");
                    oldY = rune.point().y();
                }
                for (float age = 1040; age < 1720; age += 2) {
                    var a = RitualRuneOrbits.earth(age, slot, ground);
                    var b = RitualRuneOrbits.earth(age + 0.01F, slot, ground);
                    check(Float.isFinite(a.point().y()) && a.alpha() >= 0 && a.alpha() <= 1, "轨迹有限且透明度有效");
                    if (a.alpha() > 0.01 && b.alpha() > 0.01) {
                        // 速度翻倍后位移上限同步翻倍；另验半步收敛，不能靠放宽上限掩盖跳点。
                        double step = distance(a.point(), b.point());
                        check(step < 0.15 * RitualRuneOrbits.EARTH_SPEED, "双倍速度下分帧位移有界：slot=" + slot
                                + "，ground=" + ground + "，age=" + age + "，位移=" + step);
                        var half = RitualRuneOrbits.earth(age + 0.005F, slot, ground);
                        check(Math.abs(distance(a.point(), half.point()) * 2 - step) < 0.002,
                                "缩短分帧间隔时位移线性收敛，无隐藏跳点");
                    }
                }
            }
        }
        for (int index = 0; index < 8; index++) {
            for (int slot = 0; slot < RitualRuneOrbits.SATELLITE_RUNES; slot++) {
                check(RitualRuneOrbits.satellite(0, index, slot, 12, 80).alpha() == 0, "小阵未展开不提前环绕");
                check(RitualRuneOrbits.satellite(1170, index, slot, 12, 80).alpha() == 0, "随小阵消散结束");
                for (float age = 200; age < 1150; age += 11) {
                    var rune = RitualRuneOrbits.satellite(age, index, slot, 12, 80);
                    float x = rune.point().x() - RitualTimeline.satelliteX(age, index);
                    float z = rune.point().z() - RitualTimeline.satelliteZ(age, index);
                    double radius = Math.hypot(x, z);
                    check(radius > RitualSatelliteStyle.radius(index) + 0.85, "符文始终处在小阵外沿");
                    check(radius < RitualSatelliteStyle.radius(index) + 1.65, "符文跟随当帧小阵，不遗留旧位置");
                }
            }
        }
        System.out.println("符文轨迹回归通过：" + checks + "项，固定预算、连续升起、外包旋流、原地归土与小阵跟随。");
    }
}
