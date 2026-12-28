package dev.doolemc.craftbook.gametest;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.voxelyn.api.gametest.GameTestInitializer;
import net.voxelyn.api.gametest.GameTests;

/** The tests in the game, run with {@code gradlew runGameTest}. */
public final class CraftBookGameTests implements GameTestInitializer {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();
    private static final int MAX_TICKS = 200;

    static {
        ItemTests.addTo(TESTS);
        ContentsTests.addTo(TESTS);
        BookTests.addTo(TESTS);
        RecipeTests.addTo(TESTS);
        ConfigTests.addTo(TESTS);
        CarriedTests.addTo(TESTS);
    }

    @Override
    public void registerTests(GameTests tests) {
        CarriedTests.registerBag();
        TESTS.forEach((name, test) -> tests.test(name, options -> options.emptyStructure(9, 5, 9).maxTicks(MAX_TICKS), test));
    }
}
