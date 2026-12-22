"""独立纯Java数值测试及资源接线检查；不调用Gradle。"""
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/cn/blockforge/generated/gocdeploygocdeploygocd'
OUT = ROOT / 'build/tests'
OUT.mkdir(parents=True, exist_ok=True)
classes = ['client/rest/Embers', 'client/rest/Impact', 'client/rest/Strokes', 'RitualRelief', 'RitualTimeline', 'RitualConstruction', 'RitualSatelliteStyle', 'RitualSatelliteDynamics',
           'RitualGrandSeal', 'RitualGrandUnfold', 'RitualPrelude', 'RitualSequence', 'RitualAtmosphere',
           'RitualSchedule', 'NukeLogic', 'RitualFocus', 'RitualDissolve', 'RitualRuneOrbits', 'RitualFinale',
           'RitualOptions', 'RitualCameraPath', 'RitualCameraReturn', 'RitualWeather', 'RitualConvergence', 'RitualDisintegration']
tests = sorted(p for p in (ROOT / 'tests').glob('*Test.java') if p.stem != 'NukeMeshTest')
band_test = ROOT / 'src/test/java/cn/blockforge/generated/gocdeploygocdeploygocd/RitualGrandBandTest.java'
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(OUT)] +
               [str(JAVA / (name + '.java')) for name in classes] + [str(p) for p in tests] + [str(band_test)], check=True)
subprocess.run(['java', '-cp', str(OUT), 'cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandBandTest'], check=True)
for test in tests:
    args = []
    if test.stem == 'RitualGrandUnfoldTest': args = [str(OUT / 'grand_unfold.json')]
    if test.stem == 'RitualFocusTest': args = [str(OUT / 'ritual_focus.json')]
    subprocess.run(['java', '-cp', str(OUT), test.stem] + args, check=True)
for script in sorted((ROOT / 'tests').glob('verify_*.py')):
    subprocess.run(['python3', str(script)], cwd=ROOT, check=True)
print('全部独立回归测试通过。')
