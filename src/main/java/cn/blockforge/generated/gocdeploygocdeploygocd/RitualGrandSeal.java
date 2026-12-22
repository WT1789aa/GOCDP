package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.util.ArrayList;
import java.util.List;

/** 概念图对应的紫白巨型阵：缓存矢量笔画，无贴图拉伸、无实体、无每帧重建。 */
public final class RitualGrandSeal {
    public static final int CORE_COLOR = 0xF3DCFF;
    public static final int GLOW_COLOR = 0xA348F5;
    public static final int BEAM_COLOR = RitualFinale.BEAM_COLOR;
    public static final int BEAM_CORE_COLOR = BEAM_COLOR;
    private static final double TAU = Math.PI * 2;

    public static final float INNER_RIM = 183, SUN_RADIUS = 77, HUB_RADIUS = 27;
    public static final float ORBIT = 139, SEAL_RADIUS = 39, SEAL_INNER = 31;
    static final float ARC_CENTER = 237, ARC_RADIUS = 136, HALF_BAND = 6;
    static final int ARC_STEPS = 96;
    private static final double THIRD = TAU / 3;
    // 正下方仰视（偏航 0°）时，世界 +X 对应画面左方，+Z 对应下方。
    private static final double FIRST = Math.toRadians(-14);

    public record Stroke(Point a, Point b, float width, int group) {
        public Stroke(Point a, Point b, float width) { this(a,b,width,0); }
    }

    /** 单帧变换，角度按 PoseStack 的 Y 轴正向。公转只改变印心，自转只作用于局部笔画。 */
    public record Placement(float x, float z, float degrees, float cos, float sin) {
        public float radius(float u, float v) {
            return (float)Math.hypot(x + u*cos + v*sin, z + v*cos - u*sin);
        }
        Point position(Point p, float scale) {
            return new Point((x+p.x()*cos+p.z()*sin)*scale, p.y(), (z+p.z()*cos-p.x()*sin)*scale);
        }
    }

    public record Layer(String name, int part, float x, float z, float spin, float appear,
                        List<Stroke> strokes) {
        public float alpha(float progress) {
            return RitualTimeline.clamp((progress - appear) / 0.22F);
        }
        public boolean rotating() { return spin != 0; }
        public boolean orbiting() { return x != 0 || z != 0; }

        public Placement placement(float age) {
            float base = RitualTimeline.grandRotationDegrees(age);
            float degrees = spin * base;
            double axis = Math.toRadians(degrees);
            double orbit = orbiting() ? Math.toRadians(-3 * base) : 0;
            float c = (float)Math.cos(orbit), s = (float)Math.sin(orbit);
            return new Placement(x*c+z*s, z*c-x*s, degrees, (float)Math.cos(axis), (float)Math.sin(axis));
        }
    }

    private static final class Cache {
        private static final List<Layer> LAYERS = build();
    }
    public static List<Layer> layers() { return Cache.LAYERS; }

    /** 预览、轨迹和几何测试与游戏共享当帧的公转和本地旋转。 */
    public static Point position(Layer layer, Point point, float age) {
        return layer.placement(age).position(point, RitualTimeline.grandScale(age));
    }

