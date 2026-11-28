package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.function.Supplier;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.util.text.ITextComponent;

public final class LegacyCommandSource {
    private final ICommandSender sender;
    public LegacyCommandSource(ICommandSender sender) { this.sender=sender; }
    public MinecraftServer getServer() { return sender.getServer(); }
    public WorldServer getLevel() { return (WorldServer)sender.getEntityWorld(); }
    public EntityPlayerMP getPlayer() { return sender.getCommandSenderEntity() instanceof EntityPlayerMP ? (EntityPlayerMP)sender.getCommandSenderEntity() : null; }
    public void sendSuccess(Supplier<ITextComponent> text, boolean broadcast) { sender.sendMessage(text.get()); }
}
