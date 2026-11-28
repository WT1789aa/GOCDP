package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleSimpleAnimated;
import net.minecraft.util.EnumParticleTypes;

/** 使用旧版末地烛火星纹理，颜色与寿命由原演出控制。 */
final class ParticleSpec {
    static final ParticleSpec END_ROD=new ParticleSpec(0xFFFFFF,0.75F);
    static final ParticleSpec ELECTRIC_SPARK=new ParticleSpec(0xFFFFFF,0.45F);
    static final ParticleSpec FLASH=new ParticleSpec(0xFFFFFF,4F);
    final int color;final float scale;
    ParticleSpec(int color,float scale){this.color=color;this.scale=scale;}
    static Particle spawn(Minecraft mc,ParticleSpec spec,double x,double y,double z,double dx,double dy,double dz){
        Spark particle=new Spark(mc,spec,x,y,z,dx,dy,dz);mc.effectRenderer.addEffect(particle);return particle;
    }
    static void emit(Minecraft mc,ParticleSpec spec,boolean force,double x,double y,double z,double dx,double dy,double dz){spawn(mc,spec,x,y,z,dx,dy,dz);}
    static int lifetime(Particle particle){return particle instanceof Spark?((Spark)particle).lifetime():40;}
    private static final class Spark extends ParticleSimpleAnimated {
        Spark(Minecraft mc,ParticleSpec spec,double x,double y,double z,double dx,double dy,double dz){
            super(mc.world,x,y,z,176,8,0F);motionX=dx;motionY=dy;motionZ=dz;
            particleMaxAge=spec==FLASH?4:spec==ELECTRIC_SPARK?12:40;
            particleScale=spec.scale;setColor(spec.color);setColorFade(spec.color);setBaseAirFriction(0.96F);
        }
        int lifetime(){return particleMaxAge;}
    }
}
