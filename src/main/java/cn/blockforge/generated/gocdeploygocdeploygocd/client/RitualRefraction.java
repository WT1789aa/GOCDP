package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConfig;
import cn.blockforge.generated.gocdeploygocdeploygocd.Scar;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandSeal;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualRelief;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualSatelliteStyle;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualTimeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.systems.RenderSystem;
import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.Impact;
import org.lwjgl.opengl.GL32C;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL12C.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL14C.GL_DEPTH_COMPONENT24;
import static org.lwjgl.opengl.GL30C.*;

/** Sample one immutable pre-seal snapshot per frame, never a live draw attachment.
 * Keep the original satellite pass independent of the late, screen-space lens. */
final class RitualRefraction {
    private static int color, depth, width, height;
    private static int fractureTexture;
    private static float pendingFade, pendingHeight;
    private static final FractureTiles tiles = new FractureTiles();
    private static boolean checked, ready;
    private static int snapshotTarget;
    private static String reason = "", blueState = "", grandState = "";
    private static int idle;
    private static final int[] viewport = new int[4];

    static void beginFrame() {
        checked = ready = false;
        pendingFade = 0;
        if (color != 0 && ++idle > 90) {
            release();
            blueState = grandState = "";
        }
    }

    private static void release() {
        RelicMap.reset();
        if (fractureTexture != 0) glDeleteTextures(fractureTexture);
        fractureTexture = 0;
        if (color != 0) glDeleteTextures(color);
        if (depth != 0) glDeleteTextures(depth);
        width = height = color = depth = 0;
    }

