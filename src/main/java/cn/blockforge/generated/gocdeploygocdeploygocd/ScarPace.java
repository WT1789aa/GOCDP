package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.lang.management.ManagementFactory;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;

/** One shared per-server budget, irrespective of the number of impacts or dimensions. */
final class ScarPace {
    record Limits(int nanos,int changes,int columns,int chunks,int reads,int window,String reason){}
    private long gcMillis=-1;
    private int cool,lightTicks,pressure;
    private static long gcTime(){
        long ms=0;
        for(var gc:ManagementFactory.getGarbageCollectorMXBeans())ms+=Math.max(0,gc.getCollectionTime());
        return ms;
    }
    private static long used(){
        Runtime r=Runtime.getRuntime();
        return r.totalMemory()-r.freeMemory();
    }
    static String metrics(MinecraftServer s,boolean fast){
        return String.format(Locale.ROOT,"%s 堆 %d/%d MiB 均值 %.1f ms/tick",
            fast?"激进":"常规",used()>>20,Runtime.getRuntime().maxMemory()>>20,s.getAverageTickTime());
    }
    Limits sample(MinecraftServer server,boolean fast){
        boolean light=false;
        for(var level:server.getAllLevels())light|=level.getChunkSource().getLightEngine().hasLightWork();
        lightTicks=light?lightTicks+1:0;
        if(fast&&(gcMillis<0||server.getTickCount()%20==0)){
            long now=gcTime();
            if(gcMillis>=0&&now-gcMillis>=150)cool=60;
            gcMillis=now;
        }
        if(!fast){gcMillis=-1;cool=0;}
        double heap=100.0*used()/Runtime.getRuntime().maxMemory();
        pressure=heap>=85?pressure+1:0;
        // If the heap stays high between collections allow a single slow
        // probe/ticket periodically, so an unloaded last chunk cannot stall forever.
        boolean recovering=cool>0;
        if(recovering)cool--;
        return select(fast,heap,server.getAverageTickTime(),recovering,lightTicks,pressure);
    }
    static Limits select(boolean fast,double heap,double ms,boolean gc,int lights,int pressure){
        if(fast&&heap>=85 && pressure%100!=0)
            return new Limits(1500000,600,1024,2,0,0,"高堆占用，暂停预取");
        boolean slow=ms>44;
        if(!fast || heap>=80||slow||gc||lights>100)
            return new Limits(slow?1500000:9500000,heap>80?600:slow?1200:22000,4096,12,
                fast?4:12,1,!fast?"默认":heap>=80?"堆保护":slow?"刻耗时保护":gc?"GC保护":"光照保护");
        if(heap>=70||ms>39||lights>40)
            return new Limits(15000000,36000,6144,20,20,4,"降载");
        if(heap>=55||ms>33)
            return new Limits(24000000,65000,10240,32,40,8,"平衡");
        return new Limits(33000000,100000,16384,48,64,16,"全速");
    }
}
