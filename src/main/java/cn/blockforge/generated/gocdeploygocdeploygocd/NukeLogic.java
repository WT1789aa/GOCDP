package cn.blockforge.generated.gocdeploygocdeploygocd;

import java.util.List;
import java.util.Locale;

/** 与游戏环境无关的题库及状态机，便于独立回归。 */
public final class NukeLogic {
    public static final int MAX_COMMAND = 2048;
    public static final class Puzzle {
        private final String answer;
        private final int shift;
        private final String hint;
        public Puzzle(String answer, int shift, String hint) {
            this.answer = answer;
            this.shift = shift;
            this.hint = hint;
        }
        public String answer() { return answer; }
        public int shift() { return shift; }
        public String hint() { return hint; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Puzzle other = (Puzzle) value; return java.util.Objects.equals(answer, other.answer) && java.util.Objects.equals(shift, other.shift) && java.util.Objects.equals(hint, other.hint);
        }
        @Override public int hashCode() { return java.util.Objects.hash(answer, shift, hint); }

        public String cipher() { return caesar(answer, shift); }
        public boolean matches(String input) { return answer.equalsIgnoreCase(input.trim()); }
    }

    public static final List<Puzzle> PUZZLES = LegacyCollections.of(
            new Puzzle("SHIELD", 1, "抵挡攻击的防具"),
            new Puzzle("ORANGE", 2, "一种柑橘类水果"),
            new Puzzle("CRYSTAL", 3, "具有规则晶面的固体"),
            new Puzzle("PLANET", 1, "绕恒星运行的大型天体"),
            new Puzzle("ANCHOR", 2, "船用来固定位置的器具"),
            new Puzzle("PHOENIX", 3, "传说中浴火重生的神鸟"),
            new Puzzle("SILVER", 1, "一种银白色贵金属"),
            new Puzzle("FOREST", 2, "大片树木生长的地方"),
            new Puzzle("THUNDER", 3, "闪电伴随的轰鸣"),
            new Puzzle("VECTOR", 1, "同时具有大小和方向的量"),
            new Puzzle("CIPHER", 2, "用于隐藏信息的密码"),
            new Puzzle("QUARTZ", 3, "常见的二氧化硅矿物"),
            new Puzzle("RAVEN", 1, "大型黑色鸦科鸟类"),
            new Puzzle("BEACON", 2, "为远方提供指引的信标"),
            new Puzzle("ECLIPSE", 3, "天体互相遮掩的天象"),
            new Puzzle("PORTAL", 1, "通往另一空间的入口"),
            new Puzzle("WINTER", 2, "一年中最寒冷的季节"),
            new Puzzle("COMPASS", 3, "指示方向的仪器"),
            new Puzzle("DRAGON", 1, "传说中的巨型爬行动物"),
            new Puzzle("OXYGEN", 2, "呼吸所需的一种气体"),
            new Puzzle("HORIZON", 3, "天地在远方相接的线"),
            new Puzzle("TEMPLE", 1, "用于祭祀的建筑"),
            new Puzzle("GALAXY", 2, "包含大量恒星的系统"),
            new Puzzle("KEYSTONE", 3, "拱顶中央锁住结构的石块"),
            new Puzzle("SIGNAL", 1, "用于传递信息的标志"),
            new Puzzle("NEBULA", 2, "太空中的气体尘埃云"),
            new Puzzle("SENTINEL", 3, "负责警戒的守卫"),
            new Puzzle("LANTERN", 1, "带有外罩的便携照明灯"),
            new Puzzle("JOURNEY", 2, "从一地到另一地的旅程"),
            new Puzzle("LABYRINTH", 3, "岔路繁多、难以走出的建筑"));

    public static String caesar(String word, int shift) {
        StringBuilder result = new StringBuilder();
        for (char c : word.toUpperCase(Locale.ROOT).toCharArray()) {
            if (c < 'A' || c > 'Z') throw new IllegalArgumentException("只能使用英文字母");
            result.append((char) ('A' + Math.floorMod(c - 'A' + shift, 26)));
        }
        return result.toString();
    }

    public static String normalizeCommand(String input) {
        String command = input.trim();
        if (command.startsWith("/")) command = command.substring(1).trim();
        if (command.length() > MAX_COMMAND || command.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("命令必须为单行，且不超过2048个字符");
        }
        return command;
    }

    /** revision 用于令其他玩家已经领取的题目失效，防止竞态和重复执行。 */
    public static final class State {
        private boolean active;
        private String startCommand = "";
        private String stopCommand = "";
        private long revision;
        public boolean active() { return active; }
        public long revision() { return revision; }
        public String command(boolean start) { return start ? startCommand : stopCommand; }
        public boolean canBegin(boolean start) { return start != active; }
        public void configure(boolean start, String command) {
            String normalized = normalizeCommand(command);
            if (start) startCommand = normalized;
            else stopCommand = normalized;
            revision++;
        }
        public boolean complete(boolean start, long expectedRevision, boolean successful) {
            if (!successful || expectedRevision != revision || !canBegin(start)) return false;
            active = start;
            revision++;
            return true;
        }
        public void restore(boolean active, String start, String stop) {
            this.active = active;
            startCommand = normalizeCommand(start);
            stopCommand = normalizeCommand(stop);
            revision++;
        }
    }
    private NukeLogic() { }
}