    private static int allocate(int w, int h, boolean z) {
        int id = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, id);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, z ? GL_NEAREST : GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, z ? GL_NEAREST : GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexImage2D(GL_TEXTURE_2D, 0, z ? GL_DEPTH_COMPONENT24 : GL_RGBA8, w, h, 0,
                z ? GL_DEPTH_COMPONENT : GL_RGBA, z ? GL_UNSIGNED_INT : GL_UNSIGNED_BYTE, 0L);
        if (glGetTexLevelParameteri(GL_TEXTURE_2D, 0, GL_TEXTURE_WIDTH) == w) return id;
        glDeleteTextures(id);
        return 0;
    }

    private static boolean skip(String message) {
        reason = message;
        return false;
    }
    private static boolean capture(boolean lens) {
        RenderTarget rt = Minecraft.getInstance().getMainRenderTarget();
        int draw = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        int read = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        if (checked) return ready && (draw == snapshotTarget || skip("framebuffer changed"));
        checked = true;
        snapshotTarget = draw;
        if (draw <= 0 || rt.width <= 0 || rt.height <= 0) return skip("no world framebuffer");
        if (glGetInteger(GL_DRAW_BUFFER) != GL_COLOR_ATTACHMENT0 ||
                glGetInteger(GL32C.GL_SAMPLES) > 1 || glGetInteger(GL32C.GL_PIXEL_UNPACK_BUFFER_BINDING) != 0)
            return skip("unsupported target or multisampling");
        int rgb = glGetFramebufferAttachmentParameteri(GL_DRAW_FRAMEBUFFER, GL_COLOR_ATTACHMENT0,
                GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME);
        int z = glGetFramebufferAttachmentParameteri(GL_DRAW_FRAMEBUFFER, GL_DEPTH_ATTACHMENT,
                GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME);
        if (rgb <= 0 || z <= 0) return skip("missing world color/depth");
        if (!lens && (draw != rt.frameBufferId || read != draw || glGetInteger(GL_READ_BUFFER) != GL_COLOR_ATTACHMENT0
                || rgb != rt.getColorTextureId() || z != rt.getDepthTextureId())) return skip("satellite target");
        glGetIntegerv(GL_VIEWPORT, viewport);
        if (viewport[0] != 0 || viewport[1] != 0 || viewport[2] != rt.width || viewport[3] != rt.height)
            return skip("viewport differs from main target");
        int bound = glGetInteger(GL_TEXTURE_BINDING_2D);
        // After post-processing the read target can still be the shader pack's scratch buffer.
        // Read the actual world color/depth, then restore BOTH the read selector and binding.
        if (read != draw) glBindFramebuffer(GL_READ_FRAMEBUFFER,draw);
        int selector = glGetInteger(GL_READ_BUFFER);
        try {
            if (selector != GL_COLOR_ATTACHMENT0) glReadBuffer(GL_COLOR_ATTACHMENT0);
            if (glCheckFramebufferStatus(GL_READ_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE)
                return skip("incomplete world framebuffer");
            if (width != rt.width || height != rt.height) {
                release();
                color = allocate(rt.width, rt.height, false);
                depth = allocate(rt.width, rt.height, true);
                if (depth == 0 || color == 0) { release(); return skip("snapshot allocation failed"); }
                width = rt.width;
                height = rt.height;
            }
            glBindTexture(GL_TEXTURE_2D, color);
            glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
            glBindTexture(GL_TEXTURE_2D, depth);
            glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        } finally {
            glBindTexture(GL_TEXTURE_2D, bound);
            if (selector != GL_COLOR_ATTACHMENT0) glReadBuffer(selector);
            if (read != draw) glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
        }
        reason = "";
        idle = 0;
        ready = true;
        return true;
    }

    private static boolean projectFracture(Matrix4f clip, RitualClient.Visual scene, Vec3 a, float tick) {
        if (tick<=46 || tick>=200) return false;
        if (scene.fracture==null) scene.fracture = new cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.SkyFracture(
                RitualTimeline.grandHeight(scene.sealHeight));
        tiles.project(scene.fracture,tick,new Matrix4f(clip).translate((float)a.x,(float)a.y+.08f,(float)a.z),
                width,height,.5f*height*Math.abs(RenderSystem.getProjectionMatrix().m11()));
        int bound=glGetInteger(GL_TEXTURE_BINDING_2D);
        int row=glGetInteger(GL_UNPACK_ROW_LENGTH);
        int sx=glGetInteger(GL_UNPACK_SKIP_PIXELS), sy=glGetInteger(GL_UNPACK_SKIP_ROWS);
        try {
            glPixelStorei(GL_UNPACK_ROW_LENGTH,0);
            glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);
            glPixelStorei(GL_UNPACK_SKIP_ROWS,0);
            if (fractureTexture==0) {
                fractureTexture=glGenTextures();
                glBindTexture(GL_TEXTURE_2D,fractureTexture);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA32F,FractureTiles.WIDTH,FractureTiles.HEIGHT,
                        0,GL_RGBA,GL_FLOAT,0L);
                if (glGetTexLevelParameteri(GL_TEXTURE_2D,0,GL_TEXTURE_WIDTH)==0) {
                    glDeleteTextures(fractureTexture);
                    fractureTexture=0;
                    return false;
                }
            } else glBindTexture(GL_TEXTURE_2D,fractureTexture);
            glTexSubImage2D(GL_TEXTURE_2D,0,0,0,FractureTiles.WIDTH,FractureTiles.HEIGHT,GL_RGBA,GL_FLOAT,tiles.data);
            return true;
        } finally {
            glPixelStorei(GL_UNPACK_ROW_LENGTH,row);
            glPixelStorei(GL_UNPACK_SKIP_PIXELS,sx);
            glPixelStorei(GL_UNPACK_SKIP_ROWS,sy);
            glBindTexture(GL_TEXTURE_2D,bound);
        }
    }

    /** Run once before any ritual geometry. Reuse the existing immutable color/depth pair. */
    static boolean rest(RitualBuffers buffers, Matrix4f view, RitualClient.Visual scene,
                        Vec3 camera, Impact.Frame f, float t, float fade, float flash) {
        var shader = RitualRenderTypes.rest;
        if (shader == null || !capture(true)) return false;
        Vec3 a = scene.origin.subtract(camera);
        Matrix4f clip = new Matrix4f(RenderSystem.getProjectionMatrix())
                .mul(RenderSystem.getModelViewMatrix()).mul(view);
        Matrix4f inverse = new Matrix4f(clip).invert();
        if (!inverse.isFinite()) return false;
        var p = clip.transform(new org.joml.Vector4f((float)a.x,(float)a.y,(float)a.z,1));
        shader.setSampler("WorldColor", color);
        shader.setSampler("WorldDepth", depth);
        shader.safeGetUniform("Unproject").set(inverse);
        shader.safeGetUniform("Tone").set((float)f.grey(),(float)f.ink(),flash,(float)f.restore());
        boolean active=projectFracture(clip,scene,a,t);
        shader.setSampler("Fractures",active ? fractureTexture : color);
        if (active && t>=79) {
            pendingFade=fade;
            pendingHeight=RitualTimeline.grandHeight(scene.sealHeight);
        }
        shader.safeGetUniform("Action").set((float)f.bend(),active && t<79 ? 1f : 0f,(float)f.fold(),(float)f.front());
        float move = RitualConfig.REST_MODE.get()==2 ? .35F : 1F;
        shader.safeGetUniform("Style").set(move, p.w>.1F ? 1F : 0F,
                p.w>.1F ? .5F+.5F*p.x/p.w : .5F, p.w>.1F ? .5F+.5F*p.y/p.w : .5F);
        shader.safeGetUniform("Anchor").set((float)a.x,(float)a.y,(float)a.z,t);
        shader.safeGetUniform("Grid").set((float)(scene.origin.x-Math.floor(scene.origin.x)),
                (float)(scene.origin.y-Math.floor(scene.origin.y)),(float)(scene.origin.z-Math.floor(scene.origin.z)));
        fullscreen(buffers,fade);
        return true;
    }

    // Reuse the two snapshot textures. Once open, the void also cuts through
    // previously drawn seal strokes. The solid column retains depth priority.
    static void finishFracture(RitualBuffers buffers) {
        if(pendingFade<=0 || glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING)!=snapshotTarget) return;
        float fade=pendingFade;
        pendingFade=0;
        checked=false;
        if(!capture(true) || fractureTexture==0) return;
        var shader=RitualRenderTypes.rest;
        shader.setSampler("WorldColor",color);
        shader.setSampler("WorldDepth",depth);
        shader.setSampler("Fractures",fractureTexture);
        shader.safeGetUniform("Action").set(0f,2f,pendingHeight,0f);
        fullscreen(buffers,fade);
    }

    static boolean scar(RitualBuffers buffers,Matrix4f view,Vec3 anchor,float age,float reveal,
                        float phase,float time,float cinematic,float fade,Scar scar,Vec3 eye) {
        var shader=RitualRenderTypes.rest;
        checked=false;
        if(shader==null || !capture(true)) return false;
        Matrix4f inverse=new Matrix4f(RenderSystem.getProjectionMatrix())
                .mul(RenderSystem.getModelViewMatrix()).mul(view).invert();
        if(!inverse.isFinite())return false;
        shader.setSampler("WorldColor",color);
        shader.setSampler("WorldDepth",depth);
        int map=RelicMap.update(Minecraft.getInstance().level,scar,eye);
        shader.setSampler("Fractures",map!=0?map:color);
        shader.safeGetUniform("Grid").set(RelicMap.wrapped(eye.x),RelicMap.relativeY(eye.y),RelicMap.wrapped(eye.z));
        shader.safeGetUniform("Unproject").set(inverse);
        shader.safeGetUniform("Anchor").set((float)anchor.x,(float)anchor.y,(float)anchor.z,age);
        shader.safeGetUniform("Action").set(phase,3f,reveal,time);
        shader.safeGetUniform("Style").set(switch(RitualConfig.REST_MODE.get()){case 1->.58f;case 2->.18f;default->1f;},cinematic,(float)scar.scale(),map!=0?1f:0f);
        fullscreen(buffers,fade);
        return true;
    }

    private static void fullscreen(RitualBuffers buffers,float fade) {
        VertexConsumer out = buffers.getBuffer(RitualRenderTypes.REST);
        for (int k=0;k<4;k++) {
            int u = k==1 || k==2 ? 1 : 0, v = k>=2 ? 1 : 0;
            out.vertex(u*2-1,v*2-1,0).color(255,255,255,Math.round(255*fade)).uv(u,v).endVertex();
        }
        buffers.endBatch(RitualRenderTypes.REST);
    }

    static void draw(RitualBuffers buffers, PoseStack pose, RitualClient.Visual visual, float age, float fade) {
        if (age >= RitualTimeline.SUMMON_TICKS) {
            drawLens(buffers,pose,visual,age,fade);
            return;
        }
        if (!RitualConfig.SEAL_WAVES.get() || !RitualConfig.SEAL_REFRACTION.get()
                || RitualRenderTypes.refraction == null || fade <= 0) return;
        float small = Math.max(RitualRelief.smallWave(age, 0), RitualRelief.smallWave(age, RitualTimeline.SATELLITE_COUNT - 1));
        if (small < 0.01F || !capture(false)) return;
        RitualRenderTypes.refraction.setSampler("WorldColor", color);
        RitualRenderTypes.refraction.setSampler("WorldDepth", depth);
        VertexConsumer out = buffers.getBuffer(RitualRenderTypes.REFRACT);
        Matrix4f matrix = pose.last().pose();
        for (int i=0; i<RitualTimeline.SATELLITE_COUNT; i++) {
            float pulse = RitualRelief.smallWave(age, i);
            if (pulse <= 0) continue;
            annulus(out, matrix, RitualTimeline.satelliteX(age,i), visual.satelliteHeight(age,i),
                    RitualTimeline.satelliteZ(age,i), RitualSatelliteStyle.radius(i), age + i*4, pulse*fade*0.44F, 48);
        }
        buffers.endBatch(RitualRenderTypes.REFRACT);
    }

    private static void report(boolean grand, String status) {
        if (status.equals(grand ? grandState : blueState)) return;
        if (grand) grandState = status;
        else blueState = status;
        com.mojang.logging.LogUtils.getLogger().info("GOCDP lens [{}] {} ({}x{}, draw={})",
                grand ? "grand" : "blue",status,width,height,snapshotTarget);
    }

    private static void drawLens(RitualBuffers buffers, PoseStack pose, RitualClient.Visual visual,
                                 float age, float fade) {
        float grand = RitualRelief.grandWave(age), main = RitualRelief.mainWave(age);
        boolean giant = grand > main;
        float strength = Math.max(grand,main)*fade;
        if (strength < 0.01F) return;
        if (!RitualConfig.SEAL_WAVES.get() || !RitualConfig.SEAL_REFRACTION.get()) {
            report(giant,"disabled by config");
            return;
        }
        if (RitualRenderTypes.lens == null) {
            report(giant,"missing shader");
            return;
        }
        if (!capture(true)) {
            report(giant,reason);
            return;
        }
        float closure = giant ? RitualTimeline.GRAND_COMPLETE_TICK : RitualTimeline.BUILD_TICKS;
        RitualRenderTypes.lens.safeGetUniform("SealSeconds").set((age - closure) / 20F);
        RitualRenderTypes.lens.setSampler("WorldColor",color);
        RitualRenderTypes.lens.setSampler("WorldDepth",depth);
        VertexConsumer out = buffers.getBuffer(RitualRenderTypes.LENS);
        Matrix4f m = pose.last().pose();
        // Local +Y in the same space as the submitted vertices.
        RitualRenderTypes.lens.safeGetUniform("SealUp").set(m.m10(),m.m11(),m.m12());
        if (giant) {
            float r = RitualTimeline.GRAND_RADIUS * RitualTimeline.grandScale(age);
            float y = RitualTimeline.grandHeight(visual.sealHeight);
            float local = strength * RitualTimeline.clamp((RitualTimeline.grandProgress(age)-0.46F)*5);
            float scale = RitualTimeline.grandScale(age);
            float rimY = y + new RitualRelief(age,false).height(RitualRelief.SUN,RitualGrandSeal.SUN_RADIUS,0);
            lens(out,m,0,rimY,0,-scale*RitualGrandSeal.SUN_RADIUS,local*0.60F);
            lens(out,m,0,y,0,-scale*RitualGrandSeal.HUB_RADIUS,local*0.44F);
            lens(out,m,0,y,0,-r,strength,true);
        } else {
            float p = RitualTimeline.mainProgress(age);
            float y = visual.sealHeight;
            float r = RitualTimeline.RADIUS;
            float front = 0.26F + 0.73F * Math.min(1,p*1.31F);
            lens(out,m,0,y,0,r*0.255F,strength*0.52F*RitualTimeline.clamp((p-0.26F)*6));
            if (p > 0.60F) {
                float local = strength*0.42F*RitualTimeline.clamp((p-0.60F)*12);
                float offset = r*200/247.5F;
                for(int sign : new int[]{-1,1}) {
                    lens(out,m,sign*offset,y-1.84F,0,r*0.14F,local);
                    lens(out,m,0,y+1.84F,sign*offset,r*0.14F,local);
                }
            }
            lens(out,m,0,y,0,r*front,strength,true);
        }
        buffers.endBatch(RitualRenderTypes.LENS);
        report(giant,strength>0.965F ? "peak submitted" : "submitted");
    }

    private static final int LENS_STEPS = 192;
    private static final float[] LENS_COS = new float[LENS_STEPS+1];
    private static final float[] LENS_SIN = new float[LENS_STEPS+1];
    static {
        for (int i=0; i<LENS_STEPS; i++) {
            double a = Math.PI*2*i/LENS_STEPS;
            LENS_COS[i] = (float)Math.cos(a);
            LENS_SIN[i] = (float)Math.sin(a);
        }
        LENS_COS[LENS_STEPS] = 1;
    }

    // Each vertex is on the centerline. RGB stores its camera-space tangent.
    // The vertex shader expands the strip in pixels, even at grazing angles.
    private static void lens(VertexConsumer out, Matrix4f m, float x, float y, float z,
                             float signedRadius, float strength) {
        lens(out,m,x,y,z,signedRadius,strength,false);
    }

    private static void lens(VertexConsumer out, Matrix4f m, float x, float y, float z,
                             float signedRadius, float strength, boolean outer) {
        float r = Math.abs(signedRadius);
        if (r < 0.2F || strength < 0.01F) return;
        int n = r>15 ? LENS_STEPS : LENS_STEPS/2;
        int stride = LENS_STEPS/n;
        org.joml.Vector3f t = new org.joml.Vector3f();
        for(int i=0;i<n;i++) {
            for(int j=0;j<4;j++) {
                int sample = (i + (j >> 1))*stride;
                float c=LENS_COS[sample], s=LENS_SIN[sample];
                if ((j&1)==0) m.transformDirection(t.set(-s,0,c)).normalize();
                // Signed side, plus one continuous turn for world-anchored glints.
                // The last quad ends at 1, not 0, so it never interpolates across the seam.
                float edge = (outer ? 3F : 1F) + (i + (j >> 1)) / (float)n;
                out.vertex(m,x+r*c,y,z+r*s)
                        .color((t.x+1)*0.5F,(t.y+1)*0.5F,(t.z+1)*0.5F,strength)
                        .uv(j==0 || j==3 ? -edge : edge,signedRadius).endVertex();
            }
        }
    }

    private static void annulus(VertexConsumer out, Matrix4f m, float x, float y, float z, float r,
                                float age, float strength, int segments) {
        if (r <= 0 || strength <= 0) return;
        float half = Math.min(11, r*0.24F);
        float inner = r - half*1.45F, outer = Math.min(RitualTimeline.SCENE_RADIUS - 0.5F, r + half*0.55F);
        for (int i=0; i<segments; i++) {
            double a = Math.PI*2*i/segments, b = Math.PI*2*(i+1)/segments;
            point(out,m,x,y,z,inner,a,0,age,strength);
            point(out,m,x,y,z,outer,a,1,age,strength);
            point(out,m,x,y,z,outer,b,1,age,strength);
            point(out,m,x,y,z,inner,b,0,age,strength);
        }
    }

    private static void point(VertexConsumer out, Matrix4f m, float x, float y, float z, float r,
                              double angle, float band, float age, float strength) {
        out.vertex(m,x+r*(float)Math.cos(angle),y,z+r*(float)Math.sin(angle))
                .color(1F,1F,1F,strength).uv(band,(float)(angle*9-age*0.115)).endVertex();
    }
    private RitualRefraction() {}
}
