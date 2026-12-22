package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import static java.lang.Math.*;

/** Column-local, also safe while a FULL chunk is still in its load callback. */
final class ScarWater {
    static BlockState sealMaterial(boolean sea){
        return sea?ScarBlocks.state("tideless_siltstone"):Blocks.STONE.defaultBlockState();
    }
    // Read only the palette already returned by the full-chunk status probe.
    // Unknown storage formats always fall back to inspecting the actual chunk.
    static boolean needsRepair(net.minecraft.nbt.CompoundTag tag,net.minecraft.world.level.ChunkPos p,Scar a){
        double x=p.getMiddleBlockX()-a.x(),z=p.getMiddleBlockZ()-a.z();
        if(hypot(x,z)>a.radius()+12)return false;
        double u=x/a.scale(),v=z/a.scale();
        if(abs(v)<83&&abs(u-Scar.plane(0,v))<31)return true;
        var sections=tag.getList("sections",net.minecraft.nbt.Tag.TAG_COMPOUND);
        if(sections.isEmpty())return true;
        for(int i=0;i<sections.size();i++){
            var sec=sections.getCompound(i);
            int y=sec.getByte("Y")*16;
            if(y+15<floor(a.y())+Scar.LOW||y>floor(a.y())+Scar.HIGH)continue;
            if(!sec.contains("block_states"))continue;
            var states=sec.getCompound("block_states").getList("palette",net.minecraft.nbt.Tag.TAG_COMPOUND);
            if(states.isEmpty())return true;
            for(int n=0;n<states.size();n++){
                var state=states.getCompound(n);
                String name=state.getString("Name");
                if(name.contains("coral")||name.contains("kelp")||name.contains("seagrass")
                    ||name.equals("minecraft:water")||name.equals("minecraft:bubble_column")
                    ||name.equals("minecraft:sea_pickle")||name.equals("minecraft:lily_pad")
                    ||name.equals("minecraft:ice")||name.equals("minecraft:frosted_ice")
                    ||state.contains("Properties")&&"true".equals(state.getCompound("Properties").getString("waterlogged")))return true;
            }
        }
        return false;
    }

