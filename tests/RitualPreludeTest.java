import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;

/** 验证前奏、绝对时钟、低空/高空衔接；导出实际几何和符文位置供预览。 */
public final class RitualPreludeTest {
    private static int checks;
    private static void check(boolean value, String label) {
        checks++;
        if (!value) throw new AssertionError(label);
    }
    private static void close(double a, double b, String label) { check(Math.abs(a - b) < 0.0005, label); }
    public static void main(String[] args) throws Exception {
        check(RitualSequence.PRELUDE_TICKS == 1740, "前奏严格1740刻");
        check(RitualSequence.BEAM_START_TICK == 3060, "153秒开始下降");
        check(RitualSequence.IMPACT_TICK == 3066, "153.3秒触地");
        check(RitualSequence.TOTAL_TICKS == 3156, "触地后4.5秒场景清理");
        check(RitualSequence.IMPACT_TICK + RitualTimeline.FLASH_TICKS == 3226, "原8秒白屏保持");
        check(RitualSequence.SATELLITE_BUILD_TICKS == 1935, "八阵完整构建仍用195刻");
        check(RitualSequence.CHANNEL_START_TICK == 2095 && RitualSequence.SUMMON_TICKS == 2340, "八阵8秒等待和30秒引导不改");
        check(RitualSequence.BUILD_TICKS == 2740 && RitualSequence.GRAND_COMPLETE_TICK == 2890, "主阵与巨型阵顺延");
        for (int age = 0; age < RitualTimeline.TOTAL_TICKS; age++)
            close(RitualSequence.originalAge(age + 1740), age, "后续逐刻沿用原相对年龄");
        check(!RitualSequence.alive(-1) && RitualSequence.alive(0) && RitualSequence.alive(3155)
                && !RitualSequence.alive(3156), "完整场景寿命边界");
        close(RitualPrelude.SEED_RADIUS, 4, "初始阵半径4格");
        close(RitualPrelude.SEED_HEIGHT, 10, "初始阵在坐标上方10格");
        close(RitualPrelude.LARGE_HEIGHT, 40, "较大阵在坐标上方40格");
        check(RitualPrelude.seals(0).isEmpty(), "起始不提前满阵");
        check(RitualPrelude.SEED_COMPLETE == 300, "初始阵生成15秒");
        check(RitualPrelude.RISE_START == 400, "初始阵生成后等待5秒");
        check(RitualPrelude.LARGE_COMPLETE == 840, "较大阵构建22秒");
        check(RitualPrelude.UNFOLD_START == 1040, "较大阵完成后等待10秒");
        check(RitualPrelude.UNFOLD_COMPLETE == 1080, "仍用2秒展开，54秒开始外飞");
        close(RitualPrelude.seals(150).get(0).progress(), 0.5, "初始阵生成中点");
        check(RitualPrelude.seals(299).get(0).progress() < 1, "不到15秒不提前完整");
        check(RitualPrelude.seals(300).size() == 1 && RitualPrelude.seals(300).get(0).progress() == 1, "15秒初始阵完整");
        for (int age = 300; age <= 400; age++) {
            check(RitualPrelude.seals(age).size() == 1, "完整等待5秒再开始构建大阵");
            close(RitualPrelude.seals(age).get(0).progress(), 1, "等待时初始阵保持完整");
        }
        close(RitualPrelude.seals(620).get(1).progress(), 0.5, "22秒大阵构建中点");
        check(RitualPrelude.seals(839).get(1).progress() < 1, "不到42秒不提前完成大阵");
        for (int age = 840; age < 1040; age++) {
            check(RitualPrelude.seals(age).size() == 2, "大阵完成后等待10秒才分层");
            close(RitualPrelude.seals(age).get(1).progress(), 1, "较大阵完整等待");
        }
        check(RitualPrelude.seals(1080).size() == 8, "54秒八层紫色阵展开完成");
        check(RitualPrelude.seedAlpha(1056) == 0, "初始阵交接时消散");
        check(RitualPrelude.seals(1640).isEmpty(), "结束前5秒展开阵全部消失");
        check(RitualPrelude.active(1739.99F) && !RitualPrelude.active(1740), "前奏边界不进入后续");
        HashSet<Float> radii = new HashSet<>(), heights = new HashSet<>();
        for (var seal : RitualPrelude.seals(1080)) {
            radii.add(seal.radius()); heights.add(seal.height());
            check(seal.color() == RitualPrelude.PURPLE, "展开法阵全部紫色");
            check(seal.strokes().size() > 300, "每层包含独立精细纹路");
        }
        check(radii.size() == 8 && heights.size() == 8, "八层高低和半径各不相同");
        check(RitualPrelude.seedStrokes().size() > 3000, "初始阵包含细环和八个圆形纹章");
        for (int slot = 0; slot < RitualPrelude.RISE_RUNES; slot++) {
            var start = RitualPrelude.risingRune(399, slot);
            check(start.alpha() == 0, "未到起飞时不提前刷符文");
            close(start.point().y(), 10, "第一波从10格高的水平初始阵内部起飞");
            check(Math.hypot(start.point().x(), start.point().z()) <= 4, "起点位于初始阵半径内");
            var rune = RitualPrelude.risingRune(840, slot);
            check(rune.arrived(), "22秒构建结束时符文全部抵达");
            close(rune.point().y(), 40, "汇入40格高的水平XZ阵面");
            check(Math.hypot(rune.point().x(), rune.point().z()) <= 12.001, "抵达真实阵面范围");
            var stroke = RitualPrelude.seedStrokes().get(Math.floorMod(slot * 37, RitualPrelude.seedStrokes().size()));
            double ax = stroke.ax() * 12, az = stroke.ay() * 12;
            double dx = (stroke.bx() - stroke.ax()) * 12, dz = (stroke.by() - stroke.ay()) * 12;
            double along = ((rune.point().x() - ax) * dx + (rune.point().z() - az) * dz) / (dx * dx + dz * dz);
            check(along >= -0.0005 && along <= 1.0005, "落点沿真实笔画分布");
            close(rune.point().x(), ax + along * dx, "落点X贴合水平笔画");
            close(rune.point().z(), az + along * dz, "落点Z贴合水平笔画");
            float previousY = 10;
            for (int age = 400; age <= 840; age += 4) {
                var sample = RitualPrelude.risingRune(age, slot);
                check(sample.point().y() >= previousY && sample.point().y() <= 40, "上涌符文高度单调递增且不越过目标阵面");
                previousY = sample.point().y();
            }
        }
        for (float height : new float[]{1, 12, 48, 80, 256}) {
            float ceiling = height == 1 ? 1 : 300;
            for (int slot = 0; slot < RitualPrelude.OUTBOUND_RUNES; slot++) {
                var start = RitualPrelude.outboundRune(1079, slot, height, ceiling);
                check(start.alpha() == 0, "展开结束前不提前发射第二波");
                var layer = RitualPrelude.seals(1080).get((slot / 8) % RitualPrelude.layerCount());
                close(start.point().y(), layer.height(), "第二波从各层水平阵面高度起飞");
                check(Math.hypot(start.point().x(), start.point().z()) <= layer.radius(), "第二波起点在对应水平阵内");
                var target = RitualPrelude.destination(slot, height, ceiling);
                var rune = RitualPrelude.outboundRune(1640, slot, height, ceiling);
                check(rune.arrived(), "最后5秒所有符文已抵达");
                check(rune.color() == RitualSatelliteStyle.color(slot % 8), "停驻颜色严格等于目的地将出现的小阵颜色");
                close(rune.point().x(), target.x(), "停驻X");
                close(rune.point().y(), target.y(), "停驻Y");
                close(rune.point().z(), target.z(), "停驻Z");
                check(rune.alpha() > 0, "展开阵消失后保留符文星云");
                var later = RitualPrelude.outboundRune(1710, slot, height, ceiling);
                check(later.point().equals(rune.point()), "停驻后不再穿过或绕飞");
                check(RitualPrelude.outboundRune(1740, slot, height, ceiling).alpha() == 0, "后续开始时不残留前奏符文");
                int index = slot % 8;
                check(Math.hypot(target.x() - RitualTimeline.satelliteX(0, index),
                        target.z() - RitualTimeline.satelliteZ(0, index)) <= RitualSatelliteStyle.radius(index), "目标云在后续真实八阵半径内");
            }
            for (int age = 0; age < 1740; age += 7) {
                for (var seal : RitualPrelude.seals(age)) {
                    check(seal.height() <= RitualSequence.sceneTop(height), "水平阵面高度在裁剪盒内");
                    check(seal.height() >= 0, "水平阵面不穿过原点地面");
                    check(seal.radius() <= RitualTimeline.SCENE_RADIUS, "水平阵面X/Z半径在裁剪盒内");
                }
                for (int slot = 0; slot < RitualPrelude.OUTBOUND_RUNES; slot += 17) {
                    var rune = RitualPrelude.outboundRune(age, slot, height, ceiling);
                    check(Float.isFinite(rune.point().x()) && Float.isFinite(rune.point().y())
                            && Float.isFinite(rune.point().z()), "符文坐标有限");
                    if (rune.alpha() > 0) check(RitualSequence.sceneDistanceSquared(rune.point().x(),
                            rune.point().y(), rune.point().z(), height) == 0, "实际飞行轨迹全程位于同步裁剪盒内：高度=" + height + "，年龄=" + age + "，槽位=" + slot + "，位置=" + rune.point());
                }
            }
        }
        // 所有22秒区间都有可见飞行符文，不能只改大阵进度却保留旧符文起飞时间。
        for (int age : new int[]{410, 460, 540, 620, 700, 780, 820}) {
            int flying = 0;
            for (int slot = 0; slot < RitualPrelude.RISE_RUNES; slot++) {
                var rune = RitualPrelude.risingRune(age, slot);
                if (rune.alpha() > 0 && !rune.arrived()) flying++;
            }
            check(flying > 0, "延长上涌持续覆盖构建阶段：" + age);
        }
        int arrivals = 0, flashes = 0;
        for (int slot = 0; slot < RitualPrelude.OUTBOUND_RUNES; slot += 5) {
            for (int age = 1080; age < 1740; age++) {
                var rune = RitualPrelude.outboundRune(age, slot, 80, 250);
                if (rune.alpha() <= 0) continue;
                check(rune.color() == (rune.arrived() ? RitualSatelliteStyle.color(slot % 8)
                        : RitualPrelude.color(slot / 8)), "逐刻检查飞行八色与停驻目标色");
                if (rune.arrived() && !RitualPrelude.outboundRune(age - 1, slot, 80, 250).arrived()) {
                    arrivals++;
                    check(RitualPrelude.arrivalGlow(age, slot, 80, 250) > 0, "抵达同一刻出现同色星芒");
                }
                float flash = RitualPrelude.arrivalGlow(age, slot, 80, 250);
                if (flash > 0) { flashes++; check(rune.arrived(), "星芒不提前出现在飞行途中"); }
            }
        }
        check(arrivals > 0 && flashes > arrivals, "循环槽位抵达闪光在有限时间内可见");
        check(RitualPrelude.arrivalGlow(1740, 0, 80, 250) == 0, "到交接刻没有抵达特效残留");
        for (int age = -1; age <= 1740; age += 3) {
            for (int slot = 0; slot < RitualPrelude.SPARKS; slot++) {
                var spark = RitualPrelude.spark(age, slot);
                check(Float.isFinite(spark.alpha()) && spark.alpha() >= 0 && spark.alpha() <= 1, "星屑透明度合法");
                if (age <= 0 || age >= 1640) check(spark.alpha() == 0, "无提前或尾段装饰残留");
                if (slot >= RitualPrelude.SEED_MOTES && age <= 400) check(spark.alpha() == 0, "等待结束前不提前上涌装饰");
                if (spark.alpha() > 0) check(RitualSequence.sceneDistanceSquared(spark.point().x(),
                        spark.point().y(), spark.point().z(), 1) == 0, "装饰星屑保持在裁剪范围内");
            }
            var halos = RitualPrelude.halos(age);
            check(halos.size() <= 14, "光晕数量受预算限制");
            if (age <= 0 || age >= 1640) check(halos.isEmpty(), "光晕不侵入前后阶段");
            for (var halo : halos) {
                check(Float.isFinite(halo.alpha()) && halo.alpha() >= 0 && halo.alpha() <= 1, "波纹透明度合法");
                check(halo.height() > 0 && halo.height() < 180 && halo.radius() < RitualTimeline.SCENE_RADIUS,
                        "水平波纹不越界");
            }
        }
        for (int age : new int[]{150, 350, 620, 940, 1120, 1450}) {
            boolean visible = false;
            for (int slot = 0; slot < RitualPrelude.SPARKS; slot++) visible |= RitualPrelude.spark(age, slot).alpha() > 0;
            check(visible && !RitualPrelude.halos(age).isEmpty(), "刻写、待机、上涌、分层均有润色：" + age);
        }
        check(RitualPrelude.halos(318).stream().anyMatch(h -> h.radius() > 5), "初始阵完成时有扩散波纹");
        check(RitualPrelude.halos(858).stream().anyMatch(h -> h.radius() > 15), "大阵完成时有扩散波纹");
        // 最少粒子采样也不能丢掉七种颜色或七个目的地。
        HashSet<Integer> sampledColors = new HashSet<>(), sampledTargets = new HashSet<>();
        for (int slot = 0; slot < RitualPrelude.OUTBOUND_RUNES; slot += 8) {
            int index = (slot * 73) % RitualPrelude.OUTBOUND_RUNES + (slot / 8) % 8;
            sampledColors.add(RitualPrelude.color(index / 8)); sampledTargets.add(index % 8);
        }
        check(sampledColors.size() == 8 && sampledTargets.size() == 8, "低粒子档保留八色与八个目标");
        for (int stride : new int[]{1, 3}) {
            HashSet<Integer> flashTargets = new HashSet<>();
            for (int slot = 0; slot < RitualPrelude.OUTBOUND_RUNES; slot += stride) {
                int index = (slot * 73) % RitualPrelude.OUTBOUND_RUNES;
                if ((index / 8) % 4 == 0) flashTargets.add(index % 8);
            }
            check(flashTargets.size() == 8, "正常与减少粒子档的抵达星芒覆盖八个目标");
        }
        if (args.length > 0) export(Path.of(args[0]));
        System.out.println("前奏时序、几何和符文衔接检查通过：" + checks + " 项。");
    }

