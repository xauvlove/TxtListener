/** Standalone edge-case test: leading/trailing whitespace collapses but is not trimmed. */
public final class TranslaterEdgeTest {
    private TranslaterEdgeTest() {
    }

    public static void main(String[] args) {
        testFomartKeepsEdgeWhitespaceAsSingleSpace();
    }

    private static void testFomartKeepsEdgeWhitespaceAsSingleSpace() {
        String input = "  hello  world ";
        String expected = " hello world ";

        assertEquals(expected, non_Restart.Translater.fomart(input),
                "non_Restart: edge whitespace not trimmed");
        assertEquals(expected, restart.Translater.fomart(input),
                "restart: edge whitespace not trimmed");
    }

    private static void assertEquals(String expected, String actual, String caseName) {
        if (!expected.equals(actual)) {
            throw new AssertionError(caseName + ": expected <" + expected
                    + "> but was <" + actual + ">");
        }
    }
}
