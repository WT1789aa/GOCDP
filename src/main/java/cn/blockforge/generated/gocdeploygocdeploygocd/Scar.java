package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import static java.lang.Math.*;

/** All positions relative to the landing axis. The same finite sloping plane is used on both sides. */
public record Scar(UUID id, double x, double y, double z, long start,int scale) {
    public Scar(UUID id,double x,double y,double z,long start){this(id,x,y,z,start,1);}
    public Scar {
        if(scale!=1 && scale!=10 && scale!=20) throw new IllegalArgumentException("Invalid strike scale");
    }
    public int radius(){return OUTER*scale;}
    public int biomeRadius(){return scale==1?260:320*scale;}
    public int skyRadius(){return scale==1?280:380*scale;}
    public double localDistance(double dx,double dz){return distance(dx,dz)/scale;}
    public boolean central(Vec3 p){return contains(p)&&localDistance(p.x-x,p.z-z)<80;}
    public boolean inCore(Vec3 p){
        return contains(p) && localDistance(p.x-x,p.z-z)<=24;
    }
    public boolean obscures(Vec3 player,Vec3 camera){
        // A third-person camera outside cannot rescue the view of a player inside.
        return inCore(player) || inCore(camera);
    }
    public RitualCameraReturn.Frame overview() {
        return new RitualCameraReturn.Frame(x-42,y+133,z+78,-137f,48f);
    }
    public static final int OUTER=260, LOW=-48, HIGH=96;
    public double distance(double dx,double dz) {
        double r=hypot(dx,dz);
        return r<.001?0:r*(1+.032*sin(5*atan2(dz,dx)+phase())+.019*cos(9*atan2(dz,dx)));
    }
    public double phase(){ return (id.getLeastSignificantBits()&255)*.0245436926; }
    public boolean contains(Vec3 p) {
        return p.y-y>=LOW && p.y-y<=HIGH && hypot(p.x-x,p.z-z)<=radius();
    }
    public static double factor(double r) {
        double p=max(0,min(1,(80-r)/56));
        return 1-.95*p*p*(3-2*p);
    }
    public static double plane(double dy,double dz){return 124+.23*dz-.18*dy;}
    public static boolean sea(double dx,double dz){return abs(dz)<81 && abs(dx-plane(0,dz))<22+6*cos(dz*.15);}
    // Local y and left/right z at each break in the tear. Mirrored in rest.fsh.
    public record Rim(double y,double left,double right){}
    public static final java.util.List<Rim> RIM=java.util.List.of(
            new Rim(-15,-18,-18),
            new Rim(-2,-59,49),
            new Rim(12,-39,32),
            new Rim(18,-47,26),
            new Rim(29,-17,33),
            new Rim(38,-27,19),
            new Rim(53,-2,30),
            new Rim(59,-8,14),
            new Rim(78,23,23));
    public boolean protectsColumn(double px,double pz){
        return hypot(px-x,pz-z)<=biomeRadius();
    }
    // Independent tear dimensions. Preserve the legacy profile at scale one.
    public double tearWidthUnit(){return scale==1?1:(scale==10?140.:230.)/108.;}
    public double tearHeightUnit(){return scale==1?1:(scale==10?300.:480.)/93.;}
    // Keep the lower tip above the sea shelves (up to impact Y + 10).
    public double tearLift(){return scale==1?0:15*tearHeightUnit()+(scale==10?24:32);}
    public double lean(){return scale==20?.217:.18;}
    public boolean touches(AABB box,Vec3 travel) {
        double w=tearWidthUnit(),h=tearHeightUnit();
        Vec3 b=box.getCenter().subtract(x+124*scale,y+tearLift(),z).multiply(1./w,1./h,1./w);
        travel=travel.multiply(1./w,1./h,1./w);
        double hy=box.getYsize()*.5/h, hz=box.getZsize()*.5/w, pitch=lean()*h/w;
        double radius=box.getXsize()*.5/w+pitch*hy+.23*hz+.14/w;
        double[] t={0,1};
        if(!slab(t,b.x+pitch*b.y-.23*b.z,travel.x+pitch*travel.y-.23*travel.z,-radius,radius))return false;
        double start=t[0],end=t[1];
        for(int i=1;i<RIM.size();i++){
            Rim a=RIM.get(i-1),c=RIM.get(i);
            t[0]=start;t[1]=end;
            if(!slab(t,b.y,travel.y,a.y-hy,c.y+hy))continue;
            if(!slab(t,b.z,travel.z,min(a.left,c.left)-hz,max(a.right,c.right)+hz))continue;
            double low=(c.left-a.left)/(c.y-a.y),high=(c.right-a.right)/(c.y-a.y);
            if(slab(t,b.z-low*(b.y-a.y),travel.z-low*travel.y,a.left-hz-abs(low)*hy,Double.POSITIVE_INFINITY)
                && slab(t,b.z-high*(b.y-a.y),travel.z-high*travel.y,Double.NEGATIVE_INFINITY,a.right+hz+abs(high)*hy))return true;
        }
        return false;
    }
    private static boolean slab(double[] t,double p,double delta,double lo,double hi) {
        if(abs(delta)<1e-8) return p>=lo && p<=hi;
        double a=(lo-p)/delta,b=(hi-p)/delta;
        t[0]=max(t[0],min(a,b)); t[1]=min(t[1],max(a,b));
        return t[0]<=t[1];
    }
    public boolean crossesCore(Vec3 p,Vec3 end) {
        if(p.equals(end))return inCore(p);
        double[] t={0,1};
        if(!slab(t,p.y-y,end.y-p.y,LOW,HIGH)) return false;
        double a=p.x-x,b=p.z-z,u=end.x-p.x,v=end.z-p.z;
        double closest=max(t[0],min(t[1],-(a*u+b*v)/max(1e-9,u*u+v*v)));
        if(hypot(a+u*closest,b+v*closest)>26*scale) return false;
        double step=scale/max(1,hypot(u,v));
        for(int i=-15;i<=15;i++){
            double f=max(t[0],min(t[1],closest+step*i));
            if(localDistance(a+u*f,b+v*f)<=24) return true;
        }
        return false;
    }
}
