package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import static java.lang.Math.*;
import static cn.blockforge.generated.gocdeploygocdeploygocd.ScarPattern.*;

final class ScarLandscape {
    private ScarLandscape(){}
    /** A single pass down the canopy. Use the original ground, never a treetop, for relief and ash. */
    static int canopy(ServerLevel l,LevelChunk c,int x,int z,int top,int low,double d,int seed,
                      boolean mark,ScarTerrain.Budget b){
        var pos=new BlockPos.MutableBlockPos();
        int ground=top;
        double severity=min(1,max(0,(262-d)/109));
        double burn=field(x,z,seed);
        boolean charred=mark||burn<.23+.85*severity;
        for(;ground>=low;ground--){
            pos.set(x,ground,z);
            var s=c.getBlockState(pos);
            if(s.isAir())continue;
            boolean log=s.is(BlockTags.LOGS)||s.is(Blocks.BAMBOO_BLOCK)||s.is(Blocks.STRIPPED_BAMBOO_BLOCK);
            boolean leaf=s.is(BlockTags.LEAVES);
            boolean plank=s.is(BlockTags.PLANKS);
            if(!log&&!leaf&&!plank&&!s.is(Blocks.SNOW)&&!(s.getBlock() instanceof BushBlock)
                &&!s.is(Blocks.VINE)&&!s.is(Blocks.BAMBOO)&&!s.is(Blocks.SUGAR_CANE))break;
            if(s.hasBlockEntity()||(!charred&&!s.is(Blocks.SNOW)))continue;
            var next=Blocks.AIR.defaultBlockState();
            if(log)next=ScarBlocks.log(s);
            if(plank)next=ScarBlocks.state("charred_planks");
            if(leaf&&grain(x,z,seed+ground*103)>.1+severity*.66)next=ScarBlocks.state("burnt_leaves");
            ScarTerrain.write(l,c,pos,s,next,b);
        }
        return ground;
    }
    static BlockState surface(int x,int z,int seed,double d,boolean mark,double patch){
        double fleck=grain(x,z,seed);
        if(mark){
            String id=d>150?"crystal_remnant":fleck<.15?"ritual_ember":"seal_remnant";
            return ScarBlocks.state(id).setValue(BlockStateProperties.LIT,lit(x,z,seed));
        }
        if(d<29+7*patch)return ScarBlocks.state("extinction_rock");
        if(d<38||d<52&&patch>.54)return ScarBlocks.state("eroded_space");
        if(d<111){
            double vein=sin(x*.114+z*.043+patch*5.);
            return ScarBlocks.state(abs(vein)<.062&&fleck>.26?"rift_rock":"meltrock");
        }
        if(patch<.19)return ScarBlocks.state("ash_block");
        if(d<170&&patch>.75)return ScarBlocks.state("meltrock");
        return ScarBlocks.state("scorched_soil");
    }
    static void debris(ServerLevel l,LevelChunk c,int x,int z,int floor,int high,boolean mark,
                       double d,int seed,double patch,ScarTerrain.Budget b){
        if(floor>=high||floor<l.getMinBuildHeight())return;
        double fleck=grain(x,z,seed+55);
        int h=floor+1;
        BlockState target;
        if(mark&&fleck>.991){
            h+=2+(int)(patch*6);
            target=ScarBlocks.state(d>150?"crystal_remnant":"ritual_ember")
                    .setValue(BlockStateProperties.LIT,fleck>.998);
        }else if(!mark&&d>87&&patch+.23*fleck<.52&&d<254){
            target=ScarBlocks.state("ash").setValue(SnowLayerBlock.LAYERS,1+(int)(6*(.52-patch)+fleck));
        }else return;
        if(h>high)return;
        var p=new BlockPos.MutableBlockPos(x,floor,z);
        if(c.getBlockState(p).getBlock()!=surface(x,z,seed,d,mark,patch).getBlock())return;
        p.setY(h);
        BlockState old=c.getBlockState(p);
        if(old.isAir())ScarTerrain.write(l,c,p,old,target,b);
    }
}
