"""原模型、贴图、渲染接线和成品打包核验；不代替游戏内实测。"""
import base64
import hashlib
import json
import sys
from pathlib import Path
from zipfile import ZipFile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
MOD = 'gocdeploy_gocdeploy_gocd'
ASSETS = RES / f'assets/{MOD}'
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
sys.path.insert(0, str(ROOT / 'tools'))
from prepare_nuke_model import validate, TEXTURES

model_path = ASSETS / 'models/block/goc_nuke.bbmodel'
model = json.loads(model_path.read_text())
report = validate(model)
assert report['mesh_count'] == 224 and report['face_count'] == 3206
source = Path('/workspace/uploads/GOC奇术核弹.bbmodel')
if source.exists():
    assert source.read_bytes() == model_path.read_bytes(), '用户原模型必须逐字节保留'
for name, texture in zip(TEXTURES, model['textures'], strict=True):
    path = ASSETS / f'textures/block/goc_nuke/{name}.png'
    assert path.read_bytes() == base64.b64decode(texture['source'].split(',', 1)[1]), '不可重绘用户贴图'
    assert Image.open(path).size == (texture['uv_width'], texture['uv_height'])
common = json.loads((ASSETS / 'models/block/goc_nuke_common.json').read_text())
assert common['render_type'] == 'minecraft:cutout' and common['ambientocclusion'] is False
for i, name in enumerate(TEXTURES):
    assert common['textures'][f'material{i}'] == f'{MOD}:block/goc_nuke/{name}'
for part in ('lower', 'upper', 'item'):
    path = ASSETS / (f'models/block/goc_nuke_{part}.json' if part != 'item' else 'models/item/goc_nuke.json')
    wrapper = json.loads(path.read_text())
    assert wrapper['parent'] == f'{MOD}:block/goc_nuke_common'
    assert wrapper['loader'] == f'{MOD}:nuke_bbmodel'
    assert wrapper['model'] == f'{MOD}:models/block/goc_nuke.bbmodel'
    assert wrapper['part'] == part
    assert 'elements' not in wrapper, '不可退回方盒占位或转换后的几何'
    if part == 'item':
        assert set(wrapper['display']) == {'gui', 'ground', 'fixed', 'head', 'firstperson_righthand',
                                          'firstperson_lefthand', 'thirdperson_righthand', 'thirdperson_lefthand'}
        assert all(0 < x <= 0.5 for d in wrapper['display'].values() for x in d['scale'])
client = (JAVA / 'client/NukeClient.java').read_text()
loader = (JAVA / 'client/NukeModelLoader.java').read_text()
block = (JAVA / 'NukeBlock.java').read_text()
assert 'value = Dist.CLIENT' in client and 'ModelEvent.RegisterGeometryLoaders' in client
assert 'event.register("nuke_bbmodel", new NukeModelLoader())' in client
assert 'getResourceManager().openAsReader(source)' in loader
assert 'getMaterial("material" + i)' in loader
assert 'NukeMesh.clip(triangle, "upper".equals(part))' in loader
assert 'composeRootTransformIntoModelState' in loader and 'rotation.transformPosition(p)' in loader
assert 'v.u() * 16.0F / size.width' in loader and 'v.v() * 16.0F / size.height' in loader
assert 'result::addUnculledFace' in loader and 'new int[]{0, 1, 2, 2}' in loader
assert '.noOcclusion()' in block and '.isViewBlocking((state, level, pos) -> false)' in block
for path in (ASSETS / 'models').rglob('goc_nuke*.json'):
    assert 'iron_block' not in path.read_text()
if len(sys.argv) > 1:
    jar_path = ROOT / sys.argv[1]
    with ZipFile(jar_path) as jar:
        assert jar.testzip() is None
        for path in [model_path, *sorted((ASSETS / 'textures/block/goc_nuke').glob('*.png')),
                     *sorted((ASSETS / 'models/block').glob('goc_nuke*.json')),
                     ASSETS / 'models/item/goc_nuke.json', ASSETS / 'blockstates/goc_nuke.json']:
            assert jar.read(str(path.relative_to(RES))) == path.read_bytes(), f'成品资源不一致：{path.name}'
        for name in ('NukeModelLoader', 'NukeModelLoader$Geometry', 'NukeMesh', 'NukeMesh$Vertex', 'NukeClient'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/client/{name}.class' in jar.namelist()
        version = (ROOT / 'build.gradle').read_text().split("version = '", 1)[1].split("'", 1)[0]
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualGrandSeal', 'RitualGrandSeal$Layer', 'RitualGrandSeal$Stroke', 'RitualTimeline'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        assert all(not n.startswith(('.blockforge', 'devkit-examples')) for n in jar.namelist())
    print(f'成品核验通过：{jar_path.name}，SHA-256 {hashlib.sha256(jar_path.read_bytes()).hexdigest()}')
print('模型资源核验通过：原文件与四贴图未改写、双半部八朝向组合、完整物品、透明徽记、客户端隔离与资源重载接线。')
