package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.EntityPlayerMP;

public final class NukeNetwork {
    public static Consumer<Snapshot> clientReceiver = packet -> { };
    public static final class Input {
        private final int container;
        private final UUID session;
        private final String text;
        public Input(int container, UUID session, String text) {
            this.container = container;
            this.session = session;
            this.text = text;
        }
        public int container() { return container; }
        public UUID session() { return session; }
        public String text() { return text; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Input other = (Input) value; return java.util.Objects.equals(container, other.container) && java.util.Objects.equals(session, other.session) && java.util.Objects.equals(text, other.text);
        }
        @Override public int hashCode() { return java.util.Objects.hash(container, session, text); }

        static void encode(Input packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.container); buffer.writeUniqueId(packet.session); buffer.writeString(packet.text);
        }
        static Input decode(PacketBuffer buffer) {
            return new Input(buffer.readVarInt(), buffer.readUniqueId(), buffer.readString(NukeLogic.MAX_COMMAND));
        }
    }
    public static final class Snapshot {
        private final int container;
        private final UUID session;
        private final boolean active;
        private final boolean editable;
        private final boolean startConfigured;
        private final boolean stopConfigured;
        private final int mode;
        private final List<String> lines;
        private final String draft;
        public Snapshot(int container, UUID session, boolean active, boolean editable, boolean startConfigured,
                           boolean stopConfigured, int mode, List<String> lines, String draft) {
            this.container = container;
            this.session = session;
            this.active = active;
            this.editable = editable;
            this.startConfigured = startConfigured;
            this.stopConfigured = stopConfigured;
            this.mode = mode;
            this.lines = lines;
            this.draft = draft;
        }
        public int container() { return container; }
        public UUID session() { return session; }
        public boolean active() { return active; }
        public boolean editable() { return editable; }
        public boolean startConfigured() { return startConfigured; }
        public boolean stopConfigured() { return stopConfigured; }
        public int mode() { return mode; }
        public List<String> lines() { return lines; }
        public String draft() { return draft; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Snapshot other = (Snapshot) value; return java.util.Objects.equals(container, other.container) && java.util.Objects.equals(session, other.session) && java.util.Objects.equals(active, other.active) && java.util.Objects.equals(editable, other.editable) && java.util.Objects.equals(startConfigured, other.startConfigured) && java.util.Objects.equals(stopConfigured, other.stopConfigured) && java.util.Objects.equals(mode, other.mode) && java.util.Objects.equals(lines, other.lines) && java.util.Objects.equals(draft, other.draft);
        }
        @Override public int hashCode() { return java.util.Objects.hash(container, session, active, editable, startConfigured, stopConfigured, mode, lines, draft); }

        static void encode(Snapshot packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.container); buffer.writeUniqueId(packet.session);
            buffer.writeBoolean(packet.active); buffer.writeBoolean(packet.editable);
            buffer.writeBoolean(packet.startConfigured); buffer.writeBoolean(packet.stopConfigured);
            buffer.writeVarInt(packet.mode); buffer.writeVarInt(packet.lines.size());
            for (String line : packet.lines) buffer.writeString(line);
            buffer.writeBoolean(packet.draft != null);
            if (packet.draft != null) buffer.writeString(packet.draft);
        }
        static Snapshot decode(PacketBuffer buffer) {
            int container = buffer.readVarInt(); UUID session = buffer.readUniqueId();
            boolean active = buffer.readBoolean(), editable = buffer.readBoolean();
            boolean start = buffer.readBoolean(), stop = buffer.readBoolean();
            int mode = buffer.readVarInt(), count = buffer.readVarInt();
            if (mode < NukeMenu.IDLE || mode > NukeMenu.EDIT_STOP || count < 0 || count > 64) throw new IllegalArgumentException("终端快照无效");
            List<String> lines = new ArrayList<>(count);
            for (int i = 0; i < count; i++) lines.add(buffer.readString(NukeLogic.MAX_COMMAND));
            String draft = buffer.readBoolean() ? buffer.readString(NukeLogic.MAX_COMMAND) : null;
            return new Snapshot(container, session, active, editable, start, stop, mode, LegacyCollections.copyOf(lines), draft);
        }
    }
    public static final net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper CHANNEL =
            net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.newSimpleChannel("goc_terminal");
    public static void send(EntityPlayerMP player,Snapshot snapshot){CHANNEL.sendTo(new Reply(snapshot),player);}
    public static void input(int container,UUID session,String text){CHANNEL.sendToServer(new Request(new Input(container,session,text)));}
    public static void register(){
        CHANNEL.registerMessage(RequestHandler.class,Request.class,0,net.minecraftforge.fml.relauncher.Side.SERVER);
        CHANNEL.registerMessage(ReplyHandler.class,Reply.class,1,net.minecraftforge.fml.relauncher.Side.CLIENT);
    }
    public static final class Request implements net.minecraftforge.fml.common.network.simpleimpl.IMessage {
        Input value;
        public Request(){} Request(Input value){this.value=value;}
        public void toBytes(io.netty.buffer.ByteBuf b){Input.encode(value,new PacketBuffer(b));}
        public void fromBytes(io.netty.buffer.ByteBuf b){value=Input.decode(new PacketBuffer(b));if(b.isReadable())throw new IllegalArgumentException("终端输入有多余内容");}
    }
    public static final class Reply implements net.minecraftforge.fml.common.network.simpleimpl.IMessage {
        Snapshot value;
        public Reply(){} Reply(Snapshot value){this.value=value;}
        public void toBytes(io.netty.buffer.ByteBuf b){Snapshot.encode(value,new PacketBuffer(b));}
        public void fromBytes(io.netty.buffer.ByteBuf b){value=Snapshot.decode(new PacketBuffer(b));if(b.isReadable())throw new IllegalArgumentException("终端快照有多余内容");}
    }
    public static final class RequestHandler implements net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler<Request,net.minecraftforge.fml.common.network.simpleimpl.IMessage>{
        public net.minecraftforge.fml.common.network.simpleimpl.IMessage onMessage(Request packet,net.minecraftforge.fml.common.network.simpleimpl.MessageContext context){
            EntityPlayerMP player=context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(()->{
                if(player.openContainer instanceof NukeMenu && player.openContainer.windowId==packet.value.container)
                    ((NukeMenu)player.openContainer).input(player,packet.value.session,packet.value.text);
            });return null;
        }
    }
    public static final class ReplyHandler implements net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler<Reply,net.minecraftforge.fml.common.network.simpleimpl.IMessage>{
        public net.minecraftforge.fml.common.network.simpleimpl.IMessage onMessage(Reply packet,net.minecraftforge.fml.common.network.simpleimpl.MessageContext context){GeneratedMod.proxy.receive(()->clientReceiver.accept(packet.value));return null;}
    }
    private NukeNetwork(){}
}
