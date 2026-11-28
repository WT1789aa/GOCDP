"""r29光影兼容路径、构建留白、阶段隔离及成品检查。"""
from pathlib import Path
from zipfile import ZipFile
import subprocess
import sys
from baseline_guard import stable_geometry

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
client = JAVA / 'client'
renderer = (client / 'RitualRenderer.java').read_text()
buffers = (client / 'RitualBuffers.java').read_text()
types = (client / 'RitualRenderTypes.java').read_text()
focus = (JAVA / 'RitualFocus.java').read_text()
particles = (client / 'RitualClient.java').read_text()
assert 'Stage.AFTER_LEVEL' in renderer and 'Stage.AFTER_PARTICLES' in renderer
assert 'BUFFERS.begin(compatible)' in renderer and 'shaderCompatibleRendering", true' in (JAVA / 'RitualConfig.java').read_text()
assert 'RenderType.entityTranslucentEmissive(ATLAS, false)' in buffers
for key in ('OverlayTexture.NO_OVERLAY', 'LightTexture.FULL_BRIGHT', '.normal(', 'if (++index != 4) return;', 'source.endBatch(type(legacy))'):
    assert key in buffers
assert '(pixel & 0xFF000000) | 0x00FFFFFF' in buffers, '白色符文/紫色光柱复用原透明度，不修改蓝色主阵'
assert 'RitualRenderTypes.FLYING_RUNES' in buffers and 'white ? 255' in buffers
assert 'ResourceManagerReloadListener' in buffers and 'masksReady = false' in buffers
assert 'getTextureManager().register(destination, texture)' in buffers
compat = types.split('static final RenderType COMPAT_COLOR =', 1)[1].split('private RitualRenderTypes()', 1)[0]
assert 'RENDERTYPE_LIGHTNING_SHADER' in compat and 'NO_CULL' in compat and 'COLOR_WRITE' in compat
assert 'PARTICLES_TARGET' not in compat + buffers and 'WEATHER_TARGET' not in compat
assert 'bindWrite' not in buffers + renderer, '不手动覆盖光影帧缓冲'
assert 'RitualGrandUnfoldRenderer.drawFocus(color' in renderer
assert 'RitualFocus.linkClarity(age)' in renderer + particles
assert renderer.count('RitualFocus.runeClarity(') == 2
assert 'RitualFocus.runeClarity(' in particles
assert 'RitualSatelliteStyle.color(index));' in renderer.split('private static void drawLink(', 1)[1]
seal = renderer.split('private static void drawSeal(', 1)[1].split('private static void drawSealGlow(', 1)[0]
assert 'for (' not in seal, '主阵不可继续重叠缩小阵图'
assert 'float baseAlpha = alpha * (1 - transition)' in seal
assert 'baseAlpha /= Math.max(0.001F, 1 - nextAlpha)' in seal
assert '37 + 5 * random.nextDouble()' in particles and 'Math.min(particle.getLifetime(), 16)' in particles
assert 'OMEN_START = RitualTimeline.BUILD_TICKS' in focus and 'OMEN_END = RitualTimeline.GRAND_START_TICK + 44' in focus
for name in ('RitualTimeline', 'RitualSequence', 'RitualPrelude', 'RitualGrandSeal', 'RitualConstruction',
             'RitualAtmosphere'):  # r39天气接管独立变化，交由verify_environment与RitualWeatherTest覆盖
    path = JAVA / (name + '.java')
    old = subprocess.check_output(['git', 'show', 'HEAD:' + str(path.relative_to(ROOT))], cwd=ROOT)
    assert stable_geometry(path.read_text()) == stable_geometry(old.decode()), f'不应改变时间线、原图案或前奏：{name}'
if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        for name in ('RitualFocus', 'client/RitualBuffers', 'client/RitualBuffers$Reload', 'client/RitualBuffers$EmissiveVertices'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        assert '${' not in jar.read('META-INF/mods.toml').decode()
        for texture in ('ritual_atlas.png', 'construction_rune.png'):
            path = f'assets/gocdeploy_gocdeploy_gocd/textures/effect/{texture}'
            assert jar.read(path) == (ROOT / 'src/main/resources' / path).read_bytes()
print('r29专项接线检查通过：原版发光通道、完整顶点、资源重载、双面无深度写入、分段引导、主阵留白、巨阵铺垫及时间线隔离。')
