import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Bake directionally brushed pigment on a longitude/altitude chart. Run with java tests/DreamPaint.java. */
public final class DreamPaint {
    static final int W=4096,H=1152;
    static final double TAU=2*PI,S=W/TAU;
    static final Random random=new Random(71139);
    static final int[] canvas=new int[W*H];
    // longitude, latitude, radius, twist
    static final double[][] curls={{-.34,.435,.425,7.9},{.087,.72,.253,-5.55},
        {1.41,.41,.36,5.6},{2.44,.63,.39,-6.4},{-2.05,.49,.46,7.},
        {-.83,.26,.225,-4.6},{.42,.32,.444,-1.65}};
    static final double[][] stars={{-.71,.72,.058},{1.92,.55,.046}};
    static double sq(double a){return a*a;}
    static double bell(double x){return exp(-x*x);}
    static double unit(double x){return max(0,min(1,x));}
    static double wrap(double a){return a-TAU*rint(a/TAU);}
    static double rand(){return random.nextDouble();}
    static double contour(double x,double y){
        for(double[] c:curls){
            double dx=wrap(x-c[0]),dy=y-c[1],d=(dx*dx+dy*dy)/sq(c[2]);
            if(d>1)continue;
            double a=c[3]*sq(1-sqrt(d));
            x+=dx*(cos(a)-1)-dy*sin(a);
            y+=dx*sin(a)+dy*(cos(a)-1);
        }
        return y-.418-.145*sin(3*x+.85)-.064*sin(6*x+2*y)-.023*sin(11*x+5*y)
            +.008*sin(16*x-14*y)*sin(18*y+x*4);
    }
    static int rgb(double r,double g,double b){
        return ((int)(255*unit(r))<<16)|((int)(255*unit(g))<<8)|(int)(255*unit(b));
    }
    static int mix(int a,int b,double f){
        f=unit(f);
        return rgb(((a>>16)*(1-f)+(b>>16)*f)/255.,(((a>>8)&255)*(1-f)+((b>>8)&255)*f)/255.,
            ((a&255)*(1-f)+(b&255)*f)/255.);
    }
    static void daub(double u,double v,double l,double w,double angle,int paint,double strength){
        double co=cos(angle),si=sin(angle);
        int edge=(int)(abs(co)*l+abs(si)*w)+2,top=(int)(abs(si)*l+abs(co)*w)+2;
        double bend=(rand()-.5)*.95,phase=rand()*6.;
        for(int j=max(0,(int)v-top);j<=min(H-1,(int)v+top);j++){
            for(int i=(int)u-edge;i<=(int)u+edge;i++){
                double a=((i-u)*co+(j-v)*si)/l;
                if(abs(a)>1)continue;
                double b=((j-v)*co-(i-u)*si)/w+bend*a*a;
                double taper=1.+.29*a*sin(phase);
                double d=a*a+sq(b*taper)+.16*sin(13*b+phase+3*a)*abs(a);
                if(d>1)continue;
                double bristle=.78+.18*sin(12*b+a+phase)+.04*cos(33*b-4*a);
                int ix=j*W+(i&(W-1));
                canvas[ix]=mix(canvas[ix],paint,strength*min(1,(1-d)*3.8)*bristle);
            }
        }
    }
    static void brush(double u,double v,double size){
        double x=(u-W*.5)/S,y=(H-v)/S-.15;
        double k=contour(x,y);
        double slope=atan2(contour(x+.002,y)-k,contour(x,y+.002)-k);
        double angle=slope+(rand()-.5)*.3;
        double central=.63+.37*cos(x+.23);
        double tide=central*(.40*bell(k/.137)+.23*bell((k-.325)/.096)+.28*bell((k+.26)/.09));
        double ridges=.51+.21*sin(90*k+.65*sin(5*x))+.17*sin(201*k+2.)+.12*sin(375*k);
        double ribbon=bell(k/.052)+.58*bell((k-.098)/.022)+.35*bell((k+.21)/.017);
        double light=central*ribbon*(.39+.84*ridges);
        double gold=central*bell((k+.018)/.023)*(.46+.54*cos(3*x+.3))+.37*bell((k-.317)/.021);
        double grain=.68+.57*rand()+.41*sin(161*k)+.12*sin(58*k+6*x);
        double cool=.5+.5*sin(5*x-6*y+.62*sin(9*x));
        double blue=(.053+tide*(.52+ridges)*grain)*(.5+.5*cool);
        double rust=bell((k+.072)/.12)*(.5+.5*sin(x*4-1.25))*grain;
        double glow=grain*(light*.72+gold*.53);
        int color=rgb(.029+.32*blue+.24*rust+glow,
            .022+blue*(.61+.44*cool)+.082*rust+glow*.88,
            .052+blue*1.09+.105*rust+light*grain*.52+.03*gold);
        double len=size*(.61+1.42*rand()),width=size*(.068+.15*rand());
        double alpha=.49+.43*rand();
        len*=.55+.45*unit(abs(k)*11);
        for(double[] star:stars){
            double dx=wrap(x-star[0])*cos(star[1]),dy=y-star[1];
            double r=hypot(dx,dy)/star[2];
            if(r>1.82)continue;
            double a=atan2(dy,dx);
            angle=angle*.08-PI/2-a+(rand()-.5)*.28;
            double ring=r+.065*sin(3*a)+.046*sin(7*a+r)+.07*sin(star[0]*10+a);
            double lum=(.34+.84*bell(r/.64)+(.12+.075*sin(a*4+3*r))*cos((14+4*sin(star[0]*7))*ring)+.22*rand())*unit(1.9-r);
            color=mix(color,rgb(1.48*lum,lum*(.89+.24*rand()),lum*.56+.14),unit((1.77-r)*1.55));
            len=min(len,.25*star[2]*S+1);
            break;
        }
        daub(u,v,len,width,angle,color,alpha);
    }
    // Sparse raised dabs over the thin, continuous ground. Keep neighbouring colours distinct.
    static void impasto(){
        int[] ground=canvas.clone();
        for(int i=0;i<81000;i++){
            double u=rand()*W,v=rand()*H;
            int ix=(int)v*W+(int)u;
            int old=ground[ix];
            double lum=(((old>>16)&255)*.36+((old>>8)&255)*.55+(old&255)*.09)/255;
            if(rand()>lum*1.64+.045)continue;
            double x=(u-W*.5)/S,y=(H-v)/S-.15;
            double k=contour(x,y);
            double angle=atan2(contour(x+.002,y)-k,contour(x,y+.002)-k)+(rand()-.5)*.37;
            boolean star=false;
            for(double[] point:stars){
                double dx=wrap(x-point[0])*cos(y),dy=y-point[1];
                if(hypot(dx,dy)<point[2]*1.55){
                    angle=-PI/2-atan2(dy,dx)+.12;
                    star=true;
                    break;
                }
            }
            double l=(5+rand()*21)*(star?.51:1),w=.63+rand()*2.18;
            double f=rand();
            int tone=star?(f<.31?0xc7692a:0xffef93):
                f<.22?0x182038:f<.43?0xffbd5c:f<.64?0x4bcacc:f<.78?0x985b64:0xfff0c9;
            double a=.2+.49*rand();
            int ink=mix(old,tone,a*min(1,.26+lum*1.52));
            daub(u-sin(angle)*w,v+cos(angle)*w,l,w,angle,mix(old,0x070b23,.47),.69);
            daub(u,v,l,w,angle,ink,.97);
            daub(u+sin(angle)*w*.48,v-cos(angle)*w*.48,l*.83,.54,angle,mix(ink,0xffecbb,lum*.44),.77);
        }
    }
    // The left tile stores pigment. The right tile stores two radii of scattered light
    // and the opacity of a veil crossing the star. All three are baked, not framebuffer reads.
    static final int N=1024;
    static final int[] heatColors={0x210e1a,0x4d1221,0x811729,0xb82322,0xe53c1b,0xf96721,0xffa037,0xffd57c,0xffefbc};
    static int thermal(double h){
        double f=unit(h)*(heatColors.length-1);
        int i=min(heatColors.length-2,(int)f);
        return mix(heatColors[i],heatColors[i+1],f-i);
    }
    static double lattice(int i,int j){
        int h=i*31013+j*120817;
        h=(h^(h>>>16))*0x7feb352d;
        h=(h^(h>>>15))*0x846ca68b;
        return ((h^(h>>>16))&65535)/32768.-1;
    }
    static double field(double x,double y){
        int i=(int)floor(x),j=(int)floor(y);
        double a=x-i,b=y-j;
        a=a*a*(3-2*a);b=b*b*(3-2*b);
        return (1-b)*((1-a)*lattice(i,j)+a*lattice(i+1,j))
                 +b*((1-a)*lattice(i,j+1)+a*lattice(i+1,j+1));
    }
    static double flow(double x,double y){
        double a=x+.22*field(2.3*x+9,2.3*y)+.047*field(7*x,9*y+3);
        double b=y+.18*field(2*x,2.2*y+3)+.065*field(6*x,7*y);
        return .52*field(a*3+5,b*3)+.26*field(a*6,b*6+4)+.13*field(11*a,11*b);
    }
    static double temp(double x,double y,double f){
        double mu=sqrt(max(0,1-x*x-y*y));
        double hotspot=bell((x+.41)/.41)*bell((y+.46)/.32)
                    +.7*bell((x-.67)/.36)*bell((y-.27)/.43);
        double ash=bell((x-.43)/.4)*bell((y+.38)/.28)+.76*bell((x+.37)/.38)*bell((y-.42)/.25);
        double fine=field(28*x+f*3,28*y-f*4);
        double seam=bell((f+.03+.035*fine)/.048);
        return .29+.19*mu+.28*hotspot-.21*ash+.36*f+.09*fine+.17*seam-.066*y;
    }
    // Curved strokes that follow a local isotherm. No global rotation or centre singularity.
    static void photosphere(){
        for(int j=214;j<810;j++)for(int i=214;i<810;i++){
            double x=(i-512.)/288,y=(j-512.)/288;
            if(x*x+y*y<=1)canvas[j*W+i]=thermal(temp(x,y,flow(x,y)));
        }
        for(int layer=0;layer<3;layer++){
            int count=layer==0?4300:layer==1?7800:5200;
            for(int i=0;i<count;i++){
                double x=2*rand()-1,y=2*rand()-1,r=hypot(x,y);
                if(r>.996)continue;
                double f=flow(x,y),k=temp(x,y,f);
                double angle=atan2(flow(x+.012,y)-f,f-flow(x,y+.012))+.31*(rand()-.5);
                double l=(layer==0?22:layer==1?12:6)*(.46+rand());
                double w=l*(.085+.20*rand());
                double u=512+288*x,v=512+288*y;
                l=min(l,3+(1-r)*240);
                int tone=thermal(k+.23*(rand()-.5));
                daub(u,v,l,w,angle,tone,.74);
                if(layer>0)daub(u+sin(angle)*w*.68,v-cos(angle)*w*.68,l*.84,w*.25,angle,
                    thermal(k+.08+.21*rand()),.68);
            }
        }
    }
    // A few asymmetric, open plumes, pulled sideways by the wind.
    static void plasma(double angle,double height,double sweep,double seed){
        for(int i=0;i<32;i++){
            double offset=(rand()-.5)*.17,reach=height*(.58+.58*rand()),phase=rand()*6;
            double thickness=rand()*1.6+.47;
            for(int j=0;j<85;j++){
                double t=j/84.;
                double a=angle+offset*(1.+.5*t)+sweep*t+.025*sin(10*t+phase)*t;
                double h=reach*sin(t*2.8)+.064*sin(7*t+seed)*t+.031*sin(13*t+phase)*t;
                double r=.96+h;
                double direction=a+atan2(sweep*r,2.8*reach*cos(2.8*t));
                double heat=.86-.51*t+.16*sin(phase+13*t);
                daub(512+288*r*cos(a),512+288*r*sin(a),2+6*rand(),thickness*(1-.71*t),
                     direction,thermal(heat),.21*(1-t*t));
            }
        }
    }
    static void corona(){
        for(int i=0;i<14700;i++){
            double a=TAU*rand(),wind=.5+.27*sin(7*a+.1)+.19*sin(15*a+2)+.12*sin(29*a);
            double h=pow(rand(),3.6)*(.036+.235*wind);
            double r=.99+h+.007*sin(21*a)+.005*sin(57*a);
            double heat=.48+.49*wind+.21*(rand()-.5)-h*2.7;
            daub(512+288*r*cos(a),512+288*r*sin(a),1.1+rand()*6,.58+rand()*1.8,
                a+.55+.42*sin(15*a)+.42*rand(),thermal(heat),(.11+.72*wind)*exp(-12*h));
        }
        plasma(4.28,.28,-.83,1.7);
        plasma(4.09,.20,-.66,3.4);
        plasma(.23,.14,.48,4.2);
        plasma(2.28,.19,-.54,2.);
        plasma(5.02,.095,.71,5.);
    }
    static float[] scatter(float[] source,int radius){
        float[] tmp=new float[N*N],dst=new float[N*N];
        for(int pass=0;pass<6;pass++){
            int stride=pass%2==0?1:N;
            float[] target=pass%2==0?tmp:dst;
            for(int row=0;row<N;row++){
                int off=row*(stride==1?N:1);
                double total=0;
                for(int i=-radius;i<N;i++){
                    if(i+radius<N)total+=source[off+(i+radius)*stride];
                    if(i>radius)total-=source[off+(i-1-radius)*stride];
                    if(i>=0)target[off+i*stride]=(float)(total/(2*radius+1));
                }
            }
            source=target;
        }
        return dst;
    }
    static void ornaments() throws Exception{
        java.util.Arrays.fill(canvas,0);
        photosphere();
        corona();
        float[] power=new float[N*N];
        for(int j=0;j<N;j++)for(int i=0;i<N;i++){
            int px=canvas[j*W+i];
            power[j*N+i]=(float)(.23*(px>>16)/255.+.77*sq(((px>>8)&255)/192.));
        }
        float[] near=scatter(power,10),far=scatter(power,61);
        for(int j=0;j<N;j++)for(int i=0;i<N;i++){
            double x=(i-512.)/288,y=(j-512.)/288;
            double d=y-.67+.23*x+.12*field(x*2.4,3)+.036*field(10*x,1.);
            double w=.097+.072*field(3*x,1.);
            double gaps=unit(.6+.76*field(x*3+2,9*d)+.24*field(22*x,55*d));
            double dust=bell(d/w)*gaps+.52*bell((d-.143)/.032)*unit(.28+field(5*x,4.));
            canvas[j*W+N+i]=rgb(near[j*N+i],far[j*N+i],dust);
        }
        var panel=new BufferedImage(2048,1024,BufferedImage.TYPE_INT_RGB);
        panel.setRGB(0,0,2048,1024,canvas,0,W);
        ImageIO.write(panel,"png",Path.of("src/main/resources/assets/gocdeploy_gocdeploy_gocd/textures/effect/ornaments.png").toFile());
    }
    public static void main(String[] args)throws Exception{
        java.util.Arrays.fill(canvas,0x0b0c18);
        for(double size:new double[]{31,14,7,3.6}){
            int n=(int)(W*H*(size>10?6:size>5?2:.6)/(size*size));
            for(int i=0;i<n;i++)brush(rand()*W,rand()*H,size);
        }
        for(double[] star:stars){
            double u=W*.5+S*star[0],v=H-S*(star[1]+.15);
            for(int i=0;i<23;i++){
                double s=S*star[2]*.12;
                daub(u+(rand()-.5)*s*2,v+(rand()-.5)*s*2,s,s*.45,rand()*PI,0xffefae,.8);
            }
        }
        impasto();
        var image=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        image.setRGB(0,0,W,H,canvas,0,W);
        ImageIO.write(image,"png",Path.of("src/main/resources/assets/gocdeploy_gocdeploy_gocd/textures/effect/dream.png").toFile());
        ornaments();
    }
}

