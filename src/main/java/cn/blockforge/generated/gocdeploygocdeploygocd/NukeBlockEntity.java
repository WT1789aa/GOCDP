package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class NukeBlockEntity extends BlockEntity implements MenuProvider {
    private final NukeLogic.State state = new NukeLogic.State();
    private int lastPuzzle = -1;
    private boolean executing;
    public NukeBlockEntity(BlockPos pos, BlockState blockState) { super(NukeRegistry.NUKE_ENTITY.get(), pos, blockState); }
    public NukeLogic.State state() { return state; }
    public static boolean canEdit(ServerPlayer player) { return player.isCreative() && player.canUseGameMasterBlocks(); }
    public int nextPuzzle() {
        int size = NukeLogic.PUZZLES.size();
        int index = level.random.nextInt(lastPuzzle < 0 ? size : size - 1);
        if (lastPuzzle >= 0 && index >= lastPuzzle) index++;
        lastPuzzle = index;
        setChanged();
        return index;
    }
    public void configure(boolean start, String command) {
        state.configure(start, command);
        setChanged();
    }
    @Override public boolean onlyOpCanSetNbt() { return true; }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Active", state.active());
        tag.putString("StartCommand", state.command(true));
        tag.putString("StopCommand", state.command(false));
        tag.putInt("LastPuzzle", lastPuzzle);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        try { state.restore(tag.getBoolean("Active"), tag.getString("StartCommand"), tag.getString("StopCommand")); }
        catch (IllegalArgumentException invalid) { state.restore(tag.getBoolean("Active"), "", ""); }
        lastPuzzle = tag.contains("LastPuzzle") ? tag.getInt("LastPuzzle") : -1;
        if (lastPuzzle < -1 || lastPuzzle >= NukeLogic.PUZZLES.size()) lastPuzzle = -1;
    }
    // 不广播含有命令的 NBT，客户端只收到当前终端需要的脱敏状态。
    @Override public CompoundTag getUpdateTag() { return new CompoundTag(); }
    @Override public Component getDisplayName() { return Component.literal("GOC奇术核弹"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new NukeMenu(id, inventory, this);
    }

    public record Result(boolean changed, List<String> messages) { }
    public Result execute(ServerPlayer player, boolean start, long expectedRevision) {
        if (executing || !(level instanceof ServerLevel serverLevel) || isRemoved()
                || expectedRevision != state.revision() || !state.canBegin(start)) {
            return new Result(false, List.of("状态已变更，请重新领取谜题。"));
        }
        String command = state.command(start);
        if (command.isBlank()) return new Result(false, List.of("尚未配置命令，请联系创造模式管理员。"));
        Feedback feedback = new Feedback();
        // 固定二级命令权限；相对坐标基于核弹底座，@s 指向答题者，不借用答题者的权限。
        CommandSourceStack source = new CommandSourceStack(feedback,
                new Vec3(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5),
                Vec2.ZERO, serverLevel, 2, "GOC奇术核弹", getDisplayName(), serverLevel.getServer(), player)
                .withCallback((context, success, value) -> { if (success) feedback.success = true; });
        executing = true;
        boolean changed = false;
        try {
            serverLevel.getServer().getCommands().performPrefixedCommand(source, command);
            // 命令可能移除自身，不能把结果写入同坐标的新方块。
            if (!isRemoved() && level.getBlockEntity(worldPosition) == this) {
                changed = state.complete(start, expectedRevision, feedback.success);
                if (changed) setChanged();
            }
        } catch (RuntimeException exception) {
            feedback.messages.add("命令执行异常：" + exception.getClass().getSimpleName());
        } finally {
            executing = false;
        }
        if (!changed) feedback.messages.add("未确认命令成功，激活状态保持不变；请检查命令后重试。");
        return new Result(changed, List.copyOf(feedback.messages));
    }
    private static final class Feedback implements CommandSource {
        private final List<String> messages = new ArrayList<>();
        private boolean success;
        @Override public void sendSystemMessage(Component message) {
            if (messages.size() < 6) {
                String text = message.getString().replace('\n', ' ').replace('\r', ' ');
                messages.add(text.length() > 240 ? text.substring(0, 240) + "…" : text);
            }
        }
        @Override public boolean acceptsSuccess() { return true; }
        @Override public boolean acceptsFailure() { return true; }
        @Override public boolean shouldInformAdmins() { return false; }
    }
}
