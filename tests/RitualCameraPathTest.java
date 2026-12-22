import cn.blockforge.generated.gocdeploygocdeploygocd.*;

public final class RitualCameraPathTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static double distance(RitualCameraPath.Pose a, RitualCameraPath.Pose b) {
        return Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2) + Math.pow(a.z() - b.z(), 2));
    }
    private static double focusDistance(RitualCameraPath.Pose p) {
        return Math.sqrt(Math.pow(p.x() - p.targetX(), 2) + Math.pow(p.y() - p.targetY(), 2) + Math.pow(p.z() - p.targetZ(), 2));
    }
    // 默认70度垂直视野、16:9画幅；同时检测正面、左右与上下边界。
    private static boolean visible(RitualCameraPath.Pose p, double x, double y, double z) {
        double yaw = Math.toRadians(p.yaw()), pitch = Math.toRadians(p.pitch());
        double dx = x - p.x(), dy = y - p.y(), dz = z - p.z();
        double depth = dx * -Math.sin(yaw) * Math.cos(pitch) - dy * Math.sin(pitch) + dz * Math.cos(yaw) * Math.cos(pitch);
        double right = dx * Math.cos(yaw) + dz * Math.sin(yaw);
        double up = dx * -Math.sin(yaw) * Math.sin(pitch) + dy * Math.cos(pitch) + dz * Math.cos(yaw) * Math.sin(pitch);
        return depth > 0 && Math.abs(right / depth) < Math.tan(Math.toRadians(35)) * 16 / 9
                && Math.abs(up / depth) < Math.tan(Math.toRadians(35));
    }
    private static void circle(RitualCameraPath.Pose p, double radius, double y, String message) {
        for (int i = 0; i < 360; i += 3) {
            double angle = Math.toRadians(i);
            check(visible(p, radius * Math.cos(angle), y, radius * Math.sin(angle)), message + " 角度=" + i);
        }
    }
    public static void main(String[] args) {
        float height = RitualOptions.AUTO_HEIGHT;
        double maxStep = 0;
        int downward = 0, upward = 0, cutCount = 0, transitionCount = 0;
        check(RitualCameraPath.shotCount() == 20, "保留无三角小阵特写，并新增一段上层漩涡特写");
        var hold=RitualCameraPath.sample(3089,height);
        for(float t=3089;t<3116;t+=.125F) check(hold.equals(RitualCameraPath.sample(t,height)),"静止构图");
        for (int shot = 0; shot < RitualCameraPath.shotCount(); shot++) {
            int start = RitualCameraPath.shotStart(shot), end = RitualCameraPath.shotEnd(shot);
            if (shot == 0) check(start == 0, "第一镜从第0刻开始");
            else check(start == RitualCameraPath.shotEnd(shot - 1), "分镜不能有空档或重叠");
            int duration = end - start;
            boolean extended = start == RitualSequence.PRELUDE_TICKS;
            check(shot==17 ? duration==32 : shot==18 ? duration==48 : extended ? end == RitualSequence.CHANNEL_START_TICK && duration == 355 : duration >= 120 && duration <= 300,
                    "只将已删特写的全部时间并入前镜：" + shot + " 时长=" + duration);
            var first = RitualCameraPath.sample(start, height);
            float steadyStart = start + 1;
            float steadyEnd = end - (RitualCameraPath.transitionInto(shot + 1) ? RitualCameraPath.TRANSITION_TICKS : 0) - 1;
            var last = RitualCameraPath.sample(steadyEnd, height);
            double angularSpeed = Math.abs(last.yaw() - RitualCameraPath.sample(steadyStart, height).yaw()) * 20 / (steadyEnd - steadyStart);
            check(angularSpeed >= 4.3 && angularSpeed <= 10, "环绕速度须为清晰可见的4.3–10度每秒：镜头=" + shot + " 速度=" + angularSpeed);
            check(distance(RitualCameraPath.sample(steadyStart, height), last) * 20 / (steadyEnd - steadyStart) > 0.8,
                    "镜内必须有可见移动，不能定格：" + shot);
            if (first.pitch() > 20) downward++;
            if (first.pitch() < -20) upward++;
            if (shot > 0) {
                check(RitualCameraPath.shotIndex(start - 0.01F) == shot - 1 && RitualCameraPath.shotIndex(start) == shot,
                        "边界当帧必须进入下一镜");
                var before = RitualCameraPath.sample(start - 0.01F, height);
                if (RitualCameraPath.transitionInto(shot)) {
                    check(distance(before, first) < 0.02, "近机位接缝连续");
                    check(Math.abs(before.yaw() - first.yaw()) < 0.02 && Math.abs(before.pitch() - first.pitch()) < 0.02,
                            "过渡接缝方向连续，不绕反圈");
                    float begin = start - RitualCameraPath.TRANSITION_TICKS;
                    check(distance(RitualCameraPath.sample(begin - 0.01F, height), RitualCameraPath.sample(begin, height)) < 0.02,
                            "过渡起点连续");
                    for (float seam : new float[]{begin, start}) {
                        var left = RitualCameraPath.sample(seam - 0.25F, height);
                        var at = RitualCameraPath.sample(seam, height);
                        var right = RitualCameraPath.sample(seam + 0.25F, height);
                        check(Math.abs(distance(left, at) - distance(at, right)) < 0.025, "过渡起止速度连续");
                    }
                    transitionCount++;
                } else {
                    check(distance(before, first) > 5, "远镜及阶段起手保留直接切镜");
                    cutCount++;
                }
            }
            var previous = first;
            for (float age = start; age < end; age += 0.25F) {
                var p = RitualCameraPath.sample(age, height);
                check(Double.isFinite(p.x() + p.y() + p.z()) && Float.isFinite(p.yaw() + p.pitch()), "镜头必须有限");
                check(p.y() >= 3, "近地镜头不得低于落点上方3格");
                check(Math.hypot(p.x(), p.z()) < RitualCameraPath.BORDER_MARGIN, "世界边界预留必须覆盖全轨道");
                double step = distance(p, previous);
                maxStep = Math.max(maxStep, step);
                boolean transition = RitualCameraPath.transitioning(age);
                check(step < (transition ? 0.65 : 0.4), "同一镜内不得跳动：" + age + " 位移=" + step);
                check(Math.abs(p.yaw() - previous.yaw()) < (transition ? 0.75 : 0.15), "镜内旋转不能越界翻转");
                check(Math.abs(p.pitch() - previous.pitch()) < (transition ? 0.65 : 0.15), "镜内俯仰需稳定：" + age + " 变化=" + Math.abs(p.pitch() - previous.pitch()));
                // 以整张阵面圆盘加3格安全边界检查，而非仅检查中心或纹路交点。
                if (age < RitualSequence.PRELUDE_TICKS) {
                    for (var seal : RitualPrelude.seals(age)) if (seal.alpha() > 0)
                        check(Math.abs(p.y() - seal.height()) > 3 || Math.hypot(p.x(), p.z()) > seal.radius() + 3,
                                "运镜不得穿过前奏阵面：" + age);
                }
                double yaw = Math.toRadians(p.yaw());
                double dx = p.targetX() - p.x(), dz = p.targetZ() - p.z();
                check((-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / Math.hypot(dx, dz) > 0.99999,
                        "必须指向当前焦点而非永远盯着大阵中心");
                if (RitualCameraPath.overview(age)) {
                    check(visible(p, 0, 0, 0), "全景应看得到地面落点：" + age);
                    if (age < 400) circle(p, 4, 10, "初始阵全景不能裁边");
                    else if (age < 1040) {
                        circle(p, 4, 10, "上涌须保留初始阵");
                        circle(p, 12, 40, "上涌须容纳上层大阵");
                    } else if (age < 1420) {
                        circle(p, 60, 152, "展开须容纳龙卷风上部");
                        circle(p, 28, 0, "展开须容纳龙卷风底部");
                    } else if (age < RitualSequence.BUILD_TICKS - 20) {
                        float original = RitualSequence.originalAge(age);
                        for (int i = 0; i < 8; i++) {
                            float sx = RitualTimeline.satelliteX(original, i), sz = RitualTimeline.satelliteZ(original, i);
                            float sy = RitualTimeline.satelliteHeight(original, i, height, height + 64);
                            float r = RitualSatelliteStyle.radius(i) + 2;
                            for (int j = 0; j < 36; j++) {
                                double a = Math.toRadians(j * 10);
                                check(visible(p, sx + r * Math.cos(a), sy, sz + r * Math.sin(a)), "八阵全景须容纳全部小阵：" + age);
                            }
                        }
                        if (age >= RitualSequence.SUMMON_TICKS)
                            circle(p, RitualTimeline.RADIUS, height, "主阵起手俯视全景不得裁边：" + age);
                    } else {
                        circle(p, 200, RitualTimeline.grandHeight(height), "巨阵展开及发射全景不得裁边：" + age);
                        check(visible(p, 0, RitualTimeline.grandHeight(height), 0), "全景须容纳整根光柱");
                    }
                }
                previous = p;
            }
        }
        check(downward >= 4 && upward >= 8 && cutCount >= 6 && transitionCount >= 4,
                "保留连续俯视段、以仰视为主、必要硬切和近镜过渡");
        int verticalChanges = 0;
        var previousFrame = RitualCameraPath.sample(0, height);
        for (float age = 0.25F; age <= RitualSequence.TOTAL_TICKS; age += 0.25F) {
            var currentFrame = RitualCameraPath.sample(age, height);
            if (Math.signum(currentFrame.pitch()) != Math.signum(previousFrame.pitch())) verticalChanges++;
            check(currentFrame.yaw() >= previousFrame.yaw() - 0.001,
                    "整个环绕必须同向推进，不在接镜处无意义反转：" + age);
            check(currentFrame.yaw() - previousFrame.yaw() < 0.2,
                    "相邻分镜不能跳到法阵另一侧：" + age);
            previousFrame = currentFrame;
        }
        check(verticalChanges == 6, "两段远近远各增加一次俯视及下一段仰视回切，其余保持八阵俯视、主阵近景仰视，不额外上下反打");
        // 阶段完成和下一阶段起手都不得正好落在特写中；短交接合并进同一个全景。
        for (int tick : new int[]{0, RitualPrelude.SEED_COMPLETE, RitualPrelude.RISE_START,
                RitualPrelude.LARGE_COMPLETE, RitualPrelude.UNFOLD_START, RitualPrelude.UNFOLD_COMPLETE,
                RitualPrelude.SEALS_FADE_START, RitualPrelude.SEALS_END, RitualRuneOrbits.RETURN_END,
                RitualSequence.PRELUDE_TICKS, RitualSequence.SATELLITE_BUILD_TICKS, RitualSequence.CHANNEL_START_TICK,
                RitualSequence.SUMMON_TICKS, RitualSequence.BUILD_TICKS, RitualSequence.GRAND_START_TICK,
                RitualSequence.GRAND_COMPLETE_TICK, RitualSequence.GRAND_COMPLETE_TICK + 20,
                RitualSequence.BEAM_START_TICK, RitualSequence.IMPACT_TICK}) {
            check(RitualCameraPath.overview(tick), "阶段交接必须给整体镜头：" + tick);
        }
        check(focusDistance(RitualCameraPath.sample(195, height)) < 12, "保留初始阵仰视特写");
        check(focusDistance(RitualCameraPath.sample(700, height)) < 35, "保留前奏大阵近景");
        for (int age = RitualSequence.PRELUDE_TICKS; age < RitualSequence.CHANNEL_START_TICK; age++) {
            var satellite = RitualCameraPath.sample(age, height);
            check(RitualCameraPath.overview(age) && satellite.targetX() == 0 && satellite.targetZ() == 0,
                    "八阵镜头全程居中看整体，不再跟随三角小阵");
            check(RitualCameraPath.shotIndex(age) == RitualCameraPath.shotIndex(RitualSequence.PRELUDE_TICKS),
                    "原特写时间必须完整给前一个镜头");
        }
        check(focusDistance(RitualCameraPath.sample(2660, height)) < 70, "保留主阵仰视特写");
        check(!RitualCameraPath.overview(2980) && RitualCameraPath.sample(2980, height).y() == 4, "巨阵完成后下一镜再给近地特写");
        check(RitualCameraPath.sample(-100, height).equals(RitualCameraPath.sample(0, height)), "负时间需钳制");
        check(RitualCameraPath.sample(100000, height).equals(RitualCameraPath.sample(RitualSequence.TOTAL_TICKS, height)), "超时需钳制");
        // 即使未来放开自选高度，也不应出现非法轨道；当前camera仍仅允许auto。
        for (float h : new float[]{110, 130, 256}) for (int age = 0; age <= RitualSequence.TOTAL_TICKS; age++) {
            var p = RitualCameraPath.sample(age, h);
            check(Double.isFinite(p.x() + p.y() + p.z()) && p.y() >= 3, "高度分支轨道有效");
        }
        System.out.println("分镜回归通过：" + RitualCameraPath.shotCount() + "镜、两段远近远以俯视收束、八阵全景平滑衔接、安全外弧过渡与同向环绕、地面参照及阶段全景；最大每四分之一刻位移=" + maxStep);
    }
}
