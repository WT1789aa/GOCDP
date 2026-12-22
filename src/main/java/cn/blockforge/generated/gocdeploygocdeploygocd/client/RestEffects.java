package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import org.joml.Matrix4f;
import java.util.ArrayList;
import static cn.blockforge.generated.gocdeploygocdeploygocd.client.RitualRenderer.glowLine;

/** Client-only, one bounded cache per visible scene. Coordinates relative to the strike. */
final class RestEffects {
    private record Chip(float x,float y,float z,BlockPos pos,boolean water,int seed) {}
    private final ArrayList<Chip> chips = new ArrayList<>();
    private Strokes.Ground ground;
    private Embers embers;
    private float retryAt;
    private boolean incomplete;
    private final Vec3 origin;
    private static final Impact.Mode[] MODES=Impact.Mode.values();

    RestEffects(Vec3 origin) { this.origin=origin; }

    private static boolean loaded(BlockPos pos) {
        var level=Minecraft.getInstance().level;
        return level.getChunkSource().getChunk(pos.getX()>>4,pos.getZ()>>4,
                net.minecraft.world.level.chunk.ChunkStatus.FULL,false)!=null;
    }

    private Strokes.Surface sample(int x,int z,double near) {
        var level=Minecraft.getInstance().level;
        Vec3 center=origin.add(x,near,z);
        if (!loaded(BlockPos.containing(center))) {incomplete=true;return null;}
        var hit=level.clip(new ClipContext(center.add(0,7,0),center.add(0,-7,0),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,null));
        if (hit.getType()==HitResult.Type.MISS) {
            if(x==0 && z==0) incomplete=true;
            return null;
        }
        return new Strokes.Surface(hit.getLocation().y-origin.y,!level.getFluidState(hit.getBlockPos()).isEmpty());
    }

    static Impact.Frame sample(float t) {
        return Impact.at(t,new Impact.View(MODES[RitualConfig.REST_MODE.get()],0,0,0,true));
    }

    // A single immutable background pass even when two rituals overlap.
    static boolean background(RitualBuffers buffers,PoseStack pose,Camera camera,float partial,double range) {
        RitualClient.Visual best=null;
        float weight=0,flash=0,elapsed=0;
        double score=-1;
        Vec3 eye=camera.getPosition();
        var level=Minecraft.getInstance().level;
        for (var v:RitualClient.SCENES.values()) {
            float t=v.age(partial)-RitualTimeline.IMPACT_TICK;
            if (t<0 || t>=Impact.END) continue;
            Vec3 a=v.origin.subtract(eye);
            float fade=RitualCameraClient.watching(v.id)||ScarView.affected(v.id)?1:RitualTimeline.clamp((float)(range-Math.sqrt(v.sceneDistanceSquared(eye)))/20);
            if(fade<=0) continue;
            float peak=0;
            if (t>=42 && t<46 && a.lengthSqr()<420*420 && RitualConfig.REST_MODE.get()==0) {
                double visible=0;
                for (int h:new int[]{1,5,12}) {
                    var hit=level.clip(new ClipContext(eye,v.origin.add(0,h,0),ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,null));
                    if (hit.getType()==HitResult.Type.MISS) visible+=1./3;
                }
                peak=(float)Impact.at(t,new Impact.View(Impact.Mode.FULL,a.length(),
                        a.normalize().dot(new Vec3(camera.getLookVector())),visible,true)).flash()*fade;
            }
            double priority=peak*10+(RitualCameraClient.watching(v.id)?2:0)+fade/(1+a.length()*.001);
            if(peak>flash || peak==flash && priority>score) {
                score=priority;
                best=v; elapsed=t; flash=peak; weight=fade;
            }
        }
        return best!=null && RitualRefraction.rest(buffers,pose.last().pose(),best,eye,sample(elapsed),
                elapsed,weight,flash/weight);
    }

