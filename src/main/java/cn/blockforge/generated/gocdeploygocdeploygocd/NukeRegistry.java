package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;

@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID)
public final class NukeRegistry implements IGuiHandler {
    public static final NukeBlock NUKE=new NukeBlock();
    @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event){event.getRegistry().register(NUKE);GameRegistry.registerTileEntity(NukeBlockEntity.class,new ResourceLocation(GeneratedMod.MOD_ID,"goc_nuke"));}
    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event){event.getRegistry().register(new ItemBlock(NUKE).setRegistryName(NUKE.getRegistryName()));}
    public static void register(){NetworkRegistry.INSTANCE.registerGuiHandler(GeneratedMod.instance,new NukeRegistry());NukeNetwork.register();}
    @Override public Object getServerGuiElement(int id,net.minecraft.entity.player.EntityPlayer player,net.minecraft.world.World world,int x,int y,int z){
        BlockPos pos=new BlockPos(x,y,z);net.minecraft.tileentity.TileEntity entity=world.getTileEntity(pos);
        return id==0&&entity instanceof NukeBlockEntity?new NukeMenu(player.inventory,pos,(NukeBlockEntity)entity):null;
    }
    @Override public Object getClientGuiElement(int id,net.minecraft.entity.player.EntityPlayer player,net.minecraft.world.World world,int x,int y,int z){return GeneratedMod.proxy.terminal(player,new BlockPos(x,y,z));}
}
