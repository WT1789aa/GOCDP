import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import static cn.blockforge.generated.gocdeploygocdeploygocd.RitualRelief.*;

public final class RitualReliefTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        check(grandWave(1050)==0 && grandWave(1100)>0.7 && grandWave(1150)==1 && grandWave(1164)==1, "peak");
        check(mainWave(1000)==1 && smallWave(195,7)==1, "local clocks");
        float last=1;
        Point center = new Point(0,0,0);
        for(float age=1050;age<=1326;age+=0.25F) {
            RitualRelief f=new RitualRelief(age,true);
            if(age>=1150) {
                check(f.warp<=last && f.warp>=0, "monotone fade");
                last=f.warp;
                float separation=f.height(BANDS,80,0)-f.height(TRIAD,0,0);
                check(separation>=6.2 && separation<7.3, "compact relief");
                check(f.height(QUARTERS,0,0)<f.height(TRIANGLE,0,0), "depth order");
            }
            check(f.shape(SUN,center).equals(center), "fixed beam axis");
            check(new RitualRelief(age,false).warp==0, "fallback");
            for(int i=0;i<256;i++) {
                double a=Math.PI*i/128;
                Point p=f.shape(OUTER,new Point(200*(float)Math.cos(a),0,200*(float)Math.sin(a)));
                check(Math.hypot(p.x(),p.z())+2.17<RitualTimeline.SCENE_RADIUS, "glow clipping");
            }
        }
        int[] count={0};
        new RitualRelief(1150,true).rim((a,b,depth,energy,notch)->{
            check(depth>3 && depth<5 && energy>0 && energy<=1,"side wall");
            count[0]++;
        });
        check(count[0]==264 && last==0,"rim gaps and end");
        System.out.println("PASS: layer spacing, axis, pulse, bounds, rim and fallback");
    }
}