    void draw(RitualBuffers buffers, PoseStack pose, Camera camera, float t, float top, float fade,
              Impact.Frame frame, boolean processed) {
        Vec3 eye=camera.getPosition().subtract(origin);
        if (t<250 && embers==null && !loaded(BlockPos.containing(origin))) {
            // Wait for actual terrain; never bake the client's empty placeholder.
            incomplete=true;
        } else if (t<250 && (embers==null || incomplete && t>=retryAt && t<34)) {
            // The camera may just have cut from outside client chunk range.
            retryAt=t+4;
            incomplete=false;
            chips.clear();
            // One ground pattern only. Mesh strokes are a fallback for missing depth.
            embers=new Embers(this::sample);
            ground=processed?null:new Strokes.Ground(this::sample,0,Math.atan2(eye.z,eye.x));
            for(int i=0;i<80;i++){
                double a=i*2.39996323;
                int r=12+(i*17)%49,x=(int)(Math.cos(a)*r),z=(int)(Math.sin(a)*r);
                var s=sample(x,z,0);
                if(s!=null) chips.add(new Chip(x,(float)s.y(),z,BlockPos.containing(origin.add(x,s.y()-.05,z)),s.water(),i));
            }
        }
        Matrix4f m=pose.last().pose();
        VertexConsumer out=buffers.getBuffer(RitualRenderTypes.COLOR);
        Strokes.Lines lines=(kind,x,y,z,u,v,w,a)->{
            boolean beam=kind==Strokes.Kind.RETURN;
            float width=beam?.56F:kind==Strokes.Kind.MAIN?.17F:.075F;
            float light=(float)a*fade*(frame.frozen()?1.8F:1);
            glowLine(out,m,(float)x,(float)y,(float)z,(float)u,(float)v,(float)w,
                    width*3,light*.36F,beam?0x9543F9:0xFF327C);
            glowLine(out,m,(float)x,(float)y,(float)z,(float)u,(float)v,(float)w,
                    width,light,kind==Strokes.Kind.WATER?0xB7DAFF:beam?0xF6DCFF:0xFFE5E1);
        };
        if(!processed && ground!=null) ground.draw(frame,lines);
        var mc=Minecraft.getInstance();
        boolean particles=RitualConfig.PARTICLES.get() && mc.options.particles().get()!=ParticleStatus.MINIMAL;
        int stride=mc.options.particles().get()==ParticleStatus.DECREASED?3:1;
        if(particles && embers!=null) embers.draw(frame,stride,top,(x,y,z,size,tail,light,water)->{
            float alpha=light*fade;
            int tint=water?0x82E6FF:0xFF3290;
            // View-facing tapered light with transparent ends instead of a solid bar.
            float dx=(float)(eye.x-x),dz=(float)(eye.z-z);
            float inv=1F/Math.max(.001F,(float)Math.hypot(dx,dz));
            float nx=-dz*inv*size,nz=dx*inv*size;
            streak(out,m,x,y,z,nx*5,nz*5,tail*1.25F,alpha*.27F,tint);
            streak(out,m,x,y,z,nx*2,nz*2,tail,alpha*.68F,tint);
            streak(out,m,x,y,z,nx,nz,tail*.82F,alpha,0xFFFFFF);
        });
        Strokes.reverse(frame,10,top,lines);
        if(frame.ink()>0 && processed) {
            double len=Math.max(.1,Math.hypot(eye.x,eye.z));
            for(int sign:new int[]{-1,1}) {
                float x=(float)(sign*eye.z*10.2/len),z=(float)(-sign*eye.x*10.2/len);
                glowLine(out,m,x,0,z,x,top,z,.34F,(float)frame.ink()*fade,0xEFDFFF);
            }
        }
        if(!processed) fallback(out,m,frame,top,fade);
        buffers.endBatch(RitualRenderTypes.COLOR);
        if (t<23 || t>=260 || !particles) return;
        var source=mc.renderBuffers().bufferSource();
        var type=RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
        VertexConsumer solid=source.getBuffer(type);
        VertexConsumer mist=buffers.getBuffer(RitualRenderTypes.COLOR);
        float clock=(float)frame.motionTick();
        for(int index=0;index<chips.size();index+=stride){
            Chip b=chips.get(index);
            if(!loaded(b.pos)) continue;
            int i=b.seed;
            float p=ease((clock-23)/14),rise=ease((clock-60-i%17)/90);
            float front=(float)(frame.front()*210-Math.hypot(b.x,b.z));
            float push=ease(front/25);
            float fall=ease((clock-186-i%19)/50);
            float lift=(2+i%7)*p+(i%6==0?top*.85F:5)*rise;
            float amp=fade*p*(1-fall)*(float)(1-frame.ink()*.92);
            float radial=1-p*.1F+push*.34F-(i%6==0?rise*1.17F:0);
            float x=b.x*radial,z=b.z*radial,y=b.y+lift*(1-fall);
            if(front>0 && clock<118) {
                float fog=amp*(1-ease((clock-83)/35))*.16F;
                streak(mist,m,x,b.y,z,-z*.15F,x*.15F,3.4F,fog,0xB9A6CC);
            }
            if(b.water){
                glowLine(mist,m,x,y,z,x,y+.6F,z,.10F,amp,0xA9C9FF);
                continue;
            }
            var state=mc.level.getBlockState(b.pos);
            if(state.isAir()) continue;
            var sprite=mc.getBlockRenderer().getBlockModel(state).getParticleIcon();
            pose.pushPose();
            pose.translate(x,y,z);
            pose.mulPose(Axis.YP.rotation(i+clock*.035F));
            pose.mulPose(Axis.XP.rotation(i*.5F+clock*.024F+push*4));
            float size=.17F+(i%5)*.095F;
            pose.scale(size,size*.67F,size*.88F);
            cube(solid,pose.last(),sprite,amp);
            pose.popPose();
        }
        source.endBatch(type);
        buffers.endBatch(RitualRenderTypes.COLOR);
    }

