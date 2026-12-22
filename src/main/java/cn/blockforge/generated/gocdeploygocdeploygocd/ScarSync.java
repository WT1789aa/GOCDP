package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.*;
import java.util.function.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

public record ScarSync(ResourceLocation dimension,List<View> zones) {
    public record View(Scar scar,int age,int reveal,boolean active,boolean affected) {}
    public static Consumer<ScarSync> client=p->{};
    public static void encode(ScarSync s,FriendlyByteBuf b){
        b.writeResourceLocation(s.dimension);
        b.writeVarInt(s.zones.size());
        for(View v:s.zones){
            Scar a=v.scar;
            b.writeUUID(a.id());b.writeDouble(a.x());b.writeDouble(a.y());b.writeDouble(a.z());
            b.writeVarInt(a.scale());b.writeVarInt(v.age);b.writeVarInt(v.reveal);b.writeBoolean(v.active);b.writeBoolean(v.affected);
        }
    }
    public static ScarSync decode(FriendlyByteBuf b){
        ResourceLocation dim=b.readResourceLocation();
        int n=b.readVarInt();
        if(n<0 || n>4096) throw new IllegalArgumentException("Invalid scar count");
        List<View> out=new ArrayList<>();
        for(int i=0;i<n;i++) out.add(new View(new Scar(b.readUUID(),b.readDouble(),b.readDouble(),b.readDouble(),0,b.readVarInt()),
                b.readVarInt(),b.readVarInt(),b.readBoolean(),b.readBoolean()));
        return new ScarSync(dim,out);
    }
    public static void handle(ScarSync packet,Supplier<NetworkEvent.Context> supplier){
        var ctx=supplier.get();
        ctx.enqueueWork(()->client.accept(packet));
        ctx.setPacketHandled(true);
    }
}
