import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Logger;

class SugarTest {

    private static final Logger LOG = Logger.getLogger(SugarTest.class.getName());
    private final User defaultUser = new User(1, "DefaultUser");

    private void logCase(String label, Object value) {
        LOG.info(label + ": " + value);
    }

    private void assertInterpolates(String label, String expected, String actual) {
        logCase(label, actual);
        Assertions.assertEquals(expected, actual);
    }

    @Test
    void simpleVariableInterpolation() {
        String name = "David";
        String result = "Hello $name, Wish you well.";
        assertInterpolates("Simple variable interpolation", "Hello David, Wish you well.", result);
    }

    @Test
    void multipleVariables() {
        String firstName = "David";
        String surname = "Onyia";
        String result = "$firstName $surname";
        assertInterpolates("Multiple variables", "David Onyia", result);
    }

    @Test
    void bracedExpressions() {
        int x = 10;
        int y = 20;
        String result = "Sum: ${x + y}, Product: ${x * y}";
        assertInterpolates("Braced expressions", "Sum: 30, Product: 200", result);
    }

    @Test
    void methodAndFieldAccess() {
        String fieldAccess = "$defaultUser.userName";
        String mapAccess = "${defaultUser.profile.get('role')}";

        logCase("Field access", fieldAccess);
        logCase("Map access", mapAccess);

        Assertions.assertEquals("DefaultUser", fieldAccess);
        Assertions.assertEquals("null", mapAccess);
    }

    @Test
    void methodChaining() {
        String text = "  sugar plugin  ";
        String result = "Result: ${text.trim().toUpperCase().replace(' ', '_')}";
        assertInterpolates("Method chaining", "Result: SUGAR_PLUGIN", result);
    }

    @Test
    void escaping() {
        String result = "Price: $$100, Ref: $&ref";
        assertInterpolates("Escaping", "Price: $100, Ref: &ref", result);
    }

    @Test
    void nestedBracesAndQuotes() {
        String result = "Complex: ${ 'Value: ' + (1 + 1) + ' and \"quote\"' }";
        assertInterpolates("Nested braces and quotes", "Complex: Value: 2 and \"quote\"", result);

        String quoteTest = "${ 'It\\'s cool' }";
        assertInterpolates("Escaped single quote", "It's cool", quoteTest);
    }

    @Test
    void ternaryAndMath() {
        String result = "${defaultUser.getUserId() > 90 ? 'Above 90' : 'Below 90'}";
        assertInterpolates("Ternary", "Below 90", result);

        String math = "Sqrt: ${Math.sqrt(25)}";
        assertInterpolates("Math", "Sqrt: 5.0", math);
    }

    @Test
    void nullHandling() {
        String n = null;
        String result = "Value is $n";
        assertInterpolates("Null handling", "Value is null", result);
    }

    @Test
    void streamApi() {
        List<String> list = List.of("sugar", "plugin");
        String result = "Items: ${list.stream().map(String::toUpperCase).collect(java.util.stream.Collectors.joining(\"-\"))}";
        assertInterpolates("Stream API", "Items: SUGAR-PLUGIN", result);
    }

    @Test
    void edgeCases() {
        logCase("Literal digit follows", "$100");
        logCase("Literal period follows", "$.");
        logCase("Empty braces", "{}");
    }

    @Test
    @SuppressWarnings("$nonExistent")
    void annotationExclusion() {
        int x = 1;
        String result = "Works: ${x + x}";
        assertInterpolates("Annotation exclusion", "Works: 2", result);
    }

    @Test
    void fieldMutation() {
        String oldName = "Score: $defaultUser.userName";
        defaultUser.setUserName("New user");
        String newName = "Score: $defaultUser.getUserName()";

        logCase("Old name", oldName);
        logCase("New name", newName);

        Assertions.assertNotEquals(oldName, newName);
    }

    @Test
    void arrayAccess() {
        final int[] arr = {10, 20, 30};
        String result = "Value: ${arr[1] + arr[2]}";
        assertInterpolates("Array access", "Value: 50", result);
    }

    @Test
    void advancedRobustness() {
        User user = new User(1, "Sugar");
        user.profile.put("key", "value");

        String result = "Report: ${user.userName.toUpperCase()} " +
                "(${user.getUserId() == 1 ? \"ID is One\" : \"ID is \" + user.getUserId()}) " +
                "Math: ${ (10 + 20) * 2 / 5.0 } " +
                "Map: ${user.profile.get(\"key\")} " +
                "Literals: $$ $& $100 $. " +
                "Stream: ${java.util.stream.IntStream.range(1, 4).mapToObj(String::valueOf).collect(java.util.stream.Collectors.joining(\"|\"))}";

        String expected = "Report: SUGAR (ID is One) Math: 12.0 Map: value Literals: $ & $100 $. Stream: 1|2|3";
        assertInterpolates("Advanced robustness", expected, result);
    }

