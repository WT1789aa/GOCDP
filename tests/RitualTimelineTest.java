import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;

/** 不依赖游戏启动的时间线、三维布局、光流路径与可见性边界回归测试。 */
public final class RitualTimelineTest {
    private static int checks;

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }

    private static void close(double actual, double expected, String label) {
        check(Math.abs(actual - expected) < 0.0001, label);
    }

    private static final int MAIN = RitualTimeline.SUMMON_TICKS;
    private static final int BUILD = RitualTimeline.BUILD_TICKS;
    private static final int BEAM = RitualTimeline.BEAM_START_TICK;
    private static final int IMPACT = RitualTimeline.IMPACT_TICK;
    private static final int TOTAL = RitualTimeline.TOTAL_TICKS;
    private static final int CHANNEL = RitualTimeline.CHANNEL_START_TICK;

    public static void main(String[] args) {
        check(RitualTimeline.SATELLITE_BUILD_TICKS == 195, "八阵在第9.75秒全部成型");
        check(RitualTimeline.POST_SATELLITE_WAIT_TICKS == 160, "全部成型后等待完整8秒");
        check(CHANNEL == 355, "第17.75秒开始注能，不从旧10秒边界计时");
        check(RitualTimeline.CHANNEL_TICKS == 245, "剩余12.25秒用于连线注能");
        check(MAIN == 30 * 20, "八阵阶段固定30秒，第600刻开始主阵构建");
        check(RitualTimeline.SATELLITE_BUILD_TICKS + RitualTimeline.POST_SATELLITE_WAIT_TICKS
                + RitualTimeline.CHANNEL_TICKS == MAIN, "构建、8秒等待及注能共用30秒，不追加时长");
        check(RitualTimeline.MAIN_FORM_TICKS == 20 * 20, "主阵构建缩短10秒至20秒");
        check(BUILD == 1000, "第50秒完成主阵构建");
        check(RitualTimeline.POST_BUILD_WAIT_TICKS == 50, "主阵完成后蓄能2.5秒，减少3.5秒");
        check(RitualTimeline.POST_GRAND_WAIT_TICKS == 170, "巨型阵旋转待击8.5秒，增加3.5秒");
        check(BEAM == 1320, "第66秒才开始发射");
        check(RitualTimeline.DESCENT_TICKS == 6, "光柱下降保持0.3秒");
        check(IMPACT == 1326, "第66.3秒才打击接触");
        check(RitualTimeline.FLASH_HOLD_TICKS == 90, "前4.5秒保持纯白");
        check(RitualTimeline.FLASH_FADE_TICKS == 70, "后3.5秒渐出");
        check(RitualTimeline.FLASH_TICKS == 160, "白屏总计持续8秒");
        check(RitualTimeline.SHOCK_TICKS == 50, "镜头震荡仍为2.5秒");
        check(RitualTimeline.AFTER_IMPACT_TICKS == 90, "世界内法阵消散时长不变");
        check(TOTAL == 1416, "第70.8秒法阵清理，不截断独立白屏");
        check(RitualTimeline.COOLDOWN_TICKS == 10 * 20, "冷却必须持续10秒");
        check(RitualTimeline.RADIUS * 2 == 70, "主魔法阵直径必须为70格");
        check(RitualTimeline.SATELLITE_COUNT == 8, "小阵必须为8个");
        check(RitualSatelliteStyle.radius(0) == 8, "三角形小阵外接半径为8格");
        check(RitualTimeline.BEAM_RADIUS * 2 == 20, "光柱半径扩大5格后直径为20格");
        check(RitualTimeline.MAX_HEIGHT == 256, "自定义高度上限为256格");
        check(!RitualTimeline.alive(-1), "拒绝负事件年龄");
        check(RitualTimeline.alive(0), "事件起始刻存活");
        check(RitualTimeline.alive(TOTAL - 1), "消散最后一刻存活");
        check(!RitualTimeline.alive(TOTAL), "结束时自动清理");
        check(RitualTimeline.frame(-100) == 0, "帧下界保护");
        check(RitualTimeline.mainProgress(MAIN - 1) == 0, "引导期间不能提前展开主阵");
        check(RitualTimeline.mainProgress(MAIN) == 0, "引导结束时开始主阵阶段");
        check(RitualTimeline.mainProgress(MAIN + 200) == 0.5F, "主阵构建中点");
        check(RitualTimeline.frame(BUILD - 1) == 14, "构建完成前处于倒数第二帧");
        check(RitualTimeline.frame(BUILD) == 15, "等待阶段开始时主阵已完整");
        check(RitualTimeline.frame(9999) == 15, "帧上界保护");
        check(RitualTimeline.descent(BUILD - 1) == 0, "主阵完成前没有光柱");
        check(RitualTimeline.descent(BEAM - 0.01F) == 0, "巨型阵完成后8.5秒旋转待击结束前不得下降");
        check(RitualTimeline.descent(BEAM) == 0, "从阵心开始下降");
        check(RitualTimeline.descent(BEAM + 0.5F) > 0, "发射后的帧间插值立即向下延伸");
        check(RitualTimeline.descent(BEAM + 3) == 0.5F, "快速下降中点");
        check(RitualTimeline.descent(IMPACT) == 1, "下降完成");
        check(RitualTimeline.fade(0) == 0, "起始淡入");
        check(RitualTimeline.fade(TOTAL) == 0, "结束淡出");
        postBuildWait();
        check(RitualTimeline.sealHeight(false, 80) == 48, "露天默认阵心悬浮高度");
        check(RitualTimeline.sealHeight(true, 80) == 12, "低空默认阵心高度上限");
        check(RitualTimeline.sealHeight(true, 2.5F) == 2.5F, "室内按净空压低阵面");
        check(RitualTimeline.sealHeight(false, 30) == 30, "高空默认模式也不能超过净空");
        check(RitualTimeline.linkReach(CHANNEL) == 0, "待机结束才开始连接光流");
        check(RitualTimeline.linkReach(CHANNEL + 40) == 1, "引导前2秒完成光流连接");
        channelStages();
        satelliteLayout();
        heightAndLinks();
        visibility();
        for (float height : new float[] {1, 2.5F, 12, 24, 48, 80, 128, 256}) {
            check(RitualTimeline.beamBottom(BUILD, height) == height, "构建完成时尚无光柱长度");
            check(RitualTimeline.beamBottom(BEAM - 0.01F, height) == height, "等待期间保持在阵心");
            check(RitualTimeline.beamBottom(BEAM, height) == height, "起点必须是实际指定的悬浮阵心");
            check(RitualTimeline.beamBottom(BEAM + 3, height) == height / 2, "光柱向下延伸至中点");
            check(RitualTimeline.beamBottom(IMPACT, height) == 0, "所有高度均在6刻后抵达落点");
            float last = height;
            for (int tick = BUILD; tick <= TOTAL; tick++) {
                float bottom = RitualTimeline.beamBottom(tick, height);
                check(bottom >= 0 && bottom <= last, "光柱不能向上生长或穿过落点");
                last = bottom;
            }
        }
        flashAndShock();
        int previous = -1;
        for (int tick = 0; tick <= RitualTimeline.TOTAL_TICKS + 100; tick++) {
            int frame = RitualTimeline.frame(tick);
            float fade = RitualTimeline.fade(tick);
            check(frame >= 0 && frame < 16 && frame >= previous, "UV帧范围与递增顺序");
            check(fade >= 0 && fade <= 1, "透明度范围");
            if (tick < MAIN) check(RitualTimeline.mainProgress(tick) == 0, "引导结束前不得绘制主阵");
            if (tick < BEAM) check(RitualTimeline.descent(tick) == 0, "蓄能结束前不得发射");
            previous = frame;
        }
        System.out.println("时间线与三维布局回归通过，共 " + checks + " 项断言。");
    }

    private static void flashAndShock() {
        check(RitualTimeline.flashAlpha(-1) == 0, "打击前没有白屏");
        check(RitualTimeline.flashAlpha(-0.01F) == 0, "打击前的帧间插值不提前闪白");
        check(RitualTimeline.flashAlpha(0) == 1, "触地立即完全纯白而不是半透明");
        check(RitualTimeline.flashAlpha(50) == 1, "震荡结束时白屏仍完全不透明");
        check(RitualTimeline.flashAlpha(89.99F) == 1, "4.5秒边界前不能提前渐出");
        check(RitualTimeline.flashAlpha(90) == 1, "渐出起点与纯白连续");
        close(RitualTimeline.flashAlpha(90.5F), 69.5F / 70, "渐出支持帧间平滑插值");
        close(RitualTimeline.flashAlpha(125), 0.5F, "渐出中点为一半透明度");
        check(RitualTimeline.flashAlpha(159.99F) > 0, "8秒结束前仍处于渐出");
        check(RitualTimeline.flashAlpha(160) == 0, "8秒时白屏完全消失");
        check(RitualTimeline.flashAlpha(1000) == 0, "结束后白屏不再出现");
        check(RitualTimeline.flashAlpha(RitualTimeline.TOTAL_TICKS - RitualTimeline.IMPACT_TICK) == 1,
                "场景清理时白屏独立进入渐出，不随场景一起结束");
        check(RitualTimeline.shockStrength(-1) == 0, "打击前没有震荡");
        check(RitualTimeline.shockStrength(0) == 1, "触地震荡最强");
        check(RitualTimeline.shockStrength(49.99F) > 0, "2.5秒边界前仍有震荡");
        check(RitualTimeline.shockStrength(50) == 0, "2.5秒后镜头恢复");
        float lastFlash = 1, lastShock = 1;
        for (float tick = 0; tick <= 200; tick += 0.125F) {
            float flash = RitualTimeline.flashAlpha(tick);
            float shock = RitualTimeline.shockStrength(tick);
            check(flash >= 0 && flash <= lastFlash, "白屏应平滑减弱且不反复闪烁");
            check(shock >= 0 && shock <= lastShock, "震荡应平滑减弱");
            if (tick <= 90) check(flash == 1, "纯白阶段每一帧均完全遮住世界");
            else if (tick < 160) check(flash > 0 && flash < 1, "渐出阶段持续3.5秒");
            else check(flash == 0, "白屏结束后不能残留");
            if (tick >= 50) check(shock == 0, "白屏延长不得重新触发或延长震荡");
            lastFlash = flash;
            lastShock = shock;
        }
    }

    private static void postBuildWait() {
        check(RitualTimeline.GRAND_COMPLETE_TICK == 1150, "第57.5秒完整展开后再消散旧阵");
        check(RitualTimeline.PREVIOUS_SEALS_END_TICK == 1170, "旧阵用1秒平滑消散");
        close(RitualTimeline.previousSealsAlpha(1150), 1, "完成边界不突变");
        close(RitualTimeline.previousSealsAlpha(1160), 0.5, "消散中点亮度减半");
        close(RitualTimeline.previousSealsAlpha(1170), 0, "第58.5秒旧阵完全消失");
        for (float age = BUILD; age <= TOTAL + 20; age += 0.25F) {
            float expected = Math.max(0, Math.min(1, (1170 - age) / 20));
            close(RitualTimeline.previousSealsAlpha(age), expected, "旧阵不早退也不在打击时重新显现");
            check(RitualTimeline.mainProgress(age) == 1 && RitualTimeline.frame(age) == 15,
                    "透明度交接不改变原主阵构建进度");
            close(RitualTimeline.channelAlpha(age), expected, "连线与主阵共用消散边界");
            for (int index = 0; index < RitualTimeline.SATELLITE_COUNT; index++) {
                check(RitualTimeline.satelliteProgress(age, index) == 1, "消散不倒播小阵构建");
                close(RitualTimeline.satelliteAlpha(age, index), expected, "八阵及附属几何一起渐隐");
            }
            if (age < BEAM) check(RitualTimeline.descent(age) == 0, "等待期间没有下降光柱");
            if (age >= 1150 && age <= BEAM) close(RitualTimeline.grandAlpha(age), 1,
                    "旧阵消散不影响巨型阵旋转等待");
            for (int lifetime : new int[] {1, 8, 20, 60, 100}) {
                int remaining = RitualTimeline.previousParticleLifetime(age, lifetime);
                check(remaining >= 0 && remaining <= lifetime, "不能延长原粒子寿命");
                if (age < 1170) check(age + remaining <= 1170, "旧阵粒子在消散结束前耗尽");
                else check(remaining == 0, "旧阵消散后不得继续生成粒子");
            }
        }
        check(RitualTimeline.previousParticleLifetime(100, 60) == 60, "早期星屑寿命不变");
        check(RitualTimeline.previousParticleLifetime(1169.5F, 60) == 0, "不足一刻时不生成残留粒子");
    }

    private static void channelStages() {
        close(RitualTimeline.channelProgress(CHANNEL - 0.125F), 0, "待机结束前注能进度为零");
        close(RitualTimeline.channelProgress(CHANNEL), 0, "第17.75秒统一开始注能");
        close(RitualTimeline.channelProgress(477.5F), 0.5F, "剩余12.25秒注能的中点为第23.875秒");
        check(RitualTimeline.channelProgress(599.875F) < 1, "第30秒前注能尚未完成");
        close(RitualTimeline.channelProgress(600), 1, "第30秒完成注能，不再额外增加8秒");
        close(RitualTimeline.channelProgress(755), 1, "旧版结束点不重新触发注能");
        close(RitualTimeline.mainProgress(600), 0, "第30秒进入主阵构建边界");
        check(RitualTimeline.mainProgress(600.125F) > 0, "第30秒后的下一帧开始展开主阵");
        close(RitualTimeline.mainProgress(755), 155.0F / 400, "旧版结束点主阵已经在构建中");
        close(RitualTimeline.channelCenterAlpha(CHANNEL), 0, "中心从零亮度开始");
        close(RitualTimeline.channelCenterAlpha(CHANNEL + 20), 1, "中心一秒内点亮");
        close(RitualTimeline.channelCenterAlpha(MAIN - 20), 1, "引导结束前中心持续存在");
        close(RitualTimeline.channelCenterAlpha(MAIN - 10), 0.5F, "最后一秒交接给主阵");
        close(RitualTimeline.channelCenterAlpha(MAIN), 0, "主阵展开时结束中心预召唤效果");
        for (float age = 195; age <= 355; age += 0.125F) {
            check(RitualTimeline.channelAlpha(age) == 0 && RitualTimeline.linkReach(age) == 0
                    && RitualTimeline.channelCenterAlpha(age) == 0, "成型后完整8秒无光带、沿线粒子及阵心特效");
            check(RitualTimeline.mainProgress(age) == 0, "八阵待机不会提前构建主阵");
            for (int i = 0; i < 8; i++) {
                check(RitualTimeline.satelliteProgress(age, i) == 1, "待机时八阵保持完整");
                check(RitualTimeline.satelliteAlpha(age, i) == 1, "待机时八阵保持可见");
            }
        }
        check(RitualTimeline.channelAlpha(355.125F) > 0 && RitualTimeline.linkReach(355.125F) > 0,
                "满8秒后的下一帧开始注能");
        for (float age = -5; age <= RitualTimeline.TOTAL_TICKS + 5; age += 0.25F) {
            float alpha = RitualTimeline.channelAlpha(age);
            float center = RitualTimeline.channelCenterAlpha(age);
            float reach = RitualTimeline.linkReach(age);
            float progress = RitualTimeline.channelProgress(age);
            close(progress, Math.max(0, Math.min(1, (age - 355) / 245)), "注能进度按剩余245刻完整映射");
            check(RitualTimeline.channelProgress(age + 0.25F) >= progress, "阶段交界注能进度不倒退");
            check(alpha >= 0 && alpha <= 1 && center >= 0 && center <= 1, "引导透明度有效");
            if (age <= CHANNEL) {
                check(alpha == 0 && center == 0 && reach == 0, "小阵构建和待机期没有提前输能或中心特效");
            } else if (age < MAIN) {
                check(alpha > 0 && center > 0 && reach > 0, "剩余12.25秒注能期间光流和中心特效均可见");
                for (int index = 0; index < 8; index++) {
                    check(RitualTimeline.satelliteProgress(age, index) == 1, "开始引导时八阵必须全部完成");
                }
            } else {
                check(center == 0, "主阵阶段不残留引导中心特效");
            }
            check(Math.abs(center - RitualTimeline.channelCenterAlpha(age + 0.25F)) < 0.013F,
                    "中心淡入淡出连续，阶段边界不突闪");
        }
        float before = RitualTimeline.linkPhase(MAIN - 0.1F, 0, 0);
        float after = RitualTimeline.linkPhase(MAIN + 0.1F, 0, 0);
        close((after - before + 1) % 1, 0.0034F, "引导与主阵构建交界处脉冲速度连续");
    }

    private static void satelliteLayout() {
        float minOrbit = Float.MAX_VALUE, maxOrbit = 0;
        for (int i = 0; i < RitualTimeline.SATELLITE_COUNT; i++) {
            float orbit = RitualTimeline.satelliteOrbit(i);
            minOrbit = Math.min(minOrbit, orbit);
            maxOrbit = Math.max(maxOrbit, orbit);
            check(orbit >= 70 && orbit <= 150, "小阵水平半径必须在70–150格");
            for (int j = 0; j < i; j++) {
                check(orbit != RitualTimeline.satelliteOrbit(j), "八个小阵半径必须各不相同");
            }
            check(RitualTimeline.satelliteAlpha(i * RitualTimeline.SATELLITE_STAGGER_TICKS, i) == 0, "小阵按序出现");
            check(RitualTimeline.satelliteAlpha(60, i) == 1, "第3秒八个小阵全部显现");
            check(RitualTimeline.satelliteAlpha(MAIN - 1, i) == 1, "引导结束前所有小阵持续存在");
            check(RitualTimeline.satelliteAlpha(BUILD, i) == 1, "八阵共同完成主阵召唤");
            check(RitualTimeline.satelliteAlpha(RitualTimeline.TOTAL_TICKS, i) == 0, "小阵最终消散");
        }
        check(minOrbit == RitualTimeline.SATELLITE_MIN_ORBIT && minOrbit == 70, "覆盖70格内层");
        check(maxOrbit == RitualTimeline.SATELLITE_MAX_ORBIT && maxOrbit == 150, "覆盖150格外层");
        for (float tick = 0; tick < RitualTimeline.TOTAL_TICKS; tick += 0.5F) {
            float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
            for (int i = 0; i < RitualTimeline.SATELLITE_COUNT; i++) {
                float x = RitualTimeline.satelliteX(tick, i), z = RitualTimeline.satelliteZ(tick, i);
                float y = RitualTimeline.satelliteHeight(tick, i, 80, 240);
                low = Math.min(low, y);
                high = Math.max(high, y);
                close(Math.hypot(x, z), RitualTimeline.satelliteOrbit(i), "公转不改变指定半径");
                float radius = RitualSatelliteStyle.radius(i);
                check(Math.hypot(x, z) - radius > RitualTimeline.RADIUS, "小阵与主阵保持间隔");
                check(Math.abs(x) + radius + 1 < RitualTimeline.SCENE_RADIUS
                        && Math.abs(z) + radius + 1 < RitualTimeline.SCENE_RADIUS, "包围盒包含新尺寸和边缘光晕");
                check(Math.abs(y - RitualTimeline.satelliteHeight(tick + 0.5F, i, 80, 240)) < 0.04,
                        "浮动连续、不能跳层");
                for (int j = i + 1; j < RitualTimeline.SATELLITE_COUNT; j++) {
                    double dx = x - RitualTimeline.satelliteX(tick, j);
                    double dz = z - RitualTimeline.satelliteZ(tick, j);
                    check(Math.hypot(dx, dz) > radius + RitualSatelliteStyle.radius(j) + 1, "不同尺寸的小阵两两不能重叠");
                }
                float phase = RitualTimeline.linkPhase(tick, i, 0.5F);
                check(phase >= 0 && phase < 1, "流动脉冲相位有效");
            }
            check(high - low > 55, "常规高度下保持明显错层");
            check(low < 80 && high > 80, "主阵上下都必须有小阵");
        }
    }

    private static void heightAndLinks() {
        for (float height : new float[] {1, 2.5F, 12, 24, 48, 80, 128, 256}) {
            for (float headroom : new float[] {0, 0.1F, 1, 12, 40, 100}) {
                float ceiling = height + headroom;
                for (int tick = 0; tick <= RitualTimeline.TOTAL_TICKS; tick += 12) {
                    for (int i = 0; i < RitualTimeline.SATELLITE_COUNT; i++) {
                        float y = RitualTimeline.satelliteHeight(tick, i, height, ceiling);
                        check(y >= 0.5F && y <= ceiling + 0.0001F, "小阵阵心在落点和维度顶部之间");
                        close(RitualTimeline.linkHeight(0, y, height, ceiling), y, "光流必须从实际小阵阵心开始");
                        close(RitualTimeline.linkHeight(1, y, height, ceiling), height, "光流必须连接主阵心");
                        for (int step = 0; step <= 24; step++) {
                            float p = step / 24.0F;
                            float py = RitualTimeline.linkHeight(p, y, height, ceiling);
                            check(Float.isFinite(py) && py >= 0.5F && py <= ceiling + 0.0001F,
                                    "弧形光流不能越过维度顶部或落点");
                            check(py < height + RitualTimeline.SCENE_VERTICAL_MARGIN,
                                    "整个光流位于场景裁剪高度内");
                            float px = RitualTimeline.satelliteX(tick, i) * (1 - p);
                            float pz = RitualTimeline.satelliteZ(tick, i) * (1 - p);
                            check(RitualTimeline.sceneDistanceSquared(px, py, pz, height) == 0,
                                    "光带位置必须纳入服务端与客户端共同可见范围");
                        }
                    }
                }
            }
        }
    }

    private static void visibility() {
        check(RitualTimeline.axisDistanceSquared(0, 256, 0, 256) == 0, "高空轴线距离");
        check(RitualTimeline.axisDistanceSquared(3, 128, 4, 256) == 25, "光柱中段按水平距离判断");
        check(RitualTimeline.axisDistanceSquared(3, 266, 4, 256) == 125, "阵心上方计入垂直距离");
        check(RitualTimeline.axisDistanceSquared(3, -10, 4, 256) == 125, "落点下方计入垂直距离");
        check(RitualTimeline.sceneDistanceSquared(150, 118, 0, 80) == 0, "最远高层小阵附近仍能收到场景");
        check(RitualTimeline.sceneDistanceSquared(264, 118, 0, 80) == 3600,
                "服务器4区块视距下，巨型阵边缘附近观察者仍能收到场景");
        check(RitualTimeline.sceneDistanceSquared(204, 144, 204, 80) == 0, "包围盒包含巨型阵与光晕边界");
        check(RitualTimeline.sceneDistanceSquared(207, 154, 208, 80) == 125, "盒外三维距离");
        check(RitualTimeline.sceneDistanceSquared(204, -10, 204, 80) == 100, "盒底垂直距离");
        check(RitualTimeline.sceneDistanceSquared(1000, 80, 0, 80) > 512 * 512,
                "远离整个仪式仍会剔除，不向全图同步场景");
    }
}
