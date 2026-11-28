package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.BufferUtils;

/** 通过同一状态管理器恢复状态，避免原生属性栈与缓存失配。 */
final class LegacyRenderState implements AutoCloseable {
    private final boolean lighting=GL11.glIsEnabled(GL11.GL_LIGHTING),cull=GL11.glIsEnabled(GL11.GL_CULL_FACE),fog=GL11.glIsEnabled(GL11.GL_FOG),depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),alpha=GL11.glIsEnabled(GL11.GL_ALPHA_TEST),blend=GL11.glIsEnabled(GL11.GL_BLEND),texture=GL11.glIsEnabled(GL11.GL_TEXTURE_2D),depthMask=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
    private final int textureId=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D),depthFunc=GL11.glGetInteger(GL11.GL_DEPTH_FUNC),srcRGB=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),dstRGB=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),srcAlpha=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),dstAlpha=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
    private final int env=GL11.glGetTexEnvi(GL11.GL_TEXTURE_ENV,GL11.GL_TEXTURE_ENV_MODE),combine=GL11.glGetTexEnvi(GL11.GL_TEXTURE_ENV,GL13.GL_COMBINE_RGB),source=GL11.glGetTexEnvi(GL11.GL_TEXTURE_ENV,GL13.GL_SOURCE0_RGB);
    private final float[] color=new float[4];
    LegacyRenderState(){java.nio.FloatBuffer buffer=BufferUtils.createFloatBuffer(16);GL11.glGetFloat(GL11.GL_CURRENT_COLOR,buffer);for(int i=0;i<4;i++)color[i]=buffer.get(i);}
    @Override public void close(){
        if(lighting)GlStateManager.enableLighting();else GlStateManager.disableLighting();
        if(cull)GlStateManager.enableCull();else GlStateManager.disableCull();
        if(fog)GlStateManager.enableFog();else GlStateManager.disableFog();
        if(depth)GlStateManager.enableDepth();else GlStateManager.disableDepth();
        if(alpha)GlStateManager.enableAlpha();else GlStateManager.disableAlpha();
        if(blend)GlStateManager.enableBlend();else GlStateManager.disableBlend();
        if(texture)GlStateManager.enableTexture2D();else GlStateManager.disableTexture2D();
        GlStateManager.depthMask(depthMask);GlStateManager.depthFunc(depthFunc);
        GlStateManager.tryBlendFuncSeparate(srcRGB,dstRGB,srcAlpha,dstAlpha);
        GlStateManager.bindTexture(textureId);GlStateManager.color(color[0],color[1],color[2],color[3]);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV,GL11.GL_TEXTURE_ENV_MODE,env);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV,GL13.GL_COMBINE_RGB,combine);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV,GL13.GL_SOURCE0_RGB,source);
    }
}
