package cn.blockforge.generated.gocdeploygocdeploygocd;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

/** Test the spans, physical thickness and resumable second pass without a game client. */
public final class RitualStrataTest {
    private static void check(boolean result){if(!result)throw new AssertionError();}
    public static void main(String[] args){
        for(int w=0;w<=5;w++)for(int e=0;e<=5;e++)for(int n=0;n<=5;n++)for(int s=0;s<=5;s++)
            check(ScarStrata.small(w,e,n,s)==(w*e*n*s!=0&&w+e-1<=3&&n+s-1<=3));
        for(int i=0;i<=100;i++){
            double patch=i/100.;
            int inner=ScarStrata.depth(37,patch),mid=ScarStrata.depth(40,patch),outer=ScarStrata.depth(200,patch);
            check(inner>=8&&inner<=12&&mid>=4&&mid<=8&&outer>=2&&outer<=4);
        }
        for(int scale:new int[]{10,20}){
            var a=new Scar(new UUID(3,9),-1601.5,0,-1024.5,0,scale);
            var w=new ScarWork(a);
            w.loaded(-100,-64);
            w.current=w.index(-100,-64); w.column=256;
            var t=new CompoundTag();w.save(t);
            int[] cuts=t.getIntArray("Cuts");cuts[5]=-97;t.putIntArray("Cuts",cuts);t.putInt("Lining",103);
            var resumed=new ScarWork(a);resumed.restore(t);
            var saved=new CompoundTag();resumed.save(saved);
            check(saved.getInt("Lining")==103&&saved.getIntArray("Cuts")[5]==-97&&resumed.column==256);
            t.remove("Cuts");t.remove("Lining");
            var legacy=new ScarWork(a);legacy.restore(t);legacy.save(saved);
            check(saved.getInt("Lining")==0&&saved.getIntArray("Cuts")[5]==Integer.MIN_VALUE);
        }
        System.out.println("Strata OK");
    }
}
