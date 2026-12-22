package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.*;

/** Ordinary saved blocks only. No ticking block entities, leaf decay, falling ash or fire spread. */
public final class ScarBlocks {
    private static final Map<String,RegistryObject<Block>> blocks=new LinkedHashMap<>();
    private static final String[] wood={"oak","spruce","birch","jungle","acacia","dark_oak","mangrove","cherry","bamboo"};
    private static final Map<Block,Block> logs=new IdentityHashMap<>();
    private static BlockBehaviour.Properties stone(){
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.2f,6).sound(SoundType.DEEPSLATE);
    }
    static void register(DeferredRegister<Block> bank,DeferredRegister<Item> items){
        for(String s:wood)add(bank,items,"burnt_"+s+"_log",()->new RotatedPillarBlock(stone().strength(1.3f).sound(SoundType.WOOD)));
        add(bank,items,"burnt_leaves",()->new Block(stone().strength(.14f).noOcclusion().sound(SoundType.GRASS)));
        add(bank,items,"charred_planks",()->new Block(stone().strength(1.2f).sound(SoundType.WOOD)));
        add(bank,items,"ash",Ash::new);
        add(bank,items,"ash_block",()->new Block(stone().strength(.38f).sound(SoundType.SAND)));
        add(bank,items,"scorched_soil",()->new Block(stone().strength(.61f).sound(SoundType.GRAVEL)));
        for(String s:new String[]{"meltrock","rift_rock","eroded_space"})add(bank,items,s,()->new Block(stone()));
        for(String s:new String[]{"extinction_rock","tideless_siltstone"})
            add(bank,items,s,()->new Block(stone().requiresCorrectToolForDrops()));
        add(bank,items,"ritual_ember",()->new Relic(9));
        add(bank,items,"seal_remnant",()->new Relic(12));
        add(bank,items,"crystal_remnant",()->new Relic(14));
    }
    private static void add(DeferredRegister<Block> bank,DeferredRegister<Item> items,String name,Supplier<Block> create){
        var entry=bank.register(name,create);
        blocks.put(name,entry);
        items.register(name,()->new BlockItem(entry.get(),new Item.Properties()));
    }
    public static Block block(String name){return blocks.get(name).get();}
    static BlockState state(String name){return block(name).defaultBlockState();}
    static BlockState log(BlockState old){
        Block mapped=logs.get(old.getBlock());
        if(mapped==null){
            var key=ForgeRegistries.BLOCKS.getKey(old.getBlock());
            String path=key==null?"":key.getPath().replace("stripped_","");
            mapped=block("burnt_oak_log");
            for(String species:wood)if(path.startsWith(species+"_")){mapped=block("burnt_"+species+"_log");break;}
            logs.put(old.getBlock(),mapped);
        }
        var axis=BlockStateProperties.AXIS;
        return old.hasProperty(axis)?mapped.defaultBlockState().setValue(axis,old.getValue(axis)):mapped.defaultBlockState();
    }
    static final class Ash extends SnowLayerBlock {
        Ash(){super(stone().strength(.12f).sound(SoundType.SAND).noOcclusion());}
        @Override public void stepOn(Level level,BlockPos pos,BlockState state,Entity entity){
            if(level.isClientSide && entity.getDeltaMovement().horizontalDistanceSqr()>.001 && level.random.nextInt(4)==0)
                level.addParticle(ParticleTypes.ASH,entity.getX(),entity.getY()+.13,entity.getZ(),0,.025,0);
        }
    }
    static final class Relic extends Block {
        Relic(int light){
            super(stone().lightLevel(s->s.getValue(BlockStateProperties.LIT)?light:0)
                .emissiveRendering((s,l,p)->s.getValue(BlockStateProperties.LIT)));
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT,true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            b.add(BlockStateProperties.LIT);
        }
        @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource r){
            if(s.getValue(BlockStateProperties.LIT)&&r.nextInt(5)==0&&l.isEmptyBlock(p.above()))
                l.addParticle(ParticleTypes.ENCHANT,p.getX()+r.nextDouble(),p.getY()+1.1,p.getZ()+r.nextDouble(),0,.9,0);
        }
    }
}
