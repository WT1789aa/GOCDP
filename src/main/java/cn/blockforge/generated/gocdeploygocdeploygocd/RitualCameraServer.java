package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.GameType;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 全服至多一条运镜轨道。真实玩家跟随轨道以加载世界，画面由客户端独立逐帧平滑。 */
@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID)
public final class RitualCameraServer {
    private static final String RETURN_TAG = GeneratedMod.MOD_ID + "_camera_return";
    private static final class Show {
        private final UUID id;
        private final Integer dimension;
        private final Vec3d origin;
        private final float height;
        private final long started;
        public Show(UUID id, Integer dimension, Vec3d origin, float height, long started) {
            this.id = id;
            this.dimension = dimension;
            this.origin = origin;
            this.height = height;
            this.started = started;
        }
        public UUID id() { return id; }
        public Integer dimension() { return dimension; }
        public Vec3d origin() { return origin; }
        public float height() { return height; }
        public long started() { return started; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Show other = (Show) value; return java.util.Objects.equals(id, other.id) && java.util.Objects.equals(dimension, other.dimension) && java.util.Objects.equals(origin, other.origin) && java.util.Objects.equals(height, other.height) && java.util.Objects.equals(started, other.started);
        }
        @Override public int hashCode() { return java.util.Objects.hash(id, dimension, origin, height, started); }

        RitualNetwork.Scene scene(long now) {
            return new RitualNetwork.Scene(id, origin.x, origin.y, origin.z,
                    (int) Math.min(RitualSequence.TOTAL_TICKS - 1, now - started), false, height, height);
        }
    }
    private static final class ReturnPoint {
        private final Integer dimension;
        private final Vec3d position;
        private final float yaw;
        private final float pitch;
        private final GameType mode;
        private final boolean flying;
        public ReturnPoint(Integer dimension, Vec3d position, float yaw, float pitch,
                               GameType mode, boolean flying) {
            this.dimension = dimension;
            this.position = position;
            this.yaw = yaw;
            this.pitch = pitch;
            this.mode = mode;
            this.flying = flying;
        }
        public Integer dimension() { return dimension; }
        public Vec3d position() { return position; }
        public float yaw() { return yaw; }
        public float pitch() { return pitch; }
        public GameType mode() { return mode; }
        public boolean flying() { return flying; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            ReturnPoint other = (ReturnPoint) value; return java.util.Objects.equals(dimension, other.dimension) && java.util.Objects.equals(position, other.position) && java.util.Objects.equals(yaw, other.yaw) && java.util.Objects.equals(pitch, other.pitch) && java.util.Objects.equals(mode, other.mode) && java.util.Objects.equals(flying, other.flying);
        }
        @Override public int hashCode() { return java.util.Objects.hash(dimension, position, yaw, pitch, mode, flying); }

