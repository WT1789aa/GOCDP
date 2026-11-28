package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class RitualConfig {
    public static final ModConfigSpec COMMON;
    public static final ModConfigSpec CLIENT;
    public static final ModConfigSpec.IntValue MAX_ACTIVE;
    public static final ModConfigSpec.IntValue MAX_RENDER_DISTANCE;
    public static final ModConfigSpec.BooleanValue PARTICLES;
    public static final ModConfigSpec.BooleanValue SHADER_COMPATIBLE_RENDERING;
    public static final ModConfigSpec.BooleanValue SOUND;
    public static final ModConfigSpec.DoubleValue SOUND_VOLUME;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();
        MAX_ACTIVE = common.comment("全服务器活动魔法阵与待启动预约的合计上限（所有维度合计）。")
                .defineInRange("maxActiveRituals", 3, 1, 16);
        COMMON = common.build();
        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        MAX_RENDER_DISTANCE = client.comment("最大渲染距离，同时受游戏视距限制；单位为格。")
                .defineInRange("maxRenderDistance", 256, 64, 512);
        SHADER_COMPATIBLE_RENDERING = client.comment("在透明方块绘制完成后叠加发光阵纹与独立不透明光柱，包围盒遮挡最接近原版；关闭则改到粒子阶段之后绘制。")
                .define("shaderCompatibleRendering", true);
        PARTICLES = client.comment("启用环绕、汇聚和落地爆散粒子；距离整个仪式包围区域超过128格时关闭。")
                .define("particles", true);
        SOUND = client.comment("启用魔法阵环境音和打击音；落地巨响对所有维度玩家播放，构建环境音限64格。")
                .define("sound", true);
        SOUND_VOLUME = client.comment("魔法阵音量倍率。")
                .defineInRange("soundVolume", 0.6, 0.0, 1.0);
        CLIENT = client.build();
    }

    private RitualConfig() { }
}
