package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;

/** 本地相机锚点不加入世界；保留原路径、回位曲线及旁观物品栏。 */
@Mod.EventBusSubscriber(modid=GeneratedMod.MOD_ID,value=Side.CLIENT)
public final class RitualCameraClient {
    private static RitualNetwork.Camera state;
    private static long ticks,received;
    private static Anchor anchor;
    private static WorldClient world;
    private static Integer previousType;
    public static void accept(RitualNetwork.Camera packet){
        if(packet.scene()==null){if(state!=null&&state.id().equals(packet.id()))clear();return;}
        if(state!=null&&!state.id().equals(packet.id()))clear();state=packet;received=ticks;
    }
    private static boolean active(){Minecraft mc=Minecraft.getMinecraft();return state!=null&&mc.world!=null&&mc.player!=null&&mc.player.isSpectator()&&LegacyDimensions.location(mc.world.provider.getDimension()).equals(state.dimension())&&ticks-received<=100;}
    public static boolean watching(java.util.UUID id){return active()&&state.id().equals(id);}
    private static RitualCameraReturn.Frame frame(float partial){
        if(state.returning()!=null)return state.returning().sample(state.returnAge()+ticks-received+partial);
        RitualNetwork.Scene scene=state.scene();RitualCameraPath.Pose p=RitualCameraPath.sample(scene.age()+Math.min(25,ticks-received+partial),scene.sealHeight());
        return new RitualCameraReturn.Frame(scene.x()+p.x(),scene.y()+p.y(),scene.z()+p.z(),p.yaw(),p.pitch());
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        Minecraft mc=Minecraft.getMinecraft();
        if(event.phase==TickEvent.Phase.START&&active()){
            while(mc.gameSettings.keyBindTogglePerspective.isPressed()){}
            for(KeyBinding key:mc.gameSettings.keyBindsHotbar)while(key.isPressed()){}
            while(mc.gameSettings.keyBindAttack.isPressed()){}
            while(mc.gameSettings.keyBindUseItem.isPressed()){}
            while(mc.gameSettings.keyBindPickBlock.isPressed()){}
            if(mc.currentScreen==null&&mc.gameSettings.keyBindInventory.isPressed())openInventory();
        }
        if(event.phase!=TickEvent.Phase.END||mc.isGamePaused())return;ticks++;
        if(state==null)return;
        if(mc.player==null||mc.world==null||ticks-received>100||(world!=null&&world!=mc.world)||!mc.player.isSpectator()){clear();return;}
        if(active())mc.player.motionX=mc.player.motionY=mc.player.motionZ=0;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void render(TickEvent.RenderTickEvent event){
        if(event.phase!=TickEvent.Phase.START||!active())return;Minecraft mc=Minecraft.getMinecraft();
        if(anchor==null){world=mc.world;previousType=mc.gameSettings.thirdPersonView;anchor=new Anchor(world);}
        RitualCameraReturn.Frame p=frame(mc.isGamePaused()?0:event.renderTickTime);
        anchor.setLocationAndAngles(p.x(),p.y(),p.z(),p.yaw(),p.pitch());
        anchor.lastTickPosX=anchor.prevPosX=p.x();anchor.lastTickPosY=anchor.prevPosY=p.y();anchor.lastTickPosZ=anchor.prevPosZ=p.z();
        anchor.prevRotationYaw=p.yaw();anchor.prevRotationPitch=p.pitch();
        mc.gameSettings.thirdPersonView=0;mc.setRenderViewEntity(anchor);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void hide(RenderPlayerEvent.Pre event){if(state!=null&&state.hidesPlayer(active(),event.getEntityPlayer().getUniqueID()))event.setCanceled(true);}
    @SubscribeEvent(priority=EventPriority.HIGH) public static void angles(EntityViewRenderEvent.CameraSetup event){
        if(!active()||anchor==null)return;RitualCameraReturn.Frame p=frame(Minecraft.getMinecraft().isGamePaused()?0:(float)event.getRenderPartialTicks());
        event.setYaw(p.yaw()+180F);event.setPitch(p.pitch());event.setRoll(0);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void input(InputUpdateEvent event){
        if(!active()||event.getEntityPlayer()!=Minecraft.getMinecraft().player)return;
        net.minecraft.util.MovementInput input=event.getMovementInput();input.moveStrafe=input.moveForward=0;
        input.forwardKeyDown=input.backKeyDown=input.leftKeyDown=input.rightKeyDown=input.jump=input.sneak=false;
        event.getEntityPlayer().motionX=event.getEntityPlayer().motionY=event.getEntityPlayer().motionZ=0;event.getEntityPlayer().setSprinting(false);
    }
    @SubscribeEvent public static void key(InputEvent.KeyInputEvent event){Minecraft mc=Minecraft.getMinecraft();if(active()&&mc.currentScreen==null&&Keyboard.getEventKeyState()&&Keyboard.getEventKey()==mc.gameSettings.keyBindInventory.getKeyCode())openInventory();}
    private static void openInventory(){Minecraft mc=Minecraft.getMinecraft();while(mc.gameSettings.keyBindInventory.isPressed()){}mc.displayGuiScreen(new RitualCameraInventoryScreen());}
    @SubscribeEvent public static void mouse(MouseEvent event){
        Minecraft mc=Minecraft.getMinecraft();if(!active()||mc.currentScreen!=null)return;
        if(event.isButtonstate()&&event.getButton()-100==mc.gameSettings.keyBindInventory.getKeyCode())openInventory();
        if(event.getButton()>=0||event.getDwheel()!=0)event.setCanceled(true);
    }
    @SubscribeEvent public static void logout(FMLNetworkEvent.ClientDisconnectionFromServerEvent event){Minecraft.getMinecraft().addScheduledTask(()->{clear();ticks=0;});}
    private static void clear(){Minecraft mc=Minecraft.getMinecraft();if(anchor!=null&&mc.getRenderViewEntity()==anchor)mc.setRenderViewEntity(mc.player);if(previousType!=null)mc.gameSettings.thirdPersonView=previousType;if(mc.currentScreen instanceof RitualCameraInventoryScreen)mc.displayGuiScreen(null);state=null;anchor=null;world=null;previousType=null;}
    private static final class Anchor extends Entity {
        Anchor(WorldClient world){super(world);setInvisible(true);setNoGravity(true);}
        @Override protected void entityInit(){}
        @Override protected void readEntityFromNBT(NBTTagCompound tag){}
        @Override protected void writeEntityToNBT(NBTTagCompound tag){}
        @Override public float getEyeHeight(){return 0;}
    }
    private RitualCameraClient(){}
}
