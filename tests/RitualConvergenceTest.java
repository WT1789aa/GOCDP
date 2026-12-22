import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** 实际轨迹与中心几何的无窗口回归，不替代游戏内观感测试。 */
public final class RitualConvergenceTest {
    private static int checks;
    private static void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
    private static double distance(Point a, Point b) {
        return Math.sqrt(Math.pow(a.x()-b.x(),2)+Math.pow(a.y()-b.y(),2)+Math.pow(a.z()-b.z(),2));
    }
    private static final class Capture implements RitualGrandUnfold.Sink {
        int lines, stars;
        final float top;
        Capture(float height) { top = RitualTimeline.grandHeight(height); }
        private void point(Point p, float alpha) {
            check(Float.isFinite(p.x()+p.y()+p.z()+alpha), "中心顶点无非法数值");
            check(alpha >= 0 && alpha <= 1, "中心透明度有效");
            check(Math.hypot(p.x(),p.z()) < 48 && Math.abs(p.y()-top) < 15, "中心光效为局部立体几何，不形成落地柱");
        }
        public void line(Point a, Point b, float width, float alpha, int color) { point(a,alpha); point(b,alpha); lines++; }
        public void curtain(Point a, Point b, float drop, float alpha, int color) { throw new AssertionError("中心不能生成实心光幕"); }
        public void star(Point p, float size, float alpha, int color) { point(p,alpha); stars++; }
    }
    public static void main(String[] args) {
        check(RitualConvergence.START == 1000 && RitualConvergence.END == 1170, "从预展开开始，原退场刻结束");
        check(RitualSequence.IMPACT_TICK == 3066 && RitualSequence.TOTAL_TICKS == 3366, "原触地时刻与新总时长");
        int total = 0;
        for (float height : new float[]{12,110,130,256}) {
            float ceiling = RitualSequence.sceneTop(height);
            Point target = new Point(0,RitualTimeline.grandHeight(height),0);
            for (int source=0;source<=RitualConvergence.MAIN;source++) {
                if (height == 130) total += RitualConvergence.count(source);
                for(int slot=0;slot<RitualConvergence.count(source);slot++) {
                    float birth=RitualConvergence.birth(source,slot), duration=RitualConvergence.duration(source,slot);
                    check(birth>=1000 && birth+duration<=1170.001, "所有符文生命窗在原交接期内");
                    Point origin=RitualConvergence.source(source,slot,height,ceiling);
                    var first=RitualConvergence.mote(birth,source,slot,height,ceiling);
                    var last=RitualConvergence.mote(birth+duration,source,slot,height,ceiling);
                    check(distance(first.point(),origin)<0.0001 && first.alpha()==0, "贴阵出生且透明起步");
                    check(distance(last.point(),target)<0.0002 && last.alpha()<0.00001, "准确汇入展开中心，无末帧残留");
                    if(source<RitualConvergence.MAIN) {
                        check(Math.hypot(origin.x()-RitualTimeline.satelliteX(birth,source),
                                origin.z()-RitualTimeline.satelliteZ(birth,source))<=RitualSatelliteStyle.radius(source)+0.01,
                                "出生点属于真实小阵局部纹路");
                    }
                    double previousRadius=Double.MAX_VALUE;
                    for(float p=0;p<1;p+=0.025F) {
                        float age=birth+p*duration;
                        var mote=RitualConvergence.mote(age,source,slot,height,ceiling);
                        var next=RitualConvergence.mote(age+0.01F,source,slot,height,ceiling);
                        check(mote.equals(RitualConvergence.mote(age,source,slot,height,ceiling)), "中途加入和暂停为同一确定性采样");
                        double radius=Math.hypot(mote.point().x(),mote.point().z());
                        check(radius<=previousRadius+0.0001, "水平持续汇入，不向外弹出"); previousRadius=radius;
                        check(mote.point().y()>0 && mote.point().y()<ceiling, "高度在场景范围内，不依赖维度顶部");
                        check(distance(mote.point(),next.point())<0.12, "逐帧轨迹连续");
                        check(mote.color()==RitualConvergence.color(source), "保持每个原阵的颜色");
                        check(mote.alpha()>=0 && mote.alpha()<=1, "粒子强度有效");
                    }
                }
            }
            for(int quality=0;quality<=3;quality++) for(float age:new float[]{999,1000,1001,1025,1050,1090,1140,1169.9F,1170,1300}) {
                Capture out=new Capture(height);
                RitualConvergence.emitCenter(age,height,quality,out);
                if(age<=1000 || age>=1170) check(out.lines==0 && out.stars==0,"中心严格启停");
                else check(out.lines>0 && out.stars>0,"所有档位保留关键中心光效");
            }
        }
        check(total==1280,"旧阵汇聚固定1280个槽位，不无限生成");
        for(int age=1001;age<1170;age++) for(int source=0;source<=RitualConvergence.MAIN;source++) {
            int visible=0;
            for(int slot=0;slot<RitualConvergence.count(source);slot++)
                if(RitualConvergence.mote(age,source,slot,130,194).alpha()>0)visible++;
            check(visible>0,"每个阵的符文流一直持续到原消散边界");
        }
        System.out.println("r50彩色符文汇聚与中心光效通过："+checks+"项断言。");
    }
}
