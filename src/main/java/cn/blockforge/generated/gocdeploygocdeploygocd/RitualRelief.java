package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import static cn.blockforge.generated.gocdeploygocdeploygocd.RitualDissolve.smooth;
import static cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline.*;

/** Relative ticks from the first satellite. No camera, random numbers or per-client timers. */
public final class RitualRelief {
    private static final double TAU = Math.PI * 2;
    public static final int RIM_STEPS = 288;
    public static final int OUTER = 0, BANDS = 1, TRIANGLE = 2, QUARTERS = 3, STAR = 4, SUN = 5, TRIAD = 6;
    private final float age, spread, motion;
    public final float warp;

    public RitualRelief(float age, boolean distort) {
        this.age = age;
        spread = smooth(grandProgress(age) / 0.65F);
        motion = 1 - smooth((age - BEAM_START_TICK + 24) / 24);
        warp = distort ? grandWave(age) : 0;
    }

    // Early surge, second crest as the seal locks, then a smooth monotone decay.
    public static float wave(float elapsed, float duration, float hold, float tail) {
        float p = elapsed / duration;
        return smooth(p / 0.16F) * (0.76F + 0.24F * smooth((p - 0.72F) / 0.28F))
                * (1 - smooth((elapsed - duration - hold) / tail));
    }
    public static float grandWave(float age) {
        return wave(age - GRAND_START_TICK, GRAND_FORM_TICKS, 14, 68);
    }
    public static float mainWave(float age) {
        return wave(age - SUMMON_TICKS, MAIN_FORM_TICKS, 10, 36);
    }
    public static float smallWave(float age, int index) {
        return wave(age - index * SATELLITE_STAGGER_TICKS, SATELLITE_FORM_TICKS, 8, 36);
    }

    public float height(int layer, float x, float z) {
        float t = age - GRAND_START_TICK;
        return spread * switch (layer) {
            case BANDS -> 3.20F + motion * 0.24F * sin(t * TAU / 120);
            case TRIANGLE -> -1.65F + motion * 0.24F * sin(t * TAU / 103);
            case QUARTERS, STAR, TRIAD -> -3.55F + motion * 0.27F * sin(t * TAU / 96
                    + (layer == STAR ? 0 : layer == QUARTERS ? TAU/3 : 2*TAU/3));
            case SUN -> x==0 && z==0 ? 0 : sunRim(t);
            default -> 0;
        };
    }
    private float sunRim(float t) { return 3.55F - motion * 0.27F * sin(t * TAU / 92 + 1.9F); }
    public float strokeHeight(int layer, RitualGrandSeal.Stroke stroke) {
        if (layer != SUN) return height(layer, stroke.a().x(), stroke.a().z());
        int group = stroke.group();
        float t = age - GRAND_START_TICK;
        if (group == 0) return spread * sunRim(t);
        if (group == 1) return 0;
        return spread * (1.70F + motion * 0.23F * sin(t * TAU / 78 + (group-2)*TAU/12));
    }

    public Point shape(int layer, Point p) {
        return new Point(p.x(),height(layer,p.x(),p.z()),p.z());
    }
    public static float ripple(double a, float age) {
        return 0.56F * sin(9*a - age*0.115) + 0.29F * sin(17*a + age*0.147)
                + 0.15F * sin(31*a - age*0.191);
    }
    private static float sin(double a) { return (float)Math.sin(a); }

    public static float smallY(float age, int index, RitualSatelliteStyle.Path path) {
        if (path == RitualSatelliteStyle.outline(index)) return 0;
        float r = RitualSatelliteStyle.radius(index);
        float lift = smooth(satelliteProgress(age, index) * 2);
        return lift * r * (0.095F + 0.019F * sin(age*0.063 + index*1.7));
    }

    public interface RimSink {
        void segment(Point a, Point b, float depth, float energy, boolean notch);
    }
    /** Slotted luminous edge. Endpoints follow the outer ring, symmetric about Y=0. */
    public void rim(RimSink sink) {
        float reveal = smooth((grandProgress(age) - 0.28F) / 0.24F);
        if (reveal <= 0) return;
        Point first = shape(OUTER, new Point(199, 0, 0)), a = first;
        for (int i = 1; i <= RIM_STEPS; i++) {
            double theta = i * TAU / RIM_STEPS;
            Point b = i == RIM_STEPS ? first : shape(OUTER,
                    new Point((float)Math.cos(theta)*199, 0, (float)Math.sin(theta)*199));
            int slot = (i - 1) % 12;
            float light = 0.70F + 0.30F * sin(6*theta - age*0.075);
            if (slot != 11) sink.segment(new Point(a.x(),1.9F,a.z()), new Point(b.x(),1.9F,b.z()), 3.8F,
                    reveal * (0.62F + 0.38F * light), slot == 0 || slot == 6);
            a = b;
        }
    }
}
