package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 指令尾部特性；独立于游戏环境，严格校验，避免拼写错误被静默忽略。 */
public final class RitualOptions {
        private final boolean camera;
        private final boolean weather;
        public RitualOptions(boolean camera, boolean weather) {
            this.camera = camera;
            this.weather = weather;
        }
        public boolean camera() { return camera; }
        public boolean weather() { return weather; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            RitualOptions other = (RitualOptions) value; return java.util.Objects.equals(camera, other.camera) && java.util.Objects.equals(weather, other.weather);
        }
        @Override public int hashCode() { return java.util.Objects.hash(camera, weather); }

    public static final float MIN_HEIGHT = 110;
    public static final float AUTO_HEIGHT = 130;
    public static final RitualOptions DEFAULT = new RitualOptions(false, true);

    public RitualOptions(boolean camera) { this(camera, true); }

    public static RitualOptions parse(String input) {
        String text = input.trim();
        if (text.length() > 256 || !text.startsWith("{") || !text.endsWith("}"))
            throw new IllegalArgumentException("特性必须用 {} 包围，例如 {[camera:true],[weather:true]}。");
        validateBrackets(text);
        String body = text.substring(1, text.length() - 1).trim();
        if (body.isEmpty()) return DEFAULT;
        // 兼容旧版单层方括号，以及将多个键一起包围的写法。
        if (body.startsWith("[") && body.endsWith("]")) {
            String inner = body.substring(1, body.length() - 1).trim();
            if (!inner.contains("[") && !inner.contains("]")) body = inner;
        }
        if (body.isEmpty()) return DEFAULT;
        boolean camera = DEFAULT.camera(), weather = DEFAULT.weather(), seenCamera = false, seenWeather = false;
        for (String raw : body.split(",", -1)) {
            String entry = raw.trim();
            if (entry.startsWith("[") && entry.endsWith("]"))
                entry = entry.substring(1, entry.length() - 1).trim();
            String[] pair = entry.split(":", -1);
            if (pair.length != 2) throw new IllegalArgumentException("特性格式错误，请使用 {[camera:true],[weather:true]}。");
            String name = pair[0].trim(), value = pair[1].trim();
            if (!name.equals("camera") && !name.equals("weather"))
                throw new IllegalArgumentException("未知特性：" + name + "；目前支持 camera、weather。");
            if (!value.equals("true") && !value.equals("false"))
                throw new IllegalArgumentException(name + " 只能填写 true 或 false。");
            if (name.equals("camera")) {
                if (seenCamera) throw new IllegalArgumentException("camera 不可重复设置。");
                seenCamera = true;
                camera = value.equals("true");
            } else {
                if (seenWeather) throw new IllegalArgumentException("weather 不可重复设置。");
                seenWeather = true;
                weather = value.equals("true");
            }
        }
        return new RitualOptions(camera, weather);
    }

    /** 先验证结构，使旧补全残留的 ]} 报括号错误，而不是误报布尔值错误。 */
    private static void validateBrackets(String text) {
        boolean square = false;
        for (int i = 1; i < text.length() - 1; i++) {
            char ch = text.charAt(i);
            if (ch == '{' || ch == '}' || (ch == '[' && square) || (ch == ']' && !square))
                throw bracketError();
            if (ch == '[') square = true;
            if (ch == ']') square = false;
        }
        if (square) throw bracketError();
    }

    private static IllegalArgumentException bracketError() {
        return new IllegalArgumentException("特性括号不匹配，请删除多余的 ] 或 }，并补齐缺少的括号；例如 {[camera:true],[weather:false]}。");
    }

    public static float height(boolean auto, float height, RitualOptions options) {
        if (!auto && (!Float.isFinite(height) || height < MIN_HEIGHT || height > RitualTimeline.MAX_HEIGHT))
            throw new IllegalArgumentException("自选高度必须为110–256格，支持小数；高度为高于落点的格数。");
        if (!auto && options.camera)
            throw new IllegalArgumentException("自选高度时 camera 固定为 false；要开启运镜，请把高度改为 auto。");
        return auto ? AUTO_HEIGHT : height;
    }
}
