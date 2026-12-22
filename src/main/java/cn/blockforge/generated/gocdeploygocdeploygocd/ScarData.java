package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.network.PacketDistributor;
import com.mojang.brigadier.arguments.StringArgumentType;

@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID)
public final class ScarData extends SavedData {
    private static GameRules.Key<GameRules.BooleanValue> rule,ultra,aggressive;
    private static final Map<MinecraftServer,ScarPace> pacing=new WeakHashMap<>();
    static boolean fast(ServerLevel level){return level.getGameRules().getBoolean(aggressive);}
    private static final Map<ServerLevel,Set<Long>> loaded=new WeakHashMap<>();
    @SubscribeEvent public static void loadChunk(net.minecraftforge.event.level.ChunkEvent.Load event){
        if(!(event.getLevel() instanceof ServerLevel l)||!(event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk c))return;
        var p=c.getPos();
        loaded.computeIfAbsent(l,k->new HashSet<>()).add(p.toLong());
        var d=get(l);
        for(Zone z:d.near(p.getMiddleBlockX(),p.getMiddleBlockZ())){
            var w=z.terrain.work;
            if(w==null)continue;
            int i=w.index(p.x,p.z);
            if(i<0||w.done.get(i))continue;
            if(z.reveal==0)w.loaded(p.x,p.z);
            else w.firstVisit(l,z.terrain,c,i);
            d.setDirty();
        }
    }
    @SubscribeEvent public static void unloadChunk(net.minecraftforge.event.level.ChunkEvent.Unload event){
        if(event.getLevel() instanceof ServerLevel l && loaded.containsKey(l))loaded.get(l).remove(event.getChunk().getPos().toLong());
    }
    @SuppressWarnings("unchecked")
    private static GameRules.Key<GameRules.BooleanValue> create(String name,String warning) throws ReflectiveOperationException {
        java.util.function.BiConsumer<MinecraftServer,GameRules.BooleanValue> callback=(server,value)->{
            if(server!=null && value.get())server.getPlayerList().broadcastSystemMessage(
                Component.literal(warning).withStyle(net.minecraft.ChatFormatting.RED,net.minecraft.ChatFormatting.BOLD),false);
        };
        var type=ObfuscationReflectionHelper.findMethod(GameRules.BooleanValue.class,"m_46252_",boolean.class,java.util.function.BiConsumer.class).invoke(null,false,callback);
        return (GameRules.Key<GameRules.BooleanValue>)ObfuscationReflectionHelper.findMethod(GameRules.class,"m_46189_",
                    String.class,GameRules.Category.class,GameRules.Type.class).invoke(null,name,GameRules.Category.MISC,type);
    }
    static void register(){
        try{
            rule=create("gocdpterraindestruction","⚠ 地形破坏已开启！性能要求极大，破坏力极强且不可逆。可能长时间等待并占用大量内存和磁盘，请先备份存档！");
            aggressive=create("gocdpterrainaggressiveprocessing","⚠ 激进运算已开启！CPU、内存和磁盘负载将显著增加，可能导致严重卡顿或崩溃。请先备份存档！可随时设为 false 恢复常规运算。");
            ultra=create("gocdpterrainultradestruction","⚠ 超级破坏已开启！地形破坏开启时破坏半径达 5200 格，群系半径达 6400 格。请备份存档！");
        }catch(ReflectiveOperationException ex){ throw new IllegalStateException(ex); }
    }
    static final class Zone {
        final Scar a;
        final ScarTerrain terrain;
        ScarWork repair;
        boolean cleared,reloaded;
        int settleTicks;
        boolean masking(ServerLevel l){return terrain.work!=null && reveal==0 && age(l)>=SeaTimeline.ISOLATE;}
        int reveal;
        boolean active;
        Zone(Scar a){this.a=a;terrain=new ScarTerrain(a);}
        int age(ServerLevel l){return (int)Math.min(2000000000,Math.max(0,l.getGameTime()-a.start()));}
    }
    final Map<UUID,Zone> zones=new LinkedHashMap<>();
    private final Map<Long,List<Zone>> index=new HashMap<>();
    private final Set<UUID> sent=new HashSet<>();
    private int turn;
    long spawnRetry;
    private boolean sync;
    static ScarData get(ServerLevel l){
        return l.getDataStorage().computeIfAbsent(ScarData::load,ScarData::new,"gocdp_scars");
    }
    private static long key(int x,int z){return net.minecraft.world.level.ChunkPos.asLong(x,z);}
    List<Zone> near(double x,double z){
        if(index.isEmpty())return List.of();
        return index.getOrDefault(key((int)Math.floor(x)>>7,(int)Math.floor(z)>>7),List.of());
    }
    private void add(Zone zone){
        zones.put(zone.a.id(),zone);
        int x=(int)Math.floor(zone.a.x())>>7,z=(int)Math.floor(zone.a.z())>>7;
        int range=zone.a.biomeRadius()/128+1;
        for(int i=-range;i<=range;i++) for(int j=-range;j<=range;j++)
            index.computeIfAbsent(key(x+i,z+j),k->new ArrayList<>()).add(zone);
    }
    static void impact(ServerLevel l,UUID id,Vec3 p){
        if(l==null || !l.getGameRules().getBoolean(rule)) return;
        var data=get(l);
        if(data.zones.containsKey(id)) return;
        Zone z=new Zone(new Scar(id,p.x,p.y,p.z,l.getGameTime(),l.getGameRules().getBoolean(ultra)?20:10));
        data.add(z);
        for(long key:loaded.getOrDefault(l,Set.of()))z.terrain.work.loaded(net.minecraft.world.level.ChunkPos.getX(key),net.minecraft.world.level.ChunkPos.getZ(key));
        data.sync=true;data.setDirty();
        data.spawnRetry=0;
        ScarSpawn.world(l);
        for(ServerPlayer player:l.getServer().getPlayerList().getPlayers())
            if(!player.isAlive())ScarSpawn.invalidate(player);
    }
    static boolean holding(ServerLevel l,UUID id){
        var z=get(l).zones.get(id);
        return z!=null && (z.reveal==0 || !z.active);
    }
    @Override public CompoundTag save(CompoundTag root){
        ListTag list=new ListTag();
        for(Zone z:zones.values()){
            var a=z.a;
            CompoundTag t=new CompoundTag();
            t.putUUID("Id",a.id());t.putDouble("X",a.x());t.putDouble("Y",a.y());t.putDouble("Z",a.z());
            t.putLong("Start",a.start());t.putInt("Version",a.scale()==1?1:z.terrain.materials?3:2);t.putInt("Scale",a.scale());t.putInt("Reveal",z.reveal);
            t.putBoolean("Cleared",z.cleared);t.putBoolean("Active",z.active);
            if(z.repair!=null){
                var repair=new CompoundTag();
                z.repair.save(repair);
                t.put("WaterRepair",repair);
            }
            if(z.terrain.work!=null)z.terrain.work.save(t);else t.putIntArray("Progress",z.terrain.cursor);list.add(t);
        }
        root.put("Zones",list);return root;
    }
    private static ScarData load(CompoundTag root){
        var data=new ScarData();
        for(Tag tag:root.getList("Zones",Tag.TAG_COMPOUND)){
            CompoundTag t=(CompoundTag)tag;
            Zone z=new Zone(new Scar(t.getUUID("Id"),t.getDouble("X"),t.getDouble("Y"),t.getDouble("Z"),t.getLong("Start"),t.getInt("Version")>=2?t.getInt("Scale"):1));
            if(z.terrain.work!=null){
                z.terrain.materials=t.getInt("Version")>=3;
                z.terrain.work.restore(t);
                if(t.contains("WaterRepair")){
                    z.repair=new ScarWork(z.a,(BitSet)z.terrain.work.done.clone());
                    z.repair.restore(t.getCompound("WaterRepair"));
                }
                z.cleared=t.getBoolean("Cleared");z.reveal=t.getInt("Reveal");z.active=t.getBoolean("Active");
                data.add(z);continue;
            }
            int[] work=t.getIntArray("Progress");
            if(work.length!=ScarTerrain.N) continue;
            System.arraycopy(work,0,z.terrain.cursor,0,work.length);
            // Restart never repeats the one-shot wipe or the cinematic.
            z.cleared=true;z.reveal=t.getInt("Reveal");z.active=t.getBoolean("Active");
            z.reloaded=true;
            data.add(z);
        }
        return data;
    }
    static void tick(MinecraftServer server){
        ScarTerrain.Budget budget=null;
        var levels=new ArrayList<ServerLevel>();
        server.getAllLevels().forEach(levels::add);
        Collections.rotate(levels,server.getTickCount());
        for(ServerLevel l:levels){
            ScarData d=get(l);
            ScarIsolation.update(l,d);
            if(d.zones.isEmpty()) continue;
            ScarSpawn.world(l);
            long now=l.getGameTime();
            List<Zone> tasks=new ArrayList<>();
            for(Zone z:d.zones.values()){
                int t=z.age(l);
                Scar a=z.a;
                if(!z.cleared && t>=42){
                    z.cleared=true;d.setDirty();
                    List<LivingEntity> targets=new ArrayList<>();
                    for(var entity:l.getAllEntities())if(entity instanceof LivingEntity e && a.contains(e.position()))targets.add(e);
                    for(var e:targets)ScarLife.erase(e,false);
                }
                if(t>=SeaTimeline.WORK || z.reloaded){
                    var w=z.terrain.work;
                    if(w!=null){
                        if(z.reveal!=0)w.flushEdges(l);
                        if(z.repair!=null){
                            if(z.repair.quiet>=12){
                                z.repair.release(l);z.repair=null;d.setDirty();
                                server.getPlayerList().broadcastSystemMessage(Component.literal("灾区水体修复完成 "+z.a.id()),false);
                            }else tasks.add(z);
                        }
                        if(z.reveal==0){
                            if(w.quiet>=12 && t>=266){
                                z.reveal=t;d.sync=true;d.setDirty();
                            }else tasks.add(z);
                        }else if(!z.active && ++z.settleTicks>=94){
                            z.active=true;d.sync=true;d.setDirty();
                        }
                        continue;
                    }
                    if(now>=z.terrain.revisit) tasks.add(z);
                    if(z.reveal==0 && (z.reloaded || t>=356 || t>=266 && z.terrain.nearReady(l))){
                        z.reveal=Math.max(1,t); d.sync=true; d.setDirty();
                    }
                    if(!z.active && z.reveal>0 && t>=z.reveal+94){
                        z.active=true; d.sync=true; d.setDirty();
                    }
                }
            }
            if(!tasks.isEmpty()){
                if(budget==null){
                    budget=new ScarTerrain.Budget(pacing.computeIfAbsent(server,k->new ScarPace()).sample(server,fast(l)));
                    if(budget.window>1){
                        int jobs=0;
                        for(var level:levels)for(var zone:get(level).zones.values())
                            if(zone.repair!=null||zone.reveal==0&&zone.terrain.work!=null)jobs++;
                        budget.window=Math.max(1,budget.window/Math.max(1,jobs));
                    }
                }
                int base=Math.floorMod(d.turn++,tasks.size());
                for(int i=0;i<tasks.size() && budget.available();i++){
                    var z=tasks.get((base+i)%tasks.size());
                    int before=budget.columns+budget.biomes;
                    if(z.repair!=null)z.repair.process(l,z.terrain,budget);
                    else z.terrain.process(l,budget,now);
                    if(before<budget.columns+budget.biomes)d.setDirty();
                }
            }
            if(d.sync || now%10==0 || d.zones.values().stream().anyMatch(z->SeaTimeline.sync(z.age(l)))) d.send(l);
        }
    }
    @SubscribeEvent public static void logout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer p)
            for(var l:p.server.getAllLevels())get(l).sent.remove(p.getUUID());
    }
    private void send(ServerLevel l){
        sync=false;
        if(zones.isEmpty())sent.clear();
        for(ServerPlayer p:l.players()){
            List<ScarSync.View> list=new ArrayList<>();
            for(Zone z:zones.values()){
                Scar a=z.a;
                if(Math.hypot(a.x()-p.getX(),a.z()-p.getZ())>a.skyRadius()+600 && !RitualCameraServer.watching(p,a.id())) continue;
                list.add(new ScarSync.View(a,z.reloaded?10000:z.age(l),z.reloaded?1:z.reveal,z.active,ScarIsolation.affected(p,z)));
            }
            if(!zones.isEmpty() && list.isEmpty() && !sent.remove(p.getUUID())) continue;
            if(!list.isEmpty())sent.add(p.getUUID());
            if(list.size()>4096)list=list.subList(list.size()-4096,list.size());
            RitualNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new ScarSync(l.dimension().location(),list));
        }
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void joined(net.minecraftforge.event.entity.player.PlayerEvent event){
        if((event instanceof net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent ||
            event instanceof net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent ||
            event instanceof net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent) && event.getEntity() instanceof ServerPlayer p)
            get(p.serverLevel()).sync=true;
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("gocdp").requires(s->s.hasPermission(2))
            .then(Commands.literal("anomaly")
                .then(Commands.literal("repairwater").then(Commands.argument("id",StringArgumentType.word())
                    .executes(ctx->{
                        String id=StringArgumentType.getString(ctx,"id");
                        for(ServerLevel l:ctx.getSource().getServer().getAllLevels()){
                            var d=get(l);
                            for(Zone z:d.zones.values()){
                                if(!z.a.id().toString().equalsIgnoreCase(id))continue;
                                if(!z.active||z.terrain.work==null||z.repair!=null){
                                    ctx.getSource().sendFailure(Component.literal("仅支持已交接且未在修复的 ×10 或 ×20 灾区。"));
                                    return 0;
                                }
                                z.repair=new ScarWork(z.a,(BitSet)z.terrain.work.done.clone());
                                for(long key:loaded.getOrDefault(l,Set.of())){
                                    int x=net.minecraft.world.level.ChunkPos.getX(key),y=net.minecraft.world.level.ChunkPos.getZ(key);
                                    int i=z.repair.index(x,y);
                                    if(i>=0&&z.terrain.work.done.get(i))z.repair.loaded(x,y);
                                }
                                d.setDirty();
                                ctx.getSource().sendSuccess(()->Component.literal("已启动水体修复 "+id+"，不重放打击。用 /gocdp anomaly progress 查询。"),true);
                                return 1;
                            }
                        }
                        ctx.getSource().sendFailure(Component.literal("未找到灾区，请用 /gocdp anomaly list 查询完整编号。"));
                        return 0;
                    })))
                .then(Commands.literal("progress").executes(ctx->{
                    int n=0;
                    for(ServerLevel l:ctx.getSource().getServer().getAllLevels())for(Zone z:get(l).zones.values()){
                        var w=z.repair!=null?z.repair:z.terrain.work;
                        String state=z.repair!=null?"修复水体":z.active?"已交接":z.reveal!=0?"揭幕":z.age(l)<216?"演出":w!=null&&w.quiet>0?"光照确认":"结算中";
                        String line=z.a.id()+" "+l.dimension().location()+" ×"+z.a.scale()+" "+state+" "+(w==null?"旧版":w.status(z.repair==null&&z.reveal!=0))+" "+ScarPace.metrics(l.getServer(),fast(l));
                        ctx.getSource().sendSuccess(()->Component.literal(line),false);n++;
                    }
                    if(n==0)ctx.getSource().sendSuccess(()->Component.literal("没有活动灾区"),false);
                    return n;
                }))
                .then(Commands.literal("list").executes(ctx->{
                    int n=0;
                    for(ServerLevel l:ctx.getSource().getServer().getAllLevels()) for(Zone z:get(l).zones.values()){
                        var a=z.a;
                        long done=Arrays.stream(z.terrain.cursor).filter(v->v==257).count();
                        ctx.getSource().sendSuccess(()->Component.literal(a.id()+" "+l.dimension().location()+" "+
                                a.x()+" "+a.y()+" "+a.z()+" "+(z.terrain.work==null?"已处理或范围外 "+done+"/"+ScarTerrain.N:z.terrain.work.status(z.reveal!=0))),false);
                        n++;
                    }
                    if(n==0)ctx.getSource().sendSuccess(()->Component.literal("没有活动灾区"),false);
                    return n;
                }))
                .then(Commands.literal("clear").then(Commands.argument("id",StringArgumentType.word())
                    .executes(ctx->{
                        String id=StringArgumentType.getString(ctx,"id");
                        int n=0;
                        for(ServerLevel l:ctx.getSource().getServer().getAllLevels()){
                            var d=get(l);
                            int old=d.zones.size();
                            d.zones.values().removeIf(zone->{
                                if(!id.equals("all")&&!zone.a.id().toString().equalsIgnoreCase(id))return false;
                                if(zone.terrain.work!=null)zone.terrain.work.release(l);
                                if(zone.repair!=null)zone.repair.release(l);
                                return true;
                            });
                            if(old==d.zones.size())continue;
                            n+=old-d.zones.size();
                            d.index.clear();
                            for(Zone z:List.copyOf(d.zones.values()))d.add(z);
                            d.setDirty();d.send(l);
                            ScarLife.refresh(l);
                        }
                        int count=n;
                        ctx.getSource().sendSuccess(()->Component.literal("已移除 "+count+" 个异常，已改写地形及群系不会恢复。"),true);
                        return count;
                    })))));
    }
}
