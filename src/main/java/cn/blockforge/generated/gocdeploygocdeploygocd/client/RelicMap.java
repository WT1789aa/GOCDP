package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.Scar;
import cn.blockforge.generated.gocdeploygocdeploygocd.ScarBlocks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.UUID;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL21C.GL_PIXEL_UNPACK_BUFFER_BINDING;

/** One rolling texture for the surface and detached debris. Never request a chunk. */
final class RelicMap {
    private static final int SIDE=256;
    private static final ByteBuffer pixels=ByteBuffer.allocateDirect(SIDE*SIDE*4);
    private static final long[] keys=new long[256];
    private static final int[] column=new int[256];
    private static int texture,turn,baseY;
    private static long tick;
    private static UUID event;
    private static boolean dirty;

    static void reset(){
        event=null;
        if(texture!=0)glDeleteTextures(texture);
        texture=0;
    }

    private static final class Materials {
        static final Block SEAL=ScarBlocks.block("seal_remnant");
        static final Block CRYSTAL=ScarBlocks.block("crystal_remnant");
        static final Block RIM=ScarBlocks.block("extinction_rock");
        static final Block EMBER=ScarBlocks.block("ritual_ember");
    }
    private static int kind(BlockState state){
        if(state.is(Materials.SEAL))return 1;
        if(state.is(Materials.CRYSTAL))return 2;
        if(state.is(Materials.RIM))return 4;
        return state.is(Materials.EMBER)?3:0;
    }

    // Each pair of bytes stores a nonzero height (relative to the slab) and material.
    static int append(int previous,int height,int material){
        return (previous<<16) | (material<<8) | (height+1);
    }

    private static void scan(LevelChunk chunk,int x,int z){
        Arrays.fill(column,0);
        if(chunk!=null){
            int bottom=Math.max(baseY,chunk.getMinBuildHeight());
            int top=Math.min(baseY+Scar.HIGH-Scar.LOW,chunk.getMaxBuildHeight()-1);
            for(int y=bottom;y<=top;){
                var section=chunk.getSection(chunk.getSectionIndex(y));
                int end=Math.min(top,y|15);
                if(!section.hasOnlyAir() && section.maybeHas(s->kind(s)!=0)){
                    for(int h=y;h<=end;h++)for(int i=0;i<256;i++){
                        int id=kind(section.getBlockState(i&15,h&15,i>>4));
                        if(id!=0)column[i]=append(column[i],h-baseY,id);
                    }
                }
                y=end+1;
            }
        }
        int start=((x&15)+(z&15)*SIDE)*16;
        for(int i=0;i<256;i++){
            int pos=(start+(i&15)+(i>>4)*SIDE)*4;
            int value=column[i];
            if(pixels.getInt(pos)!=value){
                pixels.putInt(pos,value);
                dirty=true;
            }
        }
    }

    static int update(ClientLevel level,Scar scar,Vec3 eye){
        if(scar.scale()==1)return 0;
        double radius=Math.hypot(eye.x-scar.x(),eye.z-scar.z())/scar.scale();
        if(radius<20 || radius>226 || glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING)!=0)return 0;
        if(!scar.id().equals(event) || baseY!=(int)Math.floor(scar.y())+Scar.LOW){
            event=scar.id();
            baseY=(int)Math.floor(scar.y())+Scar.LOW;
            Arrays.fill(keys,Long.MIN_VALUE);
            tick=Long.MIN_VALUE;
            turn=0;
        }
        if(tick!=level.getGameTime()){
            tick=level.getGameTime();
            int cx=(int)Math.floor(eye.x)>>4,cz=(int)Math.floor(eye.z)>>4;
            // Refresh nine central chunks every tick and one interleaved strip elsewhere.
            for(int dz=-8;dz<8;dz++)for(int dx=-8;dx<8;dx++){
                int x=cx+dx,z=cz+dz,slot=(x&15)+16*(z&15);
                long key=((long)x<<32) | (z&0xffffffffL);
                boolean changed=keys[slot]!=key;
                boolean central=Math.abs(dx)<=1 && Math.abs(dz)<=1;
                boolean refresh=central || ((dx+dz*5)&15)==turn;
                if(changed || refresh){
                    keys[slot]=key;
                    scan(refresh?level.getChunkSource().getChunkNow(x,z):null,x,z);
                }
            }
            turn=(turn+1)&15;
        }
        if(dirty || texture==0)upload();
        return texture;
    }

    static float wrapped(double x){return (float)(x-256*Math.floor(x/256));}
    static float relativeY(double y){return (float)(y-baseY);}

    private static void upload(){
        int bound=glGetInteger(GL_TEXTURE_BINDING_2D);
        int row=glGetInteger(GL_UNPACK_ROW_LENGTH),sx=glGetInteger(GL_UNPACK_SKIP_PIXELS),sy=glGetInteger(GL_UNPACK_SKIP_ROWS);
        try{
            glPixelStorei(GL_UNPACK_ROW_LENGTH,0);
            glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);
            glPixelStorei(GL_UNPACK_SKIP_ROWS,0);
            if(texture==0){
                texture=glGenTextures();
                glBindTexture(GL_TEXTURE_2D,texture);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
                glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,SIDE,SIDE,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            }else{
                glBindTexture(GL_TEXTURE_2D,texture);
                glTexSubImage2D(GL_TEXTURE_2D,0,0,0,SIDE,SIDE,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            }
            dirty=false;
        }finally{
            glBindTexture(GL_TEXTURE_2D,bound);
            glPixelStorei(GL_UNPACK_ROW_LENGTH,row);
            glPixelStorei(GL_UNPACK_SKIP_PIXELS,sx);
            glPixelStorei(GL_UNPACK_SKIP_ROWS,sy);
        }
    }
}