import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualOptions;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualPrelude;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualRuneOrbits;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSequence;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;

/** 场景高度独立于建造上限的数值回归；不模拟游戏世界或执行部署。 */
public final class RitualUnboundedHeightTest {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static void near(float actual, float expected, String message) {
        require(Float.isFinite(actual) && Math.abs(actual - expected) < 0.0001F,
                message + "：" + actual + " / " + expected);
    }
    private static void point(Point actual, Point expected, float ceiling, String message) {
        near(actual.x(), expected.x(), message + " X");
        near(actual.y(), expected.y(), message + " Y");
        near(actual.z(), expected.z(), message + " Z");
        require(actual.y() >= 0 && actual.y() < ceiling, message + "超出场景包围盒");
    }
    public static void main(String[] args) {
        near(RitualOptions.height(true, 0, RitualOptions.DEFAULT), 130, "自动高度保持130格");
        for (float height : new float[]{110, 110.5F, 130, 200.25F, 256}) {
            near(RitualOptions.height(false, height, RitualOptions.DEFAULT), height, "自选高度不变");
            float ceiling = RitualSequence.sceneTop(height);
            require(Float.isFinite(ceiling) && ceiling >= height + 64, "场景上界须为有限相对高度");
            // 用极宽松的有限上界作参照，证明正常场景上界不压低任何旧轨迹。
            float roomy = height + 10000;
            for (float age = 0; age < RitualTimeline.PREVIOUS_SEALS_END_TICK; age += 13) {
                for (int i = 0; i < RitualTimeline.SATELLITE_COUNT; i++) {
                    float satellite = RitualTimeline.satelliteHeight(age, i, height, ceiling);
                    near(satellite, RitualTimeline.satelliteHeight(age, i, height, roomy), "小阵落差不压缩");
                    require(satellite > 0 && satellite + 12 < ceiling, "小阵及连线须在场景范围内");
                    for (int slot = 0; slot < RitualRuneOrbits.SATELLITE_RUNES; slot++) {
                        point(RitualRuneOrbits.satellite(age, i, slot, satellite, ceiling).point(),
                                RitualRuneOrbits.satellite(age, i, slot, satellite, roomy).point(),
                                ceiling, "环绕符文不裁顶");
                    }
                    for (int step = 0; step <= 20; step++) {
                        float phase = step / 20F;
                        near(RitualTimeline.linkHeight(phase, satellite, height, ceiling),
                                RitualTimeline.linkHeight(phase, satellite, height, roomy), "注能光带保留拱高");
                        point(RitualConstruction.satelliteRune(age, i, 0, phase, height, ceiling),
                                RitualConstruction.satelliteRune(age, i, 0, phase, height, roomy),
                                ceiling, "飞行符文保留抬升");
                        point(RitualConstruction.channelSpiral(age, i, phase, height, ceiling),
                                RitualConstruction.channelSpiral(age, i, phase, height, roomy),
                                ceiling, "中心螺旋不压平");
                        for (int layer = 0; layer < 3; layer++) {
                            point(RitualConstruction.channelOrbit(age, layer, phase, height, ceiling),
                                    RitualConstruction.channelOrbit(age, layer, phase, height, roomy),
                                    ceiling, "立体光环不压平");
                        }
                    }
                }
            }
            for (int slot = 0; slot < RitualTimeline.SATELLITE_COUNT; slot++) {
                point(RitualPrelude.destination(slot, height, ceiling),
                        RitualPrelude.destination(slot, height, roomy), ceiling, "前奏交接目标不压低");
            }
            // 模拟主世界、下界及自定义维度附近的落点高度；只验证几何与同步范围。
            for (float top : new float[]{128, 256, 320, 1024}) {
                float origin = top - 20;
                float mainY = origin + height;
                float grandY = origin + RitualTimeline.grandHeight(height);
                require(mainY > top && grandY > top, "阵面应允许越过维度顶部");
                near(grandY - mainY, 20, "越顶后巨阵仍高于主阵20格");
                require(origin + ceiling > grandY, "客户端场景包围盒覆盖越顶巨阵");
                require(RitualSequence.sceneDistanceSquared(0, grandY - origin, 0, height) == 0,
                        "高空观众不应被服务端同步范围误剔除");
            }
        }
        // 旧规则在顶部附近会将上层小阵压至主阵；新上界必须确实恢复落差。
        float oldUpper = RitualTimeline.satelliteHeight(0, 3, 130, 19.75F);
        float newUpper = RitualTimeline.satelliteHeight(0, 3, 130, RitualSequence.sceneTop(130));
        near(oldUpper, 130, "旧规则对照");
        require(newUpper > 160, "必须恢复上层小阵的实际高度差");
        System.out.println("r49数值回归通过：自动及自选高度、八阵落差、前奏交接、环绕与飞行符文、注能光带与立体光环、越顶巨阵包围盒与同步距离。");
    }
}
