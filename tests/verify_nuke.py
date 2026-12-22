"""核弹资源与网络/权限/无特效接线回归；不代替游戏内测试。"""
from pathlib import Path
import json
import re

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd"
RES = ROOT / "src/main/resources"
MOD = "gocdeploy_gocdeploy_gocd"
block = (JAVA / "NukeBlock.java").read_text()
entity = (JAVA / "NukeBlockEntity.java").read_text()
menu = (JAVA / "NukeMenu.java").read_text()
network = (JAVA / "NukeNetwork.java").read_text()
screen = (JAVA / "client/NukeScreen.java").read_text()
registry = (JAVA / "NukeRegistry.java").read_text()

assert 'DOUBLE_BLOCK_HALF' in block and 'HORIZONTAL_FACING' in block
assert 'level.getMaxBuildHeight() - 1' in block and 'canBeReplaced(context)' in block
assert 'SoundType.EMPTY' in block and '.noParticlesOnBreak()' in block
assert 'PushReaction.BLOCK' in block
assert 'if (!player.isCreative()) Block.dropResources(' in block
assert 'Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS' in block
assert 'NetworkHooks.openScreen(serverPlayer, entity, entity.getBlockPos())' in block
assert 'DoubleBlockHalf.LOWER ? new NukeBlockEntity(pos, state) : null' in block
assert 'addRunningEffects' in block and 'addLandingEffects' in block
for name in ('Active', 'StartCommand', 'StopCommand', 'LastPuzzle'):
    assert f'"{name}"' in entity
assert 'onlyOpCanSetNbt() { return true; }' in entity
assert 'player.isCreative() && player.canUseGameMasterBlocks()' in entity
assert 'new CompoundTag()' in entity.split('getUpdateTag()', 1)[1]
assert '.withCallback((context, success, value) -> { if (success)' in entity
assert 'state.complete(start, expectedRevision, feedback.success)' in entity
assert 'level.getBlockEntity(worldPosition) == this' in entity
assert 'performPrefixedCommand(source, command)' in entity and 'finally' in entity
assert 'Vec2.ZERO, serverLevel, 2,' in entity
assert 'lastPuzzle >= 0 && index >= lastPuzzle' in entity
assert 'session.equals(token)' in menu and 'player.containerMenu != this' in menu
assert 'player.level() != entity.getLevel()' in menu and '> 64' in menu
assert 'player.level().getBlockEntity(pos) != entity' in menu
assert 'upper.getValue(NukeBlock.HALF) == DoubleBlockHalf.UPPER' in menu
assert 'now - lastInputTick < 2' in menu
assert 'entity.state().revision() != observedRevision' in menu
assert 'puzzleRevision != entity.state().revision()' in menu
assert menu.index('clearOperation(); // 执行前消耗题目') < menu.index('entity.execute(player, start, revision)')
assert 'entity.state().canBegin(start)' in menu
assert 'entity.state().command(start).isBlank()' in menu
assert 'send(player, entity.state().command(start))' in menu
assert 'List.copyOf(lines)' in menu
assert 'PLAY_TO_SERVER' in network and 'PLAY_TO_CLIENT' in network
assert 'readUtf(NukeLogic.MAX_COMMAND)' in network and 'count > 64' in network
assert 'player.containerMenu instanceof NukeMenu' in network
assert 'readUUID()' in network and 'writeUUID(' in network
assert 'GLFW_KEY_ESCAPE' in screen and 'GLFW_KEY_ENTER' in screen
assert 'input.keyPressed(key, scanCode, modifiers)' in screen and 'super.keyPressed(' not in screen
assert 'imageWidth = Math.min(580, width - 12)' in screen
assert 'enableScissor' in screen and 'disableScissor' in screen
assert 'font.split(Component.literal(line)' in screen
assert 'CreativeModeTabs.REDSTONE_BLOCKS' not in registry
assert 'TABS.register("gocdp"' in registry and 'ITEMS.getEntries()' in registry
assert 'ITEMS.register("christmas_hat"' in registry

for path in list(JAVA.glob('Nuke*.java')) + list((JAVA / 'client').glob('Nuke*.java')):
    source = path.read_text()
    assert not re.search(r'\.(addParticle|sendParticles|createParticle|playSound|playLocalSound|levelEvent|explode)\s*\(', source), path.name
    if path.parent == JAVA:
        assert 'net.minecraft.client' not in source, path.name

state = json.loads((RES / f'assets/{MOD}/blockstates/goc_nuke.json').read_text())
assert len(state['variants']) == 8
for half in ('lower', 'upper'):
    for facing, angle in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        variant = state['variants'][f'half={half},facing={facing}']
        assert variant['model'] == f'{MOD}:block/goc_nuke_{half}'
        assert variant.get('y', 0) == angle
model = json.loads((RES / f'assets/{MOD}/models/item/goc_nuke.json').read_text())
assert model['loader'] == f'{MOD}:nuke_bbmodel'
assert model['part'] == 'item'
assert '.noOcclusion()' in block
loot = json.loads((RES / f'data/{MOD}/loot_tables/blocks/goc_nuke.json').read_text())
pool, = loot['pools']
assert pool['rolls'] == 1
assert pool['conditions'][0]['properties'] == {'half': 'lower'}
assert pool['entries'][0]['name'] == f'{MOD}:goc_nuke'
assert 'copy_nbt' not in json.dumps(loot), '拆除掉落不复制高权限命令配置'
assert json.loads((RES / f'assets/{MOD}/lang/zh_cn.json').read_text())[f'block.{MOD}.goc_nuke'] == 'GOC奇术核弹'
print('核弹资源与接线检查通过：双格、单掉落、存档、服务端验证、权限、菜单会话、并发失效、无新增特效。')
