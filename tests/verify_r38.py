"""r38保留能力检查；r39主动变更的分镜、符文数量及尺寸改由新版测试覆盖。"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
camera = (JAVA / 'RitualCameraPath.java').read_text()
assert 'public static boolean overview' in camera
assert 'time < shots[i].end' in camera
assert 'new Key(300, 4, grand - 10' in camera
server = (JAVA / 'RitualServer.java').read_text()
assert '阶段交接先看整体' in server and '地面参照' in server
assert 'setFov' not in (JAVA / 'client/RitualCameraClient.java').read_text()
print('r38保留能力检查通过：俯仰分镜、地面参照、近地巨阵与阶段全景；r39差异由新版检查覆盖。')
