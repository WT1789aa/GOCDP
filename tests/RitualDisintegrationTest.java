import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

/** 实际解离位移、轮廓起辉与符文起点的数值回归。 */
public final class RitualDisintegrationTest {
    private static int checks;
    private static void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
    private static double distance(Point a, Point b) {
        return Math.sqrt(Math.pow(a.x()-b.x(),2)+Math.pow(a.y()-b.y(),2)+Math.pow(a.z()-b.z(),2));
    }
    private static final class Capture implements RitualGrandUnfold.Sink {
        int lines, colors;
        float minY=Float.MAX_VALUE, maxY=-Float.MAX_VALUE;
        public void line(Point a, Point b, float width, float alpha, int color) {
            check(Float.isFinite(a.x()+a.y()+a.z()+b.x()+b.y()+b.z()), "起辉轮廓顶点有效");
            check(alpha>0 && alpha<=1 && width>0, "起辉亮度有效");
            minY=Math.min(minY,Math.min(a.y(),b.y())); maxY=Math.max(maxY,Math.max(a.y(),b.y()));
            for(int source=0;source<=RitualConvergence.MAIN;source++)
                if(color==RitualConvergence.color(source))colors|=1<<source;
            lines++;
        }
        public void star(Point p,float size,float alpha,int color) { throw new AssertionError("旧阵起辉不用额外星点堆叠"); }
        public void curtain(Point a,Point b,float drop,float alpha,int color) { throw new AssertionError("旧阵起辉无实心光幕"); }
    }
    public static void main(String[] args) {
        for(float radius:new float[]{4,8,12,35}) for(int a=0;a<360;a+=10) for(float r=0;r<=1;r+=0.1F) {
            float x=(float)Math.cos(Math.toRadians(a))*radius*r,z=(float)Math.sin(Math.toRadians(a))*radius*r;
            check(distance(RitualDisintegration.offset(0,x,z,radius),new Point(0,0,0))==0, "起始阵纹位置完全一致");
            check(RitualDisintegration.ink(0,x,z,radius)==1 && RitualDisintegration.ink(1,x,z,radius)==0, "首尾无跳变无残留");
            float previous=1;
            for(float p=0;p<=1;p+=0.005F) {
                float ink=RitualDisintegration.ink(p,x,z,radius);
                Point offset=RitualDisintegration.offset(p,x,z,radius),next=RitualDisintegration.offset(p+0.0001F,x,z,radius);
                check(ink<=previous+0.00001 && ink>=0, "每片只消散一次不重新点亮"); previous=ink;
                check(offset.y()>=0 && offset.y()<8 && distance(offset,next)<0.02, "向上剥离连续有界");
            }
        }
        float p=20F/170;
        int raised=0, alive=0;
        for(int a=0;a<360;a+=5) {
            float x=35*(float)Math.cos(Math.toRadians(a)),z=35*(float)Math.sin(Math.toRadians(a));
            if(RitualDisintegration.offset(p,x,z,35).y()>0.25)raised++;
            if(RitualDisintegration.ink(p,x,z,35)>0.5)alive++;
        }
        check(raised>20 && alive==72,"第一秒已有明显外缘抬升，但不会提前抹掉主体");
        check(RitualDisintegration.onset(20F/170)>0.99,"第一秒轮廓达到明显亮度");
        for(float height:new float[]{12,130,256}) for(float age:new float[]{999,1000,1000.1F,1010,1020,1039.9F,1040,1170,1400}) {
            Capture out=new Capture();
            RitualDisintegration.emitOnset(age,height,RitualSequence.sceneTop(height),out);
            if(age<=1000||age>=1040)check(out.lines==0,"起辉只播前两秒");
            else {
                check(out.lines>128 && out.colors==511,"九阵均有原色轮廓起辉，低粒子档不缺失");
                check(out.minY>0 && out.maxY<RitualSequence.sceneTop(height),"起辉在场景包围盒内");
            }
        }
        for(int source=0;source<=RitualConvergence.MAIN;source++) for(int slot=0;slot<RitualConvergence.count(source);slot++) {
            float age=RitualConvergence.birth(source,slot);
            Point from=RitualConvergence.source(source,slot,130,194);
            float y=source==RitualConvergence.MAIN?130:RitualTimeline.satelliteHeight(age,source,130,194);
            y += RitualConvergence.sourceLift(source, slot);
            check(from.y()>=y-0.0001 && from.y()<=y+8,"符文从已抬升的真实阵纹出发");
            check(distance(from,RitualConvergence.mote(age,source,slot,130,194).point())<0.0001,"剥离纹路与粒子起点衔接");
        }
        System.out.println("r51解离数值回归通过："+checks+"项断言。");
    }
}
