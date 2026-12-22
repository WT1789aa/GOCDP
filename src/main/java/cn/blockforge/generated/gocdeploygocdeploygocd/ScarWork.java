package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

/** Only headers are read off-thread. Status probes go through vanilla storage
 * (including pending writes). Never promote protochunks just to run a strike. */
final class ScarWork {
    private static final TicketType<UUID> TICKET=TicketType.create("gocdp_scar",UUID::compareTo,200);
    final Scar a;
    final int left,top,width;
    final BitSet done=new BitSet(),pending=new BitSet(),hot=new BitSet();
    private record Read(int index,CompletableFuture<Optional<CompoundTag>> future){}
    private final ArrayDeque<Read> reads=new ArrayDeque<>();
    private CompletableFuture<BitSet> discovery;
    private BitSet candidates;
    private int scan,head;
    // Persist row-major indices, but prefetch adjacent chunks in small tiles to reuse neighbours.
    private final BitSet tiles=new BitSet(),edges=new BitSet();
    private int tileKey(int i){
        int x=i%width,z=i/width;
        return ((z/8)*((width+7)/8)+x/8)*64+(z%8)*8+x%8;
    }
    private int fromTile(int k){
        int row=(width+7)/8;
        return ((k/64/row)*8+k/8%8)*width+(k/64%row)*8+k%8;
    }
    private void enqueue(int i){
        pending.set(i);tiles.set(tileKey(i));
    }
    private final Set<Integer> held=new LinkedHashSet<>();
    private final BitSet repairTargets;
    private long lastLog,started;
    private int initial;
    private String reason="等待调度";
    int current=-1,column,quiet;
    private final ScarStrata strata=new ScarStrata();
    boolean failed;
    private long retryAt;
    ScarWork(Scar a){this(a,null);}
    ScarWork(Scar a,BitSet targets){
        repairTargets=targets;
        this.a=a;
        int pad=a.biomeRadius()/16+1;
        width=pad*2+1;
        left=((int)Math.floor(a.x())>>4)-pad;
        top=((int)Math.floor(a.z())>>4)-pad;
    }
    int index(int x,int z){
        int i=x-left,j=z-top;
        if(i<0||j<0||i>=width||j>=width)return -1;
        double dx=Math.max(0,Math.abs(x*16+8-a.x())-8),dz=Math.max(0,Math.abs(z*16+8-a.z())-8);
        return dx*dx+dz*dz<=(double)a.biomeRadius()*a.biomeRadius()?j*width+i:-1;
    }
    ChunkPos pos(int i){return new ChunkPos(left+i%width,top+i/width);}
    void loaded(int x,int z){
        int i=index(x,z);
        if(i<0||done.get(i))return;
        hot.set(i);enqueue(i);quiet=0;
    }
    void save(CompoundTag tag){
        tag.putLongArray("Done",done.toLongArray());
        tag.putLongArray("Pending",pending.toLongArray());
        if(current>=0&&repairTargets==null)strata.save(tag);
        tag.putInt("Current",current);tag.putInt("Column",column);
    }
    void restore(CompoundTag t){
        done.or(BitSet.valueOf(t.getLongArray("Done")));
        pending.or(BitSet.valueOf(t.getLongArray("Pending")));
        for(int n=pending.nextSetBit(0);n>=0;n=pending.nextSetBit(n+1))tiles.set(tileKey(n));
        int i=t.getInt("Current");
        if(i>=0&&i<width*width&&pending.get(i)){
            strata.restore(t);
            current=i;column=Math.max(0,Math.min(256,t.getInt("Column")));
        }
    }
    private BitSet headers(Path dir){
        BitSet result=new BitSet();
        for(int rz=top>>5;rz<=(top+width-1)>>5;rz++)
            for(int rx=left>>5;rx<=(left+width-1)>>5;rx++){
                Path region=dir.resolve("r."+rx+"."+rz+".mca");
                try{
                    if(Files.notExists(region)||Files.size(region)==0)continue;
                    try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(region)))){
                        for(int n=0;n<1024;n++)if(in.readInt()!=0){
                            int i=index((rx<<5)+(n&31),(rz<<5)+(n>>5));
                            if(i>=0)result.set(i);
                        }
                    }
                }catch(NoSuchFileException ignored){}catch(IOException ex){throw new UncheckedIOException(ex);}
            }
        return result;
    }
    private void discover(ServerLevel l,ScarTerrain.Budget b){
        if(failed){
            if(l.getGameTime()<retryAt)return;
            failed=false;discovery=null;candidates=null;reads.clear();scan=0;
        }
        if(discovery==null){
            Path path=DimensionType.getStorageFolder(l.dimension(),l.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
            discovery=CompletableFuture.supplyAsync(()->headers(path),net.minecraft.Util.backgroundExecutor());
        }
        if(!discovery.isDone()||failed)return;
        try{
            if(candidates==null){
                candidates=discovery.join();
                if(repairTargets!=null)candidates.and(repairTargets);
            }
            while(!reads.isEmpty()&&reads.peek().future.isDone()){
                Read r=reads.remove();
                var nbt=r.future.join();
                if(nbt.isPresent()&&!done.get(r.index)){
                    var root=nbt.get();
                    String status=root.getString("Status");
                    if(status.isEmpty())status=root.getCompound("Level").getString("Status");
                    if(status.equals("full")||status.equals("minecraft:full")){
                        if(repairTargets!=null&&!pending.get(r.index)&&!ScarWater.needsRepair(root,pos(r.index),a))
                            finish(r.index);
                        else enqueue(r.index);
                    }
                }
            }
            int count=0;
            while(b.probes>0 && reads.size()<b.limits.reads() && count++<256 && scan<width*width){
                int i=candidates.nextSetBit(scan);
                if(i<0){scan=width*width;break;}
                scan=i+1;
                if(!pending.get(i)&&!done.get(i)){
                    reads.add(new Read(i,l.getChunkSource().chunkMap.read(pos(i))));
                    b.probes--;
                }
            }
        }catch(CompletionException ex){
            failed=true;retryAt=l.getGameTime()+600;
            com.mojang.logging.LogUtils.getLogger().error("Scar storage scan failed {}",a.id(),ex);
        }
    }
    private void drop(ServerLevel l,int i){
        if(held.remove(i))l.getChunkSource().removeRegionTicket(TICKET,pos(i),0,a.id());
    }
    void release(ServerLevel l){
        for(int i:held)l.getChunkSource().removeRegionTicket(TICKET,pos(i),0,a.id());
        held.clear();
    }
    private void ticket(ServerLevel l,int i,ScarTerrain.Budget b){
        if(held.contains(i)||b.tickets<=0||held.size()>=b.window)return;
        l.getChunkSource().addRegionTicket(TICKET,pos(i),0,a.id());
        held.add(i);b.tickets--;
    }
    private void window(ServerLevel l,ScarTerrain.Budget b){
        int max=b.window;
        for(var it=held.iterator();it.hasNext();){
            int i=it.next();
            if(held.size()>max&&i!=current){
                l.getChunkSource().removeRegionTicket(TICKET,pos(i),0,a.id());it.remove();
            }else if(l.getGameTime()%60==0)l.getChunkSource().addRegionTicket(TICKET,pos(i),0,a.id());
        }
        if(max<=1||pending.isEmpty())return;
        if(current>=0&&!hot.get(current))ticket(l,current,b);
        // A bounded look-ahead. Keep one slot for the active column when a hot chunk unloads.
        int seen=0;
        for(int k=tiles.nextSetBit(0);k>=0&&held.size()<max-1&&b.tickets>0&&seen++<96;k=tiles.nextSetBit(k+1)){
            int i=fromTile(k);
            if(!hot.get(i))ticket(l,i,b);
        }
    }
    boolean scanned(){return !failed && scan>=width*width && reads.isEmpty();}
    String status(boolean complete){
        if(complete)return "已完成 "+done.cardinality()+" 区块（新区块首次加载时处理）";
        int n=done.cardinality(),left=pending.cardinality();
        double sec=(System.nanoTime()-started)/1e9;
        double speed=started==0||sec<1?0:(n-initial)/sec;
        return (failed?"读取失败，600 刻后重试":scanned()?
            String.format(Locale.ROOT,"%d/%d %.1f%%",n,n+left,100.0*n/Math.max(1,n+left)):
            "扫描中 已完成 "+n+" 排队 "+left+" 待核查 "+(candidates==null?"?":candidates.get(scan,width*width).cardinality()+reads.size()))+
            (quiet>=12?"":String.format(Locale.ROOT," %.1f 区块/秒",speed)+
            (scanned()&&speed>0&&left>0?" 预计 "+(long)Math.ceil(left/speed)+" 秒":"")+" "+reason+" 预取 "+held.size());
    }
    void process(ServerLevel l,ScarTerrain terrain,ScarTerrain.Budget b){
        if(started==0){started=System.nanoTime();initial=done.cardinality();}
        reason=b.limits.reason();
        discover(l,b);
        var source=l.getChunkSource();
        window(l,b);
        while(b.available()){
            if(current<0){
                int i=hot.nextSetBit(0);
                if(i<0&&!held.isEmpty())i=held.iterator().next();
                if(i<0)i=pending.nextSetBit(head);
                if(i<0)i=pending.nextSetBit(0);
                if(i<0)break;
                current=i;head=i+1;column=0;strata.reset();
            }
            b.scans++;
            ChunkPos p=pos(current);
            LevelChunk c=source.getChunkNow(p.x,p.z);
            if(c==null){
                hot.clear(current);
                if(!held.contains(current)&&!held.isEmpty()&&held.size()>=b.window)
                    drop(l,held.iterator().next());
                ticket(l,current,b);
                if(column==0&&b.window>1&&hot.nextSetBit(0)>=0){
                    current=-1;continue;
                }
                window(l,b);
                break;
            }
            while(column<256&&b.available()){
                int x=p.getMinBlockX()+(column&15),z=p.getMinBlockZ()+(column>>4);
                if(repairTargets==null)terrain.column(l,c,x,z,b,strata);
                else ScarWater.clean(l,c,x,z,a,b);
                column++;b.columns++;
            }
            if(column<256||!b.available())break;
            if(repairTargets==null&&terrain.materials){
                while(strata.cursor<256&&b.available())strata.finish(l,c,a,strata.cursor++,b);
                if(strata.cursor<256||!b.available())break;
            }
            ScarWater.sealEdges(l,c,this,b);
            if(repairTargets==null){terrain.discardOrphans(c);terrain.biomes(l,c,true);}
            b.biomes++;
            drop(l,current);finish(current);
            window(l,b);
        }
        if(scanned()&&pending.isEmpty()&&!source.getLightEngine().hasLightWork())quiet++;
        else quiet=0;
        long now=System.nanoTime();
        if(lastLog==0||now-lastLog>=10000000000L||quiet==12){
            lastLog=now;
            com.mojang.logging.LogUtils.getLogger().info("[GOCDP] {} ×{} {} {} {}",
                a.id(),a.scale(),repairTargets==null?"地形":"修复水体",status(false),
                ScarPace.metrics(l.getServer(),ScarData.fast(l)));
        }
    }
    boolean createsTerrain(){return repairTargets==null;}
    private void finish(int i){
        done.set(i);pending.clear(i);hot.clear(i);tiles.clear(tileKey(i));
        if(i==current){current=-1;column=0;}
    }
    // Never access adjacent chunks in the load callback. Let tracking settle first.
    void flushEdges(ServerLevel l){
        if(edges.isEmpty())return;
        var budget=new ScarTerrain.Budget(new ScarPace.Limits(1500000,600,256,4,0,0,"接缝"));
        for(int i=edges.nextSetBit(0);i>=0&&budget.available();i=edges.nextSetBit(i+1)){
            var p=pos(i);
            edges.clear(i);
            var c=l.getChunkSource().getChunkNow(p.x,p.z);
            if(c!=null)ScarWater.sealEdges(l,c,this,budget);
            budget.biomes++;
        }
    }
    // LevelChunk.Load precedes tracking. Never call Level.getChunk from this callback.
    void firstVisit(ServerLevel l,ScarTerrain terrain,LevelChunk c,int i){
        if(done.get(i))return;
        ChunkPos p=c.getPos();
        var local=new ScarStrata();
        for(int n=0;n<256;n++)terrain.column(l,c,p.getMinBlockX()+(n&15),p.getMinBlockZ()+(n>>4),null,local);
        if(terrain.materials)for(int n=0;n<256;n++)local.finish(l,c,a,n,null);
        terrain.discardOrphans(c);
        terrain.biomes(l,c,false);
        finish(i);
        edges.set(i);
    }
}
