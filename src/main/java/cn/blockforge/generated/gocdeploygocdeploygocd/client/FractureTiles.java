package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.SkyFracture;
import cn.blockforge.generated.gocdeploygocdeploygocd.client.rest.SkyFracture.*;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Project once, then bin into 32x18 tiles. Each of the first 12 rows holds
 * 32 four-texel records. Remaining rows hold count and up to 511 record IDs.
 * There are at most 348 strokes and 19 shards even if all land in one tile.
 */
final class FractureTiles implements StrokeSink, ShardSink {
    static final int WIDTH=128, HEIGHT=12+32*18;
    private static final int STRIDE=4*WIDTH;
    final float[] data=new float[STRIDE*HEIGHT];
    private final Vector4f a=new Vector4f(), b=new Vector4f();
    private final Matrix4f clip=new Matrix4f();
    private float w,h,focal,unit;
    private int count;
    private float open;

    void project(SkyFracture sky, float tick, Matrix4f transform, int width, int height, float focalPixels) {
        w=width;
        h=height;
        unit=h/720f;
        focal=focalPixels;
        clip.set(transform);
        count=0;
        open=(float)SkyFracture.opening(tick);
        for(int row=12;row<HEIGHT;row++) data[row*STRIDE]=0;
        sky.sample(tick,this,this);
    }

    private void project(Point p, Vector4f dest) {
        clip.transform(dest.set((float)p.x(),(float)p.y(),(float)p.z(),1));
    }

    private int bin(float x,float y,float u,float v,float pad) {
        float left=Math.min(x,u)-pad, right=Math.max(x,u)+pad;
        float bottom=Math.min(y,v)-pad, top=Math.max(y,v)+pad;
        if(right<0 || top<0 || left>=w || bottom>=h || count>=384) return -1;
        int x0=Math.max(0,(int)(left*32/w)), x1=Math.min(31,(int)(right*32/w));
        int y0=Math.max(0,(int)(bottom*18/h)), y1=Math.min(17,(int)(top*18/h));
        for(int j=y0;j<=y1;j++) for(int i=x0;i<=x1;i++) {
            int start=(12+j*32+i)*STRIDE;
            data[start+(int)(++data[start])]=count;
        }
        return 16*count++;
    }

    private float radius(double radius,float depth) {
        return Math.max(.62f,Math.min(12*unit,(float)radius*focal/depth));
    }

    @Override public void segment(Kind kind,Point start,Point end,double radius,double opacity,double heat) {
        project(start,a);
        project(end,b);
        // Clip in homogeneous coordinates before dividing. A segment crossing
        // the eye plane must never reappear mirrored behind the viewer.
        if(a.w<=.1f && b.w<=.1f) return;
        if(a.w<.1f) a.lerp(b,(.1f-a.w)/(b.w-a.w));
        if(b.w<.1f) b.lerp(a,(.1f-b.w)/(a.w-b.w));
        float x=w*(.5f+.5f*a.x/a.w), y=h*(.5f+.5f*a.y/a.w);
        float u=w*(.5f+.5f*b.x/b.w), v=h*(.5f+.5f*b.y/b.w);
        float r0=radius(radius,a.w),r1=radius(radius,b.w);
        float pad=(12+(kind==Kind.MAIN?9:2)*open)*Math.max(r0,r1)+(18+20*open)*unit;
        int i=bin(x,y,u,v,pad+2);
        if(i<0) return;
        data[i]=x; data[i+1]=y; data[i+2]=u; data[i+3]=v;
        data[i+4]=r0; data[i+5]=r1; data[i+6]=(float)opacity; data[i+7]=(float)heat;
        data[i+8]=1/a.w; data[i+9]=1/b.w; data[i+10]=pad; data[i+11]=kind.ordinal();
        data[i+12]=(float)Math.hypot(start.x(),start.z())/680;
        data[i+13]=(float)Math.hypot(end.x(),end.z())/680;
    }

    @Override public void shard(int id,Point p,double size,double angle,double opacity) {
        project(p,a);
        if(a.w<=.1f) return;
        float x=w*(.5f+.5f*a.x/a.w), y=h*(.5f+.5f*a.y/a.w);
        float r=Math.min((id>=15?86:30)*unit,(float)size*focal/a.w*1.7f);
        if(r<1) return;
        int i=bin(x,y,x,y,2*r+3);
        if(i<0) return;
        data[i]=x; data[i+1]=y; data[i+2]=(float)Math.cos(angle); data[i+3]=(float)Math.sin(angle);
        data[i+4]=r; data[i+5]=.25f+.43f*Math.abs((float)Math.sin(angle*1.7));
        data[i+6]=(float)opacity; data[i+7]=id;
        data[i+8]=1/a.w; data[i+11]=4;
        data[i+9]=(float)Math.cos(angle);
        if(id>=15) data[i+5]=.08f+.82f*Math.abs(data[i+9]);
    }
}
