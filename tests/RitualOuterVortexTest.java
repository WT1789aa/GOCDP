import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;

public final class RitualOuterVortexTest {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static double distance(Point a,Point b){return Math.sqrt(Math.pow(a.x()-b.x(),2)+Math.pow(a.y()-b.y(),2)+Math.pow(a.z()-b.z(),2));}
    private static double advance(Point a,Point b){double d=Math.atan2(b.z(),b.x())-Math.atan2(a.z(),a.x());return Math.atan2(Math.sin(d),Math.cos(d));}
    public static void main(String[] args){
        check(RitualRuneOrbits.TOTAL_EARTH_RUNES==6480 && RitualRuneOrbits.EARTH_RUNES==2160
                && RitualRuneOrbits.OUTER_RUNES==4320,"内外准确分配2160与4320枚");
        check(RitualRuneOrbits.OUTER_PURPLE_RUNES==540,"暗紫严格占外层八分之一");
        check(RitualRuneOrbits.OUTER_RADIUS_SCALE==2,"外层半径包络为两倍");
        check(RitualRuneOrbits.OUTER_END==1740,"外层飘散不挤占第二阶段");
        int purple=0,tipPurple=0,tipTotal=0;
        int[] perLane=new int[9];
        double lower=0,upper=0;
        for(int slot=0;slot<RitualRuneOrbits.OUTER_RUNES;slot++){
            if(RitualRuneOrbits.outerPurple(slot)){purple++;perLane[slot%9]++;}
            if(RitualRuneOrbits.outerTip(slot)){tipTotal++;if(RitualRuneOrbits.outerPurple(slot))tipPurple++;}
            check(RitualRuneOrbits.outerAnchor(slot).equals(RitualRuneOrbits.earthAnchor(slot%2160)),"共用出生点，不增加地表扫描");
            for(float ground:new float[]{-128,0,10}){
                check(RitualRuneOrbits.outer(1039,slot,ground).alpha()==0,"开始前不提前出现");
                check(RitualRuneOrbits.outer(1740,slot,ground).alpha()==0,"末帧完全归零");
                for(float age:new float[]{1045,1080,1125,1250,1450,1639.99F,1640,1648,1652,1670,1710,1739.9F}){
                    var rune=RitualRuneOrbits.outer(age,slot,ground);
                    var next=RitualRuneOrbits.outer(age+0.01F,slot,ground);
                    check(Float.isFinite(rune.point().x()+rune.point().y()+rune.point().z()) && rune.alpha()>=0 && rune.alpha()<=1,"所有采样有限");
                    check(Math.hypot(rune.point().x(),rune.point().z())<140 && rune.point().y()<180,"外层上飘完整包含在原场景包围盒");
                    if(rune.alpha()>0.001 && next.alpha()>0.001)check(distance(rune.point(),next.point())<0.23,"出生到飘散不跳帧：slot="+slot+" age="+age+" ground="+ground+" step="+distance(rune.point(),next.point()));
                    check(rune.equals(RitualRuneOrbits.outer(age,slot,ground)),"无随机累积状态");
                }
            }
            Point at=RitualRuneOrbits.outer(1450,slot,0).point(), next=RitualRuneOrbits.outer(1451,slot,0).point();
            check(Math.abs(advance(at,next)-0.072)<0.000002,"实际角速度快于内层0.05，且同向");
            double radius=Math.hypot(at.x(),at.z());
            if(slot<90)lower+=radius/90;
            if(slot>=4230)upper+=radius/90;
            Point last=RitualRuneOrbits.outer(1739,slot,0).point();
            Point release=RitualRuneOrbits.outer(1640,slot,0).point();
            check(last.y()>release.y()+14,"退场整体向上飘散，不归土");
            check(RitualRuneOrbits.outer(1450,slot,0).alpha()==1,"稳态全部可见");
            // 每枚符文各自释放点的双侧速度连续，不能先冻结再重启。
            for(float age=1640;age<=1653;age+=1){
                Point a=RitualRuneOrbits.outer(age-0.05F,slot,0).point();
                Point b=RitualRuneOrbits.outer(age,slot,0).point();
                Point c=RitualRuneOrbits.outer(age+0.05F,slot,0).point();
                check(Math.abs(distance(a,b)-distance(b,c))<0.005,"释放接缝速度连续");
            }
        }
        check(purple==540 && tipPurple==324,"尖端拥有324枚紫符文，其余216枚分布带身");
        check(tipPurple/(double)tipTotal > (purple-tipPurple)/(double)(4320-tipTotal)*5,"尖端紫色密度显著更高");
        for(int count:perLane)check(count==60,"每条密带所在螺旋均有紫色尖端");
        check(lower>38 && upper>108 && upper<122,"下窄上宽且两倍尺度");
        float previous=0;
        for(int i=1;i<=1000;i++){
            float now=RitualRuneOrbits.outerSpread(i/1000F);
            check(now>previous && now-previous<0.0019,"密度映射连续单调，无切掉的扇区");previous=now;
        }
        System.out.println("r50外层旋流通过："+checks+"项，准确数量与颜色占比、两倍尺度、密度变化、连续上飘与原裁剪范围。");
    }
}
