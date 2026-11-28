package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NukeNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GeneratedMod.MOD_ID, "nuke_terminal"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    public static Consumer<Snapshot> clientReceiver = packet -> { };
    public record Input(int container, UUID session, String text) {
        static void encode(Input packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.container); buffer.writeUUID(packet.session); buffer.writeUtf(packet.text, NukeLogic.MAX_COMMAND);
        }
        static Input decode(FriendlyByteBuf buffer) {
            return new Input(buffer.readVarInt(), buffer.readUUID(), buffer.readUtf(NukeLogic.MAX_COMMAND));
        }
        static void handle(Input packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null && player.containerMenu instanceof NukeMenu menu && menu.containerId == packet.container) {
                    menu.input(player, packet.session, packet.text);
                }
            });
            context.setPacketHandled(true);
        }
    }
    public record Snapshot(int container, UUID session, boolean active, boolean editable, boolean startConfigured,
                           boolean stopConfigured, int mode, List<String> lines, String draft) {
        static void encode(Snapshot packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.container); buffer.writeUUID(packet.session);
            buffer.writeBoolean(packet.active); buffer.writeBoolean(packet.editable);
            buffer.writeBoolean(packet.startConfigured); buffer.writeBoolean(packet.stopConfigured);
            buffer.writeVarInt(packet.mode); buffer.writeVarInt(packet.lines.size());
            for (String line : packet.lines) buffer.writeUtf(line, NukeLogic.MAX_COMMAND);
            buffer.writeBoolean(packet.draft != null);
            if (packet.draft != null) buffer.writeUtf(packet.draft, NukeLogic.MAX_COMMAND);
        }
        static Snapshot decode(FriendlyByteBuf buffer) {
            int container = buffer.readVarInt(); UUID session = buffer.readUUID();
            boolean active = buffer.readBoolean(), editable = buffer.readBoolean();
            boolean start = buffer.readBoolean(), stop = buffer.readBoolean();
            int mode = buffer.readVarInt(), count = buffer.readVarInt();
            if (mode < NukeMenu.IDLE || mode > NukeMenu.EDIT_STOP || count < 0 || count > 64) throw new IllegalArgumentException("终端快照无效");
            List<String> lines = new ArrayList<>(count);
            for (int i = 0; i < count; i++) lines.add(buffer.readUtf(NukeLogic.MAX_COMMAND));
            String draft = buffer.readBoolean() ? buffer.readUtf(NukeLogic.MAX_COMMAND) : null;
            return new Snapshot(container, session, active, editable, start, stop, mode, List.copyOf(lines), draft);
        }
        static void handle(Snapshot packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> clientReceiver.accept(packet));
            context.setPacketHandled(true);
        }
    }
    public static void send(ServerPlayer player, Snapshot packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
    public static void register() {
        CHANNEL.registerMessage(0, Input.class, Input::encode, Input::decode, Input::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Snapshot.class, Snapshot::encode, Snapshot::decode, Snapshot::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    private NukeNetwork() { }
}
