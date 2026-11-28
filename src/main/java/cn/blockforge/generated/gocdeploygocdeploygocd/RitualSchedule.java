package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** 仅由服务器线程访问的临时预约队列；同一落点只能预约一次。 */
public final class RitualSchedule<K, V> {
    public record Entry<K, V>(K key, V value, long dueTick) {
        public long remaining(long now) {
            return Math.max(0L, dueTick - now);
        }
    }

    private final Map<K, Entry<K, V>> entries = new LinkedHashMap<>();

    public void schedule(K key, V value, long now, int delayTicks) {
        if (delayTicks < 0) throw new IllegalArgumentException("延迟 tick 不能为负数");
        if (entries.containsKey(key)) throw new IllegalArgumentException("该落点已有预约");
        entries.put(key, new Entry<>(key, value, Math.addExact(now, (long) delayTicks)));
    }

    public boolean contains(K key) {
        return entries.containsKey(key);
    }

    public int size() {
        return entries.size();
    }

    /** 先取出再执行，失败也不重试，避免每 tick 重复启动或发送错误。 */
    public List<Entry<K, V>> pollDue(long now) {
        List<Entry<K, V>> due = new ArrayList<>();
        entries.values().removeIf(entry -> {
            if (entry.dueTick() > now) return false;
            due.add(entry);
            return true;
        });
        // 相同到期刻保留提交顺序。
        due.sort(Comparator.comparingLong(Entry::dueTick));
        return List.copyOf(due);
    }

    public List<Entry<K, V>> entries() {
        return List.copyOf(entries.values());
    }

    public int removeIf(Predicate<K> predicate) {
        int before = size();
        entries.keySet().removeIf(predicate);
        return before - size();
    }

    public void clear() {
        entries.clear();
    }
}
