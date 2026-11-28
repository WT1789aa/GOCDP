package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** 全服至多一条运镜轨道。真实玩家跟随轨道以加载世界，画面由客户端独立逐帧平滑。 */
@EventBusSubscriber(modid = GeneratedMod.MOD_ID)
public final class RitualCameraServer {
    private static final String RETURN_TAG = GeneratedMod.MOD_ID + "_camera_return";
    private record Show(UUID id, ResourceKey<Level> dimension, Vec3 origin, float height, long started) {
        RitualNetwork.Scene scene(long now) {
            return new RitualNetwork.Scene(id, origin.x, origin.y, origin.z,
                    (int) Math.min(RitualSequence.TOTAL_TICKS - 1, now - started), false, height, height);
        }
    }
    private record ReturnPoint(ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch,
                               GameType mode, boolean flying) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Dimension", dimension.identifier().toString());
            tag.putDouble("X", position.x); tag.putDouble("Y", position.y); tag.putDouble("Z", position.z);
            tag.putFloat("Yaw", yaw); tag.putFloat("Pitch", pitch);
            tag.putInt("Mode", mode.getId()); tag.putBoolean("Flying", flying);
            return tag;
        }
        static ReturnPoint load(CompoundTag tag) {
            Identifier dimension = Identifier.tryParse(tag.getStringOr("Dimension", ""));
            Vec3 pos = new Vec3(tag.getDoubleOr("X", 0), tag.getDoubleOr("Y", 0), tag.getDoubleOr("Z", 0));
            float yaw = tag.getFloatOr("Yaw", 0), pitch = tag.getFloatOr("Pitch", 0);
            if (dimension == null || !Double.isFinite(pos.x) || !Double.isFinite(pos.y) || !Double.isFinite(pos.z)
                    || Math.abs(pos.x) > 30000000 || Math.abs(pos.z) > 30000000 || Math.abs(pos.y) > 20000000
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return null;
            return new ReturnPoint(ResourceKey.create(Registries.DIMENSION, dimension), pos, yaw, pitch,
                    GameType.byId(tag.getIntOr("Mode", 0)), tag.getBooleanOr("Flying", false));
        }
    }
    private static Show show;
    private static final Map<UUID, ReturnPoint> WATCHERS = new HashMap<>();
    private static Set<UUID> syncedWatchers = Set.of();
    private record ReturnFlight(long started, RitualCameraReturn.Trip trip) { }
    private static final Map<UUID, ReturnFlight> RETURNS = new HashMap<>();
    private static final Set<UUID> OPTED_OUT = new HashSet<>();
    private static boolean transferring;

    public static boolean busy() { return show != null; }
    public static boolean watching(ServerPlayer player, UUID scene) {
        return show != null && show.id.equals(scene) && WATCHERS.containsKey(player.getUUID());
    }
    public static boolean fitsBorder(ServerLevel level, Vec3 origin) {
        double margin = RitualCameraPath.BORDER_MARGIN;
        return level.getWorldBorder().isWithinBounds(BlockPos.containing(origin.x - margin, origin.y, origin.z - margin))
                && level.getWorldBorder().isWithinBounds(BlockPos.containing(origin.x + margin, origin.y, origin.z + margin));
    }
    public static void start(ServerLevel level, UUID id, Vec3 origin, float height, long now) {
        if (show != null) throw new IllegalStateException("全服已有运镜");
        show = new Show(id, level.dimension(), origin, height, now);
        OPTED_OUT.clear();
        for (ServerPlayer player : new ArrayList<>(level.getServer().getPlayerList().getPlayers())) join(player, now);
        syncWatchers(level.getServer(), now);
    }
    private static void join(ServerPlayer player, long now) {
        if (show == null || now - show.started >= RitualCameraReturn.START_TICK
                || WATCHERS.containsKey(player.getUUID()) || OPTED_OUT.contains(player.getUUID())
                || !player.isAlive() || player.hasDisconnected()) return;
        ReturnPoint original = new ReturnPoint(player.level().dimension(), player.position(), player.getYRot(),
                player.getXRot(), player.gameMode.getGameModeForPlayer(), player.getAbilities().flying);
        // 自动存档若发生在演出期间，重启登录时仍能找回原位及原模式。
        player.getPersistentData().put(RETURN_TAG, original.save());
        if (!player.isSpectator()) player.setGameMode(GameType.SPECTATOR);
        if (!player.isSpectator()) {
            player.getPersistentData().remove(RETURN_TAG);
            OPTED_OUT.add(player.getUUID());
            player.sendSystemMessage(Component.literal("GOC奇术打击：其他规则阻止进入旁观模式，已跳过本次运镜。"));
            return;
        }
        WATCHERS.put(player.getUUID(), original);
        player.stopRiding();
        if (player.isSleeping()) player.stopSleepInBed(true, true);
        player.setCamera(player);
        move(player, now);
        send(player, now);
        player.sendSystemMessage(Component.literal("GOC奇术打击运镜已开始：移动已锁定；可聊天、打开物品栏查看或Esc菜单。切换游戏模式即可退出。"));
    }
    private static void move(ServerPlayer player, long now) {
        if (show == null) return;
        ServerLevel level = player.level().getServer().getLevel(show.dimension);
        if (level == null) return;
        ReturnFlight flight = RETURNS.get(player.getUUID());
        RitualCameraReturn.Frame pose;
        if (flight != null) {
            pose = flight.trip.sample(now - flight.started);
        } else {
            RitualCameraPath.Pose path = RitualCameraPath.sample(now - show.started, show.height);
            pose = new RitualCameraReturn.Frame(show.origin.x + path.x(), show.origin.y + path.y(),
                    show.origin.z + path.z(), path.yaw(), path.pitch());
        }
        // 演出与回位共用眼睛坐标；真实玩家同步沿轨道加载区块，回位期间仍是旁观模式。
        double x = pose.x(), y = pose.y() - player.getEyeHeight(), z = pose.z();
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        if (player.getCamera() != player) player.setCamera(player);
        transferring = true;
        try {
            player.teleportTo(level, x, y, z, Set.of(), pose.yaw(), pose.pitch(), false);
        } finally { transferring = false; }
    }
    private static void send(ServerPlayer player, long now) {
        if (show == null) return;
        ReturnFlight flight = RETURNS.get(player.getUUID());
        RitualNetwork.sendToPlayer(player, new RitualNetwork.Camera(show.id, show.dimension.identifier(), show.scene(now),
                        flight == null ? null : flight.trip,
                        flight == null ? 0 : (int) Math.min(flight.trip.duration(), now - flight.started),
                        WATCHERS.keySet()));
    }
    /** 一次服务端刻内的多人退出合并同步；新加入时也立即补发完整名单。 */
    private static void syncWatchers(MinecraftServer server, long now) {
        if (syncedWatchers.equals(WATCHERS.keySet())) return;
        syncedWatchers = Set.copyOf(WATCHERS.keySet());
        for (UUID id : syncedWatchers) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) send(player, now);
        }
    }
    private static void beginReturn(ServerPlayer player, long now) {
        ReturnPoint original = WATCHERS.get(player.getUUID());
        RitualCameraPath.Pose last = RitualCameraPath.sample(RitualSequence.TOTAL_TICKS, show.height);
        RitualCameraReturn.Frame from = new RitualCameraReturn.Frame(show.origin.x + last.x(),
                show.origin.y + last.y(), show.origin.z + last.z(), last.yaw(), last.pitch());
        Vec3 target = original.position;
        if (player.level().getServer().getLevel(original.dimension) == null)
            target = Vec3.atBottomCenterOf(player.level().getServer().overworld().getRespawnData().globalPos().pos()).add(0, 1, 0);
        RitualCameraReturn.Frame to = new RitualCameraReturn.Frame(target.x, target.y + player.getEyeHeight(),
                target.z, original.yaw, original.pitch);
        RETURNS.put(player.getUUID(), new ReturnFlight(now, RitualCameraReturn.between(from, to)));
        send(player, now);
    }
    public static void tick(MinecraftServer server, long now) {
        if (show == null) return;
        // 等演出和独立白屏全部结束才开始回位；直到各自到位前始终保持旁观。
        if (server.getLevel(show.dimension) == null) {
            stop(server); return;
        }
        boolean returning = now - show.started >= RitualCameraReturn.START_TICK;
        for (UUID id : new ArrayList<>(WATCHERS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) { WATCHERS.remove(id); RETURNS.remove(id); continue; }
            // 检查实际生效的模式，不响应被其他模组取消的模式变更事件。
            if (!player.isSpectator() || !player.isAlive()) {
                leave(player, player.isSpectator()); continue;
            }
            if (returning) {
                if (!RETURNS.containsKey(id)) beginReturn(player, now);
                ReturnFlight flight = RETURNS.get(id);
                if (flight.trip.finished(now - flight.started)) {
                    // 先让相机和实体到达原坐标，再退出运镜、恢复原游戏模式。
                    move(player, now);
                    leave(player, true);
                    continue;
                }
            }
            move(player, now);
            if (now % 20 == 0) send(player, now);
        }
        syncWatchers(server, now);
        if (returning && WATCHERS.isEmpty()) {
            RETURNS.clear(); OPTED_OUT.clear(); show = null;
        }
    }
    public static void cancelDimension(MinecraftServer server, ResourceKey<Level> dimension) {
        if (show != null && show.dimension.equals(dimension)) stop(server);
    }
    public static void cancel(MinecraftServer server, UUID scene) {
        if (show != null && show.id.equals(scene)) stop(server);
    }
    public static void stop(MinecraftServer server) {
        for (UUID id : new ArrayList<>(WATCHERS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) leave(player, player.isSpectator());
        }
        WATCHERS.clear(); syncedWatchers = Set.of(); RETURNS.clear(); OPTED_OUT.clear(); show = null;
    }
    private static void leave(ServerPlayer player, boolean restoreMode) {
        ReturnPoint original = WATCHERS.remove(player.getUUID());
        RETURNS.remove(player.getUUID());
        if (original == null) return;
        OPTED_OUT.add(player.getUUID());
        if (show != null) RitualNetwork.sendToPlayer(player, new RitualNetwork.Camera(show.id, show.dimension.identifier(), null));
        restore(player, original, restoreMode);
    }
    private static void restore(ServerPlayer player, ReturnPoint original, boolean restoreMode) {
        ServerLevel level = player.level().getServer().getLevel(original.dimension);
        Vec3 pos = original.position;
        if (level == null) {
            level = player.level().getServer().overworld();
            pos = Vec3.atBottomCenterOf(level.getRespawnData().globalPos().pos()).add(0, 1, 0);
            player.sendSystemMessage(Component.literal("原维度已不可用，运镜结束后返回主世界出生点。"));
        }
        transferring = true;
        try {
            player.setCamera(player);
            player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), original.yaw, original.pitch, false);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            if (restoreMode) {
                player.setGameMode(original.mode);
                player.getAbilities().flying = player.getAbilities().mayfly && (original.flying || original.mode == GameType.SPECTATOR);
                player.onUpdateAbilities();
            }
            player.getPersistentData().remove(RETURN_TAG);
        } finally { transferring = false; }
    }
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if (data.contains(RETURN_TAG)) {
            ReturnPoint original = ReturnPoint.load(data.getCompoundOrEmpty(RETURN_TAG));
            if (original != null) restore(player, original, player.isSpectator());
            else data.remove(RETURN_TAG);
        }
        OPTED_OUT.remove(player.getUUID());
        join(player, player.level().getServer().overworld().getGameTime());
        syncWatchers(player.level().getServer(), player.level().getServer().overworld().getGameTime());
    }
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) leave(player, player.isSpectator());
        OPTED_OUT.remove(event.getEntity().getUUID());
    }
    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!transferring && event.getEntity() instanceof ServerPlayer player) leave(player, player.isSpectator());
    }
    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        // 死亡或其他模组重建玩家实体时，保留返回信息直到完成恢复。
        if (event.getOriginal().getPersistentData().contains(RETURN_TAG))
            event.getEntity().getPersistentData().put(RETURN_TAG, event.getOriginal().getPersistentData().getCompoundOrEmpty(RETURN_TAG).copy());
    }
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) leave(player, player.isSpectator());
    }
    public static void reset() { WATCHERS.clear(); syncedWatchers = Set.of(); RETURNS.clear(); OPTED_OUT.clear(); show = null; transferring = false; }
    private RitualCameraServer() { }
}
