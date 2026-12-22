import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;

/** 无需游戏环境，验证刻写位置、符文飞行端点及时间连续性。 */
public final class RitualConstructionTest {
    private static int checks;

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }

    private static void close(float actual, float expected, String label) {
        check(Math.abs(actual - expected) < 0.0003F, label + "：" + actual + " / " + expected);
    }

    private static void same(Point actual, Point expected, String label) {
        close(actual.x(), expected.x(), label + " X");
        close(actual.y(), expected.y(), label + " Y");
        close(actual.z(), expected.z(), label + " Z");
    }

    public static void main(String[] args) {
        satellites();
        strokes();
        flights();
        channelCenter();
        check(RitualConstruction.RUNES_PER_SATELLITE == 18, "每阵由12个增加到18个循环符印，增幅50%");
        check(RitualConstruction.constructionAlpha(RitualTimeline.SUMMON_TICKS - 1) == 0, "主阵前没有符文流");
        check(RitualConstruction.constructionAlpha(RitualTimeline.SUMMON_TICKS) == 0, "主阵开始平滑淡入");
        check(RitualConstruction.constructionAlpha(RitualTimeline.SUMMON_TICKS + 300) == 1, "构建中段完整亮度");
        check(RitualConstruction.constructionAlpha(RitualTimeline.BUILD_TICKS) == 0, "完成构建后停止刻写特效");
        for (float age = RitualTimeline.BUILD_TICKS; age <= RitualTimeline.BEAM_START_TICK; age += 0.5F) {
            check(RitualConstruction.constructionAlpha(age) == 0, "新增等待期不再重复刻写主阵");
            for (int slot = 0; slot < RitualConstruction.RUNES_PER_SATELLITE * RitualTimeline.SATELLITE_COUNT; slot++) {
                check(RitualConstruction.runeAlpha(age, slot, RitualConstruction.SATELLITE_FLIGHT_TICKS) == 0,
                        "等待期不再产生构建飞行符文");
            }
        }
        check(RitualConstruction.constructionAlpha(RitualTimeline.TOTAL_TICKS) == 0, "结束后没有残留");
        System.out.println("构建轨迹与符文汇聚回归通过，共 " + checks + " 项断言。");
    }

    private static void satellites() {
        check(RitualTimeline.SATELLITE_FORM_TICKS == 160, "每个小阵独立构建8秒");
        check((RitualTimeline.SATELLITE_COUNT - 1) * RitualTimeline.SATELLITE_STAGGER_TICKS
                + RitualTimeline.SATELLITE_FORM_TICKS == RitualTimeline.SATELLITE_BUILD_TICKS,
                "待机起点必须精确等于最后一个小阵的成型时刻");
        for (int index = 0; index < 8; index++) {
            float start = index * RitualTimeline.SATELLITE_STAGGER_TICKS;
            close(RitualTimeline.satelliteProgress(start - 1, index), 0, "未开始构建");
            close(RitualTimeline.satelliteProgress(start, index), 0, "核心开始出现");
            close(RitualTimeline.satelliteProgress(start + 80, index), 0.5F, "4秒只构建一半");
            close(RitualTimeline.satelliteProgress(start + 160, index), 1, "8秒完成全部图层");
            close(RitualTimeline.satelliteProgress(195, index), 1, "第9.75秒八阵全部完成");
            close(RitualTimeline.satelliteProgress(RitualTimeline.CHANNEL_START_TICK, index), 1, "待机结束前全部完成");
            close(RitualTimeline.satelliteProgress(RitualTimeline.SUMMON_TICKS, index), 1, "主阵出现前全部完成");
            float previous = 0;
            for (float age = -5; age < RitualTimeline.TOTAL_TICKS + 5; age += 0.5F) {
                float progress = RitualTimeline.satelliteProgress(age, index);
                check(progress >= previous && progress <= 1, "小阵构建不能倒退或越界");
                previous = progress;
            }
            for (int tick = (int) start + 1; tick < start + 160; tick++) {
                for (int lane = 0; lane < 24; lane++) {
                    Point point = RitualConstruction.satelliteTip(tick, index, lane);
                    check(Math.hypot(point.x(), point.z()) <= RitualSatelliteStyle.radius(index) + 0.001,
                            "刻写点不能越过各自小阵轮廓");
                    Point local = RitualSatelliteStyle.localTip(RitualTimeline.satelliteProgress(tick, index), index, lane);
                    double rotation = RitualSatelliteStyle.rotation(tick, index);
                    close(point.x(), (float) (local.x() * Math.cos(rotation) + local.z() * Math.sin(rotation)),
                            "粒子与阵面X旋转一致");
                    close(point.z(), (float) (-local.x() * Math.sin(rotation) + local.z() * Math.cos(rotation)),
                            "粒子与阵面Z旋转一致");
                }
            }
        }
    }

    private static void strokes() {
        for (int layer = 1; layer <= 15; layer++) {
            float progress = (layer - 0.5F) / 15;
            check(RitualConstruction.layer(progress) == layer, "指向正在淡入的新图层");
            for (int lane = 0; lane < 24; lane++) {
                for (int step = 0; step < 64; step++) {
                    Point point = RitualConstruction.stroke(progress, lane, step / 64.0F);
                    check(Float.isFinite(point.x()) && Float.isFinite(point.z()), "刻写坐标有限");
                    check(Math.abs(point.y()*35)<2.6F, "刻写坐标在蓝阵层高范围内");
                    check(Math.hypot(point.x(), point.z()) < 1, "刻写点位于图集有效范围");
                    if (layer == 5 || layer == 6) {
                        // 三角形边的点不能被错误简化成外围圆环。
                        double radius = Math.hypot(point.x(), point.z()) * 247.5;
                        check(radius >= 94.9 && radius <= 199.01, "三角边轨迹覆盖边中点与顶点");
                    }
                }
            }
        }
    }

    private static void flights() {
        float period = RitualConstruction.SATELLITE_FLIGHT_TICKS;
        int main = RitualTimeline.SUMMON_TICKS;
        for (float height : new float[] {1, 12, 80, 256}) {
            for (float headroom : new float[] {0, 1, 40, 100}) {
                float ceiling = height + headroom;
                for (float age : new float[] {main, main + 1, main + 39, main + 40, main + 200, main + 400, main + 599}) {
                    for (int satellite = 0; satellite < 8; satellite++) {
                        for (int slot = 0; slot < RitualConstruction.RUNES_PER_SATELLITE; slot++) {
                            int seed = satellite * RitualConstruction.RUNES_PER_SATELLITE + slot;
                            float phase = RitualConstruction.flightPhase(age, seed, period);
                            float alpha = RitualConstruction.runeAlpha(age, seed, period);
                            check(phase >= 0 && phase < 1 && alpha >= 0 && alpha <= 1, "小阵符文相位和透明度有效");
                            if (age - phase * period < main - 0.01F) close(alpha, 0, "启动时不能凭空出现在航路中段");
                            bounded(RitualConstruction.satelliteRune(age, satellite, slot, phase, height, ceiling), height, ceiling);
                            Point start = RitualConstruction.satelliteRune(age, satellite, slot, 0, height, ceiling);
                            same(start, new Point(RitualTimeline.satelliteX(age, satellite),
                                    RitualTimeline.satelliteHeight(age, satellite, height, ceiling),
                                    RitualTimeline.satelliteZ(age, satellite)), "符文从实际错层小阵出发");
                            Point expected = RitualConstruction.tip(RitualTimeline.mainProgress(age),
                                    (satellite * 3 + slot) % 24, 35);
                            same(RitualConstruction.satelliteRune(age, satellite, slot, 1, height, ceiling),
                                    new Point(expected.x(), Math.max(0.25F, Math.min(ceiling, height +
                                            expected.y())), expected.z()), "小阵符文落在当前刻写位置");
                            // 沿同一次飞行推进时刻，而非在同一帧采样不同起飞批次。
                            Point end = RitualConstruction.satelliteRune(age + period, satellite, slot, 1, height, ceiling);
                            float previousTravel = -1;
                            for (int step = 0; step <= 40; step++) {
                                float p = step / 40.0F;
                                Point point = RitualConstruction.satelliteRune(age + p * period, satellite, slot, p, height, ceiling);
                                bounded(point, height, ceiling);
                                float travel = p * (0.8F + 0.2F * p);
                                close(point.x(), start.x() + (end.x() - start.x()) * travel, "俯视路径无横向盘旋");
                                close(point.z(), start.z() + (end.z() - start.z()) * travel, "起飞后不被公转拖弯");
                                float linearY = start.y() + (end.y() - start.y()) * travel;
                                check(point.y() >= linearY - 0.001F && point.y() <= linearY + 0.751F,
                                        "侧视仅保留不超过0.75格的微弧");
                                check(travel > previousTravel, "持续向主阵前进，不回头绕圈");
                                previousTravel = travel;
                            }
                        }
                    }
                }
            }
        }
        // 用真实相位重新计算下一帧：跨图层及循环边界时可见符文不能瞬移。
        for (int satellite = 0; satellite < 8; satellite++) {
            for (int slot = 0; slot < RitualConstruction.RUNES_PER_SATELLITE; slot++) {
                int seed = satellite * RitualConstruction.RUNES_PER_SATELLITE + slot;
                for (float age = main; age < RitualTimeline.BUILD_TICKS; age += 0.5F) {
                    float phase = RitualConstruction.flightPhase(age, seed, period);
                    float nextPhase = RitualConstruction.flightPhase(age + 0.5F, seed, period);
                    if (nextPhase < phase || RitualConstruction.runeAlpha(age, seed, period) == 0) continue;
                    Point before = RitualConstruction.satelliteRune(age, satellite, slot, phase, 80, 240);
                    Point after = RitualConstruction.satelliteRune(age + 0.5F, satellite, slot, nextPhase, 80, 240);
                    double distance = Math.sqrt(Math.pow(before.x() - after.x(), 2)
                            + Math.pow(before.y() - after.y(), 2) + Math.pow(before.z() - after.z(), 2));
                    check(distance < 1.5, "符文跨刻运动连续，不跳变目标图层");
                }
            }
        }
    }

    private static void channelCenter() {
        for (float height : new float[] {1, 12, 80, 256}) {
            for (float headroom : new float[] {0, 0.1F, 1, 40}) {
                float ceiling = height + headroom;
                for (float age = RitualTimeline.CHANNEL_START_TICK; age <= RitualTimeline.SUMMON_TICKS; age += 4) {
                    for (int arm = 0; arm < 8; arm++) {
                        same(RitualConstruction.channelSpiral(age, arm, 1, height, ceiling),
                                new Point(0, height, 0), "八股中心光流精确汇入主阵心");
                        for (int step = 0; step <= 48; step++) {
                            float phase = step / 48.0F;
                            Point spiral = RitualConstruction.channelSpiral(age, arm, phase, height, ceiling);
                            bounded(spiral, height, ceiling);
                            check(Math.hypot(spiral.x(), spiral.z()) <= 14.001,
                                    "中心光效限制在14格半径内，不提前展开完整主阵");
                            Point orbit = RitualConstruction.channelOrbit(age, arm % 3, phase, height, ceiling);
                            bounded(orbit, height, ceiling);
                            check(Math.hypot(orbit.x(), orbit.z()) <= 3.201, "立体核心保持紧凑");
                            Point next = RitualConstruction.channelSpiral(age + 0.25F, arm, phase, height, ceiling);
                            check(Math.hypot(next.x() - spiral.x(), next.z() - spiral.z()) < 0.1,
                                    "中心螺旋连续旋转，无跳变");
                        }
                    }
                    for (int layer = 0; layer < 3; layer++) {
                        same(RitualConstruction.channelOrbit(age, layer, 0, height, ceiling),
                                RitualConstruction.channelOrbit(age, layer, 1, height, ceiling), "立体光环首尾闭合");
                    }
                }
            }
        }
    }

    private static void bounded(Point point, float height, float ceiling) {
        check(Float.isFinite(point.x()) && Float.isFinite(point.y()) && Float.isFinite(point.z()), "路径无无效坐标");
        check(point.y() >= 0.249F && point.y() <= ceiling + 0.001F, "符文不会越过落点或维度顶部");
        check(RitualTimeline.sceneDistanceSquared(point.x(), point.y(), point.z(), height) == 0,
                "全部符文路径在同步与裁剪范围内");
    }
}
