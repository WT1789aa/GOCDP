package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.NukeLogic;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeMenu;
import cn.blockforge.generated.gocdeploygocdeploygocd.NukeNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

/** 纯绘制终端：不加载额外贴图，不生成粒子，不播放世界音效。 */
public final class NukeScreen extends AbstractContainerScreen<NukeMenu> {
    private static final int GREEN = 0xFF8EF0AD, MUTED = 0xFF8CABA0, WHITE = 0xFFD7E5E0;
    private EditBox input;
    private int seenUpdate = -1;
    private int scroll;
    private int totalRows;
    private int inputCooldown;
    private final List<String> history = new ArrayList<>();
    private int historyIndex;
    private String unfinished = "";
    private List<FormattedCharSequence> wrappedLines = List.of();

    public NukeScreen(NukeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 580;
        imageHeight = 330;
    }
    @Override protected void init() {
        String previous = input == null ? "" : input.getValue();
        imageWidth = Math.min(580, width - 12);
        imageHeight = Math.min(330, height - 12);
        super.init();
        input = new EditBox(font, leftPos + 24, topPos + imageHeight - 40, imageWidth - 36, 18, Component.literal("终端输入"));
        input.setMaxLength(NukeLogic.MAX_COMMAND);
        input.setBordered(false);
        input.setTextColor(GREEN);
        input.setCanLoseFocus(false);
        input.setFilter(value -> value.chars().noneMatch(Character::isISOControl));
        input.setValue(previous);
        input.setHint(Component.literal("输入指令或谜题答案"));
        addRenderableWidget(input);
        setInitialFocus(input);
        rewrap();
        consumeSnapshot();
    }
    private void rewrap() {
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        if (menu.clientSnapshot != null) {
            for (String line : menu.clientSnapshot.lines()) wrapped.addAll(font.split(Component.literal(line), imageWidth - 28));
        }
        wrappedLines = List.copyOf(wrapped);
        totalRows = wrappedLines.size();
    }
    private void consumeSnapshot() {
        if (seenUpdate == menu.clientUpdate || menu.clientSnapshot == null) return;
        seenUpdate = menu.clientUpdate;
        NukeNetwork.Snapshot snapshot = menu.clientSnapshot;
        if (snapshot.draft() != null) {
            input.setValue(snapshot.draft());
            input.moveCursorToEnd(false);
        }
        rewrap();
        scroll = 0;
    }
    @Override protected void containerTick() {
        if (inputCooldown > 0) inputCooldown--;
        consumeSnapshot();
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        consumeSnapshot();
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    private void text(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(font, font.plainSubstrByWidth(text, imageWidth - x - 10), leftPos + x, topPos + y, color, false);
    }
    private int visibleRows() { return Math.max(1, (imageHeight - 138) / 11); }
    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF426653);
        graphics.fill(x, y, x + w, y + h, 0xFF080D0B);
        graphics.fill(x, y, x + w, y + 23, 0xFF1F3029);
        text(graphics, "GOC奇术核弹  /  命令终端", 10, 7, WHITE);
        NukeNetwork.Snapshot snapshot = menu.clientSnapshot;
        text(graphics, "操作列表 > " + (snapshot == null ? "连接中…" : snapshot.active() ? "激活" : "未激活"),
                10, 30, snapshot != null && snapshot.active() ? 0xFFFFBC67 : GREEN);
        if (snapshot != null) {
            text(graphics, "GOC_NUKE_START  [" + (snapshot.active() ? "已锁定" : "可用") + "]    GOC_NUKE_STOP  ["
                    + (snapshot.active() ? "可用" : "已锁定") + "]", 10, 44, WHITE);
            text(graphics, "启用命令：" + (snapshot.startConfigured() ? "已配置" : "未配置") + "  停用命令："
                    + (snapshot.stopConfigured() ? "已配置" : "未配置"), 10, 58, MUTED);
            text(graphics, snapshot.editable() ? "配置权限：允许  |  EDIT / EDIT_STOP" : "配置权限：仅创造模式管理员可编辑", 10, 72, MUTED);
        }
        graphics.hLine(x + 10, x + w - 10, y + 86, 0xFF294437);
        int count = visibleRows();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, totalRows - count)));
        int start = Math.max(0, totalRows - count - scroll);
        graphics.enableScissor(x + 10, y + 91, x + w - 10, y + h - 49);
        for (int i = start; i < Math.min(totalRows, start + count); i++) {
            graphics.drawString(font, wrappedLines.get(i), x + 12, y + 92 + (i - start) * 11, GREEN, false);
        }
        graphics.disableScissor();
        graphics.hLine(x + 10, x + w - 10, y + h - 48, 0xFF294437);
        text(graphics, ">", 11, h - 40, GREEN);
        String mode = snapshot == null ? "正在连接" : switch (snapshot.mode()) {
            case NukeMenu.START_PUZZLE -> "启用验证";
            case NukeMenu.STOP_PUZZLE -> "停用验证";
            case NukeMenu.EDIT_START -> "编辑启用命令";
            case NukeMenu.EDIT_STOP -> "编辑停用命令";
            default -> "等待指令";
        };
        text(graphics, mode + "  |  回车提交 · 滚轮翻页 · Esc关闭", 10, h - 17, MUTED);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) { }
    private void submit() {
        NukeNetwork.Snapshot snapshot = menu.clientSnapshot;
        if (snapshot == null || inputCooldown > 0 || input.getValue().isBlank()) return;
        String value = input.getValue();
        if (snapshot.mode() != NukeMenu.EDIT_START && snapshot.mode() != NukeMenu.EDIT_STOP) {
            history.add(value);
            if (history.size() > 40) history.remove(0);
        }
        historyIndex = history.size();
        unfinished = "";
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(
                new NukeNetwork.Input(menu.containerId, snapshot.session(), value));
        input.setValue("");
        inputCooldown = 4;
    }
    @Override public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { submit(); return true; }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            if (historyIndex == history.size()) unfinished = input.getValue();
            historyIndex = Math.max(0, Math.min(history.size(), historyIndex + (key == GLFW.GLFW_KEY_UP ? -1 : 1)));
            input.setValue(historyIndex == history.size() ? unfinished : history.get(historyIndex));
            return true;
        }
        // 不把 E、数字或 Q 交给容器快捷键，避免输入单词时关闭终端或操作物品。
        input.keyPressed(event);
        return true;
    }
    @Override public boolean charTyped(CharacterEvent event) { return input.charTyped(event); }
    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        scroll = Math.max(0, Math.min(Math.max(0, totalRows - visibleRows()), scroll + (delta > 0 ? 3 : -3)));
        return true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        input.mouseClicked(event, doubleClick);
        input.setFocused(true);
        setFocused(input);
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) { return input.mouseReleased(event); }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) { return input.mouseDragged(event, dx, dy); }
    @Override public boolean isPauseScreen() { return false; }
}
