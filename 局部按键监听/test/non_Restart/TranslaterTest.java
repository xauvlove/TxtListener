package non_Restart;

/**
 * Translater.fomart() 的单元测试。
 *
 * 本仓库没有引入 JUnit，这里用纯 JDK 写断言，编译运行都不需要额外 jar：
 *   cd 局部按键监听
 *   javac -encoding GBK -d bin src/non_Restart/*.java
 *   javac -encoding GBK -d bin -cp bin test/non_Restart/TranslaterTest.java
 *   java -cp bin non_Restart.TranslaterTest
 */
public class TranslaterTest {

    private static int failed = 0;

    /**
     * 【测试用例 2】全角空格（U+3000）不属于 Java 正则的 \s，
     * 压缩空白时应原样保留，只有半角换行会被压成一个空格。
     * 对应 README「已知的坑」，锁定当前行为，防止以后改正则时改坏。
     */
    public static void testFullWidthSpaceIsKept() {
        String input  = "\u4e2d\u6587\u3000\u7a7a\u683c\n\u6362\u884c";
        String expect = "\u4e2d\u6587\u3000\u7a7a\u683c \u6362\u884c";
        assertEquals("用例2 全角空格保留、换行压成半角空格", expect, Translater.fomart(input));
    }

    public static void main(String[] args) {
        testFullWidthSpaceIsKept();

        System.out.println(failed == 0 ? "全部通过" : ("失败 " + failed + " 条"));
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void assertEquals(String name, String expect, String actual) {
        if (expect.equals(actual)) {
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
            System.out.println("       期望: [" + expect + "]");
            System.out.println("       实际: [" + actual + "]");
        }
    }
}
