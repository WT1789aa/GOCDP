"""r39改动边界、服务端接线与成品核验；不代替游戏内观感和性能验证。"""
from pathlib import Path
from zipfile import ZipFile
import subprocess
import sys
import re
from baseline_guard import stable_geometry

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
def baseline(path):
    return subprocess.check_output(['git', 'show', 'HEAD:' + str(path.relative_to(ROOT))], cwd=ROOT).decode('utf-8')

# r46授权黑符文数量、速度、张力与去描边；彩色小阵符文及其它演出保持原样。
path = JAVA / 'RitualRuneOrbits.java'
def satellite_body(text):
    return text.split('public static Rune satellite(', 1)[1].split('public static Point earthAnchor(', 1)[0]
assert satellite_body(path.read_text()) == satellite_body(baseline(path))
for name in ('RitualTimeline', 'RitualSequence', 'RitualPrelude', 'RitualAtmosphere', 'client/RitualClient',
             'client/RitualRenderer', 'client/RitualRenderTypes', 'client/RitualBeamRenderer'):
    path = JAVA / (name + '.java')
    current, old = path.read_text(), baseline(path)
    if name == 'client/RitualClient':
        # r49仅授权视觉上界脱离维度顶部；其余客户端行为保持逐字检查。
        old = old.replace('            ceiling = (float) (Minecraft.getInstance().level.getMaxBuildHeight() - origin.y - 0.25);',
                          '            // 仅用场景自身的保守上界留足特效空间，不再读取维度顶部压缩阵面和轨迹。\n'
                          '            ceiling = RitualSequence.sceneTop(sealHeight);')
    assert stable_geometry(current) == stable_geometry(old), '不应修改原时序、昼夜或世界渲染：' + name
camera = (JAVA / 'RitualCameraPath.java').read_text()
assert 'satelliteFocus' not in camera and 'RitualTimeline.satelliteX' not in camera
assert 'shortestAngle' in camera and 'Math.cos(radians) * value.radius' in camera
assert 'TRANSITION_TICKS = 80' in camera and 'NEAR_SHOT_DISTANCE = 85' in camera
server = (JAVA / 'RitualServer.java').read_text()
assert 'prepared.weather' in server and 'pending.options' in server
assert 'new Pending(position, requestedMode, requestedHeight, options,' in server
assert '{[camera:true],[weather:true]}' in server and '{[camera:true],[weather:false]}' in server
assert '17.75秒' in server and '2160枚' in server
version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualCameraPath', 'RitualRuneOrbits', 'RitualOptions', 'RitualWeather', 'RitualWeather$Change',
                     'RitualEnvironment', 'RitualServer', 'RitualServer$Pending'):
            assert 'cn/blockforge/generated/gocdeploygocdeploygocd/' + name + '.class' in jar.namelist()
        assert not any(n.endswith('Test.class') or n.startswith(('tests/', 'tools/', '.blockforge', 'devkit-examples'))
                       for n in jar.namelist())
print('r39专项核验通过：小阵特写移除、近镜弧线过渡、彩色符文保持原样、天气完整传递、原时序与渲染保持。')
