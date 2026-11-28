import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.nio.file.*;
import java.util.Locale;

/** 导出实际生产采样用于离线构图自检。 */
public final class RitualR50Preview {
    private static String point(Point p){return String.format(Locale.ROOT,"%.5f,%.5f,%.5f",p.x(),p.y(),p.z());}
    public static void main(String[] args)throws Exception{
        StringBuilder data=new StringBuilder("{\"vortex\":[");
        boolean comma=false;
        for(float age:new float[]{1120,1450,1660,1700,1730}){
            if(comma)data.append(',');comma=true;
            data.append("{\"age\":").append(age).append(",\"runes\":[");
            boolean sep=false;
            for(int layer=0;layer<2;layer++)for(int slot=0;slot<(layer==0?2160:4320);slot++){
                var r=layer==0?RitualRuneOrbits.earth(age,slot,0):RitualRuneOrbits.outer(age,slot,0);
                if(r.alpha()<=0)continue;
                if(sep)data.append(',');sep=true;
                int rgb=layer==0||!RitualRuneOrbits.outerPurple(slot)?0:RitualRuneOrbits.OUTER_COLOR;
                data.append('[').append(point(r.point())).append(',').append(r.alpha()).append(',').append(rgb)
                        .append(',').append(r.size()).append(',').append(r.glyph()).append(']');
            }
            data.append("]}");
        }
        data.append("],\"convergence\":[");comma=false;
        for(float age:new float[]{1008,1035,1065,1110,1150,1169}){
            if(comma)data.append(',');comma=true;
            data.append("{\"age\":").append(age).append(",\"runes\":[");boolean sep=false;
            for(int source=0;source<=8;source++)for(int slot=0;slot<RitualConvergence.count(source);slot++){
                var r=RitualConvergence.mote(age,source,slot,130,194);
                if(r.alpha()<=0)continue;
                if(sep)data.append(',');sep=true;
                data.append('[').append(point(r.point())).append(',').append(r.alpha()).append(',').append(r.color())
                        .append(',').append(r.size()).append(',').append(r.glyph()).append(']');
            }
            data.append("],\"lines\":[");
            StringBuilder stars = new StringBuilder();
            RitualConvergence.emitCenter(age,130,3,new RitualGrandUnfold.Sink(){
                boolean comma;
                public void line(Point a,Point b,float width,float alpha,int color){
                    if(comma)data.append(',');comma=true;
                    data.append('[').append(point(a)).append(',').append(point(b)).append(',').append(width)
                            .append(',').append(alpha).append(',').append(color).append(']');
                }
                public void curtain(Point a,Point b,float drop,float alpha,int color){}
                public void star(Point p,float size,float alpha,int color){
                    if(stars.length()>0)stars.append(',');
                    stars.append('[').append(point(p)).append(',').append(size).append(',').append(alpha)
                            .append(',').append(color).append(']');
                }
            });
            data.append("],\"stars\":[").append(stars).append("]}");
        }
        data.append("],\"glyphs\":[");
        for(int i=0;i<8;i++){
            if(i>0)data.append(',');data.append('[');comma=false;
            for(var s:RitualPrelude.glyph(i)){
                if(comma)data.append(',');comma=true;
                data.append(String.format(Locale.ROOT,"[%.5f,%.5f,%.5f,%.5f]",s.ax(),s.ay(),s.bx(),s.by()));
            }
            data.append(']');
        }
        data.append("]}");Files.writeString(Path.of(args[0]),data.toString());
    }
}
