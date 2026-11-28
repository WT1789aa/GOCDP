import cn.blockforge.generated.gocdeploygocdeploygocd.RitualOptions;

public final class RitualOptionsTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void invalid(Runnable action) {
        try { action.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("错误输入必须拒绝");
    }
    private static void invalidMessage(String input, String expectedMessage) {
        try {
            RitualOptions.parse(input);
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains(expectedMessage),
                    "错误提示不准确：" + input + " → " + expected.getMessage());
            return;
        }
        throw new AssertionError("错误输入必须拒绝：" + input);
    }
    public static void main(String[] args) {
        for (String input : new String[]{"{[camera:true]}", " { [ camera : true ] } ", "{camera:true}"})
            check(RitualOptions.parse(input).camera(), "true解析");
        for (String input : new String[]{"{}", "{[]}", "{[camera:false]}", " { camera : false } "})
            check(!RitualOptions.parse(input).camera(), "false解析");
        for (String input : new String[]{"", "camera:true", "{camera:True}", "{camera:1}", "{camera:}",
                "{camera:true,camera:false}", "{cam:true}", "{[camera:true}", "{camera:true]}", "{[camera:true]} extra",
                "{camera:true,}", "{camera:true:false}", "{camera:true}{camera:false}", "{[camera: false]}x"})
            invalid(() -> RitualOptions.parse(input));
        check(RitualOptions.DEFAULT.weather() && !RitualOptions.DEFAULT.camera(), "默认不运镜但变天");
        for (String input : new String[]{"{}", "{[]}", "{[camera:true]}", "{[weather:true]}"})
            check(RitualOptions.parse(input).weather(), "省略weather时默认为true");
        for (boolean camera : new boolean[]{false, true}) for (boolean weather : new boolean[]{false, true}) {
            for (String input : new String[]{"{[camera:" + camera + "],[weather:" + weather + "]}",
                    " { [ weather : " + weather + " ] , [ camera : " + camera + " ] } ",
                    "{camera:" + camera + ",weather:" + weather + "}",
                    "{[camera:" + camera + ",weather:" + weather + "]}"}) {
                check(RitualOptions.parse(input).equals(new RitualOptions(camera, weather)), "双特性组合及次序解析");
            }
        }
        for (boolean camera : new boolean[]{false, true}) {
            check(RitualOptions.parse("{[camera:" + camera + "]}").equals(new RitualOptions(camera, true)),
                    "只填写camera时weather保持默认true");
        }
        for (boolean weather : new boolean[]{false, true}) {
            check(RitualOptions.parse("{[weather:" + weather + "]}").equals(new RitualOptions(false, weather)),
                    "只填写weather时camera保持默认false");
        }
        check(RitualOptions.parse("{}").equals(RitualOptions.DEFAULT), "两项均省略使用默认值");
        for (String input : new String[]{"{[camera:true],[weather:false]}]}", "{[weather:false]}]}",
                "{[camera:true]}]}", "{}]}", "{[camera:true],[weather:false]]}", "{[camera:true],[weather:false}"})
            invalidMessage(input, "括号不匹配");
        invalidMessage("{[weather:no]}", "weather 只能填写 true 或 false");
        invalidMessage("{[camera:yes]}", "camera 只能填写 true 或 false");
        check(!RitualOptions.parse("{[weather:false]}").weather(), "单独关闭天气");
        for (String input : new String[]{"{[weather:True]}", "{weather:0}", "{weather:}", "{[weather:]}",
                "{[weather:true],[weather:false]}", "{weather:true,weather:true}", "{[camera:true],[weather:no]}",
                "{[camera:true],}", "{[camera:true],[weather:false}", "{[[weather:true]]}",
                "{[camera:true],[weather:true]]}", "{[,weather:false]}", "{[weather:true],[]}",
                "{[weather:true],[rain:false]}"}) invalid(() -> RitualOptions.parse(input));
        check(RitualOptions.height(false, 150, new RitualOptions(false, false)) == 150, "自选高度可关闭天气");
        check(RitualOptions.height(true, 0, RitualOptions.DEFAULT) == 130, "auto固定130");
        check(RitualOptions.height(true, 0, new RitualOptions(true)) == 130, "auto允许运镜");
        for (float h : new float[]{110, 110.5F, 130, 256}) {
            check(RitualOptions.height(false, h, RitualOptions.DEFAULT) == h, "自选高度保持");
            invalid(() -> RitualOptions.height(false, h, new RitualOptions(true)));
        }
        for (float h : new float[]{0, 1, 109.99F, 256.1F, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY})
            invalid(() -> RitualOptions.height(false, h, RitualOptions.DEFAULT));
        System.out.println("指令特性回归通过：括号与空格、布尔值、重复键与未知键、110下限、130默认、自选高度强制关闭运镜。");
    }
}
