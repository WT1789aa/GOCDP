package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** 同一渲染帧的世界矩阵快照；不保存事件的可变矩阵引用，也不跨帧复用。 */
final class RitualWorldFrame {
    private final Matrix4f view = new Matrix4f();
    private final Matrix3f normal = new Matrix3f();
    private final Matrix4f projection = new Matrix4f();
    private final Matrix4f modelView = new Matrix4f();
    private final Matrix3f modelViewNormal = new Matrix3f();
    private VertexSorting sorting;
    private Object level;
    private Object camera;
    private int renderTick;
    private boolean valid;

    void clear() {
        valid = false;
        level = null;
        camera = null;
    }

    void capture(PoseStack pose, Matrix4f projection, PoseStack modelView, VertexSorting sorting,
                 Object level, Object camera, int renderTick) {
        view.set(pose.last().pose());
        normal.set(pose.last().normal());
        this.projection.set(projection);
        this.modelView.set(modelView.last().pose());
        modelViewNormal.set(modelView.last().normal());
        this.sorting = sorting;
        this.level = level;
        this.camera = camera;
        this.renderTick = renderTick;
        valid = true;
    }

    boolean matches(Object level, Object camera, int renderTick) {
        return valid && this.level == level && this.camera == camera && this.renderTick == renderTick;
    }

    PoseStack pose() {
        PoseStack pose = new PoseStack();
        pose.last().pose().set(view);
        pose.last().normal().set(normal);
        return pose;
    }

    Matrix4f projection() { return new Matrix4f(projection); }
    VertexSorting sorting() { return sorting; }

    void restoreModelView(PoseStack destination) {
        destination.last().pose().set(modelView);
        destination.last().normal().set(modelViewNormal);
    }
}
