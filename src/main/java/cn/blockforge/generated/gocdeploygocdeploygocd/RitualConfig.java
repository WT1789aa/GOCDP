package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraftforge.common.ForgeConfigSpec;

public final class RitualConfig {
    public static final ForgeConfigSpec COMMON;
    public static final ForgeConfigSpec CLIENT;
    public static final ForgeConfigSpec.IntValue MAX_ACTIVE;
    public static final ForgeConfigSpec.IntValue MAX_RENDER_DISTANCE;
    public static final ForgeConfigSpec.BooleanValue PARTICLES;
    public static final ForgeConfigSpec.BooleanValue SHADER_COMPATIBLE_RENDERING;
    public static final ForgeConfigSpec.BooleanValue SOUND;
    public static final ForgeConfigSpec.DoubleValue SOUND_VOLUME;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
        MAX_ACTIVE = common.comment("全服务器活动魔法阵与待启动预约的合计上限（所有维度合计）。")
                .defineInRange("maxActiveRituals", 3, 1, 16);
        COMMON = common.build();
        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        MAX_RENDER_DISTANCE = client.comment("最大渲染距离，同时受游戏视距限制；单位为格。")
                .defineInRange("maxRenderDistance", 256, 64, 512);
        SHADER_COMPATIBLE_RENDERING = client.comment("世界合成后绘制发光阵纹与独立不透明光柱，以兼容 Oculus 光影；关闭可恢复旧粒子阶段加色通道。")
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
