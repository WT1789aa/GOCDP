package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.network.play.server.SPacketTimeUpdate;
import net.minecraft.network.play.server.SPacketChangeGameState;

/** 全服共享环境控制，保持原有游戏规则。 */
public final class RitualEnvironment {
    private static final RitualAtmosphere<UUID> CLOCK=new RitualAtmosphere<>();
    private static final RitualWeather<UUID> WEATHER=new RitualWeather<>();
    private static boolean controlling;
    public static void start(MinecraftServer server,UUID id,long now,boolean weather){
        CLOCK.start(id,now,server.getWorld(0).getWorldTime()); WEATHER.start(id,now,weather); tick(server,now);
    }
    public static void remove(UUID id){CLOCK.remove(id);WEATHER.remove(id);}
    public static void tick(MinecraftServer server,long now){
        CLOCK.tick(now); updateWeather(server,now);
        if(!CLOCK.active()){if(controlling)release(server);return;}
        controlling=true;
        long day=CLOCK.dayTime(now);
        for(WorldServer world:net.minecraftforge.common.DimensionManager.getWorlds()){
            world.setWorldTime(day);
            server.getPlayerList().sendPacketToAllPlayersInDimension(new SPacketTimeUpdate(world.getTotalWorldTime(),day,false),world.provider.getDimension());
        }
    }
    private static void updateWeather(MinecraftServer server,long now){
        RitualWeather.Change change=WEATHER.tick(now);
        net.minecraft.world.storage.WorldInfo info=server.getWorld(0).getWorldInfo();
        switch(change){
            case START: case HOLD:
                info.setCleanWeatherTime(0);info.setRainTime(RitualSequence.IMPACT_TICK+20);info.setThunderTime(RitualSequence.IMPACT_TICK+20);info.setRaining(true);info.setThundering(true);
                if(change==RitualWeather.Change.START)visuals(server,true); break;
            case RELEASE:
                info.setCleanWeatherTime(6000);info.setRainTime(0);info.setThunderTime(0);info.setRaining(false);info.setThundering(false);visuals(server,false);break;
            default: break;
        }
    }
    private static void visuals(MinecraftServer server,boolean rain){
        float strength=rain?1:0;
        for(WorldServer world:net.minecraftforge.common.DimensionManager.getWorlds()){
            if(!world.provider.hasSkyLight())continue;
            world.setRainStrength(strength);world.setThunderStrength(strength);
            int dim=world.provider.getDimension();
            server.getPlayerList().sendPacketToAllPlayersInDimension(new SPacketChangeGameState(rain?1:2,0),dim);
            server.getPlayerList().sendPacketToAllPlayersInDimension(new SPacketChangeGameState(7,strength),dim);
            server.getPlayerList().sendPacketToAllPlayersInDimension(new SPacketChangeGameState(8,strength),dim);
        }
    }
    private static void release(MinecraftServer server){
        controlling=false;
        for(WorldServer world:net.minecraftforge.common.DimensionManager.getWorlds())server.getPlayerList().sendPacketToAllPlayersInDimension(new SPacketTimeUpdate(world.getTotalWorldTime(),world.getWorldTime(),world.getGameRules().getBoolean("doDaylightCycle")),world.provider.getDimension());
    }
    public static void stop(MinecraftServer server){CLOCK.clear();WEATHER.clear();updateWeather(server,server.getWorld(0).getTotalWorldTime());if(controlling)release(server);}
    public static void reset(){CLOCK.clear();WEATHER.reset();controlling=false;}
    private RitualEnvironment(){}
}
