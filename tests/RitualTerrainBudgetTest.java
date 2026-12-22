package cn.blockforge.generated.gocdeploygocdeploygocd;

/** No client or level is required to verify throttling and basin boundaries. */
public final class RitualTerrainBudgetTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        var normal=ScarPace.select(false,40,8,false,0,0);
        check(normal.nanos()==9500000&&normal.changes()==22000&&normal.reads()==12&&normal.window()==1);
        check(ScarPace.select(false,40,47,false,0,0).changes()==1200);
        var fast=ScarPace.select(true,40,8,false,0,0);
        check(fast.nanos()>normal.nanos()&&fast.columns()>normal.columns()&&fast.changes()>normal.changes());
        check(fast.window()==16&&fast.reads()==64);
        check(ScarPace.select(true,55,8,false,0,0).window()==8);
        check(ScarPace.select(true,70,8,false,0,0).window()==4);
        check(ScarPace.select(true,80,8,false,0,0).window()==1);
        check(ScarPace.select(true,85,8,false,0,1).window()==0);
        check(ScarPace.select(true,85,8,false,0,100).window()==1);
        check(ScarPace.select(true,30,8,true,0,0).window()==1);
        check(ScarPace.select(true,30,8,false,110,0).window()==1);
        check(ScarPace.select(true,30,47,false,0,0).window()==1);
        for(int scale:new int[]{10,20}){
            int wet=0,total=0;
            for(int i=70*scale;i<180*scale;i++)
                for(int j=-82*scale;j<82*scale;j++){
                    double x=(i+.5)/scale,z=(j+.5)/scale;
                    boolean sea=Scar.sea(x,z);
                    if(sea)total++;
                    int depth=ScarWater.depth(x,z);
                    if(depth==0)continue;
                    check(sea&&depth>0&&depth<=6);
                    wet++;
                    for(int sign:new int[]{-1,1}){
                        double delta=(double)sign/scale;
                        check(Scar.sea(x+delta,z)&&Scar.sea(x,z+delta));
                        check(ScarWater.shelf(77,x+delta,z)>69&&ScarWater.shelf(77,x,z+delta)>69);
                    }
                }
            check(wet>0&&wet<total/6);
            System.out.println("scale="+scale+" pools="+wet+" sea="+total);
        }
    }
}
