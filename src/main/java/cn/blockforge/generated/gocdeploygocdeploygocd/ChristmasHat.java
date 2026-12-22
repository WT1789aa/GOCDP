package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID)
public final class ChristmasHat extends Item implements Equipable {
    private static final String GREETING = "Merry Christmas！";
    private static final int[] COLORS = {
            0xff4747,0xff9940,0xffdf58,0xbafb57,0x58ee82,0x34f9cc,
            0x54edff,0x50bdff,0x86a0ff,0xbc87ff,0xed7dff,0xff76b5,
            0xff646c,0xffac54,0x8dec69,0xffec89
    };

    public ChristmasHat() { super(new Properties().stacksTo(1)); }
    @Override public EquipmentSlot getEquipmentSlot() { return EquipmentSlot.HEAD; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this,level,player,hand);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, java.util.List<Component> lines,
                                          net.minecraft.world.item.TooltipFlag flag) {
        lines.add(Component.translatable("item.gocdeploy_gocdeploy_gocd.christmas_hat.desc")
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    public static Component greeting() {
        MutableComponent message=Component.empty();
        for(int i=0;i<GREETING.length();i++) {
            int color=COLORS[i];
            message.append(Component.literal(GREETING.substring(i,i+1))
                    .withStyle(style -> style.withColor(color).withBold(true)));
        }
        return message;
    }

    @SubscribeEvent
    public static void equip(LivingEquipmentChangeEvent event) {
        if(event.getSlot()==EquipmentSlot.HEAD && event.getEntity() instanceof ServerPlayer player
                && event.getTo().is(NukeRegistry.HAT.get()) && !event.getFrom().is(NukeRegistry.HAT.get()))
            player.sendSystemMessage(greeting());
    }
}
