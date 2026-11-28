package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualDisintegration;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** 只发出顶点，不创建缓冲或材质；实际渲染与无窗口顶点测试共享同一实现。 */
final class RitualDisintegrationRenderer {
    /** 同一完整图集分片抬升、卷曲和退场；UV不变，不倒放构建或复制阵图。 */
    static void main(VertexConsumer out, Matrix4f matrix, float alpha, float progress) {
        int cells = RitualDisintegration.MAIN_CELLS;
        float u0 = (3 * 512 + 8.5F) / 2048, uvSize = 495.0F / 2048;
        for (int x = 0; x < cells; x++) {
            for (int z = 0; z < cells; z++) {
                float cx = ((x + 0.5F) * 2 / cells - 1) * RitualTimeline.RADIUS;
                float cz = ((z + 0.5F) * 2 / cells - 1) * RitualTimeline.RADIUS;
                Point offset = RitualDisintegration.offset(progress, cx, cz, RitualTimeline.RADIUS);
                float ink = alpha * RitualDisintegration.ink(progress, cx, cz, RitualTimeline.RADIUS);
                if (ink <= 0) continue;
                dissolveVertex(out, matrix, x, z, cells, u0, uvSize, ink, offset);
                dissolveVertex(out, matrix, x, z + 1, cells, u0, uvSize, ink, offset);
                dissolveVertex(out, matrix, x + 1, z + 1, cells, u0, uvSize, ink, offset);
                dissolveVertex(out, matrix, x + 1, z, cells, u0, uvSize, ink, offset);
            }
        }
    }

    private static void dissolveVertex(VertexConsumer out, Matrix4f matrix, int x, int z, int cells,
                                        float uv0, float uvSize, float alpha, Point offset) {
        float px = x * 2.0F / cells - 1, pz = z * 2.0F / cells - 1;
        out.vertex(matrix, px * RitualTimeline.RADIUS + offset.x(), offset.y(), pz * RitualTimeline.RADIUS + offset.z())
                .color(1F, 1F, 1F, RitualTimeline.clamp(alpha))
                .uv(uv0 + x / (float) cells * uvSize, uv0 + z / (float) cells * uvSize).endVertex();
    }

    static void satellite(VertexConsumer out, Matrix4f matrix, RitualSatelliteStyle.Path path,
                          float reveal, float scale, float y, float alpha, int rgb, float dissolve) {
        if (reveal <= 0 || alpha <= 0) return;
        int segments = path.points().size() - 1;
        float position = reveal * segments;
        float width = Math.max(0.021F, path.width() * scale * 0.5F);
        for (int segment = 0; segment < segments && segment < position; segment++) {
            Point a = path.points().get(segment).scale(scale);
            Point b = path.sample(Math.min(segment + 1, position) / segments).scale(scale);
            float ink = alpha, liftedY = y;
            if (dissolve > 0) {
                float cx = (a.x() + b.x()) * 0.5F, cz = (a.z() + b.z()) * 0.5F;
                ink *= RitualDisintegration.ink(dissolve, cx, cz, scale);
                if (ink <= 0) continue;
                Point offset = RitualDisintegration.offset(dissolve, cx, cz, scale);
                a = new Point(a.x() + offset.x(), 0, a.z() + offset.z());
                b = new Point(b.x() + offset.x(), 0, b.z() + offset.z());
                liftedY += offset.y();
            }
            stroke(out, matrix, a, b, liftedY, width * 5.6F, ink * 0.075F, rgb);
            stroke(out, matrix, a, b, liftedY, width * 2.8F, ink * 0.22F, rgb);
            stroke(out, matrix, a, b, liftedY + 0.002F, width, ink, rgb);
        }
    }

    /** 原小阵/巨阵笔画原样抽出，保留双面及侧视厚度。 */
    static void stroke(VertexConsumer out, Matrix4f m, Point a, Point b,
                       float y, float width, float alpha, int rgb) {
        float dx = b.x() - a.x(), dz = b.z() - a.z();
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.00001F) return;
        float nx = -dz / length * width, nz = dx / length * width;
        tinted(out, m, a.x() - nx, y, a.z() - nz, alpha, rgb);
        tinted(out, m, a.x() + nx, y, a.z() + nz, alpha, rgb);
        tinted(out, m, b.x() + nx, y, b.z() + nz, alpha, rgb);
        tinted(out, m, b.x() - nx, y, b.z() - nz, alpha, rgb);
        // 保留侧视厚度，但不引入新的实体或全屏叠色。
        tinted(out, m, a.x(), y - width * 0.5F, a.z(), alpha * 0.55F, rgb);
        tinted(out, m, a.x(), y + width * 0.5F, a.z(), alpha * 0.55F, rgb);
        tinted(out, m, b.x(), y + width * 0.5F, b.z(), alpha * 0.55F, rgb);
        tinted(out, m, b.x(), y - width * 0.5F, b.z(), alpha * 0.55F, rgb);
    }

    private static void tinted(VertexConsumer out, Matrix4f m, float x, float y, float z, float alpha, int rgb) {
        out.vertex(m, x, y, z).color(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F,
                (rgb & 255) / 255.0F, RitualTimeline.clamp(alpha)).endVertex();
    }
    private RitualDisintegrationRenderer() { }
}
