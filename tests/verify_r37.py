"""r37特写运镜、描边旋流、强光不透明柱身接线与成品检查；不替代游戏光影实测。"""
from pathlib import Path
from zipfile import ZipFile
import json
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
ASSETS = ROOT / 'src/main/resources/assets/gocdeploy_gocdeploy_gocd/shaders/core'
def code(name): return (JAVA / (name + '.java')).read_text()
path = code('RitualCameraPath')
assert 'satelliteFocus' not in path and 'RitualTimeline.satelliteX' not in path  # r39取消三角小阵特写
assert 'RitualSequence.sceneTop(height) - 100' not in path
assert 'setFov' not in code('client/RitualCameraClient')
assert '落点上方4格' in code('RitualServer')
orbits = code('client/RitualRuneOrbitRenderer')
# r46明确取消黑符文白边；保留黑色普通混合与其它渲染隔离检查。
assert 'outlinedStroke' not in orbits and 'EARTH_OUTLINE_WIDTH' not in orbits
assert '0xFFFFFF' not in orbits
assert 'glow ? 0.075F : RitualRuneOrbits.EARTH_CORE_WIDTH' in orbits
assert '0x000000, false' in orbits
assert 'age -' not in orbits and 'addParticle' not in orbits
render = code('client/RitualRenderer')
types = code('client/RitualRenderTypes')
solid_type = types.split('private static RenderType solidBeam(', 1)[1].split('static final RenderType BEAM_GLOW', 1)[0]
for state in ('opaqueBeamShader', 'NO_TRANSPARENCY', 'COLOR_DEPTH_WRITE', 'LEQUAL_DEPTH_TEST', 'NO_CULL'):
    assert state in solid_type
assert 'solidBeam("goc_purple_beam", MAIN_TARGET)' in types
assert 'solidBeam("goc_compatible_purple_beam", MAIN_TARGET)' in types
assert 'RitualRenderTypes.BEAM_GLOW) return legacy' in code('client/RitualBuffers')
assert 'RitualBeamRenderer.glow(' in render
assert render.index('drawBeam(beam,') < render.index('drawSeal(texture,') < render.index('RitualBeamRenderer.glow(')
for shader in ('opaque_beam', 'beam_glow'):
    config = json.loads((ASSETS / (shader + '.json')).read_text())
    assert config['attributes'] == ['Position', 'Color'] and not config['samplers']
    for stage, suffix in [('vertex', '.vsh'), ('fragment', '.fsh')]:
        assert config[stage] == 'gocdeploy_gocdeploy_gocd:' + shader
        assert (ASSETS / (shader + suffix)).is_file()
    for uniform in config['uniforms']:
        assert len(uniform['values']) == uniform['count']
    assert 'new ResourceLocation(GeneratedMod.MOD_ID, "' + shader + '")' in types
opaque = (ASSETS / 'opaque_beam.fsh').read_text()
assert 'vec4(beamColor, 1.0)' in opaque and 'ColorModulator' not in opaque and 'fog' not in opaque
assert 'blend' not in json.loads((ASSETS / 'opaque_beam.json').read_text())
assert json.loads((ASSETS / 'beam_glow.json').read_text())['blend']['dstrgb'] == '1'
assert "'verifyBeamGeometry'" in (ROOT / 'build.gradle').read_text()
if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        import re
        version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for shader in ('opaque_beam', 'beam_glow'):
            for suffix in ('.json', '.vsh', '.fsh'):
                name = 'assets/gocdeploy_gocdeploy_gocd/shaders/core/' + shader + suffix
                assert jar.read(name) == (ASSETS / (shader + suffix)).read_bytes()
        for name in ('RitualCameraPath', 'RitualRuneOrbits', 'client/RitualBeamRenderer', 'client/RitualRuneOrbitRenderer'):
            assert 'cn/blockforge/generated/gocdeploygocdeploygocd/' + name + '.class' in jar.namelist()
        assert not any('Test.class' in name or name.startswith(('tests/', 'tools/')) for name in jar.namelist())
print('r37专项核验通过：近距离仰视焦点、无描边黑符文、独立不透明无雾柱身、紫辉与原世界渲染隔离。')
