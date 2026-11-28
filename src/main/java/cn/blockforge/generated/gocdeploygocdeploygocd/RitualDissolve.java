package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** 单次退场的纯数值采样；固定槽位、不重播、不留下世界空间拖尾。 */
public final class RitualDissolve {
    public static float progress(float age, float start, float end) {
        return RitualTimeline.clamp((age - start) / (end - start));
    }

    public static float smooth(float p) {
        p = RitualTimeline.clamp(p);
        return p * p * (3 - 2 * p);
    }

    public static float pulse(float p) {
        if (p <= 0 || p >= 1) return 0;
        float wave = (float) Math.sin(p * Math.PI);
        return wave * wave;
    }

    /** 外缘先消退，阵心最后熄灭；起点保持原纹路，终点完全归零。 */
    public static float ink(float p, float radial) {
        float delay = (1 - RitualTimeline.clamp(radial)) * 0.32F;
        return 1 - smooth((p - delay) / (1 - delay));
    }

    public static float previous(float age, int index) {
        // 八阵与主阵从巨阵预展开第一刻开始解离，仍在原清理刻完全归零。
        return progress(age, RitualConvergence.START, RitualTimeline.PREVIOUS_SEALS_END_TICK);
    }

    /** 发射前收束外缘，核心仍清晰；白屏和打击时间保持不变，余光在原清理刻前熄灭。 */
    public static float grand(float age) {
        if (age < RitualTimeline.BEAM_START_TICK) {
            return 0.32F * smooth(progress(age, RitualTimeline.BEAM_START_TICK - 40,
                    RitualTimeline.BEAM_START_TICK));
        }
        return 0.32F + 0.68F * smooth(progress(age, RitualTimeline.BEAM_START_TICK, RitualTimeline.TOTAL_TICKS));
    }

    public static float prelude(float age, RitualPrelude.Seal seal) {
        if (seal.strokes() == RitualPrelude.seedStrokes()) {
            return progress(age, RitualPrelude.UNFOLD_START,
                    seal.radius() == RitualPrelude.SEED_RADIUS ? RitualPrelude.UNFOLD_START + 16
                            : RitualPrelude.UNFOLD_COMPLETE);
        }
        return progress(age, RitualPrelude.SEALS_FADE_START + seal.height() / 132 * 8,
                RitualPrelude.SEALS_END);
    }

    public static int moteCount(float radius) {
        return radius >= 100 ? 48 : radius >= 25 ? 24 : 12;
    }

    /** 每槽只发光一次，分组错峰淡入淡出，不随机扩散成雾。 */
    public static float motePhase(float progress, int slot, int count) {
        float delay = (slot % 4) * 0.075F + (slot / (float) count) * 0.10F;
        return RitualTimeline.clamp((progress - delay) / (1 - delay));
    }

    public static Point mote(Point rim, float phase, float radius, int slot) {
        float q = smooth(phase);
        float shrink = 1 - 0.10F * q;
        float tangent = (slot % 2 == 0 ? 1 : -1) * Math.min(0.65F, radius * 0.025F) * q;
        float length = Math.max(0.001F, (float) Math.hypot(rim.x(), rim.z()));
        return new Point(rim.x() * shrink - rim.z() / length * tangent,
                -q * Math.min(2.0F, radius * 0.08F),
                rim.z() * shrink + rim.x() / length * tangent);
    }

    private RitualDissolve() { }
}
