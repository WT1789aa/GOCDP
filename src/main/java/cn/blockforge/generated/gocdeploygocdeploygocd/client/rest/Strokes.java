package cn.blockforge.generated.gocdeploygocdeploygocd.client.rest;

import java.util.ArrayList;
import java.util.List;
import static cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.Impact.*;

/** Local block coordinates, +Y up. Bake once per impact, discard on scene exit. */
public final class Strokes {
    private Strokes() {}
    public enum Kind { MAIN, BRANCH, GLYPH, WATER, RETURN }
    public record Surface(double y, boolean water) {}
    /** Return null at unavailable columns. Never load chunks for this query. */
    public interface Terrain { Surface sample(int x,int z,double nearY); }
    public interface Lines {
        void emit(Kind kind,double x,double y,double z,double u,double v,double w,double intensity);
    }
    private record Line(Kind kind,double x,double y,double z,double u,double v,double w,double p) {}
    public static final class Ground {
        private final List<Line> lines = new ArrayList<>();
        /** First stroke follows the horizontal direction selected at scene start. */
        public Ground(Terrain map,double y,double heading) {
            if (!Double.isFinite(y) || !Double.isFinite(heading)) throw new IllegalArgumentException();
            for (int i=0;i<7;i++) {
                double a=heading+i*Math.PI*2/7;
                trace(map,0,0,y,a,64,i*.034,1,true);
            }
        }
        private void trace(Terrain map,int x,int z,double y,double a,int count,double start,double end,boolean main) {
            Surface first=map.sample(x,z,y);
            if (first==null || !(Math.abs(first.y-y)<=2)) return;
            y=first.y;
            int ox=x, oz=z;
            double scale=Math.abs(Math.cos(a))+Math.abs(Math.sin(a));
            for (int i=1;i<=count;i++) {
                double angle=a+.10*Math.sin(i*.23);
                // Select one cell face per step so a trace never cuts a diagonal corner.
                double ex=(ox+i*Math.cos(a)/scale)-x, ez=(oz+i*Math.sin(a)/scale)-z;
                boolean alongX=Math.abs(ex)>Math.abs(ez);
                int nx=x+(alongX ? (ex>0?1:-1) : 0), nz=z+(alongX ? 0 : (ez>0?1:-1));
                Surface s=map.sample(nx,nz,y);
                if (s==null || !(Math.abs(s.y-y)<=6)) break;
                double p=start+(end-start)*i/count;
                double mx=(x+nx)*.5, mz=(z+nz)*.5;
                Kind normal=main ? Kind.MAIN : Kind.BRANCH;
                lines.add(new Line(first.water?Kind.WATER:normal,x,y,z,mx,y,mz,p));
                double rise=s.y-y;
                if (rise!=0) lines.add(new Line(normal,mx,y,mz,mx,y+Math.max(-2,Math.min(2,rise)),mz,p));
                if (Math.abs(rise)>2) break;
                lines.add(new Line(s.water?Kind.WATER:normal,mx,s.y,mz,nx,s.y,nz,p));
                x=nx; z=nz; y=s.y; first=s;
                if (main && (i==14 || i==34)) {
                    if (!s.water) {
                        for (int k=0;k<4;k++) {
                            double b=angle+k*Math.PI/2;
                            lines.add(new Line(Kind.GLYPH,x+.38*Math.cos(b),y,z+.38*Math.sin(b),
                                    x-.38*Math.sin(b),y,z+.38*Math.cos(b),p+.04));
                        }
                    }
                    trace(map,x,z,y,angle+(i==14?1:-1),12,p+.06,Math.min(.99,p+.28),false);
                }
            }
        }
        public void draw(Frame f,Lines out) {
            if (f.phase()==Phase.OFF || f.phase().ordinal()>Phase.FRONT.ordinal()) return;
            double t=f.motionTick();
            for (Line l:lines) {
                double amount=smooth(7+15*l.p,8+15*l.p,t);
                double low=l.kind==Kind.MAIN ? .32 : .08;
                double alpha=amount*(1-(1-low)*smooth(23,37,t+5*l.p))
                        *(1-smooth(.87*l.p,.87*l.p+.12,f.front()));
                if (alpha<=0) continue;
                if (l.kind!=Kind.WATER) {
                    out.emit(l.kind,l.x,l.y,l.z,l.u,l.v,l.w,alpha);
                    continue;
                }
                // A pair of wavelets within the sampled water cell. Freeze with the scene.
                double spread=.06+.21*smooth(7+15*l.p,19+15*l.p,t);
                double dx=l.u-l.x, dz=l.w-l.z;
                for(int side=-1;side<=1;side+=2) {
                    double ox=side*dz*spread, oz=-side*dx*spread;
                    out.emit(Kind.WATER,l.x+ox,l.y,l.z+oz,l.u+ox,l.v,l.w+oz,alpha*.55);
                }
            }
        }
    }

    /** Four finite helices; the final tail reaches the sun before beam retirement. */
    public static void reverse(Frame f,double radius,double height,Lines out) {
        if (f.phase()!=Phase.RETURN || !(radius>0 && height>0)
                || !Double.isFinite(radius+height)) return;
        double tick=f.motionTick()+(BREAK-HOLD);
        for (int j=0;j<4;j++) {
            double head=(tick-120-j*2)/27;
            double from=clamp(head-.25), to=clamp(head);
            if (from>=to) continue;
            double x=0,y=0,z=0;
            for (int k=0;k<=24;k++) {
                double p=from+(to-from)*k/24;
                double theta=j*Math.PI*.5+12*p;
                double r=radius*f.beamRadiusScale()*(1.04+.28*(1-p));
                double u=r*Math.cos(theta),v=p*height,w=r*Math.sin(theta);
                if (k>0) out.emit(Kind.RETURN,x,y,z,u,v,w,1-clamp((head-p)*4));
                x=u; y=v; z=w;
            }
        }
    }
}
