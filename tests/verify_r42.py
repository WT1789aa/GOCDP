"""r42回位生命周期接线、颜色通道与成品核验；不代替游戏多人实测。"""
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
assert 'Map<UUID, ReturnFlight> RETURNS' in server
join = server.split('private static void join(', 1)[1].split('private static void move(', 1)[0]
assert 'now - show.started >= RitualCameraReturn.START_TICK' in join
begin = server.split('private static void beginReturn(', 1)[1].split('public static void tick(', 1)[0]
assert 'WATCHERS.get(player.getUUID())' in begin and 'original.position' in begin
assert 'RitualSequence.TOTAL_TICKS' in begin and 'RitualCameraReturn.between(from, to)' in begin
assert 'setGameMode' not in begin and 'leave(' not in begin
move = server.split('private static void move(', 1)[1].split('private static void send(', 1)[0]
assert 'flight.trip.sample(now - flight.started)' in move and 'pose.y() - player.getEyeHeight()' in move
assert 'setGameMode' not in move
tick = server.split('public static void tick(', 1)[1].split('public static void cancelDimension(', 1)[0]
assert 'now - show.started >= RitualCameraReturn.START_TICK' in tick
assert tick.index('flight.trip.finished(now - flight.started)') < tick.index('move(player, now);') < tick.index('leave(player, true);')
assert 'returning && WATCHERS.isEmpty()' in tick
restore = server.split('private static void restore(', 1)[1].split('@SubscribeEvent', 1)[0]
assert restore.index('player.teleportTo(') < restore.index('player.setGameMode(original.mode)')
assert 'RETURNS.remove(player.getUUID())' in server and server.count('RETURNS.clear()') == 3
assert 'state.returning().sample(state.returnAge() + ticks - received + partial)' in client
assert client.count('RitualCameraReturn.Frame pose = frame(partial);') == 2
# r45追加运镜玩家名单，必须阻止旧版客户端以旧格式解码。
assert 'private static final String PROTOCOL = "10"' in network and 'PROTOCOL::equals, PROTOCOL::equals' in network
assert '!returning.valid()' in network and 'returnAge > returning.duration()' in network
assert 'BEAM_COLOR = 0xDDADFF' in code('RitualFinale')
assert 'BEAM_COLOR = RitualFinale.BEAM_COLOR' in code('RitualGrandSeal')
assert 'NO_TRANSPARENCY' in code('client/RitualRenderTypes')
assert "'verifyCameraPacket'" in (ROOT / 'build.gradle').read_text()
if len(sys.argv) > 1:
    version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualCameraReturn', 'RitualCameraReturn$Frame', 'RitualCameraReturn$Trip',
                     'RitualCameraServer$ReturnFlight', 'RitualCameraPath', 'RitualFinale', 'RitualNetwork$Camera'):
            assert 'cn/blockforge/generated/gocdeploygocdeploygocd/' + name + '.class' in jar.namelist()
        assert not any(n.endswith('Test.class') or n.startswith(('tests/', 'tools/', '.blockforge', 'devkit-examples'))
                       for n in jar.namelist())
print('r42接线检查通过：个人回位、到位后恢复模式、退出与重置清理、网络边界、淡紫发光不透明柱。')
