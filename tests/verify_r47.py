"""r47取消落点净空的源码接线回归；不替代游戏世界内实测。"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
server = (JAVA / 'RitualServer.java').read_text(encoding='utf-8')
prepare = server.split('private static Prepared prepare(', 1)[1].split('private static void start(', 1)[0]
submit = server.split('private static int deploy(', 1)[1].split('private static void checkCooldown(', 1)[0]
pending = server.split('private static boolean startPending(', 1)[1].split('private static void notifyRequester(', 1)[0]

# 落点本身和整段柱体都不能再查询方块或碰撞；也不能将取消限制实现为破坏地形。
for forbidden in ('clearance(', 'getBlockState(', 'getCollisionShape(', 'VoxelShape',
                  'canSeeSky(', 'getHeight(', 'getChunk(', 'getChunkSource(',
                  'setBlock(', 'setBlockAndUpdate(', 'destroyBlock(', 'removeBlock(',
                  'RitualTimeline.BEAM_RADIUS', '光柱边缘区块尚未加载',
                  '落点位于实体方块内部', '超过光柱净空'):
    assert forbidden not in server, f'服务端不能残留净空扫描、边缘区块限制或方块修改：{forbidden}'
assert server.count('level.hasChunkAt(') == 1, '仅保留落点所在区块已加载检查'
assert 'if (!level.hasChunkAt(block))' in prepare

# r49放开阵面越过维度顶部；落点有效坐标及运镜边界仍须保留。
for required in ('!Double.isFinite(position.x)', '!Double.isFinite(position.y)', '!Double.isFinite(position.z)',
                 'Math.abs(position.x) > 29999900', 'Math.abs(position.z) > 29999900',
                 'position.y < level.getMinBuildHeight()', 'position.y >= level.getMaxBuildHeight() - 1',
                 '!level.getWorldBorder().isWithinBounds(block)',
                 'options.camera() && !RitualCameraServer.fitsBorder(level, position)',
                 'RitualOptions.height("auto".equals(requestedMode), requestedHeight, options)'):
    assert required in prepare, f'必须保留既有坐标、高度或运镜安全检查：{required}'
assert 'heightLimit' not in prepare, 'r49不能再按维度顶部拒绝或压低法阵'
assert 'new Prepared(false, sealHeight, sealHeight, options.camera(), options.weather())' in prepare, \
    '网络仍发送请求高度，不因遮挡压低，也不发送无限或超过256格的clearHeight'

# 即时、预约提交和到期启动继续共用同一验证方法。
assert 'Prepared prepared = prepare(level, position, requestedMode, requestedHeight, options);' in submit
assert submit.index('Prepared prepared = prepare(') < submit.index('if (delay > 0)')
assert 'start(level, position, prepared, now, preview)' in submit
assert 'preview ? now - RitualSequence.GRAND_START_TICK : now' in server
assert 'Commands.literal("gocdeploytest")' in server
assert 'prepare(level, pending.position, pending.mode, pending.height, pending.options)' in pending
assert 'start(level, pending.position, prepared, now, false)' in pending
assert 'checkCooldown(key, now)' in submit and 'checkCooldown(key, now)' in pending
assert 'ACTIVE.size() + PENDING.size() >= RitualConfig.MAX_ACTIVE.get()' in submit
assert 'PENDING.contains(key)' in submit
assert '不要求落点或光柱路径净空' in server
assert '到期重新检查落点与净空' not in server
assert '到期时重新检查落点与净空' not in server

# 不改变网络字段或客户端几何；正常部署的clearHeight仍与主阵高度相等。
network = (JAVA / 'RitualNetwork.java').read_text(encoding='utf-8')
assert 'scene.clearHeight > RitualTimeline.MAX_HEIGHT' in network
assert 'scene.sealHeight > scene.clearHeight' in network
print('r47源码接线回归通过：移除落点及路径碰撞扫描、移除边缘区块门槛、保留落点坐标边界但放开法阵越过维度顶部、即时与预约共用验证、无方块破坏。')
