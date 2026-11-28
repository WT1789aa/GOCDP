"""r33退场覆盖、粒子不积累、兼容路径与成品接线检查。"""
from pathlib import Path
from zipfile import ZipFile
import subprocess
import re
import sys
from baseline_guard import stable_geometry

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'

def code(name):
    return (JAVA / (name + '.java')).read_text()

def baseline(name):
    return subprocess.check_output(['git', 'show', 'HEAD:' + (JAVA / (name + '.java')).relative_to(ROOT).as_posix()], cwd=ROOT, text=True)

def method(text, name):
    found = re.search(r'\b(?:private |public |protected )?static [\w<>]+ ' + name + r'\(', text)
    assert found, name
    begin = text.index('{', found.start())
    level = 1
    end = begin + 1
    while level:
        level += (text[end] == '{') - (text[end] == '}')
        end += 1
    return text[found.start():end]

renderer = code('client/RitualRenderer')
client = code('client/RitualClient')
prelude = code('client/RitualPreludeRenderer')
effect = code('client/RitualDissolveRenderer')
# 保留未授权改动区域，不把旧版「所有演出不可改」断言简单删掉。
# r35授权光柱重做，其他旧演出仍逐方法比较。
for name in ('drawFragments', 'drawBeamRings', 'drawRuneStreams',
             'drawEtchingGlyphs', 'drawSatelliteGlyphs', 'drawChargeRings', 'drawChannelCenter',
             'drawRuneTrails', 'drawLink', 'render', 'resetFrame'):
    assert stable_geometry(method(renderer, name)) == stable_geometry(method(baseline('client/RitualRenderer'), name)), f'原流程被改写：{name}'
for name in ('drawRune', 'sparks', 'halo', 'trail', 'line', 'vertex'):
    assert method(prelude, name).replace('private static', 'static') == method(baseline('client/RitualPreludeRenderer'), name).replace('private static', 'static'), f'前奏原演出被改写：{name}'
for name in ('RitualTimeline', 'RitualSequence', 'RitualPrelude', 'RitualGrandSeal', 'RitualGrandUnfold',
             'RitualSatelliteStyle', 'RitualSatelliteDynamics', 'RitualConstruction', 'client/RitualWorldFrame'):
    assert stable_geometry(code(name)) == stable_geometry(baseline(name)), f'时间 图案及世界矩阵不应改变：{name}'
# r35新增全服轻震、实心柱深度及发光批次，分别在verify_r35验证接线与边界。
local_particles = method(client, 'satelliteParticles')
assert 'satelliteConstructionParticle(' not in local_particles
assert 'SATELLITE_DUST' not in client and 'double helix' not in local_particles
assert 'Math.min(particle.getLifetime(), 8)' in method(client, 'satelliteConstructionParticle')
assert 'age >= RitualTimeline.GRAND_COMPLETE_TICK' in method(client, 'particles')
motes = method(renderer, 'drawSatelliteMotes')
assert 'quality == ParticleStatus.DECREASED ? 2 : 6' in motes
assert 'RitualConfig.PARTICLES.get()' in motes and 'ParticleStatus.MINIMAL' in motes
for sample in ('satelliteX(age, index)', 'satelliteZ(age, index)', 'satelliteHeight(age, index)', 'rotation(age, index)'):
    assert sample in motes, '固定光点须绑定同帧阵面，不能留在旧世界位置'
assert 'age -' not in motes
assert 'new Quaternionf().rotationY(-rotation).mul(camera.rotation())' in motes
assert 'new Quaternionf().rotationY(-localRotation).mul(camera.rotation())' in effect
for source in (effect, motes, method(renderer, 'drawDissolves')):
    for forbidden in ('createParticle(', 'addParticle(', 'addFreshEntity(', 'getBuffer(', 'endBatch(', 'new Random', 'disableDepthTest'):
        assert forbidden not in source, '新效果不能累积世界粒子 新建材质批次或破坏深度'
convergence = code('RitualConvergence')
assert 'paths.get(slot % paths.size()).sample(phase)' in convergence, 'r50小阵符文从原路径采样，不能从空白圆盘生成'
assert 'RitualRuneOrbitRenderer.convergence(out, pose, visual, age, alpha, camera)' in renderer
assert 'i <= segments' in effect, '前奏与巨阵退场仍保留原轮廓细分'
assert 'Math.max(-dropRoom, mote.y())' in effect, '低空星屑不得跌到落点下方'
assert 'RitualDissolve.prelude(age, seal)' in prelude and 'drawDissolves(out, pose,' in prelude
assert 'RitualDissolve.previous(age, index)' in renderer and 'RitualDissolve.grand(age)' in renderer
assert 'dissolvingSeal(out, pose.last().pose(), alpha, dissolve)' in renderer
disintegration = code('client/RitualDisintegrationRenderer')
assert 'RitualDisintegrationRenderer.main(out, matrix, alpha, progress)' in method(renderer, 'dissolvingSeal'), '实际渲染共用被测试的实现'
assert 'RitualDisintegration.ink(' in method(disintegration, 'main'), '完整贴图按片退场'
assert 'RitualDisintegration.offset(' in method(disintegration, 'main'), '主阵有实际空间解离'
assert 'offset.y()' in method(disintegration, 'dissolveVertex'), '顶点必须应用抬升，不仅淡出'
assert 'RitualDissolve.ink(dissolve,' in method(renderer, 'drawGrandSeal'), '巨阵笔画有序退场'
assert 'RitualDissolve.pulse(phase)' in effect and 'RitualDissolve.moteCount(radius)' in effect
assert 'ParticleStatus.MINIMAL' in effect and 'ParticleStatus.DECREASED' in effect
assert 'RitualConfig.PARTICLES.get()' in effect
assert 'drawDissolves(color, pose, visual, age, farFade, event.getCamera())' in renderer
assert 'drawSatelliteMotes(color, pose, visual, age, farFade, event.getCamera())' in renderer
if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualDissolve', 'client/RitualDissolveRenderer', 'client/RitualRenderer', 'client/RitualPreludeRenderer'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        assert not any('Test.class' in name for name in jar.namelist())
print('r33接线检查通过：全阶段退场 固定星点 无遗留碎屑 原时长 原打击 原世界矩阵与兼容材质保持。')
