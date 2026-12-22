package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.*;
import static java.lang.Math.*;

/** Main thread only. One mutable cursor per touched chunk. No world or chunk references retained. */
final class ScarTerrain {
    static final int SIZE=35, N=SIZE*SIZE;
    static final int[] ORDER=java.util.stream.IntStream.range(0,N).boxed()
            .sorted(Comparator.comparingInt(ScarTerrain::priority))
            .mapToInt(Integer::intValue).toArray();
    private static int priority(int i){
        int x=i%SIZE-17,z=i/SIZE-17,r=x*x+z*z;
        // Central pit first, then the band containing the lethal face.
        if(r<=6)return r;
        if(abs(z)<=4 && abs(x*16-Scar.plane(0,z*16))<24)return 7+abs(z);
        return 12+r;
    }
    static final class Budget {
        final long until;
        int changes,columns,scans,biomes;
        final ScarPace.Limits limits;
        int probes,tickets,window;
        Budget(ScarPace.Limits limits) {
            this.limits=limits;
            until=System.nanoTime()+limits.nanos();
            probes=limits.reads();
            tickets=window=limits.window();
        }
        boolean available(){return changes<limits.changes() && columns<limits.columns() && biomes<limits.chunks() && scans<200 && System.nanoTime()<until;}
    }
    final int[] cursor=new int[N];
    final Scar scar;
    boolean materials=true;
    final ScarWork work;
    final int cx,cz;
    int next;
    long revisit;
    ScarTerrain(Scar s) {
        scar=s;work=s.scale()==1?null:new ScarWork(s); cx=(int)floor(s.x())>>4; cz=(int)floor(s.z())>>4;
        if(work!=null)return;
        for(int i=0;i<N;i++){
            double x=(cx+i%SIZE-17)*16+8-s.x(),z=(cz+i/SIZE-17)*16+8-s.z();
            if(hypot(x,z)>272) cursor[i]=257;
        }
    }
    boolean ready(double x,double z) {
        if(work!=null){
            int k=work.index((int)floor(x)>>4,(int)floor(z)>>4);
            return k>=0&&work.done.get(k);
        }
        int i=((int)floor(x)>>4)-cx+17,j=((int)floor(z)>>4)-cz+17;
        return i>=0 && i<SIZE && j>=0 && j<SIZE && cursor[i+j*SIZE]==257;
    }
    boolean nearReady(ServerLevel level) {
        for(int n=0;n<100;n++){
            int i=ORDER[n];
            if(cursor[i]!=257 && level.getChunkSource().hasChunk(cx+i%SIZE-17,cz+i/SIZE-17)) return false;
        }
        return true;
    }
    void process(ServerLevel level,Budget b,long now) {
        if(work!=null){work.process(level,this,b);return;}
        if(now<revisit) return;
        while(b.available()) {
            if(next==N){
                next=0;
                revisit=Arrays.stream(cursor).allMatch(v->v==257)?Long.MAX_VALUE:now+40;
                break;
            }
            int i=ORDER[next];
            if(cursor[i]>=257){next++;continue;}
            int x=cx+i%SIZE-17,z=cz+i/SIZE-17;
            b.scans++;
            LevelChunk chunk=level.getChunkSource().getChunkNow(x,z);
            if(chunk==null){next++;continue;}
            while(cursor[i]<256 && b.available()){
                int col=cursor[i];
                column(level,chunk,(x<<4)+(col&15),(z<<4)+(col>>4),b);
                cursor[i]++;
                b.columns++;
            }
            if(cursor[i]==256 && b.available()){
                biomes(level,chunk,true);
                b.biomes++;
                cursor[i]=257;
                next++;
            }
        }
    }
    private static Holder<Biome> biome(ServerLevel level,String name){
        return level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(
                ResourceKey.create(Registries.BIOME,new ResourceLocation(GeneratedMod.MOD_ID,name)));
    }
    void biomes(ServerLevel level,LevelChunk chunk,boolean notify) {
        var land=biome(level,"wasteland");
        var sea=biome(level,"tideless_sea");
        var edge=biome(level,"ashen_fringe");
        int x0=chunk.getPos().x*4,z0=chunk.getPos().z*4;
        var sampler=level.getChunkSource().randomState().sampler();
        for(int section=0;section<chunk.getSectionsCount();section++){
            int y0=chunk.getSectionYFromSectionIndex(section)*4;
            if(y0*4>scar.y()+Scar.HIGH || y0*4+15<scar.y()+Scar.LOW) continue;
            var slice=chunk.getSection(section);
            var before=slice.getBiomes();
            slice.fillBiomesFromNoise((x,y,z,climate)->{
                double dx=x*4+2-scar.x(),dz=z*4+2-scar.z(),dy=y*4+2-scar.y();
                double r=hypot(dx,dz);
                if(r>scar.biomeRadius() || dy<Scar.LOW || dy>Scar.HIGH) return before.get(x&3,y&3,z&3);
                return Scar.sea(dx/scar.scale(),dz/scar.scale())?sea:r>215*scar.scale()?edge:land;
            },sampler,x0,y0,z0);
        }
        chunk.setUnsaved(true);
        if(notify)level.getChunkSource().chunkMap.resendBiomesForChunks(List.of(chunk));
    }
    private static boolean brand(double x,double z,double r) {
        double a=atan2(z,x);
        double line=max(-z,max(.8660254*x+.5*z,-.8660254*x+.5*z));
        if(Scar.sea(x,z)) return false;
        if(abs(line-84)<.75 || abs(line-89)<.75) return true;
        if(abs(r-198)<1.1 || abs(r-208)<.9) return sin(a*13)>.04;
        if(r>200 && r<206){
            double u=a*22-floor(a*22);
            return u<.09 || abs(u-(r-200)*.093)<.065;
        }
        return abs(r-63)<.85 && cos(8*a)>-.35;
    }
    void column(ServerLevel l,LevelChunk c,int x,int z,Budget budget) {
        column(l,c,x,z,budget,null);
    }
    void column(ServerLevel l,LevelChunk c,int x,int z,Budget budget,ScarStrata strata) {
        double dx=(x+.5-scar.x())/scar.scale(),dz=(z+.5-scar.z())/scar.scale(),r=hypot(dx,dz);
        if(r>260) return;
        double d=scar.distance(dx,dz);
        boolean sea=Scar.sea(dx,dz);
        boolean detailed=materials&&work!=null;
        int seed=scar.id().hashCode();
        boolean mark=detailed?!sea&&ScarPattern.stroke(dx,dz,r,scar.phase()):brand(dx,dz,r);
        boolean fringe=d>=80 && !sea && !mark;
        if(fringe && scar.scale()==1)return;
        int y=(int)floor(scar.y());
        int high=min(l.getMaxBuildHeight()-1,y+Scar.HIGH);
        int bottom=max(l.getMinBuildHeight(),y+Scar.LOW);
        int top=c.getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15);
        if(top<bottom || high<bottom) return;
        if(detailed&&strata!=null)top=strata.clearSnow(l,c,x,z,bottom,high,top,budget);
        if(top<bottom)return;
        if(work!=null)top=ScarWater.drain(l,c,x,z,top,bottom,high,scar,sea,false,budget);
        if(top>high && d>=80 && !sea) return;
        double patch=detailed?ScarPattern.field(x,z,seed+101):0;
        boolean rooted=false;
        if(detailed&&!sea&&d>=80){
            top=ScarLandscape.canopy(l,c,x,z,top,bottom,d,seed,mark,budget);
            if(top<bottom)return;
            if(top<high)rooted=!c.getBlockState(new BlockPos(x,top+1,z)).isAir();
            if(!mark&&r>221&&patch<(r-221)/48.)return;
        }
        double band=dx*.8+dz*.6,across=dz*.8-dx*.6;
        int shelf=(int)floor(band/8);
        double p=max(0,min(1,(80-d)/56));
        boolean gap=d<=24 || (d<80 && sin(shelf*37.61+scar.phase()+floor(across/15)*1.31)<1.95*p-1);
        int floorY=gap?bottom-1:y-(int)(p*22)-1+(int)(sin(shelf*3.2)*4*p);
        int pool=0;
        if(sea){
            floorY=ScarWater.shelf(y,dx,dz);
            if(work!=null){
                pool=ScarWater.depth(dx,dz);
                if(pool>0)floorY=y-8-pool;
            }
        }
        if(d>=80 && !sea) floorY=top;
        // Rough shallow blast scars extend all the way to the shock front.
        if(fringe){
            double wave=.5+.24*sin(x*.039+scar.phase())+.26*cos(z*.052+x*.024);
            floorY=top-(int)(wave*(1+6*(260-r)/180));
        }
        if(d>24 && gap)floorY=y-10-(int)(p*31);
        if(detailed&&!sea){
            if(rooted)floorY=top;
            else if(d>24&&d<80)floorY+=(int)floor((patch-.47)*8);
            if(mark&&d>24)floorY=min(floorY,top);
        }
        if(!sea && (d>=80 || !gap)) floorY=min(floorY,top);
        floorY=min(high,max(bottom-1,floorY));
        int start=min(high,max(max(top,floorY),sea || d>39 && d<76 ? y+10 : top));
        int stop=max(bottom,sea?min(top,floorY-3):floorY);
        var pos=new BlockPos.MutableBlockPos();
        boolean opened=false;
        for(int h=start;h>=stop;h--){
            pos.set(x,h,z);
            BlockState old=c.getBlockState(pos);
            if(!old.isAir() && old.getDestroySpeed(budget==null?c:l,pos)<0) continue;
            BlockState replacement=Blocks.AIR.defaultBlockState();
            if(h<=floorY) {
                if(detailed&&!sea&&h==floorY&&!old.isAir())replacement=ScarLandscape.surface(x,z,seed,d,mark,patch);
                else if(detailed&&mark&&old.isAir())replacement=old;
                else if(mark && h==floorY) replacement=Blocks.BONE_BLOCK.defaultBlockState();
                else if(sea && work!=null) replacement=ScarWater.sealMaterial(true);
                else if(sea) replacement=(h==floorY && abs(sin(dz*.48+dx*.2))<.26?
                        Blocks.SMOOTH_QUARTZ:dx>Scar.plane(0,dz)+9?Blocks.POLISHED_BASALT:Blocks.TUFF).defaultBlockState();
                else if(!old.isAir()) replacement=Blocks.DEEPSLATE.defaultBlockState();
            } else if(pool>0 && h<=y-8) replacement=Blocks.WATER.defaultBlockState();
            else if((sea || d>39 && d<76) && h>y+7 && h<y+11 && floor(band/7)%5==0 && cos(across*.22+shelf*4.1)>.12 && sin(shelf+floor(across/24)*1.73)>.08)
                replacement=Blocks.BLACKSTONE.defaultBlockState();
            if(detailed&&!sea&&h>floorY&&h<=floorY+4&&ScarStrata.rock(old)&&replacement.isAir())opened=true;
            write(l,c,pos,old,replacement,budget);
        }
        if(detailed&&!sea&&strata!=null)strata.cut(l,c,x,z,floorY,d,patch,opened,budget);
        if(detailed&&!sea)ScarLandscape.debris(l,c,x,z,floorY,high,mark,d,seed,patch,budget);
    }
    // Forge 47: removeBlockEntity clears live entities only. Some structure pieces have BOTH
    // an instance and a queued DUMMY, so a CHECK lookup may simply return the instance.
    private static final class Deferred {
        static final java.lang.reflect.Field PENDING=
            net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(ChunkAccess.class,"f_187609_");
    }
    private static Map<?,?> pending(LevelChunk chunk){
        try{return (Map<?,?>)Deferred.PENDING.get(chunk);}
        catch(IllegalAccessException ex){throw new IllegalStateException("Cannot access queued block entities",ex);}
    }
    void discardOrphans(LevelChunk chunk){
        // Only discard impossible generation placeholders in the physical impact slab.
        // Never promote a block entity or request neighbour chunks inside the load event.
        pending(chunk).entrySet().removeIf(entry->{
            if(!(entry.getKey() instanceof BlockPos p)||!(entry.getValue() instanceof net.minecraft.nbt.CompoundTag tag)
                ||!"DUMMY".equals(tag.getString("id"))||!chunk.getPos().equals(new ChunkPos(p)))return false;
            int dy=p.getY()-(int)floor(scar.y());
            return dy>=Scar.LOW&&dy<=Scar.HIGH&&hypot(p.getX()+.5-scar.x(),p.getZ()+.5-scar.z())<=scar.radius()
                &&!chunk.getBlockState(p).hasBlockEntity();
        });
    }
    static void write(ServerLevel l,LevelChunk c,BlockPos.MutableBlockPos pos,BlockState old,BlockState replacement,Budget budget){
        int x=pos.getX(),h=pos.getY(),z=pos.getZ();
        if(old==replacement || old.isAir() && replacement.isAir()) return;
        // Remove inventories before replacement, skip neighbor cascades and item drops.
        if(old.hasBlockEntity() && old.getBlock()!=replacement.getBlock()){
            if(c.getBlockEntityNbt(pos)!=null)pending(c).remove(pos);
            c.removeBlockEntity(pos);
            if(budget==null){
                var leftover=c.getBlockEntities().remove(pos);
                if(leftover!=null)leftover.setRemoved();
            }
        }
        if(budget==null){
            // ChunkEvent.Load is inside the FULL future. LevelChunk.setBlockState
            // invokes onRemove/onPlace and may wait on that same future (e.g. chests).
            // Publish the section mutation and derived data without world lookups.
            int sx=x&15,sz=z&15;
            var section=c.getSection(c.getSectionIndex(h));
            boolean empty=section.hasOnlyAir();
            section.setBlockState(sx,h&15,sz,replacement);
            for(var entry:c.getHeightmaps())entry.getValue().update(sx,h,sz,replacement);
            var light=l.getChunkSource().getLightEngine();
            if(empty!=section.hasOnlyAir())light.updateSectionStatus(pos.immutable(),!empty);
            c.getSkyLightSources().update(c,sx,h,sz);
            light.checkBlock(pos.immutable());
            l.onBlockStateChange(pos.immutable(),old,replacement);
            return;
        }
        l.setBlock(pos,replacement,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS);
        budget.changes++;
    }
}
