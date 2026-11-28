package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.util.ResourceLocation;
import net.minecraft.command.CommandException;

public final class LegacyDimensions {
    public static ResourceLocation location(int dimension) {
        if(dimension==0)return new ResourceLocation("minecraft","overworld");
        if(dimension==-1)return new ResourceLocation("minecraft","the_nether");
        if(dimension==1)return new ResourceLocation("minecraft","the_end");
        return new ResourceLocation(GeneratedMod.MOD_ID,"dimension_"+(dimension<0?"negative_"+(-(long)dimension):dimension));
    }
    public static int parse(String name) throws CommandException {
        if(name.equals("minecraft:overworld")||name.equals("overworld"))return 0;
        if(name.equals("minecraft:the_nether")||name.equals("the_nether"))return -1;
        if(name.equals("minecraft:the_end")||name.equals("the_end"))return 1;
        try{return Integer.parseInt(name);}catch(NumberFormatException e){throw new CommandException("维度请填写 minecraft:overworld、minecraft:the_nether、minecraft:the_end 或数字维度 ID。");}
    }
    private LegacyDimensions(){}
}
