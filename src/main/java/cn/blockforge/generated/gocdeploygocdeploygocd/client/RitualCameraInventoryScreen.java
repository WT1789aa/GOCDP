package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** 旁观模式专用物品栏：可查看全部物品与说明，不发送容器操作或伪造创造权限。 */
public final class RitualCameraInventoryScreen extends Screen {
    public RitualCameraInventoryScreen() { super(Component.literal("物品栏 · GOC奇术打击观赏中")); }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics, mouseX, mouseY, partial);
        int left = (width - 194) / 2, top = (height - 160) / 2;
        graphics.fill(left, top, left + 194, top + 160, 0xEE171122);
        graphics.drawString(font, "物品栏 · 旁观只读", left + 8, top + 9, 0xE8CEFF, false);
        graphics.drawString(font, "盔甲与副手", left + 8, top + 27, 0xB9A3CD, false);
        ItemStack hovered = ItemStack.EMPTY;
        if (minecraft.player != null) {
            for (int slot = 0; slot < 41; slot++) {
                int x, y;
                if (slot >= 36) { x = left + 8 + (slot - 36) * 20; y = top + 41; }
                else if (slot < 9) { x = left + 8 + slot * 20; y = top + 126; }
                else { x = left + 8 + ((slot - 9) % 9) * 20; y = top + 64 + ((slot - 9) / 9) * 20; }
                graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF453952);
                ItemStack stack = minecraft.player.getInventory().getItem(slot);
                graphics.renderItem(stack, x, y);
                graphics.renderItemDecorations(font, stack, x, y);
                if (mouseX >= x && mouseX < x + 17 && mouseY >= y && mouseY < y + 17) hovered = stack;
            }
        }
        super.render(graphics, mouseX, mouseY, partial);
        if (!hovered.isEmpty()) graphics.setTooltipForNextFrame(font, hovered, mouseX, mouseY);
    }
    @Override public boolean keyPressed(KeyEvent event) {
        if (minecraft.options.keyInventory.matches(event)) { onClose(); return true; }
        return super.keyPressed(event);
    }
    @Override public boolean isPauseScreen() { return false; }
}
