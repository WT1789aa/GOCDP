package cn.blockforge.generated.gocdeploygocdeploygocd;

/** 纯数值时间线，服务器与客户端共用；不产生实体或世界修改。 */
public final class RitualTimeline {
    public static final int SATELLITE_COUNT = 8;
    public static final int SATELLITE_FORM_TICKS = 160;
    public static final int SATELLITE_STAGGER_TICKS = 5;
    // 按最后一个小阵实际成型时刻计时，而不是向整秒取整。
    public static final int SATELLITE_BUILD_TICKS = SATELLITE_FORM_TICKS
            + (SATELLITE_COUNT - 1) * SATELLITE_STAGGER_TICKS;
    public static final int POST_SATELLITE_WAIT_TICKS = 8 * 20;
    public static final int CHANNEL_START_TICK = SATELLITE_BUILD_TICKS + POST_SATELLITE_WAIT_TICKS;
    // 八阵阶段固定30秒，包含构建、8秒待机及注能；等待不额外延长主阵起点。
    public static final int SUMMON_TICKS = 30 * 20;
    public static final int CHANNEL_TICKS = SUMMON_TICKS - CHANNEL_START_TICK;
    public static final int MAIN_FORM_TICKS = 20 * 20;
    public static final int BUILD_TICKS = SUMMON_TICKS + MAIN_FORM_TICKS;
    // 主阵蓄能缩短3.5秒至2.5秒，等量移给巨型阵旋转，固定原发射与触地时刻。
    public static final int POST_BUILD_WAIT_TICKS = 50;
    public static final int GRAND_START_TICK = BUILD_TICKS + POST_BUILD_WAIT_TICKS;
    public static final int GRAND_FORM_TICKS = 5 * 20;
    public static final int GRAND_COMPLETE_TICK = GRAND_START_TICK + GRAND_FORM_TICKS;
    public static final int POST_GRAND_WAIT_TICKS = 170;
    public static final int PREVIOUS_SEALS_FADE_TICKS = 20;
    public static final int PREVIOUS_SEALS_END_TICK = GRAND_COMPLETE_TICK + PREVIOUS_SEALS_FADE_TICKS;
    public static final int BEAM_START_TICK = GRAND_COMPLETE_TICK + POST_GRAND_WAIT_TICKS;
    public static final float GRAND_RADIUS = 200.0F;
    public static final float GRAND_HEIGHT_OFFSET = 20.0F;
    public static final float GRAND_DEGREES_PER_SECOND = 10.0F;
    public static final int DESCENT_TICKS = 6;
    public static final int IMPACT_TICK = BEAM_START_TICK + DESCENT_TICKS;
    public static final int FLASH_HOLD_TICKS = 90;
    public static final int FLASH_FADE_TICKS = 70;
    public static final int FLASH_TICKS = FLASH_HOLD_TICKS + FLASH_FADE_TICKS;
    // 世界内法阵仍按原时间清理；独立白屏不随场景移除而提前结束。
    public static final int AFTER_IMPACT_TICKS = 90;
    public static final int TOTAL_TICKS = IMPACT_TICK + AFTER_IMPACT_TICKS;
    public static final int COOLDOWN_TICKS = 200;
    public static final float RADIUS = 35.0F;
    public static final int FRAME_COUNT = 16;
    public static final float SATELLITE_MIN_ORBIT = 70.0F;
    public static final float SATELLITE_MAX_ORBIT = 150.0F;
    // 包含半径200格巨型阵及边缘光晕，供客户端裁剪和服务器同步共用。
    public static final float SCENE_RADIUS = GRAND_RADIUS + 4.0F;
    public static final float SCENE_VERTICAL_MARGIN = 64.0F;
    private static final float[] SATELLITE_ORBITS = {70, 118, 86, 150, 102, 134, 78, 142};
    private static final float[] SATELLITE_HEIGHTS = {-18, 24, -10, 36, 8, -26, 18, -4};
    public static final float MAX_HEIGHT = 256.0F;
    public static final float BEAM_RADIUS = 10.0F;
    public static final int SHOCK_TICKS = 50;

    public static float sealHeight(boolean ground, float clearance) {
        return Math.max(0, Math.min(ground ? 12.0F : 48.0F, clearance));
    }

    public static float beamBottom(float age, float height) {
        return height * (1 - descent(age));
    }

    public static double satelliteAngle(float age, int index) {
        return index * Math.PI * 2 / SATELLITE_COUNT + age * 0.0015;
    }

    public static float satelliteOrbit(int index) {
        return SATELLITE_ORBITS[index];
    }

    public static float satelliteX(float age, int index) {
        return (float) Math.cos(satelliteAngle(age, index)) * satelliteOrbit(index);
    }

    public static float satelliteZ(float age, int index) {
        return (float) Math.sin(satelliteAngle(age, index)) * satelliteOrbit(index);
    }

    /** 在调用方提供的场景空间内连续调整落差；ceiling 是相对落点的视觉上界，不是维度顶部。 */
    public static float satelliteHeight(float age, int index, float mainHeight, float ceiling) {
        float offset = SATELLITE_HEIGHTS[index] + 2.5F * (float) Math.sin(age * 0.025 + index * 1.7);
        float scale = offset < 0 ? clamp((mainHeight - 0.5F) / 30)
                : clamp((ceiling - mainHeight) / 40);
        return mainHeight + offset * scale;
    }

    public static float channelProgress(float age) {
        return clamp((age - CHANNEL_START_TICK) / CHANNEL_TICKS);
    }

