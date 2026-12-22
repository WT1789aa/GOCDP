package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;

final class ScarView {
    static ScarSync state;
    private static net.minecraft.client.multiplayer.ClientLevel owner;
    private static long received;
    static void receive(ScarSync packet){
        var l=Minecraft.getInstance().level;
        if(l==null || !packet.dimension().equals(l.dimension().location()))return;
        if(changedWorld())clear();
        owner=l;
        state=packet;
        ScarCover.receive(packet);
        received=l.getGameTime();
    }
    static void clear(){ScarCover.clear();RelicMap.reset();state=null;owner=null;}
    static boolean changedWorld(){return owner!=null && owner!=Minecraft.getInstance().level;}
    static boolean visible(){
        var l=Minecraft.getInstance().level;
        return state!=null && !state.zones().isEmpty() && l!=null && owner==l && state.dimension().equals(l.dimension().location())
                && l.getGameTime()-received<80;
    }
    static boolean obscured(){
        var m=Minecraft.getInstance();
        if(m.player==null || !visible())return false;
        Vec3 feet=m.player.position(),camera=m.gameRenderer.getMainCamera().getPosition();
        for(var v:state.zones()){
            // The reveal precedes server damage activation by 94 ticks.
            if((v.active() || v.reveal()>0) && v.scar().obscures(feet,camera))return true;
        }
        return false;
    }
    private static float elapsed(float partial){
        return Math.max(0,Minecraft.getInstance().level.getGameTime()-received+partial);
    }
    static boolean affected(UUID id){
        if(visible())for(var v:state.zones())
            if(v.scar().id().equals(id))return v.affected() && v.reveal()==0 && v.scar().scale()>1;
        return false;
    }
    static RitualCameraReturn.Frame overview(UUID id,float partial){
        if(visible())for(var v:state.zones())
            if(v.scar().id().equals(id) && v.age()+elapsed(partial)>=221)return v.scar().overview();
        return null;
    }
    static void draw(RitualBuffers buffers,PoseStack pose,Vec3 eye,float partial){
        float dt=elapsed(partial);
        float clock=Minecraft.getInstance().level.getGameTime()%24000+partial;
        ScarSync.View best=null;
        double nearest=Double.MAX_VALUE;
        for(var v:state.zones()){
            var s=v.scar();
            if(v.age()+dt<180) continue;
            double dist=s.localDistance(eye.x-s.x(),eye.z-s.z());
            if(RitualCameraClient.watching(s.id())){best=v;break;}
            if(!v.active() && v.age()+dt<450)dist-=600./s.scale();
            if(dist<nearest){nearest=dist;best=v;}
        }
        if(best==null)return;
        var s=best.scar();
        Vec3 a=new Vec3(s.x(),s.y(),s.z()).subtract(eye);
        float age=best.age()+dt;
        float reveal=best.reveal()==0?356:best.reveal();
        boolean watching=RitualCameraClient.watching(s.id());
        float fade=watching?1:RitualTimeline.clamp((float)(s.skyRadius()-a.length())/(24*s.scale()));
        fade=fade*fade*(3-2*fade);
        float weight=watching?1:.72f*RitualTimeline.clamp((float)(320-a.length())/100);
        boolean rendered=fade>0 && RitualRefraction.scar(buffers,pose.last().pose(),a,age,reveal,(float)s.phase(),clock,weight,fade,s,eye);
        if(best.active() && fade>0 && RitualConfig.PARTICLES.get())drift(buffers,pose,eye,s,clock);
        for(var v:state.zones()){
            if(v==best && rendered || v.age()+dt<216)continue;
            Scar zone=v.scar();
            if(eye.distanceToSqr(zone.x(),zone.y(),zone.z())>Math.pow(320*zone.scale(),2))continue;
            outline(buffers,pose,zone,eye);
        }
    }
    // Camera-local grid with persistent world seeds. No entity allocation or server packets.
    private static void drift(RitualBuffers buffers,PoseStack pose,Vec3 eye,Scar s,float clock){
        double r=s.localDistance(eye.x-s.x(),eye.z-s.z());
        if(r<=24||r>320||eye.y<s.y()+Scar.LOW||eye.y>s.y()+Scar.HIGH)return;
        boolean runes=r<181;
        int seed=s.id().hashCode();
        int ix=(int)Math.floor(eye.x/6),iz=(int)Math.floor(eye.z/6);
        var m=pose.last().pose();
        var out=buffers.getBuffer(RitualRenderTypes.COLOR);
        double speed=runes?.084:.024;
        float shower=(float)(.5+.5*Math.cos(clock*.018+s.phase()));
        float strength=runes?.085f+.83f*shower*shower:1f;
        strength*=RitualTimeline.clamp((float)((320-r)/22));
        for(int x=ix-6;x<=ix+6;x++)for(int z=iz-6;z<=iz+6;z++){
            double key=ScarPattern.grain(x,z,seed);
            if(runes&&key<.43)continue;
            float dx=(float)(6*(x+key)+Math.sin(clock*.013+key*37)-eye.x);
            float dz=(float)(6*(z+ScarPattern.grain(x,z,seed+7))-eye.z);
            double u=ScarPattern.grain(x,z,seed+19)-(clock*speed+eye.y)/32;
            float dy=(float)(32*(u-Math.floor(u)-.5));
            float alpha=strength*RitualTimeline.clamp((float)((33-Math.hypot(dx,dz))*.15))
                    *RitualTimeline.clamp((16-Math.abs(dy))*.32f)
                    *RitualTimeline.clamp((dx*dx+dy*dy+dz*dz-2)*.07f);
            if(alpha<.01f)continue;
            if(runes){
                double distance=s.localDistance(eye.x+dx-s.x(),eye.z+dz-s.z());
                alpha*=RitualTimeline.clamp((float)((Math.min(distance,r)-24)/43));
                if(alpha<.01f)continue;
            }
            if(!runes){
                RitualRenderer.glowLine(out,m,dx,dy,dz,dx+.025f,dy+.05f,dz,.019f,.33f*alpha,0xbfc6cf);
                continue;
            }
            float w=.19f*(float)key,a=alpha*(float)(.55+.22*Math.cos(clock*.035+key*23));
            float bx=(float)Math.cos(key*73)*w,bz=(float)Math.sin(key*73)*w;
            RitualRenderer.glowLine(out,m,dx,dy-w*2,dz,dx,dy+w*2,dz,.014f,a,0xff2041);
            RitualRenderer.glowLine(out,m,dx-bx,dy,dz-bz,dx+bx,dy+w,dz+bz,.012f,a,0xff2444);
            RitualRenderer.glowLine(out,m,dx+bx,dy+w,dz+bz,dx,dy-w,dz,.012f,a,0xff1a39);
            RitualRenderer.glowLine(out,m,dx,dy-w*2,dz,dx,dy+w*2,dz,.073f,.14f*a,0xff0720);
        }
        buffers.endBatch(RitualRenderTypes.COLOR);
    }
    // Nearby secondary hazards and machines without depth capture still show physical boundaries.
    private static void outline(RitualBuffers buffers,PoseStack pose,Scar zone,Vec3 eye){
        var out=buffers.getBuffer(RitualRenderTypes.COLOR);
        pose.pushPose();
        pose.translate(zone.x()-eye.x+124*zone.scale(),zone.y()+zone.tearLift()-eye.y,zone.z()-eye.z);
        var m=pose.last().pose();
        for(int i=1;i<Scar.RIM.size();i++){
            var a=Scar.RIM.get(i-1);
            var b=Scar.RIM.get(i);
            for(int side=0;side<2;side++){
                float p=(float)(side==0?a.left():a.right()),q=(float)(side==0?b.left():b.right());
                p*=zone.tearWidthUnit();
                q*=zone.tearWidthUnit();
                float lo=(float)(a.y()*zone.tearHeightUnit()),hi=(float)(b.y()*zone.tearHeightUnit());
                RitualRenderer.glowLine(out,m,(float)(.23*p-zone.lean()*lo),lo,p,
                        (float)(.23*q-zone.lean()*hi),hi,q,.21f,.96f,0xffab88);
            }
        }
        pose.popPose();
        buffers.endBatch(RitualRenderTypes.COLOR);
    }
}