    private static void streak(VertexConsumer out,Matrix4f m,float x,float y,float z,
                               float nx,float nz,float length,float light,int rgb) {
        float mid=y+length*.63F;
        for (int sign=-1;sign<=1;sign+=2) {
            RitualRenderer.tinted(out,m,x,mid,z,light,rgb);
            RitualRenderer.tinted(out,m,x,y,z,0,rgb);
            RitualRenderer.tinted(out,m,x+sign*nx,mid,z+sign*nz,0,rgb);
            RitualRenderer.tinted(out,m,x,y+length,z,0,rgb);
        }
    }
    private static final int[][] FACES={{0,4,6,2},{5,1,3,7},{0,1,5,4},{6,7,3,2},{1,0,2,3},{4,5,7,6}};
    private static void cube(VertexConsumer out,PoseStack.Pose pose,TextureAtlasSprite sprite,float alpha){
        for(int k=0;k<6;k++){
            int sign=k%2*2-1,light=155+17*k;
            for(int j=0;j<4;j++){
                int v=FACES[k][j];
                out.vertex(pose.pose(),(v&1)*2-1,(v&2)-1,(v&4)/2-1)
                    .color(light,light,Math.min(255,light+14),(int)(alpha*255))
                    .uv(j==1||j==2?sprite.getU1():sprite.getU0(),j<2?sprite.getV1():sprite.getV0())
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xf000f0)
                    .normal(pose.normal(),k<2?sign:0,k/2==1?sign:0,k>=4?sign:0).endVertex();
            }
        }
    }
    private static float ease(float p) {return RitualDissolve.smooth(p);}
    private static void fallback(VertexConsumer out,Matrix4f m,Impact.Frame f,float top,float fade){
        if(f.crack()<=0) return;
        float px=0,py=0;
        for(int i=1;i<=32;i++){
            float y=top*i/32, x=(float)(Math.sin(i*.78)*4+Math.sin(i*2.5)*2);
            float a=fade*ease((float)f.crack()*34-i);
            glowLine(out,m,px,py,11,x,y,11,.28F,a,0xE6BCFF);
            px=x; py=y;
        }
    }
}
