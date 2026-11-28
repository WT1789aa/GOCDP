"""r51授权接线、全镜收近及成品核验；无游戏窗口测试。"""
from pathlib import Path
from zipfile import ZipFile
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
def code(name):
    return (JAVA / (name + '.java')).read_text(encoding='utf-8')
renderer = code('client/RitualRenderer')
geometry = code('client/RitualDisintegrationRenderer')
assert 'RitualDisintegrationRenderer.main(out, matrix, alpha, progress)' in renderer
assert 'RitualDisintegrationRenderer.satellite(out, matrix, path, reveal, scale, y, alpha, rgb, dissolve)' in renderer
assert 'RitualDisintegration.offset(progress, cx, cz, RitualTimeline.RADIUS)' in geometry
assert 'RitualDisintegration.offset(dissolve, cx, cz, scale)' in geometry
# 抽出的笔画与原实现完全一致，不改变非消散阶段的线宽、侧视厚度和发光。
old_stroke=renderer.split('static void satelliteStroke(',1)[1].split('private static void tinted(',1)[0]
new_stroke=geometry.split('static void stroke(',1)[1].split('private static void tinted(',1)[0]
assert old_stroke.split('{',1)[1].strip()==new_stroke.split('{',1)[1].strip()
assert 'RitualDisintegration.emitOnset(age, visual.sealHeight, visual.ceiling, sink)' in code('client/RitualGrandUnfoldRenderer')
assert 'RitualDisintegration.offset(RitualDissolve.previous(age, source)' in code('RitualConvergence')
for name in ('RitualDisintegration', 'RitualConvergence'):
    for bad in ('addParticle(', 'addFreshEntity(', 'System.currentTimeMillis', 'new Random'):
        assert bad not in code(name)
# 用明确的r50旧机位数值验证本轮三个全景及层间特写确实收近，不依赖截图印象。
out = ROOT / 'build/tests'
out.mkdir(parents=True, exist_ok=True)
source = '''import cn.blockforge.generated.gocdeploygocdeploygocd.*;
public final class R51CameraDistanceCheck {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        double[][] reference={{1040,248*.94,80},{1420,236*.90,202*.90},{1580,240*.90,210*.90}};
        for(double[] r:reference){
            var p=RitualCameraPath.sample((float)r[0],130);
            double distance=Math.hypot(Math.hypot(p.x(),p.z()),p.y()-p.targetY());
            check(distance<Math.hypot(r[1],r[2])*.985,"每个漩涡全景须更近");
        }
        var close=RitualCameraPath.sample(1180,130);
        check(Math.hypot(Math.hypot(close.x(),close.z()),close.y()-close.targetY())<Math.hypot(50,64)*.89,"层间特写须收近约12%");
        check(!RitualCameraPath.overview(1300)&&!RitualCameraPath.overview(1400),"新增完整六秒特写");
        check(RitualCameraPath.sample(1300,130).targetY()==125,"新镜头对准上层羽带");
        check(RitualCameraPath.transitionInto(RitualCameraPath.shotIndex(1300)),"相邻近景需外弧平滑过渡");
        check(RitualSequence.TOTAL_TICKS==3156&&RitualConvergence.START==1000&&RitualConvergence.END==1170,"时长与消散窗口不变");
        System.out.println("r51景别专项通过：所有漩涡全景及原近景收近、新增上层特写和过渡、原时序。");
    }
}'''
# 临时测试产物只放build，不进入安装包。
test = out / 'R51CameraDistanceCheck.java'
test.write_text(source, encoding='utf-8')
subprocess.run(['javac','-encoding','UTF-8','-cp',str(out),'-d',str(out),str(test)],check=True)
subprocess.run(['java','-cp',str(out),'R51CameraDistanceCheck'],check=True)
build=(ROOT/'build.gradle').read_text()
for task in ('verifyDisintegrationFrame','verifyDisintegration','verifyRitualCameraPathTest','verifyRitualCameraFramingTest','verifyRitualCameraTransitionsTest'):
    assert "'"+task+"'" in build.split("tasks.named('jar')")[1]
if len(sys.argv)>1:
    with ZipFile(ROOT/sys.argv[1]) as jar:
        assert jar.testzip() is None
        version=re.search(r"version = '([^']+)'",build).group(1)
        assert f'version="{version}"' in jar.read('META-INF/mods.toml').decode()
        for name in ('RitualDisintegration','RitualConvergence','RitualCameraPath','client/RitualRenderer','client/RitualGrandUnfoldRenderer','client/RitualDisintegrationRenderer'):
            assert f'cn/blockforge/generated/gocdeploygocdeploygocd/{name}.class' in jar.namelist()
        assert not any('Test.class' in n or n.startswith(('tests/','tools/','.blockforge')) for n in jar.namelist())
print('r51接线核验通过：真实几何解离、原色单次起辉、移动后符文起点、所有漩涡镜头收近、构建门槛。')
