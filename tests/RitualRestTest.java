import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.*;

public final class RitualRestTest {
    private static void check(boolean ok,String label) {
        if(!ok) throw new AssertionError(label);
    }
    private static final Impact.View DIRECT = new Impact.View(Impact.Mode.FULL,30,1,1,true);
    public static void main(String[] args) {
        check(Impact.END==RitualTimeline.AFTER_IMPACT_TICKS,"scene length");
        check(RitualCameraReturn.START_TICK==RitualSequence.TOTAL_TICKS,"return");
        int[] samples={0}, counts=new int[Strokes.Kind.values().length];
        var ground=new Strokes.Ground((x,z,y)->{
            samples[0]++;
            return z>50?null:new Strokes.Surface(x>31?12:x>8?1:0,z< -6);
        },0,0);
        var embers=new Embers((x,z,y)->new Strokes.Surface(0,false));
        check(samples[0]<=637,"surface budget");
        for(double t=0;t<=300;t+=.125){
            var f=Impact.at(t,DIRECT);
            if(t<=27 || t>=45) check(f.bend()==0,"bend limited to 18 ticks");
            if(t==37) check(f.bend()==1,"bend peak");
            if(t>=32 && t<42) check(f.equals(Impact.at(37,DIRECT)),"hold");
            if(t<42 || t>=46) check(f.flash()==0,"flash gate");
            if(t>0) check(Math.abs(RitualFinale.beamRadius((float)(RitualTimeline.IMPACT_TICK+t))
                    -10*f.beamRadiusScale())<.0001,"beam");
            for(var mode:Impact.Mode.values())
                if(mode!=Impact.Mode.FULL)
                    check(Impact.at(t,new Impact.View(mode,1,1,1,true)).flash()==0,"comfort");
            java.util.Arrays.fill(counts,0);
            Strokes.Lines sink=(kind,x,y,z,u,v,w,a)->{
                check(Double.isFinite(x+y+z+u+v+w+a)&&a>0&&a<=1,"geometry");
                counts[kind.ordinal()]++;
                if(kind==Strokes.Kind.RETURN) check(v>=y && v<=150,"ascending");
                else check(y<=3 && v<=3,"wall");
            };
            int[] count={0};
            embers.draw(f,1,150,(x,y,z,size,tail,light,water)->{
                check(Float.isFinite(x+y+z+size+tail+light)&&y>0&&tail>0&&light>0&&light<=1,"embers");
                count[0]++;
            });
            check(count[0]<=320,"particle budget");
            if(f.frozen() || t>=160) check(count[0]==0,"no late particles");
            if(t==24 || t==76) check(count[0]>40,"visible vertical drift");
            ground.draw(f,sink);
            Strokes.reverse(f,10,150,sink);
            if(t==23) for(int j=0;j<4;j++) check(counts[j]>0,"trace "+j);
            if(t==140) check(counts[4]==96,"four streams");
            if(t>=160) for(int n:counts) check(n==0,"geometry left behind");
        }
        for (var v:new Impact.View[]{new Impact.View(Impact.Mode.FULL,1,-1,1,true),
                new Impact.View(Impact.Mode.FULL,1,1,0,true),new Impact.View(Impact.Mode.FULL,1,1,1,false)})
            check(Impact.at(43,v).flash()==0,"visibility");
        check(Impact.at(43,DIRECT).flash()==1,"peak");
        for(var part:Impact.Seal.values()) {
            check(Impact.opacity(199,part,0)==1,"early removal");
            check(Impact.opacity(300,part,1)==0,"remaining seal");
        }
        check(Impact.opacity(240,Impact.Seal.SUN,0)==1,"sun last");
        System.out.println("REST OK");
    }
}
