package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeMenu;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeNetwork;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public final class NukeClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        // 核弹模型含镂空贴图，方块层必须走 cutout；这项设置只能在客户端加载期间调用。
        ItemBlockRenderTypes.setRenderLayer(NukeRegistry.NUKE.get(), ChunkSectionLayer.CUTOUT);
        event.enqueueWork(() -> {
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
    @SubscribeEvent public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(NukeRegistry.NUKE_MENU.get(), NukeScreen::new);
    }
    @SubscribeEvent public static void registerModels(ModelEvent.RegisterLoaders event) {
        event.register(GeneratedMod.id("nuke_bbmodel"), new NukeModelLoader());
    }
    private NukeClient() { }
}
