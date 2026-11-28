package cn.blockforge.generated.gocdeploygocdeploygocd;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** 真实Brigadier解析生产坐标子树；无世界环境下只替换权限谓词，不执行部署。 */
public final class RitualCommandTreeTest {
    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static boolean valid(CommandDispatcher<CommandSourceStack> dispatcher, String command) {
        var parse = dispatcher.parse(command, null);
        return !parse.getReader().canRead() && parse.getContext().getCommand() != null && parse.getExceptions().isEmpty();
    }

    @SuppressWarnings("unchecked")
    private static RequiredArgumentBuilder<CommandSourceStack, ?> coordinates(boolean dimension, boolean timed) throws Exception {
        var method = RitualServer.class.getDeclaredMethod("coordinates", boolean.class, boolean.class);
        method.setAccessible(true);
        var node = (RequiredArgumentBuilder<CommandSourceStack, ?>) method.invoke(null, dimension, timed);
        return node.requires(source -> true);
    }

    private static Suggestions suggestions(CommandDispatcher<CommandSourceStack> dispatcher, String input) throws Exception {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(input, null)).get();
    }

    private static void contains(Suggestions suggestions, String value, String message) {
        require(suggestions.getList().stream().anyMatch(s -> s.getText().equals(value)), message);
    }

    private static RitualOptions options(CommandDispatcher<CommandSourceStack> dispatcher, String input) {
        require(valid(dispatcher, input), "合法指令必须可解析：" + input);
        var context = dispatcher.parse(input, null).getContext().build(input);
        return RitualOptions.parse(StringArgumentType.getString(context, "features"));
    }

    /** | 表示聊天框光标；真实远程补全仅发送光标左侧，应用时客户端保留右侧文本。 */
    private static void completeAtCursor(CommandDispatcher<CommandSourceStack> dispatcher, String marked,
                                         String choice, String expected, RitualOptions expectedOptions) throws Exception {
        int cursor = marked.indexOf('|');
        String full = marked.replace("|", "");
        for (boolean remote : new boolean[]{true, false}) {
            Suggestions result = remote ? suggestions(dispatcher, full.substring(0, cursor))
                    : dispatcher.getCompletionSuggestions(dispatcher.parse(full, null), cursor).get();
            contains(result, choice, "缺少光标处补全：" + marked);
            for (var suggestion : result.getList()) {
                require(!suggestion.getText().contains("]") && !suggestion.getText().contains("}"),
                        "候选不得附带闭括号：" + marked);
            }
            var selected = result.getList().stream().filter(s -> s.getText().equals(choice)).findFirst().orElseThrow();
            String completed = selected.apply(full);
            require(completed.equals(expected), "补全不能重复括号或改动右侧文本：" + completed);
            require(options(dispatcher, completed).equals(expectedOptions), "补全后的默认值或显式值错误：" + completed);
            require(suggestions(dispatcher, completed).getList().isEmpty(), "完整参数末尾再次Tab不得添加文本");
        }
    }

    public static void main(String[] args) throws Exception {
        // 无世界测试中维度仅作为前缀占位；真实坐标与特性节点仍直接取自生产代码。
        // 不触发维度解析的静态注册表初始化，避免把纯补全测试变成启动服务器。
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.register(Commands.literal("gocdeploy").then(coordinates(false, false))
                .then(Commands.literal("in").then(Commands.literal("minecraft:overworld")
                        .then(coordinates(true, false)))));
        dispatcher.register(Commands.literal("goctimedeploy")
                .then(Commands.argument("ticks", IntegerArgumentType.integer(0)).then(coordinates(false, true))
                        .then(Commands.literal("in").then(Commands.literal("minecraft:overworld")
                                .then(coordinates(true, true))))));
        for (String command : new String[]{"gocdeploy ~ ~ ~", "gocdeploy ~ ~ ~ auto",
                "gocdeploy ~ ~ ~ auto {[camera:true]}", "gocdeploy ~ ~ ~ auto { [ camera : false ] }",
                "gocdeploy ~ ~ ~ 110", "gocdeploy ~ ~ ~ 256", "gocdeploy ~ ~ ~ 110.5 {[camera:false]}",
                "gocdeploy ^ ^ ^ auto {[camera:true]}", "gocdeploy ~ ~ ~ auto {[camera:true],[weather:true]}",
                "gocdeploy ~ ~ ~ auto {[camera:true],[weather:false]}", "gocdeploy ~ ~ ~ 150 {[weather:false]}"})
            require(valid(dispatcher, command), "合法指令必须可解析：" + command);
        for (String command : new String[]{"gocdepoly ~ ~ ~", "gocdeploy ~ ~ ~ sky", "gocdeploy ~ ~ ~ ground",
                "gocdeploy ~ ~ ~ 109", "gocdeploy ~ ~ ~ 257", "gocdeploy ~ ~"})
            require(!valid(dispatcher, command), "非法指令必须拒绝：" + command);

        for (String root : new String[]{"gocdeploy ~ ~ ~ ", "gocdeploy in minecraft:overworld ~ ~ ~ ",
                "goctimedeploy 100 ~ ~3 ~ ", "goctimedeploy 100 in minecraft:overworld ~ ~3 ~ "}) {
            for (String mode : new String[]{"auto ", "150 "}) {
                String base = root + mode;
                require(valid(dispatcher, base.strip()), "允许完全省略特性区");
                require(options(dispatcher, base + "{}").equals(RitualOptions.DEFAULT), "空对象使用默认值");
                require(options(dispatcher, base + "{[]}").equals(RitualOptions.DEFAULT), "兼容空方括号");
                require(options(dispatcher, base + "{[weather:false]}").equals(new RitualOptions(false, false)), "省略camera默认false");
                require(options(dispatcher, base + "{[camera:false]}").equals(RitualOptions.DEFAULT), "省略weather默认true");
                contains(suggestions(dispatcher, base), "{", "只打开特性区");
                completeAtCursor(dispatcher, base + "|}", "{", base + "{}", RitualOptions.DEFAULT);
                completeAtCursor(dispatcher, base + "{[wea|:false]}", "weather", base + "{[weather:false]}", new RitualOptions(false, false));
                completeAtCursor(dispatcher, base + "{[weather:f|]}", "false", base + "{[weather:false]}", new RitualOptions(false, false));
                completeAtCursor(dispatcher, base + "{[camera:fa|],[weather:false]}", "false", base + "{[camera:false],[weather:false]}", new RitualOptions(false, false));
                completeAtCursor(dispatcher, base + "{[camera:false],[weather:fa|]}", "false", base + "{[camera:false],[weather:false]}", new RitualOptions(false, false));
                completeAtCursor(dispatcher, base + "{weather:f|}", "false", base + "{weather:false}", new RitualOptions(false, false));
                completeAtCursor(dispatcher, base + "{ [ weather : fa| ] , [ camera : false ] }", "false", base + "{ [ weather : false ] , [ camera : false ] }", new RitualOptions(false, false));
                completeAtCursor(dispatcher, base + "{[camera:false, weather:t|]}", "true", base + "{[camera:false, weather:true]}", RitualOptions.DEFAULT);
                completeAtCursor(dispatcher, base + "{[weather:false],[cam|:false]}", "camera", base + "{[weather:false],[camera:false]}", new RitualOptions(false, false));
                var names = suggestions(dispatcher, base + "{[camera:false], [");
                contains(names, "weather", "可单独补全天气键");
                require(names.getList().stream().noneMatch(s -> s.getText().equals("camera")), "不推荐重复键");
                require(suggestions(dispatcher, base + "{[weather:false],[weather:").getList().isEmpty(), "重复键不提供值补全");
                require(suggestions(dispatcher, base + "{[weather:no").getList().isEmpty(), "非法值不静默改写");
                var values = suggestions(dispatcher, base + "{[camera:");
                contains(values, "false", "camera可关闭");
                if (mode.startsWith("auto")) {
                    contains(values, "true", "auto可以开启运镜");
                    require(options(dispatcher, base + "{[camera:true]}").equals(new RitualOptions(true, true)), "只填camera时保留默认天气");
                    completeAtCursor(dispatcher, base + "{[camera:true],[weather:fa|]}", "false", base + "{[camera:true],[weather:false]}", new RitualOptions(true, false));
                } else {
                    require(values.getList().stream().noneMatch(s -> s.getText().equals("true")), "自选高度不能补全camera:true");
                }
            }
        }
        System.out.println("实际指令回归通过：即时与预约、跨维度、单项省略默认值、光标右侧括号保留、反复Tab、空格、键顺序、自选高度限制；不执行世界副作用。");
    }
}
