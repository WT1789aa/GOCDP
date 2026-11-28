package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.HashMap;
import java.util.Map;

/** 纯数值环境时钟：多仪式共用一次向前追赶午夜，不改变游戏刻或仪式年龄。 */
public final class RitualAtmosphere<K> {
    public static final long DAY_TICKS = 24_000;
    public static final long MIDNIGHT_TICK = 18_000;
    public static final long TIME_STEP = 80;
    private final Map<K, Long> deadlines = new HashMap<>();
    private long started;
    private long initialDayTime;
    private long targetDayTime;

    public void start(K id, long now, long dayTime) {
        tick(now);
        if (deadlines.isEmpty()) {
            started = now;
            initialDayTime = dayTime;
            long remaining = Math.floorMod(MIDNIGHT_TICK - Math.floorMod(dayTime, DAY_TICKS), DAY_TICKS);
            targetDayTime = Math.addExact(dayTime, remaining);
        }
        deadlines.putIfAbsent(id, Math.addExact(now, RitualSequence.IMPACT_TICK));
    }

    /** 触地即释放环境占用，而不是等待白屏或法阵残影结束。 */
    public void tick(long now) {
        deadlines.entrySet().removeIf(entry -> entry.getValue() <= now);
    }

    public boolean active() {
        return !deadlines.isEmpty();
    }

    /** 以游戏刻采样，避免原版昼夜推进、睡觉、校时或重复调用叠加加速。 */
    public long dayTime(long now) {
        long elapsed = Math.max(0, now - started);
        long distance = targetDayTime - initialDayTime;
        if (elapsed >= (distance + TIME_STEP - 1) / TIME_STEP) return targetDayTime;
        return initialDayTime + elapsed * TIME_STEP;
    }

    public void remove(K id) {
        deadlines.remove(id);
    }

    public void clear() {
        deadlines.clear();
        started = initialDayTime = targetDayTime = 0;
    }
}
