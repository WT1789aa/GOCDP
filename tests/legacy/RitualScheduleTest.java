import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSchedule;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSequence;
import java.util.List;

/** 独立测试预约队列，不依赖启动游戏。 */
public final class RitualScheduleTest {
    private static int checks;
    private record Key(String dimension, int x, int y, int z) { }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }

    private static void rejects(Runnable action, Class<? extends RuntimeException> type, String label) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            check(type.isInstance(exception), label);
            return;
        }
        throw new AssertionError(label);
    }

    public static void main(String[] args) {
        exactTickAndFullTimeline();
        zeroAndLargeDelays();
        orderingAndOneShot();
        reservationAndClear();
        System.out.println("预约队列检查通过：" + checks + " 项。");
    }

    private static void exactTickAndFullTimeline() {
        RitualSchedule<String, String> schedule = new RitualSchedule<>();
        long submitted = 1_000;
        schedule.schedule("落点", "完整仪式", submitted, 200);
        check(schedule.size() == 1, "预约进入队列");
        check(schedule.entries().get(0).remaining(submitted) == 200, "初始倒计时为200 tick");
        for (long now = submitted; now < submitted + 200; now++) {
            check(schedule.pollDue(now).isEmpty(), "到期前不启动，也不产生场景年龄");
            check(schedule.size() == 1, "等待不会被活动场景清理误删");
        }
        check(schedule.entries().get(0).remaining(1_199) == 1, "到期前一刻剩余1 tick");
        var due = schedule.pollDue(1_200);
        check(due.size() == 1 && due.get(0).value().equals("完整仪式"), "准确在第200 tick启动");
        long started = 1_200;
        check(RitualTimeline.alive(0), "启动从年龄0开始");
        check(started + RitualTimeline.SATELLITE_BUILD_TICKS == submitted + 395, "完整小阵构建未被延迟跳过");
        check(started + RitualTimeline.CHANNEL_START_TICK == submitted + 555, "预约不跳过小阵成型后8秒待机");
        check(started + RitualTimeline.SUMMON_TICKS == submitted + 800, "预约启动后八阵阶段仍为30秒，8秒待机不额外追加");
        check(started + RitualTimeline.BUILD_TICKS == submitted + 1_200, "预约启动后50秒完成主阵");
        check(started + RitualTimeline.GRAND_START_TICK == submitted + 1_250, "预约不跳过2.5秒主阵蓄能");
        check(started + RitualTimeline.GRAND_COMPLETE_TICK == submitted + 1_350, "预约启动后57.5秒巨型阵完整展开");
        check(started + RitualTimeline.PREVIOUS_SEALS_END_TICK == submitted + 1_370, "预约启动后58.5秒旧阵消散完成");
        check(started + RitualTimeline.BEAM_START_TICK == submitted + 1_520, "预约结束后仍有66秒构建与蓄能");
        check(started + RitualTimeline.IMPACT_TICK == submitted + 1_526, "原后续相对触地仍为1326 tick");
        check(started + RitualSequence.PRELUDE_TICKS == submitted + 1_940, "预约后完整播放1740刻前奏");
        check(started + RitualSequence.BEAM_START_TICK == submitted + 3_260, "延迟200刻后再等153秒发射");
        check(started + RitualSequence.IMPACT_TICK == submitted + 3_266, "实际触地为延迟加3066 tick");
        check(started + RitualSequence.TOTAL_TICKS == submitted + 3_356, "场景清理同步顺延");
        check(schedule.size() == 0 && schedule.pollDue(1_201).isEmpty(), "启动后不会重复出队");
        check(due.get(0).remaining(1_300) == 0, "状态倒计时不出现负数");
    }

    private static void zeroAndLargeDelays() {
        RitualSchedule<String, String> schedule = new RitualSchedule<>();
        schedule.schedule("立即", "零", 50, 0);
        check(schedule.pollDue(50).size() == 1, "零延迟可以当刻出队");
        schedule.schedule("下一刻", "一", 50, 1);
        check(schedule.pollDue(50).isEmpty(), "1 tick不提前");
        check(schedule.pollDue(51).size() == 1, "1 tick准时到期");
        long now = (long) Integer.MAX_VALUE + 1_000;
        schedule.schedule("长延迟", "大值", now, Integer.MAX_VALUE);
        long dueTick = now + (long) Integer.MAX_VALUE;
        check(schedule.entries().get(0).dueTick() == dueTick, "使用long避免int求和溢出");
        check(schedule.pollDue(dueTick - 1).isEmpty(), "最大整数延迟不提前");
        check(schedule.pollDue(dueTick).size() == 1, "最大整数延迟准时触发");
        rejects(() -> schedule.schedule("负值", "拒绝", 0, -1), IllegalArgumentException.class, "拒绝负延迟");
        rejects(() -> schedule.schedule("溢出", "拒绝", Long.MAX_VALUE, 1), ArithmeticException.class, "long溢出不能成为提前触发");
        check(schedule.size() == 0, "无效输入不遗留预约");
    }

    private static void orderingAndOneShot() {
        RitualSchedule<String, String> schedule = new RitualSchedule<>();
        schedule.schedule("晚", "晚", 0, 30);
        schedule.schedule("早一", "早一", 0, 10);
        schedule.schedule("早二", "早二", 0, 10);
        schedule.schedule("以后", "以后", 0, 100);
        var due = schedule.pollDue(50);
        check(due.stream().map(RitualSchedule.Entry::value).toList().equals(List.of("早一", "早二", "晚")),
                "跳过到期刻也会触发，按到期刻排序，同刻保持提交顺序");
        check(schedule.size() == 1 && schedule.contains("以后"), "未到期任务保留");
        check(schedule.pollDue(50).isEmpty(), "同刻再次轮询不会重复启动");
        check(!schedule.contains("早一"), "先释放预约，启动失败也不在下刻重试");
        rejects(() -> due.clear(), UnsupportedOperationException.class, "出队结果不可被外部篡改");
    }

    private static void reservationAndClear() {
        RitualSchedule<Key, String> schedule = new RitualSchedule<>();
        Key overworld = new Key("minecraft:overworld", 1, 64, 2);
        Key nether = new Key("minecraft:the_nether", 1, 64, 2);
        schedule.schedule(overworld, "主世界", 0, 200);
        schedule.schedule(nether, "下界", 0, 200);
        check(schedule.size() == 2, "相同坐标不同维度互不冲突");
        rejects(() -> schedule.schedule(new Key("minecraft:overworld", 1, 64, 2), "重复", 0, 20),
                IllegalArgumentException.class, "相同方块预约不会覆盖既有任务");
        check(schedule.entries().get(0).value().equals("主世界"), "重复预约不能更改原任务");
        var snapshot = schedule.entries();
        check(schedule.removeIf(key -> key.dimension().equals("minecraft:overworld")) == 1, "只取消当前维度");
        check(!schedule.contains(overworld) && schedule.contains(nether), "其他维度保留");
        check(snapshot.size() == 2, "状态查询快照与队列隔离");
        rejects(() -> snapshot.clear(), UnsupportedOperationException.class, "状态查询不能改写队列");
        schedule.schedule(overworld, "重新预约", 1, 1);
        check(schedule.pollDue(2).get(0).value().equals("重新预约"), "取消后立即释放落点预约");
        schedule.clear();
        check(schedule.size() == 0 && schedule.pollDue(1_000).isEmpty(), "停服清除所有待启动任务");
        check(schedule.removeIf(key -> true) == 0, "空队列清除幂等");
    }

    private RitualScheduleTest() { }
}
