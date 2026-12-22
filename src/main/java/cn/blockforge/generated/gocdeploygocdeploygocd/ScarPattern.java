package cn.blockforge.generated.gocdeploygocdeploygocd;

import static java.lang.Math.*;

/** Coordinates are in original seal units except for the grain and light lattice. */
public final class ScarPattern {
    private ScarPattern(){}
    public static double grain(int x,int z,int seed){
        int h=x*0x632be5ab+z*0x85157af5+seed*0x531c242f;
        h=(h^(h>>>16))*0x7feb352d;
        h=(h^(h>>>15))*0x846ca68b;
        return ((h^(h>>>16))&0xffffff)/16777216.;
    }
    static double field(int x,int z,int seed){
        int i=x>>4,j=z>>4;
        double u=(x&15)/16.,v=(z&15)/16.;
        u=u*u*(3-2*u);v=v*v*(3-2*v);
        return (grain(i,j,seed)*(1-u)+grain(i+1,j,seed)*u)*(1-v)
            +(grain(i,j+1,seed)*(1-u)+grain(i+1,j+1,seed)*u)*v;
    }
    // Severed concentric tracks, triangular rails, and free-standing radial inscriptions.
    static boolean stroke(double x,double z,double r,double phase){
        if(r<38||r>211)return false;
        double tri=max(-z,max(.8660254*x+.5*z,-.8660254*x+.5*z));
        boolean rail=abs(tri-84)<.62||abs(tri-89)<.34;
        boolean inner=r>57&&r<66,outer=r>196&&r<211;
        if(!rail&&!inner&&!outer)return false;
        double a=atan2(z,x);
        double k=rail?4:inner?2:0;
        if(sin(11*a+phase+k)+.57*cos(23*a-k)+.32*sin(41*a+phase)<.28)return false;
        if(rail||abs(r-63)<.64||abs(r-58.4)<.32||abs(r-198)<.76||abs(r-208)<.51||abs(r-210)<.2)return true;
        if(r<=199.6||r>=206.6)return false;
        double slot=(a/(PI*2)+.5)*136;
        double u=(slot-floor(slot)-.5)*9.4,v=r-203;
        return abs(u)<.44||abs(v-abs(u)*.84+2.7)<.55||abs(v+u*.68-1.3)<.42;
    }
    static boolean lit(int x,int z,int seed){
        return ((x+seed)&3)==0 && ((z+(seed>>4))&3)==0 && grain(x,z,seed+17)>.32;
    }
}
