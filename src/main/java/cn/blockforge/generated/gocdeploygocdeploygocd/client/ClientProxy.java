package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.CommonProxy;
import net.minecraft.client.Minecraft;

public final class ClientProxy extends CommonProxy {
    @Override public void receive(Runnable task) { Minecraft.getMinecraft().addScheduledTask(task); }
    @Override public void preInit() {
        net.minecraftforge.client.model.ModelLoaderRegistry.registerLoader(new NukeModelLoader());
    }
    @Override public void init() {
        RitualClient.setup();
        cn.blockforge.generated.gocdeploygocdeploygocd.NukeNetwork.clientReceiver = packet -> {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player != null && mc.player.openContainer instanceof cn.blockforge.generated.gocdeploygocdeploygocd.NukeMenu
                    && mc.player.openContainer.windowId == packet.container()) {
                cn.blockforge.generated.gocdeploygocdeploygocd.NukeMenu menu = (cn.blockforge.generated.gocdeploygocdeploygocd.NukeMenu) mc.player.openContainer;
                menu.clientSnapshot = packet; menu.clientUpdate++;
            }
        };
    }
    @Override public Object terminal(net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.math.BlockPos pos) {
        return new NukeScreen(new cn.blockforge.generated.gocdeploygocdeploygocd.NukeMenu(player.inventory, pos, null));
    }
}
