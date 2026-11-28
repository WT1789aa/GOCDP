"""r50新效果接线、旧内层逐字保护及安装包核验。"""
from pathlib import Path
from zipfile import ZipFile
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
def code(name):
    return (JAVA / (name + '.java')).read_text(encoding='utf-8')
def method(text, name):
    match = re.search(r'\b(?:public |private |protected )?static [\w<>]+ ' + name + r'\(', text)
    assert match, name
    start = text.index('{', match.start())
    end, depth = start + 1, 1
    while depth:
        depth += (text[end] == '{') - (text[end] == '}')
        end += 1
    return text[match.start():end]

orbits = code('RitualRuneOrbits')
old = subprocess.check_output(['git', 'show', 'HEAD:src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd/RitualRuneOrbits.java'], cwd=ROOT, text=True)
for name in ('satellite', 'earthAnchor', 'airborne', 'earth'):
    assert method(orbits, name) == method(old, name), '原内层动画或小阵轨迹不能被改写：' + name
for constant in ('EARTH_RUNES', 'EARTH_LANES', 'EARTH_CORE_WIDTH', 'EARTH_SPEED', 'EARTH_ANGULAR_SPEED', 'EARTH_START', 'RETURN_START', 'RETURN_END'):
    pattern = r'public static final [\w]+ ' + constant + r' = [^;]+;'
    assert re.search(pattern, orbits).group() == re.search(pattern, old).group()

camera = code('RitualCameraPath')
old_camera = subprocess.check_output(['git', 'show', 'HEAD:src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd/RitualCameraPath.java'], cwd=ROOT, text=True)
# r51授权漩涡景别与新增特写；保留取样、外弧衔接及非漩涡分镜的逐字保护。
for name in ('sample', 'key', 'blends', 'overviewBridge', 'closer'):
    assert method(camera, name) == method(old_camera, name), '原安全衔接逻辑不可变化：' + name
for boundary in ('wide(0, 160', '// 三角形小阵仍不单独特写'):
    end = '// 八层展开另起仰视全景' if boundary == 'wide(0, 160' else '\n        };'
    assert camera.split(boundary, 1)[1].split(end, 1)[0] == old_camera.split(boundary, 1)[1].split(end, 1)[0], '非漩涡分镜不变'

render = code('client/RitualRenderer')
orb_render = code('client/RitualRuneOrbitRenderer')
assert 'RitualRuneOrbitRenderer.convergence(out, pose, visual, age, alpha, camera)' in method(render, 'drawDissolves')
assert 'RitualDissolve.smooth(RitualDissolve.previous(age, 0))' in method(render, 'drawChargeRings')
assert 'RitualConvergence.emitCenter(age, visual.sealHeight, quality, sink)' in code('client/RitualGrandUnfoldRenderer')
assert 'RitualConvergence.START' in method(code('RitualDissolve'), 'previous')
assert 'age <= RitualConvergence.START || age >= RitualConvergence.END' in method(orb_render, 'convergence')
assert 'source <= RitualConvergence.MAIN' in method(orb_render, 'convergence')
assert 'RitualConvergence.mote(age, source, slot,' in orb_render
assert 'Math.max(180, height + RitualTimeline.SCENE_VERTICAL_MARGIN)' in code('RitualSequence')

prelude = render.split('if (age < 0)', 1)[1].split('continue;', 1)[0]
assert prelude.index('RitualRuneOrbitRenderer.earth(') < prelude.index('RitualRuneOrbitRenderer.outerGlow(')
assert 'VertexConsumer outerGlow = BUFFERS.getBuffer(RitualRenderTypes.COLOR)' in prelude
assert 'if (RitualRuneOrbits.outerPurple(slot)) continue;' in method(orb_render, 'earth')
assert 'if (!RitualRuneOrbits.outerPurple(slot)) continue;' in method(orb_render, 'outerGlow')
assert 'RitualRuneOrbits.OUTER_COLOR, true' in method(orb_render, 'outerGlow')
assert 'RitualConfig.PARTICLES.get()' in orb_render and 'case MINIMAL -> 0' in orb_render and 'case DECREASED -> 3' in orb_render
assert 'new Float[RitualRuneOrbits.EARTH_RUNES]' in code('client/RitualClient'), '共享内层地表缓存，不增加外层射线'
for text in (code('RitualConvergence'), orbits, orb_render):
    for forbidden in ('addParticle(', 'createParticle(', 'addFreshEntity(', 'new Random', 'System.currentTimeMillis', 'System.nanoTime'):
        assert forbidden not in text, '固定槽位不能积累世界粒子或依赖墙钟'
server = code('RitualServer')
assert '6480枚' in server and '内层2160枚' in server and '外层4320枚' in server and '540枚暗紫' in server

build = (ROOT / 'build.gradle').read_text()
assert "'verifyConvergence', 'verifyOuterVortex'" in build, '出包时强制专项数值测试'
if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        version = re.search(r"version = '([^']+)'", build).group(1)
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualConvergence', 'RitualConvergence$Mote', 'RitualRuneOrbits', 'client/RitualRuneOrbitRenderer', 'client/RitualGrandUnfoldRenderer'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        assert not any('Test.class' in n or n.startswith(('tests/', 'tools/', '.blockforge')) for n in jar.namelist())
print('r50接线核验通过：原内层逐字保留、彩色符文及中心光效接入、暗紫独立发光、固定槽位与质量档、原清理时序和地表缓存。')
