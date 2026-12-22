package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID,value=Dist.CLIENT)
public final class ChristmasSnow {
    private static final ResourceLocation SNOW=new ResourceLocation("minecraft","textures/block/snow.png");
    private static double wrap(double x,double span) {
        return x-span*Math.floor(x/span+.5);
    }

    // A repeating volume in world coordinates, independent of biome, weather and particle limits.
    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc=Minecraft.getInstance();
        var world=mc.level;
        if(world==null || mc.player==null || !mc.player.getItemBySlot(EquipmentSlot.HEAD).is(NukeRegistry.HAT.get())) return;
        var camera=event.getCamera();
        var eye=camera.getPosition();
        var pose=event.getPoseStack();
        var buffers=mc.renderBuffers().bufferSource();
        var type=RenderType.entityTranslucent(SNOW);
        var vertices=buffers.getBuffer(type);
        double time=world.getGameTime()+event.getPartialTick();
        var pos=new BlockPos.MutableBlockPos();
        boolean roof=world.dimensionType().hasCeiling();
        for(int i=0;i<1800;i++) {
            double x=wrap(i*7.92821+.59*Math.sin(i+time*.045)+time*.012-eye.x,26);
            double z=wrap(i*14.37671+.4*Math.cos(i*7+time*.038)-eye.z,26);
            double y=wrap(i*3.62713-time*(.062+.008*(i%9))-eye.y,18);
            double range=x*x+z*z+y*y;
            if(range<.36 || range>156) continue;
            int bx=Mth.floor(eye.x+x), bz=Mth.floor(eye.z+z);
            pos.set(bx,Mth.floor(eye.y+y),bz);
            if(!world.hasChunkAt(pos)) continue;
            if(roof ? !world.isEmptyBlock(pos) : pos.getY()<world.getHeight(Heightmap.Types.MOTION_BLOCKING,bx,bz)) continue;
            float alpha=(float)(.87*Math.min(1,(156-range)/60)*Math.min(1,9-Math.abs(y)));
            float size=.016f+.005f*(i%5);
            pose.pushPose();
            pose.translate(x,y,z);
            pose.mulPose(camera.rotation());
            var m=pose.last();
            vertex(vertices,m,-size,-size,0,1,alpha);
            vertex(vertices,m,size,-size,1,1,alpha);
            vertex(vertices,m,size,size,1,0,alpha);
            vertex(vertices,m,-size,size,0,0,alpha);
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    private static void vertex(VertexConsumer v,PoseStack.Pose pose,float x,float y,float u,float w,float alpha) {
        v.vertex(pose.pose(),x,y,0).color(.91f,.96f,1f,alpha).uv(u,w)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(),0,0,1).endVertex();
    }
}
