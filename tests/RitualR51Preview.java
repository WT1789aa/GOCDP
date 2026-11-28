import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.nio.file.*;
import java.util.Locale;

/** 使用生产采样导出本轮解离、实际分镜与字形，供离线自检。 */
public final class RitualR51Preview {
    private static String p(Point p){return String.format(Locale.ROOT,"%.5f,%.5f,%.5f",p.x(),p.y(),p.z());}
    public static void main(String[] args)throws Exception {
        StringBuilder b=new StringBuilder("{\"frames\":[");
        for(int f=0;f<6;f++) {
            float elapsed=new float[]{0,10,20,40,70,130}[f], age=1000+elapsed, progress=elapsed/170;
            if(f>0)b.append(','); b.append("{\"elapsed\":").append(elapsed).append(",\"tiles\":[");
            for(int x=0;x<32;x++)for(int z=0;z<32;z++) {
                if(x>0||z>0)b.append(',');
                float cx=((x+0.5F)/16-1)*35,cz=((z+0.5F)/16-1)*35;
                var offset=RitualDisintegration.offset(progress,cx,cz,35);
                b.append('[').append(x).append(',').append(z).append(',').append(p(offset)).append(',')
                        .append(RitualDisintegration.ink(progress,cx,cz,35)).append(']');
            }
            b.append("],\"satellite\":["); boolean comma=false;
            int source=4; float radius=RitualSatelliteStyle.radius(source);
            for(var path:RitualSatelliteStyle.paths(source))for(int i=0;i<path.points().size()-1;i++) {
                Point a=path.points().get(i).scale(radius),c=path.points().get(i+1).scale(radius);
                float cx=(a.x()+c.x())*.5F,cz=(a.z()+c.z())*.5F;
                var offset=RitualDisintegration.offset(progress,cx,cz,radius);
                if(comma)b.append(',');comma=true;
                b.append('[').append(p(new Point(a.x()+offset.x(),offset.y(),a.z()+offset.z()))).append(',')
                        .append(p(new Point(c.x()+offset.x(),offset.y(),c.z()+offset.z()))).append(',')
                        .append(RitualDisintegration.ink(progress,cx,cz,radius)).append(']');
            }
            b.append("],\"onset\":[");
            RitualDisintegration.emitOnset(age,130,194,new RitualGrandUnfold.Sink(){
                boolean comma;
                public void line(Point a,Point c,float w,float alpha,int color){
                    if(comma)b.append(',');comma=true;
                    b.append('[').append(p(a)).append(',').append(p(c)).append(',').append(alpha).append(',').append(color).append(']');
                }
                public void star(Point p,float s,float a,int c){}
                public void curtain(Point a,Point c,float d,float alpha,int rgb){}
            });
            b.append("]}");
        }
        b.append("],\"camera\":["); boolean comma=false;
        for(float age:new float[]{1120,1190,1290,1360,1470,1660}) {
            if(comma)b.append(',');comma=true;
            var pose=RitualCameraPath.sample(age,130);
            b.append("{\"age\":").append(age).append(",\"pose\":[").append(pose.x()).append(',').append(pose.y()).append(',')
                    .append(pose.z()).append(',').append(pose.yaw()).append(',').append(pose.pitch()).append("],\"runes\":[");
            boolean sep=false;
            for(int layer=0;layer<2;layer++)for(int slot=0;slot<(layer==0?2160:4320);slot++) {
                var rune=layer==0?RitualRuneOrbits.earth(age,slot,0):RitualRuneOrbits.outer(age,slot,0);
                if(rune.alpha()<0.01)continue;
                if(sep)b.append(',');sep=true;
                int rgb=layer==0||!RitualRuneOrbits.outerPurple(slot)?0:RitualRuneOrbits.OUTER_COLOR;
                b.append('[').append(p(rune.point())).append(',').append(rune.size()).append(',').append(rune.alpha()).append(',')
                        .append(rgb).append(',').append(rune.glyph()).append(']');
            }
            b.append("]}");
        }
        b.append("],\"glyphs\":[");
        for(int i=0;i<8;i++) {
            if(i>0)b.append(',');b.append('[');comma=false;
            for(var s:RitualPrelude.glyph(i)) {
                if(comma)b.append(',');comma=true;
                b.append(String.format(Locale.ROOT,"[%.5f,%.5f,%.5f,%.5f]",s.ax(),s.ay(),s.bx(),s.by()));
            }
            b.append(']');
        }
        b.append("]}");Files.writeString(Path.of(args[0]),b.toString());
    }
}
