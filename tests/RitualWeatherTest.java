import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualWeather.Change;

public final class RitualWeatherTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) {
        var weather = new RitualWeather<String>();
        weather.start("关闭", 0, false);
        check(weather.tick(0) == Change.NONE, "false启动不写天气");
        check(weather.tick(RitualSequence.IMPACT_TICK) == Change.NONE, "false触地不清除原天气");
        weather.remove("关闭");
        check(weather.tick(4000) == Change.NONE, "false清除不写天气");
        weather.start("雷暴一", 5000, true);
        check(weather.tick(5000) == Change.START, "true实际启动即雷暴");
        check(weather.tick(5001) == Change.HOLD, "true持续保留雷暴");
        weather.start("雷暴二", 5100, true);
        weather.start("旁观天气", 5200, false);
        check(weather.tick(5000 + RitualSequence.IMPACT_TICK) == Change.HOLD, "等待最后一场true触地");
        check(weather.tick(5100 + RitualSequence.IMPACT_TICK) == Change.RELEASE, "false不延长雷暴");
        check(weather.tick(5200 + RitualSequence.IMPACT_TICK) == Change.NONE, "只释放一次");
        weather.start("取消一", 9000, true);
        weather.start("取消二", 9000, true);
        check(weather.tick(9000) == Change.START, "再次接管");
        weather.remove("取消一");
        check(weather.tick(9001) == Change.HOLD, "取消其中一场不清雷暴");
        weather.remove("取消二");
        check(weather.tick(9001) == Change.RELEASE, "最后一场取消才清雷暴");
        weather.start("停服", 10000, true);
        check(weather.tick(10000) == Change.START, "停服用例启动");
        weather.clear();
        check(weather.tick(10000) == Change.RELEASE, "停服需要释放已接管天气");
        weather.reset();
        check(weather.tick(0) == Change.NONE, "新世界不保留天气状态");
        weather.start("不变天停服", 0, false);
        weather.clear();
        check(weather.tick(1) == Change.NONE, "仅false时停服也不改天气");
        System.out.println("天气状态机通过：默认接管、关闭不写、混合重叠、触地、取消、停服与重置。");
    }
}
