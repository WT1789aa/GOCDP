"""r45服务端名单生命周期、客户端渲染接线与成品检查；不替代多人游戏实测。"""
from pathlib import Path
from zipfile import ZipFile
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
def code(name): return (JAVA / (name + '.java')).read_text()
server = code('RitualCameraServer')
client = code('client/RitualCameraClient')
network = code('RitualNetwork')
assert 'WATCHERS.keySet()));' in server
assert 'syncedWatchers = Set.copyOf(WATCHERS.keySet())' in server
assert 'if (syncedWatchers.equals(WATCHERS.keySet())) return' in server
start = server.split('public static void start(', 1)[1].split('private static void join(', 1)[0]
assert start.index('join(player, now)') < start.index('syncWatchers(')
login = server.split('public static void login(', 1)[1].split('@SubscribeEvent', 1)[0]
assert login.index('join(player,') < login.index('syncWatchers(')
tick = server.split('public static void tick(', 1)[1].split('public static void cancelDimension(', 1)[0]
assert tick.index('WATCHERS.remove(id)') < tick.index('syncWatchers(server, now)')
assert tick.index('leave(player, true)') < tick.index('syncWatchers(server, now)')
leave = server.split('private static void leave(', 1)[1].split('private static void restore(', 1)[0]
assert 'WATCHERS.remove(player.getUUID())' in leave and 'new RitualNetwork.Camera(show.id, show.dimension.location(), null)' in leave
for method in ('logout', 'dimension', 'respawn'):
    body = server.split('public static void ' + method + '(', 1)[1].split('@SubscribeEvent', 1)[0]
    assert 'leave(player,' in body
assert server.count('WATCHERS.clear(); syncedWatchers = Set.of();') == 2
assert 'public Camera { watchers = Set.copyOf(watchers); }' in network
assert 'return viewerActive && scene != null && watchers.contains(player)' in network
assert 'count > buffer.readableBytes() / 16' in network
assert 'scene == null && count != 0' in network
assert '!watchers.add(buffer.readUUID())' in network
assert 'PROTOCOL = "10"' in network
assert '@SubscribeEvent(priority = EventPriority.HIGHEST)\n    public static void hideCameraPlayers(RenderPlayerEvent.Pre event)' in client
assert 'state.hidesPlayer(active(), event.getEntity().getUUID())) event.setCanceled(true)' in client
assert 'ticks - received <= 100' in client
assert 'state = null; anchor = null; world = null; previousType = null;' in client
assert 'LoggingOut event) { clear(); ticks = 0; }' in client
assert 'player.setInvisible' not in server and 'player.setInvisible' not in client
assert 'setFov' not in client
if len(sys.argv) > 1:
    version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualCameraPath', 'RitualCameraServer', 'RitualNetwork$Camera', 'client/RitualCameraClient'):
            assert 'cn/blockforge/generated/gocdeploygocdeploygocd/' + name + '.class' in jar.namelist()
        assert not any(n.endswith('Test.class') or n.startswith(('tests/', 'tools/', '.blockforge', 'devkit-examples'))
                       for n in jar.namelist())
print('r45接线检查通过：名单变更即时同步、回位期间互相隐藏、个人退出及断线清理、不影响非运镜玩家、不改隐身状态和FOV。')
