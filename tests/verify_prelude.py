"""前奏接线、原流程隔离与成品核验；只读git基线，不修改仓库状态。"""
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


# 原数值/几何/着色器全部保留，原流程通过统一年龄换算顺延。
for name in ('RitualTimeline', 'RitualConstruction', 'RitualSatelliteStyle', 'RitualSatelliteDynamics', 'RitualGrandSeal'):
    path = JAVA / (name + '.java')
    assert stable_geometry(path.read_text()) == stable_geometry(baseline(path)), f'后续原时序或图案被改写：{name}'
renderer_path = JAVA / 'client/RitualRenderer.java'
renderer = renderer_path.read_text()
old_renderer = baseline(renderer_path)
# 逐方法隔离不可改动的光柱、打击与前奏，主阵演出由r29专项测试覆盖。
def without_grand(source):
    before, rest = source.split('private static void drawGrandSeal(', 1)
    _, after = rest.split('    /** 独立尖角符印使用完整UV', 1)
    return before + after

# r29授权主阵引导与构建变化；原光柱、爆散几何不得受影响。
# r35光柱重做；爆散和流环仍维持原参数。
for begin, end in (('drawFragments', 'drawChargeRings'), ('drawBeamRings', 'drawSatellite')):
    section = lambda text: text.split('private static void ' + begin + '(', 1)[1].split('private static void ' + end + '(', 1)[0]
    assert section(renderer) == section(old_renderer), f'光柱/冲击几何不可修改：{begin}'
client_path = JAVA / 'client/RitualClient.java'
client = client_path.read_text()
old_client = baseline(client_path)
impact_section = lambda text: text.split('private static void impactParticles(', 1)[1].split('public static void shake(', 1)[0]
assert impact_section(client) == impact_section(old_client), '冲击粒子、声音与白屏仍逐字保持'
ambient_section = lambda text: text.split('private static float distanceVolume(', 1)[1].split('public static void logout(', 1)[0]
assert ambient_section(client) == ambient_section(old_client), '环境音仍逐字保持'
assert 'float age = RitualSequence.originalAge(sceneAge);' in renderer
assert renderer.index('if (age < 0)') < renderer.index('drawSeal(texture,')
assert 'RitualPreludeRenderer.draw(' in renderer and 'continue;' in renderer.split('if (age < 0)', 1)[1].split('VertexConsumer texture', 1)[0]
assert 'if (age >= 0) particles(mc, visual, age, count);' in client
assert 'return RitualSequence.originalAge(sceneAge(partial));' in client
assert 'previousAge = RitualSequence.originalAge(scene.age());' in client
assert 'origin.y + RitualSequence.sceneTop(sealHeight)' in client
assert 'RitualSequence.sceneDistanceSquared' in client
server = (JAVA / 'RitualServer.java').read_text()
assert 'RitualTimeline.IMPACT_TICK' not in server
assert 'age >= RitualSequence.IMPACT_TICK && IMPACT_SENT.add(scene.id)' in server
assert server.count('RitualSequence.alive(') == 2
assert 'RitualSequence.sceneDistanceSquared' in server
assert 'age == RitualSequence.PRELUDE_TICKS' in server
assert '第153.3秒触地' in server
assert '符文星云停驻' in server
network = (JAVA / 'RitualNetwork.java').read_text()
assert '!RitualSequence.alive(scene.age)' in network, '网络校验必须接受完整3156刻场景，不能提前断开'
assert 'private static final String PROTOCOL = "9";' in network, '新增运镜玩家名单的运镜包须拒绝旧客户端'
assert 'RitualSequence.IMPACT_TICK' in (JAVA / 'RitualAtmosphere.java').read_text()
assert 'RitualSequence.IMPACT_TICK + 20' in (JAVA / 'RitualEnvironment.java').read_text()
prelude_renderer = (JAVA / 'client/RitualPreludeRenderer.java').read_text()
seal_render = prelude_renderer.split('for (RitualPrelude.Seal seal : RitualPrelude.seals(age)) {', 1)[1].split('boolean enabled', 1)[0]
transforms = ('pose.translate(0, seal.height(), 0);', 'pose.mulPose(Axis.XP.rotationDegrees(90));',
              'pose.mulPose(Axis.ZP.rotation(seal.rotation()));', 'pose.scale(seal.radius(), seal.radius(), 1);')
