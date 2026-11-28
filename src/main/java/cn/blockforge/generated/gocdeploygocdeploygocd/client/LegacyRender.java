package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** 保留原几何算法的局部矩阵栈，最终提交给旧版顶点缓冲。 */
final class Matrix4f {
    final float[] m=new float[16];
    Matrix4f(){m[0]=m[5]=m[10]=m[15]=1;}
    Matrix4f(Matrix4f source){System.arraycopy(source.m,0,m,0,16);}
    Matrix4f mul(Matrix4f right){float[] a=m.clone();for(int c=0;c<4;c++)for(int r=0;r<4;r++){m[c*4+r]=0;for(int k=0;k<4;k++)m[c*4+r]+=a[k*4+r]*right.m[c*4+k];}return this;}
    void translate(double x,double y,double z){Matrix4f t=new Matrix4f();t.m[12]=(float)x;t.m[13]=(float)y;t.m[14]=(float)z;mul(t);}
    void scale(float x,float y,float z){Matrix4f t=new Matrix4f();t.m[0]=x;t.m[5]=y;t.m[10]=z;mul(t);}
}
final class Quaternionf {
    Matrix4f matrix=new Matrix4f();
    Quaternionf rotationY(float angle){matrix=Axis.YP.rotation(angle).matrix;return this;}
    Quaternionf mul(Quaternionf other){matrix.mul(other.matrix);return this;}
}
enum Axis {
    XP,YP,ZP;
    Quaternionf rotationDegrees(float angle){return rotation((float)Math.toRadians(angle));}
    Quaternionf rotation(float angle){Quaternionf q=new Quaternionf();float c=(float)Math.cos(angle),s=(float)Math.sin(angle);int a=this==XP?1:this==YP?2:0,b=this==XP?2:this==YP?0:1;q.matrix.m[a*4+a]=c;q.matrix.m[b*4+b]=c;q.matrix.m[a*4+b]=s;q.matrix.m[b*4+a]=-s;return q;}
}
final class PoseStack {
    private final ArrayDeque<Matrix4f> stack=new ArrayDeque<>();
    PoseStack(){stack.push(new Matrix4f());}
    void pushPose(){stack.push(new Matrix4f(stack.peek()));}
    void popPose(){stack.pop();}
    void translate(double x,double y,double z){stack.peek().translate(x,y,z);}
    void scale(float x,float y,float z){stack.peek().scale(x,y,z);}
    void mulPose(Quaternionf q){stack.peek().mul(q.matrix);}
    PoseStack last(){return this;}
    Matrix4f pose(){return stack.peek();}
}
final class Camera {
    private final Quaternionf facing=new Quaternionf();
    private final Vec3d position;
    Camera(float partial){
        Entity entity=Minecraft.getMinecraft().getRenderViewEntity();
        position=new Vec3d(entity.lastTickPosX+(entity.posX-entity.lastTickPosX)*partial,
            entity.lastTickPosY+(entity.posY-entity.lastTickPosY)*partial,
            entity.lastTickPosZ+(entity.posZ-entity.lastTickPosZ)*partial);
        java.nio.FloatBuffer view=BufferUtils.createFloatBuffer(16);GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX,view);
        for(int r=0;r<3;r++)for(int c=0;c<3;c++)facing.matrix.m[c*4+r]=view.get(r*4+c);
    }
    Vec3d getPosition(){return position;}
    Quaternionf rotation(){return facing;}
    Vector3f getLookVector(){return new Vector3f(-facing.matrix.m[8],-facing.matrix.m[9],-facing.matrix.m[10]);}
    Vector3f getLeftVector(){return new Vector3f(-facing.matrix.m[0],-facing.matrix.m[1],-facing.matrix.m[2]);}
}
final class Vector3f {
    private final float x,y,z;
    Vector3f(float x,float y,float z){this.x=x;this.y=y;this.z=z;}
    float x(){return x;}float y(){return y;}float z(){return z;}
}
final class ParticleStatus {
    static final int MINIMAL=2,DECREASED=1;
}
final class VertexConsumer {
    private final net.minecraft.client.renderer.BufferBuilder buffer;
    private final RitualRenderTypes type;
    private float x,y,z,r,g,b,a,u,v;
    VertexConsumer(net.minecraft.client.renderer.BufferBuilder buffer,RitualRenderTypes type){this.buffer=buffer;this.type=type;}
    VertexConsumer vertex(Matrix4f matrix,float px,float py,float pz){float[] m=matrix.m;x=m[0]*px+m[4]*py+m[8]*pz+m[12];y=m[1]*px+m[5]*py+m[9]*pz+m[13];z=m[2]*px+m[6]*py+m[10]*pz+m[14];return this;}
    VertexConsumer color(float r,float g,float b,float a){this.r=r;this.g=g;this.b=b;this.a=a;return this;}
    VertexConsumer uv(float u,float v){this.u=u;this.v=v;return this;}
    void endVertex(){buffer.pos(x,y,z);if(type.texture!=null)buffer.tex(u,v);if(type==RitualRenderTypes.FLYING_RUNES)buffer.color(1F,1F,1F,a);else buffer.color(r,g,b,a);buffer.endVertex();}
}
