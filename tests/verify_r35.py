"""本轮新增效果、网络、材质与交付核验；不替代实际光影包游戏内验证。"""
from pathlib import Path
from zipfile import ZipFile
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
def code(name):
    return (JAVA / (name + '.java')).read_text()
renderer = code('client/RitualRenderer')
client = code('client/RitualClient')
server = code('RitualServer')
network = code('RitualNetwork')
types = code('client/RitualRenderTypes')
buffers = code('client/RitualBuffers')
orbits = code('client/RitualRuneOrbitRenderer')
assert 'RitualRuneOrbitRenderer.earth(earth, pose, visual, sceneAge, farFade, event.getCamera())' in renderer
assert 'RitualRuneOrbitRenderer.satellites(color, pose, visual, age, farFade, event.getCamera())' in renderer
assert 'case MINIMAL -> 0' in orbits and 'case DECREASED -> 3' in orbits
assert 'RitualConfig.PARTICLES.get()' in orbits
assert 'camera.rotation()' in orbits and '0x000000, false' in orbits
for forbidden in ('createParticle(', 'addParticle(', 'addFreshEntity(', 'disableDepthTest', 'age -'):
    assert forbidden not in orbits, '新增环绕粒子不能留下旧位置碎屑或强制置顶'
earth = types.split('private static RenderType earthRunes(', 1)[1].split('static final RenderType ATLAS_GLOW', 1)[0]
assert 'TRANSLUCENT_TRANSPARENCY' in earth and 'GLOW' not in earth, '黑色必须普通混合，否则完全不可见'
assert 'LEQUAL_DEPTH_TEST' in earth and 'COLOR_WRITE' in earth
assert 'level.hasChunkAt(' in client and 'level.clip(new ClipContext' in client
assert 'earthGround[slot] = height' in client and 'Float.isFinite(ground)' in orbits
assert 'COMPAT_EARTH_RUNES' in buffers and 'COMPAT_PURPLE_BEAM' in buffers
assert 'legacy == RitualRenderTypes.ATLAS_GLOW' in buffers
assert 'drawSealGlow(glow, pose, visual, age, farFade)' in renderer
assert 'RitualTimeline.previousSealsAlpha(age) <= 0' in renderer
assert renderer.index('drawBeam(beam, pose, visual, age, farFade)') < renderer.index('drawSeal(texture, pose, visual, age, farFade)'), '实心柱先写深度'
assert 'RitualNetwork.tremorReceiver = RitualClient::tremors' in client
assert 'NetworkDirection.PLAY_TO_CLIENT' in network.split('CHANNEL.registerMessage(2,', 1)[1]
assert 'count < 0 || count > 16' in network.split('public record Tremors', 1)[1]
sync = server.split('private static void sync(ServerPlayer player)', 1)[1].split('@SubscribeEvent', 1)[0]
tremor_sync = sync.split('List<RitualNetwork.Scene> visible', 1)[0]
assert 'scene.dimension.equals' not in tremor_sync and 'sceneDistanceSquared' not in tremor_sync
assert 'age >= RitualFinale.SHAKE_START && age < RitualFinale.SHAKE_END' in tremor_sync
assert 'new RitualNetwork.Tremors(List.copyOf(tremors))' in tremor_sync
assert 'age == RitualFinale.SHAKE_END' in server, '精确停止边界须立即同步空快照'
assert 'syncAll(source.getServer())' in server.split('private static int clear(', 1)[1]
shake = client.split('public static void shake(', 1)[1].split('private static float distanceVolume(', 1)[0]
shake = re.sub(r'//[^\n]*', '', shake)
assert 'Math.max(gentle, RitualFinale.shakeStrength' in shake
assert '0.12F * gentle' in shake and '0.18F * gentle' in shake and '0.22F * gentle' in shake
assert 'RitualTimeline.shockStrength(elapsed)' in shake, '落地原震荡仍保留'
assert 'SCENES' not in shake and 'hideGui' not in shake and 'distance' not in shake
assert 'ticks - clock.received() <= 100' in shake and 'Math.min(25,' in client
assert 'TREMORS.clear()' in client.split('public static void logout(', 1)[1]
assert 'TREMORS' not in client.split('private static void clear()', 1)[1], '切维度不能丢弃全服轻震快照'
assert 'Commands.literal("gocdepoly")' not in server
assert 'Commands.literal("gocdeploy")' in server and 'Commands.literal("goctimedeploy")' in server
if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualRuneOrbits', 'RitualFinale', 'RitualNetwork$Tremors', 'RitualNetwork$Tremor', 'client/RitualRuneOrbitRenderer'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        assert not any('Test.class' in name or name.startswith(('.blockforge', 'tests/', 'tools/')) for name in jar.namelist())
print('r35接线检查通过：黑色普通混合、固定环绕符文、实地升降、不透明纯紫柱、全服轻震、发光与原矩阵隔离。')
