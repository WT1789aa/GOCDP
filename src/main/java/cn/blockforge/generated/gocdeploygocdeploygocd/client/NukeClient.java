package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraft.item.Item;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;

@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID,value=Side.CLIENT)
public final class NukeClient {
    @SubscribeEvent public static void models(ModelRegistryEvent event){
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(NukeRegistry.NUKE),0,new ModelResourceLocation(NukeRegistry.NUKE.getRegistryName(),"inventory"));
    }
    private NukeClient(){}
}
