package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.*;
import net.minecraft.command.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;

/** 旧版命令入口，保留即时、预约、相对与局部坐标。 */
public final class RitualCommand extends CommandBase {
    private final boolean timed;
    public RitualCommand(boolean timed){this.timed=timed;}
    @Override public String getName(){return timed?"goctimedeploy":"gocdeploy";}
    @Override public String getUsage(ICommandSender sender){return "/"+getName()+" "+(timed?"<ticks> ":"")+"[in <维度>] <x> <y> <z> [auto|高度] [特性]";}
    @Override public int getRequiredPermissionLevel(){return 0;}
    @Override public void execute(MinecraftServer server,ICommandSender sender,String[] args)throws CommandException{
        LegacyCommandSource source=new LegacyCommandSource(sender);
        if(args.length==0||args[0].equals("help")){if(timed&&!sender.canUseCommand(2,getName()))throw new CommandException("需要二级命令权限。");RitualServer.help(source,args.length>1?parseInt(args[1],1,4):1);return;}
        if(!sender.canUseCommand(2,getName()))throw new CommandException("需要二级命令权限。");
        if(args[0].equals("status")){if(args.length!=1)throw new WrongUsageException(getUsage(sender));RitualServer.status(source);return;}
        if(args[0].equals("clear")){if(args.length!=1)throw new WrongUsageException(getUsage(sender));RitualServer.clear(source);return;}
        int i=0,delay=timed?parseInt(args[i++],0):0;
        WorldServer world=(WorldServer)sender.getEntityWorld();
        if(i<args.length&&args[i].equals("in")){
            if(args.length<i+5)throw new WrongUsageException(getUsage(sender));
            int dimension=LegacyDimensions.parse(args[i+1]);
            world=net.minecraftforge.common.DimensionManager.getWorld(dimension);
            if(world==null)throw new CommandException("目标维度尚未加载或不存在。");
            i+=2;
        }
        if(args.length<i+3)throw new WrongUsageException(getUsage(sender));
        Vec3d pos=coordinates(sender,args,i);i+=3;
        String mode="auto";float height=0;
        if(i<args.length){mode=args[i].equals("auto")?"auto":"custom";if(mode.equals("custom"))height=(float)parseDouble(args[i],110,256);i++;}
        String features=i<args.length?buildString(args,i):null;
        RitualServer.deploy(source,world,pos,delay,mode,height,features);
    }
    private static Vec3d coordinates(ICommandSender sender,String[] a,int i)throws CommandException{
        Vec3d origin=sender.getPositionVector();
        boolean local=a[i].startsWith("^")||a[i+1].startsWith("^")||a[i+2].startsWith("^");
        if(!local)return new Vec3d(parseDouble(origin.x,a[i],false),parseDouble(origin.y,a[i+1],false),parseDouble(origin.z,a[i+2],false));
        for(int j=0;j<3;j++)if(!a[i+j].startsWith("^"))throw new CommandException("局部坐标必须三个分量全部使用 ^。");
        double left=local(a[i]),up=local(a[i+1]),forward=local(a[i+2]);
        net.minecraft.entity.Entity e=sender.getCommandSenderEntity();
        double yaw=Math.toRadians(e==null?0:e.rotationYaw),pitch=Math.toRadians(e==null?0:e.rotationPitch);
        Vec3d f=new Vec3d(-Math.sin(yaw)*Math.cos(pitch),-Math.sin(pitch),Math.cos(yaw)*Math.cos(pitch));
        Vec3d l=new Vec3d(Math.cos(yaw),0,Math.sin(yaw));
        Vec3d u=f.crossProduct(l);
        return origin.add(l.scale(left)).add(u.scale(up)).add(f.scale(forward));
    }
    private static double local(String s)throws CommandException{return s.length()==1?0:parseDouble(s.substring(1));}
    @Override public List<String> getTabCompletions(MinecraftServer server,ICommandSender sender,String[] args,BlockPos target){
        if(args.length==1)return getListOfStringsMatchingLastWord(args,"help","status","clear",timed?"200":"in", "~");
        if(args.length>1&&args[args.length-2].equals("in"))return getListOfStringsMatchingLastWord(args,"minecraft:overworld","minecraft:the_nether","minecraft:the_end");
        int first=timed?1:0;if(args.length>first&&args[first].equals("in"))first+=2;
        if(args.length>first&&args.length<=first+3)return getTabCompletionCoordinate(args,first,target);
        if(args.length==first+4)return getListOfStringsMatchingLastWord(args,"auto","110","130","150","256");
        if(args.length>first+4){String last=args[args.length-1];int colon=last.lastIndexOf(':');if(colon>=0){String prefix=last.substring(0,colon+1);return getListOfStringsMatchingLastWord(args,prefix+"true",prefix+"false");}return getListOfStringsMatchingLastWord(args,"{[camera:","{[weather:");}
        return Collections.emptyList();
    }
}
