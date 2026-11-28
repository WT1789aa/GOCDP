package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle.Path;

/** 小阵局部动态均由场景年龄采样，不积累状态、不增加实体，也不提前显露未刻写轮廓。 */
public final class RitualSatelliteDynamics {
    public static final int COMETS = 3;
    public static final int ORBIT_GLYPHS = 4;
    public static final int COMPLETION_TICKS = 32;

    public static float completedAge(float age, int index) {
        return age - index * RitualTimeline.SATELLITE_STAGGER_TICKS - RitualTimeline.SATELLITE_FORM_TICKS;
    }

    public static float readyAlpha(float age, int index) {
        return RitualTimeline.clamp(completedAge(age, index) / 16);
    }

    /** 单条纹路两端柔和交接，避免叠放24个相同笔尖将阵色冲成白色。 */
    public static float etchingAlpha(float age, int index, Path path) {
        float delay = index * RitualTimeline.SATELLITE_STAGGER_TICKS;
        float start = delay + path.start() * RitualTimeline.SATELLITE_FORM_TICKS;
        float end = delay + path.end() * RitualTimeline.SATELLITE_FORM_TICKS;
        return RitualTimeline.clamp((age - start) / 4) * RitualTimeline.clamp((end - age) / 6);
    }

    public static float flowPhase(float age, int index, int slot) {
        float elapsed = Math.max(0, completedAge(age, index));
        return RitualConstruction.fraction(elapsed / (94 + index * 7.0F) + slot / (float) COMETS);
    }

    public static float echoPhase(float age, int index, int layer) {
        return RitualConstruction.fraction(Math.max(0, completedAge(age, index)) / 72 + layer * 0.5F);
    }

    /** 正弦平方保证周期回绕时亮度和亮度变化率同时归零。 */
    public static float pulseEnvelope(float phase) {
        float wave = (float) Math.sin(RitualTimeline.clamp(phase) * Math.PI);
        return wave * wave;
    }

    public static float completionPhase(float age, int index) {
        return RitualTimeline.clamp(completedAge(age, index) / COMPLETION_TICKS);
    }

    public static float completionAlpha(float age, int index) {
        float elapsed = completedAge(age, index);
        if (elapsed <= 0 || elapsed >= COMPLETION_TICKS) return 0;
        return pulseEnvelope(elapsed / COMPLETION_TICKS) * 0.55F;
    }

    /** 环绕符印沿自身轮廓反向流动，而不是给所有形状另套一个圆。 */
    public static Point orbitGlyph(float age, int index, int slot, float room) {
        float elapsed = Math.max(0, completedAge(age, index));
        float phase = RitualConstruction.fraction(-elapsed / (132 + index * 5.0F)
                + slot / (float) ORBIT_GLYPHS);
        Point point = RitualSatelliteStyle.outline(index).sample(phase)
                .scale(RitualSatelliteStyle.radius(index) * 0.91F);
        float lift = 0.24F + 0.34F * (0.5F + 0.5F * (float) Math.sin(age * 0.045 + slot + index));
        return new Point(point.x(), Math.min(Math.max(0, room), lift), point.z());
    }

    private RitualSatelliteDynamics() { }
}