    /** 所有小阵完成后完整等待8秒才统一输能，主阵构建期间继续维持连接。 */
    public static float channelAlpha(float age) {
        return clamp((age - CHANNEL_START_TICK) / 20) * previousSealsAlpha(age);
    }

    /** 中心蓄能只在八阵阶段剩余的注能时间内出现，最后一秒交接给主阵。 */
    public static float channelCenterAlpha(float age) {
        return channelAlpha(age) * clamp((SUMMON_TICKS - age) / 20);
    }

    public static float linkReach(float age) {
        return clamp((age - CHANNEL_START_TICK) / 40);
    }

    public static float linkPhase(float age, int index, float offset) {
        float elapsed = Math.max(0, age - CHANNEL_START_TICK);
        // 对速度积分，使注能结束时脉冲速度连续，不突然降速。
        float ramp = Math.min(elapsed, CHANNEL_TICKS);
        float travel = elapsed * 0.009F + 0.008F * (ramp * ramp / (2 * CHANNEL_TICKS)
                + Math.max(0, elapsed - CHANNEL_TICKS));
        return (travel + index * 0.073F + offset) % 1;
    }

    /** 光带与沿线粒子共用同一条三维曲线；起点小阵、终点主阵心。 */
    public static float linkHeight(float progress, float satelliteHeight, float mainHeight, float ceiling) {
        float linear = satelliteHeight + (mainHeight - satelliteHeight) * progress;
        float arch = Math.min(12, Math.max(0, ceiling - Math.max(satelliteHeight, mainHeight)));
        return linear + arch * (float) Math.sin(progress * Math.PI);
    }

    /** 到整个仪式保守包围盒的距离，不会漏掉70–150格外的小法阵。 */
    public static double sceneDistanceSquared(double dx, double dy, double dz, float height) {
        double x = Math.max(0, Math.abs(dx) - SCENE_RADIUS);
        double z = Math.max(0, Math.abs(dz) - SCENE_RADIUS);
        double y = Math.max(0, Math.max(-dy, dy - height - SCENE_VERTICAL_MARGIN));
        return x * x + y * y + z * z;
    }

    /** 巨型阵完整展开后，旧主阵、八阵及连线在一秒内共同消散，不影响巨型阵和打击。 */
    public static float previousSealsAlpha(float age) {
        return clamp((PREVIOUS_SEALS_END_TICK - age) / PREVIOUS_SEALS_FADE_TICKS);
    }

    /** 限制旧阵星屑余寿，避免几何消失后仍漂浮数秒或在发射时重新出现。 */
    public static int previousParticleLifetime(float age, int lifetime) {
        return Math.max(0, Math.min(lifetime, (int) Math.floor(PREVIOUS_SEALS_END_TICK - age)));
    }

    public static float satelliteAlpha(float age, int index) {
        return clamp((age - index * SATELLITE_STAGGER_TICKS) / 18) * previousSealsAlpha(age);
    }

    /** 每个小阵错开5刻开始，用8秒逐层构建，最后一个在第195刻完成。 */
    public static float satelliteProgress(float age, int index) {
        return clamp((age - index * SATELLITE_STAGGER_TICKS) / SATELLITE_FORM_TICKS);
    }

    public static float mainProgress(float age) {
        return clamp((age - SUMMON_TICKS) / MAIN_FORM_TICKS);
    }

    public static float grandProgress(float age) {
        return clamp((age - GRAND_START_TICK) / GRAND_FORM_TICKS);
    }

    /** 平滑向外舒展，起止速度均为零，完成时精确达到半径200格。 */
    public static float grandScale(float age) {
        float p = grandProgress(age);
        return p * p * (3 - 2 * p);
    }

    public static float grandRotationDegrees(float age) {
        return Math.max(0, age - GRAND_COMPLETE_TICK) * GRAND_DEGREES_PER_SECOND / 20;
    }

    public static float grandAlpha(float age) {
        return clamp((age - GRAND_START_TICK) / 12) * fade(age);
    }

    /** 纯视觉阵面不受方块建造上限截断，始终保持与主阵20格的真实高度差。 */
    public static float grandHeight(float mainHeight) {
        return mainHeight + GRAND_HEIGHT_OFFSET;
    }

    /** 到竖直光柱轴线的距离，避免高度自定义后高空观察者被错误剔除。 */
    public static double axisDistanceSquared(double dx, double dy, double dz, float height) {
        double outside = dy < 0 ? -dy : Math.max(0, dy - height);
        return dx * dx + outside * outside + dz * dz;
    }

    public static float shockStrength(float elapsed) {
        if (elapsed < 0 || elapsed >= SHOCK_TICKS) return 0;
        float remaining = 1 - elapsed / SHOCK_TICKS;
        return remaining * remaining;
    }

    /** 前4.5秒完全纯白，随后3.5秒线性渐出；镜头震荡仍在2.5秒结束。 */
    public static float flashAlpha(float elapsed) {
        if (elapsed < 0 || elapsed >= FLASH_TICKS) return 0;
        if (elapsed <= FLASH_HOLD_TICKS) return 1;
        return (FLASH_TICKS - elapsed) / FLASH_FADE_TICKS;
    }

    public static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    public static int frame(float age) {
        return Math.min(FRAME_COUNT - 1, Math.max(0, (int) (mainProgress(age) * (FRAME_COUNT - 1))));
    }

    public static float descent(float age) {
        return clamp((age - BEAM_START_TICK) / DESCENT_TICKS);
    }

    public static float fade(float age) {
        return clamp(age / 24.0F) * clamp((TOTAL_TICKS - age) / 50.0F);
    }

    public static boolean alive(long age) {
        return age >= 0 && age < TOTAL_TICKS;
    }

    private RitualTimeline() { }
}