    private static void export(Path path) throws Exception {
        StringBuilder text = new StringBuilder("{\"frames\":[");
        boolean firstFrame = true;
        for (int age : new int[]{150, 300, 318, 350, 620, 840, 858, 940, 1060, 1080, 1250, 1450, 1610, 1640, 1720}) {
            if (!firstFrame) text.append(','); firstFrame = false;
            text.append("{\"age\":").append(age).append(",\"seals\":[");
            boolean firstSeal = true;
            for (var seal : RitualPrelude.seals(age)) {
                if (seal.alpha() <= 0) continue;
                if (!firstSeal) text.append(','); firstSeal = false;
                text.append(String.format(Locale.ROOT, "{\"height\":%.5f,\"radius\":%.5f,\"color\":%d,\"alpha\":%.5f,\"strokes\":[",
                        seal.height(), seal.radius(), seal.color(), seal.alpha()));
                boolean firstStroke = true;
                float c = (float) Math.cos(seal.rotation()), s = (float) Math.sin(seal.rotation());
                for (var st : seal.strokes()) {
                    float reveal = st.reveal(seal.progress()); if (reveal <= 0) continue;
                    if (!firstStroke) text.append(','); firstStroke = false;
                    float bx = st.ax() + (st.bx() - st.ax()) * reveal, by = st.ay() + (st.by() - st.ay()) * reveal;
                    // 对应渲染器 T(height) * Rx(90°) * Rz(rotation) * S(radius)：局部XY映射到世界XZ。
                    text.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%.5f,%.5f,%.5f]",
                            (st.ax() * c - st.ay() * s) * seal.radius(), seal.height(), (st.ax() * s + st.ay() * c) * seal.radius(),
                            (bx * c - by * s) * seal.radius(), seal.height(), (bx * s + by * c) * seal.radius(), st.width() * seal.radius()));
                }
                text.append("]}");
            }
            text.append("],\"runes\":[");
            boolean firstRune = true;
            int count = age < RitualPrelude.UNFOLD_COMPLETE ? RitualPrelude.RISE_RUNES : RitualPrelude.OUTBOUND_RUNES;
            for (int i = 0; i < count; i++) {
                var r = age < RitualPrelude.UNFOLD_COMPLETE ? RitualPrelude.risingRune(age, i) : RitualPrelude.outboundRune(age, i, 80, 250);
                if (r.alpha() <= 0) continue;
                if (!firstRune) text.append(','); firstRune = false;
                text.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%.5f,%d,%d]", r.point().x(), r.point().y(), r.point().z(), r.size(), r.alpha(), r.color(), r.glyph()));
            }
            text.append("],\"sparks\":[");
            boolean firstSpark = true;
            for (int slot = 0; slot < RitualPrelude.SPARKS; slot++) {
                var spark = RitualPrelude.spark(age, slot);
                if (spark.alpha() <= 0) continue;
                if (!firstSpark) text.append(','); firstSpark = false;
                text.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%.5f,%d]",
                        spark.point().x(), spark.point().y(), spark.point().z(), spark.size(), spark.alpha(), spark.color()));
            }
            if (age >= RitualPrelude.UNFOLD_COMPLETE) {
                for (int slot = 0; slot < RitualPrelude.OUTBOUND_RUNES; slot++) {
                    if ((slot / 8) % 4 != 0) continue;
                    float arrival = RitualPrelude.arrivalGlow(age, slot, 80, 250);
                    if (arrival <= 0) continue;
                    var rune = RitualPrelude.outboundRune(age, slot, 80, 250);
                    if (!firstSpark) text.append(','); firstSpark = false;
                    text.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%.5f,%d]",
                            rune.point().x(), rune.point().y(), rune.point().z(), rune.size() * 1.8F, arrival, rune.color()));
                }
            }
            text.append("],\"halos\":[");
            boolean firstHalo = true;
            for (var halo : RitualPrelude.halos(age)) {
                if (!firstHalo) text.append(','); firstHalo = false;
                text.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%d]",
                        halo.height(), halo.radius(), halo.width(), halo.alpha(), halo.color()));
            }
            text.append("],\"trails\":[");
            boolean firstTrail = true;
            for (int slot = 0; slot < count; slot += 4) {
                boolean rise = age < RitualPrelude.UNFOLD_COMPLETE;
                int index = rise ? slot : (slot * 73) % RitualPrelude.OUTBOUND_RUNES;
                var head = rise ? RitualPrelude.risingRune(age, index) : RitualPrelude.outboundRune(age, index, 80, 250);
                if (head.alpha() <= 0 || head.arrived()) continue;
                for (int segment = 1; segment <= 3; segment++) {
                    var tail = rise ? RitualPrelude.risingRune(age - segment * 3, index)
                            : RitualPrelude.outboundRune(age - segment * 1.5F, index, 80, 250);
                    if (tail.arrived() || tail.alpha() <= 0) break;
                    if (!firstTrail) text.append(','); firstTrail = false;
                    text.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%.5f,%.5f,%.5f,%.5f,%d]",
                            tail.point().x(), tail.point().y(), tail.point().z(), head.point().x(), head.point().y(), head.point().z(),
                            head.alpha() * tail.alpha() * (rise ? 0.42F : 0.48F) / segment, head.color()));
                    head = tail;
                }
            }
            text.append("]}");
        }
        text.append("],\"targets\":[");
        for (int i = 0; i < 8; i++) {
            if (i > 0) text.append(',');
            text.append(String.format(Locale.ROOT, "[%.5f,%.5f,%.5f,%d]", RitualTimeline.satelliteX(0, i),
                    RitualTimeline.satelliteHeight(0, i, 80, 250), RitualTimeline.satelliteZ(0, i), RitualSatelliteStyle.color(i)));
        }
        text.append("],\"glyphs\":[");
        for (int i = 0; i < 8; i++) {
            if (i > 0) text.append(','); text.append('[');
            boolean first = true;
            for (var s : RitualPrelude.glyph(i)) {
                if (!first) text.append(','); first = false;
                text.append(String.format(Locale.ROOT, "[%.4f,%.4f,%.4f,%.4f]", s.ax(), s.ay(), s.bx(), s.by()));
            }
            text.append(']');
        }
        Files.createDirectories(path.getParent()); Files.writeString(path, text.append("]}").toString());
    }
}