    private static List<Layer> build() {
        List<Layer> layers = new ArrayList<>();
        Pen outer = new Pen();
        outer.circle(RitualTimeline.GRAND_RADIUS, 256, 0.48F);
        outer.circle(INNER_RIM, 256, 0.40F);
        outer.runeRing(191.5F, 144, 3.25F, 0.20F);
        layers.add(outer.layer("外侧双环与符文带", RitualRelief.OUTER, 0, 0));

        Pen bands = new Pen();
        for (int i=0; i<3; i++) {
            bands.group = i;
            double facing = FIRST + i*THIRD;
            for (int sign : new int[]{-1,1}) {
                float radius = ARC_RADIUS + sign*HALF_BAND;
                double span = halfAngle(radius);
                Point prev = arc(facing, radius, -span);
                for (int j=1; j<=ARC_STEPS; j++) {
                    Point next = arc(facing, radius, span*(2.0*j/ARC_STEPS-1));
                    bands.line(prev,next,0.34F);
                    prev = next;
                }
            }
            double span = halfAngle(ARC_RADIUS);
            // 中线圆弧的等角步长即等弧长，字形沿切向排布，两端避开外框。
            for (int j=1; j<38; j++) {
                double a = span*(2.0*j/38-1);
                Point p = arc(facing,ARC_RADIUS,a);
                bands.rune(p.x(),p.z(),facing+a-Math.PI/2,3.5F,j*5+i,0.22F);
            }
        }
        layers.add(bands.layer("内弯符文带", RitualRelief.BANDS, 2.2F, 0.12F));

        Pen triangle = new Pen();
        triangle.polygon(180,3,1,-Math.PI/2,0.49F);
        triangle.polygon(165,3,1,-Math.PI/2,0.36F);
        for (int side=0; side<3; side++) {
            Point a = polar(172.5F, -Math.PI/2 + side*THIRD);
            Point b = polar(172.5F, -Math.PI/2 + (side+1)*THIRD);
            double direction = Math.atan2(b.z()-a.z(),b.x()-a.x());
            for (int i=2; i<39; i++) {
                float t = i/40F;
                triangle.rune(a.x()+(b.x()-a.x())*t,a.z()+(b.z()-a.z())*t,
                        direction,2.35F,i+side*7,0.19F);
            }
        }
        layers.add(triangle.layer("双线大三角", RitualRelief.TRIANGLE, -1, 0.20F));

        Pen quarter = medallion();
        quarter.line(-SEAL_INNER,0,SEAL_INNER,0,0.30F);
        quarter.line(0,-SEAL_INNER,0,SEAL_INNER,0.30F);
        quarter.rune(-13,-13,0,6.5F,1,0.38F);
        quarter.rune(13,-13,Math.PI/2,6.5F,4,0.38F);
        quarter.rune(-13,13,0,6.5F,6,0.38F);
        quarter.rune(13,13,0,6.5F,7,0.38F);
        layers.add(quarter.seal("四象符号圆阵", RitualRelief.QUARTERS, FIRST-THIRD, 1.1F, 0.34F));

        Pen star = medallion();
        star.polygon(SEAL_INNER,8,3,-Math.PI/2,0.31F);
        // 八条星尖与星谷分两圈刻字，中心保留短符记。
        for (int i=0; i<8; i++) {
            double a = i*TAU/8;
            Point p = polar(18,a), q = polar(24,a+TAU/16);
            star.rune(p.x(),p.z(),a+Math.PI/2,1.75F,i,0.20F);
            star.rune(q.x(),q.z(),a+Math.PI/2,2.1F,3*i+1,0.21F);
        }
        star.rune(0,0,0,3.4F,6,0.29F);
        layers.add(star.seal("八芒星印", RitualRelief.STAR, FIRST, -1.05F, 0.37F));

        Pen sun = new Pen();
        sun.circle(SUN_RADIUS,160,0.40F);
        sun.circle(60,144,0.36F);
        sun.runeRing(68.5F,68,3.05F,0.19F);
        sun.group = 1;
        sun.circle(HUB_RADIUS,96,0.38F);
        sun.circle(1,12,0.60F);
        for (int i=0; i<12; i++) {
            double a = -Math.PI/2 + i*TAU/12;
            sun.group = 2+i;
            for (int sign : new int[]{-1,1}) {
                double step = sign*TAU/24;
                Point joint = polar(37,a+step);
                // 内圈短尖向外，外层焰线从更高的肩部起笔，不在根部打叉。
                sun.line(polar(31,a+step),polar(42,a),0.29F);
                if (i%2==0) {
                    sun.line(joint,polar(60,a),0.37F);
                } else {
                    sun.bezier(joint,polar(45,a+step*0.39-0.09),polar(52,a+step*0.45+0.09),
                            polar(60,a+0.055),0.33F);
                }
            }
        }
        layers.add(sun.layer("十二焰日轮", RitualRelief.SUN, 0.8F, 0.46F));

        Pen triad = medallion();
        for (int i=0; i<3; i++) {
            double a = Math.PI/2 + i*THIRD;
            Point vertex = polar(SEAL_INNER,a);
            Point next = polar(SEAL_INNER,a+THIRD);
            Point mid = polar(SEAL_INNER/2,a+THIRD/2);
            triad.line(vertex,next,0.35F);
            triad.line(mid,polar(SEAL_INNER/2,a-THIRD/2),0.31F);
            Point p = polar(17,a);
            triad.rune(p.x(),p.z(),a-Math.PI/2,3.3F,2*i+1,0.27F);
        }
        triad.rune(0,0,0,3.4F,2,0.30F);
        layers.add(triad.seal("内接三角印", RitualRelief.TRIAD, FIRST-2*THIRD, 0.75F, 0.40F));
        return List.copyOf(layers);
    }

    private static Pen medallion() {
        Pen p = new Pen();
        p.circle(SEAL_RADIUS,100,0.32F);
        p.circle(SEAL_INNER,88,0.30F);
        p.runeRing((SEAL_RADIUS+SEAL_INNER)/2,36,2.05F,0.17F);
        return p;
    }

