package cn.blockforge.generated.gocdeploygocdeploygocd;

import io.netty.buffer.Unpooled;
import java.util.UUID;
import java.util.Set;
import java.util.HashSet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** 使用真实网络缓冲区验证演出、停止、个人返程三类状态及非法字段。 */
public final class RitualCameraPacketTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void roundTrip(RitualNetwork.Camera packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            RitualNetwork.Camera.encode(packet, buf);
            check(RitualNetwork.Camera.decode(buf).equals(packet), "网络往返不得丢失状态或精度");
            check(buf.readableBytes() == 0, "不得遗留未读取字段");
        } finally { buf.release(); }
    }
    private static void rejected(RitualNetwork.Camera packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            RitualNetwork.Camera.encode(packet, buf);
            boolean failed = false;
            try { RitualNetwork.Camera.decode(buf); }
            catch (IllegalArgumentException expected) { failed = true; }
            check(failed, "非法回位轨道必须被拒绝");
        } finally { buf.release(); }
    }
    private static void rosterRejected(RitualNetwork.Camera empty, int count, UUID... entries) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            RitualNetwork.Camera.encode(empty, buf);
            buf.writerIndex(buf.writerIndex() - 1); // 替换结尾的空名单数量。
            buf.writeVarInt(count);
            for (UUID entry : entries) buf.writeUUID(entry);
            boolean failed = false;
            try { RitualNetwork.Camera.decode(buf); }
            catch (IllegalArgumentException expected) { failed = true; }
            check(failed, "非法名单应在分配或读取前被拒绝");
        } finally { buf.release(); }
    }
    public static void main(String[] args) {
        UUID id = UUID.randomUUID();
        ResourceLocation dimension = new ResourceLocation("minecraft", "overworld");
        var scene = new RitualNetwork.Scene(id, -23.75, 70.125, 1234.5, RitualSequence.TOTAL_TICKS - 1,
                false, RitualOptions.AUTO_HEIGHT, RitualOptions.AUTO_HEIGHT);
        var from = new RitualCameraReturn.Frame(-100.25, 65.62, 200.875, 921.068F, -24.9F);
        var to = new RitualCameraReturn.Frame(2034.5, -32.75, -8000.125, -179.5F, 78.25F);
        var trip = RitualCameraReturn.between(from, to);
        roundTrip(new RitualNetwork.Camera(id, dimension, scene));
        roundTrip(new RitualNetwork.Camera(id, dimension, null));
        for (int age = 0; age <= trip.duration(); age++)
            roundTrip(new RitualNetwork.Camera(id, dimension, scene, trip, age));
        // 两位玩家返回不同目标且时长独立，不能共享成全服同一终点。
        var nearTrip = RitualCameraReturn.between(from, new RitualCameraReturn.Frame(-99, 65.62, 200, 0, 0));
        check(nearTrip.duration() < trip.duration(), "每位玩家按各自距离计时");
        roundTrip(new RitualNetwork.Camera(id, dimension, scene, nearTrip, 0));
        rejected(new RitualNetwork.Camera(id, dimension, null, trip, 0));
        rejected(new RitualNetwork.Camera(id, dimension, scene, trip, -1));
        rejected(new RitualNetwork.Camera(id, dimension, scene, trip, trip.duration() + 1));
        rejected(new RitualNetwork.Camera(id, dimension, scene, new RitualCameraReturn.Trip(from, to, 0), 0));
        rejected(new RitualNetwork.Camera(id, dimension, scene, new RitualCameraReturn.Trip(from, to, 51), 0));
        rejected(new RitualNetwork.Camera(id, dimension, scene,
                new RitualCameraReturn.Trip(from, new RitualCameraReturn.Frame(Double.NaN, 0, 0, 0, 0), 10), 0));
        rejected(new RitualNetwork.Camera(id, dimension, scene,
                new RitualCameraReturn.Trip(from, new RitualCameraReturn.Frame(0, 0, 0, Float.NaN, 0), 10), 0));
        rejected(new RitualNetwork.Camera(id, dimension, scene,
                new RitualCameraReturn.Trip(from, new RitualCameraReturn.Frame(0, 0, 0, 0, 91), 10), 0));
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID(), outsider = UUID.randomUUID();
        Set<UUID> live = new HashSet<>(Set.of(alice, bob));
        var watching = new RitualNetwork.Camera(id, dimension, scene, null, 0, live);
        live.clear();
        check(watching.watchers().size() == 2, "名单必须为不可变快照，不能引用服务端活动Map");
        roundTrip(watching);
        check(watching.hidesPlayer(true, bob) && watching.hidesPlayer(true, alice), "双方运镜互相隐藏并避免自己头部挡镜头");
        check(!watching.hidesPlayer(false, bob), "未运镜的观察者不能被影响");
        check(!watching.hidesPlayer(true, outsider), "运镜中的观察者仍能看见非运镜玩家");
        var returnPacket = new RitualNetwork.Camera(id, dimension, scene, trip, 0, Set.of(alice, bob));
        roundTrip(returnPacket);
        check(returnPacket.hidesPlayer(true, bob), "个人回位期间继续隐藏运镜玩家");
        var bobLeft = new RitualNetwork.Camera(id, dimension, scene, trip, 2, Set.of(alice));
        roundTrip(bobLeft);
        check(!bobLeft.hidesPlayer(true, bob) && bobLeft.hidesPlayer(true, alice), "有人先退出或完成回位，仅恢复该玩家显示");
        var stopped = new RitualNetwork.Camera(id, dimension, null);
        check(!stopped.hidesPlayer(true, alice), "停止后立即恢复显示");
        Set<UUID> many = new HashSet<>();
        for (int i = 0; i < 256; i++) many.add(new UUID(0, i));
        roundTrip(new RitualNetwork.Camera(id, dimension, scene, null, 0, many));
        rosterRejected(new RitualNetwork.Camera(id, dimension, scene), -1);
        rosterRejected(new RitualNetwork.Camera(id, dimension, scene), Integer.MAX_VALUE);
        rosterRejected(new RitualNetwork.Camera(id, dimension, scene), 2, alice);
        rosterRejected(new RitualNetwork.Camera(id, dimension, scene), 2, alice, alice);
        rejected(new RitualNetwork.Camera(id, dimension, null, null, 0, Set.of(alice)));
        System.out.println("真实网络缓冲区回归通过：演出、停止、逐刻回位、运镜玩家名单往返与互相隐藏、个人退出及非法数据拒绝。");
    }
}
