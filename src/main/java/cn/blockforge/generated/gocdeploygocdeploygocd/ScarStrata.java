package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.Tags;
import static java.lang.Math.*;

/** One chunk of cut heights, never a reference to the chunk or the level. */
final class ScarStrata {
    private static final int NONE=Integer.MIN_VALUE;
    private final int[] cuts=new int[256];
    private final BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
    private long snowy;
    private boolean checked;
    int cursor;
    ScarStrata(){reset();}
    void reset(){Arrays.fill(cuts,NONE);checked=false;cursor=0;}
    void save(net.minecraft.nbt.CompoundTag t){
        t.putIntArray("Cuts",cuts.clone());
        t.putInt("Lining",cursor);
    }
    void restore(net.minecraft.nbt.CompoundTag t){
        int[] heights=t.getIntArray("Cuts");
        if(heights.length==256){
            System.arraycopy(heights,0,cuts,0,256);
            cursor=max(0,min(256,t.getInt("Lining")));
        }
    }
    static int depth(double d,double patch){
        int lo=d<38?8:d<80?4:2;
        return lo+min(lo==2?2:4,(int)(patch*(lo==2?3:5)));
    }
    static boolean small(int west,int east,int north,int south){
        return min(min(west,east),min(north,south))>0 && west+east<=4 && north+south<=4;
    }
    static boolean rock(BlockState s){
        return !s.isAir()&&!s.hasBlockEntity() && (s.is(BlockTags.BASE_STONE_OVERWORLD)
            ||s.is(Blocks.DIRT)||s.is(Blocks.COARSE_DIRT)||s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.PODZOL)
            ||s.is(Blocks.GRAVEL)||s.is(Blocks.SAND)||s.is(Blocks.RED_SAND)||s.is(Blocks.SANDSTONE)
            ||s.is(Blocks.CLAY)||s.is(Blocks.CALCITE)||s.is(Blocks.DRIPSTONE_BLOCK)
            ||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)||s.is(Tags.Blocks.ORES));
    }
    private static boolean snow(BlockState s){
        return s.is(Blocks.SNOW)||s.is(Blocks.SNOW_BLOCK)||s.is(Blocks.POWDER_SNOW)
            ||s.hasProperty(BlockStateProperties.SNOWY)&&s.getValue(BlockStateProperties.SNOWY);
    }
    // Skip whole sections using their palettes. The thin ash block also subclasses SnowLayerBlock.
    int clearSnow(ServerLevel l,LevelChunk c,int x,int z,int low,int high,int top,ScarTerrain.Budget b){
        if(!checked){
            snowy=0;
            for(int i=c.getSectionIndex(low);i<=c.getSectionIndex(high);i++){
                var section=c.getSection(i);
                if(!section.hasOnlyAir()&&section.maybeHas(ScarStrata::snow))snowy|=1L<<i;
            }
            checked=true;
        }
        if(snowy==0)return top;
        boolean changed=false;
        for(int y=min(high,top);y>=low;){
            int last=max(low,y&~15);
            if((snowy&(1L<<c.getSectionIndex(y)))==0){y=last-1;continue;}
            for(;y>=last;y--){
                BlockState s=c.getBlockState(pos.set(x,y,z));
                if(!snow(s))continue;
                BlockState to=s.is(Blocks.SNOW)?Blocks.AIR.defaultBlockState():
                    s.hasProperty(BlockStateProperties.SNOWY)?s.setValue(BlockStateProperties.SNOWY,false):
                    ScarBlocks.state("ash_block");
                ScarTerrain.write(l,c,pos,s,to,b);
                changed=true;
            }
        }
        return changed?c.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,x&15,z&15):top;
    }

    private static int slot(int x,int z){return (x&15)+16*(z&15);}
    private static boolean inside(LevelChunk c,int x,int z){
        return (x>>4)==c.getPos().x && (z>>4)==c.getPos().z;
    }
    void cut(ServerLevel l,LevelChunk c,int x,int z,int floor,double d,double patch,boolean opened,ScarTerrain.Budget b){
        if(floor<c.getMinBuildHeight())return;
        int i=slot(x,z);
        BlockState s=c.getBlockState(pos.set(x,floor,z));
        cuts[i]=floor*2;
        if(s.isAir()){
            // Only holes with a removed natural roof are candidates for closure.
            if(opened)cuts[i]|=1;
            return;
        }
        int count=depth(d,patch);
        BlockState lining=lining(d,patch);
        for(int h=floor;h>floor-count&&h>=c.getMinBuildHeight();h--){
            s=c.getBlockState(pos.set(x,h,z));
            if(h==floor&&!rock(s)){
                if(s.hasBlockEntity()||s.is(Blocks.BEDROCK)||!s.getFluidState().isEmpty()||d<=24)break;
                continue; // keep the designed surface, markings and relics
            }
            if(!rock(s))break;
            ScarTerrain.write(l,c,pos,s,lining,b);
        }
    }
    private static BlockState lining(double d,double patch){
        return ScarBlocks.state(d<29+7*patch?"extinction_rock":d<46?"eroded_space":d<111?"meltrock":"scorched_soil");
    }
    // Do not count a newly placed cap as support. Negative coordinates use arithmetic shifts.
    private int support(LevelChunk c,int x,int y,int z,int dx,int dz){
        for(int k=1;k<=3;k++){
            x+=dx;z+=dz;
            if(!inside(c,x,z))return 0;
            int cut=cuts[slot(x,z)];
            if(cut==NONE||(cut>>1)<y)return 0;
            if((cut&1)!=0){
                if((cut>>1)!=y)return 0;
                continue;
            }
            if(!c.getBlockState(pos.set(x,y,z)).isSolid()||!c.getBlockState(pos.set(x,y-1,z)).isSolid())return 0;
            return k;
        }
        return 0;
    }
    private static final int[] DX={-1,1,0,0},DZ={0,0,-1,1};
    void finish(ServerLevel l,LevelChunk c,Scar a,int i,ScarTerrain.Budget b){
        int cut=cuts[i];
        if(cut==NONE)return;
        int x=c.getPos().getMinBlockX()+(i&15),z=c.getPos().getMinBlockZ()+(i>>4);
        int y=cut>>1;
        int minY=c.getMinBuildHeight();
        if(y<minY||y>=c.getMaxBuildHeight())return;
        double d=a.localDistance(x+.5-a.x(),z+.5-a.z());
        double patch=ScarPattern.field(x,z,a.id().hashCode()+101);
        BlockState material=lining(d,patch);
        boolean hole=(cut&1)!=0;
        if(hole&&y>minY&&c.getBlockState(pos.set(x,y,z)).isAir()&&c.getBlockState(pos.setY(y-1)).isAir()
            &&small(support(c,x,y,z,-1,0),support(c,x,y,z,1,0),support(c,x,y,z,0,-1),support(c,x,y,z,0,1))
            &&l.getEntities((net.minecraft.world.entity.Entity)null,new AABB(x,y-1,z,x+1,y+1,z+1)).isEmpty()){
            for(int h=y-1;h<=y;h++){
                BlockState s=c.getBlockState(pos.set(x,h,z));
                ScarTerrain.write(l,c,pos,s,material,b);
            }
            return;
        }
        if(hole){
            // Follow only this newly exposed mouth, never flood-fill a cave network.
            int low=max(minY,y-(d<80?24:12));
            for(int h=y;h>=low;h--){
                BlockState s=c.getBlockState(pos.set(x,h,z));
                if(!s.isAir()){
                    paint(l,c,x,h,z,0,-1,0,3,material,b);
                    break;
                }
                for(int k=0;k<4;k++){
                    int xx=x+DX[k],zz=z+DZ[k];
                    if(!inside(c,xx,zz))continue;
                    paint(l,c,xx,h,zz,DX[k],0,DZ[k],2,material,b);
                    if(c.getBlockState(pos.set(xx,h,zz)).isAir()&&h<y)
                        paint(l,c,xx,h+1,zz,0,1,0,2,material,b);
                }
            }
        }
        // A vertical cut can expose much more than the thickness of the upper soil.
        for(int k=0;k<4;k++){
            int dx=DX[k],dz=DZ[k],xx=x+dx,zz=z+dz;
            if(!inside(c,xx,zz))continue;
            int next=cuts[slot(xx,zz)]>>1;
            if(next<=y+1)continue;
            for(int h=y+1;h<next;h++)
                if(c.getBlockState(pos.set(x,h,z)).isAir())
                    paint(l,c,xx,h,zz,dx,0,dz,2,material,b);
        }
    }
    private void paint(ServerLevel l,LevelChunk c,int x,int y,int z,int dx,int dy,int dz,int n,BlockState to,ScarTerrain.Budget b){
        for(int j=0;j<n;j++,x+=dx,y+=dy,z+=dz){
            if(!inside(c,x,z)||cuts[slot(x,z)]==NONE||y<c.getMinBuildHeight()||y>=c.getMaxBuildHeight())break;
            BlockState s=c.getBlockState(pos.set(x,y,z));
            if(!rock(s))break;
            ScarTerrain.write(l,c,pos,s,to,b);
        }
    }
}
