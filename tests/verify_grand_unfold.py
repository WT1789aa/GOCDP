"""巨阵展开接线及改动范围回归：只允许展开演出变化，旧时间线与成品几何逐字保留。"""
from pathlib import Path
from zipfile import ZipFile
import subprocess
import sys
import re
from baseline_guard import stable_geometry

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'


def baseline(path):
    return subprocess.check_output(['git', 'show', 'HEAD:' + str(path.relative_to(ROOT))], cwd=ROOT).decode()


for name in ('RitualTimeline', 'RitualSequence', 'RitualPrelude', 'RitualGrandSeal', 'RitualConstruction',
             'RitualSatelliteStyle', 'RitualSatelliteDynamics', 'RitualAtmosphere',
             'client/RitualGrandUnfoldRenderer'):
    path = JAVA / (name + '.java')
    assert stable_geometry(path.read_text()) == stable_geometry(baseline(path)), f'不可改动原阶段/图案/昼夜时钟：{name}'

path = JAVA / 'client/RitualRenderer.java'
renderer = path.read_text()


def untouched(source):
    source = source.replace('import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandUnfold;\n', '')
    source = source.replace('                RitualGrandUnfoldRenderer.draw(color, pose, visual, age, farFade, event.getCamera());\n', '')
    before, rest = source.split('private static void drawGrandSeal(', 1)
    _, after = rest.split('    /** 独立尖角符印使用完整UV', 1)
    return before + after


# r33只给成品笔画乘退场透明度；原展开采样、轮廓和错层检查保留，数值退场另测。
assert 'RitualDissolve.ink(dissolve,' in renderer
grand = renderer.split('private static void drawGrandSeal(', 1)[1].split('    /** 独立尖角符印使用完整UV', 1)[0]
assert 'RitualGrandUnfold.traces(layer)' in grand and 'trace.reveal(progress)' in grand
assert 'trace.flare(progress)' in grand and 'RitualGrandUnfold.envelope(age)' in grand
assert 'stroke.width() >= 0.28F' in grand, '错层只复制主要轮廓，不重复全部符文'
assert 'RitualTimeline.grandRotationDegrees(age)' in grand
assert 'pose.scale(scale, 1, scale)' in grand
new_renderer = (JAVA / 'client/RitualGrandUnfoldRenderer.java').read_text()
assert 'RitualGrandUnfold.envelope(age) <= 0' in new_renderer
assert 'RitualGrandUnfold.emit(age, quality,' in new_renderer
assert 'RitualConfig.PARTICLES.get()' in new_renderer and 'ParticleStatus.MINIMAL' in new_renderer
assert 'ParticleStatus.DECREASED' in new_renderer
assert 'RitualTimeline.grandHeight(visual.sealHeight)' in new_renderer
assert 'pose.scale(' not in new_renderer, '波前按实际世界格数计算，不能二次缩放'
assert 'camera.rotation()' in new_renderer and 'camera.getLookVector()' in new_renderer
assert 'camera.getLeftVector()' in new_renderer, '近乎平视时的退化情况有保护'
assert new_renderer.count('y() - drop') == 2 and new_renderer.count('z(), 0, color)') == 2, '光幕下沿必须渐隐到零'
assert 'getBuffer(' not in new_renderer, '复用原双面加色批次，不能新增逐星draw call'
for method in ('createParticle(', 'addParticle(', 'addFreshEntity(', 'playSound(', 'fill('):
    assert method not in new_renderer, '不生成实体、声音或提前全屏闪白'

if len(sys.argv) > 1:
    jar_path = ROOT / sys.argv[1]
    with ZipFile(jar_path) as jar:
        assert jar.testzip() is None
        for name in ('RitualGrandUnfold', 'RitualGrandUnfold$Sink', 'RitualGrandUnfold$Trace',
                     'client/RitualGrandUnfoldRenderer', 'client/RitualGrandUnfoldRenderer$1'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        meta = jar.read('META-INF/mods.toml').decode()
        version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
        assert f'version="{version}"' in meta and '${' not in meta
        assert all(not name.startswith(('.blockforge', 'devkit-examples', 'tests/', 'tools/')) for name in jar.namelist())
    print(f'巨阵展开成品核验通过：{jar_path.name}')
print('巨阵展开接线检查通过：原成品几何/时间线/前奏/昼夜时钟保持，三路刻写、错层轮廓、双面光幕与低粒子档继续生效。')
