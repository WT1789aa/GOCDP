package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import net.minecraft.command.CommandException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.Vec3d;

import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;


import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 服务器只维护最多16条临时事件数据；不创建实体、不生成区块、不写入存档。 */
@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID)
public final class RitualServer {
    private static final class Key {
        private final Integer dimension;
        private final BlockPos position;
        public Key(Integer dimension, BlockPos position) {
            this.dimension = dimension;
            this.position = position;
        }
        public Integer dimension() { return dimension; }
        public BlockPos position() { return position; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Key other = (Key) value; return java.util.Objects.equals(dimension, other.dimension) && java.util.Objects.equals(position, other.position);
        }
        @Override public int hashCode() { return java.util.Objects.hash(dimension, position); }
 }
    private static final class Active {
        private final UUID id;
        private final Integer dimension;
        private final Vec3d position;
        private final long started;
        private final boolean ground;
        private final float clearHeight;
        private final float sealHeight;
        public Active(UUID id, Integer dimension, Vec3d position, long started,
                          boolean ground, float clearHeight, float sealHeight) {
            this.id = id;
            this.dimension = dimension;
            this.position = position;
            this.started = started;
            this.ground = ground;
            this.clearHeight = clearHeight;
            this.sealHeight = sealHeight;
        }
        public UUID id() { return id; }
        public Integer dimension() { return dimension; }
        public Vec3d position() { return position; }
        public long started() { return started; }
        public boolean ground() { return ground; }
        public float clearHeight() { return clearHeight; }
        public float sealHeight() { return sealHeight; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Active other = (Active) value; return java.util.Objects.equals(id, other.id) && java.util.Objects.equals(dimension, other.dimension) && java.util.Objects.equals(position, other.position) && java.util.Objects.equals(started, other.started) && java.util.Objects.equals(ground, other.ground) && java.util.Objects.equals(clearHeight, other.clearHeight) && java.util.Objects.equals(sealHeight, other.sealHeight);
        }
        @Override public int hashCode() { return java.util.Objects.hash(id, dimension, position, started, ground, clearHeight, sealHeight); }

        RitualNetwork.Scene snapshot(long now) {
            return new RitualNetwork.Scene(id, position.x, position.y, position.z,
                    (int) (now - started), ground, clearHeight, sealHeight);
        }
    }

    private static final class Pending {
        private final Vec3d position;
        private final String mode;
        private final float height;
        private final RitualOptions options;
        private final UUID requester;
        public Pending(Vec3d position, String mode, float height, RitualOptions options, UUID requester) {
            this.position = position;
            this.mode = mode;
            this.height = height;
            this.options = options;
            this.requester = requester;
        }
        public Vec3d position() { return position; }
        public String mode() { return mode; }
        public float height() { return height; }
        public RitualOptions options() { return options; }
        public UUID requester() { return requester; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Pending other = (Pending) value; return java.util.Objects.equals(position, other.position) && java.util.Objects.equals(mode, other.mode) && java.util.Objects.equals(height, other.height) && java.util.Objects.equals(options, other.options) && java.util.Objects.equals(requester, other.requester);
        }
        @Override public int hashCode() { return java.util.Objects.hash(position, mode, height, options, requester); }
 }
    private static final class Prepared {
        private final boolean ground;
        private final float clearHeight;
        private final float sealHeight;
        private final boolean camera;
        private final boolean weather;
        public Prepared(boolean ground, float clearHeight, float sealHeight, boolean camera, boolean weather) {
            this.ground = ground;
            this.clearHeight = clearHeight;
            this.sealHeight = sealHeight;
            this.camera = camera;
            this.weather = weather;
        }
        public boolean ground() { return ground; }
        public float clearHeight() { return clearHeight; }
        public float sealHeight() { return sealHeight; }
        public boolean camera() { return camera; }
        public boolean weather() { return weather; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Prepared other = (Prepared) value; return java.util.Objects.equals(ground, other.ground) && java.util.Objects.equals(clearHeight, other.clearHeight) && java.util.Objects.equals(sealHeight, other.sealHeight) && java.util.Objects.equals(camera, other.camera) && java.util.Objects.equals(weather, other.weather);
        }
        @Override public int hashCode() { return java.util.Objects.hash(ground, clearHeight, sealHeight, camera, weather); }
 }

