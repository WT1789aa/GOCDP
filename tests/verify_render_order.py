"""r32：末尾绘制接线、世界矩阵与延迟批次混合模型；不代替游戏内验证。"""
from pathlib import Path
from zipfile import ZipFile
import math
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
CLIENT = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd/client'
source = (CLIENT / 'RitualRenderer.java').read_text(encoding='utf-8')
# 去掉注释，防止仅在说明里提到正确阶段也通过检查。
code = re.sub(r'/\*.*?\*/|//[^\n]*', '', source, flags=re.S)
render = code.split('public static void render(RenderLevelStageEvent event) {', 1)[1]
render = render.split('private static void drawSeal(', 1)[0]
stages = re.search(r'compatible\s*\?\s*RenderLevelStageEvent.Stage.(\w+)'
                   r'\s*:\s*RenderLevelStageEvent.Stage.(\w+)', render)
assert stages, '兼容与旧路径必须明确分开'
assert stages.groups() == ('AFTER_LEVEL', 'AFTER_PARTICLES'), '兼容路径必须等待世界绘制和合成结束；旧加色路径仍在粒子阶段'
assert 'Stage.AFTER_ENTITIES' not in render and 'Stage.AFTER_BLOCK_ENTITIES' not in render
flush = 'mc.renderBuffers().bufferSource().endBatch();'
assert render.count(flush) == 1, '必须保留告示牌文字等剩余世界缓冲的提交'
assert re.search(r'if\s*\(!worldBuffersFlushed\)\s*\{\s*' + re.escape(flush)
                 + r'\s*worldBuffersFlushed = true;\s*\}', render), '多阵同屏只提交一次世界缓冲'
assert 'boolean worldBuffersFlushed = !compatible;' in render, '旧加色路径不额外提交世界缓冲'
assert 'RitualClient.SCENES.isEmpty()' in render and 'mc.player == null' in render
assert 'distance > range' in render and '!event.getFrustum().isVisible(visual.bounds)' in render
assert render.index('event.getStage() != stage') < render.index('mc.level == null') < render.index(flush)
# AFTER_LEVEL 的事件 pose 是投影，不可直接作为世界视图；旧路径仍用自身事件 pose。
assert 'if (compatible && event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES)' in render
assert 'WORLD_FRAME.capture(event.getPoseStack(), event.getProjectionMatrix(),' in render
assert 'renderScenes(event, mc, event.getPoseStack(), false);' in render
assert 'renderScenes(event, mc, WORLD_FRAME.pose(), true);' in render
assert 'WORLD_FRAME.matches(mc.level, event.getCamera(), event.getRenderTick())' in render
assert 'PoseStack pose = event.getPoseStack();' not in render
capture_branch = render.split('if (compatible &&', 1)[1].split('//', 1)[0]
# 注释已剥离，用 return 分隔采集分支，确保不会提前绘制两遍。
capture_branch = capture_branch.split('return;', 1)[0]
assert 'getBuffer(' not in capture_branch and 'endBatch(' not in capture_branch
assert 'public static void resetFrame(TickEvent.RenderTickEvent event)' in code
reset = code.split('public static void resetFrame(', 1)[1].split('@SubscribeEvent', 1)[0]
assert 'WORLD_FRAME.clear();' in reset, '不能仅按游戏刻判定，必须每个渲染帧清空'
scope = render.split('Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());', 1)[1]
scope = scope.split('private static void renderScenes(', 1)[0]
assert 'VertexSorting sorting = RenderSystem.getVertexSorting();' in scope
assert scope.index('modelView.pushPose();') < scope.index('try {')
assert scope.index('RenderSystem.setProjectionMatrix(WORLD_FRAME.projection(), WORLD_FRAME.sorting());') < scope.index('renderScenes(')
assert scope.index('WORLD_FRAME.restoreModelView(modelView);') < scope.index('RenderSystem.applyModelViewMatrix();') < scope.index('renderScenes(')
cleanup = scope.split('finally {', 1)[1]
for restore in ('modelView.popPose();', 'RenderSystem.applyModelViewMatrix();',
                'RenderSystem.setProjectionMatrix(projection, sorting);', 'WORLD_FRAME.clear();'):
    assert restore in cleanup, f'必须在finally恢复：{restore}'
frame = (CLIENT / 'RitualWorldFrame.java').read_text(encoding='utf-8')
assert 'view.set(pose.last().pose());' in frame and 'normal.set(pose.last().normal());' in frame
assert 'new Matrix4f(projection)' in frame and 'PoseStack pose = new PoseStack();' in frame
assert 'this.level == level && this.camera == camera && this.renderTick == renderTick' in frame
assert "dependsOn 'verifyWorldFrame'" in (ROOT / 'build.gradle').read_text(), '打包前必须执行真实矩阵数值测试'
assert render.index('sceneAge < 0') < render.index(flush) < render.index('BUFFERS.getBuffer('), '只在可见且有效的法阵前提交，前奏也必须受保护'
assert 'sceneAge >= RitualSequence.TOTAL_TICKS' in render

# r35仅实心光柱写深度，法阵/黑符文/柔光仍只写颜色；不覆盖世界深度。
types = (CLIENT / 'RitualRenderTypes.java').read_text()
solid = types.split('private static RenderType solidBeam(', 1)[1].split('static final RenderType EARTH_RUNES', 1)[0]
assert 'NO_TRANSPARENCY' in solid and 'COLOR_DEPTH_WRITE' in solid
assert types.count('COLOR_DEPTH_WRITE') == 1
assert types.count('COLOR_WRITE') == 8, '图集、两种旧符文、黑符文、图集柔光、光柱外辉与两种几何通道只写颜色'
assert 'NO_DEPTH_TEST' not in types
for forbidden in ('disableDepthTest', 'clearDepth', 'depthMask(', 'bindWrite', 'glDepthFunc'):
    assert forbidden not in code, f'不得强制置顶或覆盖世界深度：{forbidden}'
