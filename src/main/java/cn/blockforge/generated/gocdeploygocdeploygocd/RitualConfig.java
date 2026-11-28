package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.io.File;
import net.minecraftforge.common.config.Configuration;

public final class RitualConfig {
    public static final Value<Integer> MAX_ACTIVE = new Value<>(3);
    public static final Value<Integer> MAX_RENDER_DISTANCE = new Value<>(256);
    public static final Value<Boolean> PARTICLES = new Value<>(true);
    public static final Value<Boolean> SHADER_COMPATIBLE_RENDERING = new Value<>(true);
    public static final Value<Boolean> SOUND = new Value<>(true);
    public static final Value<Double> SOUND_VOLUME = new Value<>(0.6);
    public static final class Value<T> {
        private T value;
        Value(T value) { this.value=value; }
        public T get() { return value; }
    }
    public static void load(File file) {
        Configuration c = new Configuration(file);
        c.load();
        MAX_ACTIVE.value=c.getInt("maxActiveRituals","common",3,1,16,"全维度活动仪式与预约合计上限");
        MAX_RENDER_DISTANCE.value=c.getInt("maxRenderDistance","client",256,64,512,"最大渲染距离，单位为格");
        PARTICLES.value=c.getBoolean("particles","client",true,"启用装饰粒子");
        SHADER_COMPATIBLE_RENDERING.value=c.getBoolean("shaderCompatibleRendering","client",true,"世界绘制结束后合成法阵");
        SOUND.value=c.getBoolean("sound","client",true,"启用仪式音效");
        SOUND_VOLUME.value=(double)c.getFloat("soundVolume","client",0.6F,0,1,"音量倍率");
        if(c.hasChanged())c.save();
    }
    private RitualConfig() { }
}
