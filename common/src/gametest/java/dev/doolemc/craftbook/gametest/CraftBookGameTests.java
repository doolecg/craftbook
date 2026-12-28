package dev.doolemc.craftbook.gametest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;

/** The in-game tests of the shared code. */
public final class CraftBookGameTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();
    private static final String EMPTY = "craftbook_test:empty";
    private static final int MAX_TICKS = 200;

    static {
        ItemTests.addTo(TESTS);
        ContentsTests.addTo(TESTS);
        BookTests.addTo(TESTS);
        RecipeTests.addTo(TESTS);
        ConfigTests.addTo(TESTS);
        CarriedTests.addTo(TESTS);
    }

    /** Public for Fabric, which makes one of these. */
    public CraftBookGameTests() {
    }

    /** Each loader hands this class to the game, which then asks for the tests. */
    @GameTestGenerator
    public static List<TestFunction> all() {
        return TESTS.entrySet().stream().map(test -> function(test.getKey(), test.getValue())).toList();
    }

    public static TestFunction function(String name, Consumer<GameTestHelper> test) {
        return new TestFunction("craftbook", name, EMPTY, MAX_TICKS, 0, true, test);
    }
}
