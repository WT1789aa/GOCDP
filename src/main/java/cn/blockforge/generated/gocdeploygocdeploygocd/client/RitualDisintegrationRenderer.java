package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualDisintegration;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualBlueSeal;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** 只发出顶点，不创建缓冲或材质；实际渲染与无窗口顶点测试共享同一实现。 */
final class RitualDisintegrationRenderer {
    static void main(VertexConsumer out, Matrix4f matrix, float alpha, float dissolve, float age, float glow) {
        if (alpha <= 0) return;
        RitualBlueSeal.emit(age, dissolve, (part,a,b,y,width,ink,flare) -> {
            float light = alpha * ink;
            float edge = light * glow * (1 + 0.62F * flare);
            // 细字保留负空间。蓝色光边和冷白芯共享同一笔画与解离位移。
            if (edge > 0) {
                stroke(out,matrix,a,b,y,width*8.6F,edge*0.065F,0x134DFF);
                stroke(out,matrix,a,b,y,width*4.1F,edge*0.145F,0x007CFF);
                stroke(out,matrix,a,b,y,width*2.0F,edge*0.40F,0x00B5FF);
            }
            stroke(out,matrix,a,b,y,width,light*(0.78F+0.22F*flare),0x78E6FF);
            stroke(out,matrix,a,b,y,width*0.46F,light*(0.52F+0.38F*flare),0xEDFAFF);
        });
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
