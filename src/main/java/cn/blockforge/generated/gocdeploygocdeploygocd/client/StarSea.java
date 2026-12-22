package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.player.Input;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.pipeline.TextureTarget;
import static org.lwjgl.opengl.GL30C.*;

/** One immutable pre-work snapshot. The virtual eye moves independently of the isolated spectator. */
final class StarSea {
    private static final ResourceLocation NOISE=new ResourceLocation(GeneratedMod.MOD_ID,"textures/effect/star_noise.png");
    private static final ResourceLocation ATLAS=new ResourceLocation(GeneratedMod.MOD_ID,"textures/effect/galaxy.png");
    private static final ResourceLocation PAINT=new ResourceLocation(GeneratedMod.MOD_ID,"textures/effect/dream.png");
    private static final ResourceLocation DETAILS=new ResourceLocation(GeneratedMod.MOD_ID,"textures/effect/ornaments.png");
    private static TextureTarget memory;
    private static boolean pending;
    private static final RandomSource rng=RandomSource.create();
    private static final int[] next=new int[5];
    private static final int[] periods={20,30,60,90,120};
    private static final int[] limits={60,90,150,240,300};
    private static final int[] duration={26,190,148,158,242};
    private static int event=-1,began;
    private static float bearing,entryYaw;
    private static float skyYaw(){
        return (float)Math.toRadians(Minecraft.getInstance().player.getYRot()-entryYaw);
    }
    static void prepare(){
        Minecraft m=Minecraft.getInstance();
        if(m.getTextureManager().getTexture(DETAILS,null)==null)
            m.getTextureManager().preload(DETAILS,net.minecraft.Util.backgroundExecutor());
        if(m.getTextureManager().getTexture(PAINT,null)==null)
            m.getTextureManager().preload(PAINT,net.minecraft.Util.backgroundExecutor());
        if(m.getTextureManager().getTexture(ATLAS,null)==null)
            m.getTextureManager().preload(ATLAS,net.minecraft.Util.backgroundExecutor());
    }
    static void begin(int strikeAge){
        var player=Minecraft.getInstance().player;
        entryYaw=player==null?0:player.getYRot();
        RitualClient.quietImpact();
        age=SeaTimeline.initialAge(strikeAge);
        pending=age<SeaTimeline.DURATION;
        event=-1;
        for(int i=0;i<next.length;i++)schedule(i);
    }
    private static void schedule(int i){
        next[i]=age+20*(periods[i]+rng.nextInt(limits[i]-periods[i]+1));
    }
    static boolean awaitingCapture(){return pending;}
    static void cancelCapture(){
        if(pending){
            pending=false;
            age=Math.max(age,SeaTimeline.DURATION);
        }
    }
    private static void release(){
        if(memory!=null){memory.destroyBuffers();memory=null;}
    }
    static void capture(){
        if(!pending)return;
        pending=false;
        copyFrame();
    }
    private static boolean copyFrame(){
        var rt=Minecraft.getInstance().getMainRenderTarget();
        if(rt.width<=0||rt.height<=0||glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING)!=rt.frameBufferId)return false;
        int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        // TextureTarget allocation clears at snapshot resolution and changes the viewport.
        int[] viewport=new int[4];
        glGetIntegerv(GL_VIEWPORT,viewport);
        float scale=Math.min(1f,Math.min(1600f/rt.width,900f/rt.height));
        try{
            int w=Math.max(1,(int)(rt.width*scale)),h=Math.max(1,(int)(rt.height*scale));
            if(memory==null || memory.width!=w || memory.height!=h){
                release();
                memory=new TextureTarget(w,h,false,Minecraft.ON_OSX);
                memory.setFilterMode(GL_LINEAR);
            }
            glBindFramebuffer(GL_READ_FRAMEBUFFER,rt.frameBufferId);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,memory.frameBufferId);
            glBlitFramebuffer(0,0,rt.width,rt.height,0,0,memory.width,memory.height,GL_COLOR_BUFFER_BIT,GL_LINEAR);
            return true;
        }catch(RuntimeException ex){
            release();
            com.mojang.logging.LogUtils.getLogger().warn("GOCDP: 无法捕获过渡帧，保持星海遮挡",ex);
            return false;
        }finally{
            glBindFramebuffer(GL_READ_FRAMEBUFFER,read);glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
            RenderSystem.viewport(viewport[0],viewport[1],viewport[2],viewport[3]);
        }
    }
    private static Vec3 eye=Vec3.ZERO,last=Vec3.ZERO,velocity=Vec3.ZERO;
    private static int age;
    private static float envelope;
    private static Hum hum;
    private static final java.util.List<SoundInstance> notes=new java.util.ArrayList<>();

    static void reset(){
        var sound=Minecraft.getInstance().getSoundManager();
        if(hum!=null)sound.stop(hum);
        notes.forEach(sound::stop);notes.clear();hum=null;
        release();pending=false;event=-1;
        age=0;eye=last=velocity=Vec3.ZERO;envelope=0;
    }
    static void move(Input input){
        var m=Minecraft.getInstance();
        float forward=input.forwardImpulse,lateral=input.leftImpulse;
        double vertical=(input.jumping?1:0)-(input.shiftKeyDown?1:0);
        double speed=m.options.keySprint.isDown()?.43:.21;
        var dir=new Vec3(lateral,vertical,forward);
        if(dir.lengthSqr()>1)dir=dir.normalize();
        dir=dir.xRot((float)Math.toRadians(-m.player.getXRot())).yRot(-skyYaw());
        velocity=velocity.lerp(dir.scale(speed),.27);
        last=eye;eye=eye.add(velocity);
    }
    private static final class Hum extends AbstractTickableSoundInstance {
        Hum(){
            super(SoundEvents.BEACON_AMBIENT,SoundSource.AMBIENT,RandomSource.create());
            relative=true;attenuation=Attenuation.NONE;looping=true;delay=0;pitch=.51f;volume=.01f;
        }
        public void tick(){
            if(!ScarCover.active()||!enabled()){stop();return;}
            volume=.19f*volumeScale()*Math.min(1f,Math.max(0,age-24)/32f);
            pitch=.53f+.025f*(float)Math.sin(age*.011);
        }
    }
    static boolean enabled(){return RitualConfig.STAR_SEA_SOUND.get()&&RitualConfig.SOUND.get();}
    private static float volumeScale(){return envelope*RitualConfig.SOUND_VOLUME.get().floatValue();}
    static boolean ready(){return age>=SeaTimeline.RETIRE;}
    static void tick(boolean draining,int exit){
        var m=Minecraft.getInstance();
        if(m.isPaused())return;
        age++;
        if(age>=SeaTimeline.DURATION)pending=false;
        if(age==SeaTimeline.RETIRE || exit==SeaTimeline.CONTROL)release();
        if(event>=0&&age-began>=duration[event])event=-1;
        if(event<0 && !draining){
            for(int i=0;i<next.length;i++)if(age>=next[i]){
                event=i;began=age;bearing=rng.nextFloat()*6.2831853f;schedule(i);break;
            }
        }
        envelope=exit>0?Math.max(0,1-exit/86f):Math.min(1,envelope+.035f);
        var sounds=m.getSoundManager();
        if(!enabled()){
            if(hum!=null){sounds.stop(hum);hum=null;}
            notes.forEach(sounds::stop);notes.clear();return;
        }
        notes.removeIf(n->!sounds.isActive(n));
        if(age<24)return;
        if(hum==null){hum=new Hum();sounds.play(hum);}
        if(!draining&&age==34)chime(SoundEvents.AMETHYST_BLOCK_BREAK,.59f,.18f);
        if(!draining&&age%97==68){
            float pitch=switch((age/97)%4){case 0->.595f;case 1->.89f;case 2->.707f;default->1.19f;};
            chime(SoundEvents.AMETHYST_BLOCK_CHIME,pitch,.29f);
            chime(SoundEvents.AMETHYST_BLOCK_RESONATE,pitch*1.5f,.12f);
        }
    }
    private static void chime(SoundEvent sound,float pitch,float volume){
        var n=SimpleSoundInstance.forLocalAmbience(sound,pitch,volume*volumeScale());
        notes.add(n);Minecraft.getInstance().getSoundManager().play(n);
    }
    static boolean draw(int exit){
        var shader=RitualRenderTypes.starSea;
        if(shader==null)return false;
        Minecraft m=Minecraft.getInstance();
        var window=m.getWindow();
        float ratio=(float)window.getWidth()/Math.max(1,window.getHeight());
        float half=(float)Math.tan(Math.toRadians(m.options.fov().get()*.5));
        float dt=m.isPaused()?0:m.getFrameTime();
        boolean recover=exit>SeaTimeline.DARK;
        boolean live=recover && exit<SeaTimeline.CONTROL && copyFrame();
        float elapsed=exit==0||exit==SeaTimeline.DARK?exit:exit+dt;
        shader.safeGetUniform("Exit").set(elapsed/20,live?1f:0f,0f,0f);
        Vec3 p=last.lerp(eye,dt);
        float yaw=skyYaw(),pitch=(float)Math.toRadians(m.player.getXRot());
        shader.safeGetUniform("Lens").set(yaw,pitch,ratio,half);
        shader.safeGetUniform("Motion").set((float)p.x,(float)p.y,(float)p.z,(float)velocity.length());
        shader.safeGetUniform("Clock").set((age+dt)/20,2*half/Math.max(1,window.getHeight()),RitualConfig.REST_MODE.get()==2?0f:1f,envelope);
        shader.safeGetUniform("Event").set((float)event,event<0?0f:(age-began+dt)/duration[event],bearing,memory==null||recover?0f:1f);
        int prev4=RenderSystem.getShaderTexture(4);
        RenderSystem.setShaderTexture(4,DETAILS);
        int prev3=RenderSystem.getShaderTexture(3);
        RenderSystem.setShaderTexture(3,PAINT);
        int prev1=RenderSystem.getShaderTexture(1),prev2=RenderSystem.getShaderTexture(2);
        RenderSystem.setShaderTexture(1,ATLAS);
        RenderSystem.setShaderTexture(2,memory==null?RenderSystem.getShaderTexture(1):memory.getColorTextureId());
        int previousTexture=RenderSystem.getShaderTexture(0);
        RenderSystem.setShaderTexture(0,NOISE);
        RenderSystem.disableDepthTest();RenderSystem.depthMask(false);
        if(recover){RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();}
        else RenderSystem.disableBlend();
        try{
            RenderSystem.setShader(()->shader);
            var b=Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
            b.vertex(-1,-1,0).endVertex();b.vertex(1,-1,0).endVertex();
            b.vertex(1,1,0).endVertex();b.vertex(-1,1,0).endVertex();
            BufferUploader.drawWithShader(b.end());
        }finally{
            RenderSystem.setShaderTexture(0,previousTexture);
            RenderSystem.setShaderTexture(4,prev4);
            RenderSystem.setShaderTexture(3,prev3);
            RenderSystem.setShaderTexture(1,prev1);RenderSystem.setShaderTexture(2,prev2);
            RenderSystem.depthMask(true);RenderSystem.enableDepthTest();
            RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        }
        return true;
    }
}
