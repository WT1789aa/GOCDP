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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/** 全服至多一条运镜轨道。真实玩家跟随轨道以加载世界，画面由客户端独立逐帧平滑。 */
@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID)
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
            tag.putString("Dimension", dimension.location().toString());
            tag.putDouble("X", position.x); tag.putDouble("Y", position.y); tag.putDouble("Z", position.z);
            tag.putFloat("Yaw", yaw); tag.putFloat("Pitch", pitch);
            tag.putInt("Mode", mode.getId()); tag.putBoolean("Flying", flying);
            return tag;
        }
        static ReturnPoint load(CompoundTag tag) {
            ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("Dimension"));
            Vec3 pos = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
            float yaw = tag.getFloat("Yaw"), pitch = tag.getFloat("Pitch");
            if (dimension == null || !Double.isFinite(pos.x) || !Double.isFinite(pos.y) || !Double.isFinite(pos.z)
                    || Math.abs(pos.x) > 30000000 || Math.abs(pos.z) > 30000000 || Math.abs(pos.y) > 20000000
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return null;
            return new ReturnPoint(ResourceKey.create(Registries.DIMENSION, dimension), pos, yaw, pitch,
                    GameType.byId(tag.getInt("Mode")), tag.getBoolean("Flying"));
        }
    }
    private static Show show;
    private static final Map<UUID, ReturnPoint> WATCHERS = new HashMap<>();
    private static Set<UUID> syncedWatchers = Set.of();
    private record ReturnFlight(long started, RitualCameraReturn.Trip trip) { }
    private static final Map<UUID, ReturnFlight> RETURNS = new HashMap<>();
    private static final Set<UUID> RETRY_MODE = new HashSet<>();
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
    public static void start(ServerLevel level, UUID id, Vec3 origin, float height, long started) {
        if (show != null) throw new IllegalStateException("全服已有运镜");
        show = new Show(id, level.dimension(), origin, height, started);
        long now = level.getServer().overworld().getGameTime();
        OPTED_OUT.clear();
        for (ServerPlayer player : new ArrayList<>(level.getServer().getPlayerList().getPlayers())) join(player, now);
        syncWatchers(level.getServer(), now);
    }
    private static void join(ServerPlayer player, long now) {
        if (player.getPersistentData().contains("gocdp_settlement"))return;
        if (show == null || now - show.started >= RitualCameraReturn.START_TICK
                || WATCHERS.containsKey(player.getUUID()) || OPTED_OUT.contains(player.getUUID())
                || !player.isAlive() || player.hasDisconnected()) return;
        // Return flight uses raw coordinates even for players from other dimensions.
        if (player.getPersistentData().contains(RETURN_TAG)) return;
        if (!RitualCameraReturn.inRange(player.position().distanceToSqr(show.origin))) {
            OPTED_OUT.add(player.getUUID());
            player.sendSystemMessage(Component.literal("距仪式落点超过512格，已跳过本次运镜。"));
            return;
        }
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
        ServerLevel level = player.server.getLevel(show.dimension);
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
        var strike=ScarData.get(level).zones.get(show.id);
        boolean preserveLook=strike!=null && strike.a.scale()>1
                && now-show.started-RitualSequence.IMPACT_TICK>=SeaTimeline.FREEZE;
        long transition=now-show.started-RitualSequence.IMPACT_TICK-214;
        if(flight==null && transition>=0){
            var zone=ScarData.get(level).zones.get(show.id);
            if(zone!=null){
                // 客户端在白闪中切镜。服务器用暗场的两秒逐步移动区块加载中心，
                // 避免同一刻卸载、保存旧视距内的整片区块。
                var end=zone.a.overview();
                if(transition>=40)pose=end;
                else {
                    var start=RitualCameraPath.sample(RitualSequence.IMPACT_TICK+214,show.height);
                    var from=new RitualCameraReturn.Frame(show.origin.x+start.x(),show.origin.y+start.y(),
                            show.origin.z+start.z(),start.yaw(),start.pitch());
                    pose=new RitualCameraReturn.Trip(from,end,40).sample(transition);
                }
            }
        }
        // 演出与回位共用眼睛坐标；真实玩家同步沿轨道加载区块，回位期间仍是旁观模式。
        if(flight==null && transition>=-8){
            var zone=ScarData.get(level).zones.get(show.id);
            if(zone!=null && zone.masking(level)){
                // Keep the physical spectator above all blocks. The local camera can still
                // prepare overview chunks while the opaque star sea is visible.
                double safeY=level.getMaxBuildHeight()+12;
                if(player.position().distanceToSqr(pose.x(),safeY-player.getEyeHeight(),pose.z())<.04){
                    player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;
                    if(player.getCamera()!=player)player.setCamera(player);
                    return;
                }
                preserveLook=true;
                pose=new RitualCameraReturn.Frame(pose.x(),safeY,pose.z(),player.getYRot(),player.getXRot());
            }
        }
        double x = pose.x(), y = pose.y() - player.getEyeHeight(), z = pose.z();
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        if (player.getCamera() != player) player.setCamera(player);
        transferring = true;
        try {
            if (player.serverLevel() != level) player.teleportTo(level, x, y, z, pose.yaw(), pose.pitch());
            else if(preserveLook)player.connection.teleport(x,y,z,player.getYRot(),player.getXRot(),
                    java.util.Set.of(net.minecraft.world.entity.RelativeMovement.X_ROT,net.minecraft.world.entity.RelativeMovement.Y_ROT));
            else player.connection.teleport(x, y, z, pose.yaw(), pose.pitch());
        } finally { transferring = false; }
    }
    private static void send(ServerPlayer player, long now) {
        if (show == null) return;
        ReturnFlight flight = RETURNS.get(player.getUUID());
        RitualNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new RitualNetwork.Camera(show.id, show.dimension.location(), show.scene(now),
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
        var zone=ScarData.get(player.server.getLevel(show.dimension)).zones.get(show.id);
        if(zone!=null)from=zone.a.overview();
        Vec3 target = original.position;
        if (player.server.getLevel(original.dimension) == null)
            target = Vec3.atBottomCenterOf(player.server.overworld().getSharedSpawnPos()).add(0, 1, 0);
        if(original.mode!=GameType.SPECTATOR && !original.flying)
            target=ScarLife.safe(player.server.getLevel(original.dimension)==null?player.server.overworld():player.server.getLevel(original.dimension),target);
        RitualCameraReturn.Frame to = new RitualCameraReturn.Frame(target.x, target.y + player.getEyeHeight(),
                target.z, original.yaw, original.pitch);
        RETURNS.put(player.getUUID(), new ReturnFlight(now, RitualCameraReturn.between(from, to)));
        send(player, now);
    }
    public static void tick(MinecraftServer server, long now) {
        if (now % 100 == 0 && !RETRY_MODE.isEmpty()) {
            for (UUID id : new ArrayList<>(RETRY_MODE)) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player == null) { RETRY_MODE.remove(id); continue; }
                if (!player.isAlive()) continue;
                CompoundTag data = player.getPersistentData();
                ReturnPoint point = ReturnPoint.load(data.getCompound(RETURN_TAG));
                // Respect a later manual game-mode change. Never teleport on retry.
                if (point != null && player.isSpectator() && !restoreMode(player, point)) continue;
                data.remove(RETURN_TAG);
                RETRY_MODE.remove(id);
            }
        }
        if (show == null) return;
        // 等触地演出全部结束才开始回位；直到各自到位前始终保持旁观。
        if (server.getLevel(show.dimension) == null) {
            stop(server); return;
        }
        boolean returning = now - show.started >= RitualCameraReturn.START_TICK && !ScarData.holding(server.getLevel(show.dimension),show.id);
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
                var end=flight.trip.to();
                var start=flight.trip.from();
                // Never drag the chunk loader across thousands of blocks in 50 ticks.
                if(Math.hypot(end.x()-start.x(),end.z()-start.z())>640){
                    leave(player,true);
                    continue;
                }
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
        if (show != null) RitualNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new RitualNetwork.Camera(show.id, show.dimension.location(), null));
        restore(player, original, restoreMode);
    }
    private static boolean restoreMode(ServerPlayer player, ReturnPoint original) {
        player.setGameMode(original.mode);
        if (player.gameMode.getGameModeForPlayer() != original.mode) return false;
        player.getAbilities().flying = player.getAbilities().mayfly && (original.flying || original.mode == GameType.SPECTATOR);
        player.onUpdateAbilities();
        return true;
    }
    private static void restore(ServerPlayer player, ReturnPoint original, boolean restoreMode) {
        ServerLevel level = player.server.getLevel(original.dimension);
        Vec3 pos = original.position;
        if (level == null) {
            level = player.server.overworld();
            pos = Vec3.atBottomCenterOf(level.getSharedSpawnPos()).add(0, 1, 0);
            player.sendSystemMessage(Component.literal("原维度已不可用，运镜结束后返回主世界出生点。"));
        }
        if(original.mode!=GameType.SPECTATOR && !original.flying) pos=ScarLife.safe(level,pos);
        transferring = true;
        try {
            player.setCamera(player);
            boolean keepLook=show!=null && show.dimension.equals(level.dimension())
                    && ScarData.get(level).zones.containsKey(show.id)
                    && level.getGameTime()-show.started>=RitualSequence.IMPACT_TICK+SeaTimeline.FREEZE;
            player.teleportTo(level, pos.x, pos.y, pos.z, keepLook?player.getYRot():original.yaw,
                    keepLook?player.getXRot():original.pitch);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            if (restoreMode && !restoreMode(player, original)) {
                RETRY_MODE.add(player.getUUID());
                player.sendSystemMessage(Component.literal("游戏模式恢复受阻，已保留记录，每5秒重试。若持续失败请联系管理员。"));
                return;
            }
            RETRY_MODE.remove(player.getUUID());
            player.getPersistentData().remove(RETURN_TAG);
        } finally { transferring = false; }
    }
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if (data.contains(RETURN_TAG)) {
            ReturnPoint original = ReturnPoint.load(data.getCompound(RETURN_TAG));
            if (original != null) restore(player, original, player.isSpectator());
            else data.remove(RETURN_TAG);
        }
        OPTED_OUT.remove(player.getUUID());
        join(player, player.server.overworld().getGameTime());
        syncWatchers(player.server, player.server.overworld().getGameTime());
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
            event.getEntity().getPersistentData().put(RETURN_TAG, event.getOriginal().getPersistentData().getCompound(RETURN_TAG).copy());
    }
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) leave(player, player.isSpectator());
    }
    public static void reset() { RETRY_MODE.clear(); WATCHERS.clear(); syncedWatchers = Set.of(); RETURNS.clear(); OPTED_OUT.clear(); show = null; transferring = false; }
    private RitualCameraServer() { }
}
