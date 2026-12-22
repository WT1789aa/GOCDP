package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.io.IOException;
import java.io.UncheckedIOException;

/** 阵面兼容路径使用原版材质，光柱使用独立无雾纯色材质；不反射或依赖 Oculus 内部接口。 */
final class RitualBuffers {
    private static final ResourceLocation ATLAS = id("textures/effect/ritual_atlas.png");
    private static final ResourceLocation RUNE = id("textures/effect/construction_rune.png");
    private static final ResourceLocation RUNE_MASK = id("runtime/construction_rune_alpha");
    private static final RenderType MAIN = RenderType.entityTranslucentEmissive(ATLAS, false);
    private static final RenderType MASKED_RUNE = RenderType.entityTranslucentEmissive(RUNE_MASK, false);
    private final MultiBufferSource.BufferSource source = MultiBufferSource.immediate(new BufferBuilder(131072));
    private boolean compatible;
    private static boolean masksReady;

    void begin(boolean compatible) {
        this.compatible = compatible;
        if (compatible && !masksReady) reloadMasks(Minecraft.getInstance().getResourceManager());
    }

    private RenderType type(RenderType legacy) {
        if (!compatible || legacy == RitualRenderTypes.REFRACT || legacy == RitualRenderTypes.LENS
                || legacy == RitualRenderTypes.REST || legacy == RitualRenderTypes.BLOOM) return legacy;
        if (legacy == RitualRenderTypes.COLOR) return RitualRenderTypes.COMPAT_COLOR;
        if (legacy == RitualRenderTypes.TEXTURE) return MAIN;
        if (legacy == RitualRenderTypes.PURPLE_BEAM) return RitualRenderTypes.COMPAT_PURPLE_BEAM;
        if (legacy == RitualRenderTypes.EARTH_RUNES) return RitualRenderTypes.COMPAT_EARTH_RUNES;
        if (legacy == RitualRenderTypes.ATLAS_GLOW || legacy == RitualRenderTypes.BEAM_GLOW) return legacy;
        return MASKED_RUNE;
    }

    VertexConsumer getBuffer(RenderType legacy) {
        VertexConsumer out = source.getBuffer(type(legacy));
        boolean textured = legacy == RitualRenderTypes.TEXTURE || legacy == RitualRenderTypes.ETCHING_RUNES
                || legacy == RitualRenderTypes.FLYING_RUNES;
        return compatible && textured
                ? new EmissiveVertices(out, legacy == RitualRenderTypes.FLYING_RUNES) : out;
    }

    void endBatch(RenderType legacy) { source.endBatch(type(legacy)); }

    /** 原图RGB不改：仅在资源重载时为原有符文提取透明轮廓。 */
    private static void reloadMasks(ResourceManager manager) {
        mask(manager, RUNE, RUNE_MASK, false);
        masksReady = true;
    }

    private static void mask(ResourceManager manager, ResourceLocation original, ResourceLocation destination, boolean blur) {
        try (var stream = manager.getResourceOrThrow(original).open()) {
            NativeImage image = NativeImage.read(stream);
            image.applyToAllPixels(pixel -> (pixel & 0xFF000000) | 0x00FFFFFF);
            DynamicTexture texture = new DynamicTexture(image);
            texture.setFilter(blur, false);
            Minecraft.getInstance().getTextureManager().register(destination, texture);
        } catch (IOException failure) {
            throw new UncheckedIOException("无法读取仪式透明轮廓：" + original, failure);
        }
    }

    @Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Reload {
        @SubscribeEvent
        public static void register(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> {
                // 延迟到下一次实际绘制，确保 TextureManager 已完成自己的资源重载。
                masksReady = false;
            });
        }
    }

    /** 按四边形计算真实法线，完整提交 NEW_ENTITY，包含双面阵面、竖直光柱和倾斜符文。 */
    private static final class EmissiveVertices implements VertexConsumer {
        private final VertexConsumer target;
        private final boolean white;
        private final double[][] positions = new double[4][3];
        private final float[][] uv = new float[4][2];
        private final int[][] colors = new int[4][4];
        private int index;
        private int[] defaultColor;
        EmissiveVertices(VertexConsumer target, boolean white) { this.target = target; this.white = white; }
        public VertexConsumer vertex(double x, double y, double z) {
            positions[index][0] = x; positions[index][1] = y; positions[index][2] = z;
            if (defaultColor != null) color(defaultColor[0], defaultColor[1], defaultColor[2], defaultColor[3]);
            return this;
        }
        public VertexConsumer color(int r, int g, int b, int a) {
            colors[index][0] = white ? 255 : r; colors[index][1] = white ? 255 : g;
            colors[index][2] = white ? 255 : b; colors[index][3] = a;
            return this;
        }
        public VertexConsumer uv(float u, float v) { uv[index][0] = u; uv[index][1] = v; return this; }
        public VertexConsumer overlayCoords(int u, int v) { return this; }
        public VertexConsumer uv2(int u, int v) { return this; }
        public VertexConsumer normal(float x, float y, float z) { return this; }
        public void defaultColor(int r, int g, int b, int a) { defaultColor = new int[]{r, g, b, a}; }
        public void unsetDefaultColor() { defaultColor = null; }
        public void endVertex() {
            if (++index != 4) return;
            double ax = positions[1][0] - positions[0][0], ay = positions[1][1] - positions[0][1], az = positions[1][2] - positions[0][2];
            double bx = positions[2][0] - positions[0][0], by = positions[2][1] - positions[0][1], bz = positions[2][2] - positions[0][2];
            double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (length < 1.0E-10) { nx = 0; ny = 1; nz = 0; length = 1; }
            for (int i = 0; i < 4; i++) {
                target.vertex(positions[i][0], positions[i][1], positions[i][2])
                        .color(colors[i][0], colors[i][1], colors[i][2], colors[i][3]).uv(uv[i][0], uv[i][1])
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                        .normal((float) (nx / length), (float) (ny / length), (float) (nz / length)).endVertex();
            }
            index = 0;
        }
    }
    private static ResourceLocation id(String path) { return new ResourceLocation(GeneratedMod.MOD_ID, path); }
}
