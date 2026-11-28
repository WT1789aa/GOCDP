import cn.blockforge.generated.gocdeploygocdeploygocd.RitualAtmosphere;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSequence;

/** 无需启动游戏，验证真实环境控制的纯数值状态机。 */
public final class RitualAtmosphereTest {
    private static int checks;

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        daylightToMidnight();
        midnightBoundaries();
        overlappingRituals();
        clearAndRestart();
        delayedStartAndTiming();
        System.out.println("仪式环境检查通过：" + checks + " 项。");
    }

    private static void daylightToMidnight() {
        RitualAtmosphere<String> clock = new RitualAtmosphere<>();
        check(!clock.active(), "无仪式不接管时间或天气");
        clock.start("首阵", 100, 6_000);
        check(clock.active() && clock.dayTime(100) == 6_000, "启动不瞬移到午夜");
        for (int age = 0; age <= 150; age++) {
            clock.tick(100 + age);
            check(clock.dayTime(100 + age) == 6_000 + 80L * age, "每游戏刻推进80昼夜刻");
            check(clock.active(), "加速过程持续雷雨");
        }
        check(clock.dayTime(250) == 18_000, "正午开始7.5秒到达午夜");
        check(clock.dayTime(600) == 18_000, "到达午夜后保持，不继续转到白天");
        clock.tick(100 + RitualSequence.BEAM_START_TICK);
        check(clock.active(), "光柱开始下降时仍保持雷雨");
        clock.tick(100 + RitualSequence.IMPACT_TICK - 1);
        check(clock.active(), "触地前最后一刻雷雨未结束");
        clock.tick(100 + RitualSequence.IMPACT_TICK);
        check(!clock.active(), "触地当刻结束雷雨，不等白屏结束");
        clock.tick(100 + RitualSequence.TOTAL_TICKS);
        check(!clock.active(), "场景残影不重新开启天气");
    }

    private static void midnightBoundaries() {
        // 覆盖整个一天的起点，确认从不把前进误写成回退或多转一天。
        for (long daytime = 0; daytime < 24_000; daytime++) {
            RitualAtmosphere<String> clock = new RitualAtmosphere<>();
            clock.start("边界", 0, daytime);
            long target = daytime <= 18_000 ? 18_000 : 42_000;
            check(clock.dayTime(0) == daytime, "保留启动时刻");
            check(clock.dayTime(300) == target, "最多15秒准确到达下一次午夜");
            long previous = daytime;
            for (long age : new long[]{1, 37, 149, 225, 299, 300, 1_000}) {
                long actual = clock.dayTime(age);
                check(actual >= previous && actual <= target, "只向前推进且不越过午夜");
                previous = actual;
            }
        }
        RitualAtmosphere<String> clock = new RitualAtmosphere<>();
        long day = 24_000L * 100_000;
        clock.start("长存档", 5_000_000_000L, day + 17_999);
        check(clock.dayTime(5_000_000_001L) == day + 18_000, "最后一步截断且保留存档天数");
        clock.clear();
        clock.start("已午夜", 0, 18_000);
        check(clock.dayTime(1) == 18_000 && clock.dayTime(300) == 18_000, "午夜开始不额外转一整天");
        clock.clear();
        clock.start("午夜之后", 0, 18_001);
        check(clock.dayTime(299) < 42_000 && clock.dayTime(300) == 42_000, "刚过午夜向前跨天而非倒退");
        clock.clear();
        clock.start("负时间", 0, -1);
        check(clock.dayTime(300) == 18_000, "兼容负时间取模");
    }

    private static void overlappingRituals() {
        RitualAtmosphere<String> clock = new RitualAtmosphere<>();
        clock.start("主世界", 0, 0);
        long before = clock.dayTime(100);
        clock.start("下界", 100, 23_999);
        check(clock.dayTime(100) == before, "重叠仪式不重置或叠加加速，也不受外部校时扰动");
        clock.start("主世界", 101, 9_999);
        clock.tick(RitualSequence.IMPACT_TICK);
        check(clock.active(), "前一束触地不能清除另一场的雷雨");
        check(clock.dayTime(RitualSequence.IMPACT_TICK) == 18_000, "重叠过程中共用午夜");
        clock.tick(100 + RitualSequence.IMPACT_TICK);
        check(!clock.active(), "最后一束触地才清除世界天气");
        clock.clear();
        clock.start("甲", 0, 0);
        clock.start("乙", 0, 0);
        clock.remove("甲");
        check(clock.active(), "清除当前维度不能打断另一场");
        clock.remove("乙");
        check(!clock.active(), "最后一场提前清除立即释放环境");
        clock.remove("不存在");
        check(!clock.active(), "重复清理幂等");
        clock.start("同刻甲", 10, 12_000);
        clock.start("同刻乙", 10, 12_000);
        clock.tick(10 + RitualSequence.IMPACT_TICK);
        check(!clock.active(), "同刻多个光柱触地一起释放");
    }

    private static void clearAndRestart() {
        RitualAtmosphere<String> clock = new RitualAtmosphere<>();
        clock.start("中止", 0, 0);
        clock.clear();
        check(!clock.active(), "停服清除全部环境任务");
        clock.start("重开", 20_000, 30_000);
        check(clock.dayTime(20_000) == 30_000, "重启不沿用旧午夜目标或起点");
        check(clock.dayTime(20_150) == 42_000, "按当前存档日向前推进");
        clock.tick(100_000);
        check(!clock.active(), "跳过触地刻也能回收，不依赖等号命中");
        clock.start("自然后继", 100_000, 55_000);
        check(clock.dayTime(100_000) == 55_000 && clock.dayTime(100_300) == 66_000,
                "前一场到期后新仪式重建环境时钟");
    }

    private static void delayedStartAndTiming() {
        RitualAtmosphere<String> clock = new RitualAtmosphere<>();
        for (int now = 0; now < 200; now++) {
            clock.tick(now);
            check(!clock.active(), "延迟预约期间未调用start，不改变环境");
        }
        clock.start("预约到期", 200, 6_200);
        check(clock.dayTime(200) == 6_200, "到期才取当前昼夜时间");
        check(RitualSequence.BEAM_START_TICK == 3_060 && RitualSequence.IMPACT_TICK == 3_066,
                "增加87秒前奏，153秒发射及153.3秒触地");
        clock.tick(3_265);
        check(clock.active(), "延迟不缩短仪式雷雨持续时间");
        clock.tick(3_266);
        check(!clock.active(), "延迟加3066刻准时触地清理");
    }
}
