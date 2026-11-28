package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID)
public final class LegacySounds {
    public static final SoundEvent AMETHYST_BLOCK_CHIME=create("block.amethyst_block.chime");
    public static final SoundEvent BEACON_ACTIVATE=create("block.beacon.activate");
    public static final SoundEvent BEACON_POWER_SELECT=create("block.beacon.power_select");
    public static final SoundEvent BEACON_AMBIENT=create("block.beacon.ambient");
    public static final SoundEvent WARDEN_SONIC_BOOM=create("entity.warden.sonic_boom");
    private static SoundEvent create(String name){ResourceLocation id=new ResourceLocation(GeneratedMod.MOD_ID,name);return new SoundEvent(id).setRegistryName(id);}
    @SubscribeEvent public static void register(RegistryEvent.Register<SoundEvent> event){event.getRegistry().registerAll(AMETHYST_BLOCK_CHIME,BEACON_ACTIVATE,BEACON_POWER_SELECT,BEACON_AMBIENT,WARDEN_SONIC_BOOM);}
    private LegacySounds(){}
}
