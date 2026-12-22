import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** 全退场边界、留白、帧率无关、低空边界与原时序。 */
public final class RitualDissolveTest {
    private static int checks;
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        check(RitualSequence.IMPACT_TICK == 3066, "仍在153.3秒触地");
        check(RitualSequence.TOTAL_TICKS == 3366, "含触地后15秒");
        check(RitualPrelude.SEED_COMPLETE == 300 && RitualPrelude.RISE_START == 400
                && RitualPrelude.LARGE_COMPLETE == 840 && RitualPrelude.UNFOLD_START == 1040,
                "前奏构建与等待保持原值");
        for (int index = 0; index < 8; index++) {
            check(RitualDissolve.previous(RitualConvergence.START, index) == 0, "预展开起点保持原阵纹");
            check(RitualDissolve.previous(RitualConvergence.START + 1, index) > 0, "从预展开即开始解离");
            check(RitualDissolve.previous(RitualTimeline.PREVIOUS_SEALS_END_TICK, index) == 1, "八阵同一交接边界清理");
            float last = 0;
            for (float age = RitualConvergence.START; age < RitualTimeline.PREVIOUS_SEALS_END_TICK + 1; age += 0.125F) {
                float p = RitualDissolve.previous(age, index);
                check(p >= last && p <= 1, "错峰退场不回弹");
                last = p;
            }
        }
        int seedRetire = 0, largeRetire = 0, layersRetire = 0;
        for (int age = 0; age < RitualSequence.PRELUDE_TICKS; age++) {
            for (RitualPrelude.Seal seal : RitualPrelude.seals(age)) {
                float p = RitualDissolve.prelude(age, seal);
                check(Float.isFinite(p) && p >= 0 && p <= 1, "所有前奏阵退场有限");
                if (age < RitualPrelude.UNFOLD_START) check(p == 0, "前奏等待阶段不提前退场");
                if (p > 0 && p < 1) {
                    if (seal.strokes() == RitualPrelude.seedStrokes()) {
                        if (seal.radius() == RitualPrelude.SEED_RADIUS) seedRetire++;
                        else largeRetire++;
                    } else layersRetire++;
                }
            }
        }
        check(seedRetire > 0 && largeRetire > 0 && layersRetire > 8, "初始阵 较大阵 八层阵全部有退场窗口");
        float last = 0;
        for (float age = 0; age < RitualTimeline.TOTAL_TICKS + 10; age += 0.125F) {
            float p = RitualDissolve.grand(age);
            check(p >= last && p <= 1, "巨型阵单次退场不重播");
            if (age <= RitualTimeline.BEAM_START_TICK - 40) check(p == 0, "巨阵展开和大部分待机不改变");
            if (age <= RitualTimeline.BEAM_START_TICK) check(RitualDissolve.ink(p, 0) == 1, "发射前日轮核心完整");
            last = p;
        }
        check(RitualDissolve.pulse(RitualDissolve.grand(RitualTimeline.BEAM_START_TICK - 5)) > 0.4F,
                "白屏前能看到巨阵收束前兆");
        check(RitualDissolve.grand(RitualTimeline.TOTAL_TICKS) == 1, "原清理刻完全退出");
        for (float radius : new float[]{3, 4, 8, 12, 26, 35, 43, 56, 200}) {
            int count = RitualDissolve.moteCount(radius);
            check(count <= 48, "任何一个阵最多48个退场槽位");
            for (int slot = 0; slot < count; slot++) {
                check(RitualDissolve.pulse(RitualDissolve.motePhase(0, slot, count)) == 0, "星点从透明开始");
                check(RitualDissolve.pulse(RitualDissolve.motePhase(1, slot, count)) == 0, "末帧星点归零");
                double angle = slot * Math.PI * 2 / count;
                Point rim = new Point((float) Math.cos(angle) * radius, 0, (float) Math.sin(angle) * radius);
                for (float p = 0; p <= 1; p += 0.01F) {
                    float phase = RitualDissolve.motePhase(p, slot, count);
                    Point mote = RitualDissolve.mote(rim, phase, radius, slot);
                    check(Float.isFinite(mote.x()) && Float.isFinite(mote.y()) && Float.isFinite(mote.z()), "轨迹无NaN");
                    check(Math.hypot(mote.x(), mote.z()) <= radius + 0.001F, "只向内收束 不扩散到裁剪边界外");
                    check(Math.hypot(mote.x(), mote.z()) >= radius * 0.899F, "保留阵心留白 不飞向中心");
                    check(mote.y() <= 0 && mote.y() >= -2.001F, "不高抛 不拖出垂直尘柱");
                    check(mote.equals(RitualDissolve.mote(rim, phase, radius, slot)), "暂停 中途加入和多帧采样结果一致");
                }
            }
        }
        for (float radial = 0; radial <= 1; radial += 0.01F) {
            check(RitualDissolve.ink(0, radial) == 1 && RitualDissolve.ink(1, radial) == 0, "阵纹边界完整且归零");
            float previous = 1;
            for (float p = 0; p <= 1; p += 0.002F) {
                float ink = RitualDissolve.ink(p, radial);
                check(ink >= 0 && ink <= previous + 0.000001F, "阵纹平滑单调消隐");
                check(ink + 0.000001F >= RitualDissolve.ink(p, 1), "外缘先退 阵心后退");
                previous = ink;
            }
        }
        System.out.println("法阵消散回归通过，共 " + checks + " 项断言。");
    }
}
