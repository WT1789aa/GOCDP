package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** 旧阵的单次解离：轮廓起辉、分片抬升、向心卷曲；不影响巨阵或世界粒子。 */
public final class RitualDisintegration {
    public static final int MAIN_CELLS = 32;

    /** 外侧先解离，内侧稍后；扇区错峰防止整张阵面一起平淡地变透明。 */
    public static float phase(float progress, float x, float z, float radius) {
        float radial = RitualTimeline.clamp((float) Math.hypot(x, z) / radius);
        float sector = (float) (0.5 + 0.5 * Math.sin(Math.atan2(z, x) * 6 + radial * 4));
        float delay = (1 - radial) * 0.36F + sector * 0.10F;
        if (progress >= 1) return 1;
        float duration = Math.min(0.52F + (1 - radial) * 0.12F, 1 - delay);
        return RitualTimeline.clamp((progress - delay) / duration);
    }

    public static float ink(float progress, float x, float z, float radius) {
        return 1 - RitualDissolve.smooth(phase(progress, x, z, radius));
    }

    /** 头两秒一次明亮轮廓脉冲，不循环闪烁；起止速度为零。 */
    public static float onset(float progress) {
        return RitualDissolve.pulse(progress / (40F / (RitualConvergence.END - RitualConvergence.START)));
    }

    /** 每片刚性移动，不拉扯贴图；越靠外的碎片抬升越明显。 */
    public static Point offset(float progress, float x, float z, float radius) {
        float p = phase(progress, x, z, radius);
        float move = RitualDissolve.smooth(p / 0.72F);
        float radial = RitualTimeline.clamp((float) Math.hypot(x, z) / radius);
        float twist = 0.16F * move;
        // 先整体脱离原阵面一格，长直边的小阵也能立即读出动作，再进入错峰剥离。
        float releaseLift = RitualDissolve.smooth(progress / (18F / (RitualConvergence.END - RitualConvergence.START)));
        return new Point((-x * 0.10F - z * twist) * move,
                releaseLift + move * (2.5F + radius * 0.12F) * (0.65F + radial * 0.35F),
                (-z * 0.10F + x * twist) * move);
    }

    /** 主阵同一贴图片的四个顶点共用位移，UV保持完整，无碎片重复采样。 */
    public static Point mainPivot(Point local) {
        float cell = RitualTimeline.RADIUS * 2 / MAIN_CELLS;
        int x = Math.max(0, Math.min(MAIN_CELLS - 1, (int) Math.floor((local.x() + RitualTimeline.RADIUS) / cell)));
        int z = Math.max(0, Math.min(MAIN_CELLS - 1, (int) Math.floor((local.z() + RitualTimeline.RADIUS) / cell)));
        return new Point(-RitualTimeline.RADIUS + (x + 0.5F) * cell, 0,
                -RitualTimeline.RADIUS + (z + 0.5F) * cell);
    }

    /** 跟随当帧真实小阵轮廓，离面后抬升并向内收拢；最低粒子档也保留。 */
    public static void emitOnset(float age, float height, float ceiling, RitualGrandUnfold.Sink out) {
        float progress = RitualDissolve.previous(age, 0);
        float strength = onset(progress);
        if (strength <= 0) return;
        for (int source = 0; source <= RitualConvergence.MAIN; source++) {
            boolean main = source == RitualConvergence.MAIN;
            float radius = main ? RitualTimeline.RADIUS : RitualSatelliteStyle.radius(source);
            float scale = 1 + 0.12F * strength - 0.24F * RitualDissolve.smooth(progress / 0.24F);
            float y = (main ? height : RitualTimeline.satelliteHeight(age, source, height, ceiling))
                    + 0.12F + RitualDissolve.smooth(progress / 0.24F) * (main ? 5.0F : 3.2F);
            int segments = main ? 128 : RitualSatelliteStyle.outline(source).points().size() - 1;
            Point last = outline(age, source, 0, radius * scale, y);
            for (int step = 1; step <= segments; step++) {
                Point next = outline(age, source, step / (float) segments, radius * scale, y);
                out.line(last, next, main ? 0.20F : 0.13F, strength * 0.88F, RitualConvergence.color(source));
                last = next;
            }
        }
    }

    private static Point outline(float age, int source, float phase, float radius, float y) {
        if (source == RitualConvergence.MAIN) {
            double a = phase * Math.PI * 2;
            return new Point((float) Math.cos(a) * radius, y, (float) Math.sin(a) * radius);
        }
        Point p = RitualSatelliteStyle.rotate(RitualSatelliteStyle.outline(source).sample(phase).scale(radius), age, source);
        return new Point(RitualTimeline.satelliteX(age, source) + p.x(), y,
                RitualTimeline.satelliteZ(age, source) + p.z());
    }

    private RitualDisintegration() { }
}