assert all(step in seal_render for step in transforms), '所有前奏阵面都必须水平且同X/Z圆心'
assert [seal_render.index(step) for step in transforms] == sorted(seal_render.index(step) for step in transforms), '先定位高度、转为XZ水平面，再在阵面内自转和缩放'
assert seal_render.count('pose.mulPose(') == 2 and 'camera.rotation()' not in seal_render, '阵面固定水平，不能朝向镜头或倾斜'
render_types = (JAVA / 'client/RitualRenderTypes.java').read_text()
color_type = render_types.split('static final RenderType COLOR =', 1)[1].split('private RitualRenderTypes()', 1)[0]
assert '.setCullState(NO_CULL)' in color_type, '水平阵面从上方和下方都可见'
assert 'FLYING_RUNES' not in prelude_renderer, '八色符文不能误用固定白色着色器'
assert 'camera.rotation()' in prelude_renderer, '符文正对镜头而非法阵跟随镜头'
assert 'RitualConfig.PARTICLES.get()' in prelude_renderer and 'ParticleStatus.MINIMAL' in prelude_renderer
assert 'setLifetime' not in prelude_renderer and 'addFreshEntity' not in prelude_renderer, '确定性符文不累积实体或粒子'
assert 'if (enabled && stride <= 3) {' in prelude_renderer, '光晕和星屑必须遵守粒子配置'
assert 'segment <= (stride == 1 ? 3 : 1)' in prelude_renderer, '降低粒子档同步缩短拖尾'
assert 'camera.getLookVector()' in prelude_renderer and 'camera.getLeftVector()' in prelude_renderer, '拖尾需要三维朝向与退化保护'
assert 'tail.arrived()) break;' in prelude_renderer, '循环重启不能跨旧落点连闪线'
assert 'RitualPrelude.spark(age, i)' in prelude_renderer and 'RitualPrelude.halos(age)' in prelude_renderer
assert 'RitualPrelude.arrivalGlow(' in prelude_renderer, '抵达星芒接入实际渲染'
prelude = (JAVA / 'RitualPrelude.java').read_text()
assert 'p >= 1 ? RitualSatelliteStyle.color(slot % RitualTimeline.SATELLITE_COUNT) : color(slot / 8)' in prelude, '抵达按目的地配色，飞行仍八色'
assert '0–15秒' in server and '20–42秒' in server and '等待10秒' in server and '52–54秒' in server, '指令说明使用新时间轴'
shader_root = ROOT / 'src/main/resources/assets/gocdeploy_gocdeploy_gocd/shaders/core'
# r37仅新增独立柱身与外辉着色器；原有符文的五份着色资源仍逐字保护。
for name in ('flying_rune.vsh', 'flying_rune.fsh', 'flying_rune.json', 'etching_rune.fsh', 'etching_rune.json'):
    path = shader_root / name
    assert path.read_bytes() == baseline(path).encode(), '原有着色器不修改'
if len(sys.argv) > 1:
    jar_path = ROOT / sys.argv[1]
    with ZipFile(jar_path) as jar:
        assert jar.testzip() is None
        for name in ('RitualPrelude', 'RitualPrelude$Stroke', 'RitualPrelude$Seal', 'RitualPrelude$Rune', 'RitualPrelude$Spark', 'RitualPrelude$Halo',
                     'RitualSequence', 'client/RitualPreludeRenderer'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        assert all(not p.startswith(('.blockforge', 'devkit-examples', 'tests/', 'tools/')) for p in jar.namelist())
        assert all(not p.endswith(('TARGET.md', 'MINECRAFT_DEVKIT.md')) for p in jar.namelist())
    print(f'前奏成品核验通过：{jar_path.name}')
print('前奏接线检查通过：光柱/冲击不变、相对年龄统一换算、153.3秒触地、水平阵同轴且双面可见、八色符文隔离、天气与裁剪同步。')
