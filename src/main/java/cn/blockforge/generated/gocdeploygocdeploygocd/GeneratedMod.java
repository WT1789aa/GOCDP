package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(GeneratedMod.MOD_ID)
public final class GeneratedMod {
    public static final String MOD_ID = "gocdeploy_gocdeploy_gocd";

    public GeneratedMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, RitualConfig.COMMON);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, RitualConfig.CLIENT);
        ScarData.register();
        RitualNetwork.register();
        NukeRegistry.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
    }
}
