import cn.blockforge.generated.gocdeploygocdeploygocd.SeaTimeline;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public final class RitualSeaTimelineTest {
    public static void main(String[] args) throws Exception {
        if(!(SeaTimeline.FREEZE<SeaTimeline.ISOLATE && SeaTimeline.ISOLATE<SeaTimeline.WORK
            && SeaTimeline.DURATION<SeaTimeline.RETIRE))throw new AssertionError("unsafe order");
        if(!SeaTimeline.sync(SeaTimeline.FREEZE)||!SeaTimeline.sync(SeaTimeline.ISOLATE))
            throw new AssertionError("missing handover");
        for(int tick=SeaTimeline.FREEZE;tick<SeaTimeline.ISOLATE;tick++)
            if(SeaTimeline.initialAge(tick)!=tick-SeaTimeline.FREEZE)throw new AssertionError("prelude");
        for(int tick:new int[]{SeaTimeline.ISOLATE,SeaTimeline.WORK,10000})
            if(SeaTimeline.initialAge(tick)!=SeaTimeline.DURATION)throw new AssertionError("late join");
        int exit=0;
        for(int i=0;i<1800;i++)exit=SeaTimeline.advance(exit,false);
        if(exit!=100)throw new AssertionError("unsafe reveal");
        for(int i=0;i<40;i++)exit=SeaTimeline.advance(exit,true);
        if(exit!=SeaTimeline.CONTROL)throw new AssertionError("input restored at wrong frame");
        for(int i=0;i<100;i++)exit=SeaTimeline.advance(exit,true);
        if(exit!=SeaTimeline.END||exit!=190)throw new AssertionError("afterimage");
        Path base=Path.of("src/main/resources/assets/gocdeploy_gocdeploy_gocd/textures/effect");
        BufferedImage img=ImageIO.read(base.resolve("dream.png").toFile());
        if(img.getWidth()!=4096||img.getHeight()!=1152)throw new AssertionError("incorrect sky coordinates");
        BufferedImage disc=ImageIO.read(base.resolve("ornaments.png").toFile());
        if(disc.getWidth()!=2048||disc.getHeight()!=1024)throw new AssertionError("incorrect disc and scatter tiles");
        // Red/green in the second tile store near and far emission. The wider
        // layer should extend outside the limb, but never leak through its border.
        long near=0,far=0;
        int hottest=0,coldest=255,veil=0;
        for(int y=0;y<1024;y++)for(int x=0;x<1024;x++){
            int maps=disc.getRGB(1024+x,y);
            int pigment=disc.getRGB(x,y);
            int d=(x-512)*(x-512)+(y-512)*(y-512);
            if(d<240*240){
                hottest=Math.max(hottest,(pigment>>8)&255);
                coldest=Math.min(coldest,(pigment>>8)&255);
                veil=Math.max(veil,maps&255);
            }
            if(d>355*355&&d<400*400){
                near+=(maps>>16)&255;
                far+=(maps>>8)&255;
            }
            if((x==0||x==1023||y==0||y==1023)&&(maps&0xffff00)!=0)
                throw new AssertionError("scattered light at atlas boundary");
        }
        if(far<=near || hottest-coldest<108 || veil<100)
            throw new AssertionError("stellar light or veil missing");
        if(ImageIO.read(base.resolve("galaxy.png").toFile()).getWidth()!=3072)
            throw new AssertionError("missing original galaxy");
    }
}
