package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConfig;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualPrelude;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualDissolve;
import org.joml.Quaternionf;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import org.joml.Matrix4f;

/** 前奏独立批次：水平双面矢量阵面、多彩符文、星屑与拖尾，不使用白色飞行符文着色器。 */
final class RitualPreludeRenderer {
    private static final int RING_SEGMENTS = 64;
    private static final float[] COS = new float[RING_SEGMENTS + 1];
    private static final float[] SIN = new float[RING_SEGMENTS + 1];
    static {
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            COS[i] = (float) Math.cos(i * Math.PI * 2 / RING_SEGMENTS);
            SIN[i] = (float) Math.sin(i * Math.PI * 2 / RING_SEGMENTS);
        }
    }

    static void draw(VertexConsumer out, PoseStack pose, RitualClient.Visual visual,
                     float age, float alpha, Camera camera) {
        if (!RitualPrelude.active(age)) return;
        for (RitualPrelude.Seal seal : RitualPrelude.seals(age)) {
            if (seal.alpha() <= 0) continue;
            pose.pushPose();
            pose.translate(0, seal.height(), 0);
            // 将局部XY笔画映射到世界XZ水平面；后续局部Z自转即绕世界竖轴自转。
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.mulPose(Axis.ZP.rotation(seal.rotation()));
            pose.scale(seal.radius(), seal.radius(), 1);
            Matrix4f matrix = pose.last().pose();
            float dissolve = RitualDissolve.prelude(age, seal);
            for (RitualPrelude.Stroke stroke : seal.strokes()) {
                float reveal = stroke.reveal(seal.progress());
                if (reveal <= 0) continue;
                float bx = stroke.ax() + (stroke.bx() - stroke.ax()) * reveal;
                float by = stroke.ay() + (stroke.by() - stroke.ay()) * reveal;
                float radial = (float) Math.hypot((stroke.ax() + bx) * 0.5F, (stroke.ay() + by) * 0.5F);
                float strength = alpha * seal.alpha() * RitualDissolve.ink(dissolve, radial);
                line(out, matrix, stroke.ax(), stroke.ay(), bx, by, stroke.width() * 9,
                        strength * 0.065F, seal.color());
                line(out, matrix, stroke.ax(), stroke.ay(), bx, by, stroke.width() * 4,
                        strength * 0.16F, seal.color());
                line(out, matrix, stroke.ax(), stroke.ay(), bx, by, stroke.width(),
                        strength * 0.85F, seal.color());
                // 光笔尖只沿正在刻写的纹路闪烁，完整阵面不再叠加亮点。
                if (reveal < 1) {
                    line(out, matrix, bx - 0.007F, by, bx + 0.007F, by, 0.003F,
                            strength, seal.color());
                }
            }
            pose.popPose();
        }
        drawDissolves(out, pose, age, alpha, camera);
        boolean enabled = RitualConfig.PARTICLES.get();
        ParticleStatus quality = Minecraft.getInstance().options.particles().get();
        // 核心符文属于仪式叙事，最少粒子仍保留稀疏版；装饰星屑遵守配置。
        int stride = !enabled || quality == ParticleStatus.MINIMAL ? 8 : quality == ParticleStatus.DECREASED ? 3 : 1;
        if (age >= RitualPrelude.RISE_START && age < RitualPrelude.UNFOLD_START + 12) {
            for (int slot = 0; slot < RitualPrelude.RISE_RUNES; slot += stride) {
                int index = stride == 8 ? slot + (slot / stride) % 8 : slot;
                RitualPrelude.Rune rune = RitualPrelude.risingRune(age, index);
                drawRune(out, pose, camera, rune, age, index, alpha, enabled && stride <= 3);
                if (enabled && !rune.arrived() && rune.alpha() > 0 && slot % 4 == 0 && stride <= 3) {
                    RitualPrelude.Rune head = rune;
                    for (int segment = 1; segment <= (stride == 1 ? 3 : 1); segment++) {
                        RitualPrelude.Rune tail = RitualPrelude.risingRune(age - segment * 3, index);
                        trail(out, pose.last().pose(), tail.point(), head.point(), rune.size() * 0.16F,
                                rune.alpha() * tail.alpha() * alpha * 0.42F / segment, rune.color(), camera);
                        head = tail;
                    }
                }
            }
        }
        if (age >= RitualPrelude.UNFOLD_COMPLETE) {
            for (int slot = 0; slot < RitualPrelude.OUTBOUND_RUNES; slot += stride) {
                // 混排索引，低粒子档也同时保留八种颜色及全部八个目的地。
                int index = (slot * 73) % RitualPrelude.OUTBOUND_RUNES;
                if (stride == 8) index += (slot / stride) % 8;
                RitualPrelude.Rune rune = RitualPrelude.outboundRune(age, index, visual.sealHeight, visual.ceiling);
                drawRune(out, pose, camera, rune, age, index, alpha, enabled && stride <= 3);
                if (enabled && rune.alpha() > 0 && slot % 4 == 0 && stride <= 3) {
                    if (!rune.arrived()) {
                        RitualPrelude.Rune head = rune;
                        for (int segment = 1; segment <= (stride == 1 ? 3 : 1); segment++) {
                            RitualPrelude.Rune tail = RitualPrelude.outboundRune(age - segment * 1.5F, index,
                                    visual.sealHeight, visual.ceiling);
                            // 跨越槽位重启时不要把旧落点和新起点连成一条闪线。
                            if (tail.arrived()) break;
                            trail(out, pose.last().pose(), tail.point(), head.point(), rune.size() * 0.18F,
                                    rune.alpha() * tail.alpha() * alpha * 0.48F / segment, rune.color(), camera);
                            head = tail;
                        }
                    }
                }
                // 星芒按每个目标内部的槽位稀疏采样，不能使用slot%4而漏掉六个目标。
                if (enabled && stride <= 3 && rune.arrived() && rune.alpha() > 0 && (index / 8) % 4 == 0) {
                    float arrival = RitualPrelude.arrivalGlow(age, index, visual.sealHeight, visual.ceiling);
                    spark(out, pose, camera, rune.point(), rune.size() * 1.8F, arrival * alpha, rune.color());
                }
            }
        }
        if (enabled && stride <= 3) {
            sparks(out, pose, camera, age, alpha, stride);
            for (RitualPrelude.Halo halo : RitualPrelude.halos(age)) halo(out, pose, halo, alpha, stride);
        }
    }

    private static void drawDissolves(VertexConsumer out, PoseStack pose, float age, float alpha, Camera camera) {
        for (RitualPrelude.Seal seal : RitualPrelude.seals(age)) {
            float progress = RitualDissolve.prelude(age, seal);
            if (progress <= 0 || progress >= 1) continue;
            pose.pushPose();
            pose.translate(0, seal.height(), 0);
            RitualDissolveRenderer.draw(out, pose, camera, 0,
                    phase -> RitualDissolveRenderer.circle(seal.radius(), phase), 96, seal.radius(), progress,
                    alpha, seal.color(), Math.max(0, seal.height() - 0.15F));
            pose.popPose();
        }
    }

    private static void drawRune(VertexConsumer out, PoseStack pose, Camera camera,
                                 RitualPrelude.Rune rune, float age, int slot, float alpha, boolean glow) {
        if (rune.alpha() <= 0) return;
        pose.pushPose();
        Point p = rune.point();
        pose.translate(p.x(), p.y(), p.z());
        pose.mulPose(camera.rotation());
        pose.mulPose(Axis.ZP.rotation((float) Math.sin(age * 0.015 + slot) * 0.35F));
        pose.scale(rune.size(), rune.size(), rune.size());
        Matrix4f matrix = pose.last().pose();
        for (RitualPrelude.Stroke stroke : RitualPrelude.glyph(rune.glyph())) {
            if (glow) line(out, matrix, stroke.ax(), stroke.ay(), stroke.bx(), stroke.by(),
                    0.16F, alpha * rune.alpha() * 0.12F, rune.color());
            line(out, matrix, stroke.ax(), stroke.ay(), stroke.bx(), stroke.by(),
                    0.055F, alpha * rune.alpha(), rune.color());
        }
        pose.popPose();
    }

    /** 受预算约束的程序星屑，不累计实体或每刻申请粒子，取消场景即可全部消失。 */
    private static void sparks(VertexConsumer out, PoseStack pose, Camera camera, float age, float alpha, int stride) {
        if (age >= RitualPrelude.SEALS_END) return;
        int count = age < RitualPrelude.RISE_START ? RitualPrelude.SEED_MOTES : RitualPrelude.SPARKS;
        for (int i = 0; i < count; i += stride) {
            RitualPrelude.Spark mote = RitualPrelude.spark(age, i);
            spark(out, pose, camera, mote.point(), mote.size(), mote.alpha() * alpha, mote.color());
        }
    }

    private static void spark(VertexConsumer out, PoseStack pose, Camera camera, Point p, float size, float alpha, int rgb) {
        spark(out, pose, camera.rotation(), p, size, alpha, rgb);
    }

    static void spark(VertexConsumer out, PoseStack pose, Quaternionf facing, Point p, float size, float alpha, int rgb) {
        if (alpha <= 0) return;
        pose.pushPose();
        pose.translate(p.x(), p.y(), p.z());
        pose.mulPose(facing);
        Matrix4f matrix = pose.last().pose();
        line(out, matrix, -size, 0, size, 0, size * 0.8F, alpha * 0.14F, rgb);
        line(out, matrix, -size * 0.65F, 0, size * 0.65F, 0, size * 0.22F, alpha, rgb);
        line(out, matrix, 0, -size, 0, size, size * 0.16F, alpha, rgb);
        pose.popPose();
    }

    private static void halo(VertexConsumer out, PoseStack pose, RitualPrelude.Halo halo, float alpha, int stride) {
        if (halo.alpha() <= 0) return;
        pose.pushPose();
        pose.translate(0, halo.height(), 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        Matrix4f matrix = pose.last().pose();
        int step = stride == 1 ? 1 : 2;
        for (int i = 0; i < RING_SEGMENTS; i += step) {
            float ax = COS[i] * halo.radius(), ay = SIN[i] * halo.radius();
            float bx = COS[i + step] * halo.radius(), by = SIN[i + step] * halo.radius();
            line(out, matrix, ax, ay, bx, by, halo.width() * 4, alpha * halo.alpha() * 0.13F, halo.color());
            line(out, matrix, ax, ay, bx, by, halo.width(), alpha * halo.alpha(), halo.color());
        }
        pose.popPose();
    }

    private static void trail(VertexConsumer out, Matrix4f m, Point a, Point b, float w, float alpha, int rgb, Camera camera) {
        float dx = b.x() - a.x(), dy = b.y() - a.y(), dz = b.z() - a.z();
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.001F || length > 20 || alpha <= 0) return;
        // 与镜头视线叉乘，避免仅在XY面展宽的旧拖尾从侧面或俯视时消失。
        var look = camera.getLookVector();
        float nx = dy * look.z() - dz * look.y();
        float ny = dz * look.x() - dx * look.z();
        float nz = dx * look.y() - dy * look.x();
        float normal = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (normal < 0.0001F) {
            var left = camera.getLeftVector();
            nx = left.x(); ny = left.y(); nz = left.z(); normal = 1;
        }
        nx *= w / normal; ny *= w / normal; nz *= w / normal;
        vertex(out, m, a.x() - nx, a.y() - ny, a.z() - nz, alpha * 0.2F, rgb);
        vertex(out, m, a.x() + nx, a.y() + ny, a.z() + nz, alpha * 0.2F, rgb);
        vertex(out, m, b.x() + nx, b.y() + ny, b.z() + nz, alpha, rgb);
        vertex(out, m, b.x() - nx, b.y() - ny, b.z() - nz, alpha, rgb);
    }
    static void line(VertexConsumer out, Matrix4f m, float ax, float ay, float bx, float by,
                             float width, float alpha, int rgb) {
        float dx = bx - ax, dy = by - ay;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.00001F || alpha <= 0) return;
        float nx = -dy / length * width * 0.5F, ny = dx / length * width * 0.5F;
        vertex(out, m, ax - nx, ay - ny, 0, alpha, rgb);
        vertex(out, m, ax + nx, ay + ny, 0, alpha, rgb);
        vertex(out, m, bx + nx, by + ny, 0, alpha, rgb);
        vertex(out, m, bx - nx, by - ny, 0, alpha, rgb);
    }
    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, float alpha, int rgb) {
        out.vertex(m, x, y, z).color(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F,
                (rgb & 255) / 255.0F, RitualPrelude.clamp(alpha)).endVertex();
    }
    private RitualPreludeRenderer() { }
}
