package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(GeneratedMod.MOD_ID)
public final class GeneratedMod {
    public static final String MOD_ID = "gocdeploy_gocdeploy_gocd";

    public GeneratedMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, RitualConfig.COMMON);
        container.registerConfig(ModConfig.Type.CLIENT, RitualConfig.CLIENT);
        NukeRegistry.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> {
            var registrar = event.registrar("1");
            NukeNetwork.register(registrar);
            RitualNetwork.register(registrar);
        });
        // 客户端专用注册只在客户端执行，服务端不会加载这些类。
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            cn.blockforge.generated.gocdeploygocdeploygocd.client.ClientBootstrap.register(modBus);
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
