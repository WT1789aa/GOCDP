package cn.blockforge.generated.gocdeploygocdeploygocd;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** Spawn restrictions are independent of the player's current game mode. */
@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID)
public final class ScarSpawn {
    private static final String LOST="gocdp_rest_missing_spawn";
    private static final String PERSISTED="PlayerPersisted";
    private static boolean blocked(ServerLevel level,BlockPos pos){
        if(level==null || pos==null)return false;
        Vec3 p=Vec3.atBottomCenterOf(pos);
        for(var zone:ScarData.get(level).near(p.x,p.z)){
            var a=zone.a;
            if(a.central(p))return true;
        }
        return false;
    }

    // Run after /execute redirects so relative coordinates use the actual
    // executor. A Brigadier failure also gives command blocks a zero result.
    private record Guard(Command<CommandSourceStack> original,boolean explicit)
            implements Command<CommandSourceStack>{
        public int run(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
            var src=ctx.getSource();
            BlockPos pos=explicit?BlockPosArgument.getSpawnablePos(ctx,"pos"):BlockPos.containing(src.getPosition());
            if(blocked(src.getLevel(),pos))throw new SimpleCommandExceptionType(
                    Component.literal("休止符中央打击区内无法设置重生点")).create();
            return original.run(ctx);
        }
    }
    @SubscribeEvent public static void command(CommandEvent event) {
        var builder=event.getParseResults().getContext().getLastChild();
        var cmd=builder.getCommand();
        if(cmd==null || cmd instanceof Guard || builder.getNodes().isEmpty())return;
        String name=builder.getNodes().get(0).getNode().getName();
        if(name.equals("spawnpoint") || name.equals("setworldspawn"))
            builder.withCommand(new Guard(cmd,builder.getArguments().containsKey("pos")));
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void setSpawn(PlayerSetSpawnEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer p) || event.getNewSpawn()==null)return;
        if(blocked(p.server.getLevel(event.getSpawnLevel()),event.getNewSpawn())){
            event.setCanceled(true);
            p.sendSystemMessage(Component.literal("休止符中央打击区内无法设置重生点"));
        }else p.getPersistentData().getCompound(PERSISTED).remove(LOST);
    }

    // Clear before vanilla validates the bed or consumes an anchor charge.
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent event){
        if(event.getEntity() instanceof ServerPlayer p) invalidate(p);
    }
    static void invalidate(ServerPlayer p){
        if(!blocked(p.server.getLevel(p.getRespawnDimension()),p.getRespawnPosition()))return;
        p.setRespawnPosition(Level.OVERWORLD,null,0,false,false);
        var tags=p.getPersistentData();
        var kept=tags.getCompound(PERSISTED);
        kept.putBoolean(LOST,true);
        tags.put(PERSISTED,kept);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void respawn(PlayerEvent.PlayerRespawnEvent event){
        if(event.getEntity() instanceof ServerPlayer p){
            var kept=p.getPersistentData().getCompound(PERSISTED);
            if(kept.getBoolean(LOST)){
                kept.remove(LOST);
                p.sendSystemMessage(Component.literal("你的重生点不存在"));
            }
        }
    }
    static void world(ServerLevel level){
        if(level.dimension()!=Level.OVERWORLD)return;
        BlockPos spawn=level.getSharedSpawnPos();
        if(!blocked(level,spawn))return;
        var data=ScarData.get(level);
        if(data.spawnRetry>level.getGameTime())return;
        data.spawnRetry=level.getGameTime()+100;
        Vec3 old=Vec3.atBottomCenterOf(spawn);
        Vec3 target=ScarLife.safe(level,old,true);
        if(!target.equals(old))level.setDefaultSpawnPos(BlockPos.containing(target),level.getSharedSpawnAngle());
    }
    private ScarSpawn(){}
}
