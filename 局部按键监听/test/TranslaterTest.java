/** Standalone tests for both Translater implementations; no clipboard access. */
public final class TranslaterTest {
    private TranslaterTest() {
    }

    public static void main(String[] args) {
        testFomartCollapsesMixedWhitespace();
        testFomartKeepsEmptyString();
        testFomartLeavesSingleWordUntouched();
    }

    private static void testFomartCollapsesMixedWhitespace() {
        String input = "The\tquick\r\nbrown  fox\njumps.";
        String expected = "The quick brown fox jumps.";

        assertEquals(expected, non_Restart.Translater.fomart(input),
                "non_Restart: mixed whitespace");
        assertEquals(expected, restart.Translater.fomart(input),
                "restart: mixed whitespace");
    }

    private static void testFomartKeepsEmptyString() {
        assertEquals("", non_Restart.Translater.fomart(""),
                "non_Restart: empty string");
        assertEquals("", restart.Translater.fomart(""),
                "restart: empty string");
    }

    private static void testFomartLeavesSingleWordUntouched() {
        assertEquals("HelloWorld", non_Restart.Translater.fomart("HelloWorld"),
                "non_Restart: single word unchanged");
        assertEquals("HelloWorld", restart.Translater.fomart("HelloWorld"),
                "restart: single word unchanged");
    }

    private static void assertEquals(String expected, String actual, String caseName) {
        if (!expected.equals(actual)) {
            throw new AssertionError(caseName + ": expected <" + expected
                    + "> but was <" + actual + ">");
        }
    }
}
