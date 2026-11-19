package non_Restart;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * non_Restart.Translater 的单元测试。
 *
 * <p>在 Eclipse 中将 {@code 局部按键监听/test} 目录添加为 Source Folder，
 * 并把 JUnit 4 加入 Build Path 后即可直接 Run As - JUnit Test 运行。</p>
 */
public class TranslaterTest {

    /**
     * 测试用例：fomart() 应把连续的一个或多个空白字符（空格、制表符、换行等）
     * 合并为单个空格。
     */
    @Test
    public void testFomartCollapsesConsecutiveWhitespaceToSingleSpace() {
        assertEquals("hello world", Translater.fomart("hello   world"));
        assertEquals("hello world", Translater.fomart("hello\t\tworld"));
        assertEquals("hello world", Translater.fomart("hello \n\r world"));
    }
}