    private static Point polar(float radius, double angle) {
        return new Point((float)Math.cos(angle)*radius,0,(float)Math.sin(angle)*radius);
    }

    // 两条同心边线各自求与外框内径的交点，端点不悬空、不穿出。
    private static double halfAngle(double r) {
        return Math.acos((ARC_CENTER*ARC_CENTER+r*r-INNER_RIM*INNER_RIM)/(2*ARC_CENTER*r));
    }
    private static Point arc(double facing, float radius, double angle) {
        double x = ARC_CENTER - radius*Math.cos(angle), z = -radius*Math.sin(angle);
        return new Point((float)(x*Math.cos(facing)-z*Math.sin(facing)),0,
                (float)(x*Math.sin(facing)+z*Math.cos(facing)));
    }

    /** 八种直笔符号循环变化；符文由线段构成，400格直径下仍清晰。 */
    private static final float[][] RUNES = {
            {-0.6F, 0.8F, -0.6F, -0.8F, 0.6F, -0.8F, 0.6F, 0.8F},
            {-0.6F, 0.8F, 0.6F, -0.8F, -0.5F, -0.8F, 0.2F, 0, -0.6F, 0.8F},
            {-0.6F, -0.8F, 0.1F, -0.8F, -0.3F, 0, 0.6F, 0, -0.1F, 0.8F},
            {0, -0.8F, 0, 0.8F, -0.6F, 0.8F, 0.6F, 0.8F},
            {-0.6F, -0.8F, 0, -0.2F, 0.6F, -0.8F, 0, -0.2F, 0, 0.8F},
            {-0.6F, 0.8F, -0.6F, 0, 0.6F, 0, 0.6F, -0.8F},
            {0, -0.8F, 0, 0.8F, 0, 0, -0.6F, 0, 0.6F, 0},
            {-0.6F, -0.6F, 0.6F, -0.6F, -0.6F, 0.6F, 0.6F, 0.6F}
    };

    static final class Pen {
        int group;
        final List<Stroke> strokes = new ArrayList<>();
        void line(Point a, Point b, float width) { strokes.add(new Stroke(a, b, width, group)); }
        void line(float x0, float z0, float x1, float z1, float width) {
            line(new Point(x0, 0, z0), new Point(x1, 0, z1), width);
        }
        void circle(float radius, int count, float width) {
            for (int i = 0; i < count; i++) line(polar(radius, i * TAU / count),
                    polar(radius, (i + 1) * TAU / count), width);
        }
        void polygon(float radius, int sides, int step, double angle, float width) {
            for (int i = 0; i < sides; i++) line(polar(radius, angle + i * TAU / sides),
                    polar(radius, angle + (i + step) * TAU / sides), width);
        }
        void bezier(Point a, Point b, Point c, Point d, float width) {
            Point last = a;
            for (int i=1;i<=12;i++) {
                float t=i/12F, u=1-t;
                Point next = new Point(u*u*u*a.x()+3*u*u*t*b.x()+3*u*t*t*c.x()+t*t*t*d.x(),0,
                        u*u*u*a.z()+3*u*u*t*b.z()+3*u*t*t*c.z()+t*t*t*d.z());
                line(last,next,width);
                last=next;
            }
        }
        void runeRing(float radius, int count, float size, float width) {
            for (int i = 0; i < count; i++) {
                double angle = i * TAU / count;
                Point p = polar(radius, angle);
                rune(p.x(), p.z(), angle + Math.PI / 2, size, i * 5 + i / 8, width);
            }
        }
        void rune(float x, float z, double angle, float size, int seed, float width) {
            float[] points = RUNES[Math.floorMod(seed, RUNES.length)];
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            for (int i = 0; i < points.length - 2; i += 2) {
                float ax = points[i] * size, az = points[i + 1] * size;
                float bx = points[i + 2] * size, bz = points[i + 3] * size;
                line(x + ax * cos - az * sin, z + ax * sin + az * cos,
                        x + bx * cos - bz * sin, z + bx * sin + bz * cos, width);
            }
        }
        Layer layer(String name, int part, float spin, float appear) {
            return new Layer(name,part,0,0,spin,appear,List.copyOf(strokes));
        }
        Layer seal(String name, int part, double angle, float spin, float appear) {
            Point p = polar(ORBIT,angle);
            return new Layer(name,part,p.x(),p.z(),spin,appear,List.copyOf(strokes));
        }
    }

    private RitualGrandSeal() { }
}
