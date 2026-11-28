package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.*;
import net.minecraft.command.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;

public final class NukeBlockEntity extends TileEntity {
    private final NukeLogic.State state=new NukeLogic.State();
    private int lastPuzzle=-1;
    private boolean executing;
    public NukeLogic.State state(){return state;}
    public static boolean canEdit(EntityPlayerMP player){return player.capabilities.isCreativeMode&&player.canUseCommand(2,"give");}
    public int nextPuzzle(){int size=NukeLogic.PUZZLES.size();int index=world.rand.nextInt(lastPuzzle<0?size:size-1);if(lastPuzzle>=0&&index>=lastPuzzle)index++;lastPuzzle=index;markDirty();return index;}
    public void configure(boolean start,String command){state.configure(start,command);markDirty();}
    @Override public boolean onlyOpsCanSetNbt(){return true;}
    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag){super.writeToNBT(tag);tag.setBoolean("Active",state.active());tag.setString("StartCommand",state.command(true));tag.setString("StopCommand",state.command(false));tag.setInteger("LastPuzzle",lastPuzzle);return tag;}
    @Override public void readFromNBT(NBTTagCompound tag){super.readFromNBT(tag);try{state.restore(tag.getBoolean("Active"),tag.getString("StartCommand"),tag.getString("StopCommand"));}catch(IllegalArgumentException e){state.restore(tag.getBoolean("Active"),"","");}lastPuzzle=tag.hasKey("LastPuzzle")?tag.getInteger("LastPuzzle"):-1;if(lastPuzzle < -1 || lastPuzzle>=NukeLogic.PUZZLES.size())lastPuzzle=-1;}
    @Override public NBTTagCompound getUpdateTag(){NBTTagCompound tag=new NBTTagCompound();tag.setString("id",GeneratedMod.MOD_ID+":goc_nuke");tag.setInteger("x",pos.getX());tag.setInteger("y",pos.getY());tag.setInteger("z",pos.getZ());return tag;}
    public static final class Result {
        private final boolean changed; private final List<String> messages;
        Result(boolean changed,List<String> messages){this.changed=changed;this.messages=messages;}
        public boolean changed(){return changed;}public List<String> messages(){return messages;}
    }
    public Result execute(EntityPlayerMP player,boolean start,long revision){
        if(executing||world.isRemote||isInvalid()||revision!=state.revision()||!state.canBegin(start))return new Result(false,LegacyCollections.of("状态已变更，请重新领取谜题。"));
        String command=state.command(start);if(command.isEmpty())return new Result(false,LegacyCollections.of("尚未配置命令，请联系创造模式管理员。"));
        Feedback feedback=new Feedback(player);boolean changed=false;executing=true;
        try{
            int success=world.getMinecraftServer().getCommandManager().executeCommand(feedback,command);
            if(!isInvalid()&&world.getTileEntity(pos)==this){changed=state.complete(start,revision,success>0);if(changed)markDirty();}
        }catch(RuntimeException e){feedback.messages.add("命令执行异常："+e.getClass().getSimpleName());}finally{executing=false;}
        if(!changed)feedback.messages.add("未确认命令成功，激活状态保持不变；请检查命令后重试。");
        return new Result(changed,LegacyCollections.copyOf(feedback.messages));
    }
    private final class Feedback implements ICommandSender {
        private final EntityPlayerMP player;private final List<String> messages=new ArrayList<>();
        Feedback(EntityPlayerMP player){this.player=player;}
        @Override public String getName(){return "GOC奇术核弹";}
        @Override public ITextComponent getDisplayName(){return new TextComponentString(getName());}
        @Override public boolean canUseCommand(int level,String command){return level<=2;}
        @Override public BlockPos getPosition(){return pos;}
        @Override public Vec3d getPositionVector(){return new Vec3d(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5);}
        @Override public World getEntityWorld(){return world;}
        @Override public Entity getCommandSenderEntity(){return player;}
        @Override public MinecraftServer getServer(){return world.getMinecraftServer();}
        @Override public boolean sendCommandFeedback(){return true;}
        @Override public void sendMessage(ITextComponent text){if(messages.size()<6){String value=text.getUnformattedText().replace('\n',' ').replace('\r',' ');messages.add(value.length()>240?value.substring(0,240)+"…":value);}}
    }
}
