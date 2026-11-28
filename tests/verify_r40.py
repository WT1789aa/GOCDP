"""r40限定修复命令补全和括号诊断；运行时语义由真实命令树测试覆盖。"""
from pathlib import Path
from zipfile import ZipFile
import subprocess
import sys
import re
from baseline_guard import stable_geometry

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
# r42镜头及协议、r46黑符文旋流有明确新需求，由对应专项回归覆盖。
for name in ('RitualTimeline', 'RitualSequence', 'RitualPrelude',
             'RitualWeather', 'RitualEnvironment',
             'client/RitualRenderer', 'client/RitualBeamRenderer'):
    path = JAVA / (name + '.java')
    baseline = subprocess.check_output(['git', 'show', 'HEAD:' + str(path.relative_to(ROOT))], cwd=ROOT).decode('utf-8')
    assert stable_geometry(path.read_text()) == stable_geometry(baseline), '不应修改演出、天气控制或镜头：' + name
server = (JAVA / 'RitualServer.java').read_text()
assert 'RitualOptionSuggestions.suggest(builder, custom)' in server
assert 'options = hasOptions ? RitualOptions.parse(' in server and ': RitualOptions.DEFAULT' in server
version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
assert 'verifyCommandTree' in (ROOT / 'build.gradle').read_text()
if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualOptions', 'RitualOptionSuggestions', 'RitualServer'):
            assert 'cn/blockforge/generated/gocdeploygocdeploygocd/' + name + '.class' in jar.namelist()
        assert not any(n.endswith('Test.class') or n.startswith(('tests/', 'tools/', '.blockforge', 'devkit-examples'))
                       for n in jar.namelist())
print('r40边界核验通过：补全与解析修复已接线，默认值保留，演出时序与天气控制未改动；r42运镜由新版验证覆盖。')
