package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * 仪式几何的即时缓冲。
 * <p>1.21.11 的自定义管线已经直接提供加色、只取透明轮廓和实心光柱着色，
 * 不再需要按光影兼容分支换用原版材质或运行时遮罩贴图。
 */
final class RitualBuffers {
    private final MultiBufferSource.BufferSource source = MultiBufferSource.immediate(new ByteBufferBuilder(131072));

    void begin(boolean compatible) { }

    RitualMesh getBuffer(RenderType type) {
        return new RitualMesh.Direct(source.getBuffer(type));
    }

    void endBatch(RenderType type) { source.endBatch(type); }
}
