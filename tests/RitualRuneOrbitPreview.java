import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** 只导出真实动画与字形用于离线轨迹自查，不模拟游戏光影。 */
public final class RitualRuneOrbitPreview {
    public static void main(String[] args) throws Exception {
        StringBuilder out = new StringBuilder("{\"frames\":[");
        boolean first = true;
        for (int age : new int[]{1060, 1100, 1240, 1600, 1680, 1715}) {
            if (!first) out.append(',');
            first = false;
            out.append("{\"age\":").append(age).append(",\"seals\":[");
            boolean comma = false;
            for (var seal : RitualPrelude.seals(age)) {
                if (seal.alpha() <= 0) continue;
                if (comma) out.append(',');
                comma = true;
                out.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f]", seal.height(), seal.radius(), seal.alpha()));
            }
            out.append("],\"runes\":[");
            comma = false;
            for (int slot = 0; slot < RitualRuneOrbits.EARTH_RUNES; slot++) {
                var rune = RitualRuneOrbits.earth(age, slot, 0);
                if (rune.alpha() <= 0) continue;
                if (comma) out.append(',');
                comma = true;
                out.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%.5f,%d]", rune.point().x(),
                        rune.point().y(), rune.point().z(), rune.size(), rune.alpha(), rune.glyph()));
            }
            out.append("]}");
        }
        out.append(String.format(Locale.ROOT, "],\"coreWidth\":%.5f,\"glyphs\":[",
                RitualRuneOrbits.EARTH_CORE_WIDTH));
        for (int glyph = 0; glyph < 8; glyph++) {
            if (glyph > 0) out.append(',');
            out.append('[');
            boolean comma = false;
            for (var stroke : RitualPrelude.glyph(glyph)) {
                if (comma) out.append(',');
                comma = true;
                out.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f]", stroke.ax(), stroke.ay(), stroke.bx(), stroke.by()));
            }
            out.append(']');
        }
        out.append("]}");
        Files.writeString(Path.of(args[0]), out.toString());
    }
}
