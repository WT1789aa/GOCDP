package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keep non-camera participants above the build limit. Never move them to another chunk
 * during the wait. The position and original mode survive disconnects and auto-save. */
@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID)
public final class ScarIsolation {
    private static final String KEY="gocdp_settlement";
    static boolean affected(ServerPlayer p,ScarData.Zone z){
        return RitualCameraServer.watching(p,z.a.id()) ||
            Math.hypot(p.getX()-z.a.x(),p.getZ()-z.a.z())<=z.a.biomeRadius()+16*(p.server.getPlayerList().getViewDistance()+2);
    }
    static void update(ServerLevel l,ScarData d){
        for(ServerPlayer p:l.players()){
            var data=p.getPersistentData();
            if(!p.isAlive())continue;
            boolean lock=false,camera=false;
            for(var z:d.zones.values()){
                camera|=RitualCameraServer.watching(p,z.a.id());
                // Keep already isolated players safe during the opaque part of the farewell.
                boolean darkening=data.contains(KEY) && !z.reloaded && z.reveal>0
                        && z.age(l)-z.reveal<SeaTimeline.DARK;
                if((z.masking(l)||darkening)&&affected(p,z))lock=true;
            }
            if(camera)continue;
            if(!lock){
                if(data.contains(KEY))restore(p,true);
                continue;
            }
            if(!data.contains(KEY)){
                CompoundTag t=new CompoundTag();
                t.putDouble("X",p.getX());t.putDouble("Y",p.getY());t.putDouble("Z",p.getZ());
                t.putInt("Mode",p.gameMode.getGameModeForPlayer().getId());
                t.putBoolean("Flying",p.getAbilities().flying);
                data.put(KEY,t);
                p.stopRiding();p.ejectPassengers();
                if(p.isSleeping())p.stopSleepInBed(true,true);
            }
            var t=data.getCompound(KEY);
            if(!p.isSpectator())p.setGameMode(GameType.SPECTATOR);
            if(p.getCamera()!=p)p.setCamera(p);
            double x=t.getDouble("X"),y=l.getMaxBuildHeight()+12,z=t.getDouble("Z");
            if(p.position().distanceToSqr(x,y,z)>4)p.connection.teleport(x,y,z,p.getYRot(),p.getXRot());
            p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
        }
    }
    private static void restore(ServerPlayer p,boolean move){
        var data=p.getPersistentData();
        if(!data.contains(KEY))return;
        var t=data.getCompound(KEY);
        var mode=GameType.byId(t.getInt("Mode"));
        if(move){
            Vec3 pos=new Vec3(t.getDouble("X"),t.getDouble("Y"),t.getDouble("Z"));
            if(mode!=GameType.SPECTATOR&&!t.getBoolean("Flying"))pos=ScarLife.safe(p.serverLevel(),pos);
            p.teleportTo(pos.x,pos.y,pos.z);
        }
        if(p.isSpectator()&&mode!=GameType.SPECTATOR)p.setGameMode(mode);
        if(p.gameMode.getGameModeForPlayer()!=mode&&p.isSpectator())return;
        p.getAbilities().flying=p.getAbilities().mayfly&&t.getBoolean("Flying");
        p.onUpdateAbilities();p.fallDistance=0;data.remove(KEY);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p)restore(p,false);
    }
    @SubscribeEvent public static void interaction(PlayerInteractEvent e){
        if(e.isCancelable()&&e.getEntity() instanceof ServerPlayer p&&p.getPersistentData().contains(KEY))e.setCanceled(true);
    }
}
