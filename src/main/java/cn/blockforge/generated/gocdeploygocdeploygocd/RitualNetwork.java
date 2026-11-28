package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;

/** 只传输小型状态快照；不在网络中发送贴图或粒子。 */
public final class RitualNetwork {
    // 客户端初始化时接入。公共代码不引用客户端类，保证独立服务器安全加载。
    public static Consumer<Snapshot> clientReceiver = packet -> { };

    public static final class Scene {
        private final UUID id;
        private final double x;
        private final double y;
        private final double z;
        private final int age;
        private final boolean ground;
        private final float clearHeight;
        private final float sealHeight;
        public Scene(UUID id, double x, double y, double z, int age,
                        boolean ground, float clearHeight, float sealHeight) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.z = z;
            this.age = age;
            this.ground = ground;
            this.clearHeight = clearHeight;
            this.sealHeight = sealHeight;
        }
        public UUID id() { return id; }
        public double x() { return x; }
        public double y() { return y; }
        public double z() { return z; }
        public int age() { return age; }
        public boolean ground() { return ground; }
        public float clearHeight() { return clearHeight; }
        public float sealHeight() { return sealHeight; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Scene other = (Scene) value; return java.util.Objects.equals(id, other.id) && java.util.Objects.equals(x, other.x) && java.util.Objects.equals(y, other.y) && java.util.Objects.equals(z, other.z) && java.util.Objects.equals(age, other.age) && java.util.Objects.equals(ground, other.ground) && java.util.Objects.equals(clearHeight, other.clearHeight) && java.util.Objects.equals(sealHeight, other.sealHeight);
        }
        @Override public int hashCode() { return java.util.Objects.hash(id, x, y, z, age, ground, clearHeight, sealHeight); }
 }

    public static final class Snapshot {
        private final ResourceLocation dimension;
        private final List<Scene> scenes;
        public Snapshot(ResourceLocation dimension, List<Scene> scenes) {
            this.dimension = dimension;
            this.scenes = scenes;
        }
        public ResourceLocation dimension() { return dimension; }
        public List<Scene> scenes() { return scenes; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Snapshot other = (Snapshot) value; return java.util.Objects.equals(dimension, other.dimension) && java.util.Objects.equals(scenes, other.scenes);
        }
        @Override public int hashCode() { return java.util.Objects.hash(dimension, scenes); }

        public static void encode(Snapshot packet, PacketBuffer buffer) {
            buffer.writeResourceLocation(packet.dimension);
            buffer.writeVarInt(packet.scenes.size());
            for (Scene scene : packet.scenes) {
                buffer.writeUniqueId(scene.id);
                buffer.writeDouble(scene.x);
                buffer.writeDouble(scene.y);
                buffer.writeDouble(scene.z);
                buffer.writeVarInt(scene.age);
                buffer.writeBoolean(scene.ground);
                buffer.writeFloat(scene.clearHeight);
                buffer.writeFloat(scene.sealHeight);
            }
        }

        public static Snapshot decode(PacketBuffer buffer) {
            ResourceLocation dimension = buffer.readResourceLocation();
            int count = buffer.readVarInt();
            if (count < 0 || count > 16) {
                throw new IllegalArgumentException("魔法阵快照数量超出限制");
            }
            List<Scene> scenes = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                Scene scene = new Scene(buffer.readUniqueId(), buffer.readDouble(), buffer.readDouble(),
                        buffer.readDouble(), buffer.readVarInt(), buffer.readBoolean(), buffer.readFloat(), buffer.readFloat());
                if (!Double.isFinite(scene.x) || !Double.isFinite(scene.y) || !Double.isFinite(scene.z)
                        || !Float.isFinite(scene.clearHeight) || scene.clearHeight < 1 || scene.clearHeight > RitualTimeline.MAX_HEIGHT
                        || !Float.isFinite(scene.sealHeight) || scene.sealHeight < 1 || scene.sealHeight > scene.clearHeight
                        || !RitualSequence.alive(scene.age)) {
                    throw new IllegalArgumentException("魔法阵快照内容无效");
                }
                scenes.add(scene);
            }
            return new Snapshot(dimension, LegacyCollections.copyOf(scenes));
        }

    }

    public static Consumer<Impact> impactReceiver = packet -> { };

    /** 独立于视距和维度的落地通知；仅在服务器确认落地时发送一次。 */
    public static final class Impact {
        private final UUID id;
        public Impact(UUID id) {
            this.id = id;
        }
        public UUID id() { return id; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Impact other = (Impact) value; return java.util.Objects.equals(id, other.id);
        }
        @Override public int hashCode() { return java.util.Objects.hash(id); }

        public static void encode(Impact packet, PacketBuffer buffer) {
            buffer.writeUniqueId(packet.id);
        }

        public static Impact decode(PacketBuffer buffer) {
            return new Impact(buffer.readUniqueId());
        }

    }

    public static Consumer<Tremors> tremorReceiver = packet -> { };
    public static final class Tremor {
        private final UUID id;
        private final int age;
        public Tremor(UUID id, int age) {
            this.id = id;
            this.age = age;
        }
        public UUID id() { return id; }
        public int age() { return age; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Tremor other = (Tremor) value; return java.util.Objects.equals(id, other.id) && java.util.Objects.equals(age, other.age);
        }
        @Override public int hashCode() { return java.util.Objects.hash(id, age); }
 }

    /** 全服轻震快照与可见场景解耦，异维度和远距离玩家同样接收；空表立即取消。 */
    public static final class Tremors {
        private final List<Tremor> scenes;
        public Tremors(List<Tremor> scenes) {
            this.scenes = scenes;
        }
        public List<Tremor> scenes() { return scenes; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Tremors other = (Tremors) value; return java.util.Objects.equals(scenes, other.scenes);
        }
        @Override public int hashCode() { return java.util.Objects.hash(scenes); }

        public static void encode(Tremors packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.scenes.size());
            for (Tremor scene : packet.scenes) {
                buffer.writeUniqueId(scene.id);
                buffer.writeVarInt(scene.age);
            }
        }
        public static Tremors decode(PacketBuffer buffer) {
            int count = buffer.readVarInt();
            if (count < 0 || count > 16) throw new IllegalArgumentException("震荡快照数量超出限制");
            List<Tremor> scenes = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                UUID id = buffer.readUniqueId();
                int age = buffer.readVarInt();
                if (age < RitualFinale.SHAKE_START || age >= RitualFinale.SHAKE_END)
                    throw new IllegalArgumentException("震荡快照年龄无效");
                scenes.add(new Tremor(id, age));
            }
            return new Tremors(LegacyCollections.copyOf(scenes));
        }
    }

    public static Consumer<Camera> cameraReceiver = packet -> { };

    /** 每秒校时；携带正在运镜/回位的玩家名单，空场景只解锁对应一次运镜。 */
    public static final class Camera {
        private final UUID id;
        private final ResourceLocation dimension;
        private final Scene scene;
        private final RitualCameraReturn.Trip returning;
        private final int returnAge;
        private final Set<UUID> watchers;
        public Camera(UUID id, ResourceLocation dimension, Scene scene,
                         RitualCameraReturn.Trip returning, int returnAge, Set<UUID> watchers) {
            this.id = id;
            this.dimension = dimension;
            this.scene = scene;
            this.returning = returning;
            this.returnAge = returnAge;
            this.watchers = watchers;
        }
        public UUID id() { return id; }
        public ResourceLocation dimension() { return dimension; }
        public Scene scene() { return scene; }
        public RitualCameraReturn.Trip returning() { return returning; }
        public int returnAge() { return returnAge; }
        public Set<UUID> watchers() { return watchers; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Camera other = (Camera) value; return java.util.Objects.equals(id, other.id) && java.util.Objects.equals(dimension, other.dimension) && java.util.Objects.equals(scene, other.scene) && java.util.Objects.equals(returning, other.returning) && java.util.Objects.equals(returnAge, other.returnAge) && java.util.Objects.equals(watchers, other.watchers);
        }
        @Override public int hashCode() { return java.util.Objects.hash(id, dimension, scene, returning, returnAge, watchers); }


        public Camera(UUID id, ResourceLocation dimension, Scene scene) {
            this(id, dimension, scene, null, 0, java.util.Collections.emptySet());
        }
        public Camera(UUID id, ResourceLocation dimension, Scene scene,
                      RitualCameraReturn.Trip returning, int returnAge) {
            this(id, dimension, scene, returning, returnAge, java.util.Collections.emptySet());
        }
        public boolean hidesPlayer(boolean viewerActive, UUID player) {
            return viewerActive && scene != null && watchers.contains(player);
        }
        private static void writeFrame(PacketBuffer buffer, RitualCameraReturn.Frame frame) {
            buffer.writeDouble(frame.x()); buffer.writeDouble(frame.y()); buffer.writeDouble(frame.z());
            buffer.writeFloat(frame.yaw()); buffer.writeFloat(frame.pitch());
        }
        private static RitualCameraReturn.Frame readFrame(PacketBuffer buffer) {
            return new RitualCameraReturn.Frame(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readFloat(), buffer.readFloat());
        }
        public static void encode(Camera packet, PacketBuffer buffer) {
            buffer.writeUniqueId(packet.id);
            Snapshot.encode(new Snapshot(packet.dimension, packet.scene == null ? LegacyCollections.of() : LegacyCollections.of(packet.scene)), buffer);
            buffer.writeBoolean(packet.returning != null);
            if (packet.returning != null) {
                writeFrame(buffer, packet.returning.from()); writeFrame(buffer, packet.returning.to());
                buffer.writeVarInt(packet.returning.duration()); buffer.writeVarInt(packet.returnAge);
            }
            buffer.writeVarInt(packet.watchers.size());
            for (UUID watcher : packet.watchers) buffer.writeUniqueId(watcher);
        }
        public static Camera decode(PacketBuffer buffer) {
            UUID id = buffer.readUniqueId();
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
                if (!watchers.add(buffer.readUniqueId())) throw new IllegalArgumentException("运镜玩家名单重复");
            }
            return new Camera(id, snapshot.dimension, scene, returning, returnAge, watchers);
        }
    }

    public static final net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper CHANNEL =
            net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.newSimpleChannel("goc_ritual");
    public static void register() {
        CHANNEL.registerMessage(Handler.class, Packet.class, 0, net.minecraftforge.fml.relauncher.Side.CLIENT);
    }
    public static void send(net.minecraft.entity.player.EntityPlayerMP player, Object value) { CHANNEL.sendTo(new Packet(value), player); }
    public static void broadcast(Object value) { CHANNEL.sendToAll(new Packet(value)); }
    public static final class Packet implements net.minecraftforge.fml.common.network.simpleimpl.IMessage {
        Object value;
        public Packet() { }
        Packet(Object value) { this.value = value; }
        @Override public void toBytes(io.netty.buffer.ByteBuf raw) {
            PacketBuffer b = new PacketBuffer(raw);
            if (value instanceof Snapshot) { b.writeByte(0); Snapshot.encode((Snapshot)value,b); }
            else if (value instanceof Impact) { b.writeByte(1); Impact.encode((Impact)value,b); }
            else if (value instanceof Tremors) { b.writeByte(2); Tremors.encode((Tremors)value,b); }
            else if (value instanceof Camera) { b.writeByte(3); Camera.encode((Camera)value,b); }
            else throw new IllegalArgumentException("未知仪式数据包");
        }
        @Override public void fromBytes(io.netty.buffer.ByteBuf raw) {
            PacketBuffer b = new PacketBuffer(raw);
            switch (b.readUnsignedByte()) {
                case 0: value=Snapshot.decode(b); break;
                case 1: value=Impact.decode(b); break;
                case 2: value=Tremors.decode(b); break;
                case 3: value=Camera.decode(b); break;
                default: throw new IllegalArgumentException("未知仪式数据包");
            }
            if (b.isReadable()) throw new IllegalArgumentException("仪式数据包有多余内容");
        }
        public void receive() {
            if(value instanceof Snapshot) clientReceiver.accept((Snapshot)value);
            else if(value instanceof Impact) impactReceiver.accept((Impact)value);
            else if(value instanceof Tremors) tremorReceiver.accept((Tremors)value);
            else if(value instanceof Camera) cameraReceiver.accept((Camera)value);
        }
    }
    public static final class Handler implements net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler<Packet,net.minecraftforge.fml.common.network.simpleimpl.IMessage> {
        @Override public net.minecraftforge.fml.common.network.simpleimpl.IMessage onMessage(Packet packet,net.minecraftforge.fml.common.network.simpleimpl.MessageContext context) {
            GeneratedMod.proxy.receive(packet::receive);
            return null;
        }
    }
    private RitualNetwork() { }
}
