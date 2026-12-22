import cn.blockforge.generated.gocdeploygocdeploygocd.Scar;
import java.util.UUID;
import net.minecraft.world.phys.*;

public final class RitualScaleTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        for(int k:new int[]{1,10,20}){
            Scar a=new Scar(new UUID(0,1),-33.5,65,9.5,100,k);
            Vec3 c=new Vec3(a.x(),a.y(),a.z());
            check(a.contains(c.add(260*k,0,0))&&!a.contains(c.add(260*k+.01,0,0)));
            check(a.central(c.add(70*k,0,0))&&!a.central(c.add(85*k,0,0)));
            check(!a.central(c.add(0,97,0)));
            check(a.biomeRadius()==(k==1?260:320*k));
            check(a.skyRadius()==(k==1?280:380*k));
            check(a.crossesCore(c.add(500*k,0,0),c.add(-800*k,0,0)));
            check(!a.crossesCore(c.add(27*k,0,0),c.add(40*k,0,0)));
            check(a.touches(AABB.ofSize(c.add(124*k,a.tearLift(),0),.6,1.8,.6),Vec3.ZERO));
            check(!a.touches(AABB.ofSize(c.add(124*k+1+.18*.9*k,a.tearLift(),0),.6,1.8,.6),Vec3.ZERO));
        }
    }
}