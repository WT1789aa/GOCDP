package cn.blockforge.generated.gocdeploygocdeploygocd.client.rest;

import java.util.ArrayList;
import java.util.List;

/** Time-addressable flecks. Sample the same fault field as rest.fsh once, not per frame. */
public final class Embers {
    private static float fract(float f) { return f-(float)Math.floor(f); }
    // Matches rest.fsh. Work in polar coordinates so sparks track the actual splits.
    private static double seed(int n) {
        return ((n*37L+17)*(n*13L+71)%257)/257.;
    }
    private static double jag(double u) {
        int i=(int)Math.floor(u);
        return seed(i)+(u-i)*(seed(i+1)-seed(i))-.5;
    }
    private static double fracture(double r,int id) {
        double u=r+id*29;
        return .32*(seed(id)-.5)*r+Math.min(1,r*.1)*
                (4.6*jag(.17*u)+1.35*jag(.61*u)+.47*jag(1.85*u)+.16*jag(4.6*u));
    }
    private record Site(double x,double z,double radius) {}
    private record Spark(Site site,double y,boolean water) {}
    private static final List<Site> SITES=sites();
    private static List<Site> sites() {
        List<Site> result=new ArrayList<>();
        for(int i=0;i<156;i++){
            int id=i%13;
            double r=11+(23+32*seed(id+46))*fract(i*.414214f);
            double a=id*Math.PI*2/13+fracture(r,id)/r;
            result.add(new Site(r*Math.cos(a),r*Math.sin(a),r));
        }
        return List.copyOf(result);
    }
    private final List<Spark> sparks=new ArrayList<>();
    public Embers(Strokes.Terrain terrain) {
        for(Site site:SITES) {
            var s=terrain.sample((int)Math.round(site.x),(int)Math.round(site.z),0);
            if(s!=null && Math.abs(s.y())<=9) sparks.add(new Spark(site,s.y(),s.water()));
        }
    }
    public interface Sink {
        void emit(float x,float y,float z,float size,float tail,float alpha,boolean water);
    }
    public void draw(Impact.Frame frame,int stride,float height,Sink sink) {
        double t=frame.motionTick();
        if(t<7 || t>=155 || frame.frozen() || stride<1) return;
        for(int i=0;i<sparks.size();i+=stride) {
            Spark spark=sparks.get(i);
            Site site=spark.site;
            for(int wave=0;wave<2;wave++) {
                double start=wave==0?7+site.radius/4.3:41+site.radius*.16;
                int seed=2*i+wave;
                double p=(t-start-fract(seed*.713f)*4)/(wave==0?19+i%17:46+i%54);
                if(p<=0 || p>=1) continue;
                double drift=p*(wave==0?2:6);
                double radius=wave==0?1-.16*p:1+.19*p-.74*p*p;
                double rise=wave==0?4+i%14:Math.min(height*.94,23+i*37%132);
                double envelope=Impact.smooth(0,.1,p)*(1-Impact.smooth(.54,1,p))*(1-frame.ink());
                if(envelope<.001) continue;
                double size=(.055+.104*fract(seed*.731f))*(wave==0?1:1.32);
                double tail=seed%4==0?size*2.2:(.48+.36*(i%5))*(wave==0?1:2.15);
                sink.emit((float)(site.x*radius+drift*Math.sin(seed+4*p)),
                        (float)(spark.y+.24+rise*p*(1.55-.55*p)),
                        (float)(site.z*radius+drift*Math.cos(seed+4*p)),
                        (float)size,(float)tail,(float)envelope,spark.water);
            }
        }
    }
}
