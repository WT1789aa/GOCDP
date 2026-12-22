package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.SkyFracture;
import org.joml.Matrix4f;
import java.util.BitSet;

/** Validate packed texture bounds and projected coverage, including behind the camera. */
public final class RitualFractureTilesTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invalid fracture tile");
    }
    public static void main(String[] args) {
        var tiles = new FractureTiles();
        var sky = new SkyFracture(150);
        int stride=4*FractureTiles.WIDTH;
        for (int width : new int[]{1280,3840}) {
            int h=width==1280?720:2054;
            for(int angle=0;angle<360;angle+=15) {
                var mat = new Matrix4f().perspective(1.3f,width/(float)h,.05f,768);
                float focal=h*.5f*mat.m11();
                mat.rotateX(-.65f).rotateY((float)Math.toRadians(angle)).translate(110,-4,-250);
                for(float t : new float[]{50,61,76,90,114,160,200}) {
                    tiles.project(sky,t,mat,width,h,focal);
                    BitSet ids=new BitSet();
                    for(int start=12*stride;start<tiles.data.length;start+=stride) {
                        int n=(int)tiles.data[start];
                        check(n>=0 && n<=367);
                        for(int i=1;i<=n;i++) {
                            int id=(int)tiles.data[start+i];
                            check(id>=0 && id<367);
                            ids.set(id);
                            for(int j=0;j<12;j++) check(Float.isFinite(tiles.data[id*16+j]));
                            check(tiles.data[id*16+8]>0);
                        }
                    }
                    check(ids.nextClearBit(0)==ids.length());
                    if(t==200) check(ids.isEmpty());
                    if(t==90 && (angle==0 || angle==180)) check(!ids.isEmpty());
                }
            }
        }
        System.out.println("Fracture tiles OK");
    }
}
