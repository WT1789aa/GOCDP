package cn.blockforge.generated.gocdeploygocdeploygocd.client.rest;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static java.lang.Math.*;

/**
 * Immutable geometry relative to the impact point, in blocks. Build once per
 * scene with the actual beam height. All times are ticks since touchdown.
 * Clip segments only after sampling, never clip individual forks by screen side.
 */
public final class SkyFracture {
    public enum Kind { CLIMB, MAIN, BRANCH, HAIRLINE }
    public record Point(double x, double y, double z) {
        Point mix(Point b, double u) {
            if (u >= 1) return b;
            return new Point(x+(b.x-x)*u,y+(b.y-y)*u,z+(b.z-z)*u);
        }
    }
    public record Node(Point point, double arrival) {}
    public record Path(Kind kind, List<Node> nodes, double radius) {
        public Path { nodes = List.copyOf(nodes); }
    }
    /** Render as a union of rounded strokes. Heat controls tip emission separately from width. */
    public interface StrokeSink {
        void segment(Kind kind, Point a, Point b, double radius, double opacity, double tipHeat);
    }
    public interface ShardSink {
        void shard(int id, Point center, double size, double angle, double opacity);
    }

    public static final int PAUSE = 76, BURST = 79, OPEN = 88;
    private final List<Path> paths;
    public List<Path> paths() { return paths; }

    public SkyFracture(double beamHeight) {
        if (!Double.isFinite(beamHeight) || beamHeight <= 0) throw new IllegalArgumentException("beam height");
        var result = new ArrayList<Path>();
        var climb = new ArrayList<Node>();
        for (int i=0; i<=18; i++) {
            double angle = 1.94 + .25*sin(i*1.36) + .09*sin(i*4.2);
            climb.add(new Node(new Point(10*cos(angle),beamHeight*i/18,10*sin(angle)),46+i*.5));
        }
        result.add(new Path(Kind.CLIMB,climb,1.31));
        Random rng = new Random(61701);
        // One arm crosses the orbit of the post-impact camera and continues behind it.
        double[] bearings = {3.44, .18, 1.98};
        for (int i=0; i<3; i++) {
            double heading = bearings[i];
            Node root = climb.get(6+6*i);
            Path main = grow(rng, Kind.MAIN,root,max(51,root.arrival),65+i,heading,
                    610+38*i, 272+45*i, 42, 2.84);
            result.add(main);
            for (int j=0; j<2; j++) {
                int sign = j==0 ? -1 : 1;
                Node fork = main.nodes.get(9+15*j+i);
                double direction = heading + sign*(.79+.44*rng.nextDouble());
                double start = max(60+i*.4, fork.arrival);
                Path branch = grow(rng,Kind.BRANCH,fork,start,70+i+j,direction,
                        158+87*rng.nextDouble(), 44+102*rng.nextDouble(),16,.94);
                result.add(branch);
                for (int k=0; k<3; k++) {
                    Node bud = branch.nodes.get(3+4*k);
                    result.add(grow(rng,Kind.HAIRLINE,bud,bud.arrival, bud.arrival+3,
                            direction+(k==1?-1:1)*(.61+rng.nextDouble()),
                            24+42*rng.nextDouble(),rng.nextDouble()*40-12,6,.29));
                }
            }
        }
        paths = List.copyOf(result);
    }

    private static Path grow(Random rng, Kind kind, Node root, double start, double end,
                             double heading, double length, double rise, int count, double radius) {
        var nodes = new ArrayList<Node>();
        nodes.add(new Node(root.point,start));
        double phase = rng.nextDouble()*6.28;
        for (int i=1; i<=count; i++) {
            double u = (double)i/count;
            double lateral = length*(.048*(sin(8*u+phase)-sin(phase))
                    + (.76*rng.nextDouble()-.38)/count);
            double h = rise*(u+.23*sin(PI*u)) + length*(rng.nextDouble()-.5)*.6/count;
            Point p = new Point(root.point.x+length*u*cos(heading)-lateral*sin(heading),
                    root.point.y+h,root.point.z+length*u*sin(heading)+lateral*cos(heading));
            // Nonuniform monotone arrival times keep the front moving in short surges.
            double progress = u+.78*sin(6*PI*u)/(6*PI);
            nodes.add(new Node(p,start+(end-start)*progress));
        }
        return new Path(kind,nodes,radius);
    }

