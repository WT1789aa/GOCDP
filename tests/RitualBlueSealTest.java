import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import java.util.*;
import static cn.blockforge.generated.gocdeploygocdeploygocd.RitualBlueSeal.*;

public class RitualBlueSealTest {
    private static void check(boolean b,String msg) { if(!b)throw new AssertionError(msg); }
    private static Part part(String name) {
        return PARTS.stream().filter(p->p.name().equals(name)).findFirst().orElseThrow();
    }
    public static void main(String[] args) {
        check(PARTS.stream().map(Part::name).distinct().count()==PARTS.size(),"unique parts");
        emit(599.999F,0,(p,a,b,y,w,i,f)->{throw new AssertionError("early geometry");});
        check(RitualRelief.mainWave(599.999F)==0,"early optics");
        for(int age=600;age<=1000;age++) {
            check(part("外框").height(age)==0,"rim");
            for (String[] pair:new String[][]{{"正大三角","倒大三角"},{"正小三角","倒小三角"},
                    {"北印框","东印框"},{"南印心","西印心"}}) {
                float y=part(pair[0]).height(age);
                check(y>1 && y<=2.6 && y==-part(pair[1]).height(age),"mirror");
            }
            check(part("北星印").height(age)>part("北印框").height(age),"upper gap");
            check(part("西星印").height(age)<part("西印框").height(age),"lower gap");
        }
        int[] count={0};
        emit(1000,0,(p,a,b,y,w,i,f)->{
            check(p.height(1000)==y && a.y()==0 && b.y()==0,"rigid plane");
            check(Math.hypot(a.x(),a.z())<35 && w>0 && i==1 && f>=0 && f<=1,"bounds");
            count[0]++;
        });
        check(count[0]==PARTS.stream().mapToInt(p->p.lines().size()).sum(),"complete outline");
        for(String name:List.of("正大三角","倒大三角")){
            double len=part(name).lines().stream().mapToDouble(s->Math.hypot(s.a().x()-s.b().x(),s.a().z()-s.b().z())).sum();
            check(Math.abs(len-3*Math.sqrt(3)*(190+199)*35/247.5)<0.01,"uncut long edges");
        }
        var sun=RitualGrandSeal.layers().get(RitualRelief.SUN);
        var relief=new RitualRelief(1160,true);
        Map<Integer,Float> heights=new HashMap<>();
        for(var line:sun.strokes()){
            float h=relief.strokeHeight(RitualRelief.SUN,line);
            heights.putIfAbsent(line.group(),h);
            check(h==heights.get(line.group()),"rigid solar petal");
        }
        check(heights.size()==14 && heights.get(1)==0,"twelve petals, rim, axis");
        System.out.println(PARTS.size()+" parts, "+count[0]+" independent strokes");
    }
}
