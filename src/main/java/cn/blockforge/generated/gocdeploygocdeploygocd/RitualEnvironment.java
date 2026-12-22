package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;

/** 原版昼夜、天气为世界级状态；所有维度的仪式共享主世界环境，不能各自抢写。 */
public final class RitualEnvironment {
    private static final RitualAtmosphere<UUID> CLOCK = new RitualAtmosphere<>();
    private static final RitualWeather<UUID> WEATHER = new RitualWeather<>();
    private static final int CLEAR_WEATHER_TICKS = 6_000;
    private static boolean controlling;

    public static void start(MinecraftServer server, UUID id, long started, boolean weather) {
        CLOCK.start(id, started, server.overworld().getDayTime());
        WEATHER.start(id, started, weather);
        tick(server, server.overworld().getGameTime());
    }

    public static void remove(UUID id) {
        CLOCK.remove(id);
        WEATHER.remove(id);
    }

    public static void tick(MinecraftServer server, long now) {
        CLOCK.tick(now);
        updateWeather(server, now);
        if (!CLOCK.active()) {
            if (controlling) release(server);
            return;
        }
        controlling = true;
        // 只改昼夜时间，绝不更改 gameTime、随机刻速度、预约或打击时钟。
        long dayTime = CLOCK.dayTime(now);
        for (ServerLevel level : server.getAllLevels()) {
            level.setDayTime(dayTime);
            // 原版每秒校时不足以展示加速天体；逐刻同步，并在午夜禁止客户端自行前进。
            server.getPlayerList().broadcastAll(new ClientboundSetTimePacket(
                    level.getGameTime(), dayTime, false), level.dimension());
        }
    }

    private static void updateWeather(MinecraftServer server, long now) {
        RitualWeather.Change change = WEATHER.tick(now);
        switch (change) {
            case START, HOLD -> {
                // 只有 weather:true 的仪式可续期雷暴；不修改任何游戏规则。
                server.overworld().setWeatherParameters(0, RitualSequence.IMPACT_TICK + 20, true, true);
                if (change == RitualWeather.Change.START) setWeatherVisuals(server, true);
            }
            case RELEASE -> {
                server.overworld().setWeatherParameters(CLEAR_WEATHER_TICKS, 0, false, false);
                setWeatherVisuals(server, false);
            }
            case NONE -> { } // weather:false 从开始到清理均不写天气。
        }
    }

    private static void release(MinecraftServer server) {
        controlling = false;
        for (ServerLevel level : server.getAllLevels()) {
            server.getPlayerList().broadcastAll(new ClientboundSetTimePacket(level.getGameTime(),
                    level.getDayTime(), level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)), level.dimension());
        }
    }

    /** 同步强度及开关，避免结束后原版仍缓慢下雨数秒；无天空维度不强加降雨。 */
    private static void setWeatherVisuals(MinecraftServer server, boolean raining) {
        float strength = raining ? 1.0F : 0.0F;
        for (ServerLevel level : server.getAllLevels()) {
            if (!level.dimensionType().hasSkyLight()) continue;
            level.setRainLevel(strength);
            level.setThunderLevel(strength);
            server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(raining
                    ? ClientboundGameEventPacket.START_RAINING : ClientboundGameEventPacket.STOP_RAINING, 0), level.dimension());
            server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(
                    ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, strength), level.dimension());
            server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(
                    ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, strength), level.dimension());
        }
    }

    /** 在最终存档前清除仪式雷雨；不把临时雷雨留到下一次开服。 */
    public static void stop(MinecraftServer server) {
        CLOCK.clear();
        WEATHER.clear();
        updateWeather(server, server.overworld().getGameTime());
        if (controlling) release(server);
    }

    public static void reset() {
        CLOCK.clear();
        WEATHER.reset();
        controlling = false;
    }

    private RitualEnvironment() { }
}
