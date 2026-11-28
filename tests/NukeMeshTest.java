import cn.blockforge.generated.gocdeploygocdeploygocd.client.NukeMesh;
import cn.blockforge.generated.gocdeploygocdeploygocd.client.NukeMesh.Vertex;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 直接测试渲染使用的裁切算法，并输出同一批几何供离线预览。 */
public final class NukeMeshTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    private static double area(List<Vertex> t) {
        Vertex a = t.get(0), b = t.get(1), c = t.get(2);
        double x = (b.y()-a.y())*(c.z()-a.z())-(b.z()-a.z())*(c.y()-a.y());
        double y = (b.z()-a.z())*(c.x()-a.x())-(b.x()-a.x())*(c.z()-a.z());
        double z = (b.x()-a.x())*(c.y()-a.y())-(b.y()-a.y())*(c.x()-a.x());
        return Math.sqrt(x*x+y*y+z*z)/2;
    }
    private static void append(StringBuilder out, int texture, String half, List<Vertex> triangle) {
        out.append(texture).append(' ').append(half);
        for (Vertex v : triangle) out.append(String.format(Locale.ROOT, " %.7f %.7f %.7f %.7f %.7f", v.x(), v.y(), v.z(), v.u(), v.v()));
        out.append('\n');
    }
    public static void main(String[] args) throws Exception {
        List<Vertex> sample = List.of(new Vertex(0, 12, 0, 0, 0), new Vertex(4, 20, 0, 8, 8), new Vertex(8, 12, 0, 16, 0));
        for (boolean upper : new boolean[]{false, true}) {
            List<Vertex> clipped = NukeMesh.clip(sample, upper);
            for (Vertex v : clipped) {
                if (v.y() == 16) check(v.v() == 4 && (v.u() == 4 || v.u() == 12), "交点 UV 插值错误");
            }
        }
        List<Vertex> seam = List.of(new Vertex(0,16,0,0,0), new Vertex(4,16,0,4,0), new Vertex(4,16,4,4,4));
        check(NukeMesh.clip(seam, true).isEmpty(), "分界水平面不可重复");
        check(NukeMesh.triangles(NukeMesh.clip(seam, false)).size() == 1, "分界水平面不可丢失");
        check(NukeMesh.clip(List.of(), false).isEmpty(), "空输入");
        check(NukeMesh.triangles(List.of(sample.get(0), sample.get(0), sample.get(0))).isEmpty(), "退化三角形");
        StringBuilder item = new StringBuilder(), blocks = new StringBuilder();
        int faceCount = 0, originalCount = 0, lowerCount = 0, upperCount = 0;
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] values = line.split(" ");
            int texture = Integer.parseInt(values[0]);
            List<Vertex> polygon = new ArrayList<>();
            for (int i = 1; i < values.length; i += 5) polygon.add(new Vertex(
                    Float.parseFloat(values[i]), Float.parseFloat(values[i+1]), Float.parseFloat(values[i+2]),
                    Float.parseFloat(values[i+3]), Float.parseFloat(values[i+4])));
            faceCount++;
            for (List<Vertex> original : NukeMesh.triangles(polygon)) {
                originalCount++;
                append(item, texture, "item", original);
                double sum = 0;
                for (boolean upper : new boolean[]{false, true}) {
                    for (List<Vertex> triangle : NukeMesh.triangles(NukeMesh.clip(original, upper))) {
                        if (upper) upperCount++; else lowerCount++;
                        sum += area(triangle);
                        append(blocks, texture, upper ? "upper" : "lower", triangle);
                        for (Vertex v : triangle) {
                            float localY = v.y() - (upper ? 16 : 0);
                            check(localY >= -0.00001 && localY <= 16.00001, "单格几何越界");
                            for (int turn = 0; turn < 4; turn++) {
                                double angle = Math.PI * turn / 2;
                                double x = v.x()*Math.cos(angle)-v.z()*Math.sin(angle)+8;
                                double z = v.x()*Math.sin(angle)+v.z()*Math.cos(angle)+8;
                                check(x >= -0.00001 && x <= 16.00001 && z >= -0.00001 && z <= 16.00001, "四朝向越界");
                            }
                            check(Float.isFinite(v.u()) && Float.isFinite(v.v()), "无效 UV");
                        }
                    }
                }
                check(Math.abs(sum-area(original)) < 0.0001*Math.max(1, area(original)), "裁切丢面或重叠");
            }
        }
        check(faceCount == 3206 && originalCount > 5000, "原模型面数");
        check(lowerCount > 0 && upperCount > 0, "上下网格不完整");
        Files.writeString(Path.of(args[1]), item);
        Files.writeString(Path.of(args[2]), blocks);
        System.out.printf("核弹模型检查通过：%d 项断言，原模型 %d 个面，%d 个三角形；下半 %d、上半 %d，面积与 UV 连续。%n", checks, faceCount, originalCount, lowerCount, upperCount);
    }
}
