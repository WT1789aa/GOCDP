import cn.blockforge.generated.gocdeploygocdeploygocd.*;

public final class RitualFinaleTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        check(RitualSequence.GRAND_START_TICK == 2790, "巨阵139.5秒开始");
        check(RitualFinale.SHAKE_END == 3030, "151.5秒停止震荡");
        check(RitualSequence.BEAM_START_TICK - RitualFinale.SHAKE_END == 30, "停止后完整预留1.5秒");
        check(RitualSequence.IMPACT_TICK == 3066 && RitualSequence.TOTAL_TICKS == 3156, "触地和结束时间不变");
        check(RitualTimeline.BEAM_RADIUS == 10, "原半径5格再扩大5格");
        check(RitualGrandSeal.BEAM_COLOR == RitualGrandSeal.BEAM_CORE_COLOR, "柱身和核心必须同色");
        check(RitualGrandSeal.BEAM_COLOR == 0xDDADFF, "柱身及附属光效统一为高亮淡紫色");
        for (float age = 0; age < RitualSequence.TOTAL_TICKS + 100; age += 0.125F) {
            float shake = RitualFinale.shakeStrength(age);
            check(shake >= 0 && shake <= 1, "轻震包络有界");
            if (age <= RitualFinale.SHAKE_START || age >= RitualFinale.SHAKE_END)
                check(shake == 0, "震荡不越阶段边界");
            if (age >= 2810 && age <= 3010) check(shake == 1, "轻震持续到缓出前");
            check(Math.abs(RitualFinale.shakeStrength(age + 0.01F) - shake) < 0.002, "轻震平滑起止");
        }
        for (float age = RitualTimeline.BEAM_START_TICK + 0.01F; age <= RitualTimeline.IMPACT_TICK; age += 0.1F)
            check(RitualFinale.beamRadius(age) == 10, "整个下降过程维持十格半径");
        check(RitualFinale.beamRadius(RitualFinale.BEAM_END) == 0, "原收尾时刻结束柱体");
        check(RitualFinale.beamRadius(RitualTimeline.BEAM_START_TICK - 1) == 0, "不可提前发射");
        System.out.println("最终演出回归通过：原总时长、十格半径、淡紫同色、全服轻震30刻静止间隔。");
    }
}
