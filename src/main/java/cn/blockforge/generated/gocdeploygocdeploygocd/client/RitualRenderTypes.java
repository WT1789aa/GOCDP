package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import net.minecraft.util.ResourceLocation;

final class RitualRenderTypes {
    static final RitualRenderTypes TEXTURE=new RitualRenderTypes("ritual_atlas",false,false);
    static final RitualRenderTypes ATLAS_GLOW=new RitualRenderTypes("ritual_atlas",false,true);
    static final RitualRenderTypes ETCHING_RUNES=new RitualRenderTypes("construction_rune",false,true);
    static final RitualRenderTypes FLYING_RUNES=new RitualRenderTypes("construction_rune",false,true);
    static final RitualRenderTypes PURPLE_BEAM=new RitualRenderTypes(null,true,false);
    static final RitualRenderTypes BEAM_GLOW=new RitualRenderTypes(null,false,true);
    static final RitualRenderTypes EARTH_RUNES=new RitualRenderTypes(null,false,false);
    static final RitualRenderTypes COLOR=new RitualRenderTypes(null,false,true);
    final ResourceLocation texture;
    final boolean depth,additive;
    private RitualRenderTypes(String texture,boolean depth,boolean additive){this.texture=texture==null?null:new ResourceLocation(GeneratedMod.MOD_ID,"textures/effect/"+texture+".png");this.depth=depth;this.additive=additive;}
}
