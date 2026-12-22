package cn.blockforge.generated.gocdeploygocdeploygocd;
import static java.lang.Math.*;
import static cn.blockforge.generated.gocdeploygocdeploygocd.ScarPattern.*;
public class RitualScarPatternTest {
    public static void main(String[] args){
        for(int seed=-4;seed<5;seed++){
            int count=0,lights=0;
            for(int i=0;i<16384;i++){
                double a=i*PI/8192;
                int x=i%128-64,z=i/128-64;
                if(stroke(198*cos(a),198*sin(a),198,seed*.71))count++;
                if(lit(x,z,seed))lights++;
                double v=field(x,z,seed);
                if(v<0||v>=1||abs(v-field(x-1,z,seed))>.095)throw new AssertionError("seam");
                if(stroke(0,0,0,seed)||stroke(x,220,220,seed))throw new AssertionError("bounds");
            }
            if(count<4915||count>7373||lights<450||lights>952)throw new AssertionError(count+" "+lights);
            System.out.println("phase "+seed+" ring="+count+"/16384 lights="+lights+"/16384");
        }
    }
}
