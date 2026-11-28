package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.HashMap;
import java.util.Map;

/** 天气占用与昼夜时钟分离；不变天的仪式不能延长或清除其他天气。 */
public final class RitualWeather<K> {
    public enum Change { START, HOLD, RELEASE, NONE }
    private final Map<K, Long> deadlines = new HashMap<>();
    private boolean controlling;

    public void start(K id, long now, boolean enabled) {
        if (enabled) deadlines.putIfAbsent(id, Math.addExact(now, RitualSequence.IMPACT_TICK));
    }
    public void remove(K id) { deadlines.remove(id); }
    public void clear() { deadlines.clear(); }
    public Change tick(long now) {
        deadlines.entrySet().removeIf(entry -> entry.getValue() <= now);
        boolean active = !deadlines.isEmpty();
        Change change = active ? (controlling ? Change.HOLD : Change.START)
                : (controlling ? Change.RELEASE : Change.NONE);
        controlling = active;
        return change;
    }
    public void reset() { deadlines.clear(); controlling = false; }
}
