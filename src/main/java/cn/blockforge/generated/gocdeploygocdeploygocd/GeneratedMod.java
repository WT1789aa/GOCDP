package cn.blockforge.generated.gocdeploygocdeploygocd;
import net.minecraftforge.fml.common.Mod;
@Mod(modid = GeneratedMod.MOD_ID, name = "GOC奇术打击", version = "1.0.0", useMetadata = true)
public final class GeneratedMod {
    public static final String MOD_ID = "gocdeploy_gocdeploy_gocd";
    @net.minecraftforge.fml.common.SidedProxy(clientSide = "cn.blockforge.generated.gocdeploygocdeploygocd.client.ClientProxy", serverSide = "cn.blockforge.generated.gocdeploygocdeploygocd.CommonProxy")
    public static CommonProxy proxy;
    @Mod.Instance(MOD_ID) public static GeneratedMod instance;
    @Mod.EventHandler public void preInit(net.minecraftforge.fml.common.event.FMLPreInitializationEvent event) {
        RitualConfig.load(event.getSuggestedConfigurationFile());
        RitualNetwork.register();
        NukeRegistry.register();
        proxy.preInit();
    }
    @Mod.EventHandler public void init(net.minecraftforge.fml.common.event.FMLInitializationEvent event) { proxy.init(); }
    @Mod.EventHandler public void starting(net.minecraftforge.fml.common.event.FMLServerStartingEvent event) {
        event.registerServerCommand(new RitualCommand(false));
        event.registerServerCommand(new RitualCommand(true));
    }
    @Mod.EventHandler public void stopping(net.minecraftforge.fml.common.event.FMLServerStoppingEvent event) {
        RitualServer.stopping(net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance());
    }
    @Mod.EventHandler public void stopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent event) { RitualServer.stopped(); }
}
