package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL32C;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.*;
import static org.lwjgl.opengl.GL30C.*;

/** Only blue and grand seal strokes enter this target. Share the world's depth for
 * testing, never clear it or write to it. Unsupported targets use direct strokes. */
final class RitualBloom {
    private static int target, texture, width, height, previous, idle;
    private static final int[] viewport = new int[4];
    private static final float[] CLEAR = {0,0,0,0};

    static void beginFrame() {
        if (target != 0 && ++idle > 90) release();
    }

    private static void release() {
        if (target != 0) glDeleteFramebuffers(target);
        if (texture != 0) glDeleteTextures(texture);
        texture = target = width = height = 0;
    }

    private static boolean allocate(int w, int h) {
        release();
        int bound = glGetInteger(GL_TEXTURE_BINDING_2D);
        try {
            texture = glGenTextures();
            glBindTexture(GL_TEXTURE_2D,texture);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAX_LEVEL, 5);
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
            if (glGetTexLevelParameteri(GL_TEXTURE_2D,0,GL_TEXTURE_WIDTH)!=w) {
                release();
                return false;
            }
            width = w;
            height = h;
            target = glGenFramebuffers();
            return target != 0;
        } finally {
            glBindTexture(GL_TEXTURE_2D,bound);
        }
    }

    static boolean begin() {
        if (RitualRenderTypes.bloom == null) return false;
        var rt = Minecraft.getInstance().getMainRenderTarget();
        previous = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        if (previous <= 0 || previous != rt.frameBufferId || rt.getDepthTextureId() <= 0 ||
                glGetInteger(GL32C.GL_SAMPLES)>1 || glGetInteger(GL32C.GL_PIXEL_UNPACK_BUFFER_BINDING)!=0 ||
                glGetFramebufferAttachmentParameteri(GL_DRAW_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,
                        GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME) != rt.getDepthTextureId()) return false;
        glGetIntegerv(GL_VIEWPORT,viewport);
        if (viewport[0]!=0 || viewport[1]!=0 || viewport[2]!=rt.width || viewport[3]!=rt.height) return false;
        if ((target==0 || width!=rt.width || height!=rt.height) && !allocate(rt.width,rt.height)) return false;
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,texture,0);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,rt.getDepthTextureId(),0);
        if (glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE) {
            restore();
            return false;
        }
        glClearBufferfv(GL_COLOR,0,CLEAR);
        idle = 0;
        return true;
    }

    static void restore() {
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,0,0);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,previous);
    }

    static void composite(RitualBuffers buffers,float glow) {
        int bound = glGetInteger(GL_TEXTURE_BINDING_2D);
        try {
            glBindTexture(GL_TEXTURE_2D,texture);
            glGenerateMipmap(GL_TEXTURE_2D);
        } finally {
            glBindTexture(GL_TEXTURE_2D,bound);
        }
        RitualRenderTypes.bloom.setSampler("SealLight",texture);
        VertexConsumer out=buffers.getBuffer(RitualRenderTypes.BLOOM);
        out.vertex(-1,-1,0).color(1F,1F,1F,1F).uv(glow,0).endVertex();
        out.vertex( 1,-1,0).color(1F,1F,1F,1F).uv(glow,0).endVertex();
        out.vertex( 1, 1,0).color(1F,1F,1F,1F).uv(glow,0).endVertex();
        out.vertex(-1, 1,0).color(1F,1F,1F,1F).uv(glow,0).endVertex();
        buffers.endBatch(RitualRenderTypes.BLOOM);
    }
    private RitualBloom() {}
}
