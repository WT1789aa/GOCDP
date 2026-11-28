import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;

public final class RitualFocusTest {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static final class Probe implements RitualGrandUnfold.Sink {
        int count; float minRadius = Float.MAX_VALUE;
        final float height;
        Probe(float height) { this.height = height; }
        private void point(Point p, float alpha) {
            check(Float.isFinite(p.x()) && Float.isFinite(p.y()) && Float.isFinite(p.z()), "坐标有限");
            check(alpha > 0 && alpha <= 1, "透明度有效");
            check(Math.hypot(p.x(), p.z()) < 200, "特效在场景包围盒内");
            check(p.y() >= -5 && p.y() <= height + 64, "高度范围有效");
            minRadius = Math.min(minRadius, (float) Math.hypot(p.x(), p.z())); count++;
        }
        public void line(Point a, Point b, float width, float alpha, int rgb) { point(a, alpha); point(b, alpha); }
        public void curtain(Point a, Point b, float drop, float alpha, int rgb) { throw new AssertionError("新铺垫不生成遮蔽阵面的光盘/光幕"); }
        public void star(Point p, float size, float alpha, int rgb) { point(p, alpha); }
    }
    public static void main(String[] args) throws Exception {
        check(RitualSequence.IMPACT_TICK == 3066 && RitualSequence.BEAM_START_TICK == 3060, "打击时间不变");
        check(RitualFocus.OMEN_START == 1000 && RitualFocus.OMEN_END == 1094, "铺垫占用原2.5秒蓄能窗并连续交接");
        HashSet<Integer> counts = new HashSet<>(); HashSet<Float> pulses = new HashSet<>();
        for (int i = 0; i < 8; i++) { counts.add(RitualFocus.lanePackets(i)); pulses.add(RitualFocus.lanePulse(480, i)); }
        check(counts.size() == 4 && pulses.size() == 8, "八路具有独立节奏及四种脉冲数量");
        check(RitualFocus.linkClarity(550) == 1 && RitualFocus.linkClarity(800) < 0.21F, "主阵出现后弱化穿心连线");
        check(RitualFocus.runeClarity(0) < 0.25F && RitualFocus.runeClarity(70) == 1, "核心留白但外围保持华丽");
        for (float age = -2; age < 1450; age += 0.5F) {
            float omen = RitualFocus.omenAlpha(age);
            check(omen >= 0 && omen <= 1, "预兆包络有效");
            check(Math.abs(omen - RitualFocus.omenAlpha(age - 0.01F)) < 0.002, "铺垫起止没有硬切");
            if (age <= RitualFocus.OMEN_START || age >= RitualFocus.OMEN_END) check(omen == 0, "铺垫不侵占前段及发射");
            for (float height : new float[]{0, 12, 48}) {
                Probe probe = new Probe(height);
                RitualFocus.emit(age, height, height + 60, 3, probe);
                if (age < 275 || age >= RitualTimeline.PREVIOUS_SEALS_END_TICK) check(probe.count == 0, "阶段之外无残留");
                if (age > 620 && age < 1000) check(probe.minRadius > 35, "构建期新增装饰全部在35格主阵之外");
            }
        }
        if (args.length > 0) export(Path.of(args[0]));
        System.out.println("引导与铺垫检查通过：" + checks + "项断言；时间不变、分段差异、核心留白、连续交接。");
    }
    private static void export(Path file) throws Exception {
        StringBuilder all = new StringBuilder("{\"frames\":["); boolean first = true;
        for (int age = 270; age <= 1160; age += 5) {
            if (!first) all.append(','); first = false;
            StringBuilder lines = new StringBuilder(), stars = new StringBuilder();
            RitualGrandUnfold.Sink sink = new RitualGrandUnfold.Sink() {
                public void line(Point a, Point b, float width, float alpha, int rgb) {
                    lineRow(lines, a, b, width * 3.6F, alpha * 0.14F, rgb);
                    lineRow(lines, a, b, width, alpha, rgb);
                }
                public void curtain(Point a, Point b, float drop, float alpha, int rgb) { }
                public void star(Point p, float size, float alpha, int rgb) {
                    if (stars.length() > 0) stars.append(',');
                    stars.append(String.format(Locale.ROOT,"[%.4f,%.4f,%.4f,%.4f,%.5f,%d]",p.x(),p.y()-48,p.z(),size,alpha,rgb));
                }
            };
            RitualFocus.emit(age, 48, 180, 3, sink);
            // 中心既有光流按游戏相同包络输出，便于检查分段而不是只看新增装饰。
            float channel = RitualTimeline.channelCenterAlpha(age);
            if (channel > 0) {
                float charge = RitualTimeline.channelProgress(age), elapsed = age - RitualTimeline.CHANNEL_START_TICK;
                for (int arm = 0; arm < 8; arm++) {
                    Point previous = RitualConstruction.channelSpiral(age, arm, 0, 48, 180);
                    for (int step = 1; step <= 48; step++) {
                        float p = step / 48.0F;
                        Point point = RitualConstruction.channelSpiral(age, arm, p, 48, 180);
                        float flow = 0.55F + 0.25F * (float)Math.sin(p*18-elapsed*.14+arm);
                        lineRow(lines, previous, point,.055F+p*.08F,channel*flow*RitualFocus.spiralStrength(age)*(.45F+charge*.35F),0x38A1FF);
                        previous=point;
                    }
                }
                for (int layer=0; layer<3; layer++) {
                    Point previous=RitualConstruction.channelOrbit(age,layer,0,48,180);
                    for(int step=1;step<=64;step++) {
                        Point point=RitualConstruction.channelOrbit(age,layer,step/64F,48,180);
                        lineRow(lines,previous,point,.1F+charge*.06F,channel*RitualFocus.orbitStrength(age)*(.45F+charge*.3F),0x38A1FF);
                        previous=point;
                    }
                }
            }
            all.append("{\"age\":").append(age).append(",\"lines\":[").append(lines)
                    .append("],\"curtains\":[],\"stars\":[").append(stars).append("]}");
        }
        Files.createDirectories(file.getParent()); Files.writeString(file,all.append("]}").toString());
    }
    private static void lineRow(StringBuilder text,Point a,Point b,float width,float alpha,int rgb) {
        if (alpha<=0) return;
        if(text.length()>0)text.append(',');
        text.append(String.format(Locale.ROOT,"[%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.5f,%d]",
                a.x(),a.y()-48,a.z(),b.x(),b.y()-48,b.z(),width,alpha,rgb));
    }
}