    @Test
    void complexInterpolationChallenge() {
        User u = new User(42, "Complexity");
        u.profile.put("meta", "data");
        u.profile.put("type", "test");
        int offset = 10;

        String result = "User: $u.userName (ID: $$${u.getUserId() + offset}) " +
                "Profile: ${u.profile.isEmpty() ? \"none\" : \"size=\" + u.profile.size()} " +
                "Keys: ${u.profile.keySet().stream().sorted().collect(java.util.stream.Collectors.joining(\"|\"))} " +
                "Check: ${ (u.userName.length() > 5 ? \"LONG\" : \"SHORT\").toLowerCase() }";

        String expected = "User: Complexity (ID: $52) Profile: size=2 Keys: meta|type Check: long";
        assertInterpolates("Complex challenge", expected, result);
    }

    @SuppressWarnings({"ConstantValue", "DataFlowIssue"})
    @Test
    void multiLineAndSpecialChars() {
        String val = "Tab\tTest";
        String result = """
                Start
                Value: ${val.replace("\t", " ")}
                End: ${ 1 + 1 }""";

        logCase("Multi-line/special", result);
        Assertions.assertTrue(result.contains("Value: Tab Test"));
        Assertions.assertTrue(result.contains("End: 2"));
    }

    @Test
    void logicHeavy() {
        int a = 5, b = 10, c = 15;
        String result = "Calc: ${ ((a + b) * c) > 200 ? \"Big\" : \"Small\" } (${(a + b) * c})";
        assertInterpolates("Logic heavy", "Calc: Big (225)", result);
    }

    @Test
    void ultimateStressTest() {
        User u1 = new User(1, "Alice");
        u1.profile.put("score", "95");
        u1.profile.put("level", "expert");

        User u2 = new User(2, "Bob");
        u2.profile.put("score", "82");
        u2.profile.put("level", "intermediate");

        List<User> users = List.of(u1, u2);

        String result = "Report for $$${users.size()} users ($&ref): " +
                "${users.stream().map(u -> u.userName + \"[\" + u.profile.get(\"level\") + \"]\").collect(java.util.stream.Collectors.joining(\", \"))}. " +
                "Avg: ${ (Integer.parseInt(u1.profile.get(\"score\")) + Integer.parseInt(u2.profile.get(\"score\"))) / 2.0 }. " +
                "Status: ${ users.stream().anyMatch(u -> u.getUserId() == 1) ? (u1.userName.equals(\"Alice\") ? \"A-OK\" : \"Mismatch\") : \"Missing\" }.";

        String expected = "Report for $2 users (&ref): Alice[expert], Bob[intermediate]. Avg: 88.5. Status: A-OK.";
        assertInterpolates("Ultimate stress", expected, result);
    }

    @Test
    void mapAndLambdaNesting() {
        Map<String, Function<Integer, String>> ops = Map.of(
                "calc", n -> "Val-" + (n * 2)
        );

        int input = 50;
        String result = "Result: ${ops.get(\"calc\").apply(input)}";
        assertInterpolates("Map + lambda nesting", "Result: Val-100", result);
    }

    @Test
    void robustnessEvolution() {
        String tool = "Sugar";
        int x = 10, y = 20;
        Assertions.assertEquals("Tool: Sugar (30)", "Tool: $tool (${x + y})");

        User u = new User(42, "Dev");
        u.profile.put("status", "active");
        String intermediate = "User: $u.userName, ID: $u.getUserId(), Status: ${u.profile.get(\"status\").toUpperCase()}";
        Assertions.assertEquals("User: Dev, ID: 42, Status: ACTIVE", intermediate);

        String logic = "Res: ${ u.getUserId() > 0 ? (u.userName.length() > 2 ? \"VALID\" : \"SHORT\") : \"INVALID\" }";
        Assertions.assertEquals("Res: VALID", logic);

        String complex = "Price: $$${100 - 5} | Ref: $&ID | Message: Hello ${u.userName}";
        Assertions.assertEquals("Price: $95 | Ref: &ID | Message: Hello Dev", complex);

        List<Integer> nums = List.of(1, 2, 3, 4, 5);
        String robust = "Evens: ${nums.stream().filter(n -> n % 2 == 0).map(String::valueOf).collect(java.util.stream.Collectors.joining(\"-\"))}";
        Assertions.assertEquals("Evens: 2-4", robust);

        String extreme = "Stress: $$${ Math.max(x, y) } & $&raw | ${ u.profile.isEmpty() ? \"empty\" " +
                ": \"size: \" + u.profile.size() } | ${ \"NESTED\".toLowerCase() }";
        Assertions.assertEquals("Stress: $20 & &raw | size: 1 | nested", extreme);
    }
}