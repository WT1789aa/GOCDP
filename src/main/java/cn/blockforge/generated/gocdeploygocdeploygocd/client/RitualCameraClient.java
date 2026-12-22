package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualCameraPath;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualCameraReturn;
import cn.blockforge.generated.gocdeploygocdeploygocd.RitualNetwork;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** 仅在本机存在的相机锚点：不注册、不加入世界、不渲染实体，使用正常世界相机矩阵。 */
@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class RitualCameraClient {
    private static RitualNetwork.Camera state;
    private static long ticks, received;
    private static Marker anchor;
    private static ClientLevel world;
    private static CameraType previousType;

    public static void accept(RitualNetwork.Camera packet) {
        if (packet.scene() == null) {
            if (state != null && state.id().equals(packet.id())) clear();
            return;
        }
        if (state != null && !state.id().equals(packet.id())) clear();
        state = packet;
        received = ticks;
    }
    static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return state != null && mc.level != null && mc.player != null && mc.player.isSpectator()
                && mc.level.dimension().location().equals(state.dimension()) && ticks - received <= 100;
    }
    public static boolean watching(java.util.UUID id) { return active() && state.id().equals(id); }
    private static float age(float partial) {
        float age = state.scene().age() + Math.min(25, ticks - received + partial);
        var scene=RitualClient.SCENES.get(state.id());
        if (scene!=null && age>=cn.blockforge.generated.gocdeploygocdeploygocd.RitualSequence.IMPACT_TICK)
            return scene.sceneAge(partial);
        return age;
    }
    private static RitualCameraReturn.Frame frame(float partial) {
        if (state.returning() != null)
            return state.returning().sample(state.returnAge() + ticks - received + partial);
        var overview=ScarView.overview(state.id(),partial);
        if(overview!=null)return overview;
        RitualCameraPath.Pose pose = RitualCameraPath.sample(age(partial), state.scene().sealHeight());
        var scene = state.scene();
        return new RitualCameraReturn.Frame(scene.x() + pose.x(), scene.y() + pose.y(), scene.z() + pose.z(),
                pose.yaw(), pose.pitch());
    }
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.START && active()) {
            // 只消耗会改变视点/旁观目标的按键，聊天和Esc不拦截。
            while (mc.options.keyTogglePerspective.consumeClick()) { }
            for (var key : mc.options.keyHotbarSlots) while (key.consumeClick()) { }
            if (mc.screen == null && mc.options.keyInventory.consumeClick()) openInventory();
        }
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) return;
        ticks++;
        if (state == null) return;
        if (mc.player == null || mc.level == null || ticks - received > 100
                || (world != null && world != mc.level) || !mc.player.isSpectator()) {
            clear(); return;
        }
        if (active()) mc.player.setDeltaMovement(Vec3.ZERO);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (anchor == null) {
            world = mc.level;
            previousType = mc.options.getCameraType();
            anchor = new Marker(EntityType.MARKER, world);
            anchor.setInvisible(true);
            anchor.setNoGravity(true);
        }
        float partial = mc.isPaused() ? 0 : event.renderTickTime;
        RitualCameraReturn.Frame pose = frame(partial);
        anchor.moveTo(pose.x(), pose.y(), pose.z(), pose.yaw(), pose.pitch());
        anchor.setOldPosAndRot();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (mc.getCameraEntity() != anchor) mc.setCameraEntity(anchor);
    }
    /** 只屏蔽运镜名单中的玩家，包含旁观头部、装备层和名字；不改实体隐身状态。 */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hideCameraPlayers(RenderPlayerEvent.Pre event) {
        if (state != null && state.hidesPlayer(active(), event.getEntity().getUUID())) event.setCanceled(true);
    }
    /** 先设置运镜角度，原有轻震/落地震荡随后叠加，不能覆盖原效果。 */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void angles(ViewportEvent.ComputeCameraAngles event) {
        if (!active() || anchor == null) return;
        float partial = Minecraft.getInstance().isPaused() ? 0 : (float) event.getPartialTick();
        RitualCameraReturn.Frame pose = frame(partial);
        event.setYaw(pose.yaw()); event.setPitch(pose.pitch()); event.setRoll(0);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void input(MovementInputUpdateEvent event) {
        if (!active() || event.getEntity() != Minecraft.getInstance().player) return;
        var input = event.getInput();
        input.leftImpulse = input.forwardImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        event.getEntity().setDeltaMovement(Vec3.ZERO);
        event.getEntity().setSprinting(false);
    }
    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (active() && mc.screen == null && event.getAction() == GLFW.GLFW_PRESS
                && mc.options.keyInventory.matches(event.getKey(), event.getScanCode())) openInventory();
    }
    private static void openInventory() {
        Minecraft mc = Minecraft.getInstance();
        while (mc.options.keyInventory.consumeClick()) { }
        mc.setScreen(new RitualCameraInventoryScreen());
    }
    @SubscribeEvent
    public static void mouse(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.screen != null) return;
        if (event.getAction() == GLFW.GLFW_PRESS && mc.options.keyInventory.matchesMouse(event.getButton())) openInventory();
        event.setCanceled(true);
    }
    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        if (active() && Minecraft.getInstance().screen == null) event.setCanceled(true);
    }
    @SubscribeEvent
    public static void interaction(InputEvent.InteractionKeyMappingTriggered event) {
        if (active()) { event.setCanceled(true); event.setSwingHand(false); }
    }
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); ticks = 0; }

    private static void clear() {
        Minecraft mc = Minecraft.getInstance();
        if (anchor != null && mc.getCameraEntity() == anchor) mc.setCameraEntity(mc.player);
        if (previousType != null) mc.options.setCameraType(previousType);
        if (mc.screen instanceof RitualCameraInventoryScreen) mc.setScreen(null);
        state = null; anchor = null; world = null; previousType = null;
    }
    private RitualCameraClient() { }
}
