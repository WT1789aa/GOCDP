package cn.blockforge.generated.gocdeploygocdeploygocd;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/** 服务器只维护最多16条临时事件数据；不创建实体、不生成区块、不写入存档。 */
@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID)
public final class RitualServer {
    private record Key(ResourceKey<Level> dimension, BlockPos position) { }
    private record Active(UUID id, ResourceKey<Level> dimension, Vec3 position, long started,
                          boolean ground, float clearHeight, float sealHeight) {
        RitualNetwork.Scene snapshot(long now) {
            return new RitualNetwork.Scene(id, position.x, position.y, position.z,
                    (int) (now - started), ground, clearHeight, sealHeight);
        }
    }

    private record Pending(Vec3 position, String mode, float height, RitualOptions options, UUID requester) { }
    private record Prepared(boolean ground, float clearHeight, float sealHeight, boolean camera, boolean weather) { }

    private static final List<Active> ACTIVE = new ArrayList<>();
    private static final RitualSchedule<Key, Pending> PENDING = new RitualSchedule<>();
    private static final Map<Key, Long> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Boolean> HAD_SCENES = new HashMap<>();
    private static final java.util.Set<UUID> IMPACT_SENT = new java.util.HashSet<>();

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("gocdeploy")
                .executes(context -> help(context.getSource()))
                .then(Commands.literal("help").executes(context -> help(context.getSource()))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1, 4))
                                .executes(context -> help(context.getSource(), IntegerArgumentType.getInteger(context, "page")))))
                .then(coordinates(false, false))
                .then(Commands.literal("in").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                .then(coordinates(true, false))))
                .then(Commands.literal("status").requires(source -> source.hasPermission(2)).executes(context -> status(context.getSource())))
                .then(Commands.literal("clear").requires(source -> source.hasPermission(2)).executes(context -> clear(context.getSource()))));
        // Temporary preview, current dimension only. Share validation and limits with normal deployments.
        event.getDispatcher().register(Commands.literal("gocdeploytest")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("position", Vec3Argument.vec3(false))
                        .executes(ctx -> deploy(ctx, false, false, "auto", 0, false, true))
                        .then(Commands.literal("auto")
                                .executes(ctx -> deploy(ctx, false, false, "auto", 0, false, true))
                                .then(Commands.argument("features", StringArgumentType.greedyString())
                                        .suggests((ctx, builder) -> RitualOptionSuggestions.suggest(builder, false))
                                        .executes(ctx -> deploy(ctx, false, false, "auto", 0, true, true))))));
        event.getDispatcher().register(Commands.literal("goctimedeploy")
                .requires(source -> source.hasPermission(2))
                .executes(context -> help(context.getSource()))
                .then(Commands.argument("ticks", IntegerArgumentType.integer(0))
                        .then(coordinates(false, true))
                        .then(Commands.literal("in").requires(source -> source.hasPermission(2))
                                .then(Commands.argument("dimension", DimensionArgument.dimension())
                                        .then(coordinates(true, true)))))
                .then(Commands.literal("status").requires(source -> source.hasPermission(2)).executes(context -> status(context.getSource())))
                .then(Commands.literal("clear").requires(source -> source.hasPermission(2)).executes(context -> clear(context.getSource()))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> coordinates(boolean dimension, boolean timed) {
        return Commands.argument("position", Vec3Argument.vec3(false))
                .requires(source -> source.hasPermission(2))
                .executes(context -> deploy(context, dimension, timed, "auto", 0, false))
                .then(Commands.argument("height", FloatArgumentType.floatArg(RitualOptions.MIN_HEIGHT, RitualTimeline.MAX_HEIGHT))
                        .executes(context -> deploy(context, dimension, timed, "custom", FloatArgumentType.getFloat(context, "height"), false))
                        .then(options(dimension, timed, true)))
                .then(Commands.literal("auto")
                        .executes(context -> deploy(context, dimension, timed, "auto", 0, false))
                        .then(options(dimension, timed, false)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> options(boolean dimension, boolean timed, boolean custom) {
        return Commands.argument("features", StringArgumentType.greedyString())
                .suggests((context, builder) -> RitualOptionSuggestions.suggest(builder, custom))
                .executes(context -> deploy(context, dimension, timed, custom ? "custom" : "auto",
                        custom ? FloatArgumentType.getFloat(context, "height") : 0, true));
    }

    private static int help(CommandSourceStack source) { return help(source, 1); }

    private static int help(CommandSourceStack source, int page) {
        String manual = "【GOC奇术打击 · 使用帮助】\n"
                + "本模组含大型法阵演出与GOC奇术核弹命令终端；客户端和服务器必须安装同版。帮助所有人可看，部署、预约、status、clear 需要二级命令权限（开启作弊或管理员）。\n"
                + "立即部署：/gocdeploy <x> <y> <z> [auto|高度] [{[camera:true或false],[weather:true或false]}]\n"
                + "跨维度：/gocdeploy in <维度> <x> <y> <z> [auto|高度] [{[camera:true或false],[weather:true或false]}]\n"
                + "延迟启动：/goctimedeploy <tick数> [in <维度>] <x> <y> <z> [auto|高度] [{[camera:true或false],[weather:true或false]}]\n"
                + "例：/gocdeploy ~ ~ ~ auto {[camera:true],[weather:true]}；/gocdeploy ~ ~ ~ 150 {[weather:false]}；/goctimedeploy 200 ~ ~ ~ auto。正常20 tick/秒，0为立即启动，预约期不改变环境或游戏模式。\n"
                + "坐标是光柱落点；高度是主阵高于落点的格数，不是世界绝对Y。省略或 auto 固定130格；自选110–256格，支持小数且 camera 固定false。已移除 sky 和 ground。不要求落点或光柱路径净空，可在方块内部或有遮挡的位置部署，不清除方块；落点仍需位于维度有效坐标范围和世界边界内、目标区块已加载；法阵及其特效可超过维度顶部，不压低高度。\n"
                + "尾部特性可省略，camera、weather也可各自省略，默认camera:false、weather:true；添加特性时请明确写出auto或高度；支持 {}、{[camera:true]}、{[weather:false]}、{[camera:true],[weather:false]}（也接受 {camera:true,weather:false}）。Tab只补全字段名和true/false，不再自动插入闭括号；冒号、逗号及闭括号请保留或手动输入。显式填写的值只接受true或false；未知键、重复键会报错。自选高度不能开启camera，但可以设置weather。\n"
                + "camera:true：仅距落点512格以内的玩家进入旁观并同步运镜，跨维度按原坐标计算；中途登录同样检查距离。全服同一时间只允许一场运镜，预约到期冲突会取消该预约。\n"
                + "镜头不改变视野倍率；保留17个分镜与地面参照。前奏两段远近远均由仰视全景、仰视近景接到俯视全景。三角形小阵不再特写，时段全部并入前一八阵全景（共17.75秒）；其他镜头约6–12.25秒。相邻近机位用4秒弧形过渡，绕开阵面；八阵、注能与主阵起手的连续俯视全景同样平滑衔接，其他远机位及阶段起手保留直接切换。镜内保留移动与环绕；阶段交接先看整体，下一镜再看特写。巨阵与发射全景保持落点上方4格的低位机位。运镜时禁止自由移动和接管其他实体，鼠标不改变镜头；聊天、物品栏查看、Esc菜单可用。\n"
                + "切换游戏模式立即退出并保留新模式；法阵取消或演出结束后恢复原模式、原位置、原维度。退出后不会被同一场自动拉回；退出游戏也会恢复，重新进入可参加仍在播放的演出。跨维度观赏会按原版规则加载周边区块。\n"
                + "先播放1740 tick（87秒）前奏：0–15秒在落点上方10格刻写半径4格水平阵，等待5秒；20–42秒由八色符文在上方40格构建大阵，等待10秒；52–54秒展开为圆心X/Z一致、大小形状各异的紫色水平阵。随后符文飞往八阵即将出现的位置，抵达后变成对应阵色并停驻；带起阵星屑、螺旋光点、成阵波纹和多段拖尾，82秒前展开阵消散，最后5秒保留符文星云；52秒起形成6480枚双层符文旋流：内层2160枚无描边黑符文保留原动画，82–86秒旋降归地；外层4320枚、半径包络为内层两倍，其中540枚暗紫发光符文集中点亮密集带尖端；外层旋转更快，带间仅疏密变化，82–87秒松开羽带向上飘散。全部数量在粒子效果全部档显示，减少档按比例采样，最少档隐藏符文。后续小阵有同色符文环绕。\n"
                + "87秒接回原八阵流程；96.75秒八阵全部成型，104.75秒注能，117–137秒构建主阵，蓄能2.5秒后于139.5–144.5秒在其正上方20格展开半径200格巨型阵；137秒预展开起，主阵与八色小阵持续化为各色符文汇向巨型阵心，多轴星环与光波在中心聚能，145.5秒按原边界完成消散。内部圆阵与三角保持10度/秒旋转8.5秒，153秒发射20格直径不透明纯紫光柱，153.3秒触地。139.5–151.5秒全服轻微震荡，发射前1.5秒停止；原有阶段时序不变。\n"
                + "weather:true（默认）：实际召唤开始时开启世界雷暴，最后一场开启weather的仪式触地或取消后转晴；weather:false不接管或清除天气（原版天气仍可自然变化，其他仪式仍可变天）。无论weather取值，昼夜仍以80倍速度推进至午夜并保持，最后一束触地后恢复原昼夜规则；预约倒计时不改变环境。\n"
                + "休止符默认触地演出15秒，包括失色、静止、短闪、天穹折落与逆流。客户端 restMode 0 完整、1 减弱闪光、2 舒适。\n"
                + "支持 ~ 相对坐标与 ^ 局部坐标，预约时锁定落点；两个指令的 status 均查看活动与预约，clear 均清除当前维度活动与预约。\n"
                + "到期时重新检查目标区块、落点坐标与世界边界，不限制法阵越过维度顶部，也不检查方块遮挡；区块未加载或目标失效则取消；预约不跨重启保存。同一方块落点冷却10秒，活动与预约共用配置上限（默认3，最高16）。默认不破坏。触地时若 gocdpterraindestruction 为 true，将抹除生物、永久改写地形并留下致命异常。真实雷雨遵循原版机制。\n"
                + "普通破坏半径2600格，/gamerule gocdpterrainultradestruction true 提升到5200格。/gamerule gocdpterrainaggressiveprocessing true 可随时开启激进运算。/gocdp anomaly progress 查看进度。/gocdp anomaly repairwater <编号> 修复已结算灾区水体，可能影响人工水景，请先备份。中央打击区禁止设置重生点。/gocdp anomaly list 列出灾区，/gocdp anomaly clear <编号或all> 清除持续异常，无法恢复地形。\n"
                + "【GOC奇术核弹终端】管理员可 /give @s " + GeneratedMod.MOD_ID + ":goc_nuke；也可在创造物品栏取得，占地1×1、高2格，右键打开终端。创造模式管理员输入 EDIT 配置启用命令、EDIT_STOP 配置停用命令，回车保存。\n"
                + "终端输入 GOC_NUKE_START 或 GOC_NUKE_STOP，按提示破解凯撒密码（字母按位移量往回移，答案忽略大小写）；答对且服务端命令成功才改变状态。启用命令可用本页部署示例，停用可设 gocdeploy clear。相对坐标基于核弹底座，@s为答题者，终端以二级权限执行；配置及激活状态随世界保存。\n"
                + "观赏建议：渲染距离至少16区块，粒子选全部；近地运镜选择平坦开阔落点。最终全景按70度视野与16:9画幅取景，更窄视野或画幅可能裁到边缘；视距很低时巨阵远端仍可能被游戏远裁剪面截断。\n"
                + "配置：服务端 common 的 maxActiveRituals 控制数量；客户端 client 的 maxRenderDistance、particles、sound、soundVolume 控制视距、粒子、声音，shaderCompatibleRendering 控制光影兼容。光影亮度受所用光影包影响。\n"
                + "随时 /gocdeploy help 再看帮助；/execute in <维度> run gocdeploy clear 可从其他维度取消指定维度仪式。";
        String[] lines = manual.split("\\n");
        // 分页防止单条超长消息被聊天框100行上限截断，每条内容单独发送便于翻阅。
        int[] boundaries = {1, 8, 11, 17, lines.length};
        String[] titles = {"指令与高度", "全员运镜", "演出与环境", "管理与核弹终端"};
        source.sendSuccess(() -> Component.literal("【GOC奇术打击 · " + titles[page - 1] + " · " + page + "/4】")
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        for (int i = boundaries[page - 1]; i < boundaries[page]; i++) {
            String line = lines[i];
            source.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.AQUA), false);
        }
        var navigation = Component.literal("帮助页：");
        for (int i = 1; i <= 4; i++) {
            final int number = i;
            navigation.append(Component.literal(" [" + i + " " + titles[i - 1] + "] ")
                    .withStyle(style -> style.withColor(ChatFormatting.YELLOW)
                            .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                                    net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/gocdeploy help " + number))));
        }
        source.sendSuccess(() -> navigation, false);
        return 1;
    }

    private static int deploy(CommandContext<CommandSourceStack> context, boolean explicitDimension, boolean timed,
                              String requestedMode, float requestedHeight, boolean hasOptions) throws CommandSyntaxException {
        return deploy(context, explicitDimension, timed, requestedMode, requestedHeight, hasOptions, false);
    }

    private static int deploy(CommandContext<CommandSourceStack> context, boolean explicitDimension, boolean timed,
                              String requestedMode, float requestedHeight, boolean hasOptions, boolean preview) throws CommandSyntaxException {
        RitualOptions options;
        try {
            options = hasOptions ? RitualOptions.parse(StringArgumentType.getString(context, "features")) : RitualOptions.DEFAULT;
            RitualOptions.height("auto".equals(requestedMode), requestedHeight, options);
        } catch (IllegalArgumentException invalid) {
            throw failure(invalid.getMessage());
        }
        CommandSourceStack source = context.getSource();
        ServerLevel level = explicitDimension ? DimensionArgument.getDimension(context, "dimension") : source.getLevel();
        // 在提交时解析并固定坐标；显式维度不额外进行下界比例换算。
        Vec3 position = Vec3Argument.getVec3(context, "position");
        int delay = timed ? IntegerArgumentType.getInteger(context, "ticks") : 0;
        MinecraftServer server = source.getServer();
        long now = server.overworld().getGameTime();
        purge(now);
        Key key = new Key(level.dimension(), BlockPos.containing(position));
        if (PENDING.contains(key)) {
            throw failure("同一方块落点已有待启动预约，请等待或用 clear 清除该维度的活动与预约。");
        }
        checkCooldown(key, now);
        if (ACTIVE.size() + PENDING.size() >= RitualConfig.MAX_ACTIVE.get()) {
            throw failure("活动魔法阵与待启动预约合计已达上限 " + RitualConfig.MAX_ACTIVE.get() + "，请等待或清除后重试。");
        }
        Prepared prepared = prepare(level, position, requestedMode, requestedHeight, options);
        if (delay > 0) {
            ServerPlayer player = source.getPlayer();
            PENDING.schedule(key, new Pending(position, requestedMode, requestedHeight, options,
                    player == null ? null : player.getUUID()), now, delay);
            String where = location(level.dimension(), position);
            source.sendSuccess(() -> Component.literal("已预约 " + where + " 的魔法阵打击，"
                    + delay + " tick 后开始完整仪式（正常20 tick/秒，约 "
                    + String.format(Locale.ROOT, "%.2f", delay / 20.0) + " 秒）；倒计时期间不生成法阵或特效。"
                    + "到期重新检查目标区块、落点坐标与世界边界，不限制法阵越过维度顶部，也不检查方块遮挡；使用 /goctimedeploy status 查看，/goctimedeploy clear 清除当前维度活动与预约。")
                    .withStyle(ChatFormatting.AQUA), true);
        } else {
            start(level, position, prepared, now, preview);
            syncAll(server);
            source.sendSuccess(() -> preview ? Component.literal("紫色巨阵测试已启动 " + location(level.dimension(), position) + "，约13.8秒触地，默认28.8秒结束。开启地形破坏会延长演出并永久改写世界。") : deploymentMessage(level.dimension(), position, prepared), true);
        }
        return 1;
    }

    private static void checkCooldown(Key key, long now) throws CommandSyntaxException {
        long wait = COOLDOWNS.getOrDefault(key, 0L) - now;
        if (wait > 0) {
            throw failure("同一坐标冷却中，还需 " + ((wait + 19) / 20) + " 秒（同一方块内的小数坐标共用冷却）。");
        }
    }

    /** 提交预约与实际启动共用验证，不在等待期间扫描或强制加载区块。 */
    private static Prepared prepare(ServerLevel level, Vec3 position, String requestedMode,
                                    float requestedHeight, RitualOptions options) throws CommandSyntaxException {
        float sealHeight;
        try {
            sealHeight = RitualOptions.height("auto".equals(requestedMode), requestedHeight, options);
        } catch (IllegalArgumentException invalid) {
            throw failure(invalid.getMessage());
        }
        BlockPos block = BlockPos.containing(position);
        if (!Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)
                || Math.abs(position.x) > 29999900 || Math.abs(position.z) > 29999900
                || position.y < level.getMinBuildHeight() || position.y >= level.getMaxBuildHeight() - 1) {
            throw failure("目标坐标超出该维度的有效范围。");
        }
        if (!level.getWorldBorder().isWithinBounds(block)) {
            throw failure("目标坐标位于世界边界之外。");
        }
        if (!level.hasChunkAt(block)) {
            throw failure("目标区块尚未加载。请先前往附近；魔法阵不会强制加载区块。");
        }
        // 阵面与光柱是纯视觉效果，可以越过维度顶部；落点仍须满足上面的有效坐标检查。
        // 不检查落点及光柱路径上的方块，也不按剩余建造高度压低主阵。
        if (options.camera() && !RitualCameraServer.fitsBorder(level, position))
            throw failure("运镜轨道需要落点周围至少360格均在世界边界内，请移动落点或使用 camera:false。");
        // 保留既有网络字段；旧版成功部署时 clearHeight 同样等于 sealHeight。
        return new Prepared(false, sealHeight, sealHeight, options.camera(), options.weather());
    }

    private static void start(ServerLevel level, Vec3 position, Prepared prepared, long now, boolean preview) throws CommandSyntaxException {
        if (prepared.camera && RitualCameraServer.busy())
            throw failure("全服已有一场GOC奇术打击运镜，请等待结束、清除原仪式，或使用 camera:false。");
        UUID id = UUID.randomUUID();
        long started = preview ? now - RitualSequence.GRAND_START_TICK : now;
        ACTIVE.add(new Active(id, level.dimension(), position, started,
                prepared.ground, prepared.clearHeight, prepared.sealHeight));
        RitualEnvironment.start(level.getServer(), id, started, prepared.weather);
        if (prepared.camera) RitualCameraServer.start(level, id, position, prepared.sealHeight, started);
        COOLDOWNS.put(new Key(level.dimension(), BlockPos.containing(position)), now + RitualTimeline.COOLDOWN_TICKS);
    }

    private static String location(ResourceKey<Level> dimension, Vec3 position) {
        return dimension.location() + " [" + String.format(Locale.ROOT, "%.2f %.2f %.2f",
                position.x, position.y, position.z) + "]";
    }

    private static Component deploymentMessage(ResourceKey<Level> dimension, Vec3 position, Prepared prepared) {
        return Component.literal("已在 " + location(dimension, position)
                + " 部署GOC奇术打击（camera:" + prepared.camera + "，weather:" + prepared.weather + "）：法阵高于落点 " + String.format(Locale.ROOT, "%.2f", prepared.sealHeight)
                + " 格；先播放87秒水平法阵前奏：上方10格的半径4格初始阵用15秒生成，等待5秒；八色符文用22秒在40格高处构建大阵，等待10秒；第52–54秒展开为同X/Z圆心的八层紫色异形水平阵。符文抵达后续八阵位置时变成对应阵色并停驻；第82秒展开阵完全消散。第87秒原八阵开始构建，117秒主阵开始、137秒完成，139.5–144.5秒巨型阵展开，内部旋转8.5秒；第153秒发射，第153.3秒触地。光柱为半径10格的不透明纯紫色；巨阵展开时全服轻震至发射前1.5秒，休止符默认触地后演出15秒，168.3秒完成。昼夜仍以80倍速度推进至午夜。"
                + (prepared.weather ? "本次开启雷暴，最后一场开启weather的仪式触地后转晴。" : "本次不切换或接管天气。")
                + "默认不破坏。触地时若 gocdpterraindestruction 为 true，将抹除生物、永久改写地形并留下致命异常。真实雷雨遵循原版机制。")
                .withStyle(ChatFormatting.AQUA);
    }

    private static boolean startPending(MinecraftServer server, long now) {
        boolean started = false;
        for (var entry : PENDING.pollDue(now)) {
            Pending pending = entry.value();
            Key key = entry.key();
            try {
                ServerLevel level = server.getLevel(key.dimension);
                if (level == null) throw failure("目标维度已不可用。");
                if (ACTIVE.size() >= RitualConfig.MAX_ACTIVE.get()) {
                    throw failure("活动魔法阵已达上限，可能在预约后调低了配置上限。");
                }
                checkCooldown(key, now);
                Prepared prepared = prepare(level, pending.position, pending.mode, pending.height, pending.options);
                start(level, pending.position, prepared, now, false);
                started = true;
                notifyRequester(server, pending, deploymentMessage(key.dimension, pending.position, prepared));
            } catch (CommandSyntaxException exception) {
                notifyRequester(server, pending, Component.literal("已取消到期的魔法阵预约 "
                        + location(key.dimension, pending.position) + "：" + exception.getRawMessage().getString())
                        .withStyle(ChatFormatting.RED));
            }
        }
        return started;
    }

    /** 只保存玩家 UUID，离线不取消预约，也不长期保留玩家、命令方块或指令上下文引用。 */
    private static void notifyRequester(MinecraftServer server, Pending pending, Component message) {
        server.sendSystemMessage(message);
        if (pending.requester != null) {
            ServerPlayer player = server.getPlayerList().getPlayer(pending.requester);
            if (player != null) player.sendSystemMessage(message);
        }
    }

    private static CommandSyntaxException failure(String message) {
        return new SimpleCommandExceptionType(Component.literal(message).withStyle(ChatFormatting.RED)).create();
    }

    private static int status(CommandSourceStack source) {
        long now = source.getServer().overworld().getGameTime();
        purge(now);
        source.sendSuccess(() -> Component.literal("活动魔法阵：" + ACTIVE.size() + "；待启动预约：" + PENDING.size()
                + "；合计 " + (ACTIVE.size() + PENDING.size()) + "/" + RitualConfig.MAX_ACTIVE.get()
                + "（全维度合计）").withStyle(ChatFormatting.AQUA), false);
        for (Active scene : ACTIVE) {
            int seconds = (int) Math.max(0, (RitualSequence.TOTAL_TICKS - (now - scene.started) + 19) / 20);
            source.sendSuccess(() -> Component.literal(scene.dimension.location() + " "
                    + BlockPos.containing(scene.position).toShortString() + " · "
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
        for (var entry : PENDING.entries()) {
            Pending pending = entry.value();
            source.sendSuccess(() -> Component.literal(location(entry.key().dimension, pending.position)
                    + " · 待启动 · 剩余 " + entry.remaining(now) + " tick · "
                    + (pending.height > 0 ? "请求高度 " + String.format(Locale.ROOT, "%.2f", pending.height) + " 格"
                            : "模式 " + pending.mode)), false);
        }
        return ACTIVE.size() + PENDING.size();
    }

    private static int clear(CommandSourceStack source) {
        int before = ACTIVE.size();
        ACTIVE.removeIf(scene -> {
            if (!scene.dimension.equals(source.getLevel().dimension())) return false;
            IMPACT_SENT.remove(scene.id);
            RitualEnvironment.remove(scene.id);
            RitualCameraServer.cancel(source.getServer(), scene.id);
            return true;
        });
        RitualCameraServer.cancelDimension(source.getServer(), source.getLevel().dimension());
        int removed = before - ACTIVE.size();
        int cancelled = PENDING.removeIf(key -> key.dimension.equals(source.getLevel().dimension()));
        RitualEnvironment.tick(source.getServer(), source.getServer().overworld().getGameTime());
        syncAll(source.getServer());
        source.sendSuccess(() -> Component.literal("已清除当前维度的 " + removed + " 个活动魔法阵及 "
                + cancelled + " 个待启动预约；已启动法阵的坐标冷却保留。")
                .withStyle(ChatFormatting.AQUA), true);
        return removed + cancelled;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        boolean expired = purge(now);
        ScarData.tick(server);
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
                RitualNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new RitualNetwork.Impact(scene.id));
                ScarData.impact(server.getLevel(scene.dimension),scene.id,scene.position);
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
        for (ServerPlayer player : server.getPlayerList().getPlayers()) sync(player);
    }

    // The opaque cover reaches much farther than geometry tracking.
    private static boolean inImpactAudience(ServerPlayer player,Active scene,long age) {
        long t=age-RitualSequence.IMPACT_TICK;
        if(t<0 || t>=SeaTimeline.FREEZE)return false;
        var zone=ScarData.get(player.serverLevel()).zones.get(scene.id);
        return zone!=null && zone.reveal==0 && ScarIsolation.affected(player,zone);
    }

    private static void sync(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        long now = server.overworld().getGameTime();
        double range = Math.min(512, server.getPlayerList().getViewDistance() * 16.0);
        // 不受维度或视距过滤，全服轻震；登录、复活和切维度同样通过此处补发。
        List<RitualNetwork.Tremor> tremors = new ArrayList<>();
        for (Active scene : ACTIVE) {
            long age = now - scene.started;
            if (age >= RitualFinale.SHAKE_START && age < RitualFinale.SHAKE_END)
                tremors.add(new RitualNetwork.Tremor(scene.id, (int) age));
        }
        RitualNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new RitualNetwork.Tremors(List.copyOf(tremors)));
        List<RitualNetwork.Scene> visible = new ArrayList<>();
        for (Active scene : ACTIVE) {
            if (scene.dimension.equals(player.level().dimension()) && RitualSequence.alive(now - scene.started)
                    && (RitualCameraServer.watching(player, scene.id)
                        || inImpactAudience(player,scene,now-scene.started)
                        || RitualSequence.sceneDistanceSquared(player.getX() - scene.position.x,
                        player.getY() - scene.position.y, player.getZ() - scene.position.z, scene.sealHeight) <= range * range)) {
                visible.add(scene.snapshot(now));
            }
        }
        boolean previouslyVisible = HAD_SCENES.getOrDefault(player.getUUID(), false);
        if (!visible.isEmpty() || previouslyVisible) {
            RitualNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new RitualNetwork.Snapshot(player.level().dimension().location(), List.copyOf(visible)));
        }
        if (visible.isEmpty()) HAD_SCENES.remove(player.getUUID());
        else HAD_SCENES.put(player.getUUID(), true);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        HAD_SCENES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        RitualCameraServer.stop(event.getServer());
        RitualEnvironment.stop(event.getServer());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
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
