"""r49取消法阵维度顶部限制：验证即时/预约接线、客户端高度与同步包围盒。"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
server = (JAVA / 'RitualServer.java').read_text(encoding='utf-8')
client = (JAVA / 'client/RitualClient.java').read_text(encoding='utf-8')
prepare = server.split('private static Prepared prepare(', 1)[1].split('private static void start(', 1)[0]
visual = client.split('Visual(RitualNetwork.Scene scene)', 1)[1].split('double distanceSquared(', 1)[0]

assert prepare.count('getMaxBuildHeight()') == 1, '维度顶部只能用于落点有效坐标检查'
assert 'position.y >= level.getMaxBuildHeight() - 1' in prepare
assert 'heightLimit' not in prepare
assert 'new Prepared(false, sealHeight, sealHeight, options.camera(), options.weather())' in prepare
assert '主阵高度不能超过维度顶部' not in server
assert '请求高度 %.2f 格超过维度顶部限制' not in server
assert server.count('不限制法阵越过维度顶部') == 2, '帮助与预约回执都应说明新规则'
assert '法阵及其特效可超过维度顶部，不压低高度' in server

assert 'ceiling = RitualSequence.sceneTop(sealHeight);' in visual
assert 'getMaxBuildHeight()' not in visual, '阵面和特效空间不能再依赖维度顶部'
assert 'origin.y + RitualSequence.sceneTop(sealHeight)' in visual, '高空包围盒必须覆盖完整场景'
assert client.count('getMaxBuildHeight()') == 1, '只保留黑符文地表射线的真实方块范围'
assert 'Math.min(level.getMaxBuildHeight() - 0.01, origin.y + 12)' in client
assert 'RitualSequence.sceneDistanceSquared(player.getX() - scene.position.x' in server

# 即时、预约提交及到期启动均使用新规则；不得修改时序、网络或运镜取样。
assert 'Prepared prepared = prepare(level, position, requestedMode, requestedHeight, options);' in server
assert 'prepare(level, pending.position, pending.mode, pending.height, pending.options)' in server
assert 'Float.POSITIVE_INFINITY' not in visual and 'Float.MAX_VALUE' not in visual
print('r49接线回归通过：服务端不再拒绝越顶法阵、客户端场景上界独立于维度、保留落点边界与地表探测、即时与预约共用规则。')
