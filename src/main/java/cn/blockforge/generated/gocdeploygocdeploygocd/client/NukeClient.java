package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeMenu;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeNetwork;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class NukeClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(NukeRegistry.NUKE_MENU.get(), NukeScreen::new);
            NukeNetwork.clientReceiver = snapshot -> {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null && minecraft.player.containerMenu instanceof NukeMenu menu
                        && menu.containerId == snapshot.container()) {
                    menu.clientSnapshot = snapshot;
                    menu.clientUpdate++;
                }
            };
        });
    }
    @SubscribeEvent public static void registerModels(ModelEvent.RegisterGeometryLoaders event) {
        event.register("nuke_bbmodel", new NukeModelLoader());
    }
    private NukeClient() { }
}
