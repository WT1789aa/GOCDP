package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualRuneOrbits;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

/** 环绕符文的实际矩阵回归：震荡、俯仰、远坐标不改变世界锚点。 */
public final class RitualRuneOrbitFrameTest {
    public static void main(String[] args) {
        int checks = 0;
        for (float yaw : new float[]{-2.4F, 0, 1.7F}) {
            for (float pitch : new float[]{-1.5F, -0.8F, 0, 1.4F}) {
                for (float roll : new float[]{-0.22F, 0, 0.22F}) {
                    for (double origin : new double[]{0, -28000000, 28000000}) {
                        Quaternionf camera = new Quaternionf().rotationYXZ(yaw, pitch, (float) Math.toRadians(roll));
                        for (float age : new float[]{1050, 1100, 1400, 1640, 1680, 1719}) {
                            var rune = RitualRuneOrbits.earth(age, 73, -8);
                            PoseStack pose = new PoseStack();
                            pose.mulPose(new Quaternionf(camera).conjugate());
                            pose.translate(origin - (origin - 50.25), 80 - 61.8, origin - (origin + 27.5));
                            Matrix4f before = new Matrix4f(pose.last().pose());
                            pose.pushPose();
                            pose.translate(rune.point().x(), rune.point().y(), rune.point().z());
                            pose.mulPose(camera);
                            Vector4f center = pose.last().pose().transform(new Vector4f(0, 0, 0, 1));
                            Vector4f corner = pose.last().pose().transform(new Vector4f(0.2F, 0.3F, 0, 1));
                            if (!corner.sub(center).equals(new Vector4f(0.2F, 0.3F, 0, 0), 0.0001F))
                                throw new AssertionError("符文须朝向含轻震的当帧相机");
                            Vector4f expected = before.transform(new Vector4f(rune.point().x(), rune.point().y(), rune.point().z(), 1));
                            if (!center.equals(expected, 0.0001F)) throw new AssertionError("符文不能固定屏幕或偏离轨迹");
                            pose.popPose();
                            if (!pose.last().pose().equals(before, 0.00001F)) throw new AssertionError("符文绘制后恢复世界栈");
                            checks++;
                        }
                    }
                }
            }
        }
        System.out.println("环绕符文矩阵回归通过：" + checks + "组当帧轻震、远坐标与朝向。");
    }
}
