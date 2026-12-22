package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.util.Random;

/** Opaque star sea with a shader-independent fallback. GUI pre is after hand/post-processing; F1 skips GUI entirely. */
@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID,value=Dist.CLIENT)
public final class ScarCover {
    private static boolean entering,locked,draining,drawn,hidden;
    private static int stable,exit;
    static boolean blocksWorld(){return active() && exit<SeaTimeline.DARK;}
    private static boolean painting(){return active()||exit>=SeaTimeline.CONTROL;}
    private static float walk,side;
    private record Star(float u,float v,int color){}
    private static final Star[] STARS=new Star[2200];
    static {
        Random r=new Random(64);
        int[] tint={0xff506a9f,0xff7891c1,0xff729dbf,0xffa1b4d6,0xffb6c5df};
        for(int i=0;i<STARS.length;i++)STARS[i]=new Star(r.nextFloat(),r.nextFloat(),tint[r.nextInt(tint.length)]);
    }
    static boolean active(){return entering||locked||(draining && exit<SeaTimeline.CONTROL);}
    static void clear(){StarSea.reset();entering=locked=draining=false;stable=exit=0;walk=side=0;}
    static void receive(ScarSync s){
        int age=-1;
        for(var v:s.zones()){
            if(v.affected()&&v.scar().scale()>1&&v.reveal()==0)age=Math.max(age,v.age());
        }
        if(age>=0)StarSea.prepare();
        if(age>=SeaTimeline.FREEZE){
            if(draining)clear();
            if(!active())StarSea.begin(age);
            entering=age<SeaTimeline.ISOLATE;
            if(!entering)StarSea.cancelCapture();
            locked=!entering;draining=false;stable=0;
        }else if(entering||locked){entering=false;locked=false;draining=true;stable=0;StarSea.cancelCapture();}
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void input(MovementInputUpdateEvent e){
        if(!active())return;
        var i=e.getInput();
        StarSea.move(i);
        walk+=i.forwardImpulse*.009f;side+=i.leftImpulse*.009f;
        i.forwardImpulse=i.leftImpulse=0;
        i.up=i.down=i.left=i.right=i.jumping=i.shiftKeyDown=false;
        e.getEntity().setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }
    @SubscribeEvent public static void interaction(InputEvent.InteractionKeyMappingTriggered e){
        if(active()){e.setCanceled(true);e.setSwingHand(false);}
    }
    @SubscribeEvent public static void inventory(InputEvent.Key e){
        var m=Minecraft.getInstance();
        if(active()&&m.player!=null&&m.player.isSpectator()&&m.screen==null&&
           e.getAction()==org.lwjgl.glfw.GLFW.GLFW_PRESS&&m.options.keyInventory.matches(e.getKey(),e.getScanCode())){
            while(m.options.keyInventory.consumeClick()){}
            m.setScreen(new RitualCameraInventoryScreen());
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(ScarView.changedWorld()){ScarView.clear();return;}
        if(e.phase!=TickEvent.Phase.END||!painting()||Minecraft.getInstance().isPaused())return;
        StarSea.tick(draining,exit);
        // Wait until the local light and chunk render queues have both settled.
        if(!draining || !StarSea.ready())return;
        var m=Minecraft.getInstance();
        if(m.level==null||m.player==null)return;
        if(exit<SeaTimeline.DARK){
            exit=SeaTimeline.advance(exit,false);
            return;
        }
        if(!RitualCameraClient.active() && m.level.hasChunkAt(m.player.blockPosition())&&m.levelRenderer.hasRenderedAllChunks()
           &&!m.level.getLightEngine().hasLightWork()){
            stable=Math.min(6,stable+1);
        }else stable=0;
        exit=SeaTimeline.advance(exit,stable>=6);
        if(exit>=SeaTimeline.END)clear();
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void vignette(RenderGuiOverlayEvent.Pre e){
        // The world vignette uses destination colour blending. Keep world shadows off the opaque sky.
        if(active()&&e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.VIGNETTE.id()))
            e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void gui(RenderGuiEvent.Pre e){
        if(hidden){
            Minecraft.getInstance().options.hideGui=true;
            hidden=false;
            e.setCanceled(true);
        }
        if(painting()||ScarView.obscured()){paint(e.getGuiGraphics());drawn=true;}
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void frame(TickEvent.RenderTickEvent e){
        var m=Minecraft.getInstance();
        if(e.phase==TickEvent.Phase.START){
            drawn=false;
            // F1 skips Gui.render entirely. Enter the GUI pass, paint before
            // overlays and cancel the HUD in Pre. Restore F1 even on a skipped pass.
            hidden=m.options.hideGui&&m.level!=null&&m.player!=null&&(painting()||ScarView.obscured());
            if(hidden)m.options.hideGui=false;
            return;
        }
        if(hidden){m.options.hideGui=true;hidden=false;}
        if(!drawn&&(painting()||ScarView.obscured())&&m.player!=null&&m.level!=null&&m.screen==null&&m.getOverlay()==null){
            m.getMainRenderTarget().bindWrite(true);
            paint(new GuiGraphics(m,m.renderBuffers().bufferSource()));
        }
    }
    private static float wrap(float f){return f-(float)Math.floor(f);}
    private static void paint(GuiGraphics g){
        var m=Minecraft.getInstance();
        if(m.player==null)return;
        int w=g.guiWidth(),h=g.guiHeight();
        float yaw=m.player.getYRot()/360f,pitch=m.player.getXRot()/90f;
        int line=(int)(h*(.6f-1.25f*pitch));
        if(ScarView.obscured()){
            // Keep the sea until it goes dark, then skip the live capture and residual ink.
            g.fill(0,0,w,h,0xff000000);
            g.flush();
            if(exit>=SeaTimeline.DARK || !painting())return;
        }
        if(entering)StarSea.capture();
        if(exit>=SeaTimeline.DARK){
            g.flush();
            if(StarSea.draw(exit))return;
            int alpha=Math.max(0,255*(SeaTimeline.CONTROL-exit)/40);
            if(alpha>0)g.fill(0,0,w,h,alpha<<24);
            return;
        }
        g.fill(0,0,w,h,0xff000000);
        g.flush();
        if(StarSea.draw(exit))return;
        g.fillGradient(0,line-h*2,w,line-h/3,0xff030417,0xff172d69);
        g.fillGradient(0,line-h/3,w,line-h/10,0xff172d69,0xff253963);
        g.fillGradient(0,line-h/10,w,line,0xff253963,0xff210415);
        for(int n=0;n<STARS.length;n++){
            var star=STARS[n];
            float u=wrap(star.u-yaw+(n%7)*side*.003f);
            if(u>.32f)continue;
            int x=(int)(u*w/.32f),y=line-(int)(star.v*h*1.85);
            if(y<0||y>=h)continue;
            g.fill(x,y,x+1,y+1,star.color);
            if(n%23==0){g.fill(x-2,y,x+3,y+1,0x88dbdaff);g.fill(x,y-2,x+1,y+3,0x88dbdaff);}
        }
        for(int n=0;n<170;n++){
            var star=STARS[n];
            int x=(int)(w*wrap(star.u-yaw*3+side*(n%5+1)*.17f));
            int y=line+(int)(1.7f*h*wrap(star.v+walk*(n%4+1)*.12f));
            if(y<0||y>=h)continue;
            g.fill(x,y,x+1,y+3,0xffac0c29);g.fill(x+1,y+1,x+2,y+2,0xffeb1734);
        }
        g.flush();
    }
}
