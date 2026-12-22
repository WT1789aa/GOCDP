package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.io.IOException;

/** 深度测试开启，透明像素不写深度；保留碎片图集与构建符印，主阵由独立笔画构成。 */
final class RitualRenderTypes extends RenderStateShard {
    private static final ResourceLocation ATLAS = new ResourceLocation(GeneratedMod.MOD_ID,
            "textures/effect/ritual_atlas.png");
    private static final TransparencyStateShard GLOW = new TransparencyStateShard("goc_glow", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
    }, () -> {
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    });

    static final RenderType TEXTURE = RenderType.create("goc_atlas", DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 65536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_TEX_SHADER)
                    .setTextureState(new TextureStateShard(ATLAS, true, false))
                    .setTransparencyState(GLOW).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                    .setOutputState(PARTICLES_TARGET).createCompositeState(false));

    private static final ResourceLocation CONSTRUCTION_RUNE = new ResourceLocation(GeneratedMod.MOD_ID,
            "textures/effect/construction_rune.png");

    private static ShaderInstance etchingRuneShader;

    static final RenderType ETCHING_RUNES = RenderType.create("goc_etching_runes", DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 16384, false, false, RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> etchingRuneShader))
                    .setTextureState(new TextureStateShard(CONSTRUCTION_RUNE, false, false))
                    .setTransparencyState(GLOW).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                    .setOutputState(PARTICLES_TARGET).createCompositeState(false));

    static ShaderInstance starSea;
    static ShaderInstance refraction;
    static final RenderType REFRACT = RenderType.create("goc_seal_refraction", DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 65536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> refraction)).setTransparencyState(NO_TRANSPARENCY)
                    .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));

    static ShaderInstance bloom;
    static final RenderType BLOOM = RenderType.create("goc_seal_bloom", DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 512, false, false, RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> bloom)).setTransparencyState(GLOW)
                    .setCullState(NO_CULL).setDepthTestState(NO_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));

    static ShaderInstance rest;
    static final RenderType REST = RenderType.create("goc_rest", DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 512, false, false, RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> rest)).setTransparencyState(NO_TRANSPARENCY)
                    .setCullState(NO_CULL).setDepthTestState(NO_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));

    static ShaderInstance lens;
    static final RenderType LENS = RenderType.create("goc_seal_lens", DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 65536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> lens)).setTransparencyState(NO_TRANSPARENCY)
                    .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));

    static void beamProfile(org.joml.Matrix4f local,float bottom,float top,float radius,float ticks) {
        var view=new org.joml.Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix()).mul(local);
        var a=view.transformPosition(new org.joml.Vector3f(0,bottom,0));
        var b=view.transformPosition(new org.joml.Vector3f(0,top,0));
        for (int i=0;i<2;i++) {
            var shader=i==0?opaqueBeamShader:beamGlowShader;
            shader.safeGetUniform("BeamBase").set(a.x,a.y,a.z,radius);
            shader.safeGetUniform("BeamTip").set(b.x,b.y,b.z,ticks);
        }
    }

    private static ShaderInstance opaqueBeamShader;
    private static ShaderInstance beamGlowShader;
    /** 实心纯色光柱：直写主目标，避免粒子离屏合成再次把柱身当成半透明光效。 */
    static final RenderType PURPLE_BEAM = solidBeam("goc_purple_beam", MAIN_TARGET);
    static final RenderType COMPAT_PURPLE_BEAM = solidBeam("goc_compatible_purple_beam", MAIN_TARGET);
    private static RenderType solidBeam(String name, OutputStateShard output) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
                32768, false, false, RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> opaqueBeamShader)).setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_DEPTH_WRITE).setOutputState(output).createCompositeState(false));
    }

    /** 外侧紫辉独立加色，不改变实心柱的alpha；没有泛光的光影包也保留可见光晕。 */
    static final RenderType BEAM_GLOW = RenderType.create("goc_beam_glow", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 32768, false, false, RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> beamGlowShader)).setTransparencyState(GLOW)
                    .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));

    static final RenderType EARTH_RUNES = earthRunes("goc_earth_runes", PARTICLES_TARGET);
    static final RenderType COMPAT_EARTH_RUNES = earthRunes("goc_compatible_earth_runes", MAIN_TARGET);
    private static RenderType earthRunes(String name, OutputStateShard output) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
                65536, false, false, RenderType.CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE).setOutputState(output).createCompositeState(false));
    }

    // 柔光包含低透明度尾部，不能用会裁掉低alpha的实体发光着色器；仅在世界合成后补绘。
    static final RenderType ATLAS_GLOW = RenderType.create("goc_atlas_glow", DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 65536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_TEX_SHADER)
                    .setTextureState(new TextureStateShard(ATLAS, true, false))
                    .setTransparencyState(GLOW).setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    private static ShaderInstance flyingRuneShader;

    /** 仅飞行符文输出纯白；刻写符印遵循各阵颜色，主阵图集完全不改色。 */
    static final RenderType FLYING_RUNES = RenderType.create("goc_flying_runes", DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS, 65536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> flyingRuneShader))
                    .setTextureState(new TextureStateShard(CONSTRUCTION_RUNE, false, false))
                    .setTransparencyState(GLOW).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                    .setOutputState(PARTICLES_TARGET).createCompositeState(false));

    @Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Shaders {
        @SubscribeEvent
        public static void register(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    new ResourceLocation(GeneratedMod.MOD_ID, "flying_rune"), DefaultVertexFormat.POSITION_COLOR_TEX),
                    shader -> flyingRuneShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    new ResourceLocation(GeneratedMod.MOD_ID, "etching_rune"), DefaultVertexFormat.POSITION_COLOR_TEX),
                    shader -> etchingRuneShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    new ResourceLocation(GeneratedMod.MOD_ID, "opaque_beam"), DefaultVertexFormat.POSITION_COLOR),
                    shader -> opaqueBeamShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    new ResourceLocation(GeneratedMod.MOD_ID, "beam_glow"), DefaultVertexFormat.POSITION_COLOR),
                    shader -> beamGlowShader = shader);
            starSea = null;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        new ResourceLocation(GeneratedMod.MOD_ID,"star_sea"),DefaultVertexFormat.POSITION),
                        shader -> starSea=shader);
            } catch (IOException | RuntimeException unavailable) {
                com.mojang.logging.LogUtils.getLogger().warn("GOCDP: 星海着色器不可用，启用不透明备用画面",unavailable);
            }
            bloom = null;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        new ResourceLocation(GeneratedMod.MOD_ID, "seal_bloom"), DefaultVertexFormat.POSITION_COLOR_TEX),
                        shader -> bloom = shader);
            } catch (IOException | RuntimeException unavailable) {
                com.mojang.logging.LogUtils.getLogger().warn("GOCDP: 阵面柔光不可用，保留笔画发光", unavailable);
            }
            rest = null;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        new ResourceLocation(GeneratedMod.MOD_ID, "rest"), DefaultVertexFormat.POSITION_COLOR_TEX),
                        shader -> rest = shader);
            } catch (IOException | RuntimeException unavailable) {
                com.mojang.logging.LogUtils.getLogger().warn("GOCDP: 休止符后处理不可用，保留空间几何", unavailable);
            }
            lens = null;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        new ResourceLocation(GeneratedMod.MOD_ID, "seal_lens"), DefaultVertexFormat.POSITION_COLOR_TEX),
                        shader -> lens = shader);
            } catch (IOException | RuntimeException unavailable) {
                com.mojang.logging.LogUtils.getLogger().warn("GOCDP: 蓝阵和巨阵透镜不可用，保留独立分层和自发光", unavailable);
            }
            refraction = null;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        new ResourceLocation(GeneratedMod.MOD_ID, "seal_refraction"), DefaultVertexFormat.POSITION_COLOR_TEX),
                        shader -> refraction = shader);
            } catch (IOException | RuntimeException unavailable) {
                com.mojang.logging.LogUtils.getLogger().warn("GOCDP: 背景折射不可用，保留阵面几何波纹", unavailable);
            }
        }
    }

    static final RenderType COLOR = RenderType.create("goc_rings", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 65536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(GLOW)
                    .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE).setOutputState(PARTICLES_TARGET)
                    .createCompositeState(false));

    /** 原版闪电着色语义，但去掉原闪电的深度写入和背面剔除，避免透明光幕挡住阵面。 */
    static final RenderType COMPAT_COLOR = RenderType.create("goc_compatible_glow", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 65536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(GLOW)
                    .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    private RitualRenderTypes() {
        super("goc_unused", () -> { }, () -> { });
    }
}
