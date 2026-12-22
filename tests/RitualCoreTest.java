import cn.blockforge.generated.gocdeploygocdeploygocd.Scar;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

public class RitualCoreTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        for (int scale : new int[]{1, 10, 20}) {
            for (int seed = 0; seed < 256; seed += 7) {
                Scar s = new Scar(new UUID(0, seed), 126178.25, 81, -73041, 0, scale);
                Vec3 origin = new Vec3(s.x(), s.y(), s.z());
                for (int angle = 0; angle < 360; angle += 5) {
                    double a = Math.toRadians(angle);
                    Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
                    double unit = scale / s.distance(dir.x, dir.z);
                    Vec3 edge = origin.add(dir.scale(24 * unit));
                    Vec3 inner = edge.subtract(dir);
                    Vec3 outer = edge.add(dir);
                    check(s.inCore(inner) && !s.inCore(outer), "irregular boundary");
                    check(s.obscures(outer, inner), "third person camera inside");
                    check(s.obscures(inner, outer), "third person camera outside");
                    check(!s.obscures(outer, outer.add(dir)), "leaving");
                    check(s.crossesCore(inner, inner) && !s.crossesCore(outer, outer), "stationary");
                    check(s.crossesCore(outer, origin.subtract(dir.scale(36 * scale))), "fast transit");
                    check(s.inCore(inner.add(0, -48, 0)) && s.inCore(inner.add(0, 96, 0)), "inclusive");
                    check(!s.inCore(inner.add(0, -48.01, 0)) && !s.inCore(inner.add(0, 96.01, 0)), "height");
                    check(s.central(origin.add(dir.scale(79.99 * unit))), "health zone");
                    check(!s.central(origin.add(dir.scale(80.01 * unit))), "clear of zone");
                }
            }
        }
        double last = 0;
        for (int i = 0; i <= 8000; i++) {
            double factor = Scar.factor(i / 100.);
            check(factor >= last && factor <= 1, "health curve");
            last = factor;
        }
        System.out.println("Core boundaries OK");
    }
}
