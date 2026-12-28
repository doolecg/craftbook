package dev.doolemc.craftbook.gametest;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;

/** The in-game tests of the shared code. Each loader registers every entry of {@link #ALL}. */
public final class CraftBookGameTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();
    public static final Map<String, Consumer<GameTestHelper>> ALL = Collections.unmodifiableMap(TESTS);
    public static final int MAX_TICKS = 200;

    static {
        ItemTests.addTo(TESTS);
        ContentsTests.addTo(TESTS);
        BookTests.addTo(TESTS);
        RecipeTests.addTo(TESTS);
        ConfigTests.addTo(TESTS);
        CarriedTests.addTo(TESTS);
    }

    private CraftBookGameTests() {
    }
}
