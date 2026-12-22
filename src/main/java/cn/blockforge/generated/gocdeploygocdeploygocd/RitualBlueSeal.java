package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandSeal.Pen;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandSeal.Stroke;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import static cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline.*;

/** 蓝阵的局部笔画用原稿单位构造，缓存为世界坐标。高度只属于部件，交点没有共享顶点。 */
public final class RitualBlueSeal {
    private static final double TAU = Math.PI * 2;
    private static final float UNIT = RADIUS / 247.5F;
    public record Part(String name, int stage, float level, float amplitude, int clock, List<Stroke> lines) {
        public float height(float age) {
            double t = (age - SUMMON_TICKS) * TAU / (90 + clock * 5) + clock * 1.71;
            return level + amplitude * (float)Math.sin(t);
        }
        public float progress(float build) { return clamp(build * 15 - stage + 1); }
    }
    public static final List<Part> PARTS = build();
    private static final List<List<Part>> STAGES = java.util.stream.IntStream.rangeClosed(1,15)
            .mapToObj(i -> PARTS.stream().filter(p -> p.stage == i).toList()).toList();

    private static Point polar(float r, double a) {
        return new Point(r * (float)Math.cos(a), 0, r * (float)Math.sin(a));
    }
    private static Point mix(Point a, Point b, float t) {
        return new Point(a.x() + (b.x()-a.x())*t, 0, a.z() + (b.z()-a.z())*t);
    }
    private static Point local(Point p, Point origin) {
        return new Point((p.x()+origin.x())*UNIT, 0, (p.z()+origin.z())*UNIT);
    }
    private static void add(List<Part> parts, String name, int stage, float y, float amp, int clock,
                            Point origin, Consumer<Pen> draw) {
        Pen pen = new Pen();
        draw.accept(pen);
        var lines = new ArrayList<Stroke>();
        for (Stroke s : pen.strokes) {
            Point a = local(s.a(),origin), b = local(s.b(),origin);
            // 长边均分以便逐段刻写和退场。每段始终沿同一直线。
            int steps = Math.max(1,(int)Math.ceil(Math.hypot(a.x()-b.x(), a.z()-b.z()) / 1.15));
            for (int i=0; i<steps; i++)
                lines.add(new Stroke(mix(a,b,i/(float)steps), mix(a,b,(i+1F)/steps), s.width()*UNIT));
        }
        parts.add(new Part(name,stage,y,amp,clock,List.copyOf(lines)));
    }
    private static void star(Pen p, float radius) {
        p.polygon(radius,3,1,-Math.PI/2,0.49F);
        p.polygon(radius,3,1,Math.PI/2,0.49F);
        p.circle(radius*0.38F,24,0.41F);
    }
    private static List<Part> build() {
        List<Part> parts = new ArrayList<>();
        Point o = new Point(0,0,0);
        add(parts,"内圈",1,0.41F,0.08F,1,o,p->{
            p.circle(46,72,0.56F); p.circle(49,72,0.42F); p.circle(64,88,0.69F);
        });
        add(parts,"内圈文字",2,0.80F,0.09F,2,o,p->p.runeRing(57,18,3.7F,0.35F));
        for (int sign : new int[]{1,-1}) {
            double angle = -sign * Math.PI/2;
            String name = sign>0 ? "正" : "倒";
            add(parts,name+"小三角",2,sign*1.83F,sign*0.13F,3,o,p->p.polygon(76,3,1,angle,0.81F));
            add(parts,name+"大三角",sign>0?5:6,sign*1.32F,sign*0.14F,4,o,p->{
                p.polygon(199,3,1,angle,0.90F); p.polygon(190,3,1,angle,0.64F);
            });
        }
        add(parts,"中圈",3,-0.41F,-0.08F,1,o,p->{
            p.circle(86,104,0.64F); p.circle(90,104,0.43F); p.circle(111,120,0.67F);
        });
        add(parts,"中圈文字",4,-0.80F,-0.09F,2,o,p->p.runeRing(101,36,5.8F,0.42F));
        add(parts,"外圈",7,0.46F,0.09F,5,o,p->{
            p.circle(156,156,0.55F); p.circle(160,156,0.45F); p.circle(175,172,0.73F);
        });
        add(parts,"外圈文字",8,0.86F,0.09F,6,o,p->p.runeRing(168,60,4,0.40F));
        for (int i=0;i<12;i++) {
            double a = (i+0.5)*TAU/12;
            int side = i%2==0 ? 1 : -1;
            add(parts,"辐条"+i,9,side*0.60F,side*0.12F,7+i/2,o,p->{
                p.line(polar(117,a),polar(151,a),0.48F);
                p.line(polar(175,a),polar(215,a),0.52F);
            });
            add(parts,"菱印"+i,9,side*1.04F,side*0.10F,7+i/2,polar(215,a),
                    p->p.polygon(7,4,1,a,0.61F));
            add(parts,"内菱"+i,9,side*1.06F,side*0.09F,7+i/2,polar(138,a),
                    p->p.polygon(7,4,1,a,0.48F));
        }
        for (int i=0;i<4;i++) {
            String dir = "北东南西".substring(i,i+1);
            int sign = i%2==0 ? 1 : -1;
            Point center = polar(200,(i-1)*TAU/4);
            add(parts,dir+"印框",10,sign*1.84F,sign*0.12F,8,center,p->{
                p.circle(35,64,0.69F); p.circle(31,56,0.5F); p.circle(23,48,0.41F);
                p.runeRing(27,12,2.5F,0.34F);
            });
            add(parts,dir+"星印",11,sign*2.18F,sign*0.11F,9,center,p->star(p,20));
            add(parts,dir+"印心",11,sign*2.49F,sign*0.09F,10,center,p->p.circle(3,16,0.61F));
        }
        add(parts,"外框",12,0,0,0,o,p->{
            p.circle(232,216,0.62F); p.circle(238,216,0.49F); p.circle(244,216,0.78F);
        });
        add(parts,"齿带",13,0.35F,0.06F,7,o,p->{
            for (int i=0;i<72;i++) {
                double a=i*TAU/72;
                for(int sign:new int[]{-1,1}) {
                    Point tip=polar(238,a+sign*TAU/144);
                    p.line(polar(232,a),tip,0.38F); p.line(tip,polar(244,a),0.38F);
                }
            }
        });
        add(parts,"边缘文字",14,-0.46F,-0.09F,5,o,p->p.runeRing(219,72,4.2F,0.40F));
        add(parts,"阵心环",15,-1.93F,-0.11F,12,o,p->{
            p.circle(37,64,0.66F); p.circle(31,56,0.46F); p.runeRing(27,12,2.6F,0.38F);
        });
        add(parts,"阵心星",15,2.12F,0.15F,11,o,p->star(p,21));
        add(parts,"阵心",15,0,0,0,o,p->p.circle(3,16,0.76F));
        add(parts,"外菱带",15,-0.86F,-0.09F,6,o,p->{
            for(int i=0;i<24;i++) {
                double angle=i*TAU/24;
                for(int j=0;j<4;j++) {
                    Point c=polar(184,angle);
                    p.line(localSum(c,polar(4,angle+j*TAU/4)),localSum(c,polar(4,angle+(j+1)*TAU/4)),0.53F);
                }
            }
        });
        return List.copyOf(parts);
    }
    private static Point localSum(Point a,Point b) { return new Point(a.x()+b.x(),0,a.z()+b.z()); }

