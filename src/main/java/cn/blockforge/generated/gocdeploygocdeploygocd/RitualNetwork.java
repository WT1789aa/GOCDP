package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** 只传输小型状态快照；不在网络中发送贴图或粒子。 */
public final class RitualNetwork {
    private static final String PROTOCOL = "12";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GeneratedMod.MOD_ID, "ritual"), () -> PROTOCOL,
            PROTOCOL::equals, PROTOCOL::equals);
    // 客户端初始化时接入。公共代码不引用客户端类，保证独立服务器安全加载。
    public static Consumer<Snapshot> clientReceiver = packet -> { };

    public record Scene(UUID id, double x, double y, double z, int age,
                        boolean ground, float clearHeight, float sealHeight) { }

    public record Snapshot(ResourceLocation dimension, List<Scene> scenes) {
        public static void encode(Snapshot packet, FriendlyByteBuf buffer) {
            buffer.writeResourceLocation(packet.dimension);
            buffer.writeVarInt(packet.scenes.size());
            for (Scene scene : packet.scenes) {
                buffer.writeUUID(scene.id);
                buffer.writeDouble(scene.x);
                buffer.writeDouble(scene.y);
                buffer.writeDouble(scene.z);
                buffer.writeVarInt(scene.age);
                buffer.writeBoolean(scene.ground);
                buffer.writeFloat(scene.clearHeight);
                buffer.writeFloat(scene.sealHeight);
            }
        }

        public static Snapshot decode(FriendlyByteBuf buffer) {
            ResourceLocation dimension = buffer.readResourceLocation();
            int count = buffer.readVarInt();
            if (count < 0 || count > 16) {
                throw new IllegalArgumentException("魔法阵快照数量超出限制");
            }
            List<Scene> scenes = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                Scene scene = new Scene(buffer.readUUID(), buffer.readDouble(), buffer.readDouble(),
                        buffer.readDouble(), buffer.readVarInt(), buffer.readBoolean(), buffer.readFloat(), buffer.readFloat());
                if (!Double.isFinite(scene.x) || !Double.isFinite(scene.y) || !Double.isFinite(scene.z)
                        || !Float.isFinite(scene.clearHeight) || scene.clearHeight < 1 || scene.clearHeight > RitualTimeline.MAX_HEIGHT
                        || !Float.isFinite(scene.sealHeight) || scene.sealHeight < 1 || scene.sealHeight > scene.clearHeight
                        || !RitualSequence.alive(scene.age)) {
                    throw new IllegalArgumentException("魔法阵快照内容无效");
                }
                scenes.add(scene);
            }
            return new Snapshot(dimension, List.copyOf(scenes));
        }

        public static void handle(Snapshot packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> clientReceiver.accept(packet));
            context.setPacketHandled(true);
        }
    }

    public static Consumer<Impact> impactReceiver = packet -> { };

    /** 独立于视距和维度的落地通知；仅在服务器确认落地时发送一次。 */
    public record Impact(UUID id) {
        public static void encode(Impact packet, FriendlyByteBuf buffer) {
            buffer.writeUUID(packet.id);
        }

        public static Impact decode(FriendlyByteBuf buffer) {
            return new Impact(buffer.readUUID());
        }

        public static void handle(Impact packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> impactReceiver.accept(packet));
            context.setPacketHandled(true);
        }
    }

    public static Consumer<Tremors> tremorReceiver = packet -> { };
    public record Tremor(UUID id, int age) { }

    /** 全服轻震快照与可见场景解耦，异维度和远距离玩家同样接收；空表立即取消。 */
    public record Tremors(List<Tremor> scenes) {
        public static void encode(Tremors packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.scenes.size());
            for (Tremor scene : packet.scenes) {
                buffer.writeUUID(scene.id);
                buffer.writeVarInt(scene.age);
            }
        }
        public static Tremors decode(FriendlyByteBuf buffer) {
            int count = buffer.readVarInt();
            if (count < 0 || count > 16) throw new IllegalArgumentException("震荡快照数量超出限制");
            List<Tremor> scenes = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                UUID id = buffer.readUUID();
                int age = buffer.readVarInt();
                if (age < RitualFinale.SHAKE_START || age >= RitualFinale.SHAKE_END)
                    throw new IllegalArgumentException("震荡快照年龄无效");
                scenes.add(new Tremor(id, age));
            }
            return new Tremors(List.copyOf(scenes));
        }
        public static void handle(Tremors packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> tremorReceiver.accept(packet));
            context.setPacketHandled(true);
        }
    }

    public static Consumer<Camera> cameraReceiver = packet -> { };

    /** 每秒校时；携带正在运镜/回位的玩家名单，空场景只解锁对应一次运镜。 */
    public record Camera(UUID id, ResourceLocation dimension, Scene scene,
                         RitualCameraReturn.Trip returning, int returnAge, Set<UUID> watchers) {
        public Camera { watchers = Set.copyOf(watchers); }
        public Camera(UUID id, ResourceLocation dimension, Scene scene) {
            this(id, dimension, scene, null, 0, Set.of());
        }
        public Camera(UUID id, ResourceLocation dimension, Scene scene,
                      RitualCameraReturn.Trip returning, int returnAge) {
            this(id, dimension, scene, returning, returnAge, Set.of());
        }
        public boolean hidesPlayer(boolean viewerActive, UUID player) {
            return viewerActive && scene != null && watchers.contains(player);
        }
        private static void writeFrame(FriendlyByteBuf buffer, RitualCameraReturn.Frame frame) {
            buffer.writeDouble(frame.x()); buffer.writeDouble(frame.y()); buffer.writeDouble(frame.z());
            buffer.writeFloat(frame.yaw()); buffer.writeFloat(frame.pitch());
        }
        private static RitualCameraReturn.Frame readFrame(FriendlyByteBuf buffer) {
            return new RitualCameraReturn.Frame(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readFloat(), buffer.readFloat());
        }
        public static void encode(Camera packet, FriendlyByteBuf buffer) {
            buffer.writeUUID(packet.id);
            Snapshot.encode(new Snapshot(packet.dimension, packet.scene == null ? List.of() : List.of(packet.scene)), buffer);
            buffer.writeBoolean(packet.returning != null);
            if (packet.returning != null) {
                writeFrame(buffer, packet.returning.from()); writeFrame(buffer, packet.returning.to());
                buffer.writeVarInt(packet.returning.duration()); buffer.writeVarInt(packet.returnAge);
            }
            buffer.writeVarInt(packet.watchers.size());
            for (UUID watcher : packet.watchers) buffer.writeUUID(watcher);
        }
        public static Camera decode(FriendlyByteBuf buffer) {
            UUID id = buffer.readUUID();
            Snapshot snapshot = Snapshot.decode(buffer);
            if (snapshot.scenes.size() > 1) throw new IllegalArgumentException("运镜场景数量无效");
            Scene scene = snapshot.scenes.isEmpty() ? null : snapshot.scenes.get(0);
            if (scene != null && (!scene.id.equals(id) || scene.sealHeight != RitualOptions.AUTO_HEIGHT || scene.ground))
                throw new IllegalArgumentException("运镜场景内容无效");
            RitualCameraReturn.Trip returning = null;
            int returnAge = 0;
            if (buffer.readBoolean()) {
                returning = new RitualCameraReturn.Trip(readFrame(buffer), readFrame(buffer), buffer.readVarInt());
                returnAge = buffer.readVarInt();
                if (scene == null || !returning.valid() || returnAge < 0 || returnAge > returning.duration())
                    throw new IllegalArgumentException("运镜回位轨道无效");
            }
            int count = buffer.readVarInt();
            // 先验证剩余字节再分配，UUID固定16字节；不人为限制服务器人数。
            if (count < 0 || count > buffer.readableBytes() / 16 || (scene == null && count != 0))
                throw new IllegalArgumentException("运镜玩家名单数量无效");
            Set<UUID> watchers = new HashSet<>();
            for (int i = 0; i < count; i++) {
                if (!watchers.add(buffer.readUUID())) throw new IllegalArgumentException("运镜玩家名单重复");
            }
            return new Camera(id, snapshot.dimension, scene, returning, returnAge, watchers);
        }
        public static void handle(Camera packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> cameraReceiver.accept(packet));
            context.setPacketHandled(true);
        }
    }

    public static void register() {
        CHANNEL.registerMessage(5,ScarClamp.class,ScarClamp::encode,ScarClamp::decode,
                ScarClamp::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4, ScarSync.class, ScarSync::encode, ScarSync::decode,
                ScarSync::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(0, Snapshot.class, Snapshot::encode, Snapshot::decode,
                Snapshot::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, Impact.class, Impact::encode, Impact::decode,
                Impact::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, Tremors.class, Tremors::encode, Tremors::decode,
                Tremors::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, Camera.class, Camera::encode, Camera::decode,
                Camera::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private RitualNetwork() { }
}