# r33授权演出退场变化；帧采集、矩阵恢复、世界提交和可见性判断必须逐字保持r32。
previous_renderer = subprocess.check_output(
    ['git', 'show', 'HEAD:src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd/client/RitualRenderer.java'],
    cwd=ROOT, text=True)
def frame_code(text):
    # r36仅允许运镜目标跳过普通距离裁剪；世界矩阵、视锥、顺序与恢复仍逐字保护。
    text = text.replace('            boolean cinematic = RitualCameraClient.watching(visual.id);\n', '')
    text = text.replace('(!cinematic && distance > range)', 'distance > range')
    return text.split('    @SubscribeEvent', 1)[1].split('float age = RitualSequence.originalAge(sceneAge);', 1)[0]
assert frame_code(source) == frame_code(previous_renderer), '不得破坏已修复的世界矩阵与绘制顺序'


def composite(layers):
    """小深度在前，LEQUAL；法阵只写颜色，实体写颜色及深度。"""
    color, depth = 0.05, math.inf
    for fragment_depth, tint, alpha, writes_depth in layers:
        if fragment_depth <= depth:
            color = tint * alpha + color * (1 - alpha)
            if writes_depth:
                depth = fragment_depth
    return color, depth


KINDS = ('普通箱子', '大型箱子左半', '大型箱子右半', '陷阱箱', '末影箱', '打开的箱盖',
         '普通告示牌', '悬挂告示牌', '普通文字', '发光文字')
ALPHAS = (0.0, 0.25, 0.75, 1.0)
for kind in KINDS:
    for alpha in ALPHAS:
        ritual = (4.0, 1.0, alpha, False)
        behind = (8.0, 0.2, 1.0, True)
        front = (2.0, 0.2, 1.0, True)
        color, depth = composite([behind, ritual])
        assert math.isclose(color, alpha + 0.2 * (1 - alpha)), kind
        assert depth == 8.0, '法阵不能污染深度，透明孔洞保留背景'
        assert composite([front, ritual]) == (0.2, 2.0), '真正位于法阵前方的箱子或告示牌必须正常遮挡'
        if alpha > 0:
            assert composite([ritual, behind])[0] != color, '模型必须能复现后画远处实体盖掉阵纹的问题'


# 模拟两类合法的缓冲语义：即时提交，以及等待稍后世界阶段才提交。
# 不把 endBatch() 必定立即落到屏幕作为前提；不声称模拟某个具体光影包。
EVENTS = ('AFTER_ENTITIES', 'AFTER_BLOCK_ENTITIES', 'WORLD_LATE_BATCH',
          'AFTER_PARTICLES', 'WORLD_COMPOSITE', 'AFTER_LEVEL')


def frame(stage, delayed, object_depth, alpha, count=1):
    layers = []
    pending = [(object_depth, 0.2, 1.0, True)]
    flush_count = 0
    draws = 0
    for event in EVENTS:
        if event == ('WORLD_LATE_BATCH' if delayed else 'AFTER_BLOCK_ENTITIES'):
            layers.extend(pending)
            pending.clear()
        if event == stage and count:
            # 延迟实现可以忽略外部提前提交请求，实际批次由世界阶段管理。
            flush_count += 1
            if not delayed:
                layers.extend(pending)
                pending.clear()
            for _ in range(count):
                layers.append((4.0, 1.0, alpha, False))
                draws += 1
    assert not pending
    return composite(layers), flush_count, draws


for delayed in (False, True):
    for alpha in ALPHAS:
        for depth in (2.0, 8.0):
            result, flushes, draws = frame(stages[1], delayed, depth, alpha)
            expected = composite([(depth, 0.2, 1.0, True), (4.0, 1.0, alpha, False)])
            assert result == expected and flushes == 1 and draws == 1
        for count in (0, 1, 3, 16):
            result, flushes, draws = frame(stages[1], delayed, 8.0, alpha, count)
            assert draws == count and flushes == int(count > 0), '每帧只绘制一次每个法阵，不重复刷新'
            expected_color = 1.0 - 0.8 * (1.0 - alpha) ** count
            assert math.isclose(result[0], expected_color)
            assert result[1] == 8.0

# 对照旧 r30：立即模式正确，延迟模式失败；新增测试必须能检出这种差别。
assert frame('AFTER_BLOCK_ENTITIES', False, 8.0, 0.75)[0] == frame(stages[1], False, 8.0, 0.75)[0]
assert frame('AFTER_BLOCK_ENTITIES', True, 8.0, 0.75)[0] != frame(stages[1], True, 8.0, 0.75)[0]
assert frame('AFTER_BLOCK_ENTITIES', True, 8.0, 0.75)[0] == (0.2, 8.0)

if len(sys.argv) > 1:
    with ZipFile(ROOT / sys.argv[1]) as jar:
        assert jar.testzip() is None
        metadata = jar.read('META-INF/mods.toml').decode('utf-8')
        version = re.search(r"version = '([^']+)'", (ROOT / 'build.gradle').read_text()).group(1)
        assert '${' not in metadata and version in metadata
        for name in ('RitualRenderer', 'RitualWorldFrame'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/client/{name}.class' in jar.namelist()
        assert not any('RitualWorldFrameTest' in name for name in jar.namelist()), '不将测试类打入模组'
print('r32渲染回归通过：世界矩阵接线、帧隔离及状态恢复、延迟绘制、箱子与告示牌深度混合模型、单次刷新及演出隔离。')
