package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 最终演出数值；震荡使用全场年龄，柱身退场只缩径，绝不变透明。 */
public final class RitualFinale {
    public static final int SHAKE_START = RitualSequence.GRAND_START_TICK;
    public static final int SHAKE_END = RitualSequence.BEAM_START_TICK - 30;
    public static final int BEAM_END = RitualTimeline.IMPACT_TICK + 160;
    // 高亮淡紫；柱身、光晕、落点粒子共用，不改变不透明与自发光通道。
    public static final int BEAM_COLOR = 0xDDADFF;

    public static float shakeStrength(float sceneAge) {
        if (sceneAge <= SHAKE_START || sceneAge >= SHAKE_END) return 0;
        float in = RitualPrelude.smooth((sceneAge - SHAKE_START) / 16);
        float out = RitualPrelude.smooth((SHAKE_END - sceneAge) / 20);
        return in * out;
    }

    public static float beamRadius(float age) {
        if (age <= RitualTimeline.BEAM_START_TICK || age >= BEAM_END) return 0;
        return RitualTimeline.BEAM_RADIUS * RitualPrelude.smooth((BEAM_END - age) / 40);
    }
    private RitualFinale() { }
}
