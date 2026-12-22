package cn.blockforge.generated.gocdeploygocdeploygocd.client.rest;

/** Elapsed ticks since touchdown, including partial ticks. No dependence on FPS. */
public final class Impact {
    private Impact() {}
    public enum Phase { OFF, DRAIN, TRACE, COLLAPSE, HOLD, BREAK, FRONT, FOLD, RETURN, CLOSE, RESTORE }
    public enum Mode { FULL, DIM, COMFORT }
    public static final int HOLD = 32, BREAK = 42, END = 300;
    public record View(Mode mode, double distance, double facingCos, double visibility, boolean sameLevel) {}
    public record Frame(Phase phase, double motionTick, double grey, double ink, double flash,
                        double bend, double beamRadiusScale, double halo, double restore,
                        double front, double fold, double crack) {
        public boolean frozen() { return phase == Phase.HOLD; }
    }
    private static final Frame OFF = new Frame(Phase.OFF,0,0,0,0,0,0,0,1,0,0,0);
    static double clamp(double x) { return Math.min(1, Math.max(0,x)); }
    static double smooth(double a, double b, double x) {
        double p = clamp((x-a)/(b-a));
        return p*p*(3-2*p);
    }
    public static Frame at(double t, View v) {
        if (!(t >= 0 && t < END) || !v.sameLevel) return OFF;
        Phase phase = t < 7 ? Phase.DRAIN : t < 23 ? Phase.TRACE : t < HOLD ? Phase.COLLAPSE :
                t < BREAK ? Phase.HOLD : t < 46 ? Phase.BREAK : t < 76 ? Phase.FRONT :
                t < 120 ? Phase.FOLD : t < 160 ? Phase.RETURN : t < 220 ? Phase.CLOSE : Phase.RESTORE;
        double clock = t - Math.min(BREAK-HOLD,Math.max(0,t-HOLD));
        // Freeze debris at maximum tension, then catch up before reverse flow.
        clock += 5*smooth(BREAK,76,t);
        clock -= Math.min(3,Math.max(0,t-SkyFracture.PAUSE))*(1-smooth(79,110,t));
        double exposure = 0;
        if (t >= BREAK && t < 46 && v.mode == Mode.FULL && v.distance >= 0 &&
                Double.isFinite(v.facingCos) && Double.isFinite(v.visibility)) {
            exposure = smooth(42,42.7,t)*(1-smooth(43,46,t))*smooth(.05,.9,v.facingCos)
                    *clamp(v.visibility)*(1-smooth(48,420,v.distance));
        }
        double ink = (v.mode == Mode.FULL ? (t >= HOLD ? 1 : 0) : smooth(29,HOLD,t))
                *(1-smooth(BREAK,45,t));
        if (v.mode == Mode.COMFORT) ink *= .65;
        double pull = smooth(27,HOLD,t);
        double bend = pull*pull*(1-smooth(BREAK,45,t))*(v.mode == Mode.COMFORT ? .3 : 1);
        double radius = 1-smooth(120,160,t);
        return new Frame(phase,clock,smooth(0,7,t),ink,exposure,bend,radius,
                (1-.42*smooth(0,7,t)+.37*smooth(46,90,t))*(1-ink)*smooth(0,.28,radius),smooth(220,END,t),
                smooth(46,76,t), smooth(76,120,t)*(1-smooth(160,194,t)),
                smooth(42,76,t)*(1-smooth(179,200,t)));
    }

    public enum Seal { RING, ARCS, TRIANGLE, LEFT, RIGHT, LOWER, SUN }
    /** order runs along a stroke, measured from the nearest vertex for triangles. */
    public static double opacity(double tick, Seal part, double order) {
        double start = switch(part) {
            case RING -> 200; case ARCS -> 206; case TRIANGLE -> 212;
            case LEFT -> 218; case RIGHT -> 224; case LOWER -> 230; case SUN -> 272;
        };
        start += clamp(order)*(part==Seal.SUN ? 12 : 5);
        return 1-smooth(start,start+(part==Seal.SUN ? 16 : 5),tick);
    }
}
