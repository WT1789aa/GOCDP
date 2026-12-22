package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.*;
import net.minecraft.nbt.CompoundTag;

public final class RitualQueueTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        for(int scale:new int[]{10,20}){
            Scar a=new Scar(new UUID(123,345),-349.5,66,23.5,10000,scale);
            var work=new ScarWork(a);
            for(int i=0;i<work.width*work.width;i++){
                var pos=work.pos(i);
                if(work.index(pos.x,pos.z)<0)continue;
                check(work.index(pos.x,pos.z)==i);
                work.loaded(pos.x,pos.z);
                if(i%2==0){work.done.set(i);work.pending.clear(i);work.loaded(pos.x,pos.z);}
            }
            int n=work.pending.cardinality()+work.done.cardinality();
            double area=Math.PI*Math.pow(a.biomeRadius()/16.,2);
            check(n>=area&&n<area*1.02&&!work.pending.intersects(work.done));
            work.current=work.pending.nextSetBit(0);work.column=126;
            CompoundTag t=new CompoundTag();
            work.save(t);
            ScarWork after=new ScarWork(a);after.restore(t);
            check(after.current==work.current&&after.column==126);
            check(after.done.equals(work.done)&&after.pending.equals(work.pending));
            check(after.index(20000,-30000)==-1);
            System.out.println("scale="+scale+" chunks="+n+" packed bytes="+
                (t.getLongArray("Done").length+t.getLongArray("Pending").length)*8);
        }
    }
}