    // Recheck both sides once the second chunk is present. No forced neighbour loads.
    static void sealEdges(ServerLevel l,LevelChunk c,ScarWork job,ScarTerrain.Budget budget){
        Scar a=job.a;
        int x0=c.getPos().getMinBlockX(),z0=c.getPos().getMinBlockZ();
        for(var dir:net.minecraft.core.Direction.Plane.HORIZONTAL){
            int sx=dir.getStepX(),sz=dir.getStepZ();
            int index=job.index(c.getPos().x+sx,c.getPos().z+sz);
            if(index<0||!job.done.get(index))continue;
            var other=l.getChunkSource().getChunkNow(c.getPos().x+sx,c.getPos().z+sz);
            if(other==null)continue;
            for(int n=0;n<16;n++){
                int x=x0+(sx==0?n:sx>0?15:0),z=z0+(sz==0?n:sz>0?15:0);
                int left=c.getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15);
                int right=other.getHeight(Heightmap.Types.WORLD_SURFACE,(x+sx)&15,(z+sz)&15);
                if(left>right+2)seal(l,c,x,z,right,left,a,budget,job.createsTerrain());
                if(right>left+2)seal(l,other,x+sx,z+sz,left,right,a,budget,job.createsTerrain());
            }
        }
    }
    private static void seal(ServerLevel l,LevelChunk c,int x,int z,int open,int top,Scar a,ScarTerrain.Budget b,boolean fresh){
        double u=(x+.5-a.x())/a.scale(),v=(z+.5-a.z())/a.scale();
        if(u*u+v*v>Scar.OUTER*Scar.OUTER||Scar.sea(u,v)&&depth(u,v)>0)return;
        int y=(int)floor(a.y());
        var pos=new BlockPos.MutableBlockPos();
        // Only extend an existing blast crust down a newly exposed seam. Water repair must
        // never repaint ordinary rock on a rebuilt bank.
        var cap=c.getBlockState(pos.set(x,top,z));
        boolean sea=Scar.sea(u,v);
        boolean line=fresh&&(sea?cap.is(ScarBlocks.block("tideless_siltstone")):
            cap.is(ScarBlocks.block("meltrock"))||cap.is(ScarBlocks.block("extinction_rock"))
            ||cap.is(ScarBlocks.block("eroded_space"))||cap.is(ScarBlocks.block("scorched_soil")));
        for(int h=max(open+1,y+Scar.LOW);h<=min(top,y+Scar.HIGH);h++){
            pos.set(x,h,z);
            var s=c.getBlockState(pos);
            if(top>open+4&&(s.is(Blocks.WATER)||s.is(Blocks.BUBBLE_COLUMN)||plant(s)))
                ScarTerrain.write(l,c,pos,s,sealMaterial(sea),b);
            else if(line&&ScarStrata.rock(s))ScarTerrain.write(l,c,pos,s,cap,b);
        }
    }
    static int shelf(int y,double x,double z){
        return y-5+(int)floor(2*sin(.09*z))+(x>Scar.plane(0,z)+9?10:0);
    }
    // All pools share one water line, strictly below the lowest surrounding rock.
    static int depth(double x,double z){
        double u=x-Scar.plane(0,z);
        if(abs(u)>14 || abs(z)>70)return 0;
        double a=(u+4+2*sin(.21*z))/7, b=(abs(z)-38)/16;
        double q=1-a*a-b*b+.09*sin(x*1.8+z)*cos(z*.64);
        return q<=0?0:min(6,1+(int)(5*q));
    }
    private static boolean plant(BlockState s){
        return s.is(Blocks.KELP)||s.is(Blocks.KELP_PLANT)||s.is(Blocks.SEAGRASS)
            ||s.is(Blocks.TALL_SEAGRASS)||s.is(Blocks.SEA_PICKLE)||s.is(Blocks.LILY_PAD)
            ||s.is(BlockTags.CORALS)||s.is(BlockTags.WALL_CORALS)||s.is(BlockTags.CORAL_PLANTS)
            ||s.getBlock() instanceof BaseCoralPlantTypeBlock;
    }
    private static boolean bed(BlockState s){
        return s.is(Blocks.SAND)||s.is(Blocks.RED_SAND)||s.is(Blocks.GRAVEL)||s.is(Blocks.CLAY)
            ||s.is(Blocks.DIRT)||s.is(Blocks.MUD)||s.is(Blocks.TUFF)||s.is(Blocks.POLISHED_BASALT)
            ||s.is(Blocks.SMOOTH_QUARTZ)||s.is(Blocks.DEEPSLATE)||s.is(BlockTags.CORAL_BLOCKS);
    }
    private static boolean legacyCap(BlockState s){
        return s.is(Blocks.DEEPSLATE)||s.is(Blocks.TUFF)||s.is(Blocks.SMOOTH_QUARTZ)
            ||s.is(Blocks.POLISHED_BASALT)||s.is(Blocks.BONE_BLOCK)||s.is(Blocks.BLACKSTONE);
    }
    static void clean(ServerLevel l,LevelChunk c,int x,int z,Scar a,ScarTerrain.Budget budget){
        double dx=(x+.5-a.x())/a.scale(),dz=(z+.5-a.z())/a.scale();
        if(dx*dx+dz*dz>Scar.OUTER*Scar.OUTER)return;
        int y=(int)floor(a.y());
        drain(l,c,x,z,c.getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15),
            max(l.getMinBuildHeight(),y+Scar.LOW),min(l.getMaxBuildHeight()-1,y+Scar.HIGH),
            a,Scar.sea(dx,dz),true,budget);
    }
    static int drain(ServerLevel l,LevelChunk c,int x,int z,int top,int low,int high,
                     Scar a,boolean sea,boolean repair,ScarTerrain.Budget budget){
        if(top<low)return top;
        int y=(int)floor(a.y());
        double dx=x+.5-a.x(),dz=z+.5-a.z();
        double limit=a.radius()-1.5;
        boolean rim=dx*dx+dz*dz>=limit*limit;
        double u=dx/a.scale(),v=dz/a.scale();
        int pool=sea&&repair?depth(u,v):0, shelf=sea?shelf(y,u,v):0;
        var pos=new BlockPos.MutableBlockPos();
        int cover=0,ground=top;
        boolean wet=false,cap=false,changed=false;
        for(int h=min(high,top);h>=low;h--){
            pos.set(x,h,z);
            var s=c.getBlockState(pos);
            if(s.isAir())continue;
            boolean fluid=s.getFluidState().is(FluidTags.WATER);
            boolean ice=s.is(Blocks.ICE)||s.is(Blocks.FROSTED_ICE);
            boolean marine=plant(s);
            boolean old=repair&&legacyCap(s);
            if(!fluid&&!ice&&!marine){
                if(old && cover==0)cap=true;
                if(sea&&repair&&bed(s)&&(wet || (h<=shelf&&h>=shelf-3&&old))){
                    ScarTerrain.write(l,c,pos,s,sealMaterial(true),budget);
                }
                wet=false;
                // Look through thin terrain, legacy crusts and floating remains. A thick
                // intact rock ceiling protects aquifers below the cut.
                if(!old&&!s.is(BlockTags.LEAVES)&&!s.is(BlockTags.LOGS)&&s.blocksMotion())cover++;
                if(cover>=4 && (!sea||h<min(shelf-3,l.getSeaLevel()-1)))break;
                continue;
            }
            if(pool>0&&h<=y-8&&h>y-8-pool&&s.is(Blocks.WATER)&&s.getFluidState().isSource())continue;
            BlockState next;
            if(marine||ice||s.is(Blocks.WATER)||s.is(Blocks.BUBBLE_COLUMN)){
                next=rim || (cap&&h<=l.getSeaLevel()-1) ? sealMaterial(sea) : Blocks.AIR.defaultBlockState();
                wet=true;
            }else if(s.hasProperty(BlockStateProperties.WATERLOGGED)){
                next=s.setValue(BlockStateProperties.WATERLOGGED,false);
            }else continue;
            if(s.hasBlockEntity()&&next.getBlock()!=s.getBlock())continue;
            ScarTerrain.write(l,c,pos,s,next,budget);
            changed=true;
        }
        if(changed)ground=c.getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15);
        return ground;
    }
}
