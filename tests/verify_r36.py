"""r36运镜生命周期、权限隔离和成品检查；游戏内多人及光影观感仍需实测。"""
from pathlib import Path
from zipfile import ZipFile
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
def code(name): return (JAVA / (name + '.java')).read_text()
server, camera = code('RitualServer'), code('RitualCameraServer')
client, network = code('client/RitualCameraClient'), code('RitualNetwork')
assert 'Commands.literal("help")' in server and 'GOC奇术打击' in server
assert 'FloatArgumentType.floatArg(RitualOptions.MIN_HEIGHT, RitualTimeline.MAX_HEIGHT)' in server
assert 'Commands.literal("sky")' not in server and 'Commands.literal("ground")' not in server
assert 'RitualTimeline.sealHeight(' not in server and 'canSeeSky(' not in server
# r49同时取消法阵的维度顶部限制；自选高度范围仍由参数验证保留。
assert 'RitualOptions.height(' in server and 'sealHeight > heightLimit' not in server
assert 'level.getMaxBuildHeight() - position.y - 0.25' not in server
assert 'clearance(' not in server
assert 'pending.height, pending.options' in server  # r39同时保留预约的camera和weather
waiting = server.split('if (delay > 0) {', 1)[1].split('} else {', 1)[0]
assert 'RitualCameraServer.start' not in waiting
start = server.split('private static void start(', 1)[1].split('private static String location(', 1)[0]
assert start.index('RitualCameraServer.busy()') < start.index('ACTIVE.add(')
assert 'if (prepared.camera) RitualCameraServer.start' in start
assert 'RitualCameraServer.tick(server, now)' in server
assert 'RitualCameraServer.cancel(source.getServer(), scene.id)' in server
assert 'RitualCameraServer.cancelDimension' in server
assert 'RitualCameraServer.stop(event.getServer())' in server
assert 'RitualCameraServer.reset()' in server
assert 'new ArrayList<>(level.getServer().getPlayerList().getPlayers())' in camera
assert 'player.connection.teleport(' in camera and 'player.teleportTo(level,' in camera
assert 'player.setGameMode(GameType.SPECTATOR)' in camera
assert 'WATCHERS.remove(player.getUUID())' in camera and 'OPTED_OUT.add(player.getUUID())' in camera
assert 'if (!player.isSpectator() || !player.isAlive())' in camera and 'leave(player, player.isSpectator())' in camera
assert 'if (restoreMode)' in camera and 'player.setGameMode(original.mode)' in camera
assert 'player.getPersistentData().put(RETURN_TAG, original.save())' in camera
assert 'ReturnPoint.load(data.getCompound(RETURN_TAG))' in camera
for name in ('login', 'logout', 'dimension', 'clonePlayer', 'respawn'):
    assert 'public static void ' + name + '(' in camera
assert 'RitualCameraReturn.START_TICK' in camera
assert 'RitualSequence.IMPACT_TICK + RitualTimeline.FLASH_TICKS' in code('RitualCameraReturn')
assert 'Math.min(RitualSequence.TOTAL_TICKS - 1' in camera
assert 'client' not in camera.split('import net.minecraft', 1)[1].split('/**', 1)[0]
assert 'new Marker(EntityType.MARKER, world)' in client and 'addFreshEntity(' not in client
assert 'mc.options.setCameraType(previousType)' in client
assert 'mc.setCameraEntity(mc.player)' in client
assert 'event.getInput()' in client and 'input.leftImpulse = input.forwardImpulse = 0' in client
assert 'input.jumping = input.shiftKeyDown = false' in client
assert 'mc.screen != null' in client and 'keyInventory.matches' in client
assert 'ticks - received > 100' in client and 'Math.min(25,' in client
assert 'EventPriority.HIGH' in client and 'event.setYaw(pose.yaw())' in client
assert '.fov()' not in client and 'setFov' not in client
inventory = code('client/RitualCameraInventoryScreen')
assert 'slot < 41' in inventory and 'renderTooltip(font, hovered' in inventory
assert 'sendToServer' not in inventory and 'extends Screen' in inventory
assert 'private static final String PROTOCOL = "9"' in network  # r45增加运镜玩家名单
assert 'CHANNEL.registerMessage(3, Camera.class' in network
assert 'Camera::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT)' in network
assert 'RitualNetwork.cameraReceiver = RitualCameraClient::accept' in code('client/RitualClient')
assert 'cinematic ? 1 :' in code('client/RitualRenderer')
assert 'RitualCameraServer.watching(player, scene.id)' in server
if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        import re
        version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualOptions', 'RitualCameraPath', 'RitualCameraServer', 'RitualNetwork$Camera',
                     'client/RitualCameraClient', 'client/RitualCameraInventoryScreen'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        assert not any('Test.class' in name or name.startswith(('.blockforge', 'tests/', 'tools/')) for name in jar.namelist())
print('r36接线检查通过：新语法与高度、全服单轨运镜、退出恢复、断线保护、只读物品栏、网络隔离及原渲染保护。')
