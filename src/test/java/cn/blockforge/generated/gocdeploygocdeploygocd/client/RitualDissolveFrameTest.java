package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

/** 新增星点的局部自转抵消与世界定位检查，无窗口测试。 */
public final class RitualDissolveFrameTest {
    public static void main(String[] args) {
        int checks = 0;
        for (float yaw : new float[]{-2.4F, 0, 1.7F}) {
            for (float pitch : new float[]{-1.5F, -0.8F, 0, 1.4F}) {
                for (float rotation : new float[]{-40, -3.14F, 0, 0.75F, 22}) {
                    for (double origin : new double[]{0, -28000000, 28000000}) {
                        Quaternionf camera = new Quaternionf().rotationYXZ(yaw, pitch, 0.1F);
                        Quaternionf facing = new Quaternionf().rotationY(-rotation).mul(camera);
                        double cameraX = origin - 50.25, cameraY = 61.8, cameraZ = origin + 27.5;
                        PoseStack pose = new PoseStack();
                        pose.mulPose(new Quaternionf(camera).conjugate());
                        pose.translate(origin - cameraX, 80 - cameraY, origin - cameraZ);
                        pose.translate(14, 8, -11);
                        pose.mulPose(new Quaternionf().rotationY(rotation));
                        Matrix4f before = new Matrix4f(pose.last().pose());
                        pose.pushPose();
                        pose.translate(3, -0.4, -2);
                        pose.mulPose(facing);
                        Vector4f center = pose.last().pose().transform(new Vector4f(0, 0, 0, 1));
                        Vector4f corner = pose.last().pose().transform(new Vector4f(0.2F, 0.3F, 0, 1));
                        Vector4f delta = corner.sub(center);
                        if (!delta.equals(new Vector4f(0.2F, 0.3F, 0, 0), 0.0001F))
                            throw new AssertionError("星点应正对镜头，不能再叠加阵面自转");
                        Vector4f expected = before.transform(new Vector4f(3, -0.4F, -2, 1));
                        if (!center.equals(expected, 0.0001F))
                            throw new AssertionError("朝向抵消只能改变面朝方向，不能挪动星点的世界中心");
                        pose.popPose();
                        if (!pose.last().pose().equals(before, 0.00001F))
                            throw new AssertionError("星点绘制后必须还原阵面栈");
                        checks++;
                    }
                }
            }
        }
        System.out.println("消散星点矩阵回归通过：" + checks + "组转向 俯仰 自转 远坐标定位与栈恢复。");
    }
}
