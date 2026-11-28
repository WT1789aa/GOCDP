package cn.blockforge.generated.gocdeploygocdeploygocd;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/** 服务端只能看到光标左侧；不补闭括号，避免与聊天框右侧现存括号重复。 */
public final class RitualOptionSuggestions {
    private static final Pattern CAMERA = Pattern.compile("\\bcamera\\s*:");
    private static final Pattern WEATHER = Pattern.compile("\\bweather\\s*:");

    public static CompletableFuture<Suggestions> suggest(SuggestionsBuilder builder, boolean custom) {
        String prefix = builder.getRemaining();
        if (prefix.length() > 256) return builder.buildFuture();
        int start = 0;
        while (start < prefix.length() && Character.isWhitespace(prefix.charAt(start))) start++;
        if (start == prefix.length()) {
            // 只打开特性区；不假设客户端光标右侧为空。
            return builder.createOffset(builder.getStart() + start).suggest("{").buildFuture();
        }
        if (prefix.charAt(start) != '{' || prefix.indexOf('}', start) >= 0) return builder.buildFuture();
        int comma = prefix.lastIndexOf(',');
        int entryStart = Math.max(start + 1, comma + 1);
        String previous = prefix.substring(start + 1, entryStart);
        while (entryStart < prefix.length() && Character.isWhitespace(prefix.charAt(entryStart))) entryStart++;
        if (entryStart < prefix.length() && prefix.charAt(entryStart) == '[') entryStart++;
        while (entryStart < prefix.length() && Character.isWhitespace(prefix.charAt(entryStart))) entryStart++;
        String entry = prefix.substring(entryStart);
        if (entry.contains("[") || entry.contains("]")) return builder.buildFuture();
        int colon = entry.indexOf(':');
        if (colon < 0) {
            SuggestionsBuilder names = builder.createOffset(builder.getStart() + entryStart);
            if (!CAMERA.matcher(previous).find() && "camera".startsWith(entry)) names.suggest("camera");
            if (!WEATHER.matcher(previous).find() && "weather".startsWith(entry)) names.suggest("weather");
            return names.buildFuture();
        }
        String name = entry.substring(0, colon).strip();
        if ((!name.equals("camera") && !name.equals("weather"))
                || (name.equals("camera") && CAMERA.matcher(previous).find())
                || (name.equals("weather") && WEATHER.matcher(previous).find())) return builder.buildFuture();
        int valueStart = entryStart + colon + 1;
        while (valueStart < prefix.length() && Character.isWhitespace(prefix.charAt(valueStart))) valueStart++;
        String value = prefix.substring(valueStart);
        SuggestionsBuilder values = builder.createOffset(builder.getStart() + valueStart);
        if ((!custom || name.equals("weather")) && "true".startsWith(value)) values.suggest("true");
        if ("false".startsWith(value)) values.suggest("false");
        return values.buildFuture();
    }

    private RitualOptionSuggestions() { }
}
