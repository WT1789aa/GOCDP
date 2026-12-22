import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.SkyFracture;
import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.SkyFracture.*;
import java.util.*;

public class RitualSkyFractureTest {
    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    record Segment(Kind kind, Point a, Point b, double radius, double alpha, double heat) {}
    static List<Segment> frame(SkyFracture sky, double t) {
        var lines = new ArrayList<Segment>();
        var points = new HashSet<Point>();
        var shards = new HashSet<Integer>();
        sky.sample(t,(kind,a,b,r,alpha,heat)->{
            check(lines.isEmpty() || points.contains(a),"detached fork at "+t);
            check(Double.isFinite(b.x()+b.y()+b.z()+r) && r>0,"geometry");
            check(alpha>0 && alpha<=1 && heat>=0 && heat<=1,"emission");
            points.add(b);
            lines.add(new Segment(kind,a,b,r,alpha,heat));
        },(id,p,size,angle,alpha)->{
            check(shards.add(id) && id>=0 && id<19,"shard budget");
            check(t>79 && t<188 && alpha>0 && alpha<=1,"shard lifetime");
            check(Double.isFinite(p.x()+p.y()+p.z()+angle+size) && size>0,"shard");
        });
        if (t==114) check(shards.size()==19,"plates");
        if (t==90) check(shards.size()==15,"missing shards");
        return lines;
    }

    public static void main(String[] args) {
        check(SkyFracture.opening(160)==1 && SkyFracture.opening(180)==1,"hold after beam");
        check(SkyFracture.opening(190)<1 && SkyFracture.opening(200)==0,"close");
        for (double height : new double[]{110,150,276}) {
            var sky = new SkyFracture(height);
            check(sky.paths().equals(new SkyFracture(height).paths()),"determinism");
            int[] count = new int[4];
            boolean overhead=false,behind=false;
            Map<Point,Double> arrival = new HashMap<>();
            for (Path path : sky.paths()) {
                count[path.kind().ordinal()]++;
                var root = path.nodes().get(0);
                if (path.kind()!=Kind.CLIMB)
                    check(arrival.getOrDefault(root.point(),999.)<=root.arrival(),"early branch");
                double last = 0;
                for (Node node : path.nodes()) {
                    check(node.arrival()>last && node.arrival()<=76,"arrival");
                    last=node.arrival();
                    Point p=node.point();
                    arrival.putIfAbsent(p,last);
                    if (path.kind()==Kind.CLIMB)
                        check(Math.abs(Math.hypot(p.x(),p.z())-10)<1e-7,"beam surface");
                    // Approximate orbit position relative to the ground strike.
                    overhead |= Math.hypot(p.x()+112,p.z()-257)<65 && p.y()>150;
                    behind |= (p.z()-257)*257-(p.x()+112)*112>0;
                }
            }
            check(overhead && behind,"sky coverage");
            check(Arrays.equals(count,new int[]{1,3,6,18}),"path counts");
            int previous=0;
            for (int i=0; i<=2400; i++) {
                double t=i/8.;
                int size=frame(sky,t).size();
                check(size<=348,"stroke budget");
                if (t<=46 || t>=200) check(size==0,"inactive");
                if (t<=76) check(size>=previous,"growth");
                previous=size;
            }
            check(frame(sky,76).size()==348 && frame(sky,76).equals(frame(sky,79)),"pause");
            check(frame(sky,88).get(0).radius()>3*frame(sky,79).get(0).radius(),"burst");
            check(frame(sky,90).equals(frame(new SkyFracture(height),90)),"seek");
        }
        System.out.println("SkyFracture PASS");
    }
}
