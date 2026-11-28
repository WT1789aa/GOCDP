package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** 无物品槽的终端菜单。谜底、命令与状态机始终由服务器保管。 */
public final class NukeMenu extends AbstractContainerMenu {
    public static final int IDLE = 0, START_PUZZLE = 1, STOP_PUZZLE = 2, EDIT_START = 3, EDIT_STOP = 4;
    private final NukeBlockEntity entity;
    private final Player viewer;
    public final BlockPos pos;
    private final UUID session = UUID.randomUUID();
    private final List<String> lines = new ArrayList<>();
    private int mode;
    private int puzzle = -1;
    private long puzzleRevision;
    private long observedRevision = -1;
    private long lastInputTick = Long.MIN_VALUE;
    private boolean observedEdit;
    private boolean initialized;
    public NukeNetwork.Snapshot clientSnapshot;
    public int clientUpdate;

    public NukeMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        super(NukeRegistry.NUKE_MENU.get(), id);
        pos = buffer.readBlockPos();
        viewer = inventory.player;
        entity = null;
    }

    public NukeMenu(int id, Inventory inventory, NukeBlockEntity entity) {
        super(NukeRegistry.NUKE_MENU.get(), id);
        this.entity = entity;
        viewer = inventory.player;
        pos = entity.getBlockPos();
        line("GOC奇术核弹 · 安全操作终端");
        line("输入 HELP 查看指令。谜题使用凯撒密码，字母循环位移1至3位。");
        line("启停仅在答对且绑定命令成功后生效。关闭界面取消当前答题。");
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override public boolean stillValid(Player player) {
        if (entity == null) return true;
        if (entity.isRemoved() || !player.isAlive() || player.isSpectator() || player.level() != entity.getLevel()
                || !player.level().hasChunkAt(pos) || !player.level().hasChunkAt(pos.above())
                || player.level().getBlockEntity(pos) != entity || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5) > 64) return false;
        var upper = player.level().getBlockState(pos.above());
        return upper.is(NukeRegistry.NUKE.get()) && upper.getValue(NukeBlock.HALF) == DoubleBlockHalf.UPPER;
    }

    private void line(String text) {
        for (String part : text.split("\n")) {
            lines.add(part.length() <= NukeLogic.MAX_COMMAND ? part : part.substring(0, NukeLogic.MAX_COMMAND));
            while (lines.size() > 64) lines.remove(0);
        }
    }

    private void clearOperation() { mode = IDLE; puzzle = -1; }

    private boolean synchronizeState(ServerPlayer player) {
        boolean editable = NukeBlockEntity.canEdit(player);
        boolean changed = entity.state().revision() != observedRevision || editable != observedEdit;
        if (initialized && changed && mode != IDLE) {
            clearOperation();
            line("状态、配置或权限已更新；当前操作已取消，请重新输入指令。");
        }
        observedRevision = entity.state().revision();
        observedEdit = editable;
        initialized = true;
        return changed;
    }

    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (entity != null && viewer instanceof ServerPlayer player && stillValid(player) && synchronizeState(player)) send(player, null);
    }

    private void send(ServerPlayer player, String draft) {
        NukeNetwork.send(player, new NukeNetwork.Snapshot(containerId, session, entity.state().active(),
                NukeBlockEntity.canEdit(player), !entity.state().command(true).isBlank(), !entity.state().command(false).isBlank(),
                mode, List.copyOf(lines), draft));
    }

    public void input(ServerPlayer player, UUID token, String raw) {
        if (entity == null || player != viewer || player.containerMenu != this || !session.equals(token) || !stillValid(player)) return;
        long now = player.level().getGameTime();
        if (lastInputTick != Long.MIN_VALUE && now >= lastInputTick && now - lastInputTick < 2) return;
        lastInputTick = now;
        if (raw.length() > NukeLogic.MAX_COMMAND || raw.chars().anyMatch(Character::isISOControl)) {
            line("输入无效：仅接受不超过2048个字符的单行文本。");
            send(player, null);
            return;
        }
        synchronizeState(player);
        String text = raw.strip();
        if (text.isEmpty()) return;
        String key = text.toUpperCase(Locale.ROOT);
        if (key.equals("CANCEL")) {
            clearOperation(); line("已取消当前操作。");
        } else if (mode == EDIT_START || mode == EDIT_STOP) {
            if (!NukeBlockEntity.canEdit(player)) {
                clearOperation(); line("拒绝修改：需要创造模式和管理员权限等级2。");
            } else {
                boolean start = mode == EDIT_START;
                try {
                    entity.configure(start, key.equals("CLEAR_COMMAND") ? "" : text);
                    clearOperation();
                    observedRevision = entity.state().revision();
                    line((start ? "启用" : "停用") + "命令已保存。相对坐标基于核弹底座，执行权限等级2。");
                } catch (IllegalArgumentException invalid) { line(invalid.getMessage()); }
            }
        } else if (key.equals("HELP")) {
            line("GOC_NUKE_START：未激活时领取启用谜题。");
            line("GOC_NUKE_STOP：激活后领取停用谜题。");
            line("EDIT / EDIT_STOP：编辑启用 / 停用命令，仅创造模式管理员可用。");
            line("编辑后回车保存；CLEAR_COMMAND 清空配置；CANCEL 取消操作。");
            line("STATUS 查看状态；CLEAR 清屏；滚轮翻阅记录；Esc 关闭终端。");
        } else if (key.equals("CLEAR")) {
            lines.clear(); line("记录已清空；当前状态未改变。");
            if (puzzle >= 0) showPuzzle();
        } else if (key.equals("STATUS")) {
            line("操作列表：" + (entity.state().active() ? "激活" : "未激活"));
            line("启用命令：" + configured(true) + "；停用命令：" + configured(false));
        } else if (key.equals("EDIT") || key.equals("EDIT_STOP")) {
            if (!NukeBlockEntity.canEdit(player)) line("拒绝修改：需要创造模式和管理员权限等级2。");
            else {
                clearOperation();
                boolean start = key.equals("EDIT");
                mode = start ? EDIT_START : EDIT_STOP;
                line("编辑" + (start ? "启用" : "停用") + "命令：修改输入框中的内容，回车保存，CANCEL 放弃。");
                line("可带开头的 /；单条命令最多2048字符。CLEAR_COMMAND 清空配置。");
                send(player, entity.state().command(start));
                return;
            }
        } else if (key.equals("GOC_NUKE_START") || key.equals("GOC_NUKE_STOP")) {
            boolean start = key.equals("GOC_NUKE_START");
            if (!entity.state().canBegin(start)) {
                line(start ? "已激活，禁止重复启用；请输入 GOC_NUKE_STOP。" : "当前未激活；请输入 GOC_NUKE_START。");
            } else if (entity.state().command(start).isBlank()) {
                line((start ? "启用" : "停用") + "命令尚未配置，请联系创造模式管理员。");
            } else if (puzzle >= 0) {
                line("已有待解谜题，请回答或输入 CANCEL 取消。");
                showPuzzle();
            } else {
                mode = start ? START_PUZZLE : STOP_PUZZLE;
                puzzle = entity.nextPuzzle();
                puzzleRevision = entity.state().revision();
                showPuzzle();
            }
        } else if (puzzle >= 0) {
            if (puzzleRevision != entity.state().revision()) {
                clearOperation(); line("谜题已过期，请重新领取。");
            } else if (!NukeLogic.PUZZLES.get(puzzle).matches(text)) {
                line("答案不正确，请重试；输入英文原词，不区分大小写。");
            } else {
                boolean start = mode == START_PUZZLE;
                long revision = puzzleRevision;
                clearOperation(); // 执行前消耗题目，失败也不自动重试，避免重复产生副作用。
                line("解密通过，正在执行" + (start ? "启用" : "停用") + "命令。");
                NukeBlockEntity.Result result = entity.execute(player, start, revision);
                result.messages().forEach(this::line);
                observedRevision = entity.state().revision();
                if (result.changed()) line(start ? "命令成功，操作列表已更新为：激活。" : "命令成功，操作列表已更新为：未激活。");
            }
        } else {
            line("未知指令。输入 HELP 查看操作列表。");
        }
        send(player, null);
    }

    private String configured(boolean start) { return entity.state().command(start).isBlank() ? "未配置" : "已配置"; }

    private void showPuzzle() {
        NukeLogic.Puzzle entry = NukeLogic.PUZZLES.get(puzzle);
        line("【" + (mode == START_PUZZLE ? "启用" : "停用") + "验证】题号 " + (puzzle + 1) + "/30");
        line("密文：" + entry.cipher() + "    加密位移：+" + entry.shift());
        line("请将每个字母向前还原" + entry.shift() + "位（A之前循环至Z）。");
        line("提示：" + entry.hint() + "；答案为" + entry.answer().length() + "个英文字母。");
    }
}