    private static final List<Active> ACTIVE = new ArrayList<>();
    private static final RitualSchedule<Key, Pending> PENDING = new RitualSchedule<>();
    private static final Map<Key, Long> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Boolean> HAD_SCENES = new HashMap<>();
    private static final java.util.Set<UUID> IMPACT_SENT = new java.util.HashSet<>();

    public static int help(LegacyCommandSource source) { return help(source, 1); }

    public static int help(LegacyCommandSource source, int page) {
        String manual = "【GOC奇术打击 · 使用帮助】\n"
                + "本模组含大型法阵演出与GOC奇术核弹命令终端；客户端和服务器必须安装同版。帮助所有人可看，部署、预约、status、clear 需要二级命令权限（开启作弊或管理员）。\n"
                + "立即部署：/gocdeploy <x> <y> <z> [auto|高度] [{[camera:true或false],[weather:true或false]}]\n"
                + "跨维度：/gocdeploy in <维度> <x> <y> <z> [auto|高度] [{[camera:true或false],[weather:true或false]}]\n"
                + "延迟启动：/goctimedeploy <tick数> [in <维度>] <x> <y> <z> [auto|高度] [{[camera:true或false],[weather:true或false]}]\n"
                + "例：/gocdeploy ~ ~ ~ auto {[camera:true],[weather:true]}；/gocdeploy ~ ~ ~ 150 {[weather:false]}；/goctimedeploy 200 ~ ~ ~ auto。正常20 tick/秒，0为立即启动，预约期不改变环境或游戏模式。\n"
                + "坐标是光柱落点；高度是主阵高于落点的格数，不是世界绝对Y。省略或 auto 固定130格；自选110–256格，支持小数且 camera 固定false。已移除 sky 和 ground。不要求落点或光柱路径净空，可在方块内部或有遮挡的位置部署，不清除方块；落点仍需位于维度有效坐标范围和世界边界内、目标区块已加载；法阵及其特效可超过维度顶部，不压低高度。\n"
                + "尾部特性可省略，camera、weather也可各自省略，默认camera:false、weather:true；添加特性时请明确写出auto或高度；支持 {}、{[camera:true]}、{[weather:false]}、{[camera:true],[weather:false]}（也接受 {camera:true,weather:false}）。Tab只补全字段名和true/false，不再自动插入闭括号；冒号、逗号及闭括号请保留或手动输入。显式填写的值只接受true或false；未知键、重复键会报错。自选高度不能开启camera，但可以设置weather。\n"
                + "camera:true：实际召唤开始时让全服在线玩家进入旁观并同步运镜，跨维度玩家也会临时前往观赏；后来登录者加入当前演出。全服同一时间只允许一场运镜，预约到期冲突会取消该预约。\n"
                + "镜头不改变视野倍率；保留18个分镜与地面参照。前奏两段远近远均由仰视全景、仰视近景接到俯视全景。三角形小阵不再特写，时段全部并入前一八阵全景（共17.75秒）；其他镜头约6–12.25秒。相邻近机位用4秒弧形过渡，绕开阵面；八阵、注能与主阵起手的连续俯视全景同样平滑衔接，其他远机位及阶段起手保留直接切换。镜内保留移动与环绕；阶段交接先看整体，下一镜再看特写。巨阵与发射全景保持落点上方4格的低位机位。运镜时禁止自由移动和接管其他实体，鼠标不改变镜头；聊天、物品栏查看、Esc菜单可用。\n"
                + "切换游戏模式立即退出并保留新模式；法阵取消或演出结束且白屏渐出后恢复原模式、原位置、原维度。退出后不会被同一场自动拉回；退出游戏也会恢复，重新进入可参加仍在播放的演出。跨维度观赏会按原版规则加载周边区块。\n"
                + "先播放1740 tick（87秒）前奏：0–15秒在落点上方10格刻写半径4格水平阵，等待5秒；20–42秒由八色符文在上方40格构建大阵，等待10秒；52–54秒展开为圆心X/Z一致、大小形状各异的紫色水平阵。随后符文飞往八阵即将出现的位置，抵达后变成对应阵色并停驻；带起阵星屑、螺旋光点、成阵波纹和多段拖尾，82秒前展开阵消散，最后5秒保留符文星云；52秒起形成6480枚双层符文旋流：内层2160枚无描边黑符文保留原动画，82–86秒旋降归地；外层4320枚、半径包络为内层两倍，其中540枚暗紫发光符文集中点亮密集带尖端；外层旋转更快，带间仅疏密变化，82–87秒松开羽带向上飘散。全部数量在粒子效果全部档显示，减少档按比例采样，最少档隐藏符文。后续小阵有同色符文环绕。\n"
                + "87秒接回原八阵流程；96.75秒八阵全部成型，104.75秒注能，117–137秒构建主阵，蓄能2.5秒后于139.5–144.5秒在其正上方20格展开半径200格巨型阵；137秒预展开起，主阵与八色小阵持续化为各色符文汇向巨型阵心，多轴星环与光波在中心聚能，145.5秒按原边界完成消散。内部圆阵与三角保持10度/秒旋转8.5秒，153秒发射20格直径不透明纯紫光柱，153.3秒触地。139.5–151.5秒全服轻微震荡，发射前1.5秒停止；原有阶段时序不变。\n"
                + "weather:true（默认）：实际召唤开始时开启世界雷暴，最后一场开启weather的仪式触地或取消后转晴；weather:false不接管或清除天气（原版天气仍可自然变化，其他仪式仍可变天）。无论weather取值，昼夜仍以80倍速度推进至午夜并保持，最后一束触地后恢复原昼夜规则；预约倒计时不改变环境。\n"
                + "落地后全服白屏8秒（纯白4.5秒、渐出3.5秒）、震荡2.5秒并播放巨响；F1不隐藏白屏与震荡。\n"
                + "支持 ~ 相对坐标与 ^ 局部坐标，预约时锁定落点；两个指令的 status 均查看活动与预约，clear 均清除当前维度活动与预约。\n"
                + "到期时重新检查目标区块、落点坐标与世界边界，不限制法阵越过维度顶部，也不检查方块遮挡；区块未加载或目标失效则取消；预约不跨重启保存。同一方块落点冷却10秒，活动与预约共用配置上限（默认3，最高16）。打击本身无伤害、无破坏；真实雷雨遵循原版机制。\n"
                + "【GOC奇术核弹终端】管理员可 /give @s " + GeneratedMod.MOD_ID + ":goc_nuke；也可在创造物品栏取得，占地1×1、高2格，右键打开终端。创造模式管理员输入 EDIT 配置启用命令、EDIT_STOP 配置停用命令，回车保存。\n"
                + "终端输入 GOC_NUKE_START 或 GOC_NUKE_STOP，按提示破解凯撒密码（字母按位移量往回移，答案忽略大小写）；答对且服务端命令成功才改变状态。启用命令可用本页部署示例，停用可设 gocdeploy clear。相对坐标基于核弹底座，@s为答题者，终端以二级权限执行；配置及激活状态随世界保存。\n"
                + "观赏建议：渲染距离至少16区块，粒子选全部；近地运镜选择平坦开阔落点。最终全景按70度视野与16:9画幅取景，更窄视野或画幅可能裁到边缘；视距很低时巨阵远端仍可能被游戏远裁剪面截断。\n"
                + "配置：服务端 common 的 maxActiveRituals 控制数量；客户端 client 的 maxRenderDistance、particles、sound、soundVolume 控制视距、粒子、声音，shaderCompatibleRendering 控制光影兼容。光影亮度受所用光影包影响。\n"
                + "随时 /gocdeploy help 再看帮助；切到目标维度后执行 /gocdeploy clear 可从其他维度取消指定维度仪式。";
        String[] lines = manual.split("\\n");
        // 分页防止单条超长消息被聊天框100行上限截断，每条内容单独发送便于翻阅。
        int[] boundaries = {1, 8, 11, 17, lines.length};
        String[] titles = {"指令与高度", "全员运镜", "演出与环境", "管理与核弹终端"};
        source.sendSuccess(() -> new TextComponentString("【GOC奇术打击 · " + titles[page - 1] + " · " + page + "/4】")
                .setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.LIGHT_PURPLE)), false);
        for (int i = boundaries[page - 1]; i < boundaries[page]; i++) {
            String line = lines[i];
            source.sendSuccess(() -> new TextComponentString(line).setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.AQUA)), false);
        }
        source.sendSuccess(() -> new TextComponentString("帮助页：/gocdeploy help 1 至 /gocdeploy help 4"), false);
        return 1;
    }

    public static int deploy(LegacyCommandSource source, net.minecraft.world.WorldServer level, Vec3d position,
                             int delay, String requestedMode, float requestedHeight, String features) throws CommandException {
        RitualOptions options;
        try {
            options = features != null ? RitualOptions.parse(features) : RitualOptions.DEFAULT;
            RitualOptions.height("auto".equals(requestedMode), requestedHeight, options);
        } catch (IllegalArgumentException invalid) {
            throw failure(invalid.getMessage());
        }
        MinecraftServer server = source.getServer();
        long now = server.getWorld(0).getTotalWorldTime();
        purge(now);
        Key key = new Key(level.provider.getDimension(), new BlockPos(position));
        if (PENDING.contains(key)) {
            throw failure("同一方块落点已有待启动预约，请等待或用 clear 清除该维度的活动与预约。");
        }
        checkCooldown(key, now);
        if (ACTIVE.size() + PENDING.size() >= RitualConfig.MAX_ACTIVE.get()) {
            throw failure("活动魔法阵与待启动预约合计已达上限 " + RitualConfig.MAX_ACTIVE.get() + "，请等待或清除后重试。");
        }
        Prepared prepared = prepare(level, position, requestedMode, requestedHeight, options);
        if (delay > 0) {
            EntityPlayerMP player = source.getPlayer();
            PENDING.schedule(key, new Pending(position, requestedMode, requestedHeight, options,
                    player == null ? null : player.getUniqueID()), now, delay);
            String where = location(level.provider.getDimension(), position);
            source.sendSuccess(() -> new TextComponentString("已预约 " + where + " 的魔法阵打击，"
                    + delay + " tick 后开始完整仪式（正常20 tick/秒，约 "
                    + String.format(Locale.ROOT, "%.2f", delay / 20.0) + " 秒）；倒计时期间不生成法阵或特效。"
                    + "到期重新检查目标区块、落点坐标与世界边界，不限制法阵越过维度顶部，也不检查方块遮挡；使用 /goctimedeploy status 查看，/goctimedeploy clear 清除当前维度活动与预约。")
                    .setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.AQUA)), true);
        } else {
            start(level, position, prepared, now);
            syncAll(server);
            source.sendSuccess(() -> deploymentMessage(level.provider.getDimension(), position, prepared), true);
        }
        return 1;
    }

    private static void checkCooldown(Key key, long now) throws CommandException {
        long wait = COOLDOWNS.getOrDefault(key, 0L) - now;
        if (wait > 0) {
            throw failure("同一坐标冷却中，还需 " + ((wait + 19) / 20) + " 秒（同一方块内的小数坐标共用冷却）。");
        }
    }

    /** 提交预约与实际启动共用验证，不在等待期间扫描或强制加载区块。 */
    private static Prepared prepare(WorldServer level, Vec3d position, String requestedMode,
                                    float requestedHeight, RitualOptions options) throws CommandException {
        float sealHeight;
        try {
            sealHeight = RitualOptions.height("auto".equals(requestedMode), requestedHeight, options);
        } catch (IllegalArgumentException invalid) {
            throw failure(invalid.getMessage());
        }
        BlockPos block = new BlockPos(position);
        if (!Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)
                || Math.abs(position.x) > 29999900 || Math.abs(position.z) > 29999900
                || position.y < 0 || position.y >= level.getHeight() - 1) {
            throw failure("目标坐标超出该维度的有效范围。");
        }
        if (!level.getWorldBorder().contains(block)) {
            throw failure("目标坐标位于世界边界之外。");
        }
        if (!level.isBlockLoaded(block)) {
            throw failure("目标区块尚未加载。请先前往附近；魔法阵不会强制加载区块。");
        }
        // 阵面与光柱是纯视觉效果，可以越过维度顶部；落点仍须满足上面的有效坐标检查。
        // 不检查落点及光柱路径上的方块，也不按剩余建造高度压低主阵。
        if (options.camera() && !RitualCameraServer.fitsBorder(level, position))
            throw failure("运镜轨道需要落点周围至少360格均在世界边界内，请移动落点或使用 camera:false。");
        // 保留既有网络字段；旧版成功部署时 clearHeight 同样等于 sealHeight。
        return new Prepared(false, sealHeight, sealHeight, options.camera(), options.weather());
    }

    private static void start(WorldServer level, Vec3d position, Prepared prepared, long now) throws CommandException {
        if (prepared.camera && RitualCameraServer.busy())
            throw failure("全服已有一场GOC奇术打击运镜，请等待结束、清除原仪式，或使用 camera:false。");
        UUID id = UUID.randomUUID();
        ACTIVE.add(new Active(id, level.provider.getDimension(), position, now,
                prepared.ground, prepared.clearHeight, prepared.sealHeight));
        RitualEnvironment.start(level.getMinecraftServer(), id, now, prepared.weather);
        if (prepared.camera) RitualCameraServer.start(level, id, position, prepared.sealHeight, now);
        COOLDOWNS.put(new Key(level.provider.getDimension(), new BlockPos(position)), now + RitualTimeline.COOLDOWN_TICKS);
    }

    private static String location(Integer dimension, Vec3d position) {
        return dimension.toString() + " [" + String.format(Locale.ROOT, "%.2f %.2f %.2f",
                position.x, position.y, position.z) + "]";
    }

    private static net.minecraft.util.text.ITextComponent deploymentMessage(Integer dimension, Vec3d position, Prepared prepared) {
        return new TextComponentString("已在 " + location(dimension, position)
                + " 部署GOC奇术打击（camera:" + prepared.camera + "，weather:" + prepared.weather + "）：法阵高于落点 " + String.format(Locale.ROOT, "%.2f", prepared.sealHeight)
                + " 格；先播放87秒水平法阵前奏：上方10格的半径4格初始阵用15秒生成，等待5秒；八色符文用22秒在40格高处构建大阵，等待10秒；第52–54秒展开为同X/Z圆心的八层紫色异形水平阵。符文抵达后续八阵位置时变成对应阵色并停驻；第82秒展开阵完全消散。第87秒原八阵开始构建，117秒主阵开始、137秒完成，139.5–144.5秒巨型阵展开，内部旋转8.5秒；第153秒发射，第153.3秒触地。光柱为半径10格的不透明纯紫色；巨阵展开时全服轻震至发射前1.5秒，白屏仍持续8秒（纯白4.5秒、渐出3.5秒），F1不隐藏白屏与震荡。昼夜仍以80倍速度推进至午夜。"
                + (prepared.weather ? "本次开启雷暴，最后一场开启weather的仪式触地后转晴。" : "本次不切换或接管天气。")
                + "打击本身无伤害、无破坏；真实雷雨遵循原版机制。")
                .setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.AQUA));
    }

    private static boolean startPending(MinecraftServer server, long now) {
        boolean started = false;
        for (RitualSchedule.Entry<Key, Pending> entry : PENDING.pollDue(now)) {
            Pending pending = entry.value();
            Key key = entry.key();
            try {
                WorldServer level = net.minecraftforge.common.DimensionManager.getWorld(key.dimension);
                if (level == null) throw failure("目标维度已不可用。");
                if (ACTIVE.size() >= RitualConfig.MAX_ACTIVE.get()) {
                    throw failure("活动魔法阵已达上限，可能在预约后调低了配置上限。");
                }
                checkCooldown(key, now);
                Prepared prepared = prepare(level, pending.position, pending.mode, pending.height, pending.options);
                start(level, pending.position, prepared, now);
                started = true;
                notifyRequester(server, pending, deploymentMessage(key.dimension, pending.position, prepared));
            } catch (CommandException exception) {
                notifyRequester(server, pending, new TextComponentString("已取消到期的魔法阵预约 "
                        + location(key.dimension, pending.position) + "：" + exception.getMessage())
                        .setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.RED)));
            }
        }
        return started;
    }

    /** 只保存玩家 UUID，离线不取消预约，也不长期保留玩家、命令方块或指令上下文引用。 */
    private static void notifyRequester(MinecraftServer server, Pending pending, net.minecraft.util.text.ITextComponent message) {
        server.sendMessage(message);
        if (pending.requester != null) {
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(pending.requester);
            if (player != null) player.sendMessage(message);
        }
    }

    private static CommandException failure(String message) {
        return new CommandException(message);
    }

    public static int status(LegacyCommandSource source) {
        long now = source.getServer().getWorld(0).getTotalWorldTime();
        purge(now);
        source.sendSuccess(() -> new TextComponentString("活动魔法阵：" + ACTIVE.size() + "；待启动预约：" + PENDING.size()
                + "；合计 " + (ACTIVE.size() + PENDING.size()) + "/" + RitualConfig.MAX_ACTIVE.get()
                + "（全维度合计）").setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.AQUA)), false);
        for (Active scene : ACTIVE) {
            int seconds = (int) Math.max(0, (RitualSequence.TOTAL_TICKS - (now - scene.started) + 19) / 20);
            source.sendSuccess(() -> new TextComponentString(scene.dimension.toString() + " "
                    + new BlockPos(scene.position).toString() + " · "
                    + "悬浮高度 " + String.format(Locale.ROOT, "%.2f", scene.sealHeight) + " 格 · "
                    + (now - scene.started < RitualPrelude.SEED_COMPLETE ? "初始水平阵构建"
                        : now - scene.started < RitualPrelude.RISE_START ? "初始水平阵待机"
                        : now - scene.started < RitualPrelude.LARGE_COMPLETE ? "彩色符文构建大阵"
                        : now - scene.started < RitualPrelude.UNFOLD_START ? "前奏大阵待机"
                        : now - scene.started < RitualPrelude.UNFOLD_COMPLETE ? "紫色水平阵分层展开"
                        : now - scene.started < RitualPrelude.SEALS_END ? "符文向八阵位置汇聚"
                        : now - scene.started < RitualSequence.PRELUDE_TICKS ? "符文星云停驻"
                        : now - scene.started < RitualSequence.SATELLITE_BUILD_TICKS ? "小阵构建"
                        : now - scene.started < RitualSequence.CHANNEL_START_TICK ? "八阵待机"
                        : now - scene.started < RitualSequence.SUMMON_TICKS ? "八阵引导"
                        : now - scene.started < RitualSequence.BUILD_TICKS ? "主阵展开"
                        : now - scene.started < RitualSequence.GRAND_START_TICK ? "主阵蓄能"
                        : now - scene.started < RitualSequence.GRAND_COMPLETE_TICK ? "巨型阵展开"
                        : now - scene.started < RitualSequence.BEAM_START_TICK ? "巨型阵旋转待击"
                        : now - scene.started < RitualSequence.IMPACT_TICK ? "光柱下降" : "冲击消散")
                    + " · 剩余 " + seconds + " 秒"), false);
        }
        for (RitualSchedule.Entry<Key, Pending> entry : PENDING.entries()) {
            Pending pending = entry.value();
            source.sendSuccess(() -> new TextComponentString(location(entry.key().dimension, pending.position)
                    + " · 待启动 · 剩余 " + entry.remaining(now) + " tick · "
                    + (pending.height > 0 ? "请求高度 " + String.format(Locale.ROOT, "%.2f", pending.height) + " 格"
                            : "模式 " + pending.mode)), false);
        }
        return ACTIVE.size() + PENDING.size();
    }

    public static int clear(LegacyCommandSource source) {
        int before = ACTIVE.size();
        ACTIVE.removeIf(scene -> {
            if (!scene.dimension.equals(source.getLevel().provider.getDimension())) return false;
            IMPACT_SENT.remove(scene.id);
            RitualEnvironment.remove(scene.id);
            RitualCameraServer.cancel(source.getServer(), scene.id);
            return true;
        });
        RitualCameraServer.cancelDimension(source.getServer(), source.getLevel().provider.getDimension());
        int removed = before - ACTIVE.size();
        int cancelled = PENDING.removeIf(key -> key.dimension.equals(source.getLevel().provider.getDimension()));
        RitualEnvironment.tick(source.getServer(), source.getServer().getWorld(0).getTotalWorldTime());
        syncAll(source.getServer());
        source.sendSuccess(() -> new TextComponentString("已清除当前维度的 " + removed + " 个活动魔法阵及 "
                + cancelled + " 个待启动预约；已启动法阵的坐标冷却保留。")
                .setStyle(new net.minecraft.util.text.Style().setColor(TextFormatting.AQUA)), true);
        return removed + cancelled;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null || server.getWorld(0) == null) return;
        long now = server.getWorld(0).getTotalWorldTime();
        boolean expired = purge(now);
        RitualCameraServer.tick(server, now);
        boolean started = startPending(server, now);
        RitualEnvironment.tick(server, now);
        boolean impact = false;
        boolean phaseChanged = false;
        for (Active scene : ACTIVE) {
            long age = now - scene.started;
            phaseChanged |= age == RitualSequence.PRELUDE_TICKS || age == RitualPrelude.SEED_COMPLETE
                    || age == RitualPrelude.RISE_START || age == RitualPrelude.LARGE_COMPLETE
                    || age == RitualPrelude.UNFOLD_START || age == RitualPrelude.UNFOLD_COMPLETE || age == RitualPrelude.SEALS_END
                    || age == RitualSequence.SATELLITE_BUILD_TICKS
                    || age == RitualSequence.CHANNEL_START_TICK || age == RitualSequence.SUMMON_TICKS || age == RitualSequence.BUILD_TICKS
                    || age == RitualSequence.GRAND_START_TICK || age == RitualSequence.GRAND_COMPLETE_TICK
                    || age == RitualSequence.BEAM_START_TICK || age == RitualFinale.SHAKE_END;
            if (age >= RitualSequence.IMPACT_TICK && IMPACT_SENT.add(scene.id)) {
                RitualNetwork.broadcast( new RitualNetwork.Impact(scene.id));
                impact = true;
            }
        }
        if (started || expired || impact || phaseChanged || now % 20 == 0) syncAll(server);
    }

    private static boolean purge(long now) {
        boolean removed = ACTIVE.removeIf(scene -> {
            if (RitualSequence.alive(now - scene.started)) return false;
            IMPACT_SENT.remove(scene.id);
            return true;
        });
        COOLDOWNS.entrySet().removeIf(entry -> entry.getValue() <= now);
        return removed;
    }

    private static void syncAll(MinecraftServer server) {
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) sync(player);
    }

    private static void sync(EntityPlayerMP player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        long now = server.getWorld(0).getTotalWorldTime();
        double range = Math.min(512, server.getPlayerList().getViewDistance() * 16.0);
        // 不受维度或视距过滤，全服轻震；登录、复活和切维度同样通过此处补发。
        List<RitualNetwork.Tremor> tremors = new ArrayList<>();
        for (Active scene : ACTIVE) {
            long age = now - scene.started;
            if (age >= RitualFinale.SHAKE_START && age < RitualFinale.SHAKE_END)
                tremors.add(new RitualNetwork.Tremor(scene.id, (int) age));
        }
        RitualNetwork.send(player,
                new RitualNetwork.Tremors(LegacyCollections.copyOf(tremors)));
        List<RitualNetwork.Scene> visible = new ArrayList<>();
        for (Active scene : ACTIVE) {
            if (scene.dimension.equals(player.dimension) && RitualSequence.alive(now - scene.started)
                    && (RitualCameraServer.watching(player, scene.id)
                        || RitualSequence.sceneDistanceSquared(player.posX - scene.position.x,
                        player.posY - scene.position.y, player.posZ - scene.position.z, scene.sealHeight) <= range * range)) {
                visible.add(scene.snapshot(now));
            }
        }
        boolean previouslyVisible = HAD_SCENES.getOrDefault(player.getUniqueID(), false);
        if (!visible.isEmpty() || previouslyVisible) {
            RitualNetwork.send(player,
                    new RitualNetwork.Snapshot(LegacyDimensions.location(player.dimension), LegacyCollections.copyOf(visible)));
        }
        if (visible.isEmpty()) HAD_SCENES.remove(player.getUniqueID());
        else HAD_SCENES.put(player.getUniqueID(), true);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) sync((EntityPlayerMP)event.player);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) sync((EntityPlayerMP)event.player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) sync((EntityPlayerMP)event.player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        HAD_SCENES.remove(event.player.getUniqueID());
    }

    public static void stopping(MinecraftServer server) {
        RitualCameraServer.stop(server);
        RitualEnvironment.stop(server);
    }

    public static void stopped() {
        RitualCameraServer.reset();
        RitualEnvironment.reset();
        ACTIVE.clear();
        PENDING.clear();
        COOLDOWNS.clear();
        HAD_SCENES.clear();
        IMPACT_SENT.clear();
    }

    private RitualServer() { }
}
