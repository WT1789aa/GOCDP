package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import java.io.IOException;

public final class RitualCameraInventoryScreen extends GuiScreen {
    @Override public void drawScreen(int mouseX,int mouseY,float partial){
        drawDefaultBackground();int left=(width-194)/2,top=(height-160)/2;
        drawRect(left,top,left+194,top+160,0xEE171122);
        fontRenderer.drawString("物品栏 · 旁观只读",left+8,top+9,0xE8CEFF);
        fontRenderer.drawString("盔甲与副手",left+8,top+27,0xB9A3CD);
        ItemStack hovered=ItemStack.EMPTY;
        if(mc.player!=null)for(int slot=0;slot<41;slot++){
            int x,y;
            if(slot>=36){x=left+8+(slot-36)*20;y=top+41;}
            else if(slot<9){x=left+8+slot*20;y=top+126;}
            else{x=left+8+(slot-9)%9*20;y=top+64+(slot-9)/9*20;}
            drawRect(x-1,y-1,x+17,y+17,0xFF453952);
            ItemStack stack=mc.player.inventory.getStackInSlot(slot);
            RenderHelper.enableGUIStandardItemLighting();itemRender.renderItemAndEffectIntoGUI(stack,x,y);itemRender.renderItemOverlayIntoGUI(fontRenderer,stack,x,y,null);RenderHelper.disableStandardItemLighting();
            if(mouseX>=x&&mouseX<x+17&&mouseY>=y&&mouseY<y+17)hovered=stack;
        }
        super.drawScreen(mouseX,mouseY,partial);if(!hovered.isEmpty())renderToolTip(hovered,mouseX,mouseY);
    }
    @Override protected void keyTyped(char character,int key)throws IOException{if(key==mc.gameSettings.keyBindInventory.getKeyCode()){mc.displayGuiScreen(null);return;}super.keyTyped(character,key);}
    @Override public boolean doesGuiPauseGame(){return false;}
}
