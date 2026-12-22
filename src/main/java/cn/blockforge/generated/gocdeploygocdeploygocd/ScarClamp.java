package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record ScarClamp(int entity,float value){
    public static java.util.function.Consumer<ScarClamp> receiver=p->{};
    static void encode(ScarClamp p,FriendlyByteBuf b){b.writeVarInt(p.entity);b.writeFloat(p.value);}
    static ScarClamp decode(FriendlyByteBuf b){return new ScarClamp(b.readVarInt(),b.readFloat());}
    static void handle(ScarClamp p,java.util.function.Supplier<NetworkEvent.Context> ctx){
        ctx.get().enqueueWork(()->receiver.accept(p));ctx.get().setPacketHandled(true);
    }
}
