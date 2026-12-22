"""检查服务器环境接线与成品；数值状态机由 RitualAtmosphereTest 单独验证。"""
from pathlib import Path
from zipfile import ZipFile
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
server = (JAVA / 'RitualServer.java').read_text(encoding='utf-8')
environment = (JAVA / 'RitualEnvironment.java').read_text(encoding='utf-8')
clock = (JAVA / 'RitualAtmosphere.java').read_text(encoding='utf-8')
start = server.split('private static void start(', 1)[1].split('private static String location(', 1)[0]
assert 'RitualEnvironment.start(level.getServer(), id, started, prepared.weather);' in start
assert 'RitualOptions options, UUID requester' in server
assert 'new Active(id,' in start
waiting = server.split('if (delay > 0) {', 1)[1].split('} else {', 1)[0]
assert 'RitualEnvironment' not in waiting, '预约期间不能提前变天'
assert 'requestedMode, requestedHeight, options,' in waiting
assert 'pending.height, pending.options)' in server
assert 'options.camera(), options.weather()' in server
assert 'WEATHER.start(id, started, weather);' in environment
assert 'WEATHER.remove(id);' in environment
assert 'WEATHER.clear();' in environment and 'WEATHER.reset();' in environment
assert 'case NONE -> { }' in environment
assert 'case RELEASE -> {' in environment
release = environment.split('private static void release(', 1)[1].split('private static void setWeatherVisuals(', 1)[0]
assert 'setWeatherParameters' not in release and 'setWeatherVisuals(server' not in release, '昼夜释放不能顺带清除天气'
clear = server.split('private static int clear(', 1)[1].split('@SubscribeEvent', 1)[0]
assert 'RitualEnvironment.remove(scene.id);' in clear
assert clear.index('if (!scene.dimension.equals') < clear.index('RitualEnvironment.remove')
assert 'RitualEnvironment.tick(source.getServer(), source.getServer().overworld().getGameTime());' in clear
assert 'RitualEnvironment.tick(server, now);' in server
assert 'public static void stopping(ServerStoppingEvent event)' in server
assert 'RitualEnvironment.stop(event.getServer());' in server
assert 'RitualEnvironment.reset();' in server.split('public static void stopped(', 1)[1]
assert 'Math.addExact(now, RitualSequence.IMPACT_TICK)' in clock
assert 'entry.getValue() <= now' in clock
assert 'server.overworld().getDayTime()' in environment
assert 'level.setDayTime(dayTime);' in environment
assert 'level.getGameTime(), dayTime, false' in environment
assert 'GameRules.RULE_DAYLIGHT' in environment
assert 'setWeatherParameters(0, RitualSequence.IMPACT_TICK + 20, true, true)' in environment
assert 'setWeatherParameters(CLEAR_WEATHER_TICKS, 0, false, false)' in environment
assert 'if (controlling) release(server);' in environment
assert 'level.setRainLevel(strength);' in environment and 'level.setThunderLevel(strength);' in environment
for packet in ('START_RAINING', 'STOP_RAINING', 'RAIN_LEVEL_CHANGE', 'THUNDER_LEVEL_CHANGE'):
    assert f'ClientboundGameEventPacket.{packet}' in environment
assert 'if (!level.dimensionType().hasSkyLight()) continue;' in environment
assert 'setGameTime' not in server + environment
assert '.getRule(' not in environment, '不能修改用户游戏规则'
assert 'addFreshEntity' not in environment, '不额外生成真实闪电'
assert 'net.minecraft.client' not in environment

if len(sys.argv) > 1:
    jar_path = ROOT / sys.argv[1]
    with ZipFile(jar_path) as jar:
        assert jar.testzip() is None
        version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualAtmosphere', 'RitualEnvironment', 'RitualServer'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
    print(f'环境成品核验通过：{jar_path.name}')
print('环境接线检查通过：实际启动才变天、午夜逐刻同步、触地/清除/停服回收，原游戏时钟与游戏规则不改写。')
