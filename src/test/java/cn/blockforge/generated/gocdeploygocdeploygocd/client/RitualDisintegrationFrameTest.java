package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** 捕获真实主阵部件和小阵路径顶点，防止只有数值动画、渲染端却未应用。 */
public final class RitualDisintegrationFrameTest {
    private static final class Capture implements VertexConsumer {
        int vertices, raised, alpha;
        double x,y,z,minY=Double.MAX_VALUE,maxY=-Double.MAX_VALUE;
        float u,v;
        boolean textured;
        Capture(boolean textured) { this.textured=textured; }
        public VertexConsumer vertex(double x,double y,double z) { this.x=x; this.y=y; this.z=z; return this; }
        public VertexConsumer color(int r,int g,int b,int a) { alpha=a; return this; }
        public VertexConsumer uv(float u,float v) { this.u=u; this.v=v; return this; }
        public VertexConsumer overlayCoords(int u,int v) { return this; }
        public VertexConsumer uv2(int u,int v) { return this; }
        public VertexConsumer normal(float x,float y,float z) { return this; }
        public void defaultColor(int r,int g,int b,int a) { alpha=a; }
        public void unsetDefaultColor() { }
        public void endVertex() {
            check(Double.isFinite(x+y+z),"真实解离顶点有效");
            check(alpha>=0&&alpha<=255,"真实解离顶点透明度合法");
            if(textured)check(u>=1544.5F/2048-0.000001 && u<=2039.5F/2048+0.000001
                    &&v>=1544.5F/2048-0.000001 &&v<=2039.5F/2048+0.000001,"UV始终位于完整主阵帧内");
            minY=Math.min(minY,y); maxY=Math.max(maxY,y);
            if(y>0.25&&alpha>32)raised++;
            vertices++;
        }
    }
    private static void check(boolean ok,String message) { if(!ok)throw new AssertionError(message); }
    public static void main(String[] args)throws Exception {
        int samples=0;
        for(float p:new float[]{0,1F/170,10F/170,20F/170,40F/170,0.5F,0.9F,1}) {
            Matrix4f matrix=new Matrix4f(),before=new Matrix4f(matrix);
            Capture out=new Capture(false);
            float age = RitualConvergence.START + p*(RitualConvergence.END-RitualConvergence.START);
            RitualDisintegrationRenderer.main(out,matrix,0.8F,p,age,1);
            check(matrix.equals(before),"解离绘制不能改写世界矩阵");
            if(p==0)check(out.vertices>4096&&out.maxY>2.4&&out.minY< -2.4,"主阵从分层状态开始解离");
            if(p==20F/170)check(out.raised>256,"第一秒真实主阵顶点已有明显抬升");
            if(p==1)check(out.vertices==0,"主阵末帧完全停止提交");
            for(int index=0;index<8;index++) {
                out=new Capture(false);
                for(var path:RitualSatelliteStyle.paths(index))RitualDisintegrationRenderer.satellite(out,matrix,path,1F,
                        RitualSatelliteStyle.radius(index),0F,0.8F,RitualSatelliteStyle.color(index),p);
                if(p==20F/170)check(out.raised>0,"每个小阵的真实纹路均剥离");
                if(p==0)check(out.maxY<0.5,"非消散期保持原平面光晕");
                if(p==1)check(out.vertices==0,"小阵末帧完全停止提交");
                samples++;
            }
        }
        System.out.println("r51真实解离顶点回归通过：主阵完整UV、每个小阵抬升、首尾边界与世界矩阵，采样="+samples);
    }
}
