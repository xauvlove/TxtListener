/** Standalone tests for both Translater implementations; no clipboard access. */
public final class TranslaterTest {
    private TranslaterTest() {
    }

    public static void main(String[] args) {
        testFomartCollapsesMixedWhitespace();
        testFomartKeepsEmptyString();
        testFomartLeavesSingleWordUntouched();
        testFomartCollapsesConsecutiveTabs();
        testFomartKeepsNonBreakingSpaces();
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

    private static void testFomartCollapsesConsecutiveTabs() {
        String input = "one\t\t\ttwo";
        String expected = "one two";

        assertEquals(expected, non_Restart.Translater.fomart(input),
                "non_Restart: consecutive tabs collapse to one space");
        assertEquals(expected, restart.Translater.fomart(input),
                "restart: consecutive tabs collapse to one space");
    }

    private static void testFomartKeepsNonBreakingSpaces() {
        // U+00A0 (non-breaking space) is not matched by \s, so runs of it
        // must pass through untouched instead of collapsing.
        String input = "a\u00A0\u00A0b";
        String expected = "a\u00A0\u00A0b";

        assertEquals(expected, non_Restart.Translater.fomart(input),
                "non_Restart: non-breaking spaces preserved");
        assertEquals(expected, restart.Translater.fomart(input),
                "restart: non-breaking spaces preserved");
    }

    private static void assertEquals(String expected, String actual, String caseName) {
        if (!expected.equals(actual)) {
            throw new AssertionError(caseName + ": expected <" + expected
                    + "> but was <" + actual + ">");
        }
    }
}
