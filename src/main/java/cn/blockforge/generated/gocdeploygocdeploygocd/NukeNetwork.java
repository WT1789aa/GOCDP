package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class NukeNetwork {
    public static Consumer<Snapshot> clientReceiver = packet -> { };

    public record Input(int container, UUID session, String text) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(GeneratedMod.id("nuke_input"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.of(
                (buffer, packet) -> {
                    buffer.writeVarInt(packet.container);
                    buffer.writeUUID(packet.session);
                    buffer.writeUtf(packet.text, NukeLogic.MAX_COMMAND);
                },
                buffer -> new Input(buffer.readVarInt(), buffer.readUUID(),
                        buffer.readUtf(NukeLogic.MAX_COMMAND)));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void handle(Input packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player
                        && player.containerMenu instanceof NukeMenu menu && menu.containerId == packet.container) {
                    menu.input(player, packet.session, packet.text);
                }
            });
        }
    }

    public record Snapshot(int container, UUID session, boolean active, boolean editable, boolean startConfigured,
                           boolean stopConfigured, int mode, List<String> lines, String draft)
            implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE = new Type<>(GeneratedMod.id("nuke_snapshot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = StreamCodec.of(
                (buffer, packet) -> encode(packet, buffer),
                Snapshot::decode);

        static void encode(Snapshot packet, RegistryFriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.container); buffer.writeUUID(packet.session);
            buffer.writeBoolean(packet.active); buffer.writeBoolean(packet.editable);
            buffer.writeBoolean(packet.startConfigured); buffer.writeBoolean(packet.stopConfigured);
            buffer.writeVarInt(packet.mode); buffer.writeVarInt(packet.lines.size());
            for (String line : packet.lines) buffer.writeUtf(line, NukeLogic.MAX_COMMAND);
            buffer.writeBoolean(packet.draft != null);
            if (packet.draft != null) buffer.writeUtf(packet.draft, NukeLogic.MAX_COMMAND);
        }

        static Snapshot decode(RegistryFriendlyByteBuf buffer) {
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

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void handle(Snapshot packet, IPayloadContext context) {
            context.enqueueWork(() -> clientReceiver.accept(packet));
        }
    }

    public static void send(ServerPlayer player, Snapshot packet) {
        PacketDistributor.sendToPlayer(player, packet);
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Input.TYPE, Input.CODEC, Input::handle);
        registrar.playToClient(Snapshot.TYPE, Snapshot.CODEC, Snapshot::handle);
    }

    private NukeNetwork() { }
}
