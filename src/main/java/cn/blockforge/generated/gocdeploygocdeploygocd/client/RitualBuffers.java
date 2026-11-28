package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

final class RitualBuffers {
    private final Tessellator tessellator=new Tessellator(2097152);
    private RitualRenderTypes current;
    private boolean compatible;
    void begin(boolean compatible){this.compatible=compatible;}
    VertexConsumer getBuffer(RitualRenderTypes type){
        if(current!=null)endBatch(current);
        current=type;
        GlStateManager.disableLighting();GlStateManager.disableCull();GlStateManager.disableFog();
        GlStateManager.enableDepth();GlStateManager.depthFunc(GL11.GL_LEQUAL);GlStateManager.depthMask(type.depth);
        GlStateManager.disableAlpha();GlStateManager.color(1,1,1,1);
        if(type.depth)GlStateManager.disableBlend();else{
            GlStateManager.enableBlend();
            boolean additive=type.additive||(!compatible&&type==RitualRenderTypes.TEXTURE);
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA,additive?GL11.GL_ONE:GL11.GL_ONE_MINUS_SRC_ALPHA,GL11.GL_ONE,GL11.GL_ZERO);
        }
        if(type.texture!=null){GlStateManager.enableTexture2D();Minecraft.getMinecraft().getTextureManager().bindTexture(type.texture);}
        else GlStateManager.disableTexture2D();
        boolean mask=type==RitualRenderTypes.FLYING_RUNES||type==RitualRenderTypes.ETCHING_RUNES;
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV,GL11.GL_TEXTURE_ENV_MODE,mask?org.lwjgl.opengl.GL13.GL_COMBINE:GL11.GL_MODULATE);
        if(mask){
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV,org.lwjgl.opengl.GL13.GL_COMBINE_RGB,GL11.GL_REPLACE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV,org.lwjgl.opengl.GL13.GL_SOURCE0_RGB,org.lwjgl.opengl.GL13.GL_PRIMARY_COLOR);
        }
        tessellator.getBuffer().begin(GL11.GL_QUADS,type.texture==null?DefaultVertexFormats.POSITION_COLOR:DefaultVertexFormats.POSITION_TEX_COLOR);
        return new VertexConsumer(tessellator.getBuffer(),type);
    }
    void endBatch(RitualRenderTypes type){if(current!=null){tessellator.draw();current=null;}}
    void finish(){if(current!=null)endBatch(current);}
}
