package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.*;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** 旧版容器终端，输入始终交给服务端校验。 */
public final class NukeScreen extends GuiContainer {
    private static final int GREEN=0xFF8EF0AD, MUTED=0xFF8CABA0, WHITE=0xFFD7E5E0;
    private final NukeMenu menu;
    private GuiTextField input;
    private int seenUpdate=-1, scroll, cooldown, historyIndex;
    private final List<String> history=new ArrayList<>();
    private List<String> rows=new ArrayList<>();
    private String unfinished="";
    public NukeScreen(NukeMenu menu) { super(menu); this.menu=menu; }
    @Override public void initGui() {
        String previous=input==null?"":input.getText();
        xSize=Math.min(580,width-12); ySize=Math.min(330,height-12);
        super.initGui(); Keyboard.enableRepeatEvents(true);
        input=new GuiTextField(0,fontRenderer,guiLeft+24,guiTop+ySize-40,xSize-36,18);
        input.setMaxStringLength(NukeLogic.MAX_COMMAND); input.setEnableBackgroundDrawing(false);
        input.setTextColor(GREEN); input.setCanLoseFocus(false); input.setFocused(true);
        input.setValidator(value->value.chars().noneMatch(Character::isISOControl));
        input.setText(previous); rewrap(); consume();
    }
    private void rewrap() {
        rows=new ArrayList<>();
        if(menu.clientSnapshot!=null) for(String line:menu.clientSnapshot.lines())
            rows.addAll(fontRenderer.listFormattedStringToWidth(line,xSize-28));
    }
    private void consume() {
        if(input==null||seenUpdate==menu.clientUpdate||menu.clientSnapshot==null)return;
        seenUpdate=menu.clientUpdate;
        if(menu.clientSnapshot.draft()!=null){input.setText(menu.clientSnapshot.draft());input.setCursorPositionEnd();}
        rewrap();scroll=0;
    }
    @Override public void updateScreen(){super.updateScreen();input.updateCursorCounter();if(cooldown>0)cooldown--;consume();}
    @Override public void drawScreen(int mouseX,int mouseY,float partial){consume();drawDefaultBackground();super.drawScreen(mouseX,mouseY,partial);input.drawTextBox();}
    private void text(String value,int x,int y,int color){fontRenderer.drawString(fontRenderer.trimStringToWidth(value,xSize-x-10),guiLeft+x,guiTop+y,color);}
    private int visibleRows(){return Math.max(1,(ySize-138)/11);}
    @Override protected void drawGuiContainerBackgroundLayer(float partial,int mouseX,int mouseY){
        int x=guiLeft,y=guiTop,w=xSize,h=ySize;
        drawRect(x-1,y-1,x+w+1,y+h+1,0xFF426653);drawRect(x,y,x+w,y+h,0xFF080D0B);
        drawRect(x,y,x+w,y+23,0xFF1F3029);text("GOC奇术核弹  /  命令终端",10,7,WHITE);
        NukeNetwork.Snapshot s=menu.clientSnapshot;
        text("操作列表 > "+(s==null?"连接中…":s.active()?"激活":"未激活"),10,30,s!=null&&s.active()?0xFFFFBC67:GREEN);
        if(s!=null){
            text("GOC_NUKE_START  ["+(s.active()?"已锁定":"可用")+"]    GOC_NUKE_STOP  ["+(s.active()?"可用":"已锁定")+"]",10,44,WHITE);
            text("启用命令："+(s.startConfigured()?"已配置":"未配置")+"  停用命令："+(s.stopConfigured()?"已配置":"未配置"),10,58,MUTED);
            text(s.editable()?"配置权限：允许  |  EDIT / EDIT_STOP":"配置权限：仅创造模式管理员可编辑",10,72,MUTED);
        }
        drawHorizontalLine(x+10,x+w-10,y+86,0xFF294437);
        int count=visibleRows();scroll=Math.max(0,Math.min(scroll,Math.max(0,rows.size()-count)));
        int start=Math.max(0,rows.size()-count-scroll);
        for(int i=start;i<Math.min(rows.size(),start+count);i++)fontRenderer.drawString(rows.get(i),x+12,y+92+(i-start)*11,GREEN);
        drawHorizontalLine(x+10,x+w-10,y+h-48,0xFF294437);text(">",11,h-40,GREEN);
        String mode="正在连接";
        if(s!=null)switch(s.mode()){
            case NukeMenu.START_PUZZLE:mode="启用验证";break;
            case NukeMenu.STOP_PUZZLE:mode="停用验证";break;
            case NukeMenu.EDIT_START:mode="编辑启用命令";break;
            case NukeMenu.EDIT_STOP:mode="编辑停用命令";break;
            default:mode="等待指令";
        }
        text(mode+"  |  回车提交 · 滚轮翻页 · Esc关闭",10,h-17,MUTED);
    }
    @Override protected void drawGuiContainerForegroundLayer(int x,int y){}
    private void submit(){
        NukeNetwork.Snapshot s=menu.clientSnapshot;
        if(s==null||cooldown>0||input.getText().trim().isEmpty())return;
        String value=input.getText();
        if(s.mode()!=NukeMenu.EDIT_START&&s.mode()!=NukeMenu.EDIT_STOP){history.add(value);if(history.size()>40)history.remove(0);}
        historyIndex=history.size();unfinished="";NukeNetwork.input(menu.windowId,s.session(),value);input.setText("");cooldown=4;
    }
    @Override protected void keyTyped(char character,int key){
        if(key==Keyboard.KEY_ESCAPE){mc.player.closeScreen();return;}
        if(key==Keyboard.KEY_RETURN||key==Keyboard.KEY_NUMPADENTER){submit();return;}
        if(key==Keyboard.KEY_UP||key==Keyboard.KEY_DOWN){
            if(historyIndex==history.size())unfinished=input.getText();
            historyIndex=Math.max(0,Math.min(history.size(),historyIndex+(key==Keyboard.KEY_UP?-1:1)));
            input.setText(historyIndex==history.size()?unfinished:history.get(historyIndex));return;
        }
        input.textboxKeyTyped(character,key);
    }
    @Override public void handleMouseInput()throws IOException{super.handleMouseInput();int delta=Mouse.getEventDWheel();if(delta!=0)scroll=Math.max(0,Math.min(Math.max(0,rows.size()-visibleRows()),scroll+(delta>0?3:-3)));}
    @Override protected void mouseClicked(int x,int y,int button){input.mouseClicked(x,y,button);input.setFocused(true);}
    @Override public void onGuiClosed(){super.onGuiClosed();Keyboard.enableRepeatEvents(false);}
    @Override public boolean doesGuiPauseGame(){return false;}
}
