package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.*;

/** Java 8 的不可变列表快照，保持原数值缓存不被修改。 */
public final class LegacyCollections {
    @SafeVarargs public static <T> List<T> of(T... values) {
        return Collections.unmodifiableList(new ArrayList<T>(Arrays.asList(values)));
    }
    public static <T> List<T> copyOf(Collection<? extends T> values) {
        return Collections.unmodifiableList(new ArrayList<T>(values));
    }
    private LegacyCollections() { }
}
