import cn.blockforge.generated.gocdeploygocdeploygocd.NukeLogic;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class NukeLogicTest {
    private static int checks;
    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }
    private static void rejects(Runnable action, String label) {
        try { action.run(); }
        catch (IllegalArgumentException expected) { checks++; return; }
        throw new AssertionError(label);
    }
    public static void main(String[] args) {
        check(NukeLogic.PUZZLES.size() == 30, "必须正好30题");
        Set<String> words = new HashSet<>(), ciphers = new HashSet<>();
        int[] shifts = new int[4];
        for (NukeLogic.Puzzle puzzle : NukeLogic.PUZZLES) {
            check(puzzle.answer().matches("[A-Z]{1,10}"), "答案为不超过10字母的英文词");
            check(words.add(puzzle.answer()), "答案不重复");
            check(ciphers.add(puzzle.cipher()), "密文不重复");
            check(puzzle.shift() >= 1 && puzzle.shift() <= 3, "位移1至3");
            shifts[puzzle.shift()]++;
            check(!puzzle.hint().isBlank(), "每题有中文提示");
            check(puzzle.cipher().length() == puzzle.answer().length(), "加密保持长度");
            check(NukeLogic.caesar(puzzle.cipher(), -puzzle.shift()).equals(puzzle.answer()), "每题解密还原");
            check(puzzle.matches("  " + puzzle.answer().toLowerCase(Locale.ROOT) + "  "), "忽略大小写与首尾空格");
            check(!puzzle.matches(puzzle.cipher()) && !puzzle.matches("") && !puzzle.matches("错误答案"), "错误答案不能通过");
            for (int i = 0; i < puzzle.answer().length(); i++) {
                int expected = (puzzle.answer().charAt(i) - 'A' + puzzle.shift()) % 26;
                check(puzzle.cipher().charAt(i) == 'A' + expected, "逐字独立验证密文");
            }
        }
        check(shifts[1] == 10 && shifts[2] == 10 && shifts[3] == 10, "三种位移各十题");
        check(NukeLogic.caesar("XYZ", 3).equals("ABC"), "跨Z循环");
        check(NukeLogic.caesar("ABC", -3).equals("XYZ"), "跨A循环");
        check(NukeLogic.PUZZLES.get(0).cipher().equals("TIJFME"), "SHIELD固定密文");
        check(NukeLogic.PUZZLES.get(1).cipher().equals("QTCPIG"), "ORANGE固定密文");
        check(NukeLogic.PUZZLES.get(2).cipher().equals("FUBVWDO"), "CRYSTAL固定密文");
        rejects(() -> NukeLogic.caesar("A B", 1), "不接受带空格明文");
        check(NukeLogic.normalizeCommand(" /say 测试 ").equals("say 测试"), "移除开头斜杠和空格");
        check(NukeLogic.normalizeCommand(" ").isEmpty(), "允许清空命令");
        check(NukeLogic.normalizeCommand("x".repeat(2048)).length() == 2048, "接受边界长度");
        rejects(() -> NukeLogic.normalizeCommand("x".repeat(2049)), "拒绝超长命令");
        rejects(() -> NukeLogic.normalizeCommand("say 一\nsay 二"), "拒绝多行命令");
        rejects(() -> NukeLogic.normalizeCommand("say\u0000bad"), "拒绝控制字符");

        NukeLogic.State state = new NukeLogic.State();
        check(!state.active() && state.canBegin(true) && !state.canBegin(false), "初始未激活，仅可启用");
        check(state.command(true).isEmpty() && state.command(false).isEmpty(), "不默认绑定任何效果");
        state.configure(true, "/say 启用");
        state.configure(false, "/say 停用");
        check(state.command(true).equals("say 启用") && state.command(false).equals("say 停用"), "启停分别存储");
        long before = state.revision();
        check(!state.complete(true, before, false) && !state.active() && state.revision() == before, "执行失败不改变状态和版本");
        check(state.complete(true, before, true) && state.active(), "成功才激活");
        check(!state.canBegin(true) && state.canBegin(false), "激活后只能停用");
        check(!state.complete(true, before, true), "旧答案不能重复执行");
        check(!state.complete(true, state.revision(), true), "激活状态禁止重复启用");
        long stopRevision = state.revision();
        state.configure(false, "say 新停用");
        check(state.active() && state.revision() != stopRevision, "编辑不改变激活状态且使旧谜题失效");
        check(!state.complete(false, stopRevision, true), "拒绝旧配置下领取的停用谜题");
        check(!state.complete(false, state.revision(), false) && state.active(), "停用失败仍激活");
        check(state.complete(false, state.revision(), true) && !state.active(), "停用成功恢复未激活");
        state.restore(true, "say 恢复启用", "say 恢复停用");
        check(state.active() && state.command(false).equals("say 恢复停用"), "模拟存档恢复");
        for (int i = 0; i < 500; i++) {
            boolean start = !state.active();
            long revision = state.revision();
            check(state.complete(start, revision, true), "启停循环");
            check(!state.complete(start, revision, true), "多人同版本只允许一人提交成功");
        }
        System.out.println("核弹题库与状态机检查通过：" + checks + " 项。");
    }
}
