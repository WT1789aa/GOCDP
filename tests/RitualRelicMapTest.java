package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.Scar;
import java.nio.ByteBuffer;
import java.util.UUID;

/** Verify the two RGBA8 height slots and lookup across negative chunk seams. */
public final class RitualRelicMapTest {
    public static void main(String[] args){
        ByteBuffer pixel=ByteBuffer.allocate(4);
        for(int y=0;y<=Scar.HIGH-Scar.LOW;y++){
            int single=RelicMap.append(0,y,1);
            if((single>>>16)!=0)throw new AssertionError("Empty upper pair");
            int pair=RelicMap.append(single,144,2);
            pixel.putInt(0,pair);
            if(pixel.get(0)!=1 || (pixel.get(1)&255)!=y+1 || pixel.get(2)!=2 || (pixel.get(3)&255)!=145)
                throw new AssertionError("RGBA columns");
            if((RelicMap.append(pair,37,3)>>>16)!=(pair&65535))throw new AssertionError("Debris order");
        }
        for(double x:new double[]{-29999800.625,-256.125,-16.,-.5,0.,.125,15.75,255.875,3000000.25}){
            for(int offset=-110;offset<=110;offset++){
                int target=(int)Math.floor(RelicMap.wrapped(x)+offset);
                if((target&255)!=(((int)Math.floor(x)+offset)&255))throw new AssertionError("Coordinate phase");
            }
        }
        for(int scale:new int[]{10,20}){
            Scar s=new Scar(new UUID(0,53),0,0,0,0,scale);
            if(Math.abs(s.tearLift()-15*s.tearHeightUnit()-(scale==10?24.:32.))>1e-7)throw new AssertionError("Tear altitude");
        }
        System.out.println("Relic texture OK");
    }
}
