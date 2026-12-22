import static java.lang.Math.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/** Offline galactic longitude/latitude LUT. R gas, G stellar bulge through dust, B resolved star clusters.
 * Run from the mod root with java tests/StarAtlas.java. No image generation at game startup. */
public final class StarAtlas {
    static final int W=3072,H=896;
    static final int[] pixels=new int[W*H];
    static double value(int x,int y,int seed){
        int h=x*0x7feb352d+y*0x846ca68b+seed*0x632be5ab;
        h=(h^(h>>>16))*0x7feb352d;
        h=(h^(h>>>15))*0x846ca68b;
        return ((h^(h>>>16))&0xffff)/32768.-1;
    }
    static double ease(double v){return v*v*v*(v*(v*6-15)+10);}
    static double noise(double x,double y,int period,int seed){
        int i=(int)floor(x),j=(int)floor(y);
        double u=ease(x-i),v=ease(y-j);
        int a=i&(period-1),b=(i+1)&(period-1);
        return (1-v)*((1-u)*value(a,j,seed)+u*value(b,j,seed))
                  +v*((1-u)*value(a,j+1,seed)+u*value(b,j+1,seed));
    }
    static double field(double x,double y,int scale,int seed,int levels){
        double sum=0,amp=.54;
        for(int k=0;k<levels;k++){
            sum+=amp*noise(x*scale+11.37*k,y*scale+7.43*k,scale,seed+k);
            scale*=2;amp*=.61;
        }
        return sum;
    }
    static double bell(double x){return exp(-x*x);}
    static int channel(double x){return min(255,max(0,(int)(255*x+.5)));}
    static void row(int j){
        double y=(j+.5-H*.5)/W;
        for(int i=0;i<W;i++){
            double x=(i+.5)/W;
            double large=field(x,y,8,1,7);
            double a=field(x,y,32,14,7);
            double b=field(x,y*1.7,64,30,6);
            double u=x+.013*large+.004*a,v=y+.009*a+.002*b;
            double curl=field(u,v,128,45,5);
            double knots=field(x+.004*b,v+.002*curl,256,68,4);
            double bend=.009*large+.004*a+.0012*curl;
            double r=y-bend;
            double core=bell((x-.486)/.086)+.72*bell((x-.189)/.072)+.56*bell((x-.848)/.06);
            double dust=r+.003+.005*field(u,2*v,16,80,7)+.002*b;
            double veil=bell(dust/(.004+.003*(.5+a)))*(.84+.4*curl)
                       +.78*bell((r+.014-.006*a+.002*knots)/.0026)
                       +.52*bell((r-.009+.011*large+.004*b)/.002);
            double blocking=max(.035,1-veil);
            double gas=(.25+.45*core)*bell(r/.049)*max(.045,.53+large*.54+a*.71+b*.38+curl*.42+knots*.19);
            gas+=.29*bell((y-.053-.042*large+.012*a)/.024)*max(0,.41+.8*b+.4*curl);
            gas+=.22*bell((y+.064+.028*large+.009*curl)/.021)*max(0,.57+.8*a+.32*b);
            double stars=(.29+.66*core)*(.35*bell(r/.03)+.65*bell(r/.014))*
                max(.1,.83+.64*large+.66*a+.46*curl+.36*knots);
            stars+=.19*bell((r-.023+.013*b)/.006)*max(.1,.7+a+curl);
            double fine=value(i,j,113);
            gas*=.37+.63*blocking;
            stars*=blocking*(1+.21*fine);
            double motes=pow(max(0,value(i,j,118)),9)*min(1,.028+gas*.35+stars*1.64);
            double fade=min(1,max(0,(.145-abs(y))*32));
            pixels[j*W+i]=channel(gas*fade)<<16|channel(stars*fade)<<8|channel(motes*fade);
        }
    }
    public static void main(String[] args)throws Exception{
        java.util.stream.IntStream.range(0,H).parallel().forEach(StarAtlas::row);
        Random rng=new Random(58012);
        for(int i=0;i<1300;i++){
            int cx=rng.nextInt(W),cy=H/2+(int)(rng.nextGaussian()*72);
            double scale=1+pow(rng.nextDouble(),3)*12;
            for(int n=0;n<scale*6;n++){
                int x=Math.floorMod(cx+(int)(rng.nextGaussian()*scale),W);
                int y=cy+(int)(rng.nextGaussian()*scale*.78);
                if(y<0||y>=H)continue;
                int index=y*W+x,p=pixels[index];
                int power=(int)(rng.nextDouble()*min(235,28+((p>>8)&255)*1.8+((p>>16)&255)));
                pixels[index]=(p&0xffff00)|min(255,(p&255)+power);
            }
        }
        var img=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        img.setRGB(0,0,W,H,pixels,0,W);
        ImageIO.write(img,"png",Path.of("src/main/resources/assets/gocdeploy_gocdeploy_gocd/textures/effect/galaxy.png").toFile());
    }
}
