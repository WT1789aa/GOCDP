package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * 1.21.11 的自定义管线：加色发光、只取符印透明轮廓、实心光柱。
 * 阵纹一律不写深度、不剔除背面，深度测试保留，保证后绘制的柔光覆盖而不遮挡自身。
 */
public final class RitualRenderTypes {
    private static final Identifier ATLAS = GeneratedMod.id("textures/effect/ritual_atlas.png");
    private static final Identifier CONSTRUCTION_RUNE = GeneratedMod.id("textures/effect/construction_rune.png");

    private static final RenderPipeline P_ATLAS = pipeline("goc_atlas", "goc_atlas", "goc_atlas",
            DefaultVertexFormat.POSITION_TEX_COLOR, true, BlendFunction.ADDITIVE);
    private static final RenderPipeline P_ETCHING = pipeline("goc_etching", "goc_etching", "goc_etching",
            DefaultVertexFormat.POSITION_TEX_COLOR, true, BlendFunction.ADDITIVE);
    private static final RenderPipeline P_FLYING = pipeline("goc_flying", "goc_etching", "goc_flying",
            DefaultVertexFormat.POSITION_TEX_COLOR, true, BlendFunction.ADDITIVE);
    private static final RenderPipeline P_COLOR_ADD = pipeline("goc_color_add", "goc_color", "goc_color",
            DefaultVertexFormat.POSITION_COLOR, false, BlendFunction.ADDITIVE);
    private static final RenderPipeline P_COLOR_BLEND = pipeline("goc_color_blend", "goc_color", "goc_color",
            DefaultVertexFormat.POSITION_COLOR, false, BlendFunction.TRANSLUCENT);
    private static final RenderPipeline P_BEAM_SOLID = pipeline("goc_beam_solid", "goc_beam", "goc_beam",
            DefaultVertexFormat.POSITION_COLOR, false, null);
    private static final RenderPipeline P_BEAM_GLOW = pipeline("goc_beam_glow", "goc_color", "goc_color",
            DefaultVertexFormat.POSITION_COLOR, false, BlendFunction.ADDITIVE);

    private static RenderPipeline pipeline(String name, String vertex, String fragment,
                                           VertexFormat format, boolean textured, BlendFunction blend) {
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                .withLocation(GeneratedMod.id("pipeline/" + name))
                .withVertexShader(GeneratedMod.id("core/" + vertex))
                .withFragmentShader(GeneratedMod.id("core/" + fragment))
                .withVertexFormat(format, VertexFormat.Mode.QUADS)
                .withCull(false)
                .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withColorWrite(true)
                .withDepthWrite(blend == null);
        if (textured) builder.withSampler("Sampler0");
        if (blend == null) builder.withoutBlend();
        else builder.withBlend(blend);
        return builder.build();
    }

    private static RenderType type(String name, RenderPipeline pipeline, Identifier texture, int bufferSize) {
        RenderSetup.RenderSetupBuilder builder = RenderSetup.builder(pipeline).bufferSize(bufferSize);
        if (texture != null) builder.withTexture("Sampler0", texture);
        return RenderType.create("goc_" + name, builder.createRenderSetup());
    }

    /** 主阵图集：加色发光，柔光含低透明度尾部。 */
    static final RenderType TEXTURE = type("atlas", P_ATLAS, ATLAS, 65536);
    static final RenderType ATLAS_GLOW = TEXTURE;
    /** 构建符印：只取透明轮廓并沿用各阵配色。 */
    static final RenderType ETCHING_RUNES = type("etching_runes", P_ETCHING, CONSTRUCTION_RUNE, 16384);
    /** 飞行符文：轮廓固定纯白。 */
    static final RenderType FLYING_RUNES = type("flying_runes", P_FLYING, CONSTRUCTION_RUNE, 65536);
    /** 实心纯色光柱：写深度、不混合，柱子本身不会变成半透明光效。 */
    static final RenderType PURPLE_BEAM = type("beam", P_BEAM_SOLID, null, 32768);
    static final RenderType COMPAT_PURPLE_BEAM = PURPLE_BEAM;
    /** 外侧紫辉独立加色，不改变实心柱的alpha。 */
    static final RenderType BEAM_GLOW = type("beam_glow", P_BEAM_GLOW, null, 32768);
    /** 地面八阵：普通透明混合。 */
    static final RenderType EARTH_RUNES = type("earth_runes", P_COLOR_BLEND, null, 65536);
    static final RenderType COMPAT_EARTH_RUNES = EARTH_RUNES;
    /** 加色阵纹。 */
    static final RenderType COLOR = type("rings", P_COLOR_ADD, null, 65536);
    static final RenderType COMPAT_COLOR = COLOR;

    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(P_ATLAS);
        event.registerPipeline(P_ETCHING);
        event.registerPipeline(P_FLYING);
        event.registerPipeline(P_COLOR_ADD);
        event.registerPipeline(P_COLOR_BLEND);
        event.registerPipeline(P_BEAM_SOLID);
        event.registerPipeline(P_BEAM_GLOW);
    }

    private RitualRenderTypes() { }
}