    // 每一阶段并行展开若干段。刻写头和真实绘制使用相同分段，禁止跨空白补线。
    private static int lanes(Part part) {
        return Math.min(part.lines.size(), Math.max(1, RitualConstruction.TRACE_COUNT / STAGES.get(part.stage-1).size()));
    }
    public static Point tip(float build, int lane, float progress) {
        List<Part> list = STAGES.get(RitualConstruction.layer(build)-1);
        Part part = list.get(lane % list.size());
        int n = lanes(part), i = (lane/list.size())%n;
        int start = i*part.lines.size()/n, end = (i+1)*part.lines.size()/n;
        float pos = start + clamp(progress)*(end-start);
        int index = Math.min(end-1,(int)pos);
        Stroke line = part.lines.get(index);
        Point p = mix(line.a(),line.b(),pos-index);
        return new Point(p.x(),part.height(SUMMON_TICKS+build*MAIN_FORM_TICKS),p.z());
    }
    public static Part sourcePart(int slot) { return PARTS.get(slot%PARTS.size()); }
    public static Point source(int slot,float phase) {
        List<Stroke> lines = sourcePart(slot).lines;
        Stroke s=lines.get(Math.min((int)(phase*lines.size()),lines.size()-1));
        return mix(s.a(),s.b(),0.5F);
    }

    public interface Sink {
        void line(Part part, Point a, Point b, float y, float width, float ink, float flare);
    }
    public static void emit(float age,float dissolve,Sink sink) {
        float build = mainProgress(age);
        if(build<=0 || dissolve>=1) return;
        for (Part part : PARTS) {
            float p = part.progress(build);
            if(p<=0) continue;
            int n = lanes(part), size = part.lines.size();
            float y = part.height(age);
            for (int lane=0; lane<n; lane++) {
                int start=lane*size/n, end=(lane+1)*size/n;
                float head=start+p*(end-start);
                for(int i=start;i<end && i<head;i++) {
                    Stroke line = part.lines.get(i);
                    Point a=line.a(), b=line.b();
                    if(head<i+1) b=mix(a,b,head-i);
                    float x=(a.x()+b.x())/2, z=(a.z()+b.z())/2;
                    float ink=1, lift=y;
                    if(dissolve>0) {
                        ink=RitualDisintegration.ink(dissolve,x,z,RADIUS);
                        if(ink<=0) continue;
                        Point d=RitualDisintegration.offset(dissolve,x,z,RADIUS);
                        a=localSum(a,d); b=localSum(b,d); lift+=d.y();
                    }
                    float radius=(float)Math.hypot(x,z)/RADIUS;
                    float wave=clamp(1-Math.abs((age-BUILD_TICKS+30-radius*34)/14));
                    float close=clamp(1-Math.abs((age-SUMMON_TICKS-part.stage*MAIN_FORM_TICKS/15F-i*13F/size)/6));
                    float pen=p<1 ? clamp(1-(head-i-1)*0.45F) : 0;
                    sink.line(part,a,b,lift,line.width(),ink,Math.max(wave,Math.max(pen,close)));
                }
            }
        }
    }
    private RitualBlueSeal() {}
}