    public static double opening(double tick) {
        return Impact.smooth(BURST,OPEN,tick)*(1-Impact.smooth(181,200,tick));
    }

    public void sample(double tick, StrokeSink strokes, ShardSink shards) {
        if (!(tick>46 && tick<200)) return;
        double open = opening(tick);
        double light = 1-.32*Impact.smooth(73,PAUSE,tick)+.32*Impact.smooth(BURST,BURST+1,tick);
        for (Path path : paths) {
            int n = path.nodes.size()-1;
            double fade = switch (path.kind) {
                // Keep the trunk connecting all three roots after the beam fades.
                case CLIMB -> (1-.24*Impact.smooth(120,160,tick))*(1-Impact.smooth(181,200,tick));
                case HAIRLINE -> 1-Impact.smooth(86,106,tick);
                default -> 1-Impact.smooth(181,200,tick);
            };
            if (fade<=0) continue;
            for (int i=1; i<=n; i++) {
                Node a = path.nodes.get(i-1), b = path.nodes.get(i);
                if (tick<=a.arrival) break;
                double u = (tick-a.arrival)/(b.arrival-a.arrival);
                double heat = 1-Impact.smooth(0,1.4,tick-b.arrival);
                double taper = 1-.76*Impact.smooth(.64,1,(double)i/n);
                double width = path.radius*taper*(.25+.75*open);
                if (path.kind==Kind.MAIN) width *= 1+.05*sin(2.21*i)+.07*cos(.68*i);
                strokes.segment(path.kind,a.point,a.point.mix(b.point,u),width,
                        fade*light*Impact.smooth(0,.24,tick-a.arrival),heat);
            }
        }
        if (tick<=BURST || tick>=188) return;
        int id=0;
        for (Path path : paths) {
            if (path.kind!=Kind.MAIN) continue;
            // Peel one plate from each major fault, plus a second one at the left fork.
            int arm=id/5;
            for(int k=0;k<(arm==0?2:1);k++){
                int plate=k==1?18:15+arm;
                double age=(tick-96-2*(plate-15))/20;
                if(age<=0 || age>=4.2) continue;
                Point p=path.nodes.get(k==1?12:arm==2?16:6).point;
                double peel=1-exp(-2.7*age);
                double drift=peel*(54+12*k)*(1-.87*Impact.smooth(2.2,4.2,age));
                double sign=k==1 || arm==1 ? -1 : 1;
                Point center=new Point(p.x+(arm==2?drift:.23*drift)*sign,
                        p.y+drift*sign-.9*age*age,p.z+drift*.38);
                shards.shard(plate,center,12+2*(plate%3),age*1.23+.28*arm,
                        Impact.smooth(0,.24,age)*(1-Impact.smooth(2.7,4.2,age)));
            }
            for (int i=0; i<5; i++,id++) {
                Point p = path.nodes.get(5+i*7).point;
                double t = (tick-BURST-id%4)/20;
                if (t<=0 || t>=3) continue;
                double angle = id*2.4;
                double drift = 32*(1-exp(-2*t))+9*t;
                Point center = new Point(p.x+cos(angle)*drift,p.y+(id%3-1)*9*t-2*t*t,p.z+sin(angle)*drift);
                shards.shard(id,center,2.1+id%4*1.06,angle+t*(id%2==0?1:-1),
                        Impact.smooth(0,.12,t)*(1-Impact.smooth(1.2,3,t)));
            }
        }
    }
}
