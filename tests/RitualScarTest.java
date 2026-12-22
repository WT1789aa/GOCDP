import cn.blockforge.generated.gocdeploygocdeploygocd.Scar;
import java.util.UUID;
import java.util.Locale;
import java.nio.file.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RitualScarTest {
    private static void check(boolean yes,String label){
        if(!yes)throw new AssertionError(label);
    }
    private static AABB box(double x,double y,double z){
        return new AABB(x-.3,y,z-.3,x+.3,y+1.8,z+.3);
    }
    public static void main(String[] args)throws Exception{
        var s=new Scar(new UUID(0,53),0,0,0,0);
        check(Scar.factor(80)==1,"outside");
        check(Math.abs(Scar.factor(52)*20-10.5)<1e-6,"half");
        check(Math.abs(Scar.factor(24)*20-1)<1e-6,"edge");
        check(s.contains(new Vec3(-260,95,0))&&!s.contains(new Vec3(0,-49,0)),"bounds");
        check(s.crossesCore(new Vec3(-122,60,0),new Vec3(99,80,0)),"fast horizontal");
        check(s.crossesCore(new Vec3(0,203,0),new Vec3(0,-70,0)),"fast vertical");
        check(!s.crossesCore(new Vec3(-110,55,27),new Vec3(100,48,27)),"miss");
        check(!s.crossesCore(new Vec3(-110,100,0),new Vec3(100,112,0)),"above");
        check(s.touches(box(124,0,0),Vec3.ZERO),"contact");
        check(!s.touches(box(125,0,0),Vec3.ZERO),"glow");
        check(s.touches(box(88,0,5),new Vec3(99,0,0)),"fast front");
        check(s.touches(box(187,0,5),new Vec3(-100,0,0)),"fast back");
        check(!s.touches(box(84,73,-16),new Vec3(93,0,0)),"cutout");
        check(!s.touches(box(84,79,22),new Vec3(93,0,0)),"above tear");
        for(int size:new int[]{10,20}){
            var zone=new Scar(new UUID(0,53),0,0,0,0,size);
            check(zone.protectsColumn(zone.biomeRadius()-1,0),"biome ring");
            check(!zone.protectsColumn(zone.biomeRadius()+1,0),"outside biome");
            check(!zone.touches(box(124*size,10,0),new Vec3(0,10,0)),"shelf clearance");
            check(!zone.touches(box(124*size,zone.tearLift(),120*zone.tearWidthUnit()),new Vec3(100,0,0)),"secondary safe");
            for(double height:new double[]{0,12,23,45,58}){
                double z=height>38?13:0;
                z*=zone.tearWidthUnit();
                height*=zone.tearHeightUnit();
                double x=124*size+.23*z-zone.lean()*height;
                height+=zone.tearLift();
                String at=" scale="+size+" y="+height;
                check(zone.touches(box(x,height,z),Vec3.ZERO),"contact"+at);
                check(zone.touches(box(x+60,height,z),new Vec3(-120,0,0)),"fast crossing"+at);
                check(!zone.touches(box(x+20,height,z),Vec3.ZERO),"clear of plane"+at);
            }
        }
        String shader=Files.readString(Path.of("src/main/resources/assets/gocdeploy_gocdeploy_gocd/shaders/core/rest.fsh"));
        for(var r:Scar.RIM)check(shader.contains(String.format(Locale.ROOT,"vec3(%.0f.,%.0f.,%.0f.)",r.y(),r.left(),r.right())),"shader outline "+r);
        System.out.println("Scar geometry OK");
    }
}