        NBTTagCompound save() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("Dimension", dimension);
            tag.setDouble("X", position.x); tag.setDouble("Y", position.y); tag.setDouble("Z", position.z);
            tag.setFloat("Yaw", yaw); tag.setFloat("Pitch", pitch);
            tag.setInteger("Mode", mode.getID()); tag.setBoolean("Flying", flying);
            return tag;
        }
        static ReturnPoint load(NBTTagCompound tag) {
            int dimension = tag.getInteger("Dimension");
            Vec3d pos = new Vec3d(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
            float yaw = tag.getFloat("Yaw"), pitch = tag.getFloat("Pitch");
            if (!Double.isFinite(pos.x) || !Double.isFinite(pos.y) || !Double.isFinite(pos.z)
                    || Math.abs(pos.x) > 30000000 || Math.abs(pos.z) > 30000000 || Math.abs(pos.y) > 20000000
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return null;
            return new ReturnPoint(dimension, pos, yaw, pitch,
                    GameType.getByID(tag.getInteger("Mode")), tag.getBoolean("Flying"));
        }
    }
    private static Show show;
    private static final Map<UUID, ReturnPoint> WATCHERS = new HashMap<>();
    private static Set<UUID> syncedWatchers = java.util.Collections.emptySet();
    private static final class ReturnFlight {
        private final long started;
        private final RitualCameraReturn.Trip trip;
        public ReturnFlight(long started, RitualCameraReturn.Trip trip) {
            this.started = started;
            this.trip = trip;
        }
        public long started() { return started; }
        public RitualCameraReturn.Trip trip() { return trip; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            ReturnFlight other = (ReturnFlight) value; return java.util.Objects.equals(started, other.started) && java.util.Objects.equals(trip, other.trip);
        }
        @Override public int hashCode() { return java.util.Objects.hash(started, trip); }
 }
    private static final Map<UUID, ReturnFlight> RETURNS = new HashMap<>();
    private static final Set<UUID> OPTED_OUT = new HashSet<>();
    private static boolean transferring;

    public static boolean busy() { return show != null; }
    public static boolean watching(EntityPlayerMP player, UUID scene) {
        return show != null && show.id.equals(scene) && WATCHERS.containsKey(player.getUniqueID());
    }
    public static boolean fitsBorder(WorldServer level, Vec3d origin) {
        double margin = RitualCameraPath.BORDER_MARGIN;
        return level.getWorldBorder().contains(new BlockPos(origin.x - margin, origin.y, origin.z - margin))
                && level.getWorldBorder().contains(new BlockPos(origin.x + margin, origin.y, origin.z + margin));
    }
    public static void start(WorldServer level, UUID id, Vec3d origin, float height, long now) {
        if (show != null) throw new IllegalStateException("全服已有运镜");
        show = new Show(id, level.provider.getDimension(), origin, height, now);
        OPTED_OUT.clear();
        for (EntityPlayerMP player : new ArrayList<>(level.getMinecraftServer().getPlayerList().getPlayers())) join(player, now);
        syncWatchers(level.getMinecraftServer(), now);
    }
    private static void join(EntityPlayerMP player, long now) {
        if (show == null || now - show.started >= RitualCameraReturn.START_TICK
                || WATCHERS.containsKey(player.getUniqueID()) || OPTED_OUT.contains(player.getUniqueID())
                || !player.isEntityAlive() || player.hasDisconnected()) return;
        ReturnPoint original = new ReturnPoint(player.dimension, player.getPositionVector(), player.rotationYaw,
                player.rotationPitch, player.interactionManager.getGameType(), player.capabilities.isFlying);
        // 自动存档若发生在演出期间，重启登录时仍能找回原位及原模式。
        player.getEntityData().setTag(RETURN_TAG, original.save());
        if (!player.isSpectator()) player.setGameType(GameType.SPECTATOR);
        if (!player.isSpectator()) {
            player.getEntityData().removeTag(RETURN_TAG);
            OPTED_OUT.add(player.getUniqueID());
            player.sendMessage(new TextComponentString("GOC奇术打击：其他规则阻止进入旁观模式，已跳过本次运镜。"));
            return;
        }
        WATCHERS.put(player.getUniqueID(), original);
        player.dismountRidingEntity();
        if (player.isPlayerSleeping()) player.wakeUpPlayer(true, true, true);
        player.setSpectatingEntity(player);
        move(player, now);
        send(player, now);
        player.sendMessage(new TextComponentString("GOC奇术打击运镜已开始：移动已锁定；可聊天、打开物品栏查看或Esc菜单。切换游戏模式即可退出。"));
    }
    private static void move(EntityPlayerMP player, long now) {
        if (show == null) return;
        WorldServer level = net.minecraftforge.common.DimensionManager.getWorld(show.dimension);
        if (level == null) return;
        ReturnFlight flight = RETURNS.get(player.getUniqueID());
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
        player.motionX = player.motionY = player.motionZ = 0;
        player.fallDistance = 0;
        if (player.getSpectatingEntity() != player) player.setSpectatingEntity(player);
        transferring = true;
        try {
            if (player.getServerWorld() != level) teleport(player, level, x, y, z, pose.yaw(), pose.pitch());
            else player.connection.setPlayerLocation(x, y, z, pose.yaw(), pose.pitch());
        } finally { transferring = false; }
    }
    private static void send(EntityPlayerMP player, long now) {
        if (show == null) return;
        ReturnFlight flight = RETURNS.get(player.getUniqueID());
        RitualNetwork.send(player,
                new RitualNetwork.Camera(show.id, LegacyDimensions.location(show.dimension), show.scene(now),
                        flight == null ? null : flight.trip,
                        flight == null ? 0 : (int) Math.min(flight.trip.duration(), now - flight.started),
                        WATCHERS.keySet()));
    }
    /** 一次服务端刻内的多人退出合并同步；新加入时也立即补发完整名单。 */
    private static void syncWatchers(MinecraftServer server, long now) {
        if (syncedWatchers.equals(WATCHERS.keySet())) return;
        syncedWatchers = java.util.Collections.unmodifiableSet(new HashSet<>(WATCHERS.keySet()));
        for (UUID id : syncedWatchers) {
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(id);
            if (player != null) send(player, now);
        }
    }
    private static void beginReturn(EntityPlayerMP player, long now) {
        ReturnPoint original = WATCHERS.get(player.getUniqueID());
        RitualCameraPath.Pose last = RitualCameraPath.sample(RitualSequence.TOTAL_TICKS, show.height);
        RitualCameraReturn.Frame from = new RitualCameraReturn.Frame(show.origin.x + last.x(),
                show.origin.y + last.y(), show.origin.z + last.z(), last.yaw(), last.pitch());
        Vec3d target = original.position;
        if (net.minecraftforge.common.DimensionManager.getWorld(original.dimension) == null)
            target = new Vec3d(player.server.getWorld(0).getSpawnPoint()).add(0.5,1,0.5);
        RitualCameraReturn.Frame to = new RitualCameraReturn.Frame(target.x, target.y + player.getEyeHeight(),
                target.z, original.yaw, original.pitch);
        RETURNS.put(player.getUniqueID(), new ReturnFlight(now, RitualCameraReturn.between(from, to)));
        send(player, now);
    }
    public static void tick(MinecraftServer server, long now) {
        if (show == null) return;
        // 等演出和独立白屏全部结束才开始回位；直到各自到位前始终保持旁观。
        if (net.minecraftforge.common.DimensionManager.getWorld(show.dimension) == null) {
            stop(server); return;
        }
        boolean returning = now - show.started >= RitualCameraReturn.START_TICK;
        for (UUID id : new ArrayList<>(WATCHERS.keySet())) {
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(id);
            if (player == null) { WATCHERS.remove(id); RETURNS.remove(id); continue; }
            // 检查实际生效的模式，不响应被其他模组取消的模式变更事件。
            if (!player.isSpectator() || !player.isEntityAlive()) {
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
    public static void cancelDimension(MinecraftServer server, Integer dimension) {
        if (show != null && show.dimension.equals(dimension)) stop(server);
    }
    public static void cancel(MinecraftServer server, UUID scene) {
        if (show != null && show.id.equals(scene)) stop(server);
    }
    public static void stop(MinecraftServer server) {
        for (UUID id : new ArrayList<>(WATCHERS.keySet())) {
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(id);
            if (player != null) leave(player, player.isSpectator());
        }
        WATCHERS.clear(); syncedWatchers = java.util.Collections.emptySet(); RETURNS.clear(); OPTED_OUT.clear(); show = null;
    }
    private static void leave(EntityPlayerMP player, boolean restoreMode) {
        ReturnPoint original = WATCHERS.remove(player.getUniqueID());
        RETURNS.remove(player.getUniqueID());
        if (original == null) return;
        OPTED_OUT.add(player.getUniqueID());
        if (show != null) RitualNetwork.send(player,
                new RitualNetwork.Camera(show.id, LegacyDimensions.location(show.dimension), null));
        restore(player, original, restoreMode);
    }
    private static void restore(EntityPlayerMP player, ReturnPoint original, boolean restoreMode) {
        WorldServer level = net.minecraftforge.common.DimensionManager.getWorld(original.dimension);
        Vec3d pos = original.position;
        if (level == null) {
            level = player.server.getWorld(0);
            pos = new Vec3d(level.getSpawnPoint()).add(0.5,1,0.5);
            player.sendMessage(new TextComponentString("原维度已不可用，运镜结束后返回主世界出生点。"));
        }
        transferring = true;
        try {
            player.setSpectatingEntity(player);
            teleport(player, level, pos.x, pos.y, pos.z, original.yaw, original.pitch);
            player.motionX = player.motionY = player.motionZ = 0;
            player.fallDistance = 0;
            if (restoreMode) {
                player.setGameType(original.mode);
                player.capabilities.isFlying = player.capabilities.allowFlying && (original.flying || original.mode == GameType.SPECTATOR);
                player.sendPlayerAbilities();
            }
            player.getEntityData().removeTag(RETURN_TAG);
        } finally { transferring = false; }
    }
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player=(EntityPlayerMP)event.player;
        NBTTagCompound data = player.getEntityData();
        if (data.hasKey(RETURN_TAG)) {
            ReturnPoint original = ReturnPoint.load(data.getCompoundTag(RETURN_TAG));
            if (original != null) restore(player, original, player.isSpectator());
            else data.removeTag(RETURN_TAG);
        }
        OPTED_OUT.remove(player.getUniqueID());
        join(player, player.server.getWorld(0).getTotalWorldTime());
        syncWatchers(player.server, player.server.getWorld(0).getTotalWorldTime());
    }
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) { EntityPlayerMP player=(EntityPlayerMP)event.player; leave(player, player.isSpectator()); }
        OPTED_OUT.remove(event.player.getUniqueID());
    }
    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!transferring && event.player instanceof EntityPlayerMP) { EntityPlayerMP player=(EntityPlayerMP)event.player; leave(player, player.isSpectator()); }
    }
    @SubscribeEvent
    public static void clonePlayer(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        // 死亡或其他模组重建玩家实体时，保留返回信息直到完成恢复。
        if (event.getOriginal().getEntityData().hasKey(RETURN_TAG))
            event.getEntityPlayer().getEntityData().setTag(RETURN_TAG, event.getOriginal().getEntityData().getCompoundTag(RETURN_TAG).copy());
    }
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) { EntityPlayerMP player=(EntityPlayerMP)event.player; leave(player, player.isSpectator()); }
    }
    public static void reset() { WATCHERS.clear(); syncedWatchers = java.util.Collections.emptySet(); RETURNS.clear(); OPTED_OUT.clear(); show = null; transferring = false; }
    private static void teleport(EntityPlayerMP player, WorldServer world, double x, double y, double z, float yaw, float pitch) {
        if(player.dimension != world.provider.getDimension()) {
            player.changeDimension(world.provider.getDimension(), (target, entity, rotation) -> entity.setLocationAndAngles(x,y,z,yaw,pitch));
        }
        player.connection.setPlayerLocation(x,y,z,yaw,pitch);
    }
    private RitualCameraServer() { }
}
