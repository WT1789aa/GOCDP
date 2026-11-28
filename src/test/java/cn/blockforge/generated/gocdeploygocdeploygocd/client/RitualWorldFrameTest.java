package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

/** 使用真实 PoseStack/JOML 执行，无需游戏窗口；不代替光影环境实测。 */
public final class RitualWorldFrameTest {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void same(Matrix4f a, Matrix4f b, String message) {
        require(a.equals(b, 0.00001F), message);
    }

    public static void main(String[] args) {
        RitualWorldFrame frame = new RitualWorldFrame();
        Object level = new Object(), camera = new Object();
        PoseStack view = new PoseStack(), global = new PoseStack();
        view.mulPose(new Quaternionf().rotationXYZ(0.2F, 0.7F, -0.1F));
        global.translate(0.1, -0.2, 0.3);
        Matrix4f projection = new Matrix4f().perspective(1.2F, 16F / 9F, 0.05F, 512F);
        Matrix4f savedView = new Matrix4f(view.last().pose());
        Matrix3f savedNormal = new Matrix3f(view.last().normal());
        Matrix4f savedProjection = new Matrix4f(projection);
        Matrix4f savedGlobal = new Matrix4f(global.last().pose());
        frame.capture(view, projection, global, VertexSorting.DISTANCE_TO_ORIGIN, level, camera, 23);
        require(frame.matches(level, camera, 23), "本帧世界与相机应匹配");
        require(!frame.matches(new Object(), camera, 23), "切换世界不能复用");
        require(!frame.matches(level, new Object(), 23), "不同相机不能复用");
        require(!frame.matches(level, camera, 24), "下一游戏刻不能复用");
        require(frame.sorting() == VertexSorting.DISTANCE_TO_ORIGIN, "必须保留世界顶点排序");
        view.setIdentity();
        global.setIdentity();
        projection.identity();
        same(frame.pose().last().pose(), savedView, "快照不能引用可变事件矩阵");
        require(frame.pose().last().normal().equals(savedNormal, 0.00001F), "复制法线矩阵");
        same(frame.projection(), savedProjection, "投影必须深复制");
        frame.restoreModelView(global);
        same(global.last().pose(), savedGlobal, "复用捕获时全局 ModelView 而非额外旋转");
        frame.pose().translate(100, 200, 300);
        frame.projection().identity();
        same(frame.pose().last().pose(), savedView, "多场仪式不能累积平移");
        same(frame.projection(), savedProjection, "返回的投影也必须独立");
        frame.clear();
        require(!frame.matches(level, camera, 23), "同一游戏刻的新渲染帧也必须使旧快照失效");

        int cases = 0;
        for (float yaw : new float[]{-2.7F, -0.8F, 0, 1.1F, 3.14F}) {
            for (float pitch : new float[]{-1.2F, 0, 1.1F}) {
                for (float fov : new float[]{0.6F, 1.2F, 1.8F}) {
                    for (double origin : new double[]{0.0, 28000000.0, -28000000.0}) {
                        // 转向、抬头、翻滚、FOV和投影晃动均沿用实际世界矩阵，不自行重算相机角。
                        view = new PoseStack();
                        view.mulPose(new Quaternionf().rotationZ(0.17F));
                        view.mulPose(new Quaternionf().rotationX(pitch));
                        view.mulPose(new Quaternionf().rotationY(yaw));
                        projection = new Matrix4f().perspective(fov, 16F / 9F, 0.05F, 512F)
                                .translate(0.012F, -0.018F, 0).rotateZ(0.013F);
                        global = new PoseStack();
                        frame.capture(view, projection, global, VertexSorting.DISTANCE_TO_ORIGIN,
                                level, camera, cases);
                        double cameraX = origin + 0.375, cameraY = 65.625, cameraZ = origin - 48.25;
                        PoseStack late = frame.pose();
                        late.translate(origin - cameraX, 90.0 - cameraY, origin - cameraZ);
                        Matrix4f expectedView = new Matrix4f(view.last().pose()).translate(-0.375F, 24.375F, 48.25F);
                        same(late.last().pose(), expectedView, "世界相对相机平移必须只应用一次且先用双精度相减");
                        Vector4f local = new Vector4f(3, 0.08F, -5, 1);
                        Vector4f actual = new Matrix4f(frame.projection()).mul(global.last().pose())
                                .mul(late.last().pose()).transform(new Vector4f(local));
                        Vector4f expected = new Matrix4f(projection).mul(expectedView).transform(new Vector4f(local));
                        require(actual.equals(expected, 0.0001F), "末尾绘制必须与正常世界顶点的裁剪坐标一致");
                        Vector4f old = new Matrix4f(projection).mul(projection)
                                .translate(-0.375F, 24.375F, 48.25F).transform(new Vector4f(local));
                        require(!old.equals(expected, 0.01F), "测试必须检出r31的重复投影错误");
                        frame.clear();
                        require(!frame.matches(level, camera, cases), "每帧使用完立即释放");
                        cases++;
                    }
                }
            }
        }
        System.out.println("世界矩阵回归通过：" + cases + "组转向、俯仰、FOV、晃动和远坐标案例，以及深复制与跨帧隔离。");
    }
}
