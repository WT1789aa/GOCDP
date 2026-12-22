package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID)
public final class ScarLife {
    private static final UUID LIMIT=UUID.fromString("d282a3e1-b2c8-4d16-bcd4-220161120010");
    private record Sample(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim,Vec3 pos){}
    private static final Map<LivingEntity,Sample> history=new WeakHashMap<>();
    static boolean exempt(LivingEntity e){
        return e instanceof ArmorStand || e.isSpectator() || e instanceof ServerPlayer p && p.isCreative();
    }
    static void erase(LivingEntity e,boolean tear){
        if(exempt(e)||!e.isAlive()) return;
        history.remove(e);
        e.stopRiding();e.ejectPassengers();
        if(e instanceof Mob mob && mob.isLeashed()) mob.dropLeash(true,false);
        if(e instanceof ServerPlayer p){
            var messages=p.level().getGameRules().getRule(GameRules.RULE_SHOWDEATHMESSAGES);
            boolean prev=messages.get();
            try {
                if(prev)messages.set(false,null);
                p.kill();
            } finally {
                if(prev)messages.set(true,null);
            }
            if(!p.isAlive())p.sendSystemMessage(Component.literal(p.getGameProfile().getName()+
                    (tear?"被空间撕裂":"未存在过")));
        } else if(e instanceof EnderDragon) e.kill();
        else e.discard();
    }
    @SubscribeEvent public static void teleport(EntityTeleportEvent e){
        if(e.getEntity() instanceof LivingEntity living && living.level() instanceof ServerLevel){
            history.remove(living);
            limit(living,1);
        }
    }
    private static boolean blocked(ServerLevel level,double x,double z){
        for(var zone:ScarData.get(level).near(x,z))
            if((zone.cleared || zone.active) && zone.a.protectsColumn(x,z))return true;
        return false;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void spawn(MobSpawnEvent.SpawnPlacementCheck event){
        if(event.getSpawnType()!=MobSpawnType.NATURAL || !(event.getLevel() instanceof ServerLevel l))return;
        BlockPos p=event.getPos();
        if(blocked(l,p.getX()+.5,p.getZ()+.5))event.setResult(Event.Result.DENY);
    }
    private static final String GENERATED="gocdp:check_generated_spawn";
    @SubscribeEvent public static void finalizeMob(MobSpawnEvent.FinalizeSpawn event){
        var type=event.getSpawnType();
        if(type!=MobSpawnType.NATURAL && type!=MobSpawnType.CHUNK_GENERATION)return;
        var mob=event.getEntity();
        if(event.getLevel() instanceof ServerLevel l && l.getServer().isSameThread()){
            if(blocked(l,event.getX(),event.getZ()))event.setSpawnCancelled(true);
        }else{
            // WorldGenRegion may be on a worker. Check saved data only at server admission.
            mob.getPersistentData().putBoolean(GENERATED,true);
        }
    }
    @SubscribeEvent public static void generated(net.minecraftforge.event.entity.EntityJoinLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel l) || !(event.getEntity() instanceof Mob mob))return;
        var tag=mob.getPersistentData();
        if(!tag.getBoolean(GENERATED))return;
        tag.remove(GENERATED);
        if(blocked(l,mob.getX(),mob.getZ()))event.setCanceled(true);
    }
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event){
        var e=event.getEntity();
        if(e.level() instanceof ServerLevel l && e.isAlive()) apply(l,e,true);
    }
    static void refresh(ServerLevel l){
        for(var e:new ArrayList<>(history.keySet())) if(e!=null && e.level()==l)apply(l,e,false);
    }
    private static void apply(ServerLevel l,LivingEntity e,boolean lethal){
        Vec3 p=e.position();
        var nearby=ScarData.get(l).near(p.x,p.z);
        if(nearby.isEmpty() || exempt(e)){
            if(history.remove(e)!=null || e instanceof ServerPlayer)limit(e,1);
            return;
        }
        var prev=history.put(e,new Sample(l.dimension(),p));
        Vec3 from=prev==null || e.tickCount<=1 || prev.dim!=l.dimension()?p:prev.pos;
        Vec3 step=p.subtract(from);
        boolean tear=false;
        double f=1;
        for(var z:nearby){
            if(!z.active || !z.terrain.ready(p.x,p.z))continue;
            var s=z.a;
            if(lethal && (s.crossesCore(from,p))){erase(e,false);return;}
            if(lethal && s.touches(e.getBoundingBox().move(step.scale(-1)),step))tear=true;
            if(s.contains(p)) f=Math.min(f,Scar.factor(s.localDistance(p.x-s.x(),p.z-s.z())));
        }
        if(tear)erase(e,true);else limit(e,f);
    }
    private static void limit(LivingEntity e,double f){
        var max=e.getAttribute(Attributes.MAX_HEALTH);
        if(max==null)return;
        var old=max.getModifier(LIMIT);
        if(f>=1 && old==null)return;
        if(f<1 && old!=null && (Math.abs(old.getAmount()-(f-1))<.003 || e.tickCount%4!=0))return;
        if(old==null || Math.abs(old.getAmount()-(f-1))>1e-6){
            if(old!=null)max.removeModifier(LIMIT);
            if(f<1)max.addTransientModifier(new AttributeModifier(LIMIT,"GOCDP Rest",f-1,AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        if(e.getHealth()>e.getMaxHealth()){
            e.setHealth(e.getMaxHealth());
            // Send the new value before vanilla hurtTo receives a health delta.
            if(e instanceof ServerPlayer p)RitualNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(()->p),
                new ScarClamp(p.getId(),e.getHealth()));
        }
    }
    static Vec3 safe(ServerLevel l,Vec3 pos) {
        return safe(l,pos,false);
    }
    static Vec3 safe(ServerLevel l,Vec3 pos,boolean world) {
        var d=ScarData.get(l);
        if(d.near(pos.x,pos.z).stream().noneMatch(z->z.a.contains(pos)))return pos;
        BlockPos b=BlockPos.containing(pos);
        if(!world && !hazard(d,pos,0) && l.hasChunkAt(b) && l.getBlockState(b.below()).isCollisionShapeFullBlock(l,b.below())
                && l.isEmptyBlock(b) && l.isEmptyBlock(b.above()))return pos;
        int margin=world?2*Math.min(4096,l.getGameRules().getInt(GameRules.RULE_SPAWN_RADIUS)):0;
        if(hazard(d,pos,margin)){
            // Jump past the exclusion discs before asking for terrain. No walking thousands of chunks.
            Vec3 fallback=null;
            for(int ray=0;ray<16;ray++){
                double vx=Math.cos(ray*Math.PI/8),vz=Math.sin(ray*Math.PI/8);
                double offset=0;
                for(int n=0;n<=d.zones.size();n++){
                    double before=offset;
                    for(var zone:d.zones.values()){
                        var a=zone.a;
                        double dx=pos.x-a.x(),dz=pos.z-a.z(),radius=90.*a.scale()+margin*1.2+8;
                        double along=dx*vx+dz*vz;
                        double disc=radius*radius-Math.pow(dx*vz-dz*vx,2);
                        if(disc>=0&&offset>=-along-Math.sqrt(disc)&&offset<=-along+Math.sqrt(disc))
                            offset=-along+Math.sqrt(disc)+8;
                    }
                    if(before==offset)break;
                }
                int x=(int)Math.floor(pos.x+vx*offset),z=(int)Math.floor(pos.z+vz*offset);
                if(!l.getWorldBorder().isWithinBounds(new BlockPos(x,0,z))||hazard(d,new Vec3(x,pos.y,z),margin))continue;
                if(world&&fallback==null)fallback=new Vec3(x+.5,pos.y,z+.5);
                var chunk=l.getChunk(x>>4,z>>4);
                for(int k=0;k<256;k++){
                    int u=(x&~15)+(k&15),v=(z&~15)+(k>>4);
                    int y=chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,u&15,v&15)+1;
                    BlockPos feet=new BlockPos(u,y,v);
                    Vec3 candidate=Vec3.atBottomCenterOf(feet);
                    if(y<=l.getMinBuildHeight()||y>=l.getMaxBuildHeight()-1||hazard(d,candidate,margin)
                         ||!l.getWorldBorder().isWithinBounds(feet)||!l.isEmptyBlock(feet)||!l.isEmptyBlock(feet.above()))continue;
                    if(chunk.getBlockState(feet.below()).isCollisionShapeFullBlock(l,feet.below()))return candidate;
                    if(chunk.getBlockState(feet.below()).getFluidState().is(net.minecraft.tags.FluidTags.WATER))fallback=candidate;
                }
            }
            if(fallback!=null)return fallback;
        }
        Vec3 water=null,alternate=null;
        for(int r=8;r<=352;r+=8) for(int j=0;j<24;j++){
            int x=b.getX()+(int)(r*Math.cos(j*Math.PI/12)), z=b.getZ()+(int)(r*Math.sin(j*Math.PI/12));
            var c=l.getChunkSource().getChunkNow(x>>4,z>>4);
            if(c==null)continue;
            int y=c.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x&15,z&15)+1;
            BlockPos floor=new BlockPos(x,y-1,z);
            Vec3 target=new Vec3(x+.5,y,z+.5);
            if(y>=l.getMaxBuildHeight()-1 || !l.getWorldBorder().isWithinBounds(floor))continue;
            if(y<=l.getMinBuildHeight()) {
                Vec3 air=new Vec3(x+.5,b.getY(),z+.5);
                if(alternate==null && world && !hazard(d,air,0))alternate=air;
                continue;
            }
            if(hazard(d,target,0))continue;
            var state=c.getBlockState(floor);
            if(!l.isEmptyBlock(floor.above()) || !l.isEmptyBlock(floor.above(2)))continue;
            if(state.isCollisionShapeFullBlock(l,floor) && state.getFluidState().isEmpty()){
                if(!world || !hazard(d,target,margin))return target;
                if(alternate==null)alternate=target;
            }else if(water==null && state.getFluidState().is(net.minecraft.tags.FluidTags.WATER))water=target;
        }
        if(water!=null)return water;
        if(alternate!=null)return alternate;
        return pos;
    }
    private static boolean hazard(ScarData d,Vec3 p,int margin){
        for(var z:d.near(p.x,p.z)){
            double x=p.x-z.a.x(),b=p.z-z.a.z();
            if(z.a.localDistance(x,b)<83+margin/(double)z.a.scale() || Scar.sea(x/z.a.scale(),b/z.a.scale()))return true;
        }
        return false;
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent ev){
        history.remove(ev.getEntity());
        if(ev.getEntity() instanceof ServerPlayer p && !exempt(p)){
            Vec3 a=safe(p.serverLevel(),p.position());
            if(!a.equals(p.position()))p.teleportTo(a.x,a.y,a.z);
        }
    }
}
