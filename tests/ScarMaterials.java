import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.Random;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Build-time pixel materials and packed adjacent slices for the star sea noise lookup. */
public final class ScarMaterials {
    static final Path root=Path.of("src/main/resources/assets/gocdeploy_gocdeploy_gocd/textures");
    static final Random rng=new Random(171264L);
    static void save(String name,BufferedImage image)throws Exception{
        ImageIO.write(image,"png",root.resolve(name+".png").toFile());
    }
    static int shade(int base,double value){
        int color=0xff000000;
        for(int shift=0;shift<24;shift+=8)
            color|=min(255,max(0,(int)(((base>>shift)&255)*value)))<<shift;
        return color;
    }
    static void material(String name,int base,int type,int hot)throws Exception{
        var img=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
        int[] bark=new int[16];for(int i=0;i<16;i++)bark[i]=rng.nextInt(14);
        for(int y=0;y<16;y++)for(int x=0;x<16;x++){
            int a=abs(2*x-15),b=abs(2*y-15),r=max(a,b);
            double fine=rng.nextDouble(),n=.74+.52*fine;
            if(type==1)n*=.63+bark[(x+((y/4+x)%6==0?1:0))%16]*.077;
            if(type==2)n*=r>12?.55:((r+2)%4==1?.91:1.36);
            if(type==3)n*=(y%4==3||(x+(y/4)*5)%16==0)?.48:1.05;
            if(type>=5)n*=.98+.14*cos(x*1.4+y*.63)+.16*sin(floor(x/3.)+floor(y/3.)*3.1);
            int color=shade(base,n);
            if(type==4&&fine<.24)color=0;
            if(type==6||type==7){
                double line=abs(x-7.5-2.6*sin(y*.61)-1.8*cos(y*1.2));
                if(x>6&&y<8)line=min(line,abs(y-11+x*.58));
                if(line<1.9)color=shade(hot,line<.62?1.14:.27);
            }
            if(type==8){
                boolean rune=(a==1&&b<=11)||(abs(a+b-12)<=1&&b>=3)||(a==13&&b==1);
                if(rune)color=shade(hot,.69+fine*.62);
                else if(a+b==14||r>=15)color=shade(hot,.19+.13*fine);
                if(rune&&fine>.89)color=shade(0xffe9e6,.91);
            }
            if(type>=10){
                // Inactive stone exposes broken, off-axis veins between rare intact inscriptions.
                double line=switch(type){
                    case 10 -> abs(y-3-x*.54+1.04*sin(x*.73));
                    case 11 -> min(abs(y-12+x*.93),x>6?abs(y-x*.51+1.6):20.);
                    case 12 -> abs(x-11+1.65*sin(y*.53)+y*.4);
                    default -> min(abs(y-6-x*.28),abs(x-4+y*.4));
                };
                if(line<1.58)color=shade(hot,(line<.58?.92:.33)*(.56+.75*fine));
                if(line<.68&&fine>.9)color=shade(hot,1.28);
            }
            if(type==9&&abs(x-8-3*sin(y*.4))<3)color=shade(hot,.34+.46*fine);
            img.setRGB(x,y,color);
        }
        save("block/"+name,img);
    }
    public static void main(String[] args)throws Exception{
        var table=new int[65536];
        for(int i=0;i<table.length;i++)table[i]=rng.nextInt(256);
        var img=new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);
        for(int x=0;x<256;x++)for(int y=0;y<256;y++)
            img.setRGB(x,y,table[x+y*256]<<16|table[((x+37)&255)+((y+17)&255)*256]<<8);
        save("effect/star_noise",img);
        int i=0;
        int[] tints={0x382f31,0x29272c,0x58545a,0x463234,0x493133,0x29232a,0x46292c,0x503741,0x3b3832};
        for(String kind:"oak spruce birch jungle acacia dark_oak mangrove cherry bamboo".split(" ")){
            String name="burnt_"+kind+"_log";
            material(name,tints[i],1,0);material(name+"_top",tints[i++],2,0);
        }
        material("charred_planks",0x41373b,3,0);
        material("burnt_leaves",0x48444c,4,0);
        material("scorched_soil",0x3d3436,5,0);
        material("ash_block",0x686471,0,0);
        material("meltrock",0x28242f,5,0);
        material("rift_rock",0x211827,6,0xca1c39);
        material("eroded_space",0x100e19,9,0x3f3359);
        material("ritual_ember",0x311421,7,0xff421a);
        material("seal_remnant",0x351322,8,0xff1447);
        material("crystal_remnant",0x261839,8,0xc678ff);
        material("seal_remnant_cold",0x251827,8,0x751536);
        material("crystal_remnant_cold",0x231737,8,0x834dbf);
        material("ritual_ember_cold",0x311421,7,0x952334);
        for(int v=0;v<4;v++){
            material("seal_remnant_vein"+v,0x281924,10+v,0x97213b);
            material("crystal_remnant_vein"+v,0x211a2e,10+v,0x8854c3);
        }
    }
}